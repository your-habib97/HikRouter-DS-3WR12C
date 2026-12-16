package com.example.data.repository

import com.example.data.model.MacFilterDto
import com.example.data.model.OnlineDeviceDto

/**
 * Exact GoAhead /goform/setQos serialization captured from Hikvision DS-3WR12C web UI:
 *
 * module1=onlineList
 * onlineList=<hostname>\t<remark>\t<mac>\t<downLimit>\t<upLimit>\t<access> (newline-delimited)
 * module2=macFilter
 * macFilterList=<hostname>\t<remark>\t<mac>\t0\t0\tfalse (newline-delimited active blacklist entries)
 */
object OnlineQosPayloadCodec {

  private fun sanitizeField(value: String): String =
    value.replace("\t", " ").replace("\n", " ").replace("\r", "").trim()

  fun buildSetQosFormParams(
    currentDevices: List<OnlineDeviceDto>,
    currentMacFilter: MacFilterDto? = null,
    targetMac: String,
    targetRemark: String,
    targetDownLimitKbps: String,
    targetUpLimitKbps: String,
    targetAllowAccess: Boolean,
  ): Map<String, String> {
    val cleanTargetMac = targetMac.trim().lowercase()
    val isWhitelistMode = currentMacFilter?.isWhitelistMode == true

    val existingTargetDevice =
      currentDevices.firstOrNull { it.qosListMac.trim().equals(cleanTargetMac, ignoreCase = true) }
    val targetHostname =
      sanitizeField(existingTargetDevice?.qosListHostname.orEmpty()).ifBlank { "Unknown" }

    // In Blacklist mode ("deny"), blocking removes the client from onlineList and appends it to macFilterList.
    // In Whitelist mode ("pass"), we keep onlineList toggle behavior without altering whitelist entries.
    val onlineRows =
      currentDevices.mapNotNull { device ->
        val devMac = device.qosListMac.trim().lowercase()
        val hostname = sanitizeField(device.qosListHostname).ifBlank { "Unknown" }
        if (devMac == cleanTargetMac) {
          if (!targetAllowAccess && !isWhitelistMode) {
            null
          } else {
            val remark = sanitizeField(targetRemark)
            val accessStr = if (targetAllowAccess) "true" else "false"
            "$hostname\t$remark\t$cleanTargetMac\t$targetDownLimitKbps\t$targetUpLimitKbps\t$accessStr"
          }
        } else {
          val remark = sanitizeField(device.qosListRemark)
          val down = sanitizeField(device.qosListDownLimit).ifBlank { "38528.00" }
          val up = sanitizeField(device.qosListUpLimit).ifBlank { "38528.00" }
          val accessStr = if (device.isBlocked) "false" else "true"
          "$hostname\t$remark\t$devMac\t$down\t$up\t$accessStr"
        }
      }

    val params = linkedMapOf(
      "module1" to "onlineList",
      "onlineList" to onlineRows.joinToString("\n"),
    )

    if (!isWhitelistMode) {
      val existingDenied =
        currentMacFilter
          ?.macFilterList
          .orEmpty()
          .filter { !it.isWhitelist }
          .filterNot { it.mac.trim().equals(cleanTargetMac, ignoreCase = true) }
          .map { item ->
            val host = sanitizeField(item.hostname).ifBlank { "Unknown" }
            val rem = sanitizeField(item.remark)
            val mac = item.mac.trim().lowercase()
            "$host\t$rem\t$mac\t0\t0\tfalse"
          }
          .toMutableList()

      if (!targetAllowAccess && cleanTargetMac.isNotBlank()) {
        val rem = sanitizeField(targetRemark)
        existingDenied.add("$targetHostname\t$rem\t$cleanTargetMac\t0\t0\tfalse")
      }

      params["module2"] = "macFilter"
      params["macFilterList"] = existingDenied.joinToString("\n")
    }

    return params
  }
}
