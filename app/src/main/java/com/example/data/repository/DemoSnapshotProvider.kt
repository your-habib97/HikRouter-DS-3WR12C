package com.example.data.repository

import com.example.data.model.ApiLogEntry
import com.example.data.model.DdnsDto
import com.example.data.model.DeviceStatisticsDto
import com.example.data.model.DmzDto
import com.example.data.model.HasNewSoftVersionDto
import com.example.data.model.InternetStatusDto
import com.example.data.model.IptvDto
import com.example.data.model.LanCfgDto
import com.example.data.model.MacFilterDto
import com.example.data.model.MacFilterItemDto
import com.example.data.model.NatResponse
import com.example.data.model.OnlineDeviceDto
import com.example.data.model.PingDto
import com.example.data.model.PowerSaveDto
import com.example.data.model.PowerSaveResponse
import com.example.data.model.ProductInfoDto
import com.example.data.model.QosResponse
import com.example.data.model.SoftWareDto
import com.example.data.model.StaticIpBindingDto
import com.example.data.model.StatusResponse
import com.example.data.model.SysTimeDto
import com.example.data.model.SysToolsResponse
import com.example.data.model.SystemInfoDto
import com.example.data.model.UpnpDto
import com.example.data.model.WanAdvCfgDto
import com.example.data.model.WanBasicCfgDto
import com.example.data.model.WanResponse
import com.example.data.model.WifiAdvCfgDto
import com.example.data.model.WifiBasicCfgDto
import com.example.data.model.WifiBeamformingDto
import com.example.data.model.WifiGuestDto
import com.example.data.model.WifiPowerDto
import com.example.data.model.WifiRelayDto
import com.example.data.model.WifiRelayScanResponse
import com.example.data.model.WifiResponse
import com.example.data.model.WifiScanItemDto
import com.example.data.model.WifiWpsDto
import kotlin.random.Random

/**
 * Isolated simulation snapshot derived from the DS-3WR12C schema.
 * Activated ONLY when the user explicitly selects "Preview UI (Demo Snapshot)"
 * on the Login screen for offline/emulator UI verification.
 */
class DemoSnapshotProvider {

  private var systemInfo =
    SystemInfoDto(
      wanType = "pppoe",
      statusWanMAC = "74:3F:C2:0C:1A:C0",
      macHost = "96:94:DB:17:58:61",
      lanIP = "192.168.0.1",
      lanMask = "255.255.255.0",
      statusWanIP = "10.203.19.166",
      statusWanMask = "255.255.255.254",
      statusWanGateway = "10.203.16.1",
      statusWanDns1 = "8.8.8.8",
      statusWanDns2 = "1.1.1.1",
      softVersion = "V1.0.8 build250830",
      wanConnectTime = "13297",
    )

  private var internetStatus =
    InternetStatusDto(
      wanConnectStatus = "13103060",
      newLanIP = "255.255.255.255",
      lanWanIPConflict = "false",
    )

  private var wifiBasicCfg =
    WifiBasicCfgDto(
      wifiEn = "true",
      wifiEn_5G = "true",
      wifiHideSSID = "false",
      wifiHideSSID_5G = "false",
      wifiSSID = "Home_2.4G",
      wifiSSID_5G = "Home_5G",
      wifiSecurityMode = "WPA2/AES",
      wifiSecurityMode_5G = "WPA2/AES",
      wifiPwd = "demo_pass_24",
      wifiPwd_5G = "demo_pass_5g",
      HasDoubleBandUnity = "true",
      doubleBandUnityEnable = "false",
      wifiTotalEn = "true",
    )

  private var wifiAdvCfg =
    WifiAdvCfgDto(
      wifiMode = "bgn",
      wifiChannel = "auto",
      wifiChannelCurrent = "1",
      wifiBandwidth = "40",
      wifiBandwidthCurrent = "40",
      wifiMode_5G = "ac",
      wifiChannelList_5G =
        mapOf(
          "20" to listOf(36, 40, 44, 48, 149, 153, 157, 161, 165),
          "40" to listOf(36, 40, 44, 48, 149, 153, 157, 161),
          "80" to listOf(36, 40, 44, 48, 149, 153, 157, 161),
        ),
      wifiChannel_5G = "149",
      wifiChannelCurrent_5G = "149",
      wifiBandwidth_5G = "40",
      wifiBandwidthCurrent_5G = "40",
    )

