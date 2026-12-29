package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.RouterRoutes
import kotlin.math.sin

/**
 * Custom vector icons drawn on Canvas with signature per-tab animations triggered on tap
 * or whenever the user scrubs across the tab:
 * - Home: 4 dashboard tiles settle cleanly together.
 * - Devices: Laptop (left) and Phone (right) slide inward from both sides.
 * - Wi-Fi: Signal dot and arcs grow sequentially from small to large.
 * - Internet: Globe rotates smoothly with meridian motion.
 * - Tools: Wrench twists back and forth like tightening a bolt.
 */
internal const val SCRUB_PREVIEW_ICON_DURATION_MS = 740

internal fun defaultTabIconDurationMs(route: String): Int =
  when (route) {
    RouterRoutes.INTERNET -> 860
    RouterRoutes.TOOLS -> 680
    RouterRoutes.WIFI -> 740
    RouterRoutes.DEVICES -> 720
    else -> 620
  }

internal fun tapTabIconDurationMs(route: String): Int =
  maxOf(defaultTabIconDurationMs(route), SCRUB_PREVIEW_ICON_DURATION_MS) * 2

@Composable
fun AnimatedTabIcon(
  route: String,
  tint: Color,
  isActive: Boolean,
  playTrigger: Int,
  modifier: Modifier = Modifier,
  iconSize: Dp = 24.dp,
  durationOverrideMs: Int? = null,
) {
  val progress = remember { Animatable(1f) }

  LaunchedEffect(playTrigger, isActive) {
    if (isActive) {
      val duration = durationOverrideMs ?: defaultTabIconDurationMs(route)
      progress.snapTo(0f)
      progress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing),
      )
    } else {
      progress.snapTo(1f)
    }
  }

  val p = progress.value
  Canvas(modifier = modifier.size(iconSize)) {
    when (route) {
      RouterRoutes.DASHBOARD -> drawDashboardIcon(tint, isActive, p)
      RouterRoutes.DEVICES -> drawDevicesIcon(tint, isActive, p)
      RouterRoutes.WIFI -> drawWifiIcon(tint, isActive, p)
      RouterRoutes.INTERNET -> drawInternetIcon(tint, isActive, p)
      RouterRoutes.TOOLS -> drawToolsIcon(tint, isActive, p)
      else -> drawDashboardIcon(tint, isActive, p)
    }
  }
}

private fun DrawScope.drawDashboardIcon(tint: Color, filled: Boolean, p: Float) {
  val w = size.width
  val h = size.height
  val pad = w * 0.12f
  val gap = w * 0.09f
  val colW = (w - pad * 2f - gap) / 2f
  val rowH = h - pad * 2f
  val cr = CornerRadius(w * 0.09f, w * 0.09f)
  val stroke = Stroke(width = w * 0.078f)

  // Slight inward settle when animated (0 -> 1)
  val spread = (1f - p) * w * 0.07f

  fun drawTile(left: Float, top: Float, width: Float, height: Float, tileP: Float) {
    val s = (0.78f + 0.22f * tileP).coerceIn(0.6f, 1f)
    val tw = width * s
    val th = height * s
    val ox = left + (width - tw) / 2f
    val oy = top + (height - th) / 2f
    val a = (0.35f + 0.65f * tileP).coerceIn(0f, 1f)
    if (filled) {
      drawRoundRect(tint.copy(alpha = a), Offset(ox, oy), Size(tw, th), cr)
    } else {
      drawRoundRect(tint.copy(alpha = a), Offset(ox, oy), Size(tw, th), cr, style = stroke)
    }
  }

  val p1 = (p / 0.55f).coerceIn(0f, 1f)
  val p2 = ((p - 0.15f) / 0.55f).coerceIn(0f, 1f)
  val p3 = ((p - 0.25f) / 0.55f).coerceIn(0f, 1f)
  val p4 = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)

  // Left tall top tile + short bottom tile
  val leftTallH = rowH * 0.56f - gap / 2f
  val leftShortH = rowH - leftTallH - gap
  drawTile(pad - spread, pad - spread, colW, leftTallH, p1)
  drawTile(pad - spread, pad + leftTallH + gap + spread, colW, leftShortH, p3)

  // Right short top tile + tall bottom tile
  val rightShortH = rowH * 0.42f - gap / 2f
  val rightTallH = rowH - rightShortH - gap
  drawTile(pad + colW + gap + spread, pad - spread, colW, rightShortH, p2)
  drawTile(pad + colW + gap + spread, pad + rightShortH + gap + spread, colW, rightTallH, p4)
}

