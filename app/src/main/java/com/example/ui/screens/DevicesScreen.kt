package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OnlineDeviceDto
import com.example.ui.DeviceFilter
import com.example.ui.RouterUiState
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoDataStyle
import com.example.util.RouterFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
  uiState: RouterUiState,
  onSearchChange: (String) -> Unit,
  onFilterChange: (DeviceFilter) -> Unit,
  onRefresh: () -> Unit,
  onSaveDeviceQos: (OnlineDeviceDto, String, String, String, Boolean) -> Unit,
) {
  var editingDevice by remember { mutableStateOf<OnlineDeviceDto?>(null) }
  var searchExpanded by remember { mutableStateOf(false) }

  val filteredDevices =
    remember(uiState.devices, uiState.deviceSearch, uiState.deviceFilter) {
      val q = uiState.deviceSearch.trim().lowercase()
      uiState.devices.filter { device ->
        val matchesFilter =
          when (uiState.deviceFilter) {
            DeviceFilter.ALL -> true
            DeviceFilter.WIFI_5G -> !device.isWired && device.is5G && !device.isBlocked
            DeviceFilter.WIFI_2G -> !device.isWired && !device.is5G && !device.isBlocked
            DeviceFilter.WIRED -> device.isWired && !device.isBlocked
            DeviceFilter.BLOCKED -> device.isBlocked
          }
        val matchesSearch =
          q.isEmpty() ||
            device.displayName.lowercase().contains(q) ||
            device.qosListHostname.lowercase().contains(q) ||
            device.qosListIP.lowercase().contains(q) ||
            device.qosListMac.lowercase().contains(q)
        matchesFilter && matchesSearch
      }
    }

  editingDevice?.let { device ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    DeviceQosBottomSheet(
      device = device,
      isSaving = uiState.isSaving,
      sheetState = sheetState,
      onDismiss = { editingDevice = null },
      onSave = { remark, downLimit, upLimit, allow ->
        onSaveDeviceQos(device, remark, downLimit, upLimit, allow)
        editingDevice = null
      },
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Devices & Access", style = MaterialTheme.typography.headlineMedium)

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = {
              if (searchExpanded) {
                searchExpanded = false
                onSearchChange("")
              } else {
                searchExpanded = true
              }
            },
            modifier = Modifier.testTag("devices_search_toggle_button"),
          ) {
            Icon(
              imageVector = if (searchExpanded) Icons.Filled.Close else Icons.Filled.Search,
              contentDescription = if (searchExpanded) "Close search" else "Search devices",
            )
          }
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("devices_refresh_button"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh device list")
          }
        }
      }

      AnimatedVisibility(visible = searchExpanded || uiState.deviceSearch.isNotEmpty()) {
        Column {
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(
            value = uiState.deviceSearch,
            onValueChange = onSearchChange,
            placeholder = { Text("Search name, IP, or MAC") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
              if (uiState.deviceSearch.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                  Icon(Icons.Filled.Close, contentDescription = "Clear search")
                }
              }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("device_search_input"),
            shape = RoundedCornerShape(14.dp),
          )
        }
      }

      Spacer(Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DeviceFilter.entries.forEach { filter ->
          FilterChip(
            selected = uiState.deviceFilter == filter,
            onClick = { onFilterChange(filter) },
            label = { Text(filter.label, maxLines = 1, softWrap = false) },
            modifier = Modifier.testTag("device_filter_${filter.name.lowercase()}"),
          )
        }
      }
    }

    if (filteredDevices.isEmpty()) {
      Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = Icons.Filled.Devices,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
          text = "No matching devices",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Try clearing the filter or tap refresh.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filteredDevices, key = { it.qosListMac }) { device ->
          DeviceRowCard(
            device = device,
            onClick = { editingDevice = device },
          )
        }
      }
    }
  }
}