  private var wifiPower =
    WifiPowerDto(
      wifiPower = "high",
      wifiPower_5G = "high",
      wifiPowerGear = "no_hide",
      wifiPowerGear_5G = "hide_normal",
    )
  private var wifiWps = WifiWpsDto(wpsEn = "false", wpsPIN = "28031260")
  private var wifiBeamforming = WifiBeamformingDto(hasWifiBeaforming = "true", wifiBeamformingEn = "true")
  private var wifiGuest =
    WifiGuestDto(
      guestEn = "false",
      guestSSID = "HIKVISION_Guest",
      guestPwd = "",
      guestSecurityMode = "NONE",
      guestEn_5G = "false",
      guestSSID_5G = "HIKVISION_Guest_5G",
      guestPwd_5G = "",
      guestSecurityMode_5G = "NONE",
      guestValidTime = "8",
      guestShareSpeed = "0",
    )

  private var wanBasicCfg =
    WanBasicCfgDto(
      wanType = "pppoe",
      wanPPPoEUser = "isp_user@07",
      wanPPPoEPwd = "demo_pppoe",
      wanIP = "10.203.19.166",
      wanMask = "255.255.255.254",
      wanGateway = "10.203.16.1",
      wanDns1 = "8.8.8.8",
      wanDns2 = "1.1.1.1",
    )

  private var wanAdvCfg =
    WanAdvCfgDto(
      wanType = "pppoe",
      wanMTU = "1480",
      wanMTUCurrent = "1480",
      wanSpeed = "Auto",
      wanSpeedCurrent = "100",
      macClone = "default",
      macRouter = "74:3F:C2:0C:1A:C0",
      macCurrentWan = "74:3F:C2:0C:1A:C0",
      macHost = "96:94:DB:17:58:61",
    )

  private var lanCfg =
    LanCfgDto(
      lanIP = "192.168.0.1",
      lanMask = "255.255.255.0",
      dhcpEn = "true",
      lanDhcpStartIP = "192.168.0.100",
      lanDhcpEndIP = "192.168.0.200",
      lanDns1 = "192.168.0.1",
      lanDns2 = "8.8.8.8",
    )

  private var softWare = SoftWareDto(softVersion = "V1.0.8 build250830", autoMaintenanceEn = "true")
  private var productInfo = ProductInfoDto(hasIpv6Module = "true", is_1000M = "false")
  private var wifiRelay = WifiRelayDto(wifiRelayType = "disabled")
  private var ledEnabled: Boolean = true
  private var staticIpList =
    mutableListOf(
      StaticIpBindingDto(
        staticIP = "192.168.0.101",
        staticMac = "96:94:db:17:58:61",
        staticRemark = "Admin Phone",
      )
    )

