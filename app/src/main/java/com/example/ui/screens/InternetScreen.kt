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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.LanCfgDto
import com.example.data.model.WanAdvCfgDto
import com.example.data.model.WanBasicCfgDto
import com.example.ui.RouterUiState
import com.example.ui.components.SpeedTestCard
import com.example.ui.components.TelemetryKeyValueRow
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoDataStyle
import com.example.util.RouterFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InternetScreen(
  uiState: RouterUiState,
  onStartSpeedTest: () -> Unit,
  onStopSpeedTest: () -> Unit,
  onSaveWan: (WanBasicCfgDto, WanAdvCfgDto) -> Unit,
  onSaveLan: (LanCfgDto) -> Unit,
  onCheckFirmware: () -> Unit,
  onPollingIntervalChange: (Int) -> Unit,
  onChangePassword: (oldPwd: String, newPwd: String) -> Unit,
  onEditSavedCredentials: () -> Unit,
) {
  val wan = uiState.wan
  val status = uiState.status
  val sysTools = uiState.sysTools
  val baseWan = wan?.wanBasicCfg ?: WanBasicCfgDto()
  val baseAdv = wan?.wanAdvCfg ?: WanAdvCfgDto()
  val baseLan = wan?.lanCfg ?: LanCfgDto()
  var showPasswordDialog by remember { mutableStateOf(false) }

  var wanType by remember(baseWan) { mutableStateOf(baseWan.wanType.ifBlank { "pppoe" }) }
  var pppoeUser by remember(baseWan) { mutableStateOf(baseWan.wanPPPoEUser) }
  var pppoePwd by remember(baseWan) { mutableStateOf(baseWan.wanPPPoEPwd) }
  var showPppoePwd by remember { mutableStateOf(false) }

  var staticIp by remember(baseWan) { mutableStateOf(baseWan.wanIP) }
  var staticMask by remember(baseWan) { mutableStateOf(baseWan.wanMask) }
  var staticGw by remember(baseWan) { mutableStateOf(baseWan.wanGateway) }
  var dns1 by remember(baseWan) { mutableStateOf(baseWan.wanDns1) }
  var dns2 by remember(baseWan) { mutableStateOf(baseWan.wanDns2) }

  var mtu by remember(baseAdv) { mutableStateOf(baseAdv.wanMTU) }
  var wanSpeed by remember(baseAdv) { mutableStateOf(baseAdv.wanSpeed) }
  var macClone by remember(baseAdv) { mutableStateOf(baseAdv.macClone) }
  var customMac by remember(baseAdv) { mutableStateOf(baseAdv.macCurrentWan) }

  var lanIp by remember(baseLan) { mutableStateOf(baseLan.lanIP) }
  var lanMask by remember(baseLan) { mutableStateOf(baseLan.lanMask) }
  var dhcpEn by remember(baseLan) { mutableStateOf(baseLan.dhcpEn == "true") }
  var dhcpStart by remember(baseLan) { mutableStateOf(baseLan.lanDhcpStartIP) }
  var dhcpEnd by remember(baseLan) { mutableStateOf(baseLan.lanDhcpEndIP) }

  if (showPasswordDialog) {
    ChangeRouterPasswordDialog(
      onDismiss = { showPasswordDialog = false },
      onConfirm = { oldPwd, newPwd ->
        onChangePassword(oldPwd, newPwd)
        showPasswordDialog = false
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text("Internet & Speed Test", style = MaterialTheme.typography.headlineMedium)
    }

    // Real Speed Test Card (Download, Upload, Ping)
    item {
      SpeedTestCard(
        state = uiState.speedTest,
        onStartTest = onStartSpeedTest,
        onStopTest = onStopSpeedTest,
      )
    }

    // WAN Connection Card
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("WAN Connection", style = MaterialTheme.typography.titleMedium)
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf("pppoe" to "PPPoE", "dhcp" to "Dynamic IP", "static" to "Static IP").forEach {
              (value, label) ->
              FilterChip(
                selected = wanType.equals(value, ignoreCase = true),
                onClick = { wanType = value },
                label = { Text(label, maxLines = 1, softWrap = false) },
                modifier = Modifier.testTag("wan_type_$value"),
              )
            }
          }

          if (wanType.equals("pppoe", ignoreCase = true)) {
            OutlinedTextField(
              value = pppoeUser,
              onValueChange = { pppoeUser = it },
              label = { Text("PPPoE Username") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.fillMaxWidth().testTag("wan_pppoe_user_input"),
            )
            OutlinedTextField(
              value = pppoePwd,
              onValueChange = { pppoePwd = it },
              label = { Text("PPPoE Password") },
              singleLine = true,
              visualTransformation =
                if (showPppoePwd) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(onClick = { showPppoePwd = !showPppoePwd }) {
                  Icon(
                    if (showPppoePwd) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = "Toggle PPPoE password",
                  )
                }
              },
              modifier = Modifier.fillMaxWidth().testTag("wan_pppoe_pwd_input"),
            )
          }

          if (wanType.equals("static", ignoreCase = true)) {
            OutlinedTextField(
              value = staticIp,
              onValueChange = { staticIp = it },
              label = { Text("Static IPv4 Address") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = staticMask,
              onValueChange = { staticMask = it },
              label = { Text("Subnet Mask") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = staticGw,
              onValueChange = { staticGw = it },
              label = { Text("Default Gateway") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = dns1,
              onValueChange = { dns1 = it },
              label = { Text("Primary DNS") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.weight(1f).testTag("wan_dns1_input"),
            )
            OutlinedTextField(
              value = dns2,
              onValueChange = { dns2 = it },
              label = { Text("Secondary DNS") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.weight(1f).testTag("wan_dns2_input"),
            )
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = mtu,
              onValueChange = { mtu = it.filter { ch -> ch.isDigit() } },
              label = { Text("MTU") },
              singleLine = true,
              textStyle = MonoDataStyle,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f).testTag("wan_mtu_input"),
            )
            Column(modifier = Modifier.weight(1.4f)) {
              Text("WAN Speed", style = MaterialTheme.typography.labelSmall)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                listOf("Auto", "100").forEach { sp ->
                  FilterChip(
                    selected = wanSpeed.equals(sp, ignoreCase = true),
                    onClick = { wanSpeed = sp },
                    label = { Text(if (sp == "Auto") "Auto" else "100M", maxLines = 1, softWrap = false) },
                  )
                }
              }
            }
          }

          Text("MAC Address Clone", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            FilterChip(
              selected = macClone == "default",
              onClick = {
                macClone = "default"
                customMac = baseAdv.macRouter
              },
              label = { Text("Default", maxLines = 1, softWrap = false) },
            )
            FilterChip(
              selected = macClone == "clone",
              onClick = {
                macClone = "clone"
                customMac = baseAdv.macHost.ifBlank { baseAdv.macCurrentWan }
              },
              label = { Text("Clone Device", maxLines = 1, softWrap = false) },
            )
            FilterChip(
              selected = macClone == "manual",
              onClick = { macClone = "manual" },
              label = { Text("Manual", maxLines = 1, softWrap = false) },
            )
          }

          OutlinedTextField(
            value = customMac,
            onValueChange = { customMac = it },
            label = { Text("Active WAN MAC") },
            enabled = macClone == "manual",
            singleLine = true,
            textStyle = MonoDataStyle,
            modifier = Modifier.fillMaxWidth(),
          )

          Button(
            onClick = {
              onSaveWan(
                baseWan.copy(
                  wanType = wanType,
                  wanPPPoEUser = pppoeUser,
                  wanPPPoEPwd = pppoePwd,
                  wanIP = staticIp,
                  wanMask = staticMask,
                  wanGateway = staticGw,
                  wanDns1 = dns1,
                  wanDns2 = dns2,
                ),
                baseAdv.copy(
                  wanType = wanType,
                  wanMTU = mtu,
                  wanSpeed = wanSpeed,
                  macClone = macClone,
                  macCurrentWan = customMac,
                ),
              )
            },
            enabled = !uiState.isSaving,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wan_save_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(if (uiState.isSaving) "Applying..." else "Apply Internet Settings", maxLines = 1)
          }
        }
      }
    }

    // LAN & DHCP Card
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Lan, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("LAN & DHCP Server", style = MaterialTheme.typography.titleMedium)
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = lanIp,
              onValueChange = { lanIp = it },
              label = { Text("LAN IP") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = lanMask,
              onValueChange = { lanMask = it },
              label = { Text("Subnet Mask") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.weight(1f),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Enable DHCP Server", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = dhcpEn, onCheckedChange = { dhcpEn = it })
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = dhcpStart,
              onValueChange = { dhcpStart = it },
              label = { Text("DHCP Start IP") },
              enabled = dhcpEn,
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = dhcpEnd,
              onValueChange = { dhcpEnd = it },
              label = { Text("DHCP End IP") },
              enabled = dhcpEn,
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.weight(1f),
            )
          }

          Button(
            onClick = {
              onSaveLan(
                baseLan.copy(
                  lanIP = lanIp,
                  lanMask = lanMask,
                  dhcpEn = dhcpEn.toString(),
                  lanDhcpStartIP = dhcpStart,
                  lanDhcpEndIP = dhcpEnd,
                )
              )
            },
            enabled = !uiState.isSaving,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lan_save_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("Save LAN & DHCP", maxLines = 1)
          }
        }
      }
    }

    // Firmware, Auto Maintenance & System Info Card
    item {
      val sysTime = sysTools?.sysTime ?: status?.sysTime
      val sysInfo = sysTools?.systemInfo ?: status?.systemInfo
      val inetStatus = wan?.internetStatus ?: status?.internetStatus
      val firmwareVer =
        sysTools?.softWare?.softVersion?.ifBlank { sysInfo?.softVersion.orEmpty() }
          ?: sysInfo?.softVersion.orEmpty()
      val hasUpdate =
        sysTools?.hasNewSoftVersion?.hasNewSoftVersion.equals("true", ignoreCase = true) ||
          status?.hasNewSoftVersion?.hasNewSoftVersion.equals("true", ignoreCase = true)
      val autoMaintEnabled =
        sysTools?.softWare?.autoMaintenanceEn.equals("true", ignoreCase = true)
      val wanConnected =
        RouterFormatters.isWanOnline(
          wanConnectStatus = inetStatus?.wanConnectStatus.orEmpty(),
          internetState = sysTime?.internetState,
          wanIp = sysInfo?.statusWanIP,
        )
      val wanStatusLabel =
        RouterFormatters.decodeWanStatusLabel(
          wanConnectStatus = inetStatus?.wanConnectStatus.orEmpty(),
          internetState = sysTime?.internetState,
          wanIp = sysInfo?.statusWanIP,
        )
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
          TelemetryKeyValueRow(
            label = "Auto Maintenance",
            value = if (autoMaintEnabled) "Enabled (02:00–05:30)" else "Disabled",
            valueColor = if (autoMaintEnabled) EmeraldOnline else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "Auto-reboots once during 2:00–5:30 AM when rate < 3 KB/s",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp),
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow(
            label = "System Status",
            value = wanStatusLabel,
            valueColor = if (wanConnected) EmeraldOnline else AmberUpload,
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
          TelemetryKeyValueRow(
            label = "IPv6 Module",
            value = sysTools?.productInfo?.hasIpv6Module ?: "—",
            valueColor =
              if (sysTools?.productInfo?.hasIpv6Module == "true") CyanTelemetry
              else MaterialTheme.colorScheme.onSurface,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow("Gigabit PHY", sysTools?.productInfo?.is_1000M ?: "—")
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          TelemetryKeyValueRow("HikRouter App", "${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})")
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
