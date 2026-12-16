package com.example.ui.components

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SpeedSample
import com.example.data.prefs.ThroughputAnimationStyle
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoDataStyle
import com.example.util.RouterFormatters
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiveThroughputVisualizer(
  style: ThroughputAnimationStyle,
  samples: List<SpeedSample>,
  animatedDownKbps: Float,
  animatedUpKbps: Float,
  peakDownKbps: Float,
  peakUpKbps: Float,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(152.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f))
        .padding(horizontal = 12.dp, vertical = 12.dp)
        .testTag("throughput_visualizer_${style.storageKey}"),
  ) {
    AnimatedContent(
      targetState = style,
      transitionSpec = {
        (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
          fadeOut(tween(160))
      },
      label = "throughputStyleCrossfade",
    ) { activeStyle ->
      when (activeStyle) {
        ThroughputAnimationStyle.BEZIER_WAVE ->
          BezierWaveVisualizer(samples = samples, animatedDownKbps = animatedDownKbps, animatedUpKbps = animatedUpKbps)
        ThroughputAnimationStyle.EQUALIZER_BARS ->
          EqualizerBarsVisualizer(samples = samples)
        ThroughputAnimationStyle.DUAL_GAUGES ->
          DualSpeedGaugesVisualizer(
            downKbps = animatedDownKbps,
            upKbps = animatedUpKbps,
            peakDownKbps = peakDownKbps,
            peakUpKbps = peakUpKbps,
          )
        ThroughputAnimationStyle.RADAR_PULSE ->
          RadarPulseVisualizer(
            downKbps = animatedDownKbps,
            upKbps = animatedUpKbps,
            peakDownKbps = peakDownKbps,
          )
        ThroughputAnimationStyle.DATA_FLOW ->
          DataFlowStreamVisualizer(
            downKbps = animatedDownKbps,
            upKbps = animatedUpKbps,
          )
      }
    }
  }
}