  private var devices =
    mutableListOf(
      OnlineDeviceDto(
        qosListHostname = "Pixel-9-Pro",
        qosListRemark = "Admin Phone",
        qosListIP = "192.168.0.101",
        qosListConnectType = "wifi",
        qosListAccessType = "wifi_5G",
        qosListMac = "96:94:db:17:58:61",
        qosListDownSpeed = "640.00",
        qosListUpSpeed = "112.00",
        qosListDownLimit = "38528.00",
        qosListUpLimit = "38528.00",
        qosListAccess = "true",
        qoslistConnectTime = 5608,
      ),
      OnlineDeviceDto(
        qosListHostname = "Workstation-PC",
        qosListRemark = "Desk Ethernet",
        qosListIP = "192.168.0.105",
        qosListConnectType = "wires",
        qosListAccessType = "wires",
        qosListMac = "40:ee:15:e4:19:e8",
        qosListDownSpeed = "315.00",
        qosListUpSpeed = "48.00",
        qosListDownLimit = "38528.00",
        qosListUpLimit = "38528.00",
        qosListAccess = "true",
        qoslistConnectTime = 15033,
      ),
      OnlineDeviceDto(
        qosListHostname = "LivingRoom-TV",
        qosListRemark = "Smart TV 5G",
        qosListIP = "192.168.0.186",
        qosListConnectType = "wifi",
        qosListAccessType = "wifi_5G",
        qosListMac = "c8:9d:6d:fa:11:36",
        qosListDownSpeed = "185.00",
        qosListUpSpeed = "12.00",
        qosListDownLimit = "5120.00",
        qosListUpLimit = "1024.00",
        qosListAccess = "true",
        qoslistConnectTime = 8740,
      ),
      OnlineDeviceDto(
        qosListHostname = "IoT-Camera-02",
        qosListRemark = "Front Door Cam",
        qosListIP = "192.168.0.192",
        qosListConnectType = "wifi",
        qosListAccessType = "wifi_2G",
        qosListMac = "fa:d4:63:70:63:07",
        qosListDownSpeed = "14.00",
        qosListUpSpeed = "92.00",
        qosListDownLimit = "38528.00",
        qosListUpLimit = "38528.00",
        qosListAccess = "true",
        qoslistConnectTime = 139,
      ),
      OnlineDeviceDto(
        qosListHostname = "Guest-Tablet",
        qosListRemark = "Kids Tablet",
        qosListIP = "192.168.0.196",
        qosListConnectType = "wifi",
        qosListAccessType = "wifi_2G",
        qosListMac = "ca:ed:e6:a8:fd:9e",
        qosListDownSpeed = "0.00",
        qosListUpSpeed = "0.00",
        qosListDownLimit = "2048.00",
        qosListUpLimit = "512.00",
        qosListAccess = "false",
        qoslistConnectTime = 5788,
      ),
    )

  private val demoLogs =
    mutableListOf(
      ApiLogEntry(
        id = 1L,
        timestamp = "Demo",
        method = "GET",
        endpoint = "/goform/getStatus?modules=internetStatus,deviceStatistics,systemInfo,wifiBasicCfg",
        statusCode = 200,
        durationMs = 14,
        requestPreview = "",
        responsePreview = "{\"internetStatus\":{\"wanConnectStatus\":\"13103060\"},\"deviceStastics\":{\"statusOnlineNumber\":\"5\"}}",
      )
    )

  fun logs(): List<ApiLogEntry> = demoLogs.toList()

  fun getStatus(): StatusResponse {
    val active = devices.filter { !it.isBlocked }
    val downSum = (active.sumOf { it.qosListDownSpeed.toDoubleOrNull() ?: 0.0 } + Random.nextInt(-30, 90)).coerceAtLeast(12.0)
    val upSum = (active.sumOf { it.qosListUpSpeed.toDoubleOrNull() ?: 0.0 } + Random.nextInt(-10, 45)).coerceAtLeast(4.0)
    val nextUptime = (systemInfo.wanConnectTime.toLongOrNull() ?: 13297L) + 3L
    systemInfo = systemInfo.copy(wanConnectTime = nextUptime.toString())

    return StatusResponse(
      internetStatus = internetStatus,
      deviceStastics =
        DeviceStatisticsDto(
          statusOnlineNumber = active.size.toString(),
          statusBlackNum = devices.count { it.isBlocked }.toString(),
          statusUpSpeed = upSum.toInt().toString(),
          statusDownSpeed = downSum.toInt().toString(),
          wifiRate = "-100",
          routerName = wifiBasicCfg.wifiSSID,
          extendName = "DS-3WR12C",
        ),
      systemInfo = systemInfo,
      wanAdvCfg = wanAdvCfg,
      wifiBasicCfg = wifiBasicCfg,
      wifiRelay = wifiRelay,
      sysTime = SysTimeDto(sysTimeZone = "51", sysTimecurrentTime = "2026-12-15 14:40:28", sysTimeSntpType = "manual", internetState = "true"),
    )
  }

  private var currentFilterMode: String = "deny"
  private var macFilterItems =
    mutableListOf(
      MacFilterItemDto(
        hostname = "Pixel-9-Pro",
        remark = "Admin Phone",
        mac = "96:94:db:17:58:61",
        filterMode = "pass",
      ),
      MacFilterItemDto(
        hostname = "Workstation-PC",
        remark = "Desk Ethernet",
        mac = "40:ee:15:e4:19:e8",
        filterMode = "pass",
      ),
      MacFilterItemDto(
        hostname = "Guest-Tablet",
        remark = "Kids Tablet",
        mac = "ca:ed:e6:a8:fd:9e",
        filterMode = "deny",
      ),
    )

