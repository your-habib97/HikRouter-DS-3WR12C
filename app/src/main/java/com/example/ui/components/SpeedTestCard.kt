package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.network.SpeedTestPhase
import com.example.data.network.SpeedTestState
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoDataStyle
import java.util.Locale

@Composable
fun SpeedTestCard(
  state: SpeedTestState,
  onStartTest: () -> Unit,
  onStopTest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val phaseLabel =
    when (state.phase) {
      SpeedTestPhase.IDLE -> "Ready"
      SpeedTestPhase.PING -> state.statusDetail ?: "Measuring Ping..."
      SpeedTestPhase.DOWNLOAD -> state.statusDetail ?: "Testing Download..."
      SpeedTestPhase.UPLOAD -> state.statusDetail ?: "Testing Upload..."
      SpeedTestPhase.COMPLETE -> "Complete"
      SpeedTestPhase.ERROR -> "Failed"
    }

  val phaseColor =
    when (state.phase) {
      SpeedTestPhase.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
      SpeedTestPhase.PING,
      SpeedTestPhase.DOWNLOAD -> CyanTelemetry
      SpeedTestPhase.UPLOAD -> AmberUpload
      SpeedTestPhase.COMPLETE -> EmeraldOnline
      SpeedTestPhase.ERROR -> CoralAlert
    }

  val isPulsingStage =
    state.phase == SpeedTestPhase.PING || state.phase == SpeedTestPhase.DOWNLOAD

  val animatedProgress by
    animateFloatAsState(
      targetValue = state.progress.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
      label = "speed_test_progress",
    )

  val pulseAlpha: Float
  val ringScale: Float
  val ringAlpha: Float
  val shimmerFraction: Float
  if (isPulsingStage) {
    val infiniteTransition = rememberInfiniteTransition(label = "speed_test_pulse")
    pulseAlpha =
      infiniteTransition
        .animateFloat(
          initialValue = 0.35f,
          targetValue = 1f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "pulse_alpha",
        )
        .value
    ringScale =
      infiniteTransition
        .animateFloat(
          initialValue = 0.75f,
          targetValue = 1.9f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "ring_scale",
        )
        .value
    ringAlpha =
      infiniteTransition
        .animateFloat(
          initialValue = 0.65f,
          targetValue = 0f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "ring_alpha",
        )
        .value
    shimmerFraction =
      infiniteTransition
        .animateFloat(
          initialValue = -0.25f,
          targetValue = 1.25f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 1350, easing = LinearEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "shimmer_fraction",
        )
        .value
  } else {
    pulseAlpha = 0f
    ringScale = 1f
    ringAlpha = 0f
    shimmerFraction = 0f
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Speed,
            contentDescription = "Internet speed test",
            tint = CyanTelemetry,
            modifier =
              Modifier
                .size(19.dp)
                .scale(if (isPulsingStage) 1f + (pulseAlpha * 0.08f) else 1f),
          )
          Spacer(Modifier.width(8.dp))
          Text("Internet Speed Test", style = MaterialTheme.typography.titleMedium)
        }
        Surface(
          shape = RoundedCornerShape(50),
          color =
            phaseColor.copy(
              alpha = if (isPulsingStage) 0.12f + (pulseAlpha * 0.10f) else 0.14f
            ),
          modifier = Modifier.testTag("speed_test_phase_badge"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
          ) {
            if (isPulsingStage) {
              Box(
                modifier = Modifier.size(12.dp),
                contentAlignment = Alignment.Center,
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(7.dp)
                      .scale(ringScale)
                      .alpha(ringAlpha)
                      .background(phaseColor, CircleShape)
                )
                Box(
                  modifier =
                    Modifier
                      .size(6.dp)
                      .alpha(0.55f + (pulseAlpha * 0.45f))
                      .background(phaseColor, CircleShape)
                )
              }
              Spacer(Modifier.width(5.dp))
            }
            Text(
              text = phaseLabel,
              style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
              color = phaseColor,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SpeedMetricTile(
          label = "Ping",
          value = state.pingMs?.let { "$it ms" } ?: "—",
          icon = Icons.Filled.NetworkPing,
          accent = EmeraldOnline,
          isPulsing = state.phase == SpeedTestPhase.PING,
          pulseFraction = pulseAlpha,
          modifier = Modifier.weight(0.8f).testTag("speed_metric_ping"),
        )
        SpeedMetricTile(
          label = "Download",
          value = formatMbps(state.downloadMbps, state.phase == SpeedTestPhase.COMPLETE),
          icon = Icons.Filled.ArrowDownward,
          accent = CyanTelemetry,
          isPulsing = state.phase == SpeedTestPhase.DOWNLOAD,
          pulseFraction = pulseAlpha,
          modifier = Modifier.weight(1.1f).testTag("speed_metric_download"),
        )
        SpeedMetricTile(
          label = "Upload",
          value = formatMbps(state.uploadMbps, state.phase == SpeedTestPhase.COMPLETE),
          icon = Icons.Filled.ArrowUpward,
          accent = AmberUpload,
          isPulsing = false,
          pulseFraction = 0f,
          isFocused = state.phase == SpeedTestPhase.UPLOAD,
          modifier = Modifier.weight(1.1f).testTag("speed_metric_upload"),
        )
      }

      if (state.isRunning) {
        PulsingProgressBar(
          progress = animatedProgress,
          color = phaseColor,
          isPulsing = isPulsingStage,
          pulseFraction = pulseAlpha,
          shimmerFraction = shimmerFraction,
          modifier = Modifier.fillMaxWidth().testTag("speed_test_progress_bar"),
        )
      }

      if (state.phase == SpeedTestPhase.ERROR && !state.errorMessage.isNullOrBlank()) {
        Text(
          text = state.errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = CoralAlert,
        )
      }

      Button(
        onClick = if (state.isRunning) onStopTest else onStartTest,
        colors =
          if (state.isRunning) ButtonDefaults.buttonColors(containerColor = CoralAlert)
          else ButtonDefaults.buttonColors(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("speed_test_action_button"),
      ) {
        Icon(
          imageVector = if (state.isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text =
            when {
              state.isRunning -> "Stop Test"
              state.phase == SpeedTestPhase.COMPLETE -> "Run Speed Test Again"
              else -> "Run Speed Test"
            },
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}

@Composable
private fun PulsingProgressBar(
  progress: Float,
  color: Color,
  isPulsing: Boolean,
  pulseFraction: Float,
  shimmerFraction: Float,
  modifier: Modifier = Modifier,
) {
  val clampedProgress = progress.coerceIn(0f, 1f)
  val trackColor = color.copy(alpha = if (isPulsing) 0.14f + (pulseFraction * 0.08f) else 0.16f)

  Box(
    modifier = modifier.height(10.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (isPulsing) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.06f + (pulseFraction * 0.12f)))
      )
    }
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(50)),
    ) {
      LinearProgressIndicator(
        progress = { clampedProgress },
        modifier = Modifier.fillMaxSize(),
        color = color,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round,
      )
      if (isPulsing && clampedProgress > 0.02f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val fillWidth = size.width * clampedProgress
          val beamWidth = size.width * 0.24f
          val centerX = fillWidth * shimmerFraction
          val brush =
            Brush.linearGradient(
              colors =
                listOf(
                  Color.Transparent,
                  Color.White.copy(alpha = 0.35f + (pulseFraction * 0.25f)),
                  Color.Transparent,
                ),
              start = Offset(centerX - beamWidth / 2f, 0f),
              end = Offset(centerX + beamWidth / 2f, 0f),
            )
          drawRect(
            brush = brush,
            topLeft = Offset.Zero,
            size = size.copy(width = fillWidth),
          )
        }
      }
    }
  }
}