@Composable
private fun BezierWaveVisualizer(
  samples: List<SpeedSample>,
  animatedDownKbps: Float,
  animatedUpKbps: Float,
) {
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  val infiniteTransition = rememberInfiniteTransition(label = "bezierBeacon")
  val beaconPulse by
    infiniteTransition.animateFloat(
      initialValue = 0.35f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "beaconPulse",
    )
  val standbyPhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = (2 * PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
      label = "standbyPhase",
    )

  if (samples.size < 2) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val midY = h * 0.56f
      val wavePath = Path()
      val steps = 36
      for (i in 0..steps) {
        val t = i / steps.toFloat()
        val x = w * t
        val y = midY + sin(t * 4f * PI.toFloat() + standbyPhase) * (h * 0.14f)
        if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
      }
      drawPath(
        path = wavePath,
        color = CyanTelemetry.copy(alpha = 0.55f),
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
    }
  } else {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val effectiveSamples =
        samples.dropLast(1) + samples.last().copy(downKbps = animatedDownKbps, upKbps = animatedUpKbps)
      val maxVal = maxOf(effectiveSamples.maxOf { maxOf(it.downKbps, it.upKbps) }, 64f) * 1.15f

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

      fun buildPoints(selector: (SpeedSample) -> Float): List<Offset> {
        val stepX = w / (effectiveSamples.size - 1).coerceAtLeast(1)
        return effectiveSamples.mapIndexed { idx, s ->
          val x = idx * stepX
          val ratio = (selector(s) / maxVal).coerceIn(0f, 1f)
          val y = h - (ratio * (h - 12f)) - 6f
          Offset(x, y)
        }
      }

      fun buildSmoothPath(points: List<Offset>): Path {
        val path = Path()
        if (points.isEmpty()) return path
        path.moveTo(points.first().x, points.first().y)
        for (i in 0 until points.lastIndex) {
          val p0 = points[i]
          val p1 = points[i + 1]
          val cx = (p0.x + p1.x) / 2f
          path.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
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

      val downPts = buildPoints { it.downKbps }
      val upPts = buildPoints { it.upKbps }
      val downPath = buildSmoothPath(downPts)
      val upPath = buildSmoothPath(upPts)

      drawPath(
        path = buildFillPath(downPath),
        brush =
          Brush.verticalGradient(
            colors = listOf(CyanTelemetry.copy(alpha = 0.30f), Color.Transparent),
            startY = 0f,
            endY = h,
          ),
      )
      drawPath(
        path = buildFillPath(upPath),
        brush =
          Brush.verticalGradient(
            colors = listOf(AmberUpload.copy(alpha = 0.18f), Color.Transparent),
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

      downPts.lastOrNull()?.let { tip ->
        drawCircle(
          color = CyanTelemetry.copy(alpha = 0.28f * beaconPulse),
          radius = (6f + 5f * beaconPulse).dp.toPx(),
          center = tip,
        )
        drawCircle(color = CyanTelemetry, radius = 3.8.dp.toPx(), center = tip)
      }
      upPts.lastOrNull()?.let { tip ->
        drawCircle(color = AmberUpload, radius = 3.2.dp.toPx(), center = tip)
      }
    }
  }
}

@Composable
private fun EqualizerBarsVisualizer(samples: List<SpeedSample>) {
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
  val infiniteTransition = rememberInfiniteTransition(label = "eqIdle")
  val idleSweep by
    infiniteTransition.animateFloat(
      initialValue = 0.25f,
      targetValue = 0.85f,
      animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
      label = "idleSweep",
    )

  Canvas(modifier = Modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    for (i in 1..3) {
      val y = h * (i / 4f)
      drawLine(
        color = gridColor,
        start = Offset(0f, y),
        end = Offset(w, y),
        strokeWidth = 1.dp.toPx(),
      )
    }

    val slots = 16
    val slotWidth = w / slots
    val barWidth = (slotWidth * 0.30f).coerceAtLeast(3.dp.toPx())
    val gap = (slotWidth * 0.08f).coerceAtLeast(1.5.dp.toPx())
    val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

    if (samples.isEmpty()) {
      for (i in 0 until slots) {
        val xCenter = i * slotWidth + slotWidth / 2f
        val barH = h * (0.14f + 0.10f * idleSweep * ((i % 3 + 1) / 3f))
        drawRoundRect(
          color = CyanTelemetry.copy(alpha = 0.35f),
          topLeft = Offset(xCenter - barWidth - gap / 2f, h - barH),
          size = Size(barWidth, barH),
          cornerRadius = corner,
        )
        drawRoundRect(
          color = AmberUpload.copy(alpha = 0.30f),
          topLeft = Offset(xCenter + gap / 2f, h - barH * 0.65f),
          size = Size(barWidth, barH * 0.65f),
          cornerRadius = corner,
        )
      }
    } else {
      val padded = samples.takeLast(slots)
      val maxVal = maxOf(padded.maxOf { maxOf(it.downKbps, it.upKbps) }, 64f) * 1.12f
      val startOffset = slots - padded.size

      padded.forEachIndexed { idx, s ->
        val slotIndex = startOffset + idx
        val xCenter = slotIndex * slotWidth + slotWidth / 2f
        val isNewest = idx == padded.lastIndex
        val downRatio = (s.downKbps / maxVal).coerceIn(0.05f, 1f)
        val upRatio = (s.upKbps / maxVal).coerceIn(0.04f, 1f)
        val downH = downRatio * (h - 6f)
        val upH = upRatio * (h - 6f)
        val alpha = if (isNewest) 1f else (0.45f + 0.45f * (idx.toFloat() / padded.size.coerceAtLeast(1)))

        drawRoundRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(CyanTelemetry.copy(alpha = alpha), CyanTelemetry.copy(alpha = alpha * 0.45f)),
              startY = h - downH,
              endY = h,
            ),
          topLeft = Offset(xCenter - barWidth - gap / 2f, h - downH),
          size = Size(barWidth, downH),
          cornerRadius = corner,
        )
        drawRoundRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(AmberUpload.copy(alpha = alpha), AmberUpload.copy(alpha = alpha * 0.45f)),
              startY = h - upH,
              endY = h,
            ),
          topLeft = Offset(xCenter + gap / 2f, h - upH),
          size = Size(barWidth, upH),
          cornerRadius = corner,
        )
      }
    }
  }
}