  private val guestDevices =
    listOf(
      OnlineDeviceDto(
        qosListHostname = "Visitor-Phone",
        qosListIP = "192.168.10.102",
        qosListConnectType = "wifi",
        qosListAccessType = "wifi_guest_2G",
        qosListMac = "d6:5c:57:97:03:46",
        qosListDownSpeed = "128.00",
        qosListUpSpeed = "18.00",
        qoslistConnectTime = 412,
      )
    )

  fun getQos(): QosResponse {
    return QosResponse(
      onlineList = devices.toList(),
      guestList = guestDevices,
      macFilter = MacFilterDto(curFilterMode = currentFilterMode, macFilterList = macFilterItems.toList()),
    )
  }

  fun updateMacFilter(mode: String, items: List<MacFilterItemDto>) {
    currentFilterMode = mode
    macFilterItems = items.toMutableList()
    val deniedMacs = items.filter { !it.isWhitelist }.map { it.normalizedMac }.toSet()
    val allowedMacs = items.filter { it.isWhitelist }.map { it.normalizedMac }.toSet()
    devices =
      devices.map { d ->
        val norm = d.qosListMac.trim().lowercase()
        val allowed =
          if (mode.equals("pass", ignoreCase = true)) norm in allowedMacs
          else norm !in deniedMacs
        d.copy(qosListAccess = if (allowed) "true" else "false")
      }.toMutableList()
    recordDemoLog("POST", "/goform/setQos", "module1=macFilter&curFilterMode=$mode&count=${items.size}")
  }

  fun getWifi(): WifiResponse =
    WifiResponse(
      wifiBasicCfg = wifiBasicCfg,
      wifiAdvCfg = wifiAdvCfg,
      wifiPower = wifiPower,
      wifiWPS = wifiWps,
      wifiGuest = wifiGuest,
      wifiBeamforming = wifiBeamforming,
    )

  fun getWan(): WanResponse =
    WanResponse(
      lanCfg = lanCfg,
      wanBasicCfg = wanBasicCfg,
      wanAdvCfg = wanAdvCfg,
      internetStatus = internetStatus,
      wifiRelay = wifiRelay,
    )

  fun getSysTools(): SysToolsResponse =
    SysToolsResponse(
      softWare = softWare,
      sysTime = SysTimeDto(sysTimeZone = "51", sysTimecurrentTime = "2026-12-15 14:40:28", sysTimeSntpType = "manual", internetState = "true"),
      systemInfo = systemInfo,
      hasNewSoftVersion = HasNewSoftVersionDto(hasNewSoftVersion = "false"),
      productInfo = productInfo,
    )

  fun getPowerSave(): PowerSaveResponse =
    PowerSaveResponse(
      LEDControl = com.example.data.model.LedControlDto(
        LEDStatus = if (ledEnabled) "0" else "1",
        LEDCloseTime = "00:00-07:00",
      ),
      wifiTime = com.example.data.model.WifiTimeDto(wifiTimeEn = "false"),
    )

  fun setLedEnabled(enabled: Boolean) {
    ledEnabled = enabled
    recordDemoLog(
      "POST",
      "/goform/setPowerSave",
      "module1=LEDControl&LEDStatus=${if (enabled) "0" else "1"}&module2=wifiTime&wifiTimeEn=false",
    )
  }