@Composable
private fun SpeedMetricTile(
  label: String,
  value: String,
  icon: ImageVector,
  accent: Color,
  isPulsing: Boolean,
  pulseFraction: Float,
  isFocused: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val bgAlpha =
    when {
      isPulsing -> 0.09f + (pulseFraction * 0.10f)
      isFocused -> 0.14f
      else -> 0.09f
    }
  val borderAlpha =
    when {
      isPulsing -> 0.28f + (pulseFraction * 0.54f)
      isFocused -> 0.58f
      else -> 0.28f
    }
  val borderWidth = if (isPulsing || isFocused) 1.5.dp else 1.dp

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = accent.copy(alpha = bgAlpha),
    border = BorderStroke(borderWidth, accent.copy(alpha = borderAlpha)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = accent,
          modifier =
            Modifier
              .size(13.dp)
              .scale(if (isPulsing) 0.96f + (pulseFraction * 0.20f) else 1f),
        )
        Spacer(Modifier.width(4.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = accent,
          maxLines = 1,
          softWrap = false,
        )
      }
      Text(
        text = value,
        style = MonoDataStyle.copy(
          fontSize = MaterialTheme.typography.titleSmall.fontSize,
          fontWeight = FontWeight.Bold,
        ),
        color =
          MaterialTheme.colorScheme.onSurface.copy(
            alpha = if (isPulsing) 0.72f + (pulseFraction * 0.28f) else 1f
          ),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private fun formatMbps(mbps: Double, showZero: Boolean): String {
  if (!showZero && mbps <= 0.0) return "—"
  return String.format(Locale.US, "%.1f Mbps", mbps)
}

