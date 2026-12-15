package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SpeedSample
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoDataStyle
import com.example.util.RouterFormatters

@Composable
fun DemoModeBanner(
  onExitDemo: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = AmberUpload.copy(alpha = 0.16f),
    border = BorderStroke(1.dp, AmberUpload.copy(alpha = 0.45f)),
    shape = RoundedCornerShape(12.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.WarningAmber,
          contentDescription = "Demo preview indicator",
          tint = AmberUpload,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "DEMO PREVIEW — Simulated DS-3WR12C data",
          style = MaterialTheme.typography.labelMedium,
          color = AmberUpload,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      TextButton(
        onClick = onExitDemo,
        modifier = Modifier.testTag("exit_demo_button"),
      ) {
        Text("Exit", color = AmberUpload, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun StatusPillBadge(
  label: String,
  isOnline: Boolean,
  modifier: Modifier = Modifier,
) {
  val accent = if (isOnline) EmeraldOnline else CoralAlert
  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.4f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
      label = "pulseAlpha",
    )

  Surface(
    modifier = modifier,
    color = accent.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
    shape = RoundedCornerShape(50),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(8.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = if (isOnline) pulseAlpha else 1f))
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = accent,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun LiveThroughputChart(
  samples: List<SpeedSample>,
  modifier: Modifier = Modifier,
) {
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(148.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f))
        .padding(horizontal = 12.dp, vertical = 14.dp)
  ) {
    if (samples.size < 2) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "Collecting live telemetry...",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val maxVal =
          maxOf(
              samples.maxOf { maxOf(it.downKbps, it.upKbps) },
              64f,
            ) *
            1.15f

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        for (i in 1..3) {
          val y = h * (i / 4f)
          drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dashEffect,
          )
        }

        fun buildLinePath(selector: (SpeedSample) -> Float): Path {
          val path = Path()
          val stepX = w / (samples.size - 1).coerceAtLeast(1)
          samples.forEachIndexed { idx, s ->
            val x = idx * stepX
            val ratio = (selector(s) / maxVal).coerceIn(0f, 1f)
            val y = h - (ratio * (h - 8f)) - 4f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
          }
          return path
        }

        fun buildFillPath(linePath: Path): Path {
          return Path().apply {
            addPath(linePath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
          }
        }

        val downPath = buildLinePath { it.downKbps }
        val upPath = buildLinePath { it.upKbps }

        drawPath(
          path = buildFillPath(downPath),
          brush =
            Brush.verticalGradient(
              colors = listOf(CyanTelemetry.copy(alpha = 0.28f), Color.Transparent),
              startY = 0f,
              endY = h,
            ),
        )
        drawPath(
          path = buildFillPath(upPath),
          brush =
            Brush.verticalGradient(
              colors = listOf(AmberUpload.copy(alpha = 0.16f), Color.Transparent),
              startY = 0f,
              endY = h,
            ),
        )

        drawPath(
          path = downPath,
          color = CyanTelemetry,
          style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
          path = upPath,
          color = AmberUpload,
          style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }
    }
  }
}

@Composable
fun TelemetryKeyValueRow(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  Row(
    modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.width(12.dp))
    Text(
      text = value.ifBlank { "—" },
      style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun WifiQrDialog(
  title: String,
  ssid: String,
  password: String,
  securityMode: String,
  onDismiss: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  val payload =
    remember(ssid, password, securityMode) {
      RouterFormatters.buildWifiQrPayload(ssid, password, securityMode)
    }
  val qrBitmap = remember(payload) { RouterFormatters.generateQrBitmap(payload, 520) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.QrCode2,
            contentDescription = "Wi-Fi QR code",
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(8.dp))
          Text(title, style = MaterialTheme.typography.titleLarge)
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = "Close QR dialog")
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (qrBitmap != null) {
          Surface(
            color = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.padding(vertical = 8.dp),
          ) {
            Image(
              bitmap = qrBitmap,
              contentDescription = "Wi-Fi QR code for $ssid",
              modifier = Modifier.size(210.dp).padding(12.dp),
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        Text(
          text = ssid,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = if (password.isEmpty()) "Open Network" else "Password: $password",
          style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        if (password.isNotEmpty()) {
          OutlinedButton(
            onClick = { clipboard.setText(AnnotatedString(password)) },
            modifier = Modifier.testTag("copy_wifi_password_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = "Copy password",
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Copy Password")
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = onDismiss, modifier = Modifier.testTag("qr_done_button")) {
        Text("Done")
      }
    },
  )
}
