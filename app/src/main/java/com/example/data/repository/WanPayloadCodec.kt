package com.example.data.repository

import com.example.data.model.WanBasicCfgDto

object WanPayloadCodec {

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
