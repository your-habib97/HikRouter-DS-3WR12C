package com.example.data.repository

import com.example.data.model.MacFilterDto
import com.example.data.model.NatResponse
import com.example.data.model.StaticIpBindingDto

object NatPayloadCodec {

  fun buildSetNatFormParams(
    currentNat: NatResponse?,
    updatedStaticList: List<StaticIpBindingDto>,
  ): Map<String, String> {
    val macFilter = currentNat?.macFilter ?: MacFilterDto()
    val filterMode = macFilter.curFilterMode.ifBlank { "deny" }
    val activeFilterRows =
      macFilter.macFilterList
        .filter { it.filterMode.equals(filterMode, ignoreCase = true) }
        .joinToString("\n") { "${it.mac.trim()}\t${it.remark.trim()}" }

    val staticListPayload =
      if (updatedStaticList.isEmpty()) {
        ""
      } else {
        updatedStaticList.joinToString("\n") { item ->
          "${item.staticIP.trim()}\t${item.staticMac.trim().uppercase()}\t${item.staticRemark.trim()}"
        } + "\n"
      }

    val pingEn = currentNat?.ping?.pingEn?.ifBlank { "true" } ?: "true"
    val dmzEn = currentNat?.dmz?.dmzEn?.ifBlank { "false" } ?: "false"
    val ddnsEn = currentNat?.ddns?.ddnsEn?.ifBlank { "false" } ?: "false"
    val upnpEn = currentNat?.upnp?.upnpEn?.ifBlank { "true" } ?: "true"
    val iptvEn = currentNat?.IPTV?.IPTVEn?.ifBlank { "false" } ?: "false"

    return linkedMapOf<String, String>().apply {
      put("module6", "macFilter")
      put("filterMode", filterMode)
      put("macFilterList", activeFilterRows)
      put("module8", "ping")
      put("pingEn", pingEn)
      put("module1", "staticIPList")
      put("staticList", staticListPayload)
      put("module2", "portList")
      put("portList", "")
      put("module3", "dmz")
      put("dmzEn", dmzEn)
      if (dmzEn.equals("true", ignoreCase = true)) {
        put("dmzHostIP", currentNat?.dmz?.dmzHostIP.orEmpty())
      }
      put("module4", "ddns")
      put("ddnsEn", ddnsEn)
      if (ddnsEn.equals("true", ignoreCase = true)) {
        put("ddnsServiceName", currentNat?.ddns?.ddnsServiceName.orEmpty())
        put("ddnsUser", currentNat?.ddns?.ddnsUser.orEmpty())
        put("ddnsPwd", currentNat?.ddns?.ddnsPwd.orEmpty())
        put("ddnsServer", currentNat?.ddns?.ddnsServer.orEmpty())
      }
      put("module5", "upnp")
      put("upnpEn", upnpEn)
      put("module7", "IPTV")
      put("IPTVEn", iptvEn)
      put("VLANArea", "")
      put("VLANID", "")
      put("VLANSelect", "")
    }
  }
}
