package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConnectionStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalVeilColors
import java.util.Locale

@Composable
fun PowerShieldStage(
  status: ConnectionStatus,
  cipherName: String,
  elapsedSeconds: Long,
  onToggleClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val veilColors = LocalVeilColors.current
  val accentColor by
    animateColorAsState(
      targetValue =
        when (status) {
          ConnectionStatus.CONNECTED -> veilColors.protectedAccent
          ConnectionStatus.CONNECTING -> veilColors.connectingAccent
          ConnectionStatus.DISCONNECTED -> veilColors.idleAccent
        },
      animationSpec = tween(durationMillis = 280),
      label = "accentColor",
    )

  val containerColor by
    animateColorAsState(
      targetValue =
        when (status) {
          ConnectionStatus.CONNECTED -> veilColors.protectedContainer
          ConnectionStatus.CONNECTING -> veilColors.connectingContainer
          ConnectionStatus.DISCONNECTED -> veilColors.idleContainer
        },
      animationSpec = tween(durationMillis = 280),
      label = "containerColor",
    )

  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val buttonScale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.94f else 1f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
      label = "buttonScale",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "shieldPulse")
  val pulseProgress by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "pulseProgress",
    )

  val sweepRotation by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1600, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "sweepRotation",
    )

  val buttonContentDesc =
    when (status) {
      ConnectionStatus.DISCONNECTED -> stringResource(R.string.cd_power_button_connect)
      ConnectionStatus.CONNECTING -> stringResource(R.string.cd_power_button_connecting)
      ConnectionStatus.CONNECTED -> stringResource(R.string.cd_power_button_disconnect)
    }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accentColor.copy(alpha = if (status == ConnectionStatus.CONNECTED) 0.45f else 0.18f)),
    tonalElevation = 2.dp,
  ) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 20.dp)) {
      // Subtle atmospheric mesh art behind the hero orb
      Image(
        painter = painterResource(id = R.drawable.img_shield_backdrop_1796908050291),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.matchParentSize()
            .clip(MaterialTheme.shapes.large)
            .alpha(if (status == ConnectionStatus.CONNECTED) 0.34f else 0.18f),
      )

      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Automatic encryption pill
        Surface(
          shape = RoundedCornerShape(50),
          color = containerColor.copy(alpha = 0.88f),
          border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "$cipherName • Automatic",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Concentric animated orbital rings + tactile power button
        Box(
          modifier = Modifier.size(216.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val center = this.center
            val baseRadius = size.minDimension * 0.36f

            // Static subtle outer guide ring
            drawCircle(
              color = accentColor.copy(alpha = 0.16f),
              radius = size.minDimension * 0.46f,
              center = center,
              style = Stroke(width = 1.5.dp.toPx()),
            )

            if (status == ConnectionStatus.CONNECTED) {
              val expandingRadius = baseRadius + (size.minDimension * 0.13f * pulseProgress)
              drawCircle(
                color = accentColor.copy(alpha = (1f - pulseProgress) * 0.42f),
                radius = expandingRadius,
                center = center,
                style = Stroke(width = 2.5.dp.toPx()),
              )
            }

            if (status == ConnectionStatus.CONNECTING) {
              drawArc(
                color = accentColor,
                startAngle = sweepRotation,
                sweepAngle = 110f,
                useCenter = false,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
              )
            }
          }

          Surface(
            modifier =
              Modifier.size(154.dp)
                .scale(buttonScale)
                .minimumInteractiveComponentSize()
                .testTag("power_toggle_button")
                .semantics {
                  contentDescription = buttonContentDesc
                }
                .clip(CircleShape)
                .clickable(
                  interactionSource = interactionSource,
                  indication = androidx.compose.material3.ripple(bounded = true, color = accentColor),
                  role = Role.Button,
                  onClick = onToggleClick,
                ),
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = if (status == ConnectionStatus.CONNECTED) 14.dp else 6.dp,
            border = BorderStroke(2.dp, accentColor.copy(alpha = 0.72f)),
          ) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.radialGradient(
                      colors =
                        listOf(
                          accentColor.copy(alpha = if (status == ConnectionStatus.CONNECTED) 0.28f else 0.16f),
                          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
                        )
                    )
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Icon(
                  imageVector =
                    when (status) {
                      ConnectionStatus.CONNECTED -> Icons.Rounded.VerifiedUser
                      ConnectionStatus.CONNECTING -> Icons.Rounded.Shield
                      ConnectionStatus.DISCONNECTED -> Icons.Rounded.PowerSettingsNew
                    },
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text =
                    when (status) {
                      ConnectionStatus.DISCONNECTED -> stringResource(R.string.action_connect)
                      ConnectionStatus.CONNECTING -> stringResource(R.string.action_connecting)
                      ConnectionStatus.CONNECTED -> stringResource(R.string.action_disconnect)
                    },
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(targetState = status, label = "statusText") { targetStatus ->
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text =
                when (targetStatus) {
                  ConnectionStatus.DISCONNECTED -> stringResource(R.string.status_unprotected)
                  ConnectionStatus.CONNECTING -> stringResource(R.string.status_connecting)
                  ConnectionStatus.CONNECTED -> stringResource(R.string.status_connected)
                },
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("connection_status_title"),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                when (targetStatus) {
                  ConnectionStatus.DISCONNECTED -> stringResource(R.string.status_unprotected_subtitle)
                  ConnectionStatus.CONNECTING -> stringResource(R.string.status_connecting_subtitle)
                  ConnectionStatus.CONNECTED -> stringResource(R.string.status_connected_subtitle)
                },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }

        if (status == ConnectionStatus.CONNECTED) {
          Spacer(modifier = Modifier.height(12.dp))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          ) {
            Text(
              text = formatDuration(elapsedSeconds),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.SemiBold,
                ),
              color = accentColor,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            )
          }
        }
      }
    }
  }
}

private fun formatDuration(totalSeconds: Long): String {
  val hours = totalSeconds / 3600
  val minutes = (totalSeconds % 3600) / 60
  val seconds = totalSeconds % 60
  return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
