package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.IntruderAlertRecord
import com.example.data.model.IntruderAlertStatus
import com.example.data.repository.IntruderMonitorState
import com.example.data.repository.RestoreBackupSummary
import com.example.data.repository.RouterConfigBackupCodec
import com.example.monitor.IntruderNotificationHelper
import com.example.ui.RouterUiState
import com.example.ui.components.TelemetryKeyValueRow
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoDataStyle
import com.example.util.RouterFormatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
  uiState: RouterUiState,
  onToggleIntruderMonitor: (Boolean) -> Unit,
  onIntruderIntervalChange: (Int) -> Unit,
  onTrustIntruderAlert: (IntruderAlertRecord) -> Unit,
  onBlockIntruderAlert: (IntruderAlertRecord) -> Unit,
  onClearIntruderAlerts: () -> Unit,
  onNotificationPermissionDenied: () -> Unit,
  onToggleAutoMaintenance: (Boolean) -> Unit,
  onCheckFirmware: () -> Unit,
  onPollingIntervalChange: (Int) -> Unit,
  onChangePassword: (oldPwd: String, newPwd: String) -> Unit,
  onEditSavedCredentials: () -> Unit,
  onExportConfig: (Uri) -> Unit,
  onImportConfig: (Uri) -> Unit,
  onConfirmRestoreBackup: () -> Unit,
  onDismissRestorePreview: () -> Unit,
) {
  val context = LocalContext.current
  val status = uiState.status
  val sysTools = uiState.sysTools
  var showPasswordDialog by remember { mutableStateOf(false) }

  val exportCfgLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
      if (uri != null) {
        onExportConfig(uri)
      }
    }

  val importCfgLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri != null) {
        onImportConfig(uri)
      }
    }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      if (granted) {
        onToggleIntruderMonitor(true)
      } else {
        onNotificationPermissionDenied()
      }
    }

  if (showPasswordDialog) {
    ChangeRouterPasswordDialog(
      onDismiss = { showPasswordDialog = false },
      onConfirm = { oldPwd, newPwd ->
        onChangePassword(oldPwd, newPwd)
        showPasswordDialog = false
      },
    )
  }

  uiState.pendingRestoreSummary?.let { summary ->
    RestoreBackupConfirmDialog(
      summary = summary,
      onDismiss = onDismissRestorePreview,
      onConfirm = onConfirmRestoreBackup,
    )
  }

  val monitorRuntime = uiState.intruderMonitorRuntime
  val monitorBadgeColor =
    when {
      !uiState.userPrefs.intruderMonitorEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
      monitorRuntime.state == IntruderMonitorState.ACTIVE -> EmeraldOnline
      monitorRuntime.state == IntruderMonitorState.PAUSED_SESSION_LIMIT -> CoralAlert
      else -> AmberUpload
    }
  val monitorBadgeLabel =
    when {
      !uiState.userPrefs.intruderMonitorEnabled -> "Off"
      monitorRuntime.state == IntruderMonitorState.OFF -> "Starting..."
      else -> monitorRuntime.state.label
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text("Router Tools & Watch", style = MaterialTheme.typography.headlineMedium)
    }

    // Intruder Watch Card (Foreground Live Monitor)
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border =
          BorderStroke(
            width = 1.dp,
            color =
              if (uiState.userPrefs.intruderMonitorEnabled) {
                monitorBadgeColor.copy(alpha = 0.6f)
              } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
              },
          ),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = "Intruder Watch",
                tint = if (uiState.userPrefs.intruderMonitorEnabled) monitorBadgeColor else CyanTelemetry,
              )
              Spacer(Modifier.width(8.dp))
              Column {
                Text("Intruder Watch", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "Alert when an unseen MAC joins Wi-Fi",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = uiState.userPrefs.intruderMonitorEnabled,
              onCheckedChange = { enable ->
                if (!enable) {
                  onToggleIntruderMonitor(false)
                } else if (
                  Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                  !IntruderNotificationHelper.hasNotificationPermission(context)
                ) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onToggleIntruderMonitor(true)
                }
              },
              modifier = Modifier.testTag("intruder_watch_switch"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = monitorBadgeColor.copy(alpha = 0.14f),
            ) {
              Text(
                text = monitorBadgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = monitorBadgeColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            if (monitorRuntime.lastCheckedMs > 0L) {
              Text(
                text = "Last check: ${formatClockTime(monitorRuntime.lastCheckedMs)}",
                style = MonoDataStyle.copy(
                  fontSize = MaterialTheme.typography.labelSmall.fontSize,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              )
            }
          }

          Text(
            text =
              "Runs only when toggled ON and connected over local Wi-Fi or Tailscale VPN. " +
                "Safely pauses offline and protects DS-3WR12C's 4-session admin limit.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          AnimatedVisibility(visible = uiState.userPrefs.intruderMonitorEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              if (monitorRuntime.detailMessage.isNotBlank()) {
                Text(
                  text = monitorRuntime.detailMessage,
                  style = MaterialTheme.typography.labelSmall,
                  color = monitorBadgeColor,
                )
              }
              Text("Monitor Check Interval", style = MaterialTheme.typography.labelMedium)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                listOf(30, 45, 60).forEach { sec ->
                  FilterChip(
                    selected = uiState.userPrefs.intruderPollIntervalSec == sec,
                    onClick = { onIntruderIntervalChange(sec) },
                    label = { Text("${sec}s", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("intruder_interval_${sec}s"),
                  )
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.NotificationsActive,
                contentDescription = null,
                tint = AmberUpload,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Unknown Device Alerts (${uiState.intruderAlerts.size})",
                style = MaterialTheme.typography.labelLarge,
              )
            }
            if (uiState.intruderAlerts.isNotEmpty()) {
              TextButton(
                onClick = onClearIntruderAlerts,
                modifier = Modifier.testTag("clear_intruder_alerts_button"),
              ) {
                Text("Clear")
              }
            }
          }

          if (uiState.intruderAlerts.isEmpty()) {
            Text(
              text = "No unknown MAC alerts yet. Turning Intruder Watch on saves current online devices as known.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              uiState.intruderAlerts.take(8).forEach { alert ->
                IntruderAlertRow(
                  alert = alert,
                  isSaving = uiState.isSaving,
                  onTrust = { onTrustIntruderAlert(alert) },
                  onBlock = { onBlockIntruderAlert(alert) },
                )
              }
            }
          }
        }
      }
    }

    // Auto Maintenance Card
    item {
      val autoMaintEnabled =
        sysTools?.softWare?.autoMaintenanceEn.equals("true", ignoreCase = true)

      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text("Auto Maintenance", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Auto-reboots once during 2:00–5:30 AM if traffic < 3 KB/s",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = autoMaintEnabled,
            onCheckedChange = onToggleAutoMaintenance,
            enabled = !uiState.isSaving,
            modifier = Modifier.testTag("auto_maintenance_switch"),
          )
        }
      }
    }

    // Firmware & System Info Card
    item {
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
              Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text("Firmware & System Info", style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalButton(
              onClick = onCheckFirmware,
              enabled = !uiState.isCheckingFirmware,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier.height(36.dp).testTag("check_firmware_button"),
            ) {
              if (uiState.isCheckingFirmware) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
              } else {
                Icon(Icons.Filled.Refresh, contentDescription = "Check firmware update", modifier = Modifier.size(15.dp))
              }
              Spacer(Modifier.width(4.dp))
              Text(if (uiState.isCheckingFirmware) "Checking" else "Check", maxLines = 1, softWrap = false)
            }
          }
          Spacer(Modifier.height(6.dp))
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
      }
    }

    // Config Backup & Restore (.cfg) Card
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.testTag("config_backup_card"),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Backup,
              contentDescription = "Configuration backup",
              tint = CyanTelemetry,
            )
            Spacer(Modifier.width(8.dp))
            Column {
              Text("Config Backup (.cfg)", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Export or restore Wi-Fi, WAN, LAN, MAC filter & icons",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Text(
            text =
              "Saves a portable .cfg snapshot on your device without needing storage permissions. " +
                "Router admin login password is never included.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                exportCfgLauncher.launch(RouterConfigBackupCodec.defaultFileName())
              },
              enabled = !uiState.isExportingConfig && !uiState.isRestoringConfig,
              modifier = Modifier.weight(1f).height(48.dp).testTag("export_cfg_button"),
            ) {
              if (uiState.isExportingConfig) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(17.dp))
              }
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (uiState.isExportingConfig) "Exporting..." else "Export .cfg",
                maxLines = 1,
                softWrap = false,
              )
            }

            OutlinedButton(
              onClick = {
                importCfgLauncher.launch(arrayOf("application/octet-stream", "application/json", "text/plain", "*/*"))
              },
              enabled = !uiState.isExportingConfig && !uiState.isRestoringConfig,
              modifier = Modifier.weight(1f).height(48.dp).testTag("restore_cfg_button"),
            ) {
              if (uiState.isRestoringConfig) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              } else {
                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(17.dp))
              }
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (uiState.isRestoringConfig) "Restoring..." else "Restore .cfg",
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }
    }

    // Router Admin & App Polling Settings Card
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Router Admin & App", style = MaterialTheme.typography.titleMedium)
          }

          Text("Live Dashboard Polling Interval", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf(2, 3, 5, 10).forEach { sec ->
              FilterChip(
                selected = uiState.userPrefs.pollingIntervalSec == sec,
                onClick = { onPollingIntervalChange(sec) },
                label = { Text("${sec}s", maxLines = 1, softWrap = false) },
              )
            }
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
              onClick = { showPasswordDialog = true },
              modifier = Modifier.weight(1f).height(48.dp).testTag("change_admin_pwd_button"),
            ) {
              Icon(Icons.Filled.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(5.dp))
              Text("Router Pwd", maxLines = 1, softWrap = false)
            }

            OutlinedButton(
              onClick = onEditSavedCredentials,
              modifier = Modifier.weight(1f).height(48.dp).testTag("edit_saved_gateway_pwd_button"),
            ) {
              Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(5.dp))
              Text("App Login", maxLines = 1, softWrap = false)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun IntruderAlertRow(
  alert: IntruderAlertRecord,
  isSaving: Boolean,
  onTrust: () -> Unit,
  onBlock: () -> Unit,
) {
  val statusColor =
    when (alert.status) {
      IntruderAlertStatus.PENDING -> AmberUpload
      IntruderAlertStatus.TRUSTED -> EmeraldOnline
      IntruderAlertStatus.BLOCKED -> CoralAlert
    }
  val statusText =
    when (alert.status) {
      IntruderAlertStatus.PENDING -> "Unverified"
      IntruderAlertStatus.TRUSTED -> "Trusted"
      IntruderAlertStatus.BLOCKED -> "Blocked"
    }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = statusColor.copy(alpha = 0.08f),
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.3f)),
    modifier = Modifier.fillMaxWidth().testTag("intruder_alert_${alert.normalizedMac}"),
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = alert.displayName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${alert.ip.ifBlank { "No IP" }} • ${alert.mac.uppercase()}",
            style = MonoDataStyle.copy(
              fontSize = MaterialTheme.typography.labelSmall.fontSize,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = statusColor.copy(alpha = 0.16f),
        ) {
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = statusColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      if (alert.status == IntruderAlertStatus.PENDING) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onTrust,
            enabled = !isSaving,
            modifier = Modifier.weight(1f).height(48.dp).testTag("trust_alert_${alert.normalizedMac}"),
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldOnline)
            Spacer(Modifier.width(5.dp))
            Text("Trust", maxLines = 1, softWrap = false)
          }
          Button(
            onClick = onBlock,
            enabled = !isSaving,
            colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
            modifier = Modifier.weight(1f).height(48.dp).testTag("block_alert_${alert.normalizedMac}"),
          ) {
            Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("Block", maxLines = 1, softWrap = false)
          }
        }
      }
    }
  }
}

