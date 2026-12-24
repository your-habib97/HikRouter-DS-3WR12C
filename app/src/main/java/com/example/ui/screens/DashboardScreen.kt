package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ThroughputAnimationStyle
import com.example.ui.RouterUiState
import com.example.ui.components.FirmwareSystemInfoDialog
import com.example.ui.components.LiveThroughputVisualizer
import com.example.ui.components.QuickActionsCard
import com.example.ui.components.RebootConfirmDialog
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TelemetryKeyValueRow
import com.example.ui.components.WifiQrDialog
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoDataStyle
import com.example.util.RouterFormatters

@Composable
fun DashboardScreen(
  uiState: RouterUiState,
  onRefresh: () -> Unit,
  onToggleTheme: () -> Unit,
  onNavigateDevices: () -> Unit,
  onNavigateWifi: () -> Unit,
  onNavigateSpeedTest: () -> Unit,
  onToggleLedStatus: () -> Unit,
  onRebootRouter: () -> Unit,
  onCycleThroughputAnimation: () -> Unit,
  onCheckFirmware: () -> Unit,
) {
  val status = uiState.status
  val stats = status?.statistics
  val sys = status?.systemInfo
  val wanAdv = status?.wanAdvCfg
  val wifiBasic = status?.wifiBasicCfg
  val inet = status?.internetStatus
  val activeAnimStyle = uiState.userPrefs.throughputAnimation

  val targetDownKbps = stats?.statusDownSpeed?.toFloatOrNull() ?: 0f
  val targetUpKbps = stats?.statusUpSpeed?.toFloatOrNull() ?: 0f
  val animatedDownKbps by
    animateFloatAsState(
      targetValue = targetDownKbps,
      animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
      label = "rollingDownKbps",
    )
  val animatedUpKbps by
    animateFloatAsState(
      targetValue = targetUpKbps,
      animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
      label = "rollingUpKbps",
    )

  val isOnline =
    RouterFormatters.isWanOnline(
      wanConnectStatus = inet?.wanConnectStatus.orEmpty(),
      internetState = status?.sysTime?.internetState,
      wanIp = sys?.statusWanIP,
    )
  val wanLabel =
    RouterFormatters.decodeWanStatusLabel(
      wanConnectStatus = inet?.wanConnectStatus.orEmpty(),
      internetState = status?.sysTime?.internetState,
      wanIp = sys?.statusWanIP,
    )

  var qrTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }
  var showRebootConfirm by remember { mutableStateOf(false) }
  var showSystemInfoDialog by remember { mutableStateOf(false) }

  if (showSystemInfoDialog) {
    FirmwareSystemInfoDialog(
      status = status,
      sysTools = uiState.sysTools,
      isCheckingFirmware = uiState.isCheckingFirmware,
      onCheckFirmware = onCheckFirmware,
      onDismiss = { showSystemInfoDialog = false },
    )
  }

  qrTarget?.let { (title, ssid, pwd) ->
    WifiQrDialog(
      title = title,
      ssid = ssid,
      password = pwd,
      securityMode =
        if (title.contains("5 GHz")) wifiBasic?.wifiSecurityMode_5G ?: "WPA2/AES"
        else wifiBasic?.wifiSecurityMode ?: "WPA2/AES",
      onDismiss = { qrTarget = null },
    )
  }

  if (showRebootConfirm) {
    RebootConfirmDialog(
      onDismiss = { showRebootConfirm = false },
      onConfirm = {
        showRebootConfirm = false
        onRebootRouter()
      },
      confirmButtonTag = "dashboard_confirm_reboot_button",
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top Header (no Logout button — seamless auto-login)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = RouterFormatters.cleanRouterTitle(stats?.extendName),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(Modifier.height(5.dp))
          StatusPillBadge(label = wanLabel, isOnline = isOnline)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.testTag("dashboard_theme_button"),
          ) {
            Icon(
              imageVector =
                if (uiState.userPrefs.darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
              contentDescription = "Toggle theme",
            )
          }
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("dashboard_refresh_button"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh router status")
          }
        }
      }
    }

    // Live Throughput & Chart Card
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = Icons.Filled.Speed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Live Throughput",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onCycleThroughputAnimation)
                    .testTag("dashboard_animation_cycle_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Switch animation style",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "${activeAnimStyle.shortLabel} ${activeAnimStyle.ordinal + 1}/${ThroughputAnimationStyle.entries.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }

              FilledTonalButton(
                onClick = onNavigateSpeedTest,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("dashboard_speed_test_shortcut"),
              ) {
                Icon(
                  imageVector = Icons.Filled.NetworkCheck,
                  contentDescription = "Open speed test",
                  modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "Test",
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }

          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              modifier = Modifier.weight(1f),
              shape = MaterialTheme.shapes.medium,
              color = CyanTelemetry.copy(alpha = 0.1f),
              border = BorderStroke(1.dp, CyanTelemetry.copy(alpha = 0.3f)),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Filled.ArrowDownward,
                    contentDescription = "Download speed",
                    tint = CyanTelemetry,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text("Download", style = MaterialTheme.typography.labelMedium, color = CyanTelemetry)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                  text = RouterFormatters.formatSpeedKbps(animatedDownKbps.toDouble()),
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  softWrap = false,
                )
                Text(
                  text = "Peak ${RouterFormatters.formatSpeedKbps(uiState.peakDownKbps.toDouble())}",
                  style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }

            Surface(
              modifier = Modifier.weight(1f),
              shape = MaterialTheme.shapes.medium,
              color = AmberUpload.copy(alpha = 0.1f),
              border = BorderStroke(1.dp, AmberUpload.copy(alpha = 0.3f)),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Filled.ArrowUpward,
                    contentDescription = "Upload speed",
                    tint = AmberUpload,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text("Upload", style = MaterialTheme.typography.labelMedium, color = AmberUpload)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                  text = RouterFormatters.formatSpeedKbps(animatedUpKbps.toDouble()),
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  softWrap = false,
                )
                Text(
                  text = "Peak ${RouterFormatters.formatSpeedKbps(uiState.peakUpKbps.toDouble())}",
                  style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }

          Spacer(Modifier.height(12.dp))
          LiveThroughputVisualizer(
            style = activeAnimStyle,
            samples = uiState.speedHistory,
            animatedDownKbps = animatedDownKbps,
            animatedUpKbps = animatedUpKbps,
            peakDownKbps = uiState.peakDownKbps,
            peakUpKbps = uiState.peakUpKbps,
          )
        }
      }
    }

    // Quick Summary Row: Clients & Uptime
    item {
      Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          onClick = onNavigateDevices,
          modifier = Modifier.weight(1f).fillMaxHeight().testTag("dashboard_devices_card"),
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Devices,
                contentDescription = "Connected devices",
                tint = EmeraldOnline,
                modifier = Modifier.size(17.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Online Devices",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(Modifier.height(6.dp))
            Text(
              text = stats?.statusOnlineNumber ?: uiState.devices.size.toString(),
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              softWrap = false,
            )
            Text(
              text = "Tap to manage QoS",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Surface(
          onClick = { showSystemInfoDialog = true },
          modifier = Modifier.weight(1f).fillMaxHeight().testTag("dashboard_wan_uptime_card"),
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Router,
                contentDescription = "WAN Uptime",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "WAN Uptime",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(Modifier.height(6.dp))
            Text(
              text = RouterFormatters.formatUptime(sys?.wanConnectTime ?: "0"),
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Tap for more",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // Quick Actions Widget (LEDs, Reboot)
    item {
      QuickActionsCard(
        isLedOn = uiState.isLedEnabled,
        isLedToggling = uiState.isLedToggling,
        isRebootDisabled = uiState.isSaving || uiState.rebootCountdownSec != null,
        onToggleLedStatus = onToggleLedStatus,
        onRequestReboot = { showRebootConfirm = true },
      )
    }

    // Dual-Band Wi-Fi Quick Card
    item {
      val wifiDetail = uiState.wifi?.wifiBasicCfg ?: wifiBasic
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Wifi,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.width(8.dp))
              Text("Wireless Radios", style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalButton(
              onClick = onNavigateWifi,
              modifier = Modifier.testTag("dashboard_wifi_edit_button"),
            ) {
              Text("Configure", maxLines = 1, softWrap = false)
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "2.4 GHz",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = wifiDetail?.wifiSSID?.ifBlank { "2.4G" } ?: "2.4G",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(
                  onClick = {
                    val ssid = wifiDetail?.wifiSSID ?: "2.4G"
                    val pwd = wifiDetail?.wifiPwd.orEmpty()
                    qrTarget = Triple("2.4 GHz Wi-Fi QR", ssid, pwd)
                  },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  modifier = Modifier.testTag("dashboard_qr_24g_button"),
                ) {
                  Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("QR Share", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                }
              }
            }

            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "5 GHz",
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldOnline,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = wifiDetail?.wifiSSID_5G?.ifBlank { "5G" } ?: "5G",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(
                  onClick = {
                    val ssid = wifiDetail?.wifiSSID_5G ?: "5G"
                    val pwd = wifiDetail?.wifiPwd_5G.orEmpty()
                    qrTarget = Triple("5 GHz Wi-Fi QR", ssid, pwd)
                  },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  modifier = Modifier.testTag("dashboard_qr_5g_button"),
                ) {
                  Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("QR Share", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                }
              }
            }
          }
        }
      }
    }

    // WAN & System Telemetry Details Card
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text("WAN & Gateway Telemetry", style = MaterialTheme.typography.titleMedium)
          Spacer(Modifier.height(6.dp))
          TelemetryKeyValueRow("WAN IPv4", sys?.statusWanIP.orEmpty(), valueColor = CyanTelemetry)
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow("Gateway", sys?.statusWanGateway.orEmpty())
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow(
            "DNS Servers",
            listOfNotNull(
                sys?.statusWanDns1?.takeIf { it.isNotBlank() },
                sys?.statusWanDns2?.takeIf { it.isNotBlank() },
              )
              .joinToString(" / "),
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow("LAN IP", sys?.lanIP ?: "192.168.0.1")
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow("WAN MAC", sys?.statusWanMAC.orEmpty())
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow("MTU / Link", "${wanAdv?.wanMTUCurrent ?: "1480"} / ${wanAdv?.wanSpeedCurrent ?: "100"} Mbps")
        }
      }
    }
  }
}