private fun DrawScope.drawDevicesIcon(tint: Color, filled: Boolean, p: Float) {
  val w = size.width
  val h = size.height
  val strokeW = w * 0.075f
  val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

  // Laptop slides from left, phone slides from right toward center.
  val slide = (1f - p) * (1f - p) * w * 0.24f

  // --- Laptop (left side) ---
  val lx = w * 0.08f - slide
  val ly = h * 0.22f
  val lw = w * 0.56f
  val lh = h * 0.42f
  drawRoundRect(
    color = tint,
    topLeft = Offset(lx, ly),
    size = Size(lw, lh),
    cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
    style = stroke,
  )
  // Laptop inner screen glow when active
  if (filled) {
    drawRoundRect(
      color = tint.copy(alpha = 0.24f),
      topLeft = Offset(lx + strokeW * 0.8f, ly + strokeW * 0.8f),
      size = Size((lw - strokeW * 1.6f).coerceAtLeast(1f), (lh - strokeW * 1.6f).coerceAtLeast(1f)),
      cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
    )
  }
  // Laptop base bar
  drawLine(
    color = tint,
    start = Offset(lx - w * 0.03f, ly + lh + h * 0.09f),
    end = Offset(lx + lw - w * 0.02f, ly + lh + h * 0.09f),
    strokeWidth = strokeW * 1.15f,
    cap = StrokeCap.Round,
  )

  // --- Smartphone (right side, overlaps cleanly into place) ---
  val px = w * 0.58f + slide
  val py = h * 0.34f
  val pw = w * 0.32f
  val ph = h * 0.50f
  if (filled) {
    drawRoundRect(
      color = tint,
      topLeft = Offset(px, py),
      size = Size(pw, ph),
      cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
    )
    // Cutout screen inside filled phone
    drawRoundRect(
      color = Color.Black.copy(alpha = 0.26f),
      topLeft = Offset(px + pw * 0.16f, py + ph * 0.16f),
      size = Size(pw * 0.68f, ph * 0.58f),
      cornerRadius = CornerRadius(w * 0.025f, w * 0.025f),
    )
    // Tiny home dot
    drawCircle(
      color = Color.White.copy(alpha = 0.8f),
      radius = w * 0.024f,
      center = Offset(px + pw / 2f, py + ph * 0.86f),
    )
  } else {
    drawRoundRect(
      color = tint,
      topLeft = Offset(px, py),
      size = Size(pw, ph),
      cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
      style = stroke,
    )
    drawCircle(
      color = tint,
      radius = w * 0.024f,
      center = Offset(px + pw / 2f, py + ph * 0.84f),
    )
  }
}

private fun DrawScope.drawWifiIcon(tint: Color, filled: Boolean, p: Float) {
  val w = size.width
  val h = size.height
  val cx = w / 2f
  val cy = h * 0.78f
  val baseStroke = if (filled) w * 0.095f else w * 0.078f

  // Dot grows first
  val dotP = (p / 0.28f).coerceIn(0f, 1f)
  val dotScale = 0.35f + 0.65f * dotP
  drawCircle(
    color = tint.copy(alpha = (0.35f + 0.65f * dotP)),
    radius = (if (filled) w * 0.078f else w * 0.068f) * dotScale,
    center = Offset(cx, cy),
  )

  fun drawSignalArc(radiusFraction: Float, startP: Float, endP: Float) {
    val localP = ((p - startP) / (endP - startP)).coerceIn(0f, 1f)
    if (localP <= 0.01f) return
    val r = w * radiusFraction * (0.76f + 0.24f * localP)
    val sweep = 92f * (0.4f + 0.6f * localP)
    val startAngle = 270f - sweep / 2f
    drawArc(
      color = tint.copy(alpha = 0.25f + 0.75f * localP),
      startAngle = startAngle,
      sweepAngle = sweep,
      useCenter = false,
      topLeft = Offset(cx - r, cy - r),
      size = Size(r * 2f, r * 2f),
      style = Stroke(width = baseStroke, cap = StrokeCap.Round),
    )
  }

  // Sequential small -> medium -> large growth
  drawSignalArc(radiusFraction = 0.22f, startP = 0.14f, endP = 0.48f)
  drawSignalArc(radiusFraction = 0.40f, startP = 0.34f, endP = 0.72f)
  drawSignalArc(radiusFraction = 0.58f, startP = 0.54f, endP = 1.0f)
}

