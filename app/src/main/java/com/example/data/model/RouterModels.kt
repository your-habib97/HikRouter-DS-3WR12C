package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class StokResponse(
  val random: String = "",
  val errCode: Int? = null,
)

@JsonClass(generateAdapter = true)
data class RouterActionResponse(
  val errCode: Int = 0,
  val message: String? = null,
)

@JsonClass(generateAdapter = true)
data class InternetStatusDto(
  val wanConnectStatus: String = "",
  val newLanIP: String = "",
  val lanWanIPConflict: String = "false",
)

@JsonClass(generateAdapter = true)
data class DeviceStatisticsDto(
  val statusOnlineNumber: String = "0",
  val statusBlackNum: String = "0",
  val statusUpSpeed: String = "0",
  val statusDownSpeed: String = "0",
  val wifiRate: String = "0",
  val routerName: String = "Hikvision Router",
  val extendName: String = "",
)

@JsonClass(generateAdapter = true)
data class SystemInfoDto(
  val wanType: String = "pppoe",
  val statusWanMAC: String = "",
  val macHost: String = "",
  val lanIP: String = "192.168.0.1",
  val lanMask: String = "255.255.255.0",
  val restorequickset: String = "0",
  val redirectIP: String = "192.168.0.1",
  val statusWanIP: String = "",
  val statusWanMask: String = "",
  @Json(name = "statusWanGaterway") val statusWanGateway: String = "",
  val statusWanDns1: String = "",
  val statusWanDns2: String = "",
  val softVersion: String = "",
  val wanConnectTime: String = "0",
)

@JsonClass(generateAdapter = true)
data class WanAdvCfgDto(
  val wanType: String = "pppoe",
  val wanServerName: String = "",
  val wanServiceName: String = "",
  val wanMTU: String = "1480",
  val wanMTUCurrent: String = "1480",
  val wanSpeed: String = "Auto",
  val wanSpeedCurrent: String = "100",
  val macClone: String = "default",
  val macRouter: String = "",
  val macWifiDevice: String = "true",
  val macCurrentWan: String = "",
  val macHost: String = "",
)

@JsonClass(generateAdapter = true)
data class WifiBasicCfgDto(
  val wifiEn: String = "true",
  val wifiEn_5G: String = "true",
  val wifiHideSSID: String = "false",
  val wifiHideSSID_5G: String = "false",
  val wifiSSID: String = "",
  val wifiSSID_5G: String = "",
  val wifiSecurityMode: String = "WPA2/AES",
  val wifiSecurityMode_5G: String = "WPA2/AES",
  val wifiPwd: String = "",
  val wifiNoPwd: String = "",
  val wifiPwd_5G: String = "",
  val wifiNoPwd_5G: String = "",
  val HasDoubleBandUnity: String = "true",
  val doubleBandUnityEnable: String = "false",
  val wifiTotalEn: String = "true",
)

@JsonClass(generateAdapter = true)
data class SysTimeDto(
  val sysTimeZone: String = "51",
  val sysTimecurrentTime: String = "",
  val sysTimeSntpType: String = "manual",
  val internetState: String = "true",
)

@JsonClass(generateAdapter = true)
data class StatusResponse(
  val internetStatus: InternetStatusDto? = null,
  @Json(name = "deviceStastics") val deviceStastics: DeviceStatisticsDto? = null,
  @Json(name = "deviceStatistics") val deviceStatisticsAlt: DeviceStatisticsDto? = null,
  val systemInfo: SystemInfoDto? = null,
  val wanAdvCfg: WanAdvCfgDto? = null,
  val wifiBasicCfg: WifiBasicCfgDto? = null,
  val sysTime: SysTimeDto? = null,
  val hasNewSoftVersion: HasNewSoftVersionDto? = null,
  val wifiRelay: WifiRelayDto? = null,
  val errCode: Int? = null,
) {
  val statistics: DeviceStatisticsDto?
    get() = deviceStastics ?: deviceStatisticsAlt
}