  fun updateDeviceQos(
    mac: String,
    remark: String,
    downLimitKbps: String,
    upLimitKbps: String,
    allowAccess: Boolean,
  ) {
    val cleanMac = mac.trim().lowercase()
    val idx = devices.indexOfFirst { it.qosListMac.equals(cleanMac, ignoreCase = true) }
    val existingHost = if (idx >= 0) devices[idx].qosListHostname else "Unknown"
    if (!allowAccess && currentFilterMode != "pass") {
      if (idx >= 0) devices.removeAt(idx)
      macFilterItems.removeAll { !it.isWhitelist && it.normalizedMac == cleanMac }
      macFilterItems.add(
        MacFilterItemDto(
          hostname = existingHost,
          remark = remark,
          mac = cleanMac,
          filterMode = "deny",
        )
      )
    } else {
      macFilterItems.removeAll { !it.isWhitelist && it.normalizedMac == cleanMac }
      if (idx >= 0) {
        val current = devices[idx]
        devices[idx] =
          current.copy(
            qosListRemark = remark,
            qosListDownLimit = downLimitKbps,
            qosListUpLimit = upLimitKbps,
            qosListAccess = if (allowAccess) "true" else "false",
            qosListDownSpeed = if (allowAccess) current.qosListDownSpeed else "0.00",
            qosListUpSpeed = if (allowAccess) current.qosListUpSpeed else "0.00",
          )
      }
    }
    recordDemoLog("POST", "/goform/setQos", "qosListMac=$cleanMac&allow=$allowAccess")
  }

  fun updateWifiBasic(updated: WifiBasicCfgDto, updatedAdv: WifiAdvCfgDto) {
    wifiBasicCfg = updated
    wifiAdvCfg = updatedAdv
    recordDemoLog("POST", "/goform/setWifi", "wifiSSID=${updated.wifiSSID}&wifiSSID_5G=${updated.wifiSSID_5G}")
  }

  fun updateWifiGuest(updated: WifiGuestDto) {
    wifiGuest = updated
    recordDemoLog("POST", "/goform/setWifi", "guestEn=${updated.guestEn}&guestSSID=${updated.guestSSID}")
  }

  fun updateWifiHardware(power: WifiPowerDto, beamforming: WifiBeamformingDto, wps: WifiWpsDto) {
    wifiPower = power
    wifiBeamforming = beamforming
    wifiWps = wps
    recordDemoLog(
      "POST",
      "/goform/setWifi",
      "wifiPower=${power.wifiPower}&wifiBeaformingEn=${beamforming.wifiBeamformingEn}&wpsEn=${wps.wpsEn}",
    )
  }

  fun updateWan(basic: WanBasicCfgDto, adv: WanAdvCfgDto) {
    wanBasicCfg = basic
    wanAdvCfg = adv
    systemInfo =
      systemInfo.copy(
        wanType = basic.wanType,
        statusWanDns1 = basic.wanDns1.ifEmpty { systemInfo.statusWanDns1 },
        statusWanDns2 = basic.wanDns2.ifEmpty { systemInfo.statusWanDns2 },
      )
    wifiRelay = WifiRelayDto(wifiRelayType = "disabled")
    recordDemoLog("POST", "/goform/setWifiRelay", "wanType=${basic.wanType}")
  }

  fun enableApMode() {
    wifiRelay = WifiRelayDto(wifiRelayType = "ap")
    recordDemoLog("POST", "/goform/setWifiRelay", "module1=wifiRelay&wifiRelayType=ap")
  }

  fun getWifiScan(): WifiRelayScanResponse {
    recordDemoLog("GET", "/goform/getWifiRelay?modules=wifiScan", "")
    return WifiRelayScanResponse(
      wifiScan =
        listOf(
          WifiScanItemDto(
            wifiScanSSID = "Demo_Fiber_2.4G",
            wifiScanMAC = "80:AF:CA:BA:FC:86",
            wifiScanChannel = "7",
            wifiScanSecurityMode = "WPAWPA2/AES",
            wifiScanSignalStrength = "-54",
            wifiScanChkHz = "24G",
          ),
          WifiScanItemDto(
            wifiScanSSID = "Demo_Fiber_5G",
            wifiScanMAC = "80:AF:CA:BA:FC:88",
            wifiScanChannel = "157",
            wifiScanSecurityMode = "WPAWPA2/AES",
            wifiScanSignalStrength = "-58",
            wifiScanChkHz = "5G",
          ),
          WifiScanItemDto(
            wifiScanSSID = "Guest_EXT2G",
            wifiScanMAC = "80:AF:CA:35:71:34",
            wifiScanChannel = "4",
            wifiScanSecurityMode = "WPA2/AES",
            wifiScanSignalStrength = "-73",
            wifiScanChkHz = "24G",
          ),
        )
    )
  }

