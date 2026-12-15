package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
      SpeedTestPhase.PING -> "Measuring Ping..."
      SpeedTestPhase.DOWNLOAD -> "Testing Download..."
      SpeedTestPhase.UPLOAD -> "Testing Upload..."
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
            modifier = Modifier.size(19.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text("Internet Speed Test", style = MaterialTheme.typography.titleMedium)
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = phaseColor.copy(alpha = 0.14f),
        ) {
          Text(
            text = phaseLabel,
            style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            color = phaseColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
          )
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
          modifier = Modifier.weight(0.8f),
        )
        SpeedMetricTile(
          label = "Download",
          value = formatMbps(state.downloadMbps, state.phase >= SpeedTestPhase.DOWNLOAD),
          icon = Icons.Filled.ArrowDownward,
          accent = CyanTelemetry,
          modifier = Modifier.weight(1.1f),
        )
        SpeedMetricTile(
          label = "Upload",
          value = formatMbps(state.uploadMbps, state.phase >= SpeedTestPhase.UPLOAD),
          icon = Icons.Filled.ArrowUpward,
          accent = AmberUpload,
          modifier = Modifier.weight(1.1f),
        )
      }

      if (state.isRunning) {
        LinearProgressIndicator(
          progress = { state.progress.coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().height(6.dp),
          color = phaseColor,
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
        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("speed_test_action_button"),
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
private fun SpeedMetricTile(
  label: String,
  value: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = accent.copy(alpha = 0.09f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(13.dp))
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
        color = MaterialTheme.colorScheme.onSurface,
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