@JsonClass(generateAdapter = true)
data class OnlineDeviceDto(
  val qosListHostname: String = "Unknown",
  val qosListRemark: String = "",
  val qosListIP: String = "",
  val qosListConnectType: String = "wifi",
  val qosListAccessType: String = "wifi_2G",
  val qosListMac: String = "",
  val qosListManufacturer: String = "other",
  val qosListDownSpeed: String = "0.00",
  val qosListUpSpeed: String = "0.00",
  val qosListDownLimit: String = "0.00",
  val qosListUpLimit: String = "0.00",
  val qosListAccess: String = "true",
  @Json(name = "qoslistConnetTime") val qoslistConnectTime: Long = 0L,
) {
  val displayName: String
    get() = qosListRemark.trim().ifEmpty { qosListHostname.ifEmpty { qosListMac } }

  val isBlocked: Boolean
    get() = qosListAccess.equals("false", ignoreCase = true)

  val isWired: Boolean
    get() = qosListConnectType.equals("wires", ignoreCase = true) ||
      qosListConnectType.equals("wired", ignoreCase = true)

  val is5G: Boolean
    get() = qosListAccessType.contains("5G", ignoreCase = true)

  val isGuest: Boolean
    get() = qosListAccessType.contains("guest", ignoreCase = true)
}

@JsonClass(generateAdapter = true)
data class MacFilterItemDto(
  val hostname: String = "",
  val remark: String = "",
  val mac: String = "",
  val filterMode: String = "pass",
) {
  val normalizedMac: String
    get() = mac.trim().lowercase()

  val isWhitelist: Boolean
    get() = filterMode.equals("pass", ignoreCase = true)

  val displayName: String
    get() = remark.trim().ifEmpty { hostname.trim().ifEmpty { mac.uppercase() } }
}

@JsonClass(generateAdapter = true)
data class MacFilterDto(
  val curFilterMode: String = "deny",
  val macFilterList: List<MacFilterItemDto> = emptyList(),
) {
  val isWhitelistMode: Boolean
    get() = curFilterMode.equals("pass", ignoreCase = true)
}

@JsonClass(generateAdapter = true)
data class SeenDeviceRecord(
  val mac: String,
  val hostname: String = "",
  val remark: String = "",
  val lastIp: String = "",
  val accessType: String = "wifi_2G",
  val connectType: String = "wifi",
  val firstSeenMs: Long = 0L,
  val lastSeenMs: Long = 0L,
  val isTrusted: Boolean = false,
  val alertedAtMs: Long = 0L,
) {
  val normalizedMac: String
    get() = mac.trim().lowercase()

  val displayName: String
    get() = remark.trim().ifEmpty { hostname.trim().ifEmpty { mac.uppercase() } }
}

@JsonClass(generateAdapter = true)
data class QosResponse(
  val onlineList: List<OnlineDeviceDto> = emptyList(),
  val guestList: List<OnlineDeviceDto> = emptyList(),
  val macFilter: MacFilterDto? = null,
  val errCode: Int? = null,
)

@JsonClass(generateAdapter = true)
data class WifiAdvCfgDto(
  val wifiMode: String = "bgn",
  val wifiChannelList: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13),
  val wifiChannel: String = "auto",
  val wifiChannelCurrent: String = "1",
  val wifiBandwidth: String = "auto",
  val wifiBandwidthCurrent: String = "20",
  val wifiMode_5G: String = "ac",
  val wifiChannelList_5G: Map<String, List<Int>> = emptyMap(),
  val wifiChannel_5G: String = "auto",
  val wifiChannelCurrent_5G: String = "149",
  val wifiBandwidth_5G: String = "40",
  val wifiBandwidthCurrent_5G: String = "40",
  val hasWifiAntijam: String = "false",
  val wifiRelayType: String = "disabled",
) {
  fun channels24G(): List<String> {
    val channels = wifiChannelList.ifEmpty { (1..13).toList() }
    return listOf("auto") + channels.map { it.toString() }
  }

  fun channels5G(bandwidth: String): List<String> {
    val lookupKey = if (bandwidth.equals("auto", ignoreCase = true)) "80" else bandwidth
    val channels =
      wifiChannelList_5G[lookupKey]?.takeIf { it.isNotEmpty() }
        ?: if (bandwidth == "20") listOf(36, 40, 44, 48, 149, 153, 157, 161, 165)
        else listOf(36, 40, 44, 48, 149, 153, 157, 161)
    return listOf("auto") + channels.map { it.toString() }
  }
}

@JsonClass(generateAdapter = true)
data class WifiPowerDto(
  val wifiPower: String = "high",
  val wifiPower_5G: String = "high",
  val wifiPowerGear: String = "no_hide",
  val wifiPowerGear_5G: String = "hide_normal",
)

@JsonClass(generateAdapter = true)
data class WifiWpsDto(
  val wpsEn: String = "false",
  val wpsPIN: String = "",
)

