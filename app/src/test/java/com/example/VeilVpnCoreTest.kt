package com.example

import com.example.model.ConnectionStatus
import com.example.model.VpnRegions
import com.example.vpn.TunnelCryptoEngine
import com.example.vpn.VpnStateHolder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VeilVpnCoreTest {

  @Test
  fun cryptoEngineEncryptsDecryptsAndWipesEphemeralKey() {
    val engine = TunnelCryptoEngine()
    val fingerprint = engine.initializeSession()
    assertEquals(8, fingerprint.length)

    val payload = "veil-encrypted-tunnel-packet".encodeToByteArray()
    val encrypted = engine.encryptFrame(payload)
    assertFalse(encrypted.contentEquals(payload))

    val decrypted = engine.decryptFrame(encrypted)
    assertArrayEquals(payload, decrypted)

    engine.wipe()
    val postWipe = engine.encryptFrame(payload)
    assertArrayEquals(payload, postWipe)
  }

  @Test
  fun stateHolderTransitionsCleanlyBetweenStates() {
    val region = VpnRegions.findById("de-fra")
    VpnStateHolder.setConnecting(
      selected = region,
      resolved = region,
      cipherName = "ChaCha20-Poly1305",
    )
    assertEquals(ConnectionStatus.CONNECTING, VpnStateHolder.telemetry.value.status)

    VpnStateHolder.setConnected(
      selected = region,
      resolved = region,
      cipherName = "ChaCha20-Poly1305",
      keyFingerprint = "A1B2C3D4",
      latencyMs = 42,
    )
    val connected = VpnStateHolder.telemetry.value
    assertEquals(ConnectionStatus.CONNECTED, connected.status)
    assertEquals("203.0.113.28", connected.maskedIp)
    assertTrue(connected.leakProtectionActive)
    assertNotNull(connected.ephemeralKeyFingerprint)

    VpnStateHolder.setDisconnected()
    val disconnected = VpnStateHolder.telemetry.value
    assertEquals(ConnectionStatus.DISCONNECTED, disconnected.status)
    assertFalse(disconnected.leakProtectionActive)
    assertNull(disconnected.ephemeralKeyFingerprint)
  }

  @Test
  fun vpnViewModelExposesSingleApplicationConstructor() {
    val ctor = com.example.ui.VpnViewModel::class.java.getConstructor(android.app.Application::class.java)
    assertNotNull(ctor)
  }
}
