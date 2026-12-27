package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SpeedSample
import com.example.data.prefs.ThroughputAnimationStyle
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.MonoDataStyle
import com.example.util.RouterFormatters
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Computes Flow stream traversal speed (full lane crossings per second) from live throughput.
 * Crawls very slowly at low/idle speeds and accelerates smoothly as throughput climbs.
 */
internal fun computeFlowCycleRatePerSec(kbps: Float): Float {
  val safeKbps = kbps.coerceAtLeast(0f)
  return (0.04f + 0.36f * sqrt(safeKbps / 1024f)).coerceIn(0.04f, 2.1f)
}

@Composable
fun LiveThroughputVisualizer(
  style: ThroughputAnimationStyle,
  samples: List<SpeedSample>,
  animatedDownKbps: Float,
  animatedUpKbps: Float,
  onSwipeToggleStyle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val swipeThresholdPx = with(LocalDensity.current) { 44.dp.toPx() }
  val latestOnSwipe by rememberUpdatedState(onSwipeToggleStyle)
  var lastSwipeDirection by remember { mutableIntStateOf(1) }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(156.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f))
        .pointerInput(swipeThresholdPx) {
          var dragAccumulated = 0f
          var triggered = false
          detectHorizontalDragGestures(
            onDragStart = {
              dragAccumulated = 0f
              triggered = false
            },
            onDragEnd = {
              dragAccumulated = 0f
              triggered = false
            },
            onDragCancel = {
              dragAccumulated = 0f
              triggered = false
            },
            onHorizontalDrag = { change, dragAmount ->
              if (triggered) return@detectHorizontalDragGestures
              dragAccumulated += dragAmount
              if (abs(dragAccumulated) >= swipeThresholdPx) {
                triggered = true
                lastSwipeDirection = if (dragAccumulated < 0f) 1 else -1
                change.consume()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                latestOnSwipe()
              }
            },
          )
        }
        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp)
        .testTag("throughput_visualizer_${style.storageKey}"),
  ) {
    AnimatedContent(
      targetState = style,
      transitionSpec = {
        val dir = lastSwipeDirection
        (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { w -> dir * (w / 3) } +
          fadeIn(tween(260))) togetherWith
          (slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { w -> -dir * (w / 3) } +
            fadeOut(tween(180)))
      },
      modifier = Modifier.fillMaxSize().padding(bottom = 12.dp),
      label = "throughputStyleSwipe",
    ) { activeStyle ->
      when (activeStyle) {
        ThroughputAnimationStyle.BEZIER_WAVE ->
          BezierWaveVisualizer(
            samples = samples,
            animatedDownKbps = animatedDownKbps,
            animatedUpKbps = animatedUpKbps,
          )
        ThroughputAnimationStyle.DATA_FLOW ->
          DataFlowStreamVisualizer(
            downKbps = animatedDownKbps,
            upKbps = animatedUpKbps,
          )
      }
    }

    // Minimal two-dot page indicator (no button, no text)
    Row(
      modifier = Modifier.align(Alignment.BottomCenter),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ThroughputAnimationStyle.entries.forEach { item ->
        val isSelected = item == style
        Box(
          modifier =
            Modifier
              .size(width = if (isSelected) 16.dp else 5.dp, height = 5.dp)
              .clip(CircleShape)
              .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
              ),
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
private fun DataFlowStreamVisualizer(
  downKbps: Float,
  upKbps: Float,
) {
  var downPhase by remember { mutableFloatStateOf(0f) }
  var upPhase by remember { mutableFloatStateOf(0f) }
  val latestDownKbps by rememberUpdatedState(downKbps)
  val latestUpKbps by rememberUpdatedState(upKbps)

  LaunchedEffect(Unit) {
    var lastNanos = 0L
    while (true) {
      withFrameNanos { now ->
        if (lastNanos != 0L) {
          val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
          downPhase = (downPhase + dtSec * computeFlowCycleRatePerSec(latestDownKbps)) % 1f
          upPhase = (upPhase + dtSec * computeFlowCycleRatePerSec(latestUpKbps)) % 1f
        }
        lastNanos = now
      }
    }
  }

  val downActivity = (sqrt(downKbps.coerceAtLeast(0f) / 1024f) * 0.48f).coerceIn(0.12f, 1f)
  val upActivity = (sqrt(upKbps.coerceAtLeast(0f) / 512f) * 0.48f).coerceIn(0.12f, 1f)

  Column(
    modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
    verticalArrangement = Arrangement.SpaceEvenly,
  ) {
    DataFlowLane(
      label = "Download",
      speedText = RouterFormatters.formatSpeedKbps(downKbps.toDouble()),
      accent = CyanTelemetry,
      phase = downPhase,
      reverse = false,
      activity = downActivity,
    )
    DataFlowLane(
      label = "Upload",
      speedText = RouterFormatters.formatSpeedKbps(upKbps.toDouble()),
      accent = AmberUpload,
      phase = upPhase,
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
        val packetLen = (12f + 18f * activity).dp.toPx()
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
