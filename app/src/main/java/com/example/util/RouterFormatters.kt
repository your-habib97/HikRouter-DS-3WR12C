package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RouterFormatters {

  fun formatSpeedKbps(kbpsRaw: String): String {
    val kbps = kbpsRaw.toDoubleOrNull() ?: 0.0
    return formatSpeedKbps(kbps)
  }

  fun formatSpeedKbps(kbps: Double): String {
    val totalBitsKbps = kbps * 8.0
    return when {
      totalBitsKbps >= 1024.0 -> String.format(Locale.US, "%.2f Mbps", totalBitsKbps / 1024.0)
      totalBitsKbps >= 100.0 -> String.format(Locale.US, "%.0f Kbps", totalBitsKbps)
      else -> String.format(Locale.US, "%.1f Kbps", totalBitsKbps)
    }
  }

  fun formatLimitLabel(limitKbpsRaw: String): String {
    val valKbps = limitKbpsRaw.toDoubleOrNull() ?: 0.0
    return if (valKbps <= 0.0 || valKbps >= 35000.0) {
      "Unlimited"
    } else if (valKbps >= 128.0) {
      val mbps = valKbps / 128.0
      if (mbps % 1.0 == 0.0) String.format(Locale.US, "%.0f Mbps", mbps)
      else String.format(Locale.US, "%.1f Mbps", mbps)
    } else {
      String.format(Locale.US, "%.0f Kbps", valKbps * 8.0)
    }
  }

  fun formatUptime(secondsRaw: String): String {
    val secs = secondsRaw.toLongOrNull() ?: 0L
    return formatUptime(secs)
  }

  fun formatUptime(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0m"
    val days = totalSeconds / 86400
    val hours = (totalSeconds % 86400) / 3600
    val mins = (totalSeconds % 3600) / 60
    return buildString {
      if (days > 0) append("${days}d ")
      if (hours > 0 || days > 0) append("${hours}h ")
      append("${mins}m")
    }.trim()
  }

  fun formatLastSeenLabel(
    lastSeenMs: Long,
    isOnline: Boolean,
    nowMs: Long = System.currentTimeMillis(),
  ): String {
    if (isOnline) return "Active now"
    if (lastSeenMs <= 0L) return "Seen earlier"
    val diffSec = ((nowMs - lastSeenMs).coerceAtLeast(0L)) / 1000L
    return when {
      diffSec < 60L -> "Just now"
      diffSec < 3600L -> "${diffSec / 60L}m ago"
      diffSec < 86400L -> "${diffSec / 3600L}h ago"
      diffSec < 604800L -> "${diffSec / 86400L}d ago"
      else -> SimpleDateFormat("MMM d", Locale.US).format(Date(lastSeenMs))
    }
  }

  fun isWanOnline(wanConnectStatus: String, internetState: String?, wanIp: String?): Boolean {
    if (!wanIp.isNullOrBlank() && wanIp != "0.0.0.0") {
      if (internetState.equals("true", ignoreCase = true)) return true
      if (wanConnectStatus.endsWith("60") || wanConnectStatus.endsWith("06")) return true
    }
    return wanConnectStatus == "13103060"
  }

  fun decodeWanStatusLabel(wanConnectStatus: String, internetState: String?, wanIp: String?): String {
    return when {
      isWanOnline(wanConnectStatus, internetState, wanIp) -> "Internet Connected"
      wanConnectStatus.endsWith("01") -> "WAN Cable Unplugged"
      wanConnectStatus.endsWith("02") || wanConnectStatus.endsWith("03") -> "Connecting..."
      wanConnectStatus == "12003030" || (wanConnectStatus.startsWith("12") && wanConnectStatus.endsWith("30")) ->
        "PPPoE Auth / Dial Error"
      wanConnectStatus.endsWith("04") || wanConnectStatus.endsWith("05") -> "PPPoE Auth Error"
      else -> "Offline ($wanConnectStatus)"
    }
  }

  fun buildWifiQrPayload(ssid: String, password: String, securityMode: String): String {
    val authType =
      when {
        securityMode.contains("NONE", ignoreCase = true) || password.isEmpty() -> "nopass"
        securityMode.contains("WEP", ignoreCase = true) -> "WEP"
        else -> "WPA"
      }
    val escapedSsid = ssid.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(":", "\\:")
    val escapedPwd = password.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(":", "\\:")
    return if (authType == "nopass") {
      "WIFI:T:nopass;S:$escapedSsid;;"
    } else {
      "WIFI:T:$authType;S:$escapedSsid;P:$escapedPwd;;"
    }
  }

  fun generateQrBitmap(content: String, sizePx: Int = 512): ImageBitmap? {
    return try {
      val hints = mapOf(EncodeHintType.MARGIN to 1)
      val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
      val pixels = IntArray(sizePx * sizePx)
      val dark = android.graphics.Color.rgb(11, 16, 27)
      val light = android.graphics.Color.WHITE
      for (y in 0 until sizePx) {
        val offset = y * sizePx
        for (x in 0 until sizePx) {
          pixels[offset + x] = if (bitMatrix[x, y]) dark else light
        }
      }
      android.graphics.Bitmap.createBitmap(pixels, sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)
        .asImageBitmap()
    } catch (_: Exception) {
      null
    }
  }

  fun cleanRouterTitle(raw: String?): String {
    val cleaned =
      raw
        .orEmpty()
        .replace(Regex("(?i)[_\\-\\s]*repeater"), "")
        .trim()
    return cleaned.ifBlank { "Hikvision" }
  }

  fun formatSeenTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "Unknown"
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
      mins < 1L -> "Just now"
      mins < 60L -> "${mins}m ago"
      mins < 24L * 60L -> "${mins / 60L}h ago"
      else -> SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(epochMs))
    }
  }

  fun isValidMacAddress(mac: String): Boolean {
    return Regex("^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$").matches(mac.trim())
  }

  fun isValidIpv4(ip: String): Boolean {
    val parts = ip.trim().split('.')
    if (parts.size != 4) return false
    return parts.all { part ->
      if (part.isEmpty() || part.length > 3 || !part.all { it.isDigit() }) return@all false
      val num = part.toIntOrNull() ?: return@all false
      num in 0..255
    }
  }

  fun formatTimeZone(code: String): String {
    return when (code.trim()) {
      "51" -> "(GMT+06:00) Astana, Dhaka"
      "50" -> "(GMT+05:45) Kathmandu"
      "49" -> "(GMT+05:30) Kolkata, New Delhi"
      "45" -> "(GMT+05:00) Islamabad, Tashkent"
      "56" -> "(GMT+08:00) Beijing, Hong Kong"
      "35" -> "(GMT+03:00) Riyadh, Moscow"
      "24" -> "(GMT) London, UTC"
      "" -> "Unknown"
      else -> "Zone $code"
    }
  }

  fun parseSpeedCapToKbps(input: String, unit: SpeedCapUnit): String {
    val parsed = input.trim().toDoubleOrNull() ?: return "38528.00"
    if (parsed <= 0.0) return "38528.00"
    val routerKBps = if (unit == SpeedCapUnit.MB) parsed * 128.0 else parsed / 8.0
    return kotlin.math.round(routerKBps).toInt().coerceIn(1, 38528).toString()
  }

  fun formatSpeedCapForInput(kbpsRaw: String, unit: SpeedCapUnit): String {
    val routerKBps = kbpsRaw.trim().toDoubleOrNull() ?: return ""
    if (routerKBps <= 0.0 || routerKBps >= 35000.0) return ""
    return when (unit) {
      SpeedCapUnit.KB -> kotlin.math.round(routerKBps * 8.0).toInt().toString()
      SpeedCapUnit.MB -> {
        val mbps = routerKBps / 128.0
        val rounded = kotlin.math.round(mbps * 100.0) / 100.0
        if (rounded % 1.0 == 0.0) rounded.toInt().toString()
        else String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
      }
    }
  }

  fun convertSpeedCapInput(input: String, from: SpeedCapUnit, to: SpeedCapUnit): String {
    if (from == to || input.isBlank()) return input
    val kbps = parseSpeedCapToKbps(input, from)
    return formatSpeedCapForInput(kbps, to)
  }
}

enum class SpeedCapUnit(val label: String) {
  KB("Kbps"),
  MB("Mbps"),
}

val ColorSchemeSuccess = Color(0xFF10B981)
