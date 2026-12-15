package com.example.data.repository

import com.example.data.model.OnlineDeviceDto

/**
 * Exact GoAhead /goform/setQos serialization captured from Hikvision DS-3WR12C web UI:
 *
 * module1=onlineList
 * onlineList=<hostname>\t<remark>\t<mac>\t<downLimit>\t<upLimit>\t<access> (newline-delimited)
 *
 * Intentionally omits module2=macFilter so renaming/throttling/toggling online devices
 * never alters the router's Wi-Fi MAC filter table or locks out wireless clients.
 */
object OnlineQosPayloadCodec {

  private fun sanitizeField(value: String): String =
    value.replace("\t", " ").replace("\n", " ").replace("\r", "").trim()

  fun buildSetQosFormParams(
    currentDevices: List<OnlineDeviceDto>,
    targetMac: String,
    targetRemark: String,
    targetDownLimitKbps: String,
    targetUpLimitKbps: String,
    targetAllowAccess: Boolean,
  ): Map<String, String> {
    val cleanTargetMac = targetMac.trim().lowercase()
    var targetIncluded = false

    val rows =
      currentDevices.map { device ->
        val devMac = device.qosListMac.trim().lowercase()
        val hostname = sanitizeField(device.qosListHostname).ifBlank { "Unknown" }
        if (devMac == cleanTargetMac) {
          targetIncluded = true
          val remark = sanitizeField(targetRemark)
          val accessStr = if (targetAllowAccess) "true" else "false"
          "$hostname\t$remark\t$cleanTargetMac\t$targetDownLimitKbps\t$targetUpLimitKbps\t$accessStr"
        } else {
          val remark = sanitizeField(device.qosListRemark)
          val down = sanitizeField(device.qosListDownLimit).ifBlank { "38528.00" }
          val up = sanitizeField(device.qosListUpLimit).ifBlank { "38528.00" }
          val accessStr = if (device.isBlocked) "false" else "true"
          "$hostname\t$remark\t$devMac\t$down\t$up\t$accessStr"
        }
      }.toMutableList()

    if (!targetIncluded && cleanTargetMac.isNotBlank()) {
      val remark = sanitizeField(targetRemark)
      val accessStr = if (targetAllowAccess) "true" else "false"
      rows.add("Unknown\t$remark\t$cleanTargetMac\t$targetDownLimitKbps\t$targetUpLimitKbps\t$accessStr")
    }

    return linkedMapOf(
      "module1" to "onlineList",
      "onlineList" to rows.joinToString("\n"),
    )
  }
}
