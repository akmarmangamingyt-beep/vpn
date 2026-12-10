package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.VpnRegions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.veilPreferencesDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "veil_vpn_settings")

/**
 * Persists strictly local client UI preferences (selected region & auto-connect toggle).
 * Zero browsing history, IP addresses, or session keys are ever persisted.
 */
class VpnPreferencesRepository(private val context: Context) {

  private object Keys {
    val SELECTED_REGION_ID = stringPreferencesKey("selected_region_id")
    val AUTO_CONNECT_ON_STARTUP = booleanPreferencesKey("auto_connect_on_startup")
  }

  val selectedRegionId: Flow<String> =
    context.veilPreferencesDataStore.data.map { prefs ->
      prefs[Keys.SELECTED_REGION_ID] ?: VpnRegions.FastestAuto.id
    }

  val autoConnectOnStartup: Flow<Boolean> =
    context.veilPreferencesDataStore.data.map { prefs ->
      prefs[Keys.AUTO_CONNECT_ON_STARTUP] ?: false
    }

  suspend fun setSelectedRegionId(regionId: String) {
    context.veilPreferencesDataStore.edit { prefs -> prefs[Keys.SELECTED_REGION_ID] = regionId }
  }

  suspend fun setAutoConnectOnStartup(enabled: Boolean) {
    context.veilPreferencesDataStore.edit { prefs ->
      prefs[Keys.AUTO_CONNECT_ON_STARTUP] = enabled
    }
  }
}
