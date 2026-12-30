package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.model.ApiLogEntry
import com.example.data.model.LanCfgDto
import com.example.data.model.MacFilterDto
import com.example.data.model.MacFilterItemDto
import com.example.data.model.NatResponse
import com.example.data.model.OnlineDeviceDto
import com.example.data.model.QosResponse
import com.example.data.model.SeenDeviceRecord
import com.example.data.model.SpeedSample
import com.example.data.model.StaticIpBindingDto
import com.example.data.model.StatusResponse
import com.example.data.model.SysToolsResponse
import com.example.data.model.WanAdvCfgDto
import com.example.data.model.WanBasicCfgDto
import com.example.data.model.WanResponse
import com.example.data.model.WifiAdvCfgDto
import com.example.data.model.WifiBasicCfgDto
import com.example.data.model.WifiBeamformingDto
import com.example.data.model.WifiGuestDto
import com.example.data.model.WifiPowerDto
import com.example.data.model.WifiResponse
import com.example.data.model.WifiScanItemDto
import com.example.data.model.WifiWpsDto
import com.example.data.network.AuthResult
import com.example.data.network.SessionExpiredException
import com.example.data.network.SpeedTestEngine
import com.example.data.network.SpeedTestState
import com.example.data.prefs.DeviceIconType
import com.example.data.prefs.RouterPreferences
import com.example.data.prefs.RouterUserPrefs
import com.example.data.repository.PendingNativeCfgRestore
import com.example.data.repository.RestoreBackupSummary
import com.example.data.repository.RouterConfigBackup
import com.example.data.repository.RouterConfigBackupCodec
import com.example.data.repository.RouterRepository
import com.example.data.repository.RouterSessionHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

enum class DeviceFilter(val label: String) {
  ALL("All"),
  WIFI_5G("5 GHz"),
  WIFI_2G("2.4 GHz"),
  WIRED("Wired"),
  GUEST("Guest"),
  RECENT("Recent"),
  BLOCKED("Blocked"),
}

data class RouterUiState(
  val isAuthenticated: Boolean = false,
  val isDemoMode: Boolean = false,
  val isLoggingIn: Boolean = false,
  val isAutoConnecting: Boolean = false,
  val autoConnectStatus: String = "",
  val requiresPasswordSetup: Boolean = false,
  val loginError: String? = null,
  val unreachableError: String? = null,
  val loginDisabled: Boolean = false,
  val userPrefs: RouterUserPrefs = RouterUserPrefs(),
  val isLoadingAll: Boolean = false,
  val isSaving: Boolean = false,
  val rebootCountdownSec: Int? = null,
  val isModeTransitioning: Boolean = false,
  val modeTransitionLabel: String? = null,
  val status: StatusResponse? = null,
  val speedHistory: List<SpeedSample> = emptyList(),
  val peakDownKbps: Float = 0f,
  val peakUpKbps: Float = 0f,
  val speedTest: SpeedTestState = SpeedTestState(),
  val devices: List<OnlineDeviceDto> = emptyList(),
  val guestDevices: List<OnlineDeviceDto> = emptyList(),
  val macFilter: MacFilterDto? = null,
  val deviceIcons: Map<String, DeviceIconType> = emptyMap(),
  val seenDevices: List<SeenDeviceRecord> = emptyList(),
  val deviceSearch: String = "",
  val deviceFilter: DeviceFilter = DeviceFilter.ALL,
  val wifi: WifiResponse? = null,
  val wan: WanResponse? = null,
  val sysTools: SysToolsResponse? = null,
  val nat: NatResponse? = null,
  val isLedEnabled: Boolean = true,
  val isLedToggling: Boolean = false,
  val isCheckingFirmware: Boolean = false,
  val isExportingConfig: Boolean = false,
  val isRestoringConfig: Boolean = false,
  val pendingRestoreBackup: RouterConfigBackup? = null,
  val pendingRestoreSummary: RestoreBackupSummary? = null,
  val pendingNativeRestore: PendingNativeCfgRestore? = null,
  val wifiScanResults: List<WifiScanItemDto> = emptyList(),
  val isScanningWifi: Boolean = false,
  val wifiScanError: String? = null,
  val apiLogs: List<ApiLogEntry> = emptyList(),
)

