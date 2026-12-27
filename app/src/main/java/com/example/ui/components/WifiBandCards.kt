package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonoDataStyle

private fun securityLabel(mode: String): String =
  when {
    mode.equals("WPAWPA2/AES", ignoreCase = true) -> "WPA/WPA2 Mixed"
    mode.equals("WPA2/AES", ignoreCase = true) -> "WPA2-PSK"
    mode.equals("NONE", ignoreCase = true) -> "None"
    else -> mode
  }

private fun bandwidthLabel(bw: String, autoLabel: String): String =
  if (bw.equals("auto", ignoreCase = true)) autoLabel else "$bw MHz"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BandConfigCard(
  tagPrefix: String,
  bandTitle: String,
  subtitle: String? = null,
  enabled: Boolean,
  onEnabledChange: (Boolean) -> Unit,
  ssid: String,
  onSsidChange: (String) -> Unit,
  password: String,
  onPasswordChange: (String) -> Unit,
  hideSsid: Boolean,
  onHideSsidChange: (Boolean) -> Unit,
  securityMode: String,
  onSecurityChange: (String) -> Unit,
  channel: String,
  channelOptions: List<String>,
  onChannelChange: (String) -> Unit,
  bandwidth: String,
  bandwidthOptions: List<String>,
  bandwidthAutoLabel: String = "20/40",
  onBandwidthChange: (String) -> Unit,
  currentChannel: String,
  signalPower: String,
  signalPowerOptions: List<String>,
  onSignalPowerChange: (String) -> Unit,
  onShareQr: () -> Unit,
) {
  var showPwd by remember { mutableStateOf(false) }
  var advancedExpanded by remember { mutableStateOf(false) }

  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Filled.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(8.dp))
          Column {
            Text(bandTitle, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) {
              Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        Switch(
          checked = enabled,
          onCheckedChange = onEnabledChange,
          modifier = Modifier.testTag("wifi_${tagPrefix}_enable_switch"),
        )
      }

      OutlinedTextField(
        value = ssid,
        onValueChange = onSsidChange,
        label = { Text("Network Name (SSID)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("wifi_${tagPrefix}_ssid_input"),
      )

      OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text("Wi-Fi Password") },
        singleLine = true,
        visualTransformation =
          if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
          IconButton(onClick = { showPwd = !showPwd }) {
            Icon(
              imageVector = if (showPwd) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = if (showPwd) "Hide password" else "Show password",
            )
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("wifi_${tagPrefix}_password_input"),
      )

      val summaryParts = buildList {
        add(securityLabel(securityMode))
        add(if (channel == "auto") "Ch Auto ($currentChannel)" else "Ch $channel")
        add(bandwidthLabel(bandwidth, bandwidthAutoLabel))
        if (signalPower.isNotBlank()) add("Signal ${signalPower.replaceFirstChar { it.uppercase() }}")
        if (hideSsid) add("Hidden")
      }

      Surface(
        onClick = { advancedExpanded = !advancedExpanded },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("wifi_${tagPrefix}_advanced_toggle"),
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
            Column {
              Text("Advanced", style = MaterialTheme.typography.titleSmall)
              Text(
                text = summaryParts.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Icon(
            imageVector = if (advancedExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = if (advancedExpanded) "Collapse Advanced" else "Expand Advanced",
          )
        }
      }

      AnimatedVisibility(visible = advancedExpanded) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Hide SSID Broadcast", style = MaterialTheme.typography.bodyLarge)
            Switch(
              checked = hideSsid,
              onCheckedChange = onHideSsidChange,
              modifier = Modifier.testTag("wifi_${tagPrefix}_hide_ssid_switch"),
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("Security Mode", style = MaterialTheme.typography.labelMedium)
          }
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf("WPAWPA2/AES", "WPA2/AES", "NONE").forEach { mode ->
              FilterChip(
                selected = securityMode.equals(mode, ignoreCase = true),
                onClick = { onSecurityChange(mode) },
                label = {
                  Text(
                    text = securityLabel(mode),
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
              )
            }
          }

          Text(
            text = "Channel (Active: $currentChannel)",
            style = MaterialTheme.typography.labelMedium,
          )
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            channelOptions.forEach { ch ->
              FilterChip(
                selected = channel.equals(ch, ignoreCase = true),
                onClick = { onChannelChange(ch) },
                label = {
                  Text(
                    text = if (ch == "auto") "Auto" else ch,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
              )
            }
          }

          Text("Channel Bandwidth", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            bandwidthOptions.forEach { bw ->
              FilterChip(
                selected = bandwidth.equals(bw, ignoreCase = true),
                onClick = { onBandwidthChange(bw) },
                label = {
                  Text(
                    text = bandwidthLabel(bw, bandwidthAutoLabel),
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
              )
            }
          }

          Text("Signal Strength", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            signalPowerOptions.forEach { lvl ->
              FilterChip(
                selected = signalPower.equals(lvl, ignoreCase = true),
                onClick = { onSignalPowerChange(lvl) },
                label = {
                  Text(
                    text = lvl.replaceFirstChar { it.uppercase() },
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                modifier = Modifier.testTag("wifi_${tagPrefix}_power_$lvl"),
              )
            }
          }
        }
      }

      OutlinedButton(
        onClick = onShareQr,
        modifier = Modifier.fillMaxWidth().testTag("wifi_${tagPrefix}_share_qr_button"),
      ) {
        Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text("Show Scannable Wi-Fi QR Code", maxLines = 1, softWrap = false)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedSecondaryRadioCard(
  bandTitle: String,
  subtitle: String,
  channel: String,
  channelOptions: List<String>,
  onChannelChange: (String) -> Unit,
  bandwidth: String,
  bandwidthOptions: List<String>,
  bandwidthAutoLabel: String = "20/40/80",
  onBandwidthChange: (String) -> Unit,
  currentChannel: String,
  signalPower: String,
  signalPowerOptions: List<String>,
  onSignalPowerChange: (String) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }

  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Surface(
        onClick = { expanded = !expanded },
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("wifi_5g_unified_advanced_toggle"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column {
              Text(bandTitle, style = MaterialTheme.typography.titleMedium)
              Text(
                text =
                  "$subtitle • ${
                    if (channel == "auto") "Ch Auto ($currentChannel)" else "Ch $channel"
                  } • ${bandwidthLabel(bandwidth, bandwidthAutoLabel)}" +
                    if (signalPower.isNotBlank()) " • Signal ${signalPower.replaceFirstChar { it.uppercase() }}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Icon(
            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = if (expanded) "Collapse 5 GHz Advanced" else "Expand 5 GHz Advanced",
          )
        }
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.padding(top = 10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Channel (Active: $currentChannel)",
            style = MaterialTheme.typography.labelMedium,
          )
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            channelOptions.forEach { ch ->
              FilterChip(
                selected = channel.equals(ch, ignoreCase = true),
                onClick = { onChannelChange(ch) },
                label = {
                  Text(
                    text = if (ch == "auto") "Auto" else ch,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
              )
            }
          }

          Text("Channel Bandwidth", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            bandwidthOptions.forEach { bw ->
              FilterChip(
                selected = bandwidth.equals(bw, ignoreCase = true),
                onClick = { onBandwidthChange(bw) },
                label = {
                  Text(
                    text = bandwidthLabel(bw, bandwidthAutoLabel),
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
              )
            }
          }

          Text("Signal Strength", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            signalPowerOptions.forEach { lvl ->
              FilterChip(
                selected = signalPower.equals(lvl, ignoreCase = true),
                onClick = { onSignalPowerChange(lvl) },
                label = {
                  Text(
                    text = lvl.replaceFirstChar { it.uppercase() },
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                modifier = Modifier.testTag("wifi_5g_unified_power_$lvl"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun RadioSignalPowerCard(
  beamformingEn: Boolean,
  onBeamformingChange: (Boolean) -> Unit,
  wpsEn: Boolean,
  onWpsEnChange: (Boolean) -> Unit,
  wpsSavedEnabled: Boolean,
  wpsPin: String,
  isSaving: Boolean,
  onSaveHardware: () -> Unit,
  onTriggerWpsPbc: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Beamforming & WPS", style = MaterialTheme.typography.titleMedium)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Beamforming", style = MaterialTheme.typography.titleSmall)
          Text(
            "Focus Wi-Fi signal toward connected devices",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = beamformingEn,
          onCheckedChange = onBeamformingChange,
          modifier = Modifier.testTag("wifi_beamforming_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("WPS", style = MaterialTheme.typography.titleSmall)
          Text(
            text = if (wpsEn) "PIN: ${wpsPin.ifBlank { "—" }}" else "Enable & save to use PBC or PIN",
            style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = wpsEn,
          onCheckedChange = onWpsEnChange,
          modifier = Modifier.testTag("wifi_wps_switch"),
        )
      }

      Button(
        onClick = onSaveHardware,
        enabled = !isSaving,
        modifier = Modifier.fillMaxWidth().testTag("wifi_hardware_save_button"),
      ) {
        Text("Save Beamforming & WPS", maxLines = 1, softWrap = false)
      }

      if (wpsSavedEnabled && wpsEn) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("WPS PBC Pairing", style = MaterialTheme.typography.titleSmall)
            Text(
              "Start push-button pairing for new devices",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedButton(
            onClick = onTriggerWpsPbc,
            enabled = !isSaving,
            modifier = Modifier.testTag("wifi_wps_pbc_button"),
          ) {
            Text("Start PBC", maxLines = 1, softWrap = false)
          }
        }
      }
    }
  }
}
