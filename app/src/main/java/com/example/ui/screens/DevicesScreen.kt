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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.IntruderAlertRecord
import com.example.data.model.IntruderAlertStatus
import com.example.data.model.MacFilterItemDto
import com.example.data.model.OnlineDeviceDto
import com.example.data.model.SeenDeviceRecord
import com.example.ui.DeviceFilter
import com.example.ui.RouterUiState
import com.example.ui.theme.AmberUpload
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoDataStyle
import com.example.util.RouterFormatters
import com.example.util.SpeedCapUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
  uiState: RouterUiState,
  onSearchChange: (String) -> Unit,
  onFilterChange: (DeviceFilter) -> Unit,
  onRefresh: () -> Unit,
  onSaveDeviceQos: (OnlineDeviceDto, String, String, String, Boolean) -> Unit,
  onAddBlacklistMac: (mac: String, remark: String) -> Unit,
  onUnblockBlacklisted: (MacFilterItemDto) -> Unit,
  onTrustAlert: (IntruderAlertRecord) -> Unit,
  onBlockAlert: (IntruderAlertRecord) -> Unit,
) {
  var editingDevice by remember { mutableStateOf<OnlineDeviceDto?>(null) }
  var searchExpanded by remember { mutableStateOf(false) }
  var showAddBlacklistDialog by remember { mutableStateOf(false) }
  val pendingAlerts =
    remember(uiState.intruderAlerts) {
      uiState.intruderAlerts.filter { it.status == IntruderAlertStatus.PENDING }
    }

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

  val activeBlacklistItems =
    remember(uiState.macFilter, uiState.deviceSearch) {
      val mf = uiState.macFilter ?: return@remember emptyList()
      if (mf.isWhitelistMode) return@remember emptyList()
      val q = uiState.deviceSearch.trim().lowercase()
      mf.macFilterList
        .filter { !it.isWhitelist }
        .filter { item ->
          q.isEmpty() ||
            item.displayName.lowercase().contains(q) ||
            item.hostname.lowercase().contains(q) ||
            item.mac.lowercase().contains(q)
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

  if (showAddBlacklistDialog) {
    AddBlacklistMacDialog(
      seenDevices = uiState.seenDevices,
      onlineDevices = uiState.devices,
      existingBlacklist = activeBlacklistItems,
      onDismiss = { showAddBlacklistDialog = false },
      onConfirm = { mac, remark ->
        onAddBlacklistMac(mac, remark)
        showAddBlacklistDialog = false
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

    val showBlacklistEntries = uiState.deviceFilter == DeviceFilter.BLOCKED && activeBlacklistItems.isNotEmpty()
    if (filteredDevices.isEmpty() && !showBlacklistEntries && uiState.deviceFilter != DeviceFilter.BLOCKED) {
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
        if (pendingAlerts.isNotEmpty() && uiState.deviceFilter == DeviceFilter.ALL) {
          items(pendingAlerts.take(3), key = { "pending_${it.normalizedMac}" }) { alert ->
            PendingUnknownDeviceCard(
              alert = alert,
              isSaving = uiState.isSaving,
              onTrust = { onTrustAlert(alert) },
              onBlock = { onBlockAlert(alert) },
            )
          }
        }
        if (uiState.deviceFilter == DeviceFilter.BLOCKED) {
          item(key = "mac_filter_mode_banner") {
            val isWhitelist = uiState.macFilter?.isWhitelistMode == true
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f).padding(end = 10.dp),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text =
                      if (isWhitelist) "MAC Filter Mode: Whitelist"
                      else "Blacklist (${activeBlacklistItems.size})",
                    style = MaterialTheme.typography.labelLarge,
                  )
                  Text(
                    text =
                      if (isWhitelist) {
                        "Router is in Whitelist mode. Only approved MACs can join Wi-Fi."
                      } else {
                        "Blocked MACs cannot connect to Wi-Fi. Add offline MACs directly or block online devices."
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (!isWhitelist) {
                  FilledTonalButton(
                    onClick = { showAddBlacklistDialog = true },
                    enabled = !uiState.isSaving,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(40.dp).testTag("add_blacklist_mac_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Add,
                      contentDescription = "Add MAC to Blacklist",
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Add MAC", maxLines = 1, softWrap = false)
                  }
                }
              }
            }
          }
          if (filteredDevices.isEmpty() && activeBlacklistItems.isEmpty()) {
            item(key = "blocked_empty_hint") {
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  imageVector = Icons.Filled.Block,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(44.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                  text = "No blacklisted devices",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Tap Add MAC above or toggle off access on any online client.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
        if (showBlacklistEntries) {
          items(activeBlacklistItems, key = { "bl_${it.normalizedMac}" }) { item ->
            BlacklistedMacCard(
              item = item,
              isSaving = uiState.isSaving,
              onUnblock = { onUnblockBlacklisted(item) },
            )
          }
        }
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
private fun PendingUnknownDeviceCard(
  alert: IntruderAlertRecord,
  isSaving: Boolean,
  onTrust: () -> Unit,
  onBlock: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = AmberUpload.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, AmberUpload.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth().testTag("devices_pending_alert_${alert.normalizedMac}"),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = "New Device: ${alert.displayName}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${alert.ip.ifBlank { "No IP" }} • ${alert.mac.uppercase()}",
            style = MonoDataStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = AmberUpload.copy(alpha = 0.20f),
        ) {
          Text(
            text = "Unverified",
            style = MaterialTheme.typography.labelSmall,
            color = AmberUpload,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(
          onClick = onTrust,
          enabled = !isSaving,
          modifier = Modifier.weight(1f).height(48.dp).testTag("devices_trust_${alert.normalizedMac}"),
        ) {
          Text("Trust Device", maxLines = 1, softWrap = false)
        }
        Button(
          onClick = onBlock,
          enabled = !isSaving,
          colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
          modifier = Modifier.weight(1f).height(48.dp).testTag("devices_block_${alert.normalizedMac}"),
        ) {
          Text("Block", maxLines = 1, softWrap = false)
        }
      }
    }
  }
}

@Composable
private fun BlacklistedMacCard(
  item: MacFilterItemDto,
  isSaving: Boolean,
  onUnblock: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("blacklist_card_${item.normalizedMac}"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = CoralAlert.copy(alpha = 0.14f),
        modifier = Modifier.size(42.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Block,
          contentDescription = item.displayName,
          tint = CoralAlert,
          modifier = Modifier.padding(9.dp),
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = item.displayName,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Spacer(Modifier.width(8.dp))
          Surface(
            color = CoralAlert.copy(alpha = 0.15f),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = "BLACKLIST",
              style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
              color = CoralAlert,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Spacer(Modifier.height(2.dp))
        Text(
          text = item.mac.uppercase(),
          style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(8.dp))
      FilledTonalButton(
        onClick = onUnblock,
        enabled = !isSaving,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.height(40.dp).testTag("unblock_blacklist_${item.normalizedMac}"),
      ) {
        Text("Unblock", maxLines = 1, softWrap = false)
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
  var speedUnit by remember(device) {
    val downV = device.qosListDownLimit.toDoubleOrNull() ?: 38528.0
    val upV = device.qosListUpLimit.toDoubleOrNull() ?: 38528.0
    val preferMb =
      (downV in 1024.0..34999.0 && kotlin.math.round(downV).toInt() % 512 == 0) ||
        (upV in 1024.0..34999.0 && kotlin.math.round(upV).toInt() % 512 == 0)
    mutableStateOf(if (preferMb) SpeedCapUnit.MB else SpeedCapUnit.KB)
  }
  var downLimit by remember(device) {
    mutableStateOf(RouterFormatters.formatSpeedCapForInput(device.qosListDownLimit, speedUnit))
  }
  var upLimit by remember(device) {
    mutableStateOf(RouterFormatters.formatSpeedCapForInput(device.qosListUpLimit, speedUnit))
  }
  var allowAccess by remember(device) { mutableStateOf(!device.isBlocked) }

  val currentDownKbps = RouterFormatters.parseSpeedCapToKbps(downLimit, speedUnit)
  val currentUpKbps = RouterFormatters.parseSpeedCapToKbps(upLimit, speedUnit)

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

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Speed Limit Unit", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          SpeedCapUnit.entries.forEach { unit ->
            FilterChip(
              selected = speedUnit == unit,
              onClick = {
                if (speedUnit != unit) {
                  downLimit = RouterFormatters.convertSpeedCapInput(downLimit, speedUnit, unit)
                  upLimit = RouterFormatters.convertSpeedCapInput(upLimit, speedUnit, unit)
                  speedUnit = unit
                }
              },
              label = { Text(unit.label, maxLines = 1, softWrap = false) },
              modifier = Modifier.testTag("speed_unit_${unit.name.lowercase()}"),
            )
          }
        }
      }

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
          "10 MB/s" to "10240",
        ).forEach { (label, kbps) ->
          val chipSelected =
            if (kbps.isEmpty()) downLimit.isBlank()
            else downLimit.isNotBlank() && currentDownKbps == kbps
          FilterChip(
            selected = chipSelected,
            onClick = {
              if (kbps.isEmpty()) {
                downLimit = ""
              } else {
                val kbpsNum = kbps.toInt()
                val targetUnit = if (kbpsNum >= 1024) SpeedCapUnit.MB else SpeedCapUnit.KB
                if (targetUnit != speedUnit) {
                  upLimit = RouterFormatters.convertSpeedCapInput(upLimit, speedUnit, targetUnit)
                  speedUnit = targetUnit
                }
                downLimit = RouterFormatters.formatSpeedCapForInput(kbps, targetUnit)
              }
            },
            label = { Text(label) },
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = downLimit,
          onValueChange = { raw ->
            val filtered =
              raw.filterIndexed { idx, ch ->
                ch.isDigit() || (speedUnit == SpeedCapUnit.MB && ch == '.' && raw.indexOf('.') == idx)
              }
            downLimit = filtered
          },
          label = { Text("Down Cap (${speedUnit.label})") },
          placeholder = { Text("Unlimited") },
          singleLine = true,
          supportingText =
            if (speedUnit == SpeedCapUnit.MB && downLimit.isNotBlank()) {
              { Text("= $currentDownKbps KB/s") }
            } else {
              null
            },
          keyboardOptions =
            KeyboardOptions(
              keyboardType =
                if (speedUnit == SpeedCapUnit.MB) KeyboardType.Decimal else KeyboardType.Number,
            ),
          modifier = Modifier.weight(1f).testTag("device_down_limit_input"),
        )
        OutlinedTextField(
          value = upLimit,
          onValueChange = { raw ->
            val filtered =
              raw.filterIndexed { idx, ch ->
                ch.isDigit() || (speedUnit == SpeedCapUnit.MB && ch == '.' && raw.indexOf('.') == idx)
              }
            upLimit = filtered
          },
          label = { Text("Up Cap (${speedUnit.label})") },
          placeholder = { Text("Unlimited") },
          singleLine = true,
          supportingText =
            if (speedUnit == SpeedCapUnit.MB && upLimit.isNotBlank()) {
              { Text("= $currentUpKbps KB/s") }
            } else {
              null
            },
          keyboardOptions =
            KeyboardOptions(
              keyboardType =
                if (speedUnit == SpeedCapUnit.MB) KeyboardType.Decimal else KeyboardType.Number,
            ),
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
              text = if (allowAccess) "Internet Access Allowed" else "Internet Blocked (Client)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text =
                if (allowAccess) "Toggle off to block this client's internet access"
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
          onSave(remark, currentDownKbps, currentUpKbps, allowAccess)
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

@Composable
private fun AddBlacklistMacDialog(
  seenDevices: List<SeenDeviceRecord>,
  onlineDevices: List<OnlineDeviceDto>,
  existingBlacklist: List<MacFilterItemDto>,
  onDismiss: () -> Unit,
  onConfirm: (mac: String, remark: String) -> Unit,
) {
  var macInput by remember { mutableStateOf("") }
  var remarkInput by remember { mutableStateOf("") }

  val quickPickCandidates =
    remember(seenDevices, onlineDevices, existingBlacklist) {
      val alreadyBlocked = existingBlacklist.map { it.normalizedMac }.toSet()
      val seenPairs =
        seenDevices.map { it.normalizedMac to it.displayName }
      val onlinePairs =
        onlineDevices.map { it.qosListMac.trim().lowercase() to it.displayName }
      (onlinePairs + seenPairs)
        .filter { (mac, _) -> mac.isNotBlank() && mac !in alreadyBlocked }
        .distinctBy { it.first }
    }

  val macValid = RouterFormatters.isValidMacAddress(macInput)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add MAC to Blacklist") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (quickPickCandidates.isNotEmpty()) {
          Text(
            text = "Recent / connected devices:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(quickPickCandidates, key = { it.first }) { (mac, label) ->
              FilterChip(
                selected = macInput.equals(mac, ignoreCase = true),
                onClick = {
                  macInput = mac.uppercase()
                  if (remarkInput.isBlank()) {
                    remarkInput = label.take(24)
                  }
                },
                label = { Text(label, maxLines = 1, softWrap = false) },
              )
            }
          }
        }

        OutlinedTextField(
          value = macInput,
          onValueChange = { macInput = it.uppercase() },
          label = { Text("MAC Address") },
          placeholder = { Text("A6:CF:73:1C:24:2E") },
          singleLine = true,
          textStyle = MonoDataStyle,
          isError = macInput.isNotBlank() && !macValid,
          supportingText =
            if (macInput.isNotBlank() && !macValid) {
              { Text("Format: AA:BB:CC:DD:EE:FF") }
            } else {
              null
            },
          modifier = Modifier.fillMaxWidth().testTag("blacklist_mac_input"),
        )

        OutlinedTextField(
          value = remarkInput,
          onValueChange = { remarkInput = it },
          label = { Text("Remark (Optional)") },
          placeholder = { Text("Device name or note") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("blacklist_remark_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(macInput.trim().uppercase(), remarkInput.trim()) },
        enabled = macValid,
        colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
        modifier = Modifier.testTag("confirm_add_blacklist_button"),
      ) {
        Text("Blacklist")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
