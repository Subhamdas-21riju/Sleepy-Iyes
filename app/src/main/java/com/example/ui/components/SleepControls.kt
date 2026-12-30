package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.TrackingMode
import com.example.model.TrackingState
import com.example.ui.theme.NocturneOutline
import com.example.ui.theme.NocturneSurface
import com.example.ui.theme.NocturneSurfaceElevated
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary
import com.example.ui.theme.StageAwakeColor
import com.example.ui.theme.StageDeepColor
import com.example.ui.theme.StageRemColor

@Composable
fun TrackingHeroButton(
  trackingState: TrackingState,
  trackingMode: TrackingMode,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isActive =
    trackingState == TrackingState.TRACKING ||
      trackingState == TrackingState.MONITORING_FOR_SLEEP
  val isBusy = trackingState == TrackingState.SYNCING

  val infiniteTransition = rememberInfiniteTransition(label = "halo_pulse")
  val pulseScale by
    infiniteTransition.animateFloat(
      initialValue = 1.0f,
      targetValue = 1.14f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulse_scale",
    )

  val ringColor by
    animateColorAsState(
      targetValue =
        when (trackingState) {
          TrackingState.TRACKING -> StageRemColor
          TrackingState.MONITORING_FOR_SLEEP -> StageDeepColor
          TrackingState.SYNCING -> StageAwakeColor
          TrackingState.IDLE -> StageDeepColor
        },
      label = "ring_color",
    )

  Box(
    modifier = modifier.size(188.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Outer breathing halo when active
    Box(
      modifier =
        Modifier
          .size(172.dp)
          .scale(if (isActive) pulseScale else 1f)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              colors =
                listOf(
                  ringColor.copy(alpha = if (isActive) 0.34f else 0.14f),
                  Color.Transparent,
                )
            )
          )
    )

    Surface(
      onClick = { if (!isBusy) onClick() },
      enabled = !isBusy,
      shape = CircleShape,
      color = NocturneSurfaceElevated,
      border =
        BorderStroke(
          width = 2.dp,
          brush =
            Brush.linearGradient(
              colors =
                if (isActive) {
                  listOf(StageAwakeColor.copy(alpha = 0.85f), StageRemColor)
                } else {
                  listOf(StageRemColor, StageDeepColor)
                }
            ),
        ),
      tonalElevation = 6.dp,
      modifier = Modifier.size(146.dp).testTag("start_stop_tracking_button"),
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(12.dp),
      ) {
        Icon(
          imageVector = if (isActive) Icons.Rounded.Stop else Icons.Rounded.Bedtime,
          contentDescription = if (isActive) "Stop sleep tracking" else "Start sleep tracking",
          tint = if (isActive) StageAwakeColor else StageRemColor,
          modifier = Modifier.size(38.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text =
            when (trackingState) {
              TrackingState.IDLE ->
                if (trackingMode == TrackingMode.AUTO) "Arm Auto" else "Start Sleep"
              TrackingState.MONITORING_FOR_SLEEP -> "Stop Monitor"
              TrackingState.TRACKING -> "Wake Up"
              TrackingState.SYNCING -> "Syncing..."
            },
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = NocturneTextPrimary,
        )
      }
    }
  }
}

@Composable
fun ModeSegmentedPill(
  selectedMode: TrackingMode,
  enabled: Boolean,
  onModeSelected: (TrackingMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = NocturneSurface,
    shape = RoundedCornerShape(50),
    border = BorderStroke(1.dp, NocturneOutline),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      ModePillOption(
        title = "Auto Mode",
        subtitle = "10m stillness",
        icon = Icons.Rounded.AutoAwesome,
        selected = selectedMode == TrackingMode.AUTO,
        enabled = enabled,
        onClick = { onModeSelected(TrackingMode.AUTO) },
        modifier = Modifier.weight(1f).testTag("mode_auto_button"),
      )
      ModePillOption(
        title = "Manual Mode",
        subtitle = "Instant start",
        icon = Icons.Rounded.TouchApp,
        selected = selectedMode == TrackingMode.MANUAL,
        enabled = enabled,
        onClick = { onModeSelected(TrackingMode.MANUAL) },
        modifier = Modifier.weight(1f).testTag("mode_manual_button"),
      )
    }
  }
}

@Composable
private fun ModePillOption(
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor by
    animateColorAsState(
      targetValue = if (selected) StageDeepColor.copy(alpha = 0.42f) else Color.Transparent,
      label = "pill_bg",
    )
  val borderColor by
    animateColorAsState(
      targetValue = if (selected) StageRemColor.copy(alpha = 0.65f) else Color.Transparent,
      label = "pill_border",
    )

  Surface(
    color = bgColor,
    shape = RoundedCornerShape(50),
    border = if (selected) BorderStroke(1.dp, borderColor) else null,
    modifier =
      modifier
        .heightIn(min = 52.dp)
        .clip(RoundedCornerShape(50))
        .clickable(enabled = enabled, onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) StageRemColor else NocturneTextSecondary,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = if (selected) NocturneTextPrimary else NocturneTextSecondary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = NocturneTextSecondary.copy(alpha = 0.8f),
        )
      }
    }
  }
}