@Composable
private fun ChangeRouterPasswordDialog(
  onDismiss: () -> Unit,
  onConfirm: (oldPwd: String, newPwd: String) -> Unit,
) {
  var oldPwd by remember { mutableStateOf("") }
  var newPwd by remember { mutableStateOf("") }
  var confirmPwd by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Update Router Password") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = oldPwd,
          onValueChange = { oldPwd = it },
          label = { Text("Current Password") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
        )
        OutlinedTextField(
          value = newPwd,
          onValueChange = { newPwd = it },
          label = { Text("New Password") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
        )
        OutlinedTextField(
          value = confirmPwd,
          onValueChange = { confirmPwd = it },
          label = { Text("Confirm New Password") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          isError = confirmPwd.isNotEmpty() && newPwd != confirmPwd,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(oldPwd, newPwd) },
        enabled = oldPwd.isNotEmpty() && newPwd.length >= 4 && newPwd == confirmPwd,
      ) {
        Text("Update")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun RestoreBackupConfirmDialog(
  summary: RestoreBackupSummary,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Restore Backup (.cfg)?") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Review the settings contained in this backup before applying them to your router:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        TelemetryKeyValueRow("Router", summary.routerLabel)
        TelemetryKeyValueRow("Firmware", summary.firmwareLabel)
        TelemetryKeyValueRow("Exported", summary.exportedAt)
        TelemetryKeyValueRow("Wi-Fi", summary.wifiSsidSummary)
        TelemetryKeyValueRow("WAN / LAN", "${summary.wanTypeLabel} / ${summary.lanSubnetLabel}")
        TelemetryKeyValueRow("MAC Filter", summary.macFilterSummary)
        TelemetryKeyValueRow("Static IPs", summary.staticBindingCount.toString())
        if (summary.customIconCount > 0) {
          TelemetryKeyValueRow("Custom Icons", summary.customIconCount.toString())
        }
        if (summary.includesLocalhostWarning) {
          Spacer(Modifier.height(4.dp))
          Text(
            text =
              "Warning: Backup uses Whitelist mode and may not include your current admin device MAC. " +
                "Restoring could disconnect this device from Wi-Fi.",
            style = MaterialTheme.typography.bodySmall,
            color = CoralAlert,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          if (summary.includesLocalhostWarning) ButtonDefaults.buttonColors(containerColor = CoralAlert)
          else ButtonDefaults.buttonColors(),
        modifier = Modifier.height(48.dp).testTag("confirm_restore_cfg_button"),
      ) {
        Text("Restore Settings")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(48.dp).testTag("cancel_restore_cfg_button"),
      ) {
        Text("Cancel")
      }
    },
  )
}

private fun formatClockTime(timeMs: Long): String {
  if (timeMs <= 0L) return "—"
  return SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date(timeMs))
}
