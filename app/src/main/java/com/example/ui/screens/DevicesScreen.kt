package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tablet
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.IntruderAlertRecord
import com.example.data.model.IntruderAlertStatus
import com.example.data.model.MacFilterItemDto
import com.example.data.model.OnlineDeviceDto
import com.example.data.model.SeenDeviceRecord
import com.example.data.prefs.DeviceIconType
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
  onAddWhitelistMac: (mac: String, remark: String) -> Unit,
  onRemoveWhitelistMac: (MacFilterItemDto) -> Unit,
  onSwitchMacFilterMode: (targetMode: String) -> Unit,
  onSetDeviceIcon: (mac: String, iconType: DeviceIconType) -> Unit,
  onTrustAlert: (IntruderAlertRecord) -> Unit,
  onBlockAlert: (IntruderAlertRecord) -> Unit,
) {
  var expandedDeviceMac by remember { mutableStateOf<String?>(null) }
  var iconPickerTarget by remember { mutableStateOf<MacFilterItemDto?>(null) }
  var searchExpanded by remember { mutableStateOf(false) }
  var showAddBlacklistDialog by remember { mutableStateOf(false) }
  var showAddWhitelistDialog by remember { mutableStateOf(false) }
  var pendingModeSwitch by remember { mutableStateOf<String?>(null) }
  var pendingWhitelistRemove by remember { mutableStateOf<MacFilterItemDto?>(null) }
  val isWhitelistMode = uiState.macFilter?.isWhitelistMode == true
  val localhostMac = remember(uiState.nat) { uiState.nat?.localhost?.localhostMAC?.trim().orEmpty() }
  val onlineMacSet =
    remember(uiState.devices) {
      uiState.devices.map { it.qosListMac.trim().lowercase() }.toSet()
    }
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

  val allBlacklistItems =
    remember(uiState.macFilter) {
      uiState.macFilter?.macFilterList.orEmpty().filter { !it.isWhitelist }
    }

  val activeBlacklistItems =
    remember(allBlacklistItems, isWhitelistMode, uiState.deviceSearch) {
      if (isWhitelistMode) return@remember emptyList()
      val q = uiState.deviceSearch.trim().lowercase()
      allBlacklistItems.filter { item ->
        q.isEmpty() ||
          item.displayName.lowercase().contains(q) ||
          item.hostname.lowercase().contains(q) ||
          item.mac.lowercase().contains(q)
      }
    }

  val allWhitelistItems =
    remember(uiState.macFilter) {
      uiState.macFilter?.macFilterList.orEmpty().filter { it.isWhitelist }
    }

  val activeWhitelistItems =
    remember(allWhitelistItems, isWhitelistMode, uiState.deviceSearch) {
      if (!isWhitelistMode) return@remember emptyList()
      val q = uiState.deviceSearch.trim().lowercase()
      allWhitelistItems.filter { item ->
        q.isEmpty() ||
          item.displayName.lowercase().contains(q) ||
          item.hostname.lowercase().contains(q) ||
          item.mac.lowercase().contains(q)
      }
    }

  if (showAddBlacklistDialog) {
    AddMacFilterDialog(
      title = "Add MAC to Blacklist",
      confirmLabel = "Blacklist",
      isWhitelist = false,
      seenDevices = uiState.seenDevices,
      onlineDevices = uiState.devices,
      existingItems = allBlacklistItems,
      localhostMac = localhostMac,
      onDismiss = { showAddBlacklistDialog = false },
      onConfirm = { mac, remark ->
        onAddBlacklistMac(mac, remark)
        showAddBlacklistDialog = false
      },
    )
  }

  if (showAddWhitelistDialog) {
    AddMacFilterDialog(
      title = "Add MAC to Whitelist",
      confirmLabel = "Whitelist",
      isWhitelist = true,
      seenDevices = uiState.seenDevices,
      onlineDevices = uiState.devices,
      existingItems = allWhitelistItems,
      localhostMac = localhostMac,
      onDismiss = { showAddWhitelistDialog = false },
      onConfirm = { mac, remark ->
        onAddWhitelistMac(mac, remark)
        showAddWhitelistDialog = false
      },
    )
  }

  pendingModeSwitch?.let { targetMode ->
    val switchingToWhitelist = targetMode == "pass"
    val localMissing =
      switchingToWhitelist &&
        localhostMac.isNotBlank() &&
        allWhitelistItems.none { it.mac.trim().equals(localhostMac, ignoreCase = true) }
    val whitelistEmpty = switchingToWhitelist && allWhitelistItems.isEmpty()

    AlertDialog(
      onDismissRequest = { pendingModeSwitch = null },
      icon = {
        Icon(
          imageVector = if (localMissing || whitelistEmpty) Icons.Filled.Warning else Icons.Filled.VerifiedUser,
          contentDescription = null,
          tint = if (localMissing || whitelistEmpty) CoralAlert else MaterialTheme.colorScheme.primary,
        )
      },
      title = {
        Text(if (switchingToWhitelist) "Switch to Whitelist Mode?" else "Switch to Blacklist Mode?")
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (switchingToWhitelist) {
            if (whitelistEmpty) {
              Text(
                text = "Your Whitelist is currently empty. Add at least one allowed device before switching to Whitelist mode to avoid losing router access.",
                color = CoralAlert,
              )
            } else {
              Text(
                text = "Only the ${allWhitelistItems.size} whitelisted device(s) will be allowed to connect to Wi-Fi. Unknown devices will be rejected automatically.",
              )
              if (localMissing) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = CoralAlert.copy(alpha = 0.14f),
                  border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.55f)),
                ) {
                  Text(
                    text = "Lockout warning: This admin/proxy device (${localhostMac.uppercase()}) is NOT in your Whitelist. Switching now may cut off your connection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralAlert,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }
            }
          } else {
            Text(
              text = "All devices will be allowed to connect to Wi-Fi except the ${allBlacklistItems.size} device(s) in your Blacklist. Client Management block toggles will become available again.",
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSwitchMacFilterMode(targetMode)
            pendingModeSwitch = null
          },
          enabled = !whitelistEmpty && !uiState.isSaving,
          colors =
            if (localMissing) ButtonDefaults.buttonColors(containerColor = CoralAlert)
            else ButtonDefaults.buttonColors(),
          modifier = Modifier.testTag("confirm_switch_mac_mode_button"),
        ) {
          Text(if (switchingToWhitelist) "Enable Whitelist" else "Enable Blacklist")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingModeSwitch = null }) { Text("Cancel") }
      },
    )
  }

  pendingWhitelistRemove?.let { item ->
    val isLocalDevice =
      localhostMac.isNotBlank() && item.mac.trim().equals(localhostMac, ignoreCase = true)
    val isLastItem = allWhitelistItems.size <= 1

    AlertDialog(
      onDismissRequest = { pendingWhitelistRemove = null },
      icon = {
        Icon(
          imageVector = if (isLocalDevice || isLastItem) Icons.Filled.Warning else Icons.Filled.Block,
          contentDescription = null,
          tint = CoralAlert,
        )
      },
      title = { Text("Remove from Whitelist?") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Remove ${item.displayName} (${item.mac.uppercase()}) from the allowed Whitelist?")
          if (isLastItem) {
            Text(
              text = "This is the last allowed device. Switch to Blacklist mode instead to avoid locking everyone out.",
              style = MaterialTheme.typography.bodySmall,
              color = CoralAlert,
            )
          } else if (isLocalDevice) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = CoralAlert.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.55f)),
            ) {
              Text(
                text = "Lockout warning: This MAC matches your current admin/proxy device. Removing it may immediately disconnect your remote access!",
                style = MaterialTheme.typography.bodySmall,
                color = CoralAlert,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onRemoveWhitelistMac(item)
            pendingWhitelistRemove = null
          },
          enabled = !isLastItem && !uiState.isSaving,
          colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
          modifier = Modifier.testTag("confirm_remove_whitelist_button"),
        ) {
          Text("Remove")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingWhitelistRemove = null }) { Text("Cancel") }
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
          val chipLabel =
            if (filter == DeviceFilter.BLOCKED && isWhitelistMode) "Whitelist"
            else filter.label
          FilterChip(
            selected = uiState.deviceFilter == filter,
            onClick = { onFilterChange(filter) },
            label = { Text(chipLabel, maxLines = 1, softWrap = false) },
            modifier = Modifier.testTag("device_filter_${filter.name.lowercase()}"),
          )
        }
      }
    }

    val showBlacklistEntries =
      uiState.deviceFilter == DeviceFilter.BLOCKED && !isWhitelistMode && activeBlacklistItems.isNotEmpty()
    val showWhitelistEntries =
      uiState.deviceFilter == DeviceFilter.BLOCKED && isWhitelistMode && activeWhitelistItems.isNotEmpty()
    if (
      filteredDevices.isEmpty() &&
        !showBlacklistEntries &&
        !showWhitelistEntries &&
        uiState.deviceFilter != DeviceFilter.BLOCKED
    ) {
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
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              border =
                BorderStroke(
                  1.dp,
                  if (isWhitelistMode) EmeraldOnline.copy(alpha = 0.45f)
                  else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Access Control Mode",
                    style = MaterialTheme.typography.labelLarge,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                      selected = !isWhitelistMode,
                      onClick = {
                        if (isWhitelistMode && !uiState.isSaving) {
                          pendingModeSwitch = "deny"
                        }
                      },
                      label = { Text("Blacklist", maxLines = 1, softWrap = false) },
                      modifier = Modifier.testTag("mode_chip_blacklist"),
                    )
                    FilterChip(
                      selected = isWhitelistMode,
                      onClick = {
                        if (!isWhitelistMode && !uiState.isSaving) {
                          pendingModeSwitch = "pass"
                        }
                      },
                      label = { Text("Whitelist", maxLines = 1, softWrap = false) },
                      modifier = Modifier.testTag("mode_chip_whitelist"),
                    )
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text =
                        if (isWhitelistMode) "Whitelist (${allWhitelistItems.size})"
                        else "Blacklist (${allBlacklistItems.size})",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text =
                        if (isWhitelistMode) {
                          "Only approved MACs can join Wi-Fi. Client Management block toggles are hidden in this mode."
                        } else {
                          "Blocked MACs cannot connect to Wi-Fi. Add offline MACs directly or block online devices."
                        },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  FilledTonalButton(
                    onClick = {
                      if (isWhitelistMode) showAddWhitelistDialog = true
                      else showAddBlacklistDialog = true
                    },
                    enabled = !uiState.isSaving,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier =
                      Modifier
                        .height(48.dp)
                        .testTag(if (isWhitelistMode) "add_whitelist_mac_button" else "add_blacklist_mac_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Add,
                      contentDescription = if (isWhitelistMode) "Add MAC to Whitelist" else "Add MAC to Blacklist",
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Add MAC", maxLines = 1, softWrap = false)
                  }
                }
              }
            }
          }
          if (!isWhitelistMode && filteredDevices.isEmpty() && activeBlacklistItems.isEmpty()) {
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
          if (isWhitelistMode && activeWhitelistItems.isEmpty()) {
            item(key = "whitelist_empty_hint") {
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  imageVector = Icons.Filled.VerifiedUser,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(44.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                  text = if (uiState.deviceSearch.isNotBlank()) "No matching whitelisted devices" else "No whitelisted devices",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Tap Add MAC above to allow a device to join Wi-Fi.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
        if (showWhitelistEntries) {
          items(activeWhitelistItems, key = { "wl_${it.normalizedMac}" }) { item ->
            val isLocalhost =
              localhostMac.isNotBlank() && item.mac.trim().equals(localhostMac, ignoreCase = true)
            val isOnline = item.normalizedMac in onlineMacSet
            val customIcon = uiState.deviceIcons[item.normalizedMac] ?: DeviceIconType.AUTO
            WhitelistedMacCard(
              item = item,
              customIcon = customIcon,
              isLocalhost = isLocalhost,
              isOnline = isOnline,
              isSaving = uiState.isSaving,
              onEditIcon = { iconPickerTarget = item },
              onRemove = { pendingWhitelistRemove = item },
            )
          }
        }
        if (showBlacklistEntries) {
          items(activeBlacklistItems, key = { "bl_${it.normalizedMac}" }) { item ->
            val customIcon = uiState.deviceIcons[item.normalizedMac] ?: DeviceIconType.AUTO
            BlacklistedMacCard(
              item = item,
              customIcon = customIcon,
              isSaving = uiState.isSaving,
              onEditIcon = { iconPickerTarget = item },
              onUnblock = { onUnblockBlacklisted(item) },
            )
          }
        }
        items(filteredDevices, key = { it.qosListMac }) { device ->
          val isExpanded =
            expandedDeviceMac != null &&
              expandedDeviceMac.equals(device.qosListMac, ignoreCase = true)
          val customIcon =
            uiState.deviceIcons[device.qosListMac.trim().lowercase()] ?: DeviceIconType.AUTO
          DeviceRowCard(
            device = device,
            customIcon = customIcon,
            isExpanded = isExpanded,
            isWhitelistMode = isWhitelistMode,
            isSaving = uiState.isSaving,
            onToggleExpand = {
              expandedDeviceMac = if (isExpanded) null else device.qosListMac
            },
            onSelectIcon = { iconType ->
              onSetDeviceIcon(device.qosListMac, iconType)
            },
            onSave = { remark, downLimit, upLimit, allow ->
              onSaveDeviceQos(device, remark, downLimit, upLimit, allow)
              expandedDeviceMac = null
            },
          )
        }
      }
    }
  }

  iconPickerTarget?.let { target ->
    val currentIcon = uiState.deviceIcons[target.normalizedMac] ?: DeviceIconType.AUTO
    DeviceIconPickerDialog(
      deviceName = target.displayName,
      selectedIcon = currentIcon,
      onDismiss = { iconPickerTarget = null },
      onSelectIcon = { iconType ->
        onSetDeviceIcon(target.mac, iconType)
        iconPickerTarget = null
      },
    )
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
  customIcon: DeviceIconType,
  isSaving: Boolean,
  onEditIcon: () -> Unit,
  onUnblock: () -> Unit,
) {
  val cardIcon =
    if (customIcon != DeviceIconType.AUTO) deviceIconVector(customIcon)
    else Icons.Filled.Block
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
        onClick = onEditIcon,
        shape = RoundedCornerShape(12.dp),
        color = CoralAlert.copy(alpha = 0.14f),
        modifier = Modifier.size(48.dp).testTag("blacklist_icon_${item.normalizedMac}"),
      ) {
        Icon(
          imageVector = cardIcon,
          contentDescription = "Change icon for ${item.displayName}",
          tint = CoralAlert,
          modifier = Modifier.padding(12.dp),
        )
      }
      Spacer(Modifier.width(10.dp))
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
        modifier = Modifier.height(48.dp).testTag("unblock_blacklist_${item.normalizedMac}"),
      ) {
        Text("Unblock", maxLines = 1, softWrap = false)
      }
    }
  }
}