@Composable
private fun DeviceRowCard(
  device: OnlineDeviceDto,
  onClick: () -> Unit,
) {
  val isBlocked = device.isBlocked
  val bandLabel =
    when {
      isBlocked -> "BLOCKED"
      device.isWired -> "LAN"
      device.is5G -> "5G"
      else -> "2.4G"
    }
  val bandColor =
    when {
      isBlocked -> CoralAlert
      device.isWired -> AmberUpload
      device.is5G -> EmeraldOnline
      else -> CyanTelemetry
    }

  val icon =
    when {
      isBlocked -> Icons.Filled.Block
      device.isWired -> Icons.Filled.Cable
      device.qosListHostname.contains("TV", ignoreCase = true) -> Icons.Filled.Tv
      else -> Icons.Filled.Smartphone
    }

  Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("device_card_${device.qosListMac}"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        1.dp,
        if (isBlocked) CoralAlert.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
      ),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = bandColor.copy(alpha = 0.14f),
          modifier = Modifier.size(42.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = device.displayName,
            tint = bandColor,
            modifier = Modifier.padding(9.dp),
          )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = device.displayName,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(8.dp))
            Surface(
              color = bandColor.copy(alpha = 0.15f),
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = bandLabel,
                style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                color = bandColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          Spacer(Modifier.height(2.dp))
          Text(
            text = "${device.qosListIP}  •  ${device.qosListMac.uppercase()}",
            style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Filled.ArrowDownward,
              contentDescription = "Download",
              tint = CyanTelemetry,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
              text = RouterFormatters.formatSpeedKbps(device.qosListDownSpeed),
              style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Filled.ArrowUpward,
              contentDescription = "Upload",
              tint = AmberUpload,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
              text = RouterFormatters.formatSpeedKbps(device.qosListUpSpeed),
              style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            )
          }
        }

        val limitText = RouterFormatters.formatLimitLabel(device.qosListDownLimit)
        Text(
          text = "Cap: $limitText • ${RouterFormatters.formatUptime(device.qoslistConnectTime)}",
          style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeviceQosBottomSheet(
  device: OnlineDeviceDto,
  isSaving: Boolean,
  sheetState: androidx.compose.material3.SheetState,
  onDismiss: () -> Unit,
  onSave: (remark: String, downLimitKbps: String, upLimitKbps: String, allowAccess: Boolean) -> Unit,
) {
  var remark by remember(device) { mutableStateOf(device.qosListRemark) }
  var downLimit by remember(device) {
    val v = device.qosListDownLimit.toDoubleOrNull() ?: 38528.0
    mutableStateOf(if (v >= 35000.0) "" else v.toInt().toString())
  }
  var upLimit by remember(device) {
    val v = device.qosListUpLimit.toDoubleOrNull() ?: 38528.0
    mutableStateOf(if (v >= 35000.0) "" else v.toInt().toString())
  }
  var allowAccess by remember(device) { mutableStateOf(!device.isBlocked) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Column {
          Text(device.displayName, style = MaterialTheme.typography.titleLarge)
          Text(
            text = "${device.qosListIP}  •  ${device.qosListMac.uppercase()}",
            style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = remark,
        onValueChange = { remark = it },
        label = { Text("Device Nickname / Remark") },
        placeholder = { Text(device.qosListHostname) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("device_remark_input"),
      )

      Text("Quick Bandwidth Caps (Download)", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
          "Unlimited" to "",
          "512 KB/s" to "512",
          "1 MB/s" to "1024",
          "2 MB/s" to "2048",
          "5 MB/s" to "5120",
        ).forEach { (label, kbps) ->
          FilterChip(
            selected = downLimit == kbps,
            onClick = { downLimit = kbps },
            label = { Text(label) },
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = downLimit,
          onValueChange = { downLimit = it.filter { ch -> ch.isDigit() } },
          label = { Text("Down Cap (KB/s)") },
          placeholder = { Text("Unlimited") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f).testTag("device_down_limit_input"),
        )
        OutlinedTextField(
          value = upLimit,
          onValueChange = { upLimit = it.filter { ch -> ch.isDigit() } },
          label = { Text("Up Cap (KB/s)") },
          placeholder = { Text("Unlimited") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f).testTag("device_up_limit_input"),
        )
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color =
          if (allowAccess) MaterialTheme.colorScheme.surfaceVariant
          else CoralAlert.copy(alpha = 0.14f),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (allowAccess) "Internet Access Allowed" else "Device Blocked",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text =
                if (allowAccess) "Toggle off to block this MAC from internet access"
                else "Client cannot access WAN while blocked",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = allowAccess,
            onCheckedChange = { allowAccess = it },
            modifier = Modifier.testTag("device_access_switch"),
          )
        }
      }

      Button(
        onClick = {
          val resolvedDown = if (downLimit.isBlank()) "38528.00" else downLimit
          val resolvedUp = if (upLimit.isBlank()) "38528.00" else upLimit
          onSave(remark, resolvedDown, resolvedUp, allowAccess)
        },
        enabled = !isSaving,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("device_save_button"),
        colors =
          if (allowAccess) ButtonDefaults.buttonColors()
          else ButtonDefaults.buttonColors(containerColor = CoralAlert),
      ) {
        Text(if (allowAccess) "Apply QoS Settings" else "Save & Block Device")
      }
      Spacer(Modifier.height(12.dp))
    }
  }
}
