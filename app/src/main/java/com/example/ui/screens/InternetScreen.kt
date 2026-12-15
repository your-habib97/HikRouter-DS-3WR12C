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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.data.model.LanCfgDto
import com.example.data.model.WanAdvCfgDto
import com.example.data.model.WanBasicCfgDto
import com.example.ui.RouterUiState
import com.example.ui.components.SpeedTestCard
import com.example.ui.theme.MonoDataStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InternetScreen(
  uiState: RouterUiState,
  onStartSpeedTest: () -> Unit,
  onStopSpeedTest: () -> Unit,
  onSaveWan: (WanBasicCfgDto, WanAdvCfgDto) -> Unit,
  onSaveLan: (LanCfgDto) -> Unit,
) {
  val wan = uiState.wan
  val baseWan = wan?.wanBasicCfg ?: WanBasicCfgDto()
  val baseAdv = wan?.wanAdvCfg ?: WanAdvCfgDto()
  val baseLan = wan?.lanCfg ?: LanCfgDto()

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
  }
}