@Composable
private fun WhitelistedMacCard(
  item: MacFilterItemDto,
  customIcon: DeviceIconType,
  isLocalhost: Boolean,
  isOnline: Boolean,
  isSaving: Boolean,
  onEditIcon: () -> Unit,
  onRemove: () -> Unit,
) {
  val cardIcon =
    if (customIcon != DeviceIconType.AUTO) deviceIconVector(customIcon)
    else Icons.Filled.VerifiedUser
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("whitelist_card_${item.normalizedMac}"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        1.dp,
        if (isLocalhost) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        else EmeraldOnline.copy(alpha = 0.45f),
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        onClick = onEditIcon,
        shape = RoundedCornerShape(12.dp),
        color = EmeraldOnline.copy(alpha = 0.14f),
        modifier = Modifier.size(48.dp).testTag("whitelist_icon_${item.normalizedMac}"),
      ) {
        Icon(
          imageVector = cardIcon,
          contentDescription = "Change icon for ${item.displayName}",
          tint = EmeraldOnline,
          modifier = Modifier.padding(12.dp),
        )
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = item.displayName,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (isLocalhost) {
            Surface(
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = "ADMIN",
                style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          } else if (isOnline) {
            Surface(
              color = EmeraldOnline.copy(alpha = 0.15f),
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = "ONLINE",
                style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                color = EmeraldOnline,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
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
        onClick = onRemove,
        enabled = !isSaving,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.height(48.dp).testTag("remove_whitelist_${item.normalizedMac}"),
      ) {
        Text("Remove", maxLines = 1, softWrap = false)
      }
    }
  }
}

@Composable
private fun DeviceRowCard(
  device: OnlineDeviceDto,
  customIcon: DeviceIconType,
  isExpanded: Boolean,
  isWhitelistMode: Boolean,
  isSaving: Boolean,
  onToggleExpand: () -> Unit,
  onSelectIcon: (DeviceIconType) -> Unit,
  onSave: (remark: String, downLimitKbps: String, upLimitKbps: String, allowAccess: Boolean) -> Unit,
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
    resolveOnlineDeviceIcon(
      customIcon = customIcon,
      isBlocked = isBlocked,
      isWired = device.isWired,
      hostname = device.qosListHostname,
      remark = device.qosListRemark,
    )

  val chevronRotation by
    animateFloatAsState(
      targetValue = if (isExpanded) 180f else 0f,
      label = "device_expand_chevron",
    )

  val limitText = RouterFormatters.formatLimitLabel(device.qosListDownLimit)
  val isCapped = !limitText.equals("Unlimited", ignoreCase = true)
  val telemetryStyle = MonoDataStyle.copy(fontSize = 11.sp, lineHeight = 14.sp)

  Surface(
    modifier = Modifier.fillMaxWidth().testTag("device_card_${device.qosListMac}"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = if (isExpanded) 1.5.dp else 1.dp,
        color =
          when {
            isBlocked -> CoralAlert.copy(alpha = if (isExpanded) 0.75f else 0.45f)
            isExpanded -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
          },
      ),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .padding(14.dp),
      ) {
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
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            Spacer(Modifier.height(2.dp))
            Text(
              text = "${device.qosListIP} • ${device.qosListMac.uppercase()}",
              style = telemetryStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Icon(
            imageVector = Icons.Filled.ExpandMore,
            contentDescription = if (isExpanded) "Collapse device settings" else "Expand device settings",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp).rotate(chevronRotation),
          )
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Filled.ArrowDownward,
                contentDescription = "Download",
                tint = CyanTelemetry,
                modifier = Modifier.size(13.dp),
              )
              Spacer(Modifier.width(2.dp))
              Text(
                text = RouterFormatters.formatSpeedKbps(device.qosListDownSpeed),
                style = telemetryStyle,
                maxLines = 1,
                softWrap = false,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Filled.ArrowUpward,
                contentDescription = "Upload",
                tint = AmberUpload,
                modifier = Modifier.size(13.dp),
              )
              Spacer(Modifier.width(2.dp))
              Text(
                text = RouterFormatters.formatSpeedKbps(device.qosListUpSpeed),
                style = telemetryStyle,
                maxLines = 1,
                softWrap = false,
              )
            }
          }

          Spacer(Modifier.width(8.dp))

          Text(
            text = RouterFormatters.formatUptime(device.qoslistConnectTime),
            style = telemetryStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
          )
        }

        Spacer(Modifier.height(4.dp))

        Text(
          text = "Cap: $limitText",
          style = telemetryStyle,
          color =
            if (isCapped) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }

      AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        DeviceInlineQosEditor(
          device = device,
          selectedIcon = customIcon,
          isWhitelistMode = isWhitelistMode,
          isSaving = isSaving,
          onSelectIcon = onSelectIcon,
          onCancel = onToggleExpand,
          onSave = onSave,
        )
      }
    }
  }
}

