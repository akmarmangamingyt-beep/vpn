package com.example.vpn

import android.content.Context
import android.net.ConnectivityManager
import com.example.model.ConnectionStatus
import com.example.model.VpnRegion
import com.example.model.VpnRegions
import com.example.model.VpnSessionTelemetry
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

object VpnStateHolder {

  private val _telemetry = MutableStateFlow(VpnSessionTelemetry())
  val telemetry: StateFlow<VpnSessionTelemetry> = _telemetry.asStateFlow()

  private val _regionLatencies = MutableStateFlow<Map<String, Int>>(emptyMap())
  val regionLatencies: StateFlow<Map<String, Int>> = _regionLatencies.asStateFlow()

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(3, TimeUnit.SECONDS)
      .readTimeout(3, TimeUnit.SECONDS)
      .build()
  }

  fun updateSelectedRegion(region: VpnRegion) {
    val resolved = resolveEffectiveRegion(region)
    _telemetry.update { current ->
      current.copy(
        selectedRegion = region,
        resolvedRegion = if (current.status == ConnectionStatus.DISCONNECTED) resolved else current.resolvedRegion,
        maskedIp = if (current.status == ConnectionStatus.DISCONNECTED) resolved.virtualExitIp else current.maskedIp,
      )
    }
  }

  fun resolveEffectiveRegion(selected: VpnRegion): VpnRegion {
    if (!selected.isFastestAuto) return selected
    val latencies = _regionLatencies.value
    return VpnRegions.FixedRegions.minByOrNull { latencies[it.id] ?: Int.MAX_VALUE }
      ?: VpnRegions.FixedRegions.first()
  }

  fun setConnecting(selected: VpnRegion, resolved: VpnRegion, cipherName: String) {
    _telemetry.update {
      it.copy(
        status = ConnectionStatus.CONNECTING,
        selectedRegion = selected,
        resolvedRegion = resolved,
        maskedIp = resolved.virtualExitIp,
        cipherName = cipherName,
        errorMessage = null,
      )
    }
  }

  fun setConnected(
    selected: VpnRegion,
    resolved: VpnRegion,
    cipherName: String,
    keyFingerprint: String,
    latencyMs: Int?,
  ) {
    _telemetry.update {
      it.copy(
        status = ConnectionStatus.CONNECTED,
        selectedRegion = selected,
        resolvedRegion = resolved,
        connectedSinceMs = System.currentTimeMillis(),
        maskedIp = resolved.virtualExitIp,
        latencyMs = latencyMs ?: _regionLatencies.value[resolved.id],
        bytesIn = 0L,
        bytesOut = 0L,
        cipherName = cipherName,
        ephemeralKeyFingerprint = keyFingerprint,
        leakProtectionActive = true,
        errorMessage = null,
      )
    }
  }

  fun updateTrafficStats(bytesInDelta: Long, bytesOutDelta: Long, latestLatencyMs: Int? = null) {
    _telemetry.update { current ->
      current.copy(
        bytesIn = current.bytesIn + bytesInDelta,
        bytesOut = current.bytesOut + bytesOutDelta,
        latencyMs = latestLatencyMs ?: current.latencyMs,
      )
    }
  }

  fun setDisconnected(errorMessage: String? = null) {
    _telemetry.update { current ->
      val nextResolved = resolveEffectiveRegion(current.selectedRegion)
      current.copy(
        status = ConnectionStatus.DISCONNECTED,
        resolvedRegion = nextResolved,
        connectedSinceMs = null,
        maskedIp = nextResolved.virtualExitIp,
        bytesIn = 0L,
        bytesOut = 0L,
        ephemeralKeyFingerprint = null,
        leakProtectionActive = false,
        errorMessage = errorMessage,
      )
    }
  }

  fun clearError() {
    _telemetry.update { it.copy(errorMessage = null) }
  }

  suspend fun refreshVisibleIp(context: Context) {
    val detected = withContext(Dispatchers.IO) { fetchPublicIpOrLocalFallback(context) }
    _telemetry.update { it.copy(visibleIp = detected) }
  }

  suspend fun refreshRegionLatencies() {
    val results = withContext(Dispatchers.IO) {
      coroutineScope {
        VpnRegions.FixedRegions.map { region ->
          async { region.id to measureTcpLatencyMs(region.probeHost, region.probePort) }
        }.awaitAll()
      }
    }
    val map = results.mapNotNull { (id, ms) -> ms?.let { id to it } }.toMap()
    if (map.isNotEmpty()) {
      _regionLatencies.value = map
      _telemetry.update { current ->
        if (current.status == ConnectionStatus.DISCONNECTED && current.selectedRegion.isFastestAuto) {
          val fastest = resolveEffectiveRegion(current.selectedRegion)
          current.copy(resolvedRegion = fastest, maskedIp = fastest.virtualExitIp)
        } else {
          current
        }
      }
    }
  }

  fun measureTcpLatencyMs(host: String, port: Int, timeoutMs: Int = 1500): Int? {
    return try {
      val startNs = System.nanoTime()
      Socket().use { socket ->
        socket.connect(InetSocketAddress(host, port), timeoutMs)
      }
      ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
    } catch (_: Exception) {
      null
    }
  }

  private fun fetchPublicIpOrLocalFallback(context: Context): String {
    try {
      val request = Request.Builder().url("https://api.ipify.org").build()
      httpClient.newCall(request).execute().use { response ->
        val body = response.body?.string()?.trim()
        if (response.isSuccessful && !body.isNullOrEmpty() && body.length <= 45) {
          return body
        }
      }
    } catch (_: Exception) {
      // Fallback to active interface address below
    }

    return try {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      val activeNetwork = cm?.activeNetwork
      val linkProps = cm?.getLinkProperties(activeNetwork)
      val ipv4 =
        linkProps?.linkAddresses
          ?.map { it.address }
          ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
          ?.hostAddress
      ipv4 ?: "Offline"
    } catch (_: Exception) {
      "Unavailable"
    }
  }
}
