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
    return when {
      kbps >= 1024.0 -> String.format(Locale.US, "%.2f MB/s", kbps / 1024.0)
      kbps >= 100.0 -> String.format(Locale.US, "%.0f KB/s", kbps)
      else -> String.format(Locale.US, "%.1f KB/s", kbps)
    }
  }

  fun formatLimitLabel(limitKbpsRaw: String): String {
    val valKbps = limitKbpsRaw.toDoubleOrNull() ?: 0.0
    return if (valKbps <= 0.0 || valKbps >= 35000.0) {
      "Unlimited"
    } else if (valKbps >= 1024.0) {
      String.format(Locale.US, "%.1f MB/s", valKbps / 1024.0)
    } else {
      String.format(Locale.US, "%.0f KB/s", valKbps)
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
}

val ColorSchemeSuccess = Color(0xFF10B981)
