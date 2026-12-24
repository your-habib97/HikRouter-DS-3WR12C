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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoDataStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollapsibleGuestWifiCard(
  guestEnabled: Boolean,
  onGuestEnabledChange: (Boolean) -> Unit,
  guestUnified: Boolean,
  onGuestUnifiedChange: (Boolean) -> Unit,
  guestSsid24: String,
  onGuestSsid24Change: (String) -> Unit,
  guestPwd24: String,
  onGuestPwd24Change: (String) -> Unit,
  guestSsid5: String,
  onGuestSsid5Change: (String) -> Unit,
  guestPwd5: String,
  onGuestPwd5Change: (String) -> Unit,
  guestValidTime: String,
  onGuestValidTimeChange: (String) -> Unit,
  guestShareSpeed: String,
  onGuestShareSpeedChange: (String) -> Unit,
  onUnifiedSsidChange: (String) -> Unit,
  onUnifiedPwdChange: (String) -> Unit,
  isSaving: Boolean,
  onShowGuestQr: () -> Unit,
  onSaveGuest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }
  val presetSpeeds = setOf("0", "256", "512", "1024")
  var isManualSpeed by remember(guestShareSpeed) {
    mutableStateOf(guestShareSpeed.isNotBlank() && guestShareSpeed !in presetSpeeds)
  }
  var manualMbpsText by remember(guestShareSpeed) {
    val kbps = guestShareSpeed.toIntOrNull() ?: 0
    mutableStateOf(if (kbps > 0 && guestShareSpeed !in presetSpeeds) (kbps / 128).coerceAtLeast(1).toString() else "6")
  }

  val statusColor =
    if (guestEnabled) EmeraldOnline else MaterialTheme.colorScheme.onSurfaceVariant

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        1.dp,
        if (guestEnabled) EmeraldOnline.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
      ),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Surface(
        onClick = { expanded = !expanded },
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("guest_wifi_collapse_header"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.WifiTethering,
              contentDescription = "Guest Wi-Fi",
              tint = statusColor,
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text("Guest Wi-Fi Network", style = MaterialTheme.typography.titleMedium)
              Text(
                text =
                  if (guestEnabled) guestSsid24.ifBlank { "Active (2.4 GHz & 5 GHz)" }
                  else "Tap to expand & configure guest access",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = RoundedCornerShape(50),
              color = statusColor.copy(alpha = 0.16f),
            ) {
              Text(
                text = if (guestEnabled) "ON" else "OFF",
                style = MonoDataStyle.copy(
                  fontSize = MaterialTheme.typography.labelSmall.fontSize,
                  fontWeight = FontWeight.Bold,
                ),
                color = statusColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
              imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = if (expanded) "Collapse Guest Wi-Fi" else "Expand Guest Wi-Fi",
            )
          }
        }
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.padding(top = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Enable Guest Wi-Fi", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "Turns both 2.4 GHz & 5 GHz guest networks ON or OFF together",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = guestEnabled,
              onCheckedChange = onGuestEnabledChange,
              modifier = Modifier.testTag("guest_master_switch"),
            )
          }

          if (guestEnabled) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Unify Guest 2.4 GHz & 5 GHz", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "Mirror one SSID & password onto both guest bands",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = guestUnified,
                onCheckedChange = onGuestUnifiedChange,
                modifier = Modifier.testTag("guest_unify_switch"),
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            if (guestUnified) {
              OutlinedTextField(
                value = guestSsid24,
                onValueChange = onUnifiedSsidChange,
                label = { Text("Unified Guest SSID (2.4G & 5G)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("guest_unified_ssid_input"),
              )
              OutlinedTextField(
                value = guestPwd24,
                onValueChange = onUnifiedPwdChange,
                label = { Text("Guest Password (blank = Open)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("guest_unified_pwd_input"),
              )
            } else {
              OutlinedTextField(
                value = guestSsid24,
                onValueChange = onGuestSsid24Change,
                label = { Text("Guest 2.4 GHz SSID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("guest_ssid_24_input"),
              )
              OutlinedTextField(
                value = guestPwd24,
                onValueChange = onGuestPwd24Change,
                label = { Text("Guest 2.4 GHz Password (blank = Open)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("guest_pwd_24_input"),
              )

              OutlinedTextField(
                value = guestSsid5,
                onValueChange = onGuestSsid5Change,
                label = { Text("Guest 5 GHz SSID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("guest_ssid_5_input"),
              )
              OutlinedTextField(
                value = guestPwd5,
                onValueChange = onGuestPwd5Change,
                label = { Text("Guest 5 GHz Password (blank = Open)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("guest_pwd_5_input"),
              )
            }

            Text("Validity", style = MaterialTheme.typography.labelMedium)
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf("4" to "4 hours", "8" to "8 hours", "always" to "Always").forEach { (value, label) ->
                FilterChip(
                  selected = guestValidTime.equals(value, ignoreCase = true),
                  onClick = { onGuestValidTimeChange(value) },
                  label = { Text(label, maxLines = 1, softWrap = false) },
                )
              }
            }

            Text("Shared Download Bandwidth", style = MaterialTheme.typography.labelMedium)
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf(
                "0" to "Unlimited",
                "256" to "2 Mbps",
                "512" to "4 Mbps",
                "1024" to "8 Mbps",
              ).forEach { (value, label) ->
                FilterChip(
                  selected = !isManualSpeed && guestShareSpeed == value,
                  onClick = {
                    isManualSpeed = false
                    onGuestShareSpeedChange(value)
                  },
                  label = { Text(label, maxLines = 1, softWrap = false) },
                )
              }
              FilterChip(
                selected = isManualSpeed,
                onClick = {
                  isManualSpeed = true
                  val mbps = manualMbpsText.toIntOrNull()?.coerceAtLeast(1) ?: 6
                  onGuestShareSpeedChange((mbps * 128).toString())
                },
                label = { Text("Manual", maxLines = 1, softWrap = false) },
              )
            }

            if (isManualSpeed) {
              OutlinedTextField(
                value = manualMbpsText,
                onValueChange = { raw ->
                  val digits = raw.filter { it.isDigit() }
                  manualMbpsText = digits
                  val mbps = digits.toIntOrNull()
                  if (mbps != null && mbps > 0) {
                    onGuestShareSpeedChange((mbps * 128).toString())
                  }
                },
                label = { Text("Guest Limit (Mbps)") },
                supportingText = { Text("= ${(guestShareSpeed.toIntOrNull() ?: 0) * 8} Kbps (${manualMbpsText.toIntOrNull() ?: 0} Mbps)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("guest_manual_mbps_input"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onShowGuestQr,
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Guest QR", maxLines = 1, softWrap = false)
            }
            Button(
              onClick = onSaveGuest,
              enabled = !isSaving,
              modifier = Modifier.weight(1f).testTag("guest_save_button"),
            ) {
              Text("Save Guest", maxLines = 1, softWrap = false)
            }
          }
        }
      }
    }
  }
}
