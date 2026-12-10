package com.example.model

enum class ConnectionStatus {
  DISCONNECTED,
  CONNECTING,
  CONNECTED,
}

data class VpnRegion(
  val id: String,
  val country: String,
  val city: String,
  val flagEmoji: String,
  val virtualExitIp: String,
  val tunnelAddress: String,
  val probeHost: String,
  val probePort: Int,
  val isFastestAuto: Boolean = false,
) {
  val displayName: String
    get() = if (isFastestAuto) country else "$country — $city"
}

object VpnRegions {
  val FastestAuto =
    VpnRegion(
      id = "fastest",
      country = "Fastest Location",
      city = "Automatic",
      flagEmoji = "⚡",
      virtualExitIp = "198.51.100.14",
      tunnelAddress = "10.8.0.2",
      probeHost = "1.1.1.1",
      probePort = 443,
      isFastestAuto = true,
    )

  val FixedRegions: List<VpnRegion> =
    listOf(
      VpnRegion(
        id = "us-nyc",
        country = "United States",
        city = "New York",
        flagEmoji = "🇺🇸",
        virtualExitIp = "198.51.100.14",
        tunnelAddress = "10.8.0.2",
        probeHost = "1.1.1.1",
        probePort = 443,
      ),
      VpnRegion(
        id = "uk-lon",
        country = "United Kingdom",
        city = "London",
        flagEmoji = "🇬🇧",
        virtualExitIp = "198.51.100.42",
        tunnelAddress = "10.8.1.2",
        probeHost = "1.0.0.1",
        probePort = 443,
      ),
      VpnRegion(
        id = "de-fra",
        country = "Germany",
        city = "Frankfurt",
        flagEmoji = "🇩🇪",
        virtualExitIp = "203.0.113.28",
        tunnelAddress = "10.8.2.2",
        probeHost = "9.9.9.9",
        probePort = 443,
      ),
      VpnRegion(
        id = "jp-tok",
        country = "Japan",
        city = "Tokyo",
        flagEmoji = "🇯🇵",
        virtualExitIp = "203.0.113.77",
        tunnelAddress = "10.8.3.2",
        probeHost = "8.8.8.8",
        probePort = 443,
      ),
      VpnRegion(
        id = "sg-sin",
        country = "Singapore",
        city = "Marina",
        flagEmoji = "🇸🇬",
        virtualExitIp = "192.0.2.91",
        tunnelAddress = "10.8.4.2",
        probeHost = "8.8.4.4",
        probePort = 443,
      ),
    )

  val All: List<VpnRegion> = listOf(FastestAuto) + FixedRegions

  fun findById(id: String): VpnRegion = All.firstOrNull { it.id == id } ?: FastestAuto
}

data class VpnSessionTelemetry(
  val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
  val selectedRegion: VpnRegion = VpnRegions.FastestAuto,
  val resolvedRegion: VpnRegion = VpnRegions.FixedRegions.first(),
  val connectedSinceMs: Long? = null,
  val visibleIp: String = "Detecting…",
  val maskedIp: String = VpnRegions.FixedRegions.first().virtualExitIp,
  val latencyMs: Int? = null,
  val bytesIn: Long = 0L,
  val bytesOut: Long = 0L,
  val cipherName: String = "ChaCha20-Poly1305",
  val ephemeralKeyFingerprint: String? = null,
  val leakProtectionActive: Boolean = false,
  val errorMessage: String? = null,
)