class RouterViewModel(
  private val appContext: Context,
  private val repository: RouterRepository,
  private val preferences: RouterPreferences,
) : ViewModel() {

  private val _uiState = MutableStateFlow(RouterUiState())
  val uiState: StateFlow<RouterUiState> = _uiState.asStateFlow()

  private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

  private val speedTestEngine = SpeedTestEngine()
  private var pollingJob: Job? = null
  private var speedTestJob: Job? = null
  private var refreshDevicesJob: Job? = null
  private var refreshAllJob: Job? = null
  private var reauthJob: Job? = null
  private var lastSilentReauthAtMs: Long = 0L
  private var activeSessionPassword: String? = null
  private var currentWifiTimeEn: String = "false"
  private var startupAutoLoginDone = false

  init {
    viewModelScope.launch {
      preferences.prefsFlow.collect { prefs ->
        repository.setGatewayUrl(prefs.gatewayUrl)
        _uiState.update { it.copy(userPrefs = prefs) }

        if (prefs.isLoaded && !startupAutoLoginDone) {
          startupAutoLoginDone = true
          if (prefs.hasSavedPassword) {
            attemptSilentAutoLogin(prefs.gatewayUrl)
          } else {
            _uiState.update { it.copy(requiresPasswordSetup = true) }
          }
        }
      }
    }
    viewModelScope.launch {
      preferences.seenDevicesFlow.collect { seen ->
        _uiState.update { it.copy(seenDevices = seen) }
      }
    }
    viewModelScope.launch {
      preferences.deviceIconsFlow.collect { icons ->
        _uiState.update { it.copy(deviceIcons = icons) }
      }
    }
    viewModelScope.launch {
      repository.apiLogs.collect { logs ->
        if (!_uiState.value.isDemoMode) {
          _uiState.update { it.copy(apiLogs = logs) }
        }
      }
    }
  }

  private fun attemptSilentAutoLogin(gatewayUrl: String) {
    viewModelScope.launch {
      val savedPwd = preferences.getDecryptedPassword()
      if (savedPwd.isNullOrEmpty()) {
        _uiState.update {
          it.copy(isAutoConnecting = false, requiresPasswordSetup = true)
        }
        return@launch
      }

      _uiState.update {
        it.copy(
          isAutoConnecting = true,
          autoConnectStatus = "Connecting to $gatewayUrl...",
          requiresPasswordSetup = false,
          unreachableError = null,
          loginError = null,
        )
      }

      val fallbackResult =
        RouterSessionHolder.sessionMutex.withLock {
          repository.loginWithFallback(gatewayUrl, savedPwd) { candidate, isFallback ->
            if (isFallback) {
              _uiState.update { it.copy(autoConnectStatus = "Trying $candidate...") }
            }
          }
        }
      val resolvedUrl = fallbackResult.resolvedUrl
      if (fallbackResult.authResult !is AuthResult.Unreachable && fallbackResult.usedFallback) {
        preferences.saveGatewayUrl(resolvedUrl)
        _uiState.update { it.copy(userPrefs = it.userPrefs.copy(gatewayUrl = resolvedUrl)) }
        _snackbarEvents.tryEmit("Router found at $resolvedUrl")
      }
      when (val result = fallbackResult.authResult) {
        is AuthResult.Success -> {
          activeSessionPassword = savedPwd
          _uiState.update {
            it.copy(
              isDemoMode = false,
              isLoggingIn = false,
              requiresPasswordSetup = false,
              loginError = null,
              unreachableError = null,
              loginDisabled = false,
              speedHistory = emptyList(),
              peakDownKbps = 0f,
              peakUpKbps = 0f,
              autoConnectStatus = "Loading router dashboard...",
            )
          }
          // Stay on the unified HIK splash until initial router data finishes loading.
          fetchAllRouterData(isInitialColdLoad = true)
          if (_uiState.value.requiresPasswordSetup) {
            return@launch
          }
          _uiState.update {
            it.copy(
              isAuthenticated = true,
              isAutoConnecting = false,
              autoConnectStatus = "",
            )
          }
          startPolling()
        }
        is AuthResult.WrongPassword -> {
          preferences.clearSavedPassword()
          val msg =
            if (result.attemptsLeft != null) {
              "Saved password rejected (${result.attemptsLeft} attempt(s) left). Enter current admin password."
            } else {
              "Router password changed or incorrect. Enter current admin password."
            }
          _uiState.update {
            it.copy(
              isAuthenticated = false,
              isAutoConnecting = false,
              requiresPasswordSetup = true,
              loginError = msg,
            )
          }
        }
        is AuthResult.LockedOut -> {
          preferences.clearSavedPassword()
          _uiState.update {
            it.copy(
              isAuthenticated = false,
              isAutoConnecting = false,
              requiresPasswordSetup = true,
              loginError = result.message,
              loginDisabled = true,
            )
          }
        }
        is AuthResult.Unreachable -> {
          _uiState.update {
            it.copy(
              isAuthenticated = false,
              isAutoConnecting = false,
              requiresPasswordSetup = false,
              unreachableError =
                "Cannot reach $gatewayUrl or alternate address (${result.message}). Connect to router Wi-Fi and tap Retry.",
            )
          }
        }
      }
    }
  }

  fun retryAutoConnect() {
    if (_uiState.value.isAutoConnecting || _uiState.value.isLoggingIn) return
    attemptSilentAutoLogin(_uiState.value.userPrefs.gatewayUrl)
  }

  fun openManualPasswordSetup() {
    pollingJob?.cancel()
    _uiState.update {
      it.copy(
        isAuthenticated = false,
        requiresPasswordSetup = true,
        unreachableError = null,
        loginError = null,
      )
    }
  }

  fun login(gatewayInput: String, password: String) {
    if (_uiState.value.isLoggingIn || _uiState.value.isAutoConnecting) return
    val normalized = RouterPreferences.normalizeGatewayUrl(gatewayInput)
    viewModelScope.launch {
      _uiState.update { it.copy(isLoggingIn = true, loginError = null, unreachableError = null) }
      preferences.saveGatewayUrl(normalized)
      val fallbackResult =
        RouterSessionHolder.sessionMutex.withLock {
          repository.loginWithFallback(normalized, password)
        }
      val resolvedUrl = fallbackResult.resolvedUrl
      if (fallbackResult.authResult !is AuthResult.Unreachable && fallbackResult.usedFallback) {
        preferences.saveGatewayUrl(resolvedUrl)
        _uiState.update { it.copy(userPrefs = it.userPrefs.copy(gatewayUrl = resolvedUrl)) }
        _snackbarEvents.tryEmit("Router found at $resolvedUrl")
      }
      when (val result = fallbackResult.authResult) {
        is AuthResult.Success -> {
          activeSessionPassword = password
          preferences.savePassword(password)
          _uiState.update {
            it.copy(
              isAuthenticated = true,
              isDemoMode = false,
              isLoggingIn = false,
              isAutoConnecting = false,
              requiresPasswordSetup = false,
              loginError = null,
              unreachableError = null,
              loginDisabled = false,
              speedHistory = emptyList(),
              peakDownKbps = 0f,
              peakUpKbps = 0f,
            )
          }
          refreshAllData()
          startPolling()
        }
        is AuthResult.WrongPassword -> {
          val msg =
            if (result.attemptsLeft != null) {
              "Incorrect password. ${result.attemptsLeft} attempt(s) remaining before lockout."
            } else {
              "Incorrect admin password. Please check and try again."
            }
          _uiState.update { it.copy(isLoggingIn = false, loginError = msg) }
        }
        is AuthResult.LockedOut -> {
          _uiState.update {
            it.copy(isLoggingIn = false, loginError = result.message, loginDisabled = true)
          }
        }
        is AuthResult.Unreachable -> {
          _uiState.update {
            it.copy(
              isLoggingIn = false,
              loginError =
                "Cannot reach $normalized or alternate address (${result.message}). Ensure you are connected to the router Wi-Fi.",
            )
          }
        }
      }
    }
  }

  fun toggleDarkTheme() {
    val next = !_uiState.value.userPrefs.darkTheme
    viewModelScope.launch { preferences.setDarkTheme(next) }
  }

  fun updatePollingInterval(seconds: Int) {
    viewModelScope.launch {
      preferences.setPollingIntervalSec(seconds)
      if (_uiState.value.isAuthenticated) {
        startPolling()
      }
    }
  }

  fun cycleThroughputAnimation() {
    val next = _uiState.value.userPrefs.throughputAnimation.next()
    viewModelScope.launch { preferences.setThroughputAnimation(next) }
  }

  fun startSpeedTest() {
    if (_uiState.value.speedTest.isRunning) return
    speedTestJob?.cancel()
    speedTestJob =
      viewModelScope.launch {
        if (_uiState.value.isDemoMode) {
          speedTestEngine.runDemoSimulation { next ->
            _uiState.update { it.copy(speedTest = next) }
          }
        } else {
          speedTestEngine.runTest { next ->
            _uiState.update { it.copy(speedTest = next) }
          }
        }
      }
  }

  fun stopSpeedTest() {
    speedTestJob?.cancel()
    speedTestJob = null
    _uiState.update { it.copy(speedTest = SpeedTestState()) }
  }

  fun refreshAllData() {
    if (refreshAllJob?.isActive == true) return
    refreshAllJob = viewModelScope.launch { fetchAllRouterData(isInitialColdLoad = false) }
  }

  private suspend fun fetchAllRouterData(isInitialColdLoad: Boolean) {
    _uiState.update { it.copy(isLoadingAll = true) }
    try {
      val status = repository.fetchStatus()
      val qos = repository.fetchQos()
      val wifi = repository.fetchWifi()
      val wan = repository.fetchWan()
      val tools = repository.fetchSysTools()
      val powerSave =
        try {
          repository.fetchPowerSave()
        } catch (e: SessionExpiredException) {
          throw e
        } catch (_: Exception) {
          null
        }
      val nat =
        try {
          repository.fetchNat()
        } catch (e: SessionExpiredException) {
          throw e
        } catch (_: Exception) {
          null
        }
      if (powerSave?.wifiTime?.wifiTimeEn?.isNotBlank() == true) {
        currentWifiTimeEn = powerSave.wifiTime.wifiTimeEn
      }
      recordStatusSample(status)
      _uiState.update {
        it.copy(
          isLoadingAll = false,
          status = status,
          devices = qos.onlineList,
          guestDevices = qos.guestList,
          macFilter = qos.macFilter,
          wifi = wifi,
          wan = wan,
          sysTools = tools,
          nat = nat ?: it.nat,
          isLedEnabled = powerSave?.isLedOn ?: it.isLedEnabled,
          apiLogs = repository.currentLogs(),
        )
      }
      processSeenAndAlerts(qos)
    } catch (_: SessionExpiredException) {
      if (isInitialColdLoad) {
        _uiState.update { it.copy(isAutoConnecting = false, isLoadingAll = false, autoConnectStatus = "") }
      } else {
        _uiState.update { it.copy(isLoadingAll = false) }
      }
      handleSessionExpired()
    } catch (e: Exception) {
      _uiState.update { it.copy(isLoadingAll = false) }
      _snackbarEvents.tryEmit("Refresh failed: ${e.localizedMessage ?: "Network error"}")
    }
  }

  fun refreshDevices() {
    if (refreshDevicesJob?.isActive == true) return
    refreshDevicesJob =
      viewModelScope.launch {
        try {
          val qos = repository.fetchQos()
          _uiState.update {
            it.copy(
              devices = qos.onlineList,
              guestDevices = qos.guestList,
              macFilter = qos.macFilter,
              apiLogs = repository.currentLogs(),
            )
          }
          processSeenAndAlerts(qos)
        } catch (_: SessionExpiredException) {
          handleSessionExpired()
        } catch (e: Exception) {
          _snackbarEvents.tryEmit("Failed to refresh devices: ${e.localizedMessage ?: "Error"}")
        }
      }
  }

  fun updateDeviceSearch(query: String) {
    _uiState.update { it.copy(deviceSearch = query) }
  }

  fun updateDeviceFilter(filter: DeviceFilter) {
    _uiState.update { it.copy(deviceFilter = filter) }
  }

  fun setDeviceIcon(mac: String, iconType: DeviceIconType) {
    viewModelScope.launch {
      preferences.setDeviceIcon(mac, iconType)
    }
  }

  fun saveDeviceQos(
    device: OnlineDeviceDto,
    remark: String,
    downLimitKbps: String,
    upLimitKbps: String,
    allowAccess: Boolean,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val snapshot = _uiState.value
        val effectiveAllow = if (snapshot.macFilter?.isWhitelistMode == true) true else allowAccess
        val res =
          repository.updateDeviceQos(
            currentDevices = snapshot.devices,
            currentMacFilter = snapshot.macFilter,
            mac = device.qosListMac,
            remark = remark.trim(),
            downLimitKbps = downLimitKbps,
            upLimitKbps = upLimitKbps,
            allowAccess = effectiveAllow,
          )
        val qos = repository.fetchQos()
        _uiState.update {
          it.copy(
            isSaving = false,
            devices = qos.onlineList,
            guestDevices = qos.guestList,
            macFilter = qos.macFilter,
            nat = it.nat?.copy(macFilter = qos.macFilter ?: it.nat.macFilter),
            apiLogs = repository.currentLogs(),
          )
        }
        val msg =
          if (res.errCode == 0) {
            if (effectiveAllow) "Updated ${remark.ifBlank { device.displayName }}"
            else "Blacklisted ${remark.ifBlank { device.displayName }}"
          } else {
            "Router returned code ${res.errCode}"
          }
        _snackbarEvents.tryEmit(msg)
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Update failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun unblockBlacklistedMac(item: MacFilterItemDto) {
    if (_uiState.value.isSaving) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val snapshot = _uiState.value
        val res =
          repository.unblockBlacklistedMac(
            currentDevices = snapshot.devices,
            currentMacFilter = snapshot.macFilter,
            mac = item.mac,
          )
        val qos = repository.fetchQos()
        _uiState.update {
          it.copy(
            isSaving = false,
            devices = qos.onlineList,
            guestDevices = qos.guestList,
            macFilter = qos.macFilter,
            nat = it.nat?.copy(macFilter = qos.macFilter ?: it.nat.macFilter),
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "Unblocked ${item.displayName}"
          else "Router returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Unblock failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun addBlacklistMac(mac: String, remark: String) {
    if (_uiState.value.isSaving) return
    val cleanMac = mac.trim().lowercase()
    val cleanRemark = remark.trim()
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val currentNat = _uiState.value.nat ?: repository.fetchNat()
        if (currentNat.macFilter?.isWhitelistMode == true) {
          _uiState.update { it.copy(isSaving = false, nat = currentNat) }
          _snackbarEvents.tryEmit("Router is in Whitelist mode. Switch to Blacklist first.")
          return@launch
        }
        val existingDenied =
          currentNat.macFilter
            ?.macFilterList
            .orEmpty()
            .filter { !it.isWhitelist }
            .filterNot { it.mac.trim().equals(cleanMac, ignoreCase = true) }
        val updatedBlacklist =
          existingDenied +
            MacFilterItemDto(
              hostname = "",
              remark = cleanRemark,
              mac = cleanMac,
              filterMode = "deny",
            )
        val res = repository.saveBlacklistMacs(currentNat, updatedBlacklist)
        val latestNat = runCatching { repository.fetchNat() }.getOrNull() ?: currentNat
        val latestQos = runCatching { repository.fetchQos() }.getOrNull()
        _uiState.update {
          it.copy(
            isSaving = false,
            nat = latestNat,
            devices = latestQos?.onlineList ?: it.devices,
            guestDevices = latestQos?.guestList ?: it.guestDevices,
            macFilter = latestQos?.macFilter ?: latestNat.macFilter ?: it.macFilter,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "Blacklisted ${cleanRemark.ifBlank { cleanMac.uppercase() }}"
          else "Router returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Blacklist failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun addWhitelistMac(mac: String, remark: String) {
    if (_uiState.value.isSaving) return
    val upperMac = mac.trim().uppercase()
    val cleanRemark = remark.trim()
    if (upperMac.isBlank()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val currentNat = _uiState.value.nat ?: repository.fetchNat()
        val existingPass =
          currentNat.macFilter?.macFilterList.orEmpty().filter { it.isWhitelist }
        val alreadyExists = existingPass.any { it.mac.trim().equals(upperMac, ignoreCase = true) }
        val updatedPass =
          if (alreadyExists) {
            existingPass.map { item ->
              if (item.mac.trim().equals(upperMac, ignoreCase = true)) {
                item.copy(remark = cleanRemark.ifBlank { item.remark })
              } else {
                item
              }
            }
          } else {
            existingPass +
              MacFilterItemDto(
                hostname = "",
                remark = cleanRemark,
                mac = upperMac,
                filterMode = "pass",
              )
          }
        val res = repository.saveMacFilter(currentNat, "pass", updatedPass)
        val latestNat = runCatching { repository.fetchNat() }.getOrNull() ?: currentNat
        val latestQos = runCatching { repository.fetchQos() }.getOrNull()
        _uiState.update {
          it.copy(
            isSaving = false,
            nat = latestNat,
            devices = latestQos?.onlineList ?: it.devices,
            guestDevices = latestQos?.guestList ?: it.guestDevices,
            macFilter = latestQos?.macFilter ?: latestNat.macFilter ?: it.macFilter,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "Whitelisted ${cleanRemark.ifBlank { upperMac }}"
          else "Router returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Whitelist failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun removeWhitelistMac(item: MacFilterItemDto) {
    if (_uiState.value.isSaving) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val currentNat = _uiState.value.nat ?: repository.fetchNat()
        val existingPass =
          currentNat.macFilter?.macFilterList.orEmpty().filter { it.isWhitelist }
        val remainingPass =
          existingPass.filterNot { it.mac.trim().equals(item.mac.trim(), ignoreCase = true) }
        if (remainingPass.isEmpty()) {
          _uiState.update { it.copy(isSaving = false, nat = currentNat) }
          _snackbarEvents.tryEmit("Cannot remove the last device from Whitelist. Switch to Blacklist first.")
          return@launch
        }
        val res = repository.saveMacFilter(currentNat, "pass", remainingPass)
        val latestNat = runCatching { repository.fetchNat() }.getOrNull() ?: currentNat
        val latestQos = runCatching { repository.fetchQos() }.getOrNull()
        _uiState.update {
          it.copy(
            isSaving = false,
            nat = latestNat,
            devices = latestQos?.onlineList ?: it.devices,
            guestDevices = latestQos?.guestList ?: it.guestDevices,
            macFilter = latestQos?.macFilter ?: latestNat.macFilter ?: it.macFilter,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "Removed ${item.displayName} from Whitelist"
          else "Router returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Remove failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun switchMacFilterMode(targetMode: String) {
    if (_uiState.value.isSaving) return
    val normalizedMode = if (targetMode.equals("pass", ignoreCase = true)) "pass" else "deny"
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val currentNat = _uiState.value.nat ?: repository.fetchNat()
        val allItems = currentNat.macFilter?.macFilterList.orEmpty()
        val targetItems =
          if (normalizedMode == "pass") allItems.filter { it.isWhitelist }
          else allItems.filter { !it.isWhitelist }
        if (normalizedMode == "pass" && targetItems.isEmpty()) {
          _uiState.update { it.copy(isSaving = false, nat = currentNat) }
          _snackbarEvents.tryEmit("Add at least one device to the Whitelist before enabling Whitelist mode.")
          return@launch
        }
        val res = repository.saveMacFilter(currentNat, normalizedMode, targetItems)
        val latestNat = runCatching { repository.fetchNat() }.getOrNull() ?: currentNat
        val latestQos = runCatching { repository.fetchQos() }.getOrNull()
        _uiState.update {
          it.copy(
            isSaving = false,
            nat = latestNat,
            devices = latestQos?.onlineList ?: it.devices,
            guestDevices = latestQos?.guestList ?: it.guestDevices,
            macFilter = latestQos?.macFilter ?: latestNat.macFilter ?: it.macFilter,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) {
            if (normalizedMode == "pass") "Switched to Whitelist mode"
            else "Switched to Blacklist mode"
          } else {
            "Router returned code ${res.errCode}"
          }
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Mode switch failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveWifiBasicAndAdv(
    basic: WifiBasicCfgDto,
    adv: WifiAdvCfgDto,
    updatedPower: WifiPowerDto? = null,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val currentWifi = _uiState.value.wifi ?: repository.fetchWifi()
        val res = repository.saveWifiSettings(currentWifi, basic, adv)
        var powerCode = 0
        if (updatedPower != null) {
          delay(350)
          val powerRes =
            repository.saveWifiHardware(
              currentWifi = currentWifi,
              power = updatedPower,
              beamforming = currentWifi.wifiBeamforming ?: WifiBeamformingDto(),
              wps = currentWifi.wifiWPS ?: WifiWpsDto(),
            )
          powerCode = powerRes.errCode
        }
        delay(900)
        val latest = repository.fetchWifi()
        val latestStatus = repository.fetchStatus()
        _uiState.update {
          it.copy(
            isSaving = false,
            wifi = latest,
            status = latestStatus,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          when {
            res.errCode != 0 -> "Save returned code ${res.errCode}"
            powerCode != 0 -> "Wi-Fi saved, signal power returned code $powerCode"
            updatedPower != null -> "Wi-Fi & signal strength saved"
            else -> "Wi-Fi settings saved"
          }
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Failed to save Wi-Fi: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveGuestWifi(guest: WifiGuestDto) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val currentWifi = _uiState.value.wifi ?: repository.fetchWifi()
        val res = repository.saveGuestWifi(currentWifi, guest)
        val latest = repository.fetchWifi()
        _uiState.update {
          it.copy(isSaving = false, wifi = latest, apiLogs = repository.currentLogs())
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "Guest Wi-Fi updated" else "Save returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Failed to update Guest Wi-Fi: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun toggleLedStatusQuick() {
    if (_uiState.value.isLedToggling) return
    val nextEnabled = !_uiState.value.isLedEnabled
    viewModelScope.launch {
      _uiState.update { it.copy(isLedToggling = true) }
      try {
        val res = repository.toggleLedStatus(nextEnabled, currentWifiTimeEn)
        val fetched = runCatching { repository.fetchPowerSave() }.getOrNull()
        if (fetched?.wifiTime?.wifiTimeEn?.isNotBlank() == true) {
          currentWifiTimeEn = fetched.wifiTime.wifiTimeEn
        }
        _uiState.update {
          it.copy(
            isLedToggling = false,
            isLedEnabled = if (res.errCode == 0) (fetched?.isLedOn ?: nextEnabled) else it.isLedEnabled,
            apiLogs = repository.currentLogs(),
          )
        }
        val msg =
          if (res.errCode == 0) {
            if (nextEnabled) "Router LEDs turned ON" else "Router LEDs turned OFF"
          } else {
            "LED update returned code ${res.errCode}"
          }
        _snackbarEvents.tryEmit(msg)
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isLedToggling = false) }
        _snackbarEvents.tryEmit("LED toggle failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveWifiHardware(power: WifiPowerDto, beamforming: WifiBeamformingDto, wps: WifiWpsDto) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val currentWifi = _uiState.value.wifi ?: repository.fetchWifi()
        val res = repository.saveWifiHardware(currentWifi, power, beamforming, wps)
        delay(900)
        val latest = repository.fetchWifi()
        _uiState.update {
          it.copy(isSaving = false, wifi = latest, apiLogs = repository.currentLogs())
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "Signal, beamforming & WPS saved"
          else "Save returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Save failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun triggerWpsPbc() {
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val res = repository.triggerWpsPbc()
        val latest = repository.fetchWifi()
        _uiState.update {
          it.copy(isSaving = false, wifi = latest, apiLogs = repository.currentLogs())
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "WPS PBC pairing triggered"
          else "WPS PBC returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("WPS PBC failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveWanSettings(basic: WanBasicCfgDto) {
    val activeRelayType =
      (_uiState.value.wan?.wifiRelay?.wifiRelayType
          ?: _uiState.value.status?.wifiRelay?.wifiRelayType)
        ?.trim()
        ?.lowercase()
    val wasRelayMode =
      activeRelayType == "ap" || activeRelayType == "wisp" || activeRelayType == "client+ap"
    if (wasRelayMode) {
      switchToRouterMode(basic)
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val res = repository.saveWanConfig(basic)
        if (res.errCode == 100) {
          runRebootCountdownAndReconnect(seconds = 35, demoMessage = "Demo WAN connection applied")
          return@launch
        }
        val latestWan = repository.fetchWan()
        val latestStatus = repository.fetchStatus()
        _uiState.update {
          it.copy(
            isSaving = false,
            wan = latestWan,
            status = latestStatus,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "WAN connection applied"
          else "Router returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        _uiState.update { it.copy(isSaving = false) }
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Failed to apply WAN config: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun switchToRouterMode(basic: WanBasicCfgDto) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isSaving = true,
          isModeTransitioning = true,
          modeTransitionLabel = "Switching to Router Mode...",
        )
      }
      try {
        val res = repository.saveWanConfig(basic)
        if (res.errCode == 0 || res.errCode == 100) {
          if (!_uiState.value.isDemoMode) {
            preferences.saveGatewayUrl(com.example.data.repository.WanPayloadCodec.DEFAULT_ROUTER_HOST_URL)
            repository.setGatewayUrl(com.example.data.repository.WanPayloadCodec.DEFAULT_ROUTER_HOST_URL)
            _uiState.update {
              it.copy(
                userPrefs =
                  it.userPrefs.copy(
                    gatewayUrl = com.example.data.repository.WanPayloadCodec.DEFAULT_ROUTER_HOST_URL
                  )
              )
            }
            _snackbarEvents.tryEmit(
              "Switching back to Router Mode at ${com.example.data.repository.WanPayloadCodec.DEFAULT_ROUTER_HOST_URL}/"
            )
          }
          runRebootCountdownAndReconnect(
            seconds = 35,
            demoMessage = "Demo Router Mode enabled (http://192.168.0.1/)",
          )
        } else {
          _uiState.update {
            it.copy(
              isSaving = false,
              rebootCountdownSec = null,
              isModeTransitioning = false,
              modeTransitionLabel = null,
            )
          }
          _snackbarEvents.tryEmit("Router Mode rejected by router (errCode ${res.errCode}).")
        }
      } catch (_: SessionExpiredException) {
        _uiState.update {
          it.copy(
            isSaving = false,
            rebootCountdownSec = null,
            isModeTransitioning = false,
            modeTransitionLabel = null,
          )
        }
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isSaving = false,
            rebootCountdownSec = null,
            isModeTransitioning = false,
            modeTransitionLabel = null,
          )
        }
        _snackbarEvents.tryEmit("Failed to switch to Router Mode: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun switchToApMode() {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isSaving = true,
          isModeTransitioning = true,
          modeTransitionLabel = "Switching to AP Mode...",
        )
      }
      try {
        val res = repository.enableApMode()
        if (res.errCode == 100 || res.errCode == 0) {
          if (!_uiState.value.isDemoMode) {
            preferences.saveGatewayUrl(com.example.data.repository.WanPayloadCodec.RELAY_MODE_HOST_URL)
            repository.setGatewayUrl(com.example.data.repository.WanPayloadCodec.RELAY_MODE_HOST_URL)
            _uiState.update {
              it.copy(
                userPrefs =
                  it.userPrefs.copy(
                    gatewayUrl = com.example.data.repository.WanPayloadCodec.RELAY_MODE_HOST_URL
                  )
              )
            }
            _snackbarEvents.tryEmit(
              "AP Mode enabled. Router is restarting at ${com.example.data.repository.WanPayloadCodec.RELAY_MODE_HOST_URL}/"
            )
          }
          runRebootCountdownAndReconnect(
            seconds = 35,
            demoMessage = "Demo AP Mode enabled (http://hikvisionwifi.local/)",
          )
        } else {
          _uiState.update {
            it.copy(
              isSaving = false,
              rebootCountdownSec = null,
              isModeTransitioning = false,
              modeTransitionLabel = null,
            )
          }
          _snackbarEvents.tryEmit("AP Mode rejected by router (errCode ${res.errCode}).")
        }
      } catch (_: SessionExpiredException) {
        _uiState.update {
          it.copy(
            isSaving = false,
            rebootCountdownSec = null,
            isModeTransitioning = false,
            modeTransitionLabel = null,
          )
        }
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isSaving = false,
            rebootCountdownSec = null,
            isModeTransitioning = false,
            modeTransitionLabel = null,
          )
        }
        _snackbarEvents.tryEmit("Failed to switch to AP Mode: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun scanWifiNetworks() {
    if (_uiState.value.isScanningWifi) return
    viewModelScope.launch {
      _uiState.update { it.copy(isScanningWifi = true, wifiScanError = null) }
      try {
        val res = repository.scanWifiNetworks()
        val sorted = res.wifiScan.sortedByDescending { it.signalDbm }
        _uiState.update {
          it.copy(
            isScanningWifi = false,
            wifiScanResults = sorted,
            wifiScanError = null,
            apiLogs = repository.currentLogs(),
          )
        }
      } catch (_: SessionExpiredException) {
        _uiState.update { it.copy(isScanningWifi = false) }
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isScanningWifi = false,
            wifiScanError = e.localizedMessage ?: "Failed to scan nearby Wi-Fi networks",
          )
        }
      }
    }
  }

  fun switchToWispMode(target: WifiScanItemDto, password: String) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isSaving = true,
          isModeTransitioning = true,
          modeTransitionLabel = "Switching to WISP Mode...",
        )
      }
      try {
        val res = repository.enableWispMode(target, password)
        if (res.errCode == 100 || res.errCode == 0) {
          if (!_uiState.value.isDemoMode) {
            preferences.saveGatewayUrl(com.example.data.repository.WanPayloadCodec.RELAY_MODE_HOST_URL)
            repository.setGatewayUrl(com.example.data.repository.WanPayloadCodec.RELAY_MODE_HOST_URL)
            _uiState.update {
              it.copy(
                userPrefs =
                  it.userPrefs.copy(
                    gatewayUrl = com.example.data.repository.WanPayloadCodec.RELAY_MODE_HOST_URL
                  )
              )
            }
            _snackbarEvents.tryEmit(
              "WISP Mode enabled. Router is restarting at ${com.example.data.repository.WanPayloadCodec.RELAY_MODE_HOST_URL}/"
            )
          }
          runRebootCountdownAndReconnect(
            seconds = 35,
            demoMessage = "Demo WISP Mode enabled (${target.wifiScanSSID})",
          )
        } else {
          _uiState.update {
            it.copy(
              isSaving = false,
              rebootCountdownSec = null,
              isModeTransitioning = false,
              modeTransitionLabel = null,
            )
          }
          _snackbarEvents.tryEmit("WISP Mode rejected by router (errCode ${res.errCode}).")
        }
      } catch (_: SessionExpiredException) {
        _uiState.update {
          it.copy(
            isSaving = false,
            rebootCountdownSec = null,
            isModeTransitioning = false,
            modeTransitionLabel = null,
          )
        }
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isSaving = false,
            rebootCountdownSec = null,
            isModeTransitioning = false,
            modeTransitionLabel = null,
          )
        }
        _snackbarEvents.tryEmit("Failed to switch to WISP Mode: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveWanAdvancedSettings(adv: WanAdvCfgDto) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val current = _uiState.value
        val lan = current.wan?.lanCfg ?: LanCfgDto()
        val tz = current.sysTools?.sysTime?.sysTimeZone ?: current.status?.sysTime?.sysTimeZone ?: "51"
        val autoMaint =
          current.sysTools?.softWare?.autoMaintenanceEn?.equals("true", ignoreCase = true) ?: true
        val res = repository.saveWanAdvancedConfig(adv, lan, tz, autoMaint)
        val latestWan = repository.fetchWan()
        val latestStatus = repository.fetchStatus()
        val latestTools = runCatching { repository.fetchSysTools() }.getOrNull() ?: current.sysTools
        _uiState.update {
          it.copy(
            isSaving = false,
            wan = latestWan,
            status = latestStatus,
            sysTools = latestTools,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "WAN parameters saved"
          else "Router returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Failed to save WAN parameters: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun saveLanSettings(lan: LanCfgDto) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val current = _uiState.value
        val wanAdv = current.wan?.wanAdvCfg ?: current.status?.wanAdvCfg ?: WanAdvCfgDto()
        val tz = current.sysTools?.sysTime?.sysTimeZone ?: current.status?.sysTime?.sysTimeZone ?: "51"
        val autoMaint = current.sysTools?.softWare?.autoMaintenanceEn?.equals("true", ignoreCase = true) ?: true
        val res = repository.saveLanConfig(lan, wanAdv, tz, autoMaint)
        val latestWan = repository.fetchWan()
        val latestTools = runCatching { repository.fetchSysTools() }.getOrNull() ?: current.sysTools
        _uiState.update {
          it.copy(
            isSaving = false,
            wan = latestWan,
            sysTools = latestTools,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "LAN & DHCP settings saved"
          else "Router returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Failed to save LAN settings: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun toggleAutoMaintenance(enabled: Boolean) {
    if (_uiState.value.isSaving) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val current = _uiState.value
        val tools = current.sysTools ?: repository.fetchSysTools()
        val wanSnapshot = current.wan ?: repository.fetchWan()
        val wanAdv = wanSnapshot.wanAdvCfg ?: current.status?.wanAdvCfg ?: WanAdvCfgDto()
        val lan = wanSnapshot.lanCfg ?: LanCfgDto()
        val tz = tools.sysTime?.sysTimeZone ?: current.status?.sysTime?.sysTimeZone ?: "51"
        val res = repository.saveAutoMaintenance(enabled, wanAdv, lan, tz)
        val latestTools = runCatching { repository.fetchSysTools() }.getOrNull() ?: tools
        _uiState.update {
          it.copy(
            isSaving = false,
            sysTools = latestTools,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) {
            if (enabled) "Auto Maintenance enabled" else "Auto Maintenance disabled"
          } else {
            "Router returned code ${res.errCode}"
          }
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Failed to update Auto Maintenance: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun addStaticIpBinding(ip: String, mac: String, remark: String) {
    if (_uiState.value.isSaving) return
    val cleanIp = ip.trim()
    val cleanMac = mac.trim().lowercase()
    val cleanRemark = remark.trim()
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val currentNat = _uiState.value.nat ?: repository.fetchNat()
        val updatedList =
          currentNat.staticIPList
            .filterNot {
              it.staticMac.equals(cleanMac, ignoreCase = true) || it.staticIP == cleanIp
            } +
            StaticIpBindingDto(
              staticIP = cleanIp,
              staticMac = cleanMac,
              staticRemark = cleanRemark,
            )
        val res = repository.saveStaticIpBindings(currentNat, updatedList)
        val latestNat = runCatching { repository.fetchNat() }.getOrNull() ?: currentNat
        _uiState.update {
          it.copy(
            isSaving = false,
            nat = latestNat,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "Bound $cleanIp to ${cleanMac.uppercase()}"
          else "Router returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Failed to save IP-MAC binding: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun removeStaticIpBinding(binding: StaticIpBindingDto) {
    if (_uiState.value.isSaving) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val currentNat = _uiState.value.nat ?: repository.fetchNat()
        val updatedList =
          currentNat.staticIPList.filterNot {
            it.staticMac.equals(binding.staticMac, ignoreCase = true) &&
              it.staticIP == binding.staticIP
          }
        val res = repository.saveStaticIpBindings(currentNat, updatedList)
        val latestNat = runCatching { repository.fetchNat() }.getOrNull() ?: currentNat
        _uiState.update {
          it.copy(
            isSaving = false,
            nat = latestNat,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (res.errCode == 0) "Removed binding for ${binding.staticIP}"
          else "Router returned code ${res.errCode}"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Failed to remove binding: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun changeAdminPassword(oldPwd: String, newPwd: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val current = _uiState.value
        val wanAdv = current.wan?.wanAdvCfg ?: current.status?.wanAdvCfg ?: WanAdvCfgDto()
        val lan = current.wan?.lanCfg ?: LanCfgDto()
        val tz = current.sysTools?.sysTime?.sysTimeZone ?: current.status?.sysTime?.sysTimeZone ?: "51"
        val autoMaint = current.sysTools?.softWare?.autoMaintenanceEn?.equals("true", ignoreCase = true) ?: true
        val res = repository.changeAdminPassword(oldPwd, newPwd, wanAdv, lan, tz, autoMaint)
        _uiState.update { it.copy(isSaving = false, apiLogs = repository.currentLogs()) }
        when (res.errCode) {
          0 -> {
            activeSessionPassword = newPwd
            preferences.savePassword(newPwd)
            _snackbarEvents.tryEmit("Admin password updated & saved for auto-login")
          }
          1 -> _snackbarEvents.tryEmit("Current admin password is incorrect")
          else -> _snackbarEvents.tryEmit("Password update returned code ${res.errCode}")
        }
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false) }
        _snackbarEvents.tryEmit("Error: ${e.localizedMessage ?: "Failed"}")
      }
    }
  }

  fun rebootRouter() {
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val res = repository.rebootRouter()
        if (res.errCode == 100 || res.errCode == 0) {
          runRebootCountdownAndReconnect(seconds = 35, demoMessage = "Demo router reboot finished")
        } else {
          _uiState.update { it.copy(isSaving = false, rebootCountdownSec = null) }
          _snackbarEvents.tryEmit("Reboot rejected by router (errCode ${res.errCode}).")
        }
      } catch (_: SessionExpiredException) {
        _uiState.update { it.copy(isSaving = false, rebootCountdownSec = null) }
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false, rebootCountdownSec = null) }
        _snackbarEvents.tryEmit("Reboot command error: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  private suspend fun runRebootCountdownAndReconnect(
    seconds: Int,
    demoMessage: String,
  ) {
    pollingJob?.cancel()
    _uiState.update {
      it.copy(
        isSaving = false,
        isRestoringConfig = false,
        rebootCountdownSec = seconds,
      )
    }
    for (sec in seconds downTo 1) {
      delay(1000L)
      _uiState.update { it.copy(rebootCountdownSec = sec - 1) }
    }
    _uiState.update {
      it.copy(
        rebootCountdownSec = null,
        isModeTransitioning = false,
        modeTransitionLabel = null,
      )
    }
    if (!_uiState.value.isDemoMode) {
      attemptSilentReauthOrAskPassword()
    } else {
      refreshAllData()
      _snackbarEvents.tryEmit(demoMessage)
    }
  }

  fun checkFirmwareAndSystem() {
    if (_uiState.value.isCheckingFirmware) return
    viewModelScope.launch {
      _uiState.update { it.copy(isCheckingFirmware = true) }
      try {
        val status = repository.fetchStatus(checkNewFirmware = true)
        val tools = repository.fetchSysTools()
        val hasUpdate =
          tools.hasNewSoftVersion?.hasNewSoftVersion.equals("true", ignoreCase = true) ||
            status.hasNewSoftVersion?.hasNewSoftVersion.equals("true", ignoreCase = true)
        val version =
          tools.softWare?.softVersion?.ifBlank { status.systemInfo?.softVersion.orEmpty() }
            ?: status.systemInfo?.softVersion.orEmpty()
        _uiState.update {
          it.copy(
            isCheckingFirmware = false,
            status = status,
            sysTools = tools,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(
          if (hasUpdate) "New firmware update is available on router"
          else "Firmware is up to date ($version)"
        )
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isCheckingFirmware = false) }
        _snackbarEvents.tryEmit("System check failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  private fun startPolling() {
    pollingJob?.cancel()
    pollingJob =
      viewModelScope.launch {
        var tick = 0
        while (isActive && _uiState.value.isAuthenticated) {
          val intervalMs = (_uiState.value.userPrefs.pollingIntervalSec.coerceIn(2, 15)) * 1000L
          delay(intervalMs)
          tick++
          if (_uiState.value.isExportingConfig || _uiState.value.isRestoringConfig) {
            continue
          }
          try {
            val status = repository.fetchStatus()
            recordStatusSample(status)
            _uiState.update {
              it.copy(status = status, apiLogs = repository.currentLogs())
            }
            if (tick % 4 == 0) {
              val alive = repository.makeAlive()
              if (!alive && !_uiState.value.isDemoMode) {
                handleSessionExpired()
                break
              }
              val qos = repository.fetchQos()
              _uiState.update {
                it.copy(
                  devices = qos.onlineList,
                  guestDevices = qos.guestList,
                  macFilter = qos.macFilter,
                )
              }
              processSeenAndAlerts(qos)
            }
          } catch (_: SessionExpiredException) {
            handleSessionExpired()
            break
          } catch (_: Exception) {
            // Keep polling gracefully on transient LAN packet drops
          }
        }
      }
  }

  private suspend fun processSeenAndAlerts(qos: QosResponse) {
    preferences.mergeSeenDevices(
      onlineList = qos.onlineList,
      filterList = qos.macFilter?.macFilterList.orEmpty(),
      guestList = qos.guestList,
    )
  }

  private fun recordStatusSample(status: StatusResponse) {
    val stats = status.statistics ?: return
    val down = stats.statusDownSpeed.toFloatOrNull() ?: 0f
    val up = stats.statusUpSpeed.toFloatOrNull() ?: 0f
    val sample = SpeedSample(System.currentTimeMillis(), down, up)
    _uiState.update { state ->
      val nextHistory = (state.speedHistory + sample).takeLast(24)
      state.copy(
        speedHistory = nextHistory,
        peakDownKbps = maxOf(state.peakDownKbps, down),
        peakUpKbps = maxOf(state.peakUpKbps, up),
      )
    }
  }

  private fun handleSessionExpired() {
    pollingJob?.cancel()
    if (reauthJob?.isActive == true) return
    reauthJob =
      viewModelScope.launch {
        attemptSilentReauthOrAskPassword()
      }
  }

  private suspend fun attemptSilentReauthOrAskPassword() {
    val now = System.currentTimeMillis()
    val saved = activeSessionPassword ?: preferences.getDecryptedPassword()
    val gw = _uiState.value.userPrefs.gatewayUrl
    if (!saved.isNullOrEmpty() && now - lastSilentReauthAtMs > 5_000L) {
      val fallbackResult =
        RouterSessionHolder.sessionMutex.withLock {
          repository.loginWithFallback(gw, saved)
        }
      val resolvedUrl = fallbackResult.resolvedUrl
      if (fallbackResult.authResult !is AuthResult.Unreachable && fallbackResult.usedFallback) {
        preferences.saveGatewayUrl(resolvedUrl)
        _uiState.update { it.copy(userPrefs = it.userPrefs.copy(gatewayUrl = resolvedUrl)) }
        _snackbarEvents.tryEmit("Router found at $resolvedUrl")
      }
      when (val res = fallbackResult.authResult) {
        is AuthResult.Success -> {
          lastSilentReauthAtMs = System.currentTimeMillis()
          activeSessionPassword = saved
          _uiState.update { it.copy(isAuthenticated = true, isSaving = false) }
          refreshAllData()
          startPolling()
          return
        }
        is AuthResult.WrongPassword -> {
          preferences.clearSavedPassword()
          activeSessionPassword = null
          _uiState.update {
            RouterUiState(
              userPrefs = it.userPrefs.copy(hasSavedPassword = false),
              requiresPasswordSetup = true,
              seenDevices = it.seenDevices,
              loginError = "Router password changed. Please enter the new admin password.",
            )
          }
          return
        }
        is AuthResult.LockedOut -> {
          _uiState.update {
            RouterUiState(
              userPrefs = it.userPrefs,
              requiresPasswordSetup = true,
              seenDevices = it.seenDevices,
              loginError = res.message,
              loginDisabled = true,
            )
          }
          return
        }
        is AuthResult.Unreachable -> {
          _uiState.update {
            RouterUiState(
              userPrefs = it.userPrefs,
              seenDevices = it.seenDevices,
              unreachableError = "Router unreachable at $gw or alternate address. Tap Retry once connected.",
            )
          }
          return
        }
      }
    }

    _uiState.update {
      RouterUiState(
        userPrefs = it.userPrefs,
        requiresPasswordSetup = true,
        seenDevices = it.seenDevices,
        loginError = "Enter admin password to connect.",
      )
    }
  }

  fun exportConfigToUri(uri: Uri) {
    if (_uiState.value.isExportingConfig) return
    viewModelScope.launch {
      _uiState.update { it.copy(isExportingConfig = true) }
      try {
        val current = _uiState.value
        val outBytes: ByteArray
        val successMsg: String
        if (!current.isDemoMode) {
          // Download 100% firmware-native RouterCfm.cfg directly from the Hikvision DS-3WR12C
          outBytes = repository.downloadRouterCfg()
          val kb = String.format(java.util.Locale.US, "%.1f KB", outBytes.size / 1024.0)
          successMsg = "Native router backup saved ($kb)"
        } else {
          val backup =
            RouterConfigBackupCodec.buildBackup(
              appVersion = BuildConfig.VERSION_NAME,
              gatewayUrl = current.userPrefs.gatewayUrl.ifBlank { repository.getGatewayUrl() },
              status = current.status,
              wifi = current.wifi,
              wan = current.wan,
              nat = current.nat,
              sysTools = current.sysTools,
              powerSave = null,
              deviceIcons = current.deviceIcons,
            )
          outBytes = RouterConfigBackupCodec.encode(backup).toByteArray(Charsets.UTF_8)
          successMsg = "Demo backup exported as .cfg"
        }

        withContext(Dispatchers.IO) {
          appContext.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(outBytes)
            out.flush()
          } ?: throw IllegalStateException("Could not open selected destination file.")
        }

        _uiState.update {
          it.copy(
            isExportingConfig = false,
            apiLogs = repository.currentLogs(),
          )
        }
        _snackbarEvents.tryEmit(successMsg)
      } catch (_: SessionExpiredException) {
        runCatching { android.provider.DocumentsContract.deleteDocument(appContext.contentResolver, uri) }
        _uiState.update { it.copy(isExportingConfig = false, apiLogs = repository.currentLogs()) }
        handleSessionExpired()
      } catch (_: java.io.InterruptedIOException) {
        runCatching { android.provider.DocumentsContract.deleteDocument(appContext.contentResolver, uri) }
        _uiState.update { it.copy(isExportingConfig = false, apiLogs = repository.currentLogs()) }
        _snackbarEvents.tryEmit(
          "Export failed: Router timed out serving RouterCfm.cfg. Please try again."
        )
      } catch (e: Exception) {
        runCatching { android.provider.DocumentsContract.deleteDocument(appContext.contentResolver, uri) }
        _uiState.update { it.copy(isExportingConfig = false, apiLogs = repository.currentLogs()) }
        _snackbarEvents.tryEmit("Export failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun prepareRestoreFromUri(uri: Uri) {
    if (_uiState.value.isRestoringConfig) return
    viewModelScope.launch {
      try {
        val displayName =
          withContext(Dispatchers.IO) {
            resolveDocumentDisplayName(uri) ?: "RouterCfm.cfg"
          }
        val fileBytes =
          withContext(Dispatchers.IO) {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
              val buffer = java.io.ByteArrayOutputStream()
              val chunk = ByteArray(8 * 1024)
              var total = 0
              while (true) {
                val read = stream.read(chunk)
                if (read <= 0) break
                total += read
                if (total > RouterConfigBackupCodec.MAX_NATIVE_CFG_BYTES) {
                  throw IllegalArgumentException("The selected .cfg file is too large (max 4 MB).")
                }
                buffer.write(chunk, 0, read)
              }
              buffer.toByteArray()
            } ?: throw IllegalStateException("Could not read selected .cfg file.")
          }

        if (fileBytes.isEmpty()) {
          _snackbarEvents.tryEmit("The selected .cfg file is empty.")
          return@launch
        }
        if (RouterConfigBackupCodec.looksLikeHtml(fileBytes)) {
          _snackbarEvents.tryEmit("Selected file is HTML, not a valid router .cfg backup.")
          return@launch
        }

        // Support legacy HikRouter JSON .cfg snapshots if picked
        val headTrimmed = fileBytes.copyOfRange(0, minOf(fileBytes.size, 64)).toString(Charsets.UTF_8).trimStart()
        if (headTrimmed.startsWith("{")) {
          val decoded = RouterConfigBackupCodec.decode(fileBytes.toString(Charsets.UTF_8))
          if (decoded.isSuccess) {
            val parsed = decoded.getOrThrow()
            val localhostMac = _uiState.value.nat?.localhost?.localhostMAC.orEmpty()
            val summary = RouterConfigBackupCodec.summarize(parsed, localhostMac)
            _uiState.update {
              it.copy(
                pendingRestoreBackup = parsed,
                pendingRestoreSummary = summary,
                pendingNativeRestore = null,
              )
            }
            return@launch
          }
        }

        // Otherwise treat as native Hikvision DS-3WR12C RouterCfm.cfg backup
        _uiState.update {
          it.copy(
            pendingNativeRestore = PendingNativeCfgRestore(fileName = displayName, bytes = fileBytes),
            pendingRestoreBackup = null,
            pendingRestoreSummary = null,
          )
        }
      } catch (e: Exception) {
        _snackbarEvents.tryEmit("Could not open backup: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  fun dismissNativeRestore() {
    _uiState.update { it.copy(pendingNativeRestore = null) }
  }

  fun confirmNativeRestore() {
    val pending = _uiState.value.pendingNativeRestore ?: return
    if (_uiState.value.isRestoringConfig) return
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isRestoringConfig = true,
          pendingNativeRestore = null,
        )
      }
      try {
        val res = repository.uploadRouterCfg(pending.bytes, pending.fileName)
        _uiState.update { it.copy(apiLogs = repository.currentLogs()) }
        if (res.errCode == 100 || res.errCode == 0) {
          runRebootCountdownAndReconnect(
            seconds = 40,
            demoMessage = "Demo config restore complete (${pending.fileName})",
          )
        } else {
          _uiState.update { it.copy(isRestoringConfig = false) }
          _snackbarEvents.tryEmit("Router rejected backup (errCode ${res.errCode}).")
        }
      } catch (_: SessionExpiredException) {
        _uiState.update { it.copy(isRestoringConfig = false) }
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isRestoringConfig = false) }
        _snackbarEvents.tryEmit("Restore upload failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }

  private fun resolveDocumentDisplayName(uri: Uri): String? {
    return runCatching {
      appContext.contentResolver.query(
        uri,
        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null,
      )?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) cursor.getString(idx) else null
        } else {
          null
        }
      }
    }.getOrNull()
  }

  fun dismissRestorePreview() {
    _uiState.update {
      it.copy(
        pendingRestoreBackup = null,
        pendingRestoreSummary = null,
      )
    }
  }

  fun confirmRestoreBackup() {
    val backup = _uiState.value.pendingRestoreBackup ?: return
    if (_uiState.value.isRestoringConfig) return
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isRestoringConfig = true,
          pendingRestoreBackup = null,
          pendingRestoreSummary = null,
        )
      }
      var restoredCount = 0
      val failedSections = mutableListOf<String>()
      try {
        val current = _uiState.value
        val currentWifi = runCatching { repository.fetchWifi() }.getOrNull() ?: current.wifi
        val currentWan = runCatching { repository.fetchWan() }.getOrNull() ?: current.wan
        val currentNat = runCatching { repository.fetchNat() }.getOrNull() ?: current.nat
        val currentTools = runCatching { repository.fetchSysTools() }.getOrNull() ?: current.sysTools

        backup.wifi?.let { wifiSection ->
          runCatching { repository.restoreWifiFull(currentWifi, wifiSection) }
            .onSuccess { restoredCount++ }
            .onFailure {
              if (it is SessionExpiredException) throw it
              failedSections.add("Wi-Fi")
            }
        }

        if (backup.lan != null || backup.system?.sysTimeZone != null || backup.system?.autoMaintenanceEn != null) {
          val lanToApply = backup.lan ?: currentWan?.lanCfg ?: LanCfgDto()
          val wanAdvToKeep = backup.wan?.adv ?: currentWan?.wanAdvCfg ?: WanAdvCfgDto()
          val tzToApply =
            backup.system?.sysTimeZone
              ?: currentTools?.sysTime?.sysTimeZone
              ?: current.status?.sysTime?.sysTimeZone
              ?: "51"
          val autoMaintToApply =
            backup.system?.autoMaintenanceEn
              ?: currentTools?.softWare?.autoMaintenanceEn?.equals("true", ignoreCase = true)
              ?: true
          runCatching { repository.saveLanConfig(lanToApply, wanAdvToKeep, tzToApply, autoMaintToApply) }
            .onSuccess { restoredCount++ }
            .onFailure {
              if (it is SessionExpiredException) throw it
              failedSections.add("LAN/System")
            }
        }

        backup.nat?.let { natSection ->
          runCatching { repository.restoreNatConfig(currentNat, natSection) }
            .onSuccess { restoredCount++ }
            .onFailure {
              if (it is SessionExpiredException) throw it
              failedSections.add("NAT/MAC Filter")
            }
        }

        backup.system?.ledEnabled?.let { ledOn ->
          runCatching { repository.toggleLedStatus(ledOn, backup.system.wifiTimeEn ?: "false") }
            .onSuccess { restoredCount++ }
            .onFailure {
              if (it is SessionExpiredException) throw it
              failedSections.add("LED")
            }
        }

        backup.wan?.let { wanSection ->
          val basic = wanSection.basic ?: currentWan?.wanBasicCfg
          val adv = wanSection.adv ?: currentWan?.wanAdvCfg ?: WanAdvCfgDto()
          val lan = currentWan?.lanCfg ?: LanCfgDto()
          val tz = currentTools?.sysTime?.sysTimeZone ?: "51"
          val autoMaint =
            currentTools?.softWare?.autoMaintenanceEn?.equals("true", ignoreCase = true) ?: true
          if (basic != null) {
            runCatching { repository.saveWanConfig(basic) }
              .onSuccess { restoredCount++ }
              .onFailure {
                if (it is SessionExpiredException) throw it
                failedSections.add("WAN")
              }
          }
          if (wanSection.adv != null) {
            runCatching { repository.saveWanAdvancedConfig(adv, lan, tz, autoMaint) }
              .onSuccess { restoredCount++ }
              .onFailure {
                if (it is SessionExpiredException) throw it
                failedSections.add("WAN Parameters")
              }
          }
        }

        if (backup.deviceIcons.isNotEmpty()) {
          val decodedIcons = RouterConfigBackupCodec.decodeDeviceIcons(backup.deviceIcons)
          preferences.replaceDeviceIcons(decodedIcons)
          restoredCount++
        }

        refreshAllData()
        _uiState.update { it.copy(isRestoringConfig = false, apiLogs = repository.currentLogs()) }
        val message =
          if (failedSections.isEmpty()) {
            "Restored $restoredCount sections from .cfg backup"
          } else {
            "Restored $restoredCount sections (${failedSections.joinToString()} failed)"
          }
        _snackbarEvents.tryEmit(message)
      } catch (_: SessionExpiredException) {
        _uiState.update { it.copy(isRestoringConfig = false) }
        handleSessionExpired()
      } catch (e: Exception) {
        _uiState.update { it.copy(isRestoringConfig = false) }
        _snackbarEvents.tryEmit("Restore failed: ${e.localizedMessage ?: "Error"}")
      }
    }
  }
}

class RouterViewModelFactory(private val appContext: Context) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    val context = appContext.applicationContext
    val preferences = RouterSessionHolder.preferences(context)
    return RouterViewModel(context, RouterSessionHolder.repository, preferences) as T
  }
}
