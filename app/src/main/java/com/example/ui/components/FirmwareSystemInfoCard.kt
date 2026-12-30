package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.StatusResponse
import com.example.data.model.SysToolsResponse
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldOnline
import com.example.util.RouterFormatters

@Composable
fun FirmwareSystemInfoCard(
  status: StatusResponse?,
  sysTools: SysToolsResponse?,
  isCheckingFirmware: Boolean,
  onCheckFirmware: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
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
          Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(8.dp))
          Text("Firmware & System Info", style = MaterialTheme.typography.titleMedium)
        }
        FilledTonalButton(
          onClick = onCheckFirmware,
          enabled = !isCheckingFirmware,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier.height(40.dp).testTag("check_firmware_button"),
        ) {
          if (isCheckingFirmware) {
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              Icons.Filled.Refresh,
              contentDescription = "Check firmware update",
              modifier = Modifier.size(15.dp),
            )
          }
          Spacer(Modifier.width(4.dp))
          Text(if (isCheckingFirmware) "Checking" else "Check", maxLines = 1, softWrap = false)
        }
      }
      Spacer(Modifier.height(6.dp))
      FirmwareSystemInfoRows(status = status, sysTools = sysTools)
    }
  }
}

@Composable
fun FirmwareSystemInfoDialog(
  status: StatusResponse?,
  sysTools: SysToolsResponse?,
  isCheckingFirmware: Boolean,
  onCheckFirmware: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text("Firmware & System Info")
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        FirmwareSystemInfoRows(status = status, sysTools = sysTools)
        Spacer(Modifier.height(10.dp))
        Text(
          text = "WAN & Gateway Telemetry",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(4.dp))
        WanGatewayTelemetryRows(status = status)
      }
    },
    confirmButton = {
      FilledTonalButton(
        onClick = onCheckFirmware,
        enabled = !isCheckingFirmware,
        modifier = Modifier.height(48.dp).testTag("dialog_check_firmware_button"),
      ) {
        if (isCheckingFirmware) {
          CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
        } else {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text(if (isCheckingFirmware) "Checking..." else "Check Update")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(48.dp).testTag("dialog_close_firmware_info_button"),
      ) {
        Text("Close")
      }
    },
  )
}

@Composable
private fun FirmwareSystemInfoRows(
  status: StatusResponse?,
  sysTools: SysToolsResponse?,
) {
  val sysTime = sysTools?.sysTime ?: status?.sysTime
  val sysInfo = sysTools?.systemInfo ?: status?.systemInfo
  val firmwareVer =
    sysTools?.softWare?.softVersion?.ifBlank { sysInfo?.softVersion.orEmpty() }
      ?: sysInfo?.softVersion.orEmpty()
  val hasUpdate =
    sysTools?.hasNewSoftVersion?.hasNewSoftVersion.equals("true", ignoreCase = true) ||
      status?.hasNewSoftVersion?.hasNewSoftVersion.equals("true", ignoreCase = true)
  val timeSyncLabel =
    if (sysTime?.internetState.equals("true", ignoreCase = true)) {
      "Synced with internet"
    } else {
      sysTime?.sysTimeSntpType?.replaceFirstChar { it.uppercase() }.orEmpty().ifBlank { "Manual" }
    }

  TelemetryKeyValueRow("Firmware", firmwareVer.ifBlank { "—" })
  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  TelemetryKeyValueRow(
    label = "Firmware Status",
    value = if (hasUpdate) "Update Available" else "Up to Date",
    valueColor = if (hasUpdate) AmberUpload else EmeraldOnline,
  )
  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  TelemetryKeyValueRow("Router Clock", sysTime?.sysTimecurrentTime.orEmpty().ifBlank { "—" })
  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  TelemetryKeyValueRow(
    label = "Time Zone",
    value = RouterFormatters.formatTimeZone(sysTime?.sysTimeZone.orEmpty()),
  )
  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  TelemetryKeyValueRow("Time Sync", timeSyncLabel)
  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  TelemetryKeyValueRow("HikRouter App", "${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})")
}

@Composable
private fun WanGatewayTelemetryRows(
  status: StatusResponse?,
) {
  val sys = status?.systemInfo
  val wanAdv = status?.wanAdvCfg

  TelemetryKeyValueRow("WAN IPv4", sys?.statusWanIP.orEmpty().ifBlank { "—" }, valueColor = CyanTelemetry)
  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  TelemetryKeyValueRow("Gateway", sys?.statusWanGateway.orEmpty().ifBlank { "—" })
  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  TelemetryKeyValueRow(
    "DNS Servers",
    listOfNotNull(
        sys?.statusWanDns1?.takeIf { it.isNotBlank() },
        sys?.statusWanDns2?.takeIf { it.isNotBlank() },
      )
      .joinToString(" / ")
      .ifBlank { "—" },
  )
  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  TelemetryKeyValueRow("LAN IP", sys?.lanIP ?: "192.168.0.1")
  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  TelemetryKeyValueRow("WAN MAC", sys?.statusWanMAC.orEmpty().ifBlank { "—" })
  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
  TelemetryKeyValueRow(
    "MTU / Link",
    "${wanAdv?.wanMTUCurrent ?: "1480"} / ${wanAdv?.wanSpeedCurrent ?: "100"} Mbps",
  )
}
