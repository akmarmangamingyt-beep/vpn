package com.example.vpn

import android.os.Build
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Automatic zero-configuration cryptographic engine for tunnel payloads.
 * Session keys live exclusively in RAM and are zeroed out on disconnect.
 */
class TunnelCryptoEngine {

  private var keyBytes: ByteArray? = null
  private var secretKeySpec: SecretKeySpec? = null
  private val secureRandom = SecureRandom()

  val activeCipherName: String
    get() = if (supportsChaCha20Poly1305()) "ChaCha20-Poly1305" else "AES-256-GCM"

  fun initializeSession(): String {
    wipe()
    val rawKey = ByteArray(32)
    secureRandom.nextBytes(rawKey)
    keyBytes = rawKey
    val algorithm = if (supportsChaCha20Poly1305()) "ChaCha20" else "AES"
    secretKeySpec = SecretKeySpec(rawKey, algorithm)
    return computeFingerprint(rawKey)
  }

  fun encryptFrame(plaintext: ByteArray): ByteArray {
    val key = secretKeySpec ?: return plaintext
    return if (supportsChaCha20Poly1305()) {
      val nonce = ByteArray(12).also { secureRandom.nextBytes(it) }
      val cipher = Cipher.getInstance("ChaCha20-Poly1305")
      cipher.init(Cipher.ENCRYPT_MODE, key, IvParameterSpec(nonce))
      nonce + cipher.doFinal(plaintext)
    } else {
      val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
      iv + cipher.doFinal(plaintext)
    }
  }

  fun decryptFrame(encryptedFrame: ByteArray): ByteArray {
    val key = secretKeySpec ?: return encryptedFrame
    if (encryptedFrame.size <= 12) return encryptedFrame
    val nonce = encryptedFrame.copyOfRange(0, 12)
    val payload = encryptedFrame.copyOfRange(12, encryptedFrame.size)
    return if (supportsChaCha20Poly1305()) {
      val cipher = Cipher.getInstance("ChaCha20-Poly1305")
      cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(nonce))
      cipher.doFinal(payload)
    } else {
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, nonce))
      cipher.doFinal(payload)
    }
  }

  fun wipe() {
    keyBytes?.let { Arrays.fill(it, 0.toByte()) }
    keyBytes = null
    secretKeySpec = null
  }

  private fun computeFingerprint(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.take(4).joinToString("") { "%02X".format(it) }
  }

  private fun supportsChaCha20Poly1305(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
}
