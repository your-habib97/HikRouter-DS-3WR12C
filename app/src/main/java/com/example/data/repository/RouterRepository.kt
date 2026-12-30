package com.example.data.repository

import com.example.data.model.ApiLogEntry
import com.example.data.model.LanCfgDto
import com.example.data.model.MacFilterDto
import com.example.data.model.NatResponse
import com.example.data.model.OnlineDeviceDto
import com.example.data.model.PowerSaveResponse
import com.example.data.model.QosResponse
import com.example.data.model.RouterActionResponse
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
import com.example.data.model.WifiRelayScanResponse
import com.example.data.model.WifiResponse
import com.example.data.model.WifiScanItemDto
import com.example.data.model.WifiWpsDto
import com.example.data.network.AuthResult
import com.example.data.network.RouterApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RouterRepository(private val apiClient: RouterApiClient) {

  private val demoProvider = DemoSnapshotProvider()

  private val _isDemoMode = MutableStateFlow(false)
  val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

  val apiLogs: StateFlow<List<ApiLogEntry>> = apiClient.apiLogs

  fun setGatewayUrl(url: String) {
    apiClient.baseUrl = url.trim().trimEnd('/')
  }

  fun getGatewayUrl(): String = apiClient.baseUrl

  fun currentLogs(): List<ApiLogEntry> {
    return if (_isDemoMode.value) demoProvider.logs() else apiClient.apiLogs.value
  }

  data class LoginWithFallbackResult(
    val resolvedUrl: String,
    val authResult: AuthResult,
    val usedFallback: Boolean,
  )

  suspend fun login(gatewayUrl: String, plainPassword: String): AuthResult {
    _isDemoMode.value = false
    setGatewayUrl(gatewayUrl)
    return apiClient.login(plainPassword)
  }

  suspend fun loginWithFallback(
    primaryUrl: String,
    plainPassword: String,
    onAttempt: ((candidateUrl: String, isFallback: Boolean) -> Unit)? = null,
  ): LoginWithFallbackResult {
    val candidates = WanPayloadCodec.buildGatewayCandidates(primaryUrl)
    var primaryFailure: LoginWithFallbackResult? = null
    for ((index, candidate) in candidates.withIndex()) {
      val isFallback = index > 0
      onAttempt?.invoke(candidate, isFallback)
      val result = login(candidate, plainPassword)
      if (result !is AuthResult.Unreachable) {
        return LoginWithFallbackResult(
          resolvedUrl = candidate,
          authResult = result,
          usedFallback = isFallback,
        )
      }
      if (primaryFailure == null) {
        primaryFailure = LoginWithFallbackResult(candidate, result, usedFallback = false)
      }
    }
    // Restore original gateway URL if none of the candidates responded.
    val normalizedPrimary = candidates.first()
    setGatewayUrl(normalizedPrimary)
    return primaryFailure
      ?: LoginWithFallbackResult(
        resolvedUrl = normalizedPrimary,
        authResult = AuthResult.Unreachable("Router unreachable"),
        usedFallback = false,
      )
  }

  suspend fun logout() {
    _isDemoMode.value = false
    apiClient.clearSession()
  }

  suspend fun makeAlive(): Boolean {
    return if (_isDemoMode.value) true else apiClient.makeAlive()
  }

  suspend fun fetchStatus(checkNewFirmware: Boolean = false): StatusResponse {
    return if (_isDemoMode.value) demoProvider.getStatus() else apiClient.getStatus(checkNewFirmware)
  }

  suspend fun fetchQos(): QosResponse {
    return if (_isDemoMode.value) demoProvider.getQos() else apiClient.getQos()
  }

  suspend fun fetchWifi(): WifiResponse {
    return if (_isDemoMode.value) demoProvider.getWifi() else apiClient.getWifi()
  }

  suspend fun fetchWan(): WanResponse {
    return if (_isDemoMode.value) demoProvider.getWan() else apiClient.getWan()
  }

  suspend fun fetchSysTools(): SysToolsResponse {
    return if (_isDemoMode.value) demoProvider.getSysTools() else apiClient.getSysTools()
  }

  suspend fun fetchPowerSave(): PowerSaveResponse {
    return if (_isDemoMode.value) demoProvider.getPowerSave() else apiClient.getPowerSave()
  }

  suspend fun fetchNat(): NatResponse {
    return if (_isDemoMode.value) demoProvider.getNat() else apiClient.getNat()
  }

  suspend fun updateDeviceQos(
    currentDevices: List<OnlineDeviceDto>,
    currentMacFilter: MacFilterDto?,
    mac: String,
    remark: String,
    downLimitKbps: String,
    upLimitKbps: String,
    allowAccess: Boolean,
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.updateDeviceQos(mac, remark, downLimitKbps, upLimitKbps, allowAccess)
      return RouterActionResponse(errCode = 0)
    }
    val params =
      OnlineQosPayloadCodec.buildSetQosFormParams(
        currentDevices = currentDevices,
        currentMacFilter = currentMacFilter,
        targetMac = mac,
        targetRemark = remark,
        targetDownLimitKbps = downLimitKbps,
        targetUpLimitKbps = upLimitKbps,
        targetAllowAccess = allowAccess,
      )
    return apiClient.postForm("/goform/setQos", params)
  }

  suspend fun unblockBlacklistedMac(
    currentDevices: List<OnlineDeviceDto>,
    currentMacFilter: MacFilterDto?,
    mac: String,
  ): RouterActionResponse {
    return updateDeviceQos(
      currentDevices = currentDevices,
      currentMacFilter = currentMacFilter,
      mac = mac,
      remark = "",
      downLimitKbps = "38528.00",
      upLimitKbps = "38528.00",
      allowAccess = true,
    )
  }

  suspend fun saveWifiSettings(
    currentWifi: WifiResponse?,
    basic: WifiBasicCfgDto,
    adv: WifiAdvCfgDto,
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.updateWifiBasic(basic, adv)
      return RouterActionResponse(errCode = 0)
    }
    val params =
      WifiPayloadCodec.buildSetWifiFormParams(
        basic = basic,
        guest = currentWifi?.wifiGuest ?: WifiGuestDto(),
        power = currentWifi?.wifiPower ?: WifiPowerDto(),
        adv = adv,
        beamforming = currentWifi?.wifiBeamforming ?: WifiBeamformingDto(),
        wps = currentWifi?.wifiWPS ?: WifiWpsDto(),
      )
    return apiClient.postForm("/goform/setWifi", params)
  }

  suspend fun saveGuestWifi(
    currentWifi: WifiResponse?,
    guest: WifiGuestDto,
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.updateWifiGuest(guest)
      return RouterActionResponse(errCode = 0)
    }
    val params =
      WifiPayloadCodec.buildSetWifiFormParams(
        basic = currentWifi?.wifiBasicCfg ?: WifiBasicCfgDto(),
        guest = guest,
        power = currentWifi?.wifiPower ?: WifiPowerDto(),
        adv = currentWifi?.wifiAdvCfg ?: WifiAdvCfgDto(),
        beamforming = currentWifi?.wifiBeamforming ?: WifiBeamformingDto(),
        wps = currentWifi?.wifiWPS ?: WifiWpsDto(),
      )
    return apiClient.postForm("/goform/setWifi", params)
  }

  suspend fun toggleLedStatus(enable: Boolean, wifiTimeEn: String = "false"): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.setLedEnabled(enable)
      return RouterActionResponse(errCode = 0)
    }
    val params =
      linkedMapOf(
        "module1" to "LEDControl",
        "LEDStatus" to if (enable) "0" else "1",
        "module2" to "wifiTime",
        "wifiTimeEn" to wifiTimeEn.ifBlank { "false" },
      )
    return apiClient.postForm("/goform/setPowerSave", params)
  }

  suspend fun saveWifiHardware(
    currentWifi: WifiResponse?,
    power: WifiPowerDto,
    beamforming: WifiBeamformingDto,
    wps: WifiWpsDto,
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.updateWifiHardware(power, beamforming, wps)
      return RouterActionResponse(errCode = 0)
    }
    val params =
      WifiPayloadCodec.buildSetWifiFormParams(
        basic = currentWifi?.wifiBasicCfg ?: WifiBasicCfgDto(),
        guest = currentWifi?.wifiGuest ?: WifiGuestDto(),
        power = power,
        adv = currentWifi?.wifiAdvCfg ?: WifiAdvCfgDto(),
        beamforming = beamforming,
        wps = wps,
      )
    return apiClient.postForm("/goform/setWifi", params)
  }

  suspend fun restoreWifiFull(
    currentWifi: WifiResponse?,
    backupWifi: WifiBackupSection,
  ): RouterActionResponse {
    val basic = backupWifi.basic ?: currentWifi?.wifiBasicCfg ?: WifiBasicCfgDto()
    val guest = backupWifi.guest ?: currentWifi?.wifiGuest ?: WifiGuestDto()
    val power = backupWifi.power ?: currentWifi?.wifiPower ?: WifiPowerDto()
    val adv = backupWifi.adv ?: currentWifi?.wifiAdvCfg ?: WifiAdvCfgDto()
    val beamforming = backupWifi.beamforming ?: currentWifi?.wifiBeamforming ?: WifiBeamformingDto()
    val wps = backupWifi.wps ?: currentWifi?.wifiWPS ?: WifiWpsDto()
    if (_isDemoMode.value) {
      demoProvider.updateWifiBasic(basic, adv)
      demoProvider.updateWifiGuest(guest)
      demoProvider.updateWifiHardware(power, beamforming, wps)
      return RouterActionResponse(errCode = 0)
    }
    val params =
      WifiPayloadCodec.buildSetWifiFormParams(
        basic = basic,
        guest = guest,
        power = power,
        adv = adv,
        beamforming = beamforming,
        wps = wps,
      )
    return apiClient.postForm("/goform/setWifi", params)
  }

  suspend fun triggerWpsPbc(): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.recordDemoLog("POST", "/goform/setWifiWps", "action=pbc")
      return RouterActionResponse(errCode = 0)
    }
    return apiClient.postForm(
      "/goform/setWifiWps",
      mapOf("action" to "pbc"),
    )
  }

  suspend fun saveWanConfig(
    basic: WanBasicCfgDto,
    adv: WanAdvCfgDto? = null,
    lan: LanCfgDto = LanCfgDto(),
    sysTimeZone: String = "51",
    autoMaintenanceEn: Boolean = true,
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.updateWan(basic, adv ?: demoProvider.getWan().wanAdvCfg ?: WanAdvCfgDto())
      return RouterActionResponse(errCode = 0)
    }
    val params = WanPayloadCodec.buildSetWifiRelayFormParams(basic)
    return apiClient.postForm(WanPayloadCodec.SET_WIFI_RELAY_ENDPOINT, params)
  }

  suspend fun enableApMode(): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.enableApMode()
      return RouterActionResponse(errCode = 100)
    }
    val params = WanPayloadCodec.buildApModeFormParams()
    return apiClient.postForm(WanPayloadCodec.SET_WIFI_RELAY_ENDPOINT, params)
  }

  suspend fun scanWifiNetworks(): WifiRelayScanResponse {
    return if (_isDemoMode.value) demoProvider.getWifiScan() else apiClient.getWifiScan()
  }

  suspend fun enableWispMode(target: WifiScanItemDto, password: String): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.enableWispMode(target)
      return RouterActionResponse(errCode = 100)
    }
    val params = WanPayloadCodec.buildWispModeFormParams(target, password)
    return apiClient.postForm(WanPayloadCodec.SET_WAN_ENDPOINT, params)
  }

  suspend fun saveWanAdvancedConfig(
    adv: WanAdvCfgDto,
    lan: LanCfgDto,
    sysTimeZone: String = "51",
    autoMaintenanceEn: Boolean = true,
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      val currentBasic = demoProvider.getWan().wanBasicCfg ?: WanBasicCfgDto()
      demoProvider.updateWan(currentBasic, adv)
      return RouterActionResponse(errCode = 0)
    }
    val params =
      SysToolsPayloadCodec.buildSetSysToolsFormParams(
        wanAdv = adv,
        lan = lan,
        sysTimeZone = sysTimeZone,
        autoMaintenanceEn = autoMaintenanceEn,
      )
    return apiClient.postForm("/goform/setSysTools", params)
  }

  suspend fun saveLanConfig(
    lan: LanCfgDto,
    wanAdv: WanAdvCfgDto = WanAdvCfgDto(),
    sysTimeZone: String = "51",
    autoMaintenanceEn: Boolean = true,
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.updateLan(lan)
      return RouterActionResponse(errCode = 0)
    }
    val params =
      SysToolsPayloadCodec.buildSetSysToolsFormParams(
        wanAdv = wanAdv,
        lan = lan,
        sysTimeZone = sysTimeZone,
        autoMaintenanceEn = autoMaintenanceEn,
      )
    return apiClient.postForm("/goform/setSysTools", params)
  }

  suspend fun saveAutoMaintenance(
    enabled: Boolean,
    wanAdv: WanAdvCfgDto,
    lan: LanCfgDto,
    sysTimeZone: String,
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.updateAutoMaintenance(enabled)
      return RouterActionResponse(errCode = 0)
    }
    val params =
      SysToolsPayloadCodec.buildSetSysToolsFormParams(
        wanAdv = wanAdv,
        lan = lan,
        sysTimeZone = sysTimeZone,
        autoMaintenanceEn = enabled,
      )
    return apiClient.postForm("/goform/setSysTools", params)
  }

  suspend fun changeAdminPassword(
    oldPwd: String,
    newPwd: String,
    wanAdv: WanAdvCfgDto = WanAdvCfgDto(),
    lan: LanCfgDto = LanCfgDto(),
    sysTimeZone: String = "51",
    autoMaintenanceEn: Boolean = true,
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.recordDemoLog("POST", "/goform/setSysTools", "module1=loginAuth&sysPwd=***")
      return RouterActionResponse(errCode = 0)
    }
    val params =
      SysToolsPayloadCodec.buildSetSysToolsFormParams(
        oldPwdEncoded = com.example.data.crypto.RouterAuthCrypto.base64Utf8(oldPwd),
        newPwdEncoded = com.example.data.crypto.RouterAuthCrypto.base64Utf8(newPwd),
        wanAdv = wanAdv,
        lan = lan,
        sysTimeZone = sysTimeZone,
        autoMaintenanceEn = autoMaintenanceEn,
      )
    return apiClient.postForm("/goform/setSysTools", params)
  }

  suspend fun saveStaticIpBindings(
    currentNat: NatResponse?,
    bindings: List<StaticIpBindingDto>,
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.updateStaticIpList(bindings)
      return RouterActionResponse(errCode = 0)
    }
    val params = NatPayloadCodec.buildSetNatFormParams(currentNat, updatedStaticList = bindings)
    return apiClient.postForm("/goform/setNAT", params)
  }

  suspend fun saveMacFilter(
    currentNat: NatResponse?,
    filterMode: String,
    items: List<com.example.data.model.MacFilterItemDto>,
  ): RouterActionResponse {
    val normalizedMode = if (filterMode.equals("pass", ignoreCase = true)) "pass" else "deny"
    if (_isDemoMode.value) {
      demoProvider.updateMacFilterFromNat(normalizedMode, items)
      return RouterActionResponse(errCode = 0)
    }
    val params =
      NatPayloadCodec.buildSetNatFormParams(
        currentNat = currentNat,
        overrideFilterMode = normalizedMode,
        updatedFilterItems = items,
      )
    return apiClient.postForm("/goform/setNAT", params)
  }

  suspend fun saveBlacklistMacs(
    currentNat: NatResponse?,
    blacklistItems: List<com.example.data.model.MacFilterItemDto>,
  ): RouterActionResponse = saveMacFilter(currentNat, "deny", blacklistItems)

  suspend fun restoreNatConfig(
    currentNat: NatResponse?,
    backupNat: NatBackupSection,
  ): RouterActionResponse {
    val mergedNat =
      (currentNat ?: NatResponse()).copy(
        IPTV = backupNat.iptv ?: currentNat?.IPTV,
        ddns = backupNat.ddns ?: currentNat?.ddns,
        dmz = backupNat.dmz ?: currentNat?.dmz,
        upnp = backupNat.upnp ?: currentNat?.upnp,
        ping = backupNat.ping ?: currentNat?.ping,
      )
    val filterMode =
      backupNat.macFilter?.curFilterMode
        ?: currentNat?.macFilter?.curFilterMode
        ?: "deny"
    val normalizedMode = if (filterMode.equals("pass", ignoreCase = true)) "pass" else "deny"
    val filterItems = backupNat.macFilter?.macFilterList ?: currentNat?.macFilter?.macFilterList
    if (_isDemoMode.value) {
      demoProvider.updateStaticIpList(backupNat.staticIPList)
      if (filterItems != null) {
        demoProvider.updateMacFilterFromNat(normalizedMode, filterItems)
      }
      return RouterActionResponse(errCode = 0)
    }
    val params =
      NatPayloadCodec.buildSetNatFormParams(
        currentNat = mergedNat,
        updatedStaticList = backupNat.staticIPList,
        overrideFilterMode = normalizedMode,
        updatedFilterItems = filterItems,
      )
    return apiClient.postForm("/goform/setNAT", params)
  }

  suspend fun downloadRouterCfg(): ByteArray {
    return apiClient.downloadRouterCfg()
  }

  suspend fun uploadRouterCfg(
    cfgBytes: ByteArray,
    fileName: String = "RouterCfm.cfg",
  ): RouterActionResponse {
    if (_isDemoMode.value) {
      demoProvider.recordDemoLog("POST", "/cgi-bin/UploadCfg", "file=$fileName (${cfgBytes.size} bytes)")
      return RouterActionResponse(errCode = 100)
    }
    return apiClient.uploadRouterCfg(cfgBytes, fileName)
  }

  suspend fun rebootRouter(): RouterActionResponse {
    val params = buildRebootFormParams()
    if (_isDemoMode.value) {
      demoProvider.recordDemoLog("POST", REBOOT_ENDPOINT, "module1=sysOperate&action=reboot")
      return RouterActionResponse(errCode = 100)
    }
    return apiClient.postForm(REBOOT_ENDPOINT, params)
  }

  companion object {
    internal const val REBOOT_ENDPOINT = "/goform/sysReboot"

    internal fun buildRebootFormParams(): Map<String, String> =
      linkedMapOf(
        "module1" to "sysOperate",
        "action" to "reboot",
      )
  }
}
