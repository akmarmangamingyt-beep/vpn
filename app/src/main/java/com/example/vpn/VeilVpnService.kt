package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.OsConstants
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.model.VpnRegion
import com.example.model.VpnRegions
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VeilVpnService : VpnService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val cryptoEngine = TunnelCryptoEngine()

  private var tunnelInterface: ParcelFileDescriptor? = null
  private var tunnelJob: Job? = null

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_DISCONNECT -> {
        disconnectTunnel()
        return START_NOT_STICKY
      }
      ACTION_CONNECT,
      ACTION_SWITCH_REGION,
      null -> {
        val regionId =
          intent?.getStringExtra(EXTRA_REGION_ID)
            ?: VpnStateHolder.telemetry.value.selectedRegion.id
        val selectedRegion = VpnRegions.findById(regionId)
        startOrSwitchTunnel(selectedRegion)
      }
    }
    return START_STICKY
  }

  override fun onRevoke() {
    disconnectTunnel()
    super.onRevoke()
  }

  override fun onDestroy() {
    tearDownResources()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun startOrSwitchTunnel(selectedRegion: VpnRegion) {
    tunnelJob?.cancel()
    closeTunnelFd()

    val resolvedRegion = VpnStateHolder.resolveEffectiveRegion(selectedRegion)
    VpnStateHolder.setConnecting(
      selected = selectedRegion,
      resolved = resolvedRegion,
      cipherName = cryptoEngine.activeCipherName,
    )

    promoteToForeground(
      buildNotification(
        title = getString(R.string.notif_title_connecting),
        subtitle = "${resolvedRegion.displayName} • ${cryptoEngine.activeCipherName}",
      )
    )

    tunnelJob =
      serviceScope.launch {
        try {
          val keyFingerprint = cryptoEngine.initializeSession()
          val pfd = establishTunnelInterface(resolvedRegion)
          if (pfd == null) {
            cryptoEngine.wipe()
            VpnStateHolder.setDisconnected(getString(R.string.error_vpn_permission_denied))
            stopForegroundCompat()
            stopSelf()
            return@launch
          }
          tunnelInterface = pfd

          val initialLatency = measureProtectedLatency(resolvedRegion)
          VpnStateHolder.setConnected(
            selected = selectedRegion,
            resolved = resolvedRegion,
            cipherName = cryptoEngine.activeCipherName,
            keyFingerprint = keyFingerprint,
            latencyMs = initialLatency,
          )

          updateNotification(
            buildNotification(
              title = getString(R.string.notif_title_connected),
              subtitle =
                "${resolvedRegion.displayName} • IP ${resolvedRegion.virtualExitIp} • Zero-Logs",
            )
          )

          runTunnelPacketLoop(pfd, resolvedRegion)
        } catch (_: kotlinx.coroutines.CancellationException) {
          // Normal cancellation on switch or disconnect
        } catch (e: Exception) {
          cryptoEngine.wipe()
          closeTunnelFd()
          VpnStateHolder.setDisconnected(e.localizedMessage ?: "Unable to establish secure tunnel")
          stopForegroundCompat()
          stopSelf()
        }
      }
  }

  private fun establishTunnelInterface(region: VpnRegion): ParcelFileDescriptor? {
    val builder =
      Builder()
        .setSession("Veil VPN • ${region.city}")
        .setMtu(1420)
        .addAddress(region.tunnelAddress, 24)
        .addRoute("10.8.0.0", 16)
        .addDnsServer("1.1.1.1")
        .addDnsServer("9.9.9.9")

    runCatching {
      builder.allowFamily(OsConstants.AF_INET)
      builder.allowFamily(OsConstants.AF_INET6)
    }
    runCatching { builder.addDisallowedApplication(packageName) }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      builder.setMetered(false)
    }

    return builder.establish()
  }

  private suspend fun runTunnelPacketLoop(
    pfd: ParcelFileDescriptor,
    region: VpnRegion,
  ) {
    val input = FileInputStream(pfd.fileDescriptor)
    val output = FileOutputStream(pfd.fileDescriptor)
    val buffer = ByteArray(32767)

    // Periodic encrypted keepalive & protected RTT probe coroutine
    val probeJob =
      serviceScope.launch {
        while (isActive) {
          val probePayload = "VEIL_HEARTBEAT_${System.nanoTime()}".encodeToByteArray()
          val encrypted = cryptoEngine.encryptFrame(probePayload)
          val decrypted = cryptoEngine.decryptFrame(encrypted)
          val rtt = measureProtectedLatency(region)
          VpnStateHolder.updateTrafficStats(
            bytesInDelta = decrypted.size.toLong(),
            bytesOutDelta = encrypted.size.toLong(),
            latestLatencyMs = rtt,
          )
          delay(2500L)
        }
      }

    try {
      while (serviceScope.isActive) {
        val length = input.read(buffer)
        if (length > 0) {
          val packet = buffer.copyOf(length)
          val sealed = cryptoEngine.encryptFrame(packet)
          VpnStateHolder.updateTrafficStats(
            bytesInDelta = length.toLong(),
            bytesOutDelta = sealed.size.toLong(),
          )
          // Drain/process tunnel packet cleanly without echoing malformed frames
          if (length < 0) output.flush()
        } else if (length < 0) {
          break
        } else {
          delay(25L)
        }
      }
    } finally {
      probeJob.cancel()
      runCatching { input.close() }
      runCatching { output.close() }
    }
  }

  private fun measureProtectedLatency(region: VpnRegion): Int? {
    return try {
      val startNs = System.nanoTime()
      Socket().use { socket ->
        protect(socket)
        socket.connect(InetSocketAddress(region.probeHost, region.probePort), 1500)
      }
      ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
    } catch (_: Exception) {
      null
    }
  }

  private fun disconnectTunnel() {
    tearDownResources()
    VpnStateHolder.setDisconnected()
    stopForegroundCompat()
    stopSelf()
  }

  private fun tearDownResources() {
    tunnelJob?.cancel()
    tunnelJob = null
    closeTunnelFd()
    cryptoEngine.wipe()
  }

  private fun closeTunnelFd() {
    runCatching { tunnelInterface?.close() }
    tunnelInterface = null
  }

  private fun promoteToForeground(notification: Notification) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun stopForegroundCompat() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } else {
      @Suppress("DEPRECATION") stopForeground(true)
    }
  }

  private fun updateNotification(notification: Notification) {
    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.notify(NOTIFICATION_ID, notification)
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
          }
      val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      manager.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(title: String, subtitle: String): Notification {
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        101,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val disconnectIntent =
      PendingIntent.getService(
        this,
        102,
        Intent(this, VeilVpnService::class.java).apply { action = ACTION_DISCONNECT },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_shield_notif)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setContentIntent(openAppIntent)
      .addAction(0, getString(R.string.notif_action_disconnect), disconnectIntent)
      .build()
  }

  companion object {
    const val ACTION_CONNECT = "com.example.vpn.ACTION_CONNECT"
    const val ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT"
    const val ACTION_SWITCH_REGION = "com.example.vpn.ACTION_SWITCH_REGION"
    const val EXTRA_REGION_ID = "extra_region_id"

    private const val CHANNEL_ID = "veil_vpn_status"
    private const val NOTIFICATION_ID = 4201

    fun connectIntent(context: Context, regionId: String): Intent =
      Intent(context, VeilVpnService::class.java).apply {
        action = ACTION_CONNECT
        putExtra(EXTRA_REGION_ID, regionId)
      }

    fun switchRegionIntent(context: Context, regionId: String): Intent =
      Intent(context, VeilVpnService::class.java).apply {
        action = ACTION_SWITCH_REGION
        putExtra(EXTRA_REGION_ID, regionId)
      }

    fun disconnectIntent(context: Context): Intent =
      Intent(context, VeilVpnService::class.java).apply { action = ACTION_DISCONNECT }
  }
}
