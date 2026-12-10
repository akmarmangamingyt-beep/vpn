package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.VpnRegion
import com.example.model.VpnRegions
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalVeilColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegionPickerSheet(
  selectedRegionId: String,
  regionLatencies: Map<String, Int>,
  onSelectRegion: (VpnRegion) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val veilColors = LocalVeilColors.current

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding(),
    ) {
      Text(
        text = stringResource(R.string.sheet_regions_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.sheet_regions_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(16.dp))

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      ) {
        items(VpnRegions.All, key = { it.id }) { region ->
          val isSelected = region.id == selectedRegionId
          val bestAutoLatency = regionLatencies.values.minOrNull()
          val latency = if (region.isFastestAuto) bestAutoLatency else regionLatencies[region.id]

          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("region_row_${region.id}")
                .clip(MaterialTheme.shapes.medium)
                .clickable {
                  onSelectRegion(region)
                  onDismiss()
                },
            shape = MaterialTheme.shapes.medium,
            color =
              if (isSelected) veilColors.protectedContainer.copy(alpha = 0.55f)
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border =
              BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) veilColors.protectedAccent else veilColors.cardBorder,
              ),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = region.flagEmoji,
                fontSize = 24.sp,
              )
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = region.country,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = if (region.isFastestAuto) "Lowest-latency route" else region.city,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              if (latency != null) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Speed,
                      contentDescription = null,
                      tint = veilColors.protectedAccent,
                      modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "${latency} ms",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
                Spacer(modifier = Modifier.width(10.dp))
              } else {
                Text(
                  text = "Ready",
                  style =
                    MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(10.dp))
              }

              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Selected",
                  tint = veilColors.protectedAccent,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