@JsonClass(generateAdapter = true)
data class WifiGuestDto(
  val guestEn: String = "false",
  val guestSSID: String = "",
  val guestHideSSID: String = "false",
  val guestPwd: String = "",
  val guestSecurityMode: String = "WPAWPA2/AES",
  val guestEn_5G: String = "false",
  val guestSSID_5G: String = "",
  val guestHideSSID_5G: String = "false",
  val guestPwd_5G: String = "",
  val guestSecurityMode_5G: String = "WPAWPA2/AES",
  val guestValidTime: String = "always",
  val guestShareSpeed: String = "0",
)

@JsonClass(generateAdapter = true)
data class WifiBeamformingDto(
  val hasWifiBeaforming: String = "true",
  @Json(name = "wifiBeaformingEn") val wifiBeamformingEn: String = "true",
)

@JsonClass(generateAdapter = true)
data class WifiResponse(
  val wifiBasicCfg: WifiBasicCfgDto? = null,
  val wifiAdvCfg: WifiAdvCfgDto? = null,
  val wifiPower: WifiPowerDto? = null,
  val wifiWPS: WifiWpsDto? = null,
  val wifiGuest: WifiGuestDto? = null,
  val wifiBeamforming: WifiBeamformingDto? = null,
  val errCode: Int? = null,
)

@JsonClass(generateAdapter = true)
data class LanCfgDto(
  val lanIP: String = "192.168.0.1",
  val lanMask: String = "255.255.255.0",
  val restorequickset: String = "0",
  val redirectIP: String = "192.168.0.1",
  val dhcpEn: String = "true",
  val lanDhcpStartIP: String = "192.168.0.100",
  val lanDhcpEndIP: String = "192.168.0.200",
  val lanDns1: String = "192.168.0.1",
  val lanDns2: String = "",
)

@JsonClass(generateAdapter = true)
data class WanBasicCfgDto(
  val wanType: String = "pppoe",
  val wanPPPoEUser: String = "",
  val wanPPPoEPwd: String = "",
  val autopppoeflag: String = "",
  val wanIP: String = "",
  val wanMask: String = "",
  val wanGateway: String = "",
  val wanDns1: String = "",
  val wanDns2: String = "",
)

@JsonClass(generateAdapter = true)
data class WifiRelayDto(
  val wifiRelayType: String = "disabled",
  val wifiRelaySSID: String = "",
  val wifiRelayMAC: String = "",
  val wifiRelaySecurityMode: String = "",
  val wifiRelayChannel: String = "",
  val wifiRelayConnectStatus: String = "",
)

@JsonClass(generateAdapter = true)
data class WifiScanItemDto(
  val wifiScanSSID: String = "",
  val wifiScanMAC: String = "",
  val wifiScanChannel: String = "",
  val wifiScanSecurityMode: String = "",
  val wifiScanSignalStrength: String = "-95",
  val wifiScanChkHz: String = "24G",
) {
  val is5G: Boolean
    get() = wifiScanChkHz.contains("5G", ignoreCase = true)

  val isOpen: Boolean
    get() {
      val mode = wifiScanSecurityMode.trim()
      return mode.isEmpty() || mode.equals("NONE", ignoreCase = true) || mode.equals("OPEN", ignoreCase = true)
    }

  val signalDbm: Int
    get() = wifiScanSignalStrength.trim().toIntOrNull() ?: -95

  val signalPercent: Int
    get() = ((signalDbm + 95) * 100 / 45).coerceIn(0, 100)

  val uniqueKey: String
    get() = "${wifiScanMAC.trim().uppercase()}_${wifiScanChkHz.trim().uppercase()}_${wifiScanSSID}"
}

@JsonClass(generateAdapter = true)
data class WifiRelayScanResponse(
  val wifiScan: List<WifiScanItemDto> = emptyList(),
  val errCode: Int? = null,
)

@JsonClass(generateAdapter = true)
data class WanResponse(
  val lanCfg: LanCfgDto? = null,
  val wanBasicCfg: WanBasicCfgDto? = null,
  val wanAdvCfg: WanAdvCfgDto? = null,
  val internetStatus: InternetStatusDto? = null,
  val wifiRelay: WifiRelayDto? = null,
  val errCode: Int? = null,
)

@JsonClass(generateAdapter = true)
data class SoftWareDto(
  val softVersion: String = "",
  val autoMaintenanceEn: String = "true",
)

@JsonClass(generateAdapter = true)
data class ProductInfoDto(
  val hasIpv6Module: String = "true",
  val is_1000M: String = "false",
  val ProductLNGIs: String = "",
)

@JsonClass(generateAdapter = true)
data class HasNewSoftVersionDto(
  val hasNewSoftVersion: String = "false",
)

