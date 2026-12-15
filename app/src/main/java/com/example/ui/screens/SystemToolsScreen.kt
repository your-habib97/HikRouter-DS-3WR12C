package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.RemoteWebDto
import com.example.ui.RouterUiState
import com.example.ui.components.RebootConfirmDialog
import com.example.ui.components.TelemetryKeyValueRow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoDataStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemToolsScreen(
  uiState: RouterUiState,
  onRunDiagnostic: (String) -> Unit,
  onPollingIntervalChange: (Int) -> Unit,
  onSaveRemoteWeb: (RemoteWebDto) -> Unit,
  onChangePassword: (oldPwd: String, newPwd: String) -> Unit,
  onEditSavedCredentials: () -> Unit,
  onReboot: () -> Unit,
  onExecuteRawApi: (method: String, path: String, params: String) -> Unit,
) {
  val sysTools = uiState.sysTools
  val baseRemote = sysTools?.remoteWeb ?: RemoteWebDto()

  var pingTarget by remember { mutableStateOf("8.8.8.8") }
  var remoteEn by remember(baseRemote) { mutableStateOf(baseRemote.remoteWebEn == "true") }
  var remotePort by remember(baseRemote) { mutableStateOf(baseRemote.remoteWebPort) }

  var showPasswordDialog by remember { mutableStateOf(false) }
  var showRebootDialog by remember { mutableStateOf(false) }

  var rawMethod by remember { mutableStateOf("GET") }
  var rawPath by remember { mutableStateOf("/goform/getStatus?modules=internetStatus,deviceStatistics") }
  var rawBody by remember { mutableStateOf("") }

  if (showPasswordDialog) {
    ChangePasswordDialog(
      onDismiss = { showPasswordDialog = false },
      onConfirm = { oldPwd, newPwd ->
        onChangePassword(oldPwd, newPwd)
        showPasswordDialog = false
      },
    )
  }

  if (showRebootDialog) {
    RebootConfirmDialog(
      onDismiss = { showRebootDialog = false },
      onConfirm = {
        showRebootDialog = false
        onReboot()
      },
      confirmButtonTag = "confirm_reboot_button",
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("System Tools", style = MaterialTheme.typography.headlineMedium)
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = BuildConfig.VERSION_NAME,
            style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }

    // Network Diagnostics Card
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.NetworkCheck, contentDescription = null, tint = EmeraldOnline)
            Spacer(Modifier.width(8.dp))
            Text("Latency & Connectivity Probe", style = MaterialTheme.typography.titleMedium)
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf("8.8.8.8", "1.1.1.1", "192.168.0.1").forEach { preset ->
              FilterChip(
                selected = pingTarget == preset,
                onClick = { pingTarget = preset },
                label = { Text(preset, style = MonoDataStyle, maxLines = 1, softWrap = false) },
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = pingTarget,
              onValueChange = { pingTarget = it },
              label = { Text("Host or IP") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.weight(1f).testTag("diag_host_input"),
            )
            Button(
              onClick = { onRunDiagnostic(pingTarget) },
              enabled = !uiState.isRunningDiagnostic,
              modifier = Modifier.height(50.dp).testTag("diag_run_button"),
            ) {
              Text(if (uiState.isRunningDiagnostic) "..." else "Probe", maxLines = 1)
            }
          }

          if (uiState.diagnosticOutput.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = uiState.diagnosticOutput,
                style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                color = CyanTelemetry,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      }
    }

    // Router Maintenance & Polling Card
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Router Maintenance", style = MaterialTheme.typography.titleMedium)
          }

          Text("Live Polling Interval", style = MaterialTheme.typography.labelMedium)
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

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Remote Web Management", style = MaterialTheme.typography.titleSmall)
              Text(
                "Allow WAN access on port $remotePort",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(checked = remoteEn, onCheckedChange = { remoteEn = it })
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = remotePort,
              onValueChange = { remotePort = it.filter { ch -> ch.isDigit() } },
              label = { Text("Remote Port") },
              enabled = remoteEn,
              singleLine = true,
              textStyle = MonoDataStyle,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(
              onClick = {
                onSaveRemoteWeb(
                  baseRemote.copy(
                    remoteWebEn = remoteEn.toString(),
                    remoteWebPort = remotePort,
                  )
                )
              },
              enabled = !uiState.isSaving,
              modifier = Modifier.height(50.dp).testTag("save_remote_web_button"),
            ) {
              Text("Save", maxLines = 1)
            }
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
              onClick = { showPasswordDialog = true },
              modifier = Modifier.weight(1f).height(46.dp).testTag("change_admin_pwd_button"),
            ) {
              Icon(Icons.Filled.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(5.dp))
              Text("Router Pwd", maxLines = 1, softWrap = false)
            }

            Button(
              onClick = { showRebootDialog = true },
              colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
              modifier = Modifier.weight(1f).height(46.dp).testTag("reboot_router_button"),
            ) {
              Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(5.dp))
              Text("Reboot", maxLines = 1, softWrap = false)
            }
          }

          OutlinedButton(
            onClick = onEditSavedCredentials,
            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("edit_saved_gateway_pwd_button"),
          ) {
            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Update Saved App Gateway / Password", maxLines = 1, softWrap = false)
          }
        }
      }
    }

    // Hardware & Firmware Info
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Firmware & System Info", style = MaterialTheme.typography.titleMedium)
          }
          Spacer(Modifier.height(6.dp))
          TelemetryKeyValueRow("Firmware", sysTools?.softWare?.softVersion.orEmpty())
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow("Router Clock", sysTools?.sysTime?.sysTimecurrentTime.orEmpty())
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow("IPv6 Module", sysTools?.productInfo?.hasIpv6Module ?: "—")
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow("Gigabit PHY", sysTools?.productInfo?.is_1000M ?: "—")
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow("HikRouter App", "${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})")
        }
      }
    }

    // Built-in /goform/ API Inspector & Tester
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.BugReport, contentDescription = null, tint = CyanTelemetry)
            Spacer(Modifier.width(8.dp))
            Text("API Payload Inspector", style = MaterialTheme.typography.titleMedium)
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("GET", "POST").forEach { m ->
              FilterChip(
                selected = rawMethod == m,
                onClick = { rawMethod = m },
                label = { Text(m, maxLines = 1, softWrap = false) },
              )
            }
          }

          OutlinedTextField(
            value = rawPath,
            onValueChange = { rawPath = it },
            label = { Text("Endpoint Path") },
            singleLine = true,
            textStyle = MonoDataStyle,
            modifier = Modifier.fillMaxWidth().testTag("inspector_path_input"),
          )

          if (rawMethod == "POST") {
            OutlinedTextField(
              value = rawBody,
              onValueChange = { rawBody = it },
              label = { Text("Form Key=Value (one per line or &)") },
              textStyle = MonoDataStyle,
              minLines = 2,
              modifier = Modifier.fillMaxWidth().testTag("inspector_body_input"),
            )
          }

          Button(
            onClick = { onExecuteRawApi(rawMethod, rawPath, rawBody) },
            enabled = !uiState.isSaving,
            modifier = Modifier.fillMaxWidth().testTag("inspector_send_button"),
          ) {
            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Send to Router", maxLines = 1)
          }

          if (uiState.rawApiResult.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = uiState.rawApiResult.take(1600),
                style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                color = EmeraldOnline,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          if (uiState.apiLogs.isNotEmpty()) {
            Text("Recent HTTP Calls", style = MaterialTheme.typography.labelLarge)
            uiState.apiLogs.take(8).forEach { log ->
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "${log.method} • ${log.statusCode} • ${log.durationMs}ms",
                      style = MonoDataStyle.copy(
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                        fontWeight = FontWeight.Bold,
                      ),
                      color = CyanTelemetry,
                    )
                    Text(
                      text = log.timestamp,
                      style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Text(
                    text = log.endpoint,
                    style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ChangePasswordDialog(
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
