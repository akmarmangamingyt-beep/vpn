package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.VpnService
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.VpnPreferencesRepository
import com.example.model.ConnectionStatus
import com.example.model.VpnRegion
import com.example.model.VpnRegions
import com.example.model.VpnSessionTelemetry
import com.example.vpn.VeilVpnService
import com.example.vpn.VpnStateHolder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VpnUiState(
  val telemetry: VpnSessionTelemetry = VpnSessionTelemetry(),
  val regionLatencies: Map<String, Int> = emptyMap(),
  val selectedRegionId: String = VpnRegions.FastestAuto.id,
  val autoConnectOnStartup: Boolean = false,
  val elapsedSeconds: Long = 0L,
  val isRefreshingProbes: Boolean = false,
)

sealed interface VpnOneShotEvent {
  data class RequestVpnConsent(val intent: Intent) : VpnOneShotEvent
}

class VpnViewModel(application: Application) : AndroidViewModel(application) {

  private val preferencesRepository = VpnPreferencesRepository(application)

  private val appContext: Context = application.applicationContext
  private val elapsedSecondsFlow = MutableStateFlow(0L)
  private val refreshingProbesFlow = MutableStateFlow(false)

  private val _events = MutableSharedFlow<VpnOneShotEvent>(extraBufferCapacity = 4)
  val events: SharedFlow<VpnOneShotEvent> = _events.asSharedFlow()

  private var startupAutoConnectEvaluated = false

  val uiState: StateFlow<VpnUiState> =
    combine(
        VpnStateHolder.telemetry,
        VpnStateHolder.regionLatencies,
        preferencesRepository.selectedRegionId,
        preferencesRepository.autoConnectOnStartup,
        elapsedSecondsFlow,
        refreshingProbesFlow,
      ) { values ->
        val telemetry = values[0] as VpnSessionTelemetry
        @Suppress("UNCHECKED_CAST") val latencies = values[1] as Map<String, Int>
        val regionId = values[2] as String
        val autoConnect = values[3] as Boolean
        val elapsed = values[4] as Long
        val refreshing = values[5] as Boolean
        VpnUiState(
          telemetry = telemetry,
          regionLatencies = latencies,
          selectedRegionId = regionId,
          autoConnectOnStartup = autoConnect,
          elapsedSeconds = elapsed,
          isRefreshingProbes = refreshing,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VpnUiState(),
      )

  init {
    observeSelectedRegion()
    startDurationTicker()
    refreshNetworkTelemetry()
    evaluateAutoConnectOnStartup()
  }

  private fun observeSelectedRegion() {
    viewModelScope.launch {
      preferencesRepository.selectedRegionId.collect { regionId ->
        VpnStateHolder.updateSelectedRegion(VpnRegions.findById(regionId))
      }
    }
  }

  private fun startDurationTicker() {
    viewModelScope.launch {
      while (isActive) {
        val current = VpnStateHolder.telemetry.value
        elapsedSecondsFlow.value =
          if (current.status == ConnectionStatus.CONNECTED && current.connectedSinceMs != null) {
            ((System.currentTimeMillis() - current.connectedSinceMs) / 1000L).coerceAtLeast(0L)
          } else {
            0L
          }
        delay(1000L)
      }
    }
  }

  fun refreshNetworkTelemetry() {
    viewModelScope.launch {
      refreshingProbesFlow.value = true
      try {
        VpnStateHolder.refreshVisibleIp(appContext)
        VpnStateHolder.refreshRegionLatencies()
      } finally {
        refreshingProbesFlow.value = false
      }
    }
  }

  private fun evaluateAutoConnectOnStartup() {
    if (startupAutoConnectEvaluated) return
    startupAutoConnectEvaluated = true
    viewModelScope.launch {
      val autoConnect = preferencesRepository.autoConnectOnStartup.first()
      val regionId = preferencesRepository.selectedRegionId.first()
      VpnStateHolder.updateSelectedRegion(VpnRegions.findById(regionId))
      if (autoConnect && VpnStateHolder.telemetry.value.status == ConnectionStatus.DISCONNECTED) {
        val prepareIntent = VpnService.prepare(appContext)
        if (prepareIntent == null) {
          startVpnService(regionId)
        } else {
          _events.tryEmit(VpnOneShotEvent.RequestVpnConsent(prepareIntent))
        }
      }
    }
  }

  fun onToggleConnection() {
    val currentStatus = VpnStateHolder.telemetry.value.status
    if (currentStatus == ConnectionStatus.CONNECTED || currentStatus == ConnectionStatus.CONNECTING) {
      appContext.startService(VeilVpnService.disconnectIntent(appContext))
      return
    }

    val prepareIntent = VpnService.prepare(appContext)
    if (prepareIntent != null) {
      _events.tryEmit(VpnOneShotEvent.RequestVpnConsent(prepareIntent))
    } else {
      startVpnService(uiState.value.selectedRegionId)
    }
  }

  fun onVpnConsentResult(granted: Boolean) {
    if (granted) {
      startVpnService(uiState.value.selectedRegionId)
    } else {
      VpnStateHolder.setDisconnected(appContext.getString(R.string.error_vpn_permission_denied))
    }
  }

  fun onSelectRegion(region: VpnRegion) {
    viewModelScope.launch {
      preferencesRepository.setSelectedRegionId(region.id)
      VpnStateHolder.updateSelectedRegion(region)

      val currentStatus = VpnStateHolder.telemetry.value.status
      if (currentStatus == ConnectionStatus.CONNECTED || currentStatus == ConnectionStatus.CONNECTING) {
        ContextCompat.startForegroundService(
          appContext,
          VeilVpnService.switchRegionIntent(appContext, region.id),
        )
      }
    }
  }

  fun onSetAutoConnectOnStartup(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setAutoConnectOnStartup(enabled) }
  }

  fun onDismissError() {
    VpnStateHolder.clearError()
  }

  private fun startVpnService(regionId: String) {
    ContextCompat.startForegroundService(
      appContext,
      VeilVpnService.connectIntent(appContext, regionId),
    )
  }
}