  fun enableWispMode(target: WifiScanItemDto) {
    wifiRelay =
      WifiRelayDto(
        wifiRelayType = "wisp",
        wifiRelaySSID = target.wifiScanSSID,
        wifiRelayMAC = target.wifiScanMAC,
        wifiRelaySecurityMode = target.wifiScanSecurityMode,
        wifiRelayChannel = target.wifiScanChannel,
      )
    recordDemoLog(
      "POST",
      WanPayloadCodec.SET_WAN_ENDPOINT,
      "module1=wifiRelay&wifiRelayType=wisp&wifiRelaySSID=${target.wifiScanSSID}&wifiRelayChkHz=${target.wifiScanChkHz}",
    )
  }

  fun updateLan(updated: LanCfgDto) {
    lanCfg = updated
    recordDemoLog("POST", "/goform/setSysTools", "lanIP=${updated.lanIP}&dhcpEn=${updated.dhcpEn}")
  }

  fun updateAutoMaintenance(enabled: Boolean) {
    softWare = softWare.copy(autoMaintenanceEn = enabled.toString())
    recordDemoLog("POST", "/goform/setSysTools", "module6=softWare&autoMaintenanceEn=$enabled")
  }

  fun getNat(): NatResponse =
    NatResponse(
      staticIPList = staticIpList.toList(),
      IPTV = IptvDto(IPTVEn = "false"),
      ddns = DdnsDto(ddnsEn = "false"),
      dmz = DmzDto(dmzEn = "false"),
      upnp = UpnpDto(upnpEn = "true"),
      macFilter = MacFilterDto(curFilterMode = currentFilterMode, macFilterList = macFilterItems.toList()),
      localhost =
        com.example.data.model.LocalhostDto(
          localhostMAC = "96:94:DB:17:58:61",
          localhost = "192.168.0.101",
          lanMask = "255.255.255.0",
        ),
      ping = PingDto(pingEn = "true"),
    )

  fun updateStaticIpList(updated: List<StaticIpBindingDto>) {
    staticIpList = updated.toMutableList()
    recordDemoLog("POST", "/goform/setNAT", "module1=staticIPList&count=${updated.size}")
  }

  fun updateMacFilterFromNat(filterMode: String, items: List<MacFilterItemDto>) {
    val normalizedMode = if (filterMode.equals("pass", ignoreCase = true)) "pass" else "deny"
    currentFilterMode = normalizedMode
    val keptOpposite =
      macFilterItems.filter {
        if (normalizedMode == "pass") !it.isWhitelist else it.isWhitelist
      }
    val updatedItems =
      items.map { item ->
        item.copy(mac = item.mac.trim(), filterMode = normalizedMode)
      }
    macFilterItems = (keptOpposite + updatedItems).toMutableList()
    if (normalizedMode == "deny") {
      val deniedMacs = updatedItems.map { it.normalizedMac }.toSet()
      devices.removeAll { it.qosListMac.trim().lowercase() in deniedMacs }
    } else {
      val allowedMacs = updatedItems.map { it.normalizedMac }.toSet()
      devices =
        devices
          .filter { it.qosListMac.trim().lowercase() in allowedMacs }
          .map { it.copy(qosListAccess = "true") }
          .toMutableList()
    }
    recordDemoLog(
      "POST",
      "/goform/setNAT",
      "module6=macFilter&filterMode=$normalizedMode&count=${updatedItems.size}",
    )
  }

  fun updateBlacklistFromNat(blacklistItems: List<MacFilterItemDto>) {
    updateMacFilterFromNat("deny", blacklistItems)
  }

  fun recordDemoLog(method: String, endpoint: String, params: String) {
    demoLogs.add(
      0,
      ApiLogEntry(
        id = (demoLogs.firstOrNull()?.id ?: 0L) + 1L,
        timestamp = "Demo",
        method = method,
        endpoint = endpoint,
        statusCode = 200,
        durationMs = 12,
        requestPreview = params,
        responsePreview = "{\"errCode\":0}",
      ),
    )
  }
}
