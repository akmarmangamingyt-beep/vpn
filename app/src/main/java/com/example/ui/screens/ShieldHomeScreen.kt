package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ConnectionStatus
import com.example.model.VpnRegion
import com.example.ui.VpnUiState
import com.example.ui.components.PowerShieldStage
import com.example.ui.components.RegionPickerSheet
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalVeilColors

@Composable
fun ShieldHomeScreen(
  uiState: VpnUiState,
  widthSizeClass: WindowWidthSizeClass,
  onToggleConnection: () -> Unit,
  onSelectRegion: (VpnRegion) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showRegionSheet by rememberSaveable { mutableStateOf(false) }
  val telemetry = uiState.telemetry
  val isExpanded = widthSizeClass != WindowWidthSizeClass.Compact

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    if (isExpanded) {
      Row(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 1040.dp)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Column(
          modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        ) {
          ShieldHeader(status = telemetry.status)
          Spacer(modifier = Modifier.height(16.dp))
          PowerShieldStage(
            status = telemetry.status,
            cipherName = telemetry.cipherName,
            elapsedSeconds = uiState.elapsedSeconds,
            onToggleClick = onToggleConnection,
          )
        }

        Column(
          modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Spacer(modifier = Modifier.height(40.dp))
          ServerLocationCard(
            selectedRegion = telemetry.selectedRegion,
            resolvedRegion = telemetry.resolvedRegion,
            latencyMs =
              telemetry.latencyMs
                ?: uiState.regionLatencies[telemetry.resolvedRegion.id],
            onClick = { showRegionSheet = true },
          )
          PrivacyMetricsCard(uiState = uiState)
        }
      }
    } else {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 560.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        ShieldHeader(status = telemetry.status)

        PowerShieldStage(
          status = telemetry.status,
          cipherName = telemetry.cipherName,
          elapsedSeconds = uiState.elapsedSeconds,
          onToggleClick = onToggleConnection,
        )

        ServerLocationCard(
          selectedRegion = telemetry.selectedRegion,
          resolvedRegion = telemetry.resolvedRegion,
          latencyMs =
            telemetry.latencyMs
              ?: uiState.regionLatencies[telemetry.resolvedRegion.id],
          onClick = { showRegionSheet = true },
        )

        PrivacyMetricsCard(uiState = uiState)
      }
    }
  }

  if (showRegionSheet) {
    RegionPickerSheet(
      selectedRegionId = uiState.selectedRegionId,
      regionLatencies = uiState.regionLatencies,
      onSelectRegion = onSelectRegion,
      onDismiss = { showRegionSheet = false },
    )
  }
}

@Composable
private fun ShieldHeader(status: ConnectionStatus) {
  val veilColors = LocalVeilColors.current
  val isProtected = status == ConnectionStatus.CONNECTED

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = veilColors.protectedContainer,
        border = BorderStroke(1.dp, veilColors.protectedAccent.copy(alpha = 0.4f)),
      ) {
        Icon(
          imageVector = Icons.Rounded.Shield,
          contentDescription = null,
          tint = veilColors.protectedAccent,
          modifier = Modifier.padding(7.dp).size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    Surface(
      shape = RoundedCornerShape(50),
      color =
        if (isProtected) veilColors.protectedContainer
        else MaterialTheme.colorScheme.surfaceVariant,
      border =
        BorderStroke(
          1.dp,
          if (isProtected) veilColors.protectedAccent.copy(alpha = 0.45f)
          else veilColors.cardBorder,
        ),
    ) {
      Text(
        text = if (isProtected) "NO LOGS • ACTIVE" else "ZERO-LOG READY",
        style = MaterialTheme.typography.labelSmall,
        color =
          if (isProtected) veilColors.onProtectedContainer
          else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      )
    }
  }
}

@Composable
private fun ServerLocationCard(
  selectedRegion: VpnRegion,
  resolvedRegion: VpnRegion,
  latencyMs: Int?,
  onClick: () -> Unit,
) {
  val veilColors = LocalVeilColors.current

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .testTag("region_selector_card")
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onClick),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, veilColors.cardBorder),
    tonalElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (selectedRegion.isFastestAuto) resolvedRegion.flagEmoji else selectedRegion.flagEmoji,
        fontSize = 26.sp,
      )
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.label_server_location),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text =
            if (selectedRegion.isFastestAuto) "Fastest (${resolvedRegion.city})"
            else selectedRegion.displayName,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (latencyMs != null) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = veilColors.protectedContainer.copy(alpha = 0.65f),
        ) {
          Text(
            text = "$latencyMs ms",
            style = MaterialTheme.typography.labelSmall,
            color = veilColors.onProtectedContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
      }

      Text(
        text = stringResource(R.string.label_switch_region),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.secondary,
      )
      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = stringResource(R.string.cd_region_picker),
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun PrivacyMetricsCard(uiState: VpnUiState) {
  val telemetry = uiState.telemetry
  val veilColors = LocalVeilColors.current
  val isConnected = telemetry.status == ConnectionStatus.CONNECTED

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, veilColors.cardBorder),
    tonalElevation = 1.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // IP Masking row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Public,
          contentDescription = null,
          tint = if (isConnected) veilColors.protectedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (isConnected) stringResource(R.string.label_masked_ip)
              else stringResource(R.string.label_visible_ip),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          AnimatedContent(targetState = isConnected, label = "ipValue") { protected ->
            Text(
              text = if (protected) telemetry.maskedIp else telemetry.visibleIp,
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.SemiBold,
                ),
              color =
                if (protected) veilColors.protectedAccent
                else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("ip_address_value"),
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color =
            if (isConnected) veilColors.protectedContainer
            else MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = if (isConnected) "MASKED" else "EXPOSED",
            style = MaterialTheme.typography.labelSmall,
            color =
              if (isConnected) veilColors.onProtectedContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      // Leak Guard + No-Logs summary row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CompactGuardTile(
          icon = Icons.Rounded.Dns,
          label = stringResource(R.string.label_leak_guard),
          value =
            if (isConnected) stringResource(R.string.value_leak_active)
            else stringResource(R.string.value_leak_ready),
          active = isConnected,
          modifier = Modifier.weight(1f),
        )
        CompactGuardTile(
          icon = Icons.Rounded.Memory,
          label = stringResource(R.string.label_no_logs),
          value =
            if (isConnected && telemetry.ephemeralKeyFingerprint != null)
              "RAM • ${telemetry.ephemeralKeyFingerprint}"
            else stringResource(R.string.value_no_logs_ram),
          active = isConnected,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun CompactGuardTile(
  icon: ImageVector,
  label: String,
  value: String,
  active: Boolean,
  modifier: Modifier = Modifier,
) {
  val veilColors = LocalVeilColors.current
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border =
      BorderStroke(
        1.dp,
        if (active) veilColors.protectedAccent.copy(alpha = 0.35f) else veilColors.cardBorder,
      ),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (active) veilColors.protectedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = value,
        style =
          MaterialTheme.typography.labelLarge.copy(
            fontFamily = if (active) JetBrainsMonoFamily else MaterialTheme.typography.labelLarge.fontFamily,
          ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
