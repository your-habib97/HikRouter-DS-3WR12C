package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tablet
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.DeviceIconType
import com.example.ui.theme.CoralAlert

// Crisp brand-authentic palette tokens for uniform vector color badges.
private val RealmeYellow = Color(0xFFFFC915)
private val RealmeInk = Color(0xFF141414)
private val OppoGreen = Color(0xFF008B46)
private val XiaomiOrange = Color(0xFFFF6900)
private val VivoBlue = Color(0xFF415FFF)
private val HuaweiRed = Color(0xFFCF0A2C)
private val SamsungBlue = Color(0xFF1428A0)
private val OnePlusRed = Color(0xFFF5010C)
private val InfinixBg = Color(0xFF111827)
private val InfinixAccent = Color(0xFF9EFF00)
private val TecnoBlue = Color(0xFF0066CC)
private val LenovoRed = Color(0xFFE2231A)
private val AsusNavy = Color(0xFF00539B)
private val AcerGreen = Color(0xFF74B816)
private val AlcatelBlue = Color(0xFF0099DA)
private val ZteBlue = Color(0xFF0095D9)
private val HtcGreen = Color(0xFF69B40F)
private val MotorolaIndigo = Color(0xFF001489)
private val NokiaBlue = Color(0xFF124191)
private val HpBlue = Color(0xFF0096D6)
private val DellBlue = Color(0xFF007DB8)
private val MsiRed = Color(0xFFD90429)
private val LgMagenta = Color(0xFFA50034)
private val TpLinkTeal = Color(0xFF00A8B5)
private val TotolinkBlue = Color(0xFF0072BC)
private val TendaOrange = Color(0xFFF26522)
private val CudyBlue = Color(0xFF0057FF)
private val Esp32Teal = Color(0xFF0F766E)
private val Esp8266Indigo = Color(0xFF3730A3)

/**
 * Returns the standard Material icon for generic (non-brand) [DeviceIconType] values.
 */
fun deviceGenericIconVector(iconType: DeviceIconType): ImageVector {
  return when (iconType) {
    DeviceIconType.AUTO -> Icons.Filled.AutoAwesome
    DeviceIconType.PHONE -> Icons.Filled.Smartphone
    DeviceIconType.LAPTOP -> Icons.Filled.Laptop
    DeviceIconType.TV -> Icons.Filled.Tv
    DeviceIconType.CAMERA -> Icons.Filled.Videocam
    DeviceIconType.TABLET -> Icons.Filled.Tablet
    DeviceIconType.DESKTOP -> Icons.Filled.Computer
    DeviceIconType.CONSOLE -> Icons.Filled.SportsEsports
    DeviceIconType.ROUTER,
    DeviceIconType.TPLINK,
    DeviceIconType.TOTOLINK,
    DeviceIconType.TENDA,
    DeviceIconType.CUDY -> Icons.Filled.Router
    else -> Icons.Filled.Smartphone
  }
}

/**
 * Uniform rounded-square badge rendering crisp brand wordmarks/emblems (Cudy-style)
 * or Material icons for generic device types, with optional blocked or edit indicators.
 */