@JsonClass(generateAdapter = true)
data class SysToolsResponse(
  val softWare: SoftWareDto? = null,
  val sysTime: SysTimeDto? = null,
  val systemInfo: SystemInfoDto? = null,
  val hasNewSoftVersion: HasNewSoftVersionDto? = null,
  val productInfo: ProductInfoDto? = null,
  val errCode: Int? = null,
)

@JsonClass(generateAdapter = true)
data class LedControlDto(
  val LEDStatus: String = "0",
  val LEDCloseTime: String = "00:00-07:00",
)

@JsonClass(generateAdapter = true)
data class WifiTimeDto(
  val wifiTimeEn: String = "false",
  val wifiTimeClose: String = "00:00-07:00",
  val wifiTimeDate: String = "01111100",
  val wifiRelayType: String = "disabled",
)

@JsonClass(generateAdapter = true)
data class PowerSaveDto(
  val ledEn: String? = null,
  val ledStatus: String? = null,
  val ledCloseType: String? = null,
  val powerSaveEn: String? = null,
) {
  val isLedOn: Boolean?
    get() {
      val rawEn = ledEn?.trim()
      if (!rawEn.isNullOrEmpty()) {
        return rawEn.equals("true", ignoreCase = true) ||
          rawEn == "1" ||
          rawEn.equals("on", ignoreCase = true)
      }
      val rawStatus = ledStatus?.trim()
      if (!rawStatus.isNullOrEmpty()) {
        return rawStatus.equals("on", ignoreCase = true) ||
          rawStatus.equals("true", ignoreCase = true) ||
          rawStatus == "1"
      }
      val rawClose = ledCloseType?.trim()
      if (!rawClose.isNullOrEmpty()) {
        return rawClose.equals("open", ignoreCase = true) ||
          rawClose.equals("alwaysOn", ignoreCase = true)
      }
      return null
    }
}

@JsonClass(generateAdapter = true)
data class PowerSaveResponse(
  val LEDControl: LedControlDto? = null,
  val wifiTime: WifiTimeDto? = null,
  val powerSave: PowerSaveDto? = null,
  val led: PowerSaveDto? = null,
  val ledEn: String? = null,
  val ledStatus: String? = null,
  val ledCloseType: String? = null,
  val errCode: Int? = null,
) {
  val isLedOn: Boolean
    get() {
      val rawControl = LEDControl?.LEDStatus?.trim()
      if (!rawControl.isNullOrEmpty()) {
        return rawControl == "0"
      }
      return powerSave?.isLedOn
        ?: led?.isLedOn
        ?: PowerSaveDto(ledEn = ledEn, ledStatus = ledStatus, ledCloseType = ledCloseType).isLedOn
        ?: true
    }
}

@JsonClass(generateAdapter = true)
data class StaticIpBindingDto(
  val staticIP: String = "",
  val staticMac: String = "",
  val staticRemark: String = "",
)

@JsonClass(generateAdapter = true)
data class IptvDto(
  val IPTVEn: String = "false",
)

@JsonClass(generateAdapter = true)
data class DdnsDto(
  val ddnsEn: String = "false",
  val ddnsServiceName: String = "oray.com",
  val ddnsUser: String = "",
  val ddnsPwd: String = "",
  val ddnsServer: String = "",
)

@JsonClass(generateAdapter = true)
data class DmzDto(
  val dmzEn: String = "false",
  val dmzHostIP: String = "",
)

@JsonClass(generateAdapter = true)
data class UpnpDto(
  val upnpEn: String = "true",
)

@JsonClass(generateAdapter = true)
data class PingDto(
  val pingEn: String = "true",
)

@JsonClass(generateAdapter = true)
data class LocalhostDto(
  val localhostMAC: String = "",
  val localhost: String = "",
  val lanMask: String = "255.255.255.0",
)

@JsonClass(generateAdapter = true)
data class NatResponse(
  val staticIPList: List<StaticIpBindingDto> = emptyList(),
  val IPTV: IptvDto? = null,
  val ddns: DdnsDto? = null,
  val dmz: DmzDto? = null,
  val upnp: UpnpDto? = null,
  val macFilter: MacFilterDto? = null,
  val localhost: LocalhostDto? = null,
  val ping: PingDto? = null,
  val errCode: Int? = null,
)

data class SpeedSample(
  val timestampMs: Long,
  val downKbps: Float,
  val upKbps: Float,
)

data class ApiLogEntry(
  val id: Long,
  val timestamp: String,
  val method: String,
  val endpoint: String,
  val statusCode: Int,
  val durationMs: Long,
  val requestPreview: String,
  val responsePreview: String,
)