@Composable
private fun DualSpeedGaugesVisualizer(
  downKbps: Float,
  upKbps: Float,
  peakDownKbps: Float,
  peakUpKbps: Float,
) {
  val downCeiling = maxOf(peakDownKbps * 1.15f, downKbps * 1.25f, 512f)
  val upCeiling = maxOf(peakUpKbps * 1.15f, upKbps * 1.25f, 256f)
  val downTargetRatio = (downKbps / downCeiling).coerceIn(0f, 1f)
  val upTargetRatio = (upKbps / upCeiling).coerceIn(0f, 1f)

  val downSweep by
    animateFloatAsState(
      targetValue = downTargetRatio,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
      label = "downGaugeSweep",
    )
  val upSweep by
    animateFloatAsState(
      targetValue = upTargetRatio,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
      label = "upGaugeSweep",
    )

  Row(
    modifier = Modifier.fillMaxSize(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    GaugeDialCard(
      label = "DOWN",
      valueText = RouterFormatters.formatSpeedKbps(downKbps.toDouble()),
      ratio = downSweep,
      accent = CyanTelemetry,
      modifier = Modifier.weight(1f).fillMaxHeight(),
    )
    GaugeDialCard(
      label = "UP",
      valueText = RouterFormatters.formatSpeedKbps(upKbps.toDouble()),
      ratio = upSweep,
      accent = AmberUpload,
      modifier = Modifier.weight(1f).fillMaxHeight(),
    )
  }
}

@Composable
private fun GaugeDialCard(
  label: String,
  valueText: String,
  ratio: Float,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
      val diameter = minOf(size.width, size.height * 1.35f)
      val strokePx = 10.dp.toPx()
      val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter * 0.72f) / 2f)
      val arcSize = Size(diameter, diameter)

      drawArc(
        color = trackColor,
        startAngle = 150f,
        sweepAngle = 240f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )

      val activeSweep = (240f * ratio).coerceAtLeast(4f)
      drawArc(
        color = accent,
        startAngle = 150f,
        sweepAngle = activeSweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )

      val angleRad = (150f + activeSweep) * (PI / 180.0)
      val radius = diameter / 2f
      val center = Offset(topLeft.x + radius, topLeft.y + radius)
      val tip =
        Offset(
          center.x + (radius * cos(angleRad)).toFloat(),
          center.y + (radius * sin(angleRad)).toFloat(),
        )
      drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 3.5.dp.toPx(), center = tip)
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(top = 18.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = valueText,
        style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun RadarPulseVisualizer(
  downKbps: Float,
  upKbps: Float,
  peakDownKbps: Float,
) {
  val totalKbps = downKbps + upKbps
  val intensity = (totalKbps / maxOf(peakDownKbps, 512f)).coerceIn(0.18f, 1f)

  val infiniteTransition = rememberInfiniteTransition(label = "radarPulse")
  val wavePhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
      label = "radarWavePhase",
    )
  val sweepAngle by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
      label = "radarSweepAngle",
    )

  Row(
    modifier = Modifier.fillMaxSize(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val maxRadius = (minOf(size.width, size.height) / 2f) - 4.dp.toPx()

      for (ringIdx in 0..2) {
        val progress = (wavePhase + ringIdx / 3f) % 1f
        val r = maxRadius * progress
        val ringAlpha = (1f - progress) * (0.35f + 0.50f * intensity)
        drawCircle(
          color = CyanTelemetry.copy(alpha = ringAlpha),
          radius = r,
          center = center,
          style = Stroke(width = (1.5f + 1.5f * intensity).dp.toPx()),
        )
      }

      drawCircle(
        color = AmberUpload.copy(alpha = 0.25f + 0.4f * (upKbps / maxOf(peakDownKbps, 256f)).coerceIn(0f, 1f)),
        radius = maxRadius * 0.45f,
        center = center,
        style = Stroke(width = 1.6.dp.toPx()),
      )

      val angleRad = sweepAngle * (PI / 180.0)
      val end =
        Offset(
          center.x + (maxRadius * 0.92f * cos(angleRad)).toFloat(),
          center.y + (maxRadius * 0.92f * sin(angleRad)).toFloat(),
        )
      drawLine(
        brush = Brush.linearGradient(listOf(EmeraldOnline.copy(alpha = 0.85f), Color.Transparent), center, end),
        start = center,
        end = end,
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawCircle(color = EmeraldOnline, radius = 4.5.dp.toPx(), center = center)
    }

    Column(
      modifier = Modifier.padding(end = 6.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      horizontalAlignment = Alignment.End,
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = CyanTelemetry.copy(alpha = 0.14f),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(Modifier.size(7.dp).clip(CircleShape).background(CyanTelemetry))
          Spacer(Modifier.width(6.dp))
          Text(
            text = "RX ${RouterFormatters.formatSpeedKbps(downKbps.toDouble())}",
            style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = AmberUpload.copy(alpha = 0.14f),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(Modifier.size(7.dp).clip(CircleShape).background(AmberUpload))
          Spacer(Modifier.width(6.dp))
          Text(
            text = "TX ${RouterFormatters.formatSpeedKbps(upKbps.toDouble())}",
            style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun DataFlowStreamVisualizer(
  downKbps: Float,
  upKbps: Float,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "dataFlow")
  val flowPhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
      label = "dataFlowPhase",
    )

  val downActivity = (downKbps / 1024f).coerceIn(0.15f, 1f)
  val upActivity = (upKbps / 512f).coerceIn(0.12f, 1f)

  Column(
    modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
    verticalArrangement = Arrangement.SpaceEvenly,
  ) {
    DataFlowLane(
      label = "WAN -> Device (Download)",
      speedText = RouterFormatters.formatSpeedKbps(downKbps.toDouble()),
      accent = CyanTelemetry,
      phase = flowPhase,
      reverse = false,
      activity = downActivity,
    )
    DataFlowLane(
      label = "Device -> WAN (Upload)",
      speedText = RouterFormatters.formatSpeedKbps(upKbps.toDouble()),
      accent = AmberUpload,
      phase = flowPhase,
      reverse = true,
      activity = upActivity,
    )
  }
}

@Composable
private fun DataFlowLane(
  label: String,
  speedText: String,
  accent: Color,
  phase: Float,
  reverse: Boolean,
  activity: Float,
) {
  val railColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = speedText,
        style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
        color = accent,
        fontWeight = FontWeight.SemiBold,
      )
    }

    Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
      val y = size.height / 2f
      val w = size.width
      drawLine(
        color = railColor,
        start = Offset(0f, y),
        end = Offset(w, y),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
      )

      val packetCount = 5
      for (i in 0 until packetCount) {
        val raw = (phase + i / packetCount.toFloat()) % 1f
        val t = if (reverse) 1f - raw else raw
        val x = w * t
        val packetLen = (14f + 16f * activity).dp.toPx()
        val halfLen = (packetLen / 2f).coerceAtMost(w * 0.1f)
        val x0 = (x - halfLen).coerceIn(0f, w)
        val x1 = (x + halfLen).coerceIn(0f, w)

        drawLine(
          color = accent.copy(alpha = 0.35f + 0.65f * activity),
          start = Offset(x0, y),
          end = Offset(x1, y),
          strokeWidth = 4.5.dp.toPx(),
          cap = StrokeCap.Round,
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.85f),
          radius = 2.2.dp.toPx(),
          center = Offset(if (reverse) x0 else x1, y),
        )
      }
    }
  }
}
