package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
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

enum class StatusBadgeKind {
  ONLINE,
  OFFLINE,
  AP_MODE,
  WISP_MODE,
  TRANSITIONING,
}

internal fun resolveStatusBadgeKind(
  isOnline: Boolean,
  operatingMode: String,
  isTransitioning: Boolean,
): StatusBadgeKind {
  if (isTransitioning) return StatusBadgeKind.TRANSITIONING
  return when (operatingMode.trim().lowercase()) {
    "ap" -> StatusBadgeKind.AP_MODE
    "wisp" -> if (isOnline) StatusBadgeKind.WISP_MODE else StatusBadgeKind.OFFLINE
    else -> if (isOnline) StatusBadgeKind.ONLINE else StatusBadgeKind.OFFLINE
  }
}

internal fun normalizeOperatingModeKey(rawMode: String): String =
  when (rawMode.trim().lowercase()) {
    "ap" -> "ap"
    "wisp" -> "wisp"
    "client+ap" -> "client+ap"
    else -> "router"
  }

internal const val MODE_SWITCH_PULSE_DURATION_MS = 2_400L

@Composable
fun StatusPillBadge(
  label: String,
  isOnline: Boolean,
  modifier: Modifier = Modifier,
  operatingMode: String = "disabled",
  isTransitioning: Boolean = false,
  transitionLabel: String? = null,
) {
  val modeKey = normalizeOperatingModeKey(operatingMode)
  var lastSeenMode by remember { mutableStateOf(modeKey) }
  var isModeBurstPulsing by remember { mutableStateOf(false) }

  LaunchedEffect(modeKey) {
    if (modeKey != lastSeenMode) {
      lastSeenMode = modeKey
      isModeBurstPulsing = true
      delay(MODE_SWITCH_PULSE_DURATION_MS)
      isModeBurstPulsing = false
    }
  }

  val isPulsingTransition = isTransitioning || isModeBurstPulsing
  val badgeKind = resolveStatusBadgeKind(isOnline, operatingMode, isTransitioning)
  val targetAccent =
    when (badgeKind) {
      StatusBadgeKind.TRANSITIONING -> CyanTelemetry
      StatusBadgeKind.AP_MODE -> CyanTelemetry
      StatusBadgeKind.WISP_MODE -> EmeraldOnline
      StatusBadgeKind.ONLINE -> EmeraldOnline
      StatusBadgeKind.OFFLINE -> CoralAlert
    }

  val accent by
    animateColorAsState(
      targetValue = targetAccent,
      animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
      label = "statusBadgeAccent",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "statusBadgePulse")
  val idlePulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.45f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "idlePulseAlpha",
    )
  val transitionRingProgress by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "transitionRingProgress",
    )
  val transitionDotScale by
    infiniteTransition.animateFloat(
      initialValue = 0.85f,
      targetValue = 1.24f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "transitionDotScale",
    )
  val transitionGlowWave by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "transitionGlowWave",
    )

  val displayLabel =
    when {
      isTransitioning && !transitionLabel.isNullOrBlank() -> transitionLabel
      badgeKind == StatusBadgeKind.AP_MODE -> "AP Mode Active"
      else -> label
    }

  val containerAlpha = if (isPulsingTransition) 0.14f + 0.12f * transitionGlowWave else 0.14f
  val borderAlpha = if (isPulsingTransition) 0.42f + 0.40f * transitionGlowWave else 0.4f
  val borderWidth = if (isPulsingTransition) (1f + 0.5f * transitionGlowWave).dp else 1.dp

  Surface(
    modifier =
      modifier
        .animateContentSize(
          animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        )
        .semantics { liveRegion = LiveRegionMode.Polite }
        .testTag("network_status_badge"),
    color = accent.copy(alpha = containerAlpha),
    border = BorderStroke(borderWidth, accent.copy(alpha = borderAlpha)),
    shape = RoundedCornerShape(50),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(14.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (isPulsingTransition) {
          Box(
            modifier =
              Modifier.size(8.dp)
                .graphicsLayer {
                  val s = 1f + 1.55f * transitionRingProgress
                  scaleX = s
                  scaleY = s
                  alpha = (1f - transitionRingProgress) * 0.65f
                }
                .clip(CircleShape)
                .background(accent)
          )
        }
        Box(
          modifier =
            Modifier.size(8.dp)
              .graphicsLayer {
                val s = if (isPulsingTransition) transitionDotScale else 1f
                scaleX = s
                scaleY = s
              }
              .clip(CircleShape)
              .background(
                accent.copy(
                  alpha =
                    when {
                      isPulsingTransition -> 0.85f + 0.15f * transitionGlowWave
                      isOnline || badgeKind == StatusBadgeKind.AP_MODE -> idlePulseAlpha
                      else -> 1f
                    }
                )
              )
        )
      }
      Spacer(Modifier.width(4.dp))
      AnimatedContent(
        targetState = displayLabel,
        transitionSpec = {
          (fadeIn(animationSpec = tween(260)) +
            slideInVertically(animationSpec = tween(260)) { it / 3 })
            .togetherWith(
              fadeOut(animationSpec = tween(180)) +
                slideOutVertically(animationSpec = tween(180)) { -it / 3 }
            )
        },
        label = "statusBadgeLabel",
      ) { text ->
        Text(
          text = text,
          style = MaterialTheme.typography.labelMedium,
          color = accent,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun OperatingModeStatusLabel(
  modeLabel: String,
  modeKey: String,
  isTransitioning: Boolean,
  modifier: Modifier = Modifier,
) {
  var lastSeenMode by remember { mutableStateOf(modeKey) }
  var isBurstPulsing by remember { mutableStateOf(false) }

  LaunchedEffect(modeKey) {
    if (modeKey != lastSeenMode) {
      lastSeenMode = modeKey
      isBurstPulsing = true
      delay(MODE_SWITCH_PULSE_DURATION_MS)
      isBurstPulsing = false
    }
  }

  val pulsing = isTransitioning || isBurstPulsing
  val targetColor =
    if (pulsing) CyanTelemetry else MaterialTheme.colorScheme.primary
  val accent by
    animateColorAsState(
      targetValue = targetColor,
      animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
      label = "modeLabelAccent",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "modeLabelPulse")
  val ringProgress by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(920, easing = FastOutSlowInEasing), RepeatMode.Restart),
      label = "modeLabelRing",
    )
  val dotScale by
    infiniteTransition.animateFloat(
      initialValue = 0.85f,
      targetValue = 1.25f,
      animationSpec = infiniteRepeatable(tween(580, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "modeLabelDot",
    )

  Row(
    modifier = modifier.animateContentSize().testTag("operating_mode_status_label"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(
      modifier = Modifier.size(12.dp),
      contentAlignment = Alignment.Center,
    ) {
      if (pulsing) {
        Box(
          modifier =
            Modifier.size(6.dp)
              .graphicsLayer {
                val s = 1f + 1.6f * ringProgress
                scaleX = s
                scaleY = s
                alpha = (1f - ringProgress) * 0.7f
              }
              .clip(CircleShape)
              .background(accent)
        )
      }
      Box(
        modifier =
          Modifier.size(6.dp)
            .graphicsLayer {
              val s = if (pulsing) dotScale else 1f
              scaleX = s
              scaleY = s
            }
            .clip(CircleShape)
            .background(accent)
      )
    }
    AnimatedContent(
      targetState = modeLabel,
      transitionSpec = {
        fadeIn(tween(240)).togetherWith(fadeOut(tween(180)))
      },
      label = "modeLabelText",
    ) { text ->
      Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = accent,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false,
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