private fun DrawScope.drawInternetIcon(tint: Color, filled: Boolean, p: Float) {
  val w = size.width
  val h = size.height
  val cx = w / 2f
  val cy = h / 2f
  val r = w * 0.38f
  val strokeW = if (filled) w * 0.082f else w * 0.070f
  val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)

  val rotationDeg = p * 360f
  rotate(degrees = rotationDeg, pivot = Offset(cx, cy)) {
    if (filled) {
      drawCircle(color = tint.copy(alpha = 0.16f), radius = r, center = Offset(cx, cy))
    }
    drawCircle(color = tint, radius = r, center = Offset(cx, cy), style = stroke)

    // Equator
    drawLine(
      color = tint,
      start = Offset(cx - r, cy),
      end = Offset(cx + r, cy),
      strokeWidth = strokeW * 0.85f,
    )
    // Upper & lower latitude curves
    drawLine(
      color = tint.copy(alpha = 0.8f),
      start = Offset(cx - r * 0.84f, cy - r * 0.46f),
      end = Offset(cx + r * 0.84f, cy - r * 0.46f),
      strokeWidth = strokeW * 0.72f,
    )
    drawLine(
      color = tint.copy(alpha = 0.8f),
      start = Offset(cx - r * 0.84f, cy + r * 0.46f),
      end = Offset(cx + r * 0.84f, cy + r * 0.46f),
      strokeWidth = strokeW * 0.72f,
    )
    // Central meridian ellipse
    val merW = r * (0.48f + 0.12f * sin(p * Math.PI * 2.0).toFloat())
    drawOval(
      color = tint,
      topLeft = Offset(cx - merW, cy - r),
      size = Size(merW * 2f, r * 2f),
      style = Stroke(width = strokeW * 0.8f),
    )
  }
}

private fun DrawScope.drawToolsIcon(tint: Color, filled: Boolean, p: Float) {
  val w = size.width
  val h = size.height
  val strokeW = if (filled) w * 0.088f else w * 0.072f

  // Gentle subtle wiggle/nudge instead of a wide rotation.
  val twistDeg =
    when {
      p < 0.28f -> -9f * (p / 0.28f)
      p < 0.65f -> -9f + 19f * ((p - 0.28f) / 0.37f)
      else -> 10f * (1f - (p - 0.65f) / 0.35f)
    }

  rotate(degrees = twistDeg, pivot = Offset(w * 0.50f, h * 0.50f)) {
    // Handle shaft
    drawLine(
      color = tint,
      start = Offset(w * 0.22f, h * 0.78f),
      end = Offset(w * 0.62f, h * 0.38f),
      strokeWidth = if (filled) w * 0.17f else w * 0.11f,
      cap = StrokeCap.Round,
    )
    if (!filled) {
      drawLine(
        color = tint.copy(alpha = 0.25f),
        start = Offset(w * 0.22f, h * 0.78f),
        end = Offset(w * 0.62f, h * 0.38f),
        strokeWidth = w * 0.045f,
        cap = StrokeCap.Round,
      )
    }
    // Wrench open jaw at top-right
    val jawPath =
      Path().apply {
        moveTo(w * 0.68f, h * 0.14f)
        cubicTo(w * 0.52f, h * 0.11f, w * 0.43f, h * 0.26f, w * 0.52f, h * 0.39f)
        lineTo(w * 0.61f, h * 0.48f)
        cubicTo(w * 0.74f, h * 0.57f, w * 0.89f, h * 0.48f, w * 0.86f, h * 0.32f)
        lineTo(w * 0.73f, h * 0.41f)
        lineTo(w * 0.59f, h * 0.27f)
        close()
      }
    if (filled) {
      drawPath(jawPath, color = tint)
    } else {
      drawPath(jawPath, color = tint, style = Stroke(width = strokeW * 0.85f, join = StrokeJoin.Round))
    }
    // Tiny bolt hole cutout at handle end
    drawCircle(
      color = if (filled) Color.Black.copy(alpha = 0.35f) else tint,
      radius = w * 0.032f,
      center = Offset(w * 0.23f, h * 0.77f),
    )
  }
}
