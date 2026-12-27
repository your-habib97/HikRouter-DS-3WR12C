package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.repository.PendingNativeCfgRestore
import com.example.data.repository.RestoreBackupSummary
import com.example.data.repository.RouterConfigBackupCodec
import com.example.ui.RouterUiState
import com.example.ui.components.TelemetryKeyValueRow
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanTelemetry

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
  uiState: RouterUiState,
  onToggleAutoMaintenance: (Boolean) -> Unit,
  onPollingIntervalChange: (Int) -> Unit,
  onChangePassword: (oldPwd: String, newPwd: String) -> Unit,
  onEditSavedCredentials: () -> Unit,
  onExportConfig: (Uri) -> Unit,
  onImportConfig: (Uri) -> Unit,
  onConfirmRestoreBackup: () -> Unit,
  onDismissRestorePreview: () -> Unit,
  onConfirmNativeRestore: () -> Unit,
  onDismissNativeRestore: () -> Unit,
) {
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

  uiState.pendingNativeRestore?.let { nativePending ->
    RestoreNativeCfgConfirmDialog(
      pending = nativePending,
      onDismiss = onDismissNativeRestore,
      onConfirm = onConfirmNativeRestore,
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text("Router Tools", style = MaterialTheme.typography.headlineMedium)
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
                text = "2:00–5:30 AM idle reboot",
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

    // Backup & Restore (.cfg) Card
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
              contentDescription = "Backup and restore",
              tint = CyanTelemetry,
            )
            Spacer(Modifier.width(8.dp))
            Text("Backup & Restore", style = MaterialTheme.typography.titleMedium)
          }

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

@Composable
private fun RestoreNativeCfgConfirmDialog(
  pending: PendingNativeCfgRestore,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Upload & Restore RouterCfm.cfg?") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TelemetryKeyValueRow("File", pending.fileName)
        TelemetryKeyValueRow("Size", pending.sizeLabel)
        Spacer(Modifier.height(2.dp))
        Text(
          text = "Settings will be replaced and the router will reboot (~40s).",
          style = MaterialTheme.typography.bodySmall,
          color = AmberUpload,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        modifier = Modifier.height(48.dp).testTag("confirm_native_restore_button"),
      ) {
        Text("Upload & Reboot")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(48.dp).testTag("cancel_native_restore_button"),
      ) {
        Text("Cancel")
      }
    },
  )
}
