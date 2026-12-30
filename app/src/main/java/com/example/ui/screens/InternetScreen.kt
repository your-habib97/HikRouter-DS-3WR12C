package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LanCfgDto
import com.example.data.model.OnlineDeviceDto
import com.example.data.model.StaticIpBindingDto
import com.example.data.model.WanAdvCfgDto
import com.example.data.model.WanBasicCfgDto
import com.example.data.model.WifiScanItemDto
import com.example.ui.RouterUiState
import com.example.ui.components.OperatingModeStatusLabel
import com.example.ui.components.SpeedTestCard
import com.example.ui.theme.MonoDataStyle
import com.example.util.RouterFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InternetScreen(
  uiState: RouterUiState,
  onStartSpeedTest: () -> Unit,
  onStopSpeedTest: () -> Unit,
  onSaveWan: (WanBasicCfgDto) -> Unit,
  onSaveWanAdvanced: (WanAdvCfgDto) -> Unit,
  onSaveLan: (LanCfgDto) -> Unit,
  onAddStaticBinding: (ip: String, mac: String, remark: String) -> Unit,
  onRemoveStaticBinding: (StaticIpBindingDto) -> Unit,
  onSwitchToApMode: () -> Unit,
  onSwitchToRouterMode: (WanBasicCfgDto) -> Unit,
  onScanWifi: () -> Unit,
  onSwitchToWispMode: (WifiScanItemDto, String) -> Unit,
) {
  val wan = uiState.wan
  val staticBindings = uiState.nat?.staticIPList.orEmpty()
  val baseWan = wan?.wanBasicCfg ?: WanBasicCfgDto()
  val baseAdv = wan?.wanAdvCfg ?: WanAdvCfgDto()
  val baseLan = wan?.lanCfg ?: LanCfgDto()
  var showAddBindingDialog by remember { mutableStateOf(false) }
  var bindingPendingRemove by remember { mutableStateOf<StaticIpBindingDto?>(null) }
  var showApModeConfirm by remember { mutableStateOf(false) }
  var showRouterModeConfirm by remember { mutableStateOf(false) }
  var showWispSetupDialog by remember { mutableStateOf(false) }
  val activeRelay = wan?.wifiRelay ?: uiState.status?.wifiRelay
  val activeRelayType = (activeRelay?.wifiRelayType ?: "disabled").trim().lowercase()
  val isApModeActive = activeRelayType == "ap"
  val isWispModeActive = activeRelayType == "wisp"
  val isRelayModeActive = isApModeActive || isWispModeActive || activeRelayType == "client+ap"
  val activeModeLabel =
    when {
      isApModeActive -> "AP Mode"
      isWispModeActive -> "WISP Mode"
      isRelayModeActive -> "Relay Mode"
      else -> "Router Mode"
    }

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
  var wanAdvancedExpanded by remember { mutableStateOf(false) }

  var lanIp by remember(baseLan) { mutableStateOf(baseLan.lanIP) }
  var lanMask by remember(baseLan) { mutableStateOf(baseLan.lanMask) }
  var dhcpEn by remember(baseLan) { mutableStateOf(baseLan.dhcpEn == "true") }
  var dhcpStart by remember(baseLan) { mutableStateOf(baseLan.lanDhcpStartIP) }
  var dhcpEnd by remember(baseLan) { mutableStateOf(baseLan.lanDhcpEndIP) }
  var lanDns1 by remember(baseLan) { mutableStateOf(baseLan.lanDns1) }
  var lanDns2 by remember(baseLan) { mutableStateOf(baseLan.lanDns2) }

  if (showAddBindingDialog) {
    AddStaticIpBindingDialog(
      onlineDevices = uiState.devices,
      existingBindings = staticBindings,
      onDismiss = { showAddBindingDialog = false },
      onConfirm = { ip, mac, remark ->
        onAddStaticBinding(ip, mac, remark)
        showAddBindingDialog = false
      },
    )
  }

  bindingPendingRemove?.let { target ->
    AlertDialog(
      onDismissRequest = { bindingPendingRemove = null },
      title = { Text("Remove IP-MAC Binding") },
      text = {
        Text(
          "Remove static reservation ${target.staticIP} for ${target.staticMac.uppercase()}?"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onRemoveStaticBinding(target)
            bindingPendingRemove = null
          },
          modifier = Modifier.testTag("confirm_remove_static_ip_button"),
        ) {
          Text("Remove")
        }
      },
      dismissButton = {
        TextButton(onClick = { bindingPendingRemove = null }) { Text("Cancel") }
      },
    )
  }

  if (showApModeConfirm) {
    AlertDialog(
      onDismissRequest = { showApModeConfirm = false },
      title = { Text("Switch to AP Mode?") },
      text = {
        Text(
          "The router will restart (~35s) and its admin address will change from 192.168.0.1 to http://hikvisionwifi.local/."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showApModeConfirm = false
            onSwitchToApMode()
          },
          modifier = Modifier.testTag("confirm_ap_mode_button"),
        ) {
          Text("Switch to AP Mode")
        }
      },
      dismissButton = {
        TextButton(onClick = { showApModeConfirm = false }) { Text("Cancel") }
      },
    )
  }

  if (showRouterModeConfirm) {
    AlertDialog(
      onDismissRequest = { showRouterModeConfirm = false },
      title = { Text("Switch to Router Mode?") },
      text = {
        Text(
          "Applies your WAN settings (${wanType.uppercase()}) and switches the router back from http://hikvisionwifi.local/ to http://192.168.0.1/."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showRouterModeConfirm = false
            onSwitchToRouterMode(
              baseWan.copy(
                wanType = wanType,
                wanPPPoEUser = pppoeUser,
                wanPPPoEPwd = pppoePwd,
                wanIP = staticIp,
                wanMask = staticMask,
                wanGateway = staticGw,
                wanDns1 = dns1,
                wanDns2 = dns2,
              )
            )
          },
          modifier = Modifier.testTag("confirm_router_mode_button"),
        ) {
          Text("Switch to Router Mode")
        }
      },
      dismissButton = {
        TextButton(onClick = { showRouterModeConfirm = false }) { Text("Cancel") }
      },
    )
  }

  if (showWispSetupDialog) {
    WispSetupDialog(
      networks = uiState.wifiScanResults,
      isScanning = uiState.isScanningWifi,
      scanError = uiState.wifiScanError,
      isSaving = uiState.isSaving,
      onRefreshScan = onScanWifi,
      onDismiss = { showWispSetupDialog = false },
      onConfirm = { target, password ->
        showWispSetupDialog = false
        onSwitchToWispMode(target, password)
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

    // Operating Mode Card (Router Mode, WISP Mode, AP Mode verified; Universal Relay pending capture)
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Operating Mode", style = MaterialTheme.typography.titleMedium)
            val displayModeLabel =
              if (uiState.isModeTransitioning) uiState.modeTransitionLabel ?: "Switching..."
              else activeModeLabel
            OperatingModeStatusLabel(
              modeLabel = displayModeLabel,
              modeKey = if (isApModeActive) "ap" else if (isWispModeActive) "wisp" else "router",
              isTransitioning = uiState.isModeTransitioning,
            )
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            FilterChip(
              selected = !isRelayModeActive,
              onClick = { if (isRelayModeActive && !uiState.isSaving) showRouterModeConfirm = true },
              label = { Text("Router Mode", maxLines = 1, softWrap = false) },
              modifier = Modifier.testTag("mode_router_chip"),
            )
            FilterChip(
              selected = isWispModeActive,
              onClick = { if (!uiState.isSaving) showWispSetupDialog = true },
              label = { Text("WISP Mode", maxLines = 1, softWrap = false) },
              modifier = Modifier.testTag("mode_wisp_chip"),
            )
            FilterChip(
              selected = isApModeActive,
              onClick = { if (!isApModeActive && !uiState.isSaving) showApModeConfirm = true },
              label = { Text("AP Mode", maxLines = 1, softWrap = false) },
              modifier = Modifier.testTag("mode_ap_chip"),
            )
          }
          if (isRelayModeActive) {
            Text(
              text = "Admin panel: http://hikvisionwifi.local/",
              style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (isWispModeActive && !activeRelay?.wifiRelaySSID.isNullOrBlank()) {
            Text(
              text = "Upstream: ${activeRelay?.wifiRelaySSID}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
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

          if (wanType.equals("static", ignoreCase = true)) {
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
          }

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
                )
              )
            },
            enabled = !uiState.isSaving,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wan_save_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(if (uiState.isSaving) "Applying..." else "Apply WAN Connection", maxLines = 1)
          }

          Surface(
            onClick = { wanAdvancedExpanded = !wanAdvancedExpanded },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("wan_advanced_toggle"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Tune,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Advanced", style = MaterialTheme.typography.titleSmall)
              }
              Icon(
                imageVector = if (wanAdvancedExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (wanAdvancedExpanded) "Collapse Advanced" else "Expand Advanced",
              )
            }
          }

          AnimatedVisibility(visible = wanAdvancedExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text("WAN Parameters (MTU, Port Speed & MAC)", style = MaterialTheme.typography.titleSmall)

              Text("MTU", style = MaterialTheme.typography.labelMedium)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                listOf("1492", "1480", "1450", "1400").forEach { preset ->
                  FilterChip(
                    selected = mtu == preset,
                    onClick = { mtu = preset },
                    label = { Text(preset, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("wan_mtu_preset_$preset"),
                  )
                }
              }

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                  value = mtu,
                  onValueChange = { mtu = it.filter { ch -> ch.isDigit() } },
                  label = { Text("MTU (Manual)") },
                  singleLine = true,
                  textStyle = MonoDataStyle,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier.weight(1f).testTag("wan_mtu_input"),
                )
                Column(modifier = Modifier.weight(1.4f)) {
                  Text("WAN Port Speed", style = MaterialTheme.typography.labelSmall)
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    listOf("Auto" to "Auto", "100" to "100M", "10" to "10M").forEach { (value, label) ->
                      FilterChip(
                        selected = wanSpeed.equals(value, ignoreCase = true),
                        onClick = { wanSpeed = value },
                        label = { Text(label, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("wan_speed_${value.lowercase()}"),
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
                  onSaveWanAdvanced(
                    baseAdv.copy(
                      wanType = wanType,
                      wanMTU = mtu,
                      wanSpeed = wanSpeed,
                      macClone = macClone,
                      macCurrentWan = customMac,
                    )
                  )
                },
                enabled = !uiState.isSaving,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wan_adv_save_button"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Text(if (uiState.isSaving) "Saving..." else "Save WAN Parameters", maxLines = 1)
              }
            }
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

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = lanDns1,
              onValueChange = { lanDns1 = it },
              label = { Text("Preferred DNS") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.weight(1f).testTag("lan_dns1_input"),
            )
            OutlinedTextField(
              value = lanDns2,
              onValueChange = { lanDns2 = it },
              label = { Text("Alternate DNS") },
              singleLine = true,
              textStyle = MonoDataStyle,
              modifier = Modifier.weight(1f).testTag("lan_dns2_input"),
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
                  lanDns1 = lanDns1,
                  lanDns2 = lanDns2,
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

    // IP & MAC Binding Card
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Filled.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text("IP & MAC Binding", style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalButton(
              onClick = { showAddBindingDialog = true },
              enabled = !uiState.isSaving,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              modifier = Modifier.height(36.dp).testTag("add_static_ip_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = "Add IP-MAC binding", modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Add", maxLines = 1, softWrap = false)
            }
          }

          Text(
            text = "Reserve a fixed LAN IP address for specific devices by MAC address.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (staticBindings.isEmpty()) {
            Text(
              text = "No static IP-MAC bindings configured.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 4.dp),
            )
          } else {
            staticBindings.forEachIndexed { index, binding ->
              if (index > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
              }
              val matchedDevice =
                uiState.devices.firstOrNull {
                  it.qosListMac.equals(binding.staticMac, ignoreCase = true)
                }
              val titleText =
                binding.staticRemark.trim().ifEmpty {
                  matchedDevice?.displayName.orEmpty().ifEmpty { binding.staticMac.uppercase() }
                }
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                  Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${binding.staticIP}  •  ${binding.staticMac.uppercase()}",
                    style = MonoDataStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(
                  onClick = { bindingPendingRemove = binding },
                  enabled = !uiState.isSaving,
                  modifier =
                    Modifier
                      .size(48.dp)
                      .testTag("remove_static_ip_${binding.staticMac.lowercase()}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Remove binding for ${binding.staticIP}",
                    tint = MaterialTheme.colorScheme.error,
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
private fun AddStaticIpBindingDialog(
  onlineDevices: List<OnlineDeviceDto>,
  existingBindings: List<StaticIpBindingDto>,
  onDismiss: () -> Unit,
  onConfirm: (ip: String, mac: String, remark: String) -> Unit,
) {
  var ipInput by remember { mutableStateOf("") }
  var macInput by remember { mutableStateOf("") }
  var remarkInput by remember { mutableStateOf("") }

  val quickPickDevices =
    remember(onlineDevices, existingBindings) {
      val boundMacs = existingBindings.map { it.staticMac.lowercase() }.toSet()
      onlineDevices
        .filter { it.qosListIP.isNotBlank() && it.qosListMac.isNotBlank() }
        .sortedBy { it.qosListMac.lowercase() in boundMacs }
    }

  val ipValid = RouterFormatters.isValidIpv4(ipInput)
  val macValid = RouterFormatters.isValidMacAddress(macInput)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add IP & MAC Binding") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (quickPickDevices.isNotEmpty()) {
          Text(
            text = "Tap a connected device to auto-fill:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(quickPickDevices, key = { it.qosListMac }) { device ->
              val selected = macInput.equals(device.qosListMac, ignoreCase = true)
              FilterChip(
                selected = selected,
                onClick = {
                  ipInput = device.qosListIP.trim()
                  macInput = device.qosListMac.trim().uppercase()
                  remarkInput = device.displayName.take(24)
                },
                label = {
                  Text(
                    text = "${device.displayName} (${device.qosListIP.substringAfterLast('.')})",
                    maxLines = 1,
                    softWrap = false,
                  )
                },
              )
            }
          }
        }

        OutlinedTextField(
          value = ipInput,
          onValueChange = { ipInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
          label = { Text("IP Address") },
          placeholder = { Text("192.168.0.195") },
          singleLine = true,
          textStyle = MonoDataStyle,
          isError = ipInput.isNotBlank() && !ipValid,
          supportingText =
            if (ipInput.isNotBlank() && !ipValid) {
              { Text("Enter a valid IPv4 address (e.g. 192.168.0.195)") }
            } else {
              null
            },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth().testTag("static_ip_input"),
        )

        OutlinedTextField(
          value = macInput,
          onValueChange = { macInput = it.uppercase() },
          label = { Text("MAC Address") },
          placeholder = { Text("E4:B5:03:09:0A:D3") },
          singleLine = true,
          textStyle = MonoDataStyle,
          isError = macInput.isNotBlank() && !macValid,
          supportingText =
            if (macInput.isNotBlank() && !macValid) {
              { Text("Format: AA:BB:CC:DD:EE:FF") }
            } else {
              null
            },
          modifier = Modifier.fillMaxWidth().testTag("static_mac_input"),
        )

        OutlinedTextField(
          value = remarkInput,
          onValueChange = { remarkInput = it },
          label = { Text("Device Name / Remark (Optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("static_remark_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(ipInput.trim(), macInput.trim().uppercase(), remarkInput.trim()) },
        enabled = ipValid && macValid,
        modifier = Modifier.testTag("confirm_static_ip_button"),
      ) {
        Text("Bind")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