@Composable
private fun DeviceInlineQosEditor(
  device: OnlineDeviceDto,
  selectedIcon: DeviceIconType,
  isWhitelistMode: Boolean,
  isSaving: Boolean,
  onSelectIcon: (DeviceIconType) -> Unit,
  onCancel: () -> Unit,
  onSave: (remark: String, downLimitKbps: String, upLimitKbps: String, allowAccess: Boolean) -> Unit,
) {
  // Keyed on MAC so live polling speed updates do not wipe user edits while expanded.
  var remark by remember(device.qosListMac) { mutableStateOf(device.qosListRemark) }
  var speedUnit by remember(device.qosListMac) {
    val downV = device.qosListDownLimit.toDoubleOrNull() ?: 38528.0
    val upV = device.qosListUpLimit.toDoubleOrNull() ?: 38528.0
    val preferMb =
      (downV in 128.0..34999.0 && kotlin.math.round(downV).toInt() % 64 == 0) ||
        (upV in 128.0..34999.0 && kotlin.math.round(upV).toInt() % 64 == 0)
    mutableStateOf(if (preferMb) SpeedCapUnit.MB else SpeedCapUnit.KB)
  }
  var downLimit by remember(device.qosListMac) {
    mutableStateOf(RouterFormatters.formatSpeedCapForInput(device.qosListDownLimit, speedUnit))
  }
  var upLimit by remember(device.qosListMac) {
    mutableStateOf(RouterFormatters.formatSpeedCapForInput(device.qosListUpLimit, speedUnit))
  }
  var allowAccess by remember(device.qosListMac, isWhitelistMode) {
    mutableStateOf(if (isWhitelistMode) true else !device.isBlocked)
  }

  val currentDownKbps = RouterFormatters.parseSpeedCapToKbps(downLimit, speedUnit)
  val currentUpKbps = RouterFormatters.parseSpeedCapToKbps(upLimit, speedUnit)

  Column(
    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

    OutlinedTextField(
      value = remark,
      onValueChange = { remark = it },
      label = { Text("Device Nickname / Remark") },
      placeholder = { Text(device.qosListHostname) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("device_remark_input"),
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text("Device Icon", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DeviceIconType.entries.forEach { iconType ->
          FilterChip(
            selected = selectedIcon == iconType,
            onClick = { onSelectIcon(iconType) },
            leadingIcon = {
              Icon(
                imageVector = deviceIconVector(iconType),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            },
            label = { Text(iconType.label, maxLines = 1, softWrap = false) },
            modifier = Modifier.testTag("device_icon_chip_${iconType.storageKey}"),
          )
        }
      }
    }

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

    Text("Quick Speed Limits (Down + Up)", style = MaterialTheme.typography.labelLarge)
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(
        "Unlimited" to "",
        "1 Mbps" to "128",
        "2 Mbps" to "256",
        "5 Mbps" to "640",
        "10 Mbps" to "1280",
        "20 Mbps" to "2560",
        "50 Mbps" to "6400",
      ).forEach { (label, kbps) ->
        val chipSelected =
          if (kbps.isEmpty()) downLimit.isBlank() && upLimit.isBlank()
          else downLimit.isNotBlank() && upLimit.isNotBlank() && currentDownKbps == kbps && currentUpKbps == kbps
        FilterChip(
          selected = chipSelected,
          onClick = {
            if (kbps.isEmpty()) {
              downLimit = ""
              upLimit = ""
            } else {
              val kbpsNum = kbps.toInt()
              val targetUnit = if (kbpsNum >= 128) SpeedCapUnit.MB else SpeedCapUnit.KB
              speedUnit = targetUnit
              val formatted = RouterFormatters.formatSpeedCapForInput(kbps, targetUnit)
              downLimit = formatted
              upLimit = formatted
            }
          },
          label = { Text(label, maxLines = 1, softWrap = false) },
          modifier =
            Modifier.testTag(
              "speed_preset_${if (kbps.isEmpty()) "unlimited" else kbps}"
            ),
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
            { Text("= ${(currentDownKbps.toIntOrNull() ?: 0) * 8} Kbps") }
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
            { Text("= ${(currentUpKbps.toIntOrNull() ?: 0) * 8} Kbps") }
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

    if (isWhitelistMode) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = EmeraldOnline.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, EmeraldOnline.copy(alpha = 0.35f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.VerifiedUser,
            contentDescription = null,
            tint = EmeraldOnline,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Whitelist mode is active — manage Wi-Fi access from the Whitelist tab.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color =
          if (allowAccess) MaterialTheme.colorScheme.surfaceVariant
          else CoralAlert.copy(alpha = 0.14f),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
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
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextButton(
        onClick = onCancel,
        modifier = Modifier.height(48.dp).testTag("device_cancel_button"),
      ) {
        Text("Close", maxLines = 1, softWrap = false)
      }
      Button(
        onClick = {
          onSave(remark, currentDownKbps, currentUpKbps, if (isWhitelistMode) true else allowAccess)
        },
        enabled = !isSaving,
        modifier = Modifier.weight(1f).height(48.dp).testTag("device_save_button"),
        colors =
          if (isWhitelistMode || allowAccess) ButtonDefaults.buttonColors()
          else ButtonDefaults.buttonColors(containerColor = CoralAlert),
      ) {
        Text(
          text = if (isWhitelistMode || allowAccess) "Apply QoS Settings" else "Save & Block Device",
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}

@Composable
private fun AddMacFilterDialog(
  title: String,
  confirmLabel: String,
  isWhitelist: Boolean,
  seenDevices: List<SeenDeviceRecord>,
  onlineDevices: List<OnlineDeviceDto>,
  existingItems: List<MacFilterItemDto>,
  localhostMac: String,
  onDismiss: () -> Unit,
  onConfirm: (mac: String, remark: String) -> Unit,
) {
  var macInput by remember { mutableStateOf("") }
  var remarkInput by remember { mutableStateOf("") }

  val quickPickCandidates =
    remember(seenDevices, onlineDevices, existingItems, isWhitelist) {
      val alreadyListed = existingItems.map { it.normalizedMac }.toSet()
      val seenPairs = seenDevices.map { it.normalizedMac to it.displayName }
      val onlinePairs = onlineDevices.map { it.qosListMac.trim().lowercase() to it.displayName }
      (onlinePairs + seenPairs)
        .filter { (mac, _) -> mac.isNotBlank() && mac !in alreadyListed }
        .distinctBy { it.first }
    }

  val macValid = RouterFormatters.isValidMacAddress(macInput)
  val isLocalhostWarning =
    !isWhitelist &&
      localhostMac.isNotBlank() &&
      macInput.trim().equals(localhostMac, ignoreCase = true)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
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
          placeholder = { Text("AA:BB:CC:DD:EE:FF") },
          singleLine = true,
          textStyle = MonoDataStyle,
          isError = macInput.isNotBlank() && !macValid,
          supportingText =
            if (macInput.isNotBlank() && !macValid) {
              { Text("Format: AA:BB:CC:DD:EE:FF") }
            } else {
              null
            },
          modifier =
            Modifier
              .fillMaxWidth()
              .testTag(if (isWhitelist) "whitelist_mac_input" else "blacklist_mac_input"),
        )

        OutlinedTextField(
          value = remarkInput,
          onValueChange = { remarkInput = it },
          label = { Text("Remark (Optional)") },
          placeholder = { Text("Device name or note") },
          singleLine = true,
          modifier =
            Modifier
              .fillMaxWidth()
              .testTag(if (isWhitelist) "whitelist_remark_input" else "blacklist_remark_input"),
        )

        if (isLocalhostWarning) {
          Text(
            text = "Warning: This MAC matches your current admin/proxy device.",
            style = MaterialTheme.typography.bodySmall,
            color = CoralAlert,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(macInput.trim().uppercase(), remarkInput.trim()) },
        enabled = macValid,
        colors =
          if (isWhitelist) ButtonDefaults.buttonColors()
          else ButtonDefaults.buttonColors(containerColor = CoralAlert),
        modifier =
          Modifier.testTag(
            if (isWhitelist) "confirm_add_whitelist_button" else "confirm_add_blacklist_button"
          ),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

private fun deviceIconVector(iconType: DeviceIconType): ImageVector {
  return when (iconType) {
    DeviceIconType.AUTO -> Icons.Filled.AutoAwesome
    DeviceIconType.PHONE -> Icons.Filled.Smartphone
    DeviceIconType.LAPTOP -> Icons.Filled.Laptop
    DeviceIconType.TV -> Icons.Filled.Tv
    DeviceIconType.CAMERA -> Icons.Filled.Videocam
    DeviceIconType.TABLET -> Icons.Filled.Tablet
    DeviceIconType.DESKTOP -> Icons.Filled.Computer
    DeviceIconType.CONSOLE -> Icons.Filled.SportsEsports
    DeviceIconType.ROUTER -> Icons.Filled.Router
  }
}

private fun resolveOnlineDeviceIcon(
  customIcon: DeviceIconType,
  isBlocked: Boolean,
  isWired: Boolean,
  hostname: String,
  remark: String,
): ImageVector {
  if (customIcon != DeviceIconType.AUTO) {
    return deviceIconVector(customIcon)
  }
  if (isBlocked) return Icons.Filled.Block
  if (isWired) return Icons.Filled.Cable
  val combined = "$hostname $remark".lowercase()
  return when {
    combined.contains("cam") || combined.contains("ipc") || combined.contains("cctv") ->
      Icons.Filled.Videocam
    combined.contains("laptop") || combined.contains("macbook") || combined.contains("notebook") ->
      Icons.Filled.Laptop
    combined.contains("tablet") || combined.contains("ipad") -> Icons.Filled.Tablet
    combined.contains("tv") || combined.contains("roku") || combined.contains("bravia") ->
      Icons.Filled.Tv
    combined.contains("ps4") ||
      combined.contains("ps5") ||
      combined.contains("xbox") ||
      combined.contains("nintendo") ||
      combined.contains("switch") -> Icons.Filled.SportsEsports
    else -> Icons.Filled.Smartphone
  }
}

@Composable
private fun DeviceIconPickerDialog(
  deviceName: String,
  selectedIcon: DeviceIconType,
  onDismiss: () -> Unit,
  onSelectIcon: (DeviceIconType) -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Choose Device Icon")
        Text(
          text = deviceName,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DeviceIconType.entries.chunked(3).forEach { rowItems ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            rowItems.forEach { iconType ->
              val isSelected = iconType == selectedIcon
              Surface(
                onClick = { onSelectIcon(iconType) },
                shape = RoundedCornerShape(12.dp),
                color =
                  if (isSelected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border =
                  BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color =
                      if (isSelected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                  ),
                modifier =
                  Modifier
                    .weight(1f)
                    .height(68.dp)
                    .testTag("icon_picker_option_${iconType.storageKey}"),
              ) {
                Column(
                  modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Icon(
                    imageVector = deviceIconVector(iconType),
                    contentDescription = null,
                    tint =
                      if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = iconType.label,
                    style = MaterialTheme.typography.labelSmall,
                    color =
                      if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(48.dp).testTag("icon_picker_cancel_button"),
      ) {
        Text("Cancel")
      }
    },
  )
}

