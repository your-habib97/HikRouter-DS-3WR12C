package com.example.monitor

import com.example.data.model.IntruderAlertRecord
import com.example.data.model.IntruderAlertStatus
import com.example.data.model.MacFilterItemDto
import com.example.data.model.OnlineDeviceDto
import com.example.data.model.SeenDeviceRecord

data class IntruderScanResult(
  val newAlerts: List<IntruderAlertRecord>,
  val shouldInitializeBaseline: Boolean,
)

object IntruderDetector {

  /**
   * Compares currently online router clients against previously seen MAC addresses.
   *
   * On the very first scan after enabling monitoring (baselineInitialized == false),
   * all online devices are treated as baseline so the user is not flooded with alerts.
   */
  fun evaluateScan(
    onlineList: List<OnlineDeviceDto>,
    filterList: List<MacFilterItemDto>,
    knownDevices: List<SeenDeviceRecord>,
    baselineInitialized: Boolean,
    nowMs: Long = System.currentTimeMillis(),
  ): IntruderScanResult {
    if (!baselineInitialized) {
      return IntruderScanResult(
        newAlerts = emptyList(),
        shouldInitializeBaseline = true,
      )
    }

    val knownMacs = knownDevices.mapNotNull { it.normalizedMac.takeIf(String::isNotBlank) }.toSet()
    val filteredMacs = filterList.mapNotNull { it.normalizedMac.takeIf(String::isNotBlank) }.toSet()

    val alerts = LinkedHashMap<String, IntruderAlertRecord>()
    onlineList.forEach { device ->
      val normMac = device.qosListMac.trim().lowercase()
      if (
        normMac.isNotBlank() &&
        !device.isBlocked &&
        normMac !in knownMacs &&
        normMac !in filteredMacs &&
        !alerts.containsKey(normMac)
      ) {
        alerts[normMac] =
          IntruderAlertRecord(
            mac = device.qosListMac.trim().uppercase(),
            hostname = device.qosListHostname.trim(),
            remark = device.qosListRemark.trim(),
            ip = device.qosListIP.trim(),
            accessType = device.qosListAccessType.ifBlank { "wifi_2G" },
            connectType = device.qosListConnectType.ifBlank { "wifi" },
            detectedAtMs = nowMs,
            status = IntruderAlertStatus.PENDING,
          )
      }
    }

    return IntruderScanResult(
      newAlerts = alerts.values.toList(),
      shouldInitializeBaseline = false,
    )
  }
}