@Composable
fun DeviceBrandBadge(
  iconType: DeviceIconType,
  modifier: Modifier = Modifier,
  size: Dp = 42.dp,
  cornerRadius: Dp = 12.dp,
  genericTint: Color = MaterialTheme.colorScheme.primary,
  fallbackVector: ImageVector? = null,
  fallbackTint: Color = genericTint,
  isBlockedOverlay: Boolean = false,
  showEditHint: Boolean = false,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    if (fallbackVector != null) {
      Surface(
        shape = shape,
        color = fallbackTint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, fallbackTint.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxSize(),
      ) {
        Icon(
          imageVector = fallbackVector,
          contentDescription = null,
          tint = fallbackTint,
          modifier = Modifier.padding((size.value * 0.22f).dp),
        )
      }
    } else {
      when (iconType) {
        DeviceIconType.REALME ->
          WordmarkBadge(bg = RealmeYellow, text = "realme", fg = RealmeInk, fontSizeSp = 9.5f, size = size, cornerRadius = cornerRadius, bold = true)
        DeviceIconType.OPPO ->
          WordmarkBadge(bg = OppoGreen, text = "oppo", fg = Color.White, fontSizeSp = 11.5f, size = size, cornerRadius = cornerRadius, bold = true, letterSpacingSp = 0.2f)
        DeviceIconType.XIAOMI ->
          XiaomiBadge(size = size, cornerRadius = cornerRadius)
        DeviceIconType.VIVO ->
          WordmarkBadge(bg = VivoBlue, text = "vivo", fg = Color.White, fontSizeSp = 12f, size = size, cornerRadius = cornerRadius, bold = true)
        DeviceIconType.HUAWEI ->
          HuaweiBadge(size = size, cornerRadius = cornerRadius)
        DeviceIconType.SAMSUNG ->
          WordmarkBadge(bg = SamsungBlue, text = "SAMSUNG", fg = Color.White, fontSizeSp = 6.9f, size = size, cornerRadius = cornerRadius, bold = true, letterSpacingSp = 0.2f)
        DeviceIconType.ONEPLUS ->
          OnePlusBadge(size = size, cornerRadius = cornerRadius)
        DeviceIconType.INFINIX ->
          WordmarkBadge(bg = InfinixBg, text = "Infinix", fg = InfinixAccent, fontSizeSp = 9.3f, size = size, cornerRadius = cornerRadius, bold = true, borderColor = InfinixAccent.copy(alpha = 0.45f))
        DeviceIconType.TECNO ->
          WordmarkBadge(bg = TecnoBlue, text = "TECNO", fg = Color.White, fontSizeSp = 8.4f, size = size, cornerRadius = cornerRadius, bold = true, letterSpacingSp = 0.3f)
        DeviceIconType.LENOVO ->
          WordmarkBadge(bg = LenovoRed, text = "Lenovo", fg = Color.White, fontSizeSp = 9.2f, size = size, cornerRadius = cornerRadius, bold = true)
        DeviceIconType.ASUS ->
          WordmarkBadge(bg = AsusNavy, text = "ASUS", fg = Color.White, fontSizeSp = 10f, size = size, cornerRadius = cornerRadius, bold = true, letterSpacingSp = 0.5f)
        DeviceIconType.ACER ->
          WordmarkBadge(bg = AcerGreen, text = "acer", fg = Color.White, fontSizeSp = 12f, size = size, cornerRadius = cornerRadius, bold = true)
        DeviceIconType.ALCATEL ->
          WordmarkBadge(bg = AlcatelBlue, text = "alcatel", fg = Color.White, fontSizeSp = 9.2f, size = size, cornerRadius = cornerRadius, bold = true)
        DeviceIconType.ZTE ->
          WordmarkBadge(bg = ZteBlue, text = "ZTE", fg = Color.White, fontSizeSp = 12f, size = size, cornerRadius = cornerRadius, bold = true, letterSpacingSp = 0.6f)
        DeviceIconType.HTC ->
          WordmarkBadge(bg = HtcGreen, text = "htc", fg = Color.White, fontSizeSp = 13f, size = size, cornerRadius = cornerRadius, bold = true)
        DeviceIconType.MOTOROLA ->
          MotorolaBadge(size = size, cornerRadius = cornerRadius)
        DeviceIconType.NOKIA ->
          WordmarkBadge(bg = NokiaBlue, text = "NOKIA", fg = Color.White, fontSizeSp = 8.6f, size = size, cornerRadius = cornerRadius, bold = true, letterSpacingSp = 0.5f)
        DeviceIconType.APPLE ->
          AppleBadge(size = size, cornerRadius = cornerRadius)
        DeviceIconType.HP ->
          CircleWordmarkBadge(bg = HpBlue, text = "hp", fontSizeSp = 14f, size = size, cornerRadius = cornerRadius, italic = true)
        DeviceIconType.DELL ->
          CircleWordmarkBadge(bg = DellBlue, text = "DELL", fontSizeSp = 7.4f, size = size, cornerRadius = cornerRadius, italic = false)
        DeviceIconType.MSI ->
          WordmarkBadge(bg = MsiRed, text = "msi", fg = Color.White, fontSizeSp = 13.5f, size = size, cornerRadius = cornerRadius, bold = true, italic = true)
        DeviceIconType.LG ->
          CircleWordmarkBadge(bg = LgMagenta, text = "LG", fontSizeSp = 11.5f, size = size, cornerRadius = cornerRadius, italic = false)
        DeviceIconType.TPLINK ->
          StackedWordmarkBadge(bg = TpLinkTeal, top = "tp-", bottom = "link", topSp = 9.5f, bottomSp = 9.5f, size = size, cornerRadius = cornerRadius)
        DeviceIconType.TOTOLINK ->
          StackedWordmarkBadge(bg = TotolinkBlue, top = "TOTO", bottom = "LINK", topSp = 8.2f, bottomSp = 8.2f, size = size, cornerRadius = cornerRadius)
        DeviceIconType.TENDA ->
          WordmarkBadge(bg = TendaOrange, text = "Tenda", fg = Color.White, fontSizeSp = 10f, size = size, cornerRadius = cornerRadius, bold = true)
        DeviceIconType.CUDY ->
          WordmarkBadge(bg = CudyBlue, text = "cudy", fg = Color.White, fontSizeSp = 11.5f, size = size, cornerRadius = cornerRadius, bold = true)
        DeviceIconType.ESP32 ->
          EspChipBadge(bg = Esp32Teal, chipLabel = "32", size = size, cornerRadius = cornerRadius)
        DeviceIconType.ESP8266 ->
          EspChipBadge(bg = Esp8266Indigo, chipLabel = "8266", size = size, cornerRadius = cornerRadius)
        // Generic device icons
        DeviceIconType.AUTO,
        DeviceIconType.PHONE,
        DeviceIconType.LAPTOP,
        DeviceIconType.TV,
        DeviceIconType.CAMERA,
        DeviceIconType.TABLET,
        DeviceIconType.DESKTOP,
        DeviceIconType.CONSOLE,
        DeviceIconType.ROUTER -> {
          Surface(
            shape = shape,
            color = genericTint.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, genericTint.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxSize(),
          ) {
            Icon(
              imageVector = deviceGenericIconVector(iconType),
              contentDescription = null,
              tint = genericTint,
              modifier = Modifier.padding((size.value * 0.22f).dp),
            )
          }
        }
      }
    }

    // Small blocked indicator dot when a custom brand badge is shown on a blocked device.
    AnimatedVisibility(
      visible = isBlockedOverlay && !showEditHint,
      enter = fadeIn() + scaleIn(),
      exit = fadeOut() + scaleOut(),
      modifier = Modifier.align(Alignment.BottomEnd).offset(x = 3.dp, y = 3.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(CoralAlert)
            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Block,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(10.dp),
        )
      }
    }

    // Small edit pencil hint shown when a device card is expanded so users know the badge is tappable.
    AnimatedVisibility(
      visible = showEditHint,
      enter = fadeIn() + scaleIn(),
      exit = fadeOut() + scaleOut(),
      modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Edit,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.size(10.dp),
        )
      }
    }
  }
}

