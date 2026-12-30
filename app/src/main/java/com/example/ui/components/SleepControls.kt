package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.TrackingMode
import com.example.model.TrackingState

/**
 * Material 3 Expressive morphing hero action button:
 * Soft circle when idle, morphing smoothly into a rounded squircle with a gentle
 * tonal breathing halo while actively tracking or monitoring.
 */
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

  val cornerRadius by
    animateDpAsState(
      targetValue = if (isActive) 38.dp else 76.dp,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f),
      label = "hero_shape_morph",
    )

  val containerColor by
    animateColorAsState(
      targetValue =
        when (trackingState) {
          TrackingState.IDLE -> MaterialTheme.colorScheme.primaryContainer
          TrackingState.MONITORING_FOR_SLEEP -> MaterialTheme.colorScheme.secondaryContainer
          TrackingState.TRACKING -> MaterialTheme.colorScheme.tertiaryContainer
          TrackingState.SYNCING -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
      label = "hero_container",
    )

  val contentColor by
    animateColorAsState(
      targetValue =
        when (trackingState) {
          TrackingState.IDLE -> MaterialTheme.colorScheme.onPrimaryContainer
          TrackingState.MONITORING_FOR_SLEEP -> MaterialTheme.colorScheme.onSecondaryContainer
          TrackingState.TRACKING -> MaterialTheme.colorScheme.onTertiaryContainer
          TrackingState.SYNCING -> MaterialTheme.colorScheme.onSurfaceVariant
        },
      label = "hero_content",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "halo_pulse")
  val pulseScale by
    infiniteTransition.animateFloat(
      initialValue = 1.0f,
      targetValue = 1.15f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulse_scale",
    )

  Box(
    modifier = modifier.size(184.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (isActive) {
      Box(
        modifier =
          Modifier
            .size(164.dp)
            .scale(pulseScale)
            .clip(RoundedCornerShape(cornerRadius + 10.dp))
            .background(containerColor.copy(alpha = 0.35f))
      )
    } else {
      Box(
        modifier =
          Modifier
            .size(164.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f))
      )
    }

    Surface(
      onClick = { if (!isBusy) onClick() },
      enabled = !isBusy,
      shape = RoundedCornerShape(cornerRadius),
      color = containerColor,
      contentColor = contentColor,
      tonalElevation = 4.dp,
      shadowElevation = 6.dp,
      modifier = Modifier.size(148.dp).testTag("start_stop_tracking_button"),
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(12.dp),
      ) {
        Icon(
          imageVector = if (isActive) Icons.Rounded.Stop else Icons.Rounded.Bedtime,
          contentDescription = if (isActive) "Stop sleep tracking" else "Start sleep tracking",
          modifier = Modifier.size(36.dp),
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
        )
      }
    }
  }
}

/**
 * Official Material 3 SingleChoiceSegmentedButtonRow for switching between Auto and Manual mode.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeSegmentedPill(
  selectedMode: TrackingMode,
  enabled: Boolean,
  onModeSelected: (TrackingMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val modes =
    listOf(
      Triple(TrackingMode.AUTO, "Auto (10m still)", Icons.Rounded.AutoAwesome),
      Triple(TrackingMode.MANUAL, "Manual", Icons.Rounded.TouchApp),
    )

  SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
    modes.forEachIndexed { index, (mode, label, icon) ->
      val selected = selectedMode == mode
      SegmentedButton(
        selected = selected,
        enabled = enabled,
        onClick = { onModeSelected(mode) },
        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
        icon = {
          SegmentedButtonDefaults.Icon(
            active = selected,
            inactiveContent = {
              Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(SegmentedButtonDefaults.IconSize),
              )
            },
          )
        },
        colors =
          SegmentedButtonDefaults.colors(
            activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            activeBorderColor = Color.Transparent,
            inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
        modifier =
          Modifier.testTag(
            if (mode == TrackingMode.AUTO) "mode_auto_button" else "mode_manual_button"
          ),
        label = {
          Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
          )
        },
      )
    }
  }
}
