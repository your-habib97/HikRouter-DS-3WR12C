package com.example.data.repository

import com.example.data.model.WanBasicCfgDto
import com.example.data.model.WifiScanItemDto

object WanPayloadCodec {

  const val SET_WIFI_RELAY_ENDPOINT = "/goform/setWifiRelay"
  const val SET_WAN_ENDPOINT = "/goform/setWAN"
  const val DEFAULT_ROUTER_HOST_URL = "http://192.168.0.1"
  const val RELAY_MODE_HOST_URL = "http://hikvisionwifi.local"
  const val AP_MODE_HOST_URL = RELAY_MODE_HOST_URL

  /**
   * Returns ordered candidate URLs to probe when connecting to the router:
   * the saved [primaryUrl] first, followed by alternate DS-3WR12C addresses
   * (`http://192.168.0.1` <-> `http://hikvisionwifi.local`).
   */
  fun buildGatewayCandidates(primaryUrl: String): List<String> {
    val normalizedPrimary = primaryUrl.trim().trimEnd('/').ifEmpty { DEFAULT_ROUTER_HOST_URL }
    val candidates = linkedSetOf(normalizedPrimary)
    when {
      normalizedPrimary.equals(DEFAULT_ROUTER_HOST_URL, ignoreCase = true) ->
        candidates.add(RELAY_MODE_HOST_URL)
      normalizedPrimary.equals(RELAY_MODE_HOST_URL, ignoreCase = true) ->
        candidates.add(DEFAULT_ROUTER_HOST_URL)
      else -> {
        candidates.add(DEFAULT_ROUTER_HOST_URL)
        candidates.add(RELAY_MODE_HOST_URL)
      }
    }
    return candidates.toList()
  }

  fun buildApModeFormParams(): Map<String, String> =
    linkedMapOf(
      "module1" to "wifiRelay",
      "wifiRelayType" to "ap",
    )

  /**
   * Builds the exact DS-3WR12C `POST /goform/setWAN` payload for WISP Mode.
   * Preserves [target.wifiScanSSID] verbatim (no trim) so Bengali/emoji/trailing-space SSIDs match.
   */
  fun buildWispModeFormParams(target: WifiScanItemDto, password: String): Map<String, String> =
    linkedMapOf(
      "module1" to "wifiRelay",
      "wifiRelayType" to "wisp",
      "wifiRelayPwd" to password,
      "wifiRelaySSID" to target.wifiScanSSID,
      "wifiRelayMAC" to target.wifiScanMAC,
      "wifiRelayChannel" to target.wifiScanChannel,
      "wifiRelaySecurityMode" to target.wifiScanSecurityMode,
      "wifiRelaySignalStrength" to target.wifiScanSignalStrength,
      "wifiRelayChkHz" to target.wifiScanChkHz,
    )

  fun buildSetWifiRelayFormParams(basic: WanBasicCfgDto): Map<String, String> {
    val type = basic.wanType.trim().lowercase().ifBlank { "pppoe" }
    return when (type) {
      "dhcp" ->
        linkedMapOf(
          "module1" to "wifiRelay",
          "module2" to "wanBasicCfg",
          "wifiRelayType" to "disabled",
          "wanType" to "dhcp",
        )
      "static" ->
        linkedMapOf(
          "module1" to "wifiRelay",
          "module2" to "wanBasicCfg",
          "wifiRelayType" to "disabled",
          "wanType" to "static",
          "wanIP" to basic.wanIP.trim(),
          "wanMask" to basic.wanMask.trim(),
          "wanGateway" to basic.wanGateway.trim(),
          "wanDns1" to basic.wanDns1.trim(),
          "wanDns2" to basic.wanDns2.trim(),
        )
      else ->
        linkedMapOf(
          "module1" to "wifiRelay",
          "module2" to "wanBasicCfg",
          "wifiRelayType" to "disabled",
          "wanType" to "pppoe",
          "wanPPPoEUser" to basic.wanPPPoEUser,
          "wanPPPoEPwd" to basic.wanPPPoEPwd,
        )
    }
  }
}