@Composable
private fun WordmarkBadge(
  bg: Color,
  text: String,
  fg: Color,
  fontSizeSp: Float,
  size: Dp,
  cornerRadius: Dp,
  bold: Boolean = true,
  italic: Boolean = false,
  letterSpacingSp: Float = 0f,
  borderColor: Color = Color.White.copy(alpha = 0.14f),
) {
  val scale = size.value / 42f
  Surface(
    shape = RoundedCornerShape(cornerRadius),
    color = bg,
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxSize(),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) {
      Text(
        text = text,
        color = fg,
        fontSize = (fontSizeSp * scale).sp,
        fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Medium,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        letterSpacing = (letterSpacingSp * scale).sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun StackedWordmarkBadge(
  bg: Color,
  top: String,
  bottom: String,
  topSp: Float,
  bottomSp: Float,
  size: Dp,
  cornerRadius: Dp,
) {
  val scale = size.value / 42f
  Surface(
    shape = RoundedCornerShape(cornerRadius),
    color = bg,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    modifier = Modifier.fillMaxSize(),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = top,
        color = Color.White,
        fontSize = (topSp * scale).sp,
        lineHeight = (topSp * scale * 1.05f).sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        softWrap = false,
      )
      Text(
        text = bottom,
        color = Color.White.copy(alpha = 0.95f),
        fontSize = (bottomSp * scale).sp,
        lineHeight = (bottomSp * scale * 1.05f).sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun CircleWordmarkBadge(
  bg: Color,
  text: String,
  fontSizeSp: Float,
  size: Dp,
  cornerRadius: Dp,
  italic: Boolean,
) {
  val scale = size.value / 42f
  Surface(
    shape = RoundedCornerShape(cornerRadius),
    color = bg,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    modifier = Modifier.fillMaxSize(),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
      Box(
        modifier =
          Modifier
            .size((size.value * 0.78f).dp)
            .border(1.6.dp, Color.White.copy(alpha = 0.9f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = text,
          color = Color.White,
          fontSize = (fontSizeSp * scale).sp,
          fontWeight = FontWeight.ExtraBold,
          fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}

@Composable
private fun XiaomiBadge(size: Dp, cornerRadius: Dp) {
  Surface(
    shape = RoundedCornerShape(cornerRadius),
    color = XiaomiOrange,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    modifier = Modifier.fillMaxSize(),
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding((size.value * 0.2f).dp)) {
      val w = this.size.width
      val h = this.size.height
      val stroke = w * 0.145f
      // "m" left bar + rounded arch + middle bar
      drawLine(
        color = Color.White,
        start = Offset(stroke * 0.5f, h),
        end = Offset(stroke * 0.5f, h * 0.14f),
        strokeWidth = stroke,
        cap = StrokeCap.Butt,
      )
      drawLine(
        color = Color.White,
        start = Offset(stroke * 0.2f, stroke * 0.5f),
        end = Offset(w * 0.50f, stroke * 0.5f),
        strokeWidth = stroke,
        cap = StrokeCap.Butt,
      )
      drawArc(
        color = Color.White,
        startAngle = 270f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(w * 0.34f, stroke * 0.5f),
        size = Size(w * 0.30f, h * 0.42f),
        style = Stroke(width = stroke),
      )
      drawLine(
        color = Color.White,
        start = Offset(w * 0.64f, h * 0.25f),
        end = Offset(w * 0.64f, h),
        strokeWidth = stroke,
      )
      // inner leg of "m"
      drawLine(
        color = Color.White,
        start = Offset(w * 0.36f, h),
        end = Offset(w * 0.36f, h * 0.42f),
        strokeWidth = stroke,
      )
      // "i" bar on the right
      drawLine(
        color = Color.White,
        start = Offset(w * 0.90f, h),
        end = Offset(w * 0.90f, stroke * 0.08f),
        strokeWidth = stroke,
      )
    }
  }
}

@Composable
private fun HuaweiBadge(size: Dp, cornerRadius: Dp) {
  Surface(
    shape = RoundedCornerShape(cornerRadius),
    color = HuaweiRed,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
    modifier = Modifier.fillMaxSize(),
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding((size.value * 0.16f).dp)) {
      val w = this.size.width
      val h = this.size.height
      val cx = w / 2f
      val baseY = h * 0.86f
      val petalAngles = listOf(-66f, -44f, -22f, -7f, 7f, 22f, 44f, 66f)
      petalAngles.forEachIndexed { idx, deg ->
        val rad = Math.toRadians((deg - 90.0))
        val len = if (idx == 0 || idx == 7) h * 0.46f else if (idx == 1 || idx == 6) h * 0.58f else h * 0.68f
        val endX = cx + (len * kotlin.math.cos(rad)).toFloat()
        val endY = baseY + (len * kotlin.math.sin(rad)).toFloat()
        drawLine(
          color = Color.White,
          start = Offset(cx + (h * 0.05f * kotlin.math.cos(rad)).toFloat(), baseY),
          end = Offset(endX, endY),
          strokeWidth = w * 0.095f,
          cap = StrokeCap.Round,
        )
      }
    }
  }
}

@Composable
private fun OnePlusBadge(size: Dp, cornerRadius: Dp) {
  val scale = size.value / 42f
  Surface(
    shape = RoundedCornerShape(cornerRadius),
    color = OnePlusRed,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    modifier = Modifier.fillMaxSize(),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
      Box(
        modifier =
          Modifier
            .size((size.value * 0.64f).dp)
            .border(1.8.dp, Color.White, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "1",
          color = Color.White,
          fontSize = (15f * scale).sp,
          fontWeight = FontWeight.ExtraBold,
          modifier = Modifier.offset(x = (-1).dp),
        )
      }
      Box(
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .padding(top = (size.value * 0.06f).dp, end = (size.value * 0.06f).dp)
            .size((size.value * 0.30f).dp)
            .background(OnePlusRed),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "+",
          color = Color.White,
          fontSize = (12f * scale).sp,
          lineHeight = (12f * scale).sp,
          fontWeight = FontWeight.ExtraBold,
        )
      }
    }
  }
}

@Composable
private fun MotorolaBadge(size: Dp, cornerRadius: Dp) {
  Surface(
    shape = RoundedCornerShape(cornerRadius),
    color = MotorolaIndigo,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    modifier = Modifier.fillMaxSize(),
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding((size.value * 0.13f).dp)) {
      val w = this.size.width
      val h = this.size.height
      drawCircle(
        color = Color.White,
        radius = w / 2f,
        style = Stroke(width = w * 0.08f),
      )
      val path =
        Path().apply {
          moveTo(w * 0.24f, h * 0.72f)
          lineTo(w * 0.38f, h * 0.26f)
          lineTo(w * 0.50f, h * 0.58f)
          lineTo(w * 0.62f, h * 0.26f)
          lineTo(w * 0.76f, h * 0.72f)
        }
      drawPath(
        path = path,
        color = Color.White,
        style = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
    }
  }
}

@Composable
private fun AppleBadge(size: Dp, cornerRadius: Dp) {
  val dark = isSystemInDarkTheme()
  val bg = if (dark) Color(0xFFF4F4F5) else Color(0xFF18181B)
  val fg = if (dark) Color(0xFF18181B) else Color.White
  Surface(
    shape = RoundedCornerShape(cornerRadius),
    color = bg,
    border = BorderStroke(1.dp, fg.copy(alpha = 0.14f)),
    modifier = Modifier.fillMaxSize(),
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding((size.value * 0.2f).dp)) {
      val w = this.size.width
      val h = this.size.height
      // Leaf
      val leaf =
        Path().apply {
          moveTo(w * 0.52f, h * 0.25f)
          quadraticTo(w * 0.55f, h * 0.04f, w * 0.70f, h * 0.02f)
          quadraticTo(w * 0.69f, h * 0.22f, w * 0.52f, h * 0.25f)
          close()
        }
      drawPath(leaf, color = fg)
      // Body silhouette with subtle bite on right side
      val body =
        Path().apply {
          moveTo(w * 0.50f, h * 0.34f)
          cubicTo(w * 0.34f, h * 0.24f, w * 0.14f, h * 0.36f, w * 0.16f, h * 0.60f)
          cubicTo(w * 0.18f, h * 0.82f, w * 0.32f, h * 0.96f, w * 0.42f, h * 0.93f)
          quadraticTo(w * 0.50f, h * 0.90f, w * 0.58f, h * 0.93f)
          cubicTo(w * 0.68f, h * 0.96f, w * 0.82f, h * 0.82f, w * 0.85f, h * 0.66f)
          cubicTo(w * 0.72f, h * 0.61f, w * 0.72f, h * 0.42f, w * 0.84f, h * 0.37f)
          cubicTo(w * 0.75f, h * 0.26f, w * 0.60f, h * 0.27f, w * 0.50f, h * 0.34f)
          close()
        }
      drawPath(body, color = fg)
    }
  }
}

@Composable
private fun EspChipBadge(
  bg: Color,
  chipLabel: String,
  size: Dp,
  cornerRadius: Dp,
) {
  val scale = size.value / 42f
  Surface(
    shape = RoundedCornerShape(cornerRadius),
    color = bg,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
    modifier = Modifier.fillMaxSize(),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
      // Subtle IC chip frame and corner pins
      Canvas(modifier = Modifier.fillMaxSize().padding((size.value * 0.12f).dp)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.12f
        val pinLen = w * 0.12f
        val pinColor = Color.White.copy(alpha = 0.55f)
        val stroke = w * 0.055f
        listOf(0.32f, 0.50f, 0.68f).forEach { frac ->
          // Top & bottom pins
          drawLine(pinColor, Offset(w * frac, 0f), Offset(w * frac, pinLen), strokeWidth = stroke, cap = StrokeCap.Round)
          drawLine(pinColor, Offset(w * frac, h - pinLen), Offset(w * frac, h), strokeWidth = stroke, cap = StrokeCap.Round)
          // Left & right pins
          drawLine(pinColor, Offset(0f, h * frac), Offset(pinLen, h * frac), strokeWidth = stroke, cap = StrokeCap.Round)
          drawLine(pinColor, Offset(w - pinLen, h * frac), Offset(w, h * frac), strokeWidth = stroke, cap = StrokeCap.Round)
        }
        drawRoundRect(
          color = Color.White.copy(alpha = 0.4f),
          topLeft = Offset(pad, pad),
          size = Size(w - pad * 2f, h - pad * 2f),
          cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
          style = Stroke(width = w * 0.045f),
        )
      }
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = "ESP",
          color = Color.White,
          fontSize = (6.8f * scale).sp,
          lineHeight = (7.2f * scale).sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = (0.4f * scale).sp,
          maxLines = 1,
          softWrap = false,
        )
        Text(
          text = chipLabel,
          color = Color(0xFFCCFBF1),
          fontSize = ((if (chipLabel.length > 2) 6.6f else 8.6f) * scale).sp,
          lineHeight = ((if (chipLabel.length > 2) 7.0f else 9.0f) * scale).sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}

/**
 * Convenience helper resolving the blocked/wired fallback icon vector when no brand matches.
 */
fun fallbackLegacyIcon(isBlocked: Boolean, isWired: Boolean): ImageVector {
  return when {
    isBlocked -> Icons.Filled.Block
    isWired -> Icons.Filled.Cable
    else -> Icons.Filled.Smartphone
  }
}
