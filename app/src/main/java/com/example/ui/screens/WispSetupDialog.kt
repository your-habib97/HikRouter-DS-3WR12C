package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NetworkWifi
import androidx.compose.material.icons.filled.NetworkWifi1Bar
import androidx.compose.material.icons.filled.NetworkWifi2Bar
import androidx.compose.material.icons.filled.NetworkWifi3Bar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SignalWifi4Bar
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.WifiScanItemDto
import com.example.ui.theme.MonoDataStyle

@Composable
internal fun WispSetupDialog(
  networks: List<WifiScanItemDto>,
  isScanning: Boolean,
  scanError: String?,
  isSaving: Boolean,
  onRefreshScan: () -> Unit,
  onDismiss: () -> Unit,
  onConfirm: (target: WifiScanItemDto, password: String) -> Unit,
) {
  var selectedNetwork by remember { mutableStateOf<WifiScanItemDto?>(null) }
  var password by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    onRefreshScan()
  }

  val canConnect =
    selectedNetwork != null &&
      !isSaving &&
      (selectedNetwork!!.isOpen || password.isNotEmpty())

  AlertDialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "WISP Mode Setup",
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = onRefreshScan,
          enabled = !isScanning && !isSaving,
          modifier = Modifier.testTag("wisp_refresh_scan_button"),
        ) {
          if (isScanning) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
            )
          } else {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Rescan Wi-Fi networks",
            )
          }
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Choose an upstream Wi-Fi signal to repeat with WAN NAT.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!scanError.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = scanError,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        if (isScanning && networks.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxWidth().height(120.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
              Text(
                text = "Scanning nearby Wi-Fi networks...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else if (networks.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxWidth().height(110.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.WifiOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "No networks found. Tap refresh to scan again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(networks, key = { it.uniqueKey }) { item ->
              val isSelected = selectedNetwork?.uniqueKey == item.uniqueKey
              WispScanRow(
                item = item,
                selected = isSelected,
                onClick = {
                  if (selectedNetwork?.uniqueKey != item.uniqueKey) {
                    selectedNetwork = item
                    password = ""
                    showPassword = false
                  }
                },
              )
            }
          }
        }

        AnimatedVisibility(visible = selectedNetwork != null) {
          val chosen = selectedNetwork
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (chosen != null && !chosen.isOpen) {
              OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Wi-Fi Password") },
                singleLine = true,
                visualTransformation =
                  if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                  IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                      imageVector =
                        if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                      contentDescription = "Toggle upstream Wi-Fi password",
                    )
                  }
                },
                modifier = Modifier.fillMaxWidth().testTag("wisp_password_input"),
              )
            } else if (chosen != null) {
              Text(
                text = "Open network selected — no password required.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = "Router will restart (~35s) and move its admin address to http://hikvisionwifi.local/.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          selectedNetwork?.let { target ->
            onConfirm(target, if (target.isOpen) "" else password)
          }
        },
        enabled = canConnect,
        modifier = Modifier.testTag("confirm_wisp_mode_button"),
      ) {
        Text(if (isSaving) "Connecting..." else "Connect (WISP)")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSaving) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun WispScanRow(
  item: WifiScanItemDto,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val borderColor =
    if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  val containerColor =
    if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)

  val signalIcon =
    when {
      item.signalPercent >= 70 -> Icons.Filled.SignalWifi4Bar
      item.signalPercent >= 45 -> Icons.Filled.NetworkWifi3Bar
      item.signalPercent >= 25 -> Icons.Filled.NetworkWifi2Bar
      item.signalPercent >= 10 -> Icons.Filled.NetworkWifi1Bar
      else -> Icons.Filled.NetworkWifi
    }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = containerColor,
    border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag("wisp_network_${item.wifiScanMAC.lowercase()}_${item.wifiScanChkHz.lowercase()}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      RadioButton(
        selected = selected,
        onClick = onClick,
      )
      Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = item.wifiScanSSID.ifEmpty { "(Hidden Network)" },
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color =
              if (item.is5G) MaterialTheme.colorScheme.tertiaryContainer
              else MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text = if (item.is5G) "5G" else "2.4G",
              style = MaterialTheme.typography.labelSmall,
              color =
                if (item.is5G) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            )
          }
        }
        Spacer(Modifier.height(1.dp))
        val secLabel = item.wifiScanSecurityMode.ifBlank { "OPEN" }
        Text(
          text = "Ch ${item.wifiScanChannel} • $secLabel",
          style = MonoDataStyle.copy(
            fontSize = MaterialTheme.typography.labelSmall.fontSize,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
          imageVector = signalIcon,
          contentDescription = "Signal ${item.signalPercent}%",
          tint =
            if (item.signalPercent >= 45) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "${item.signalPercent}%",
          style = MonoDataStyle.copy(
            fontSize = MaterialTheme.typography.labelSmall.fontSize,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
          maxLines = 1,
          softWrap = false,
        )
      }
      Spacer(Modifier.width(4.dp))
    }
  }
}
