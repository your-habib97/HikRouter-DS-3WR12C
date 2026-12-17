package com.example.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.model.IntruderAlertStatus
import com.example.data.repository.RouterSessionHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class IntruderActionReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val appContext = context.applicationContext
    val prefs = RouterSessionHolder.preferences(appContext)
    val mac = intent.getStringExtra(EXTRA_MAC).orEmpty()
    val remark = intent.getStringExtra(EXTRA_REMARK).orEmpty()
    val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 2001)

    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        when (action) {
          ACTION_STOP_MONITOR -> {
            prefs.setIntruderMonitorEnabled(false)
            IntruderMonitorService.stop(appContext)
          }

          ACTION_TRUST -> {
            if (mac.isNotBlank()) {
              prefs.markDeviceTrusted(mac = mac, remark = remark)
              IntruderNotificationHelper.showActionOutcome(
                context = appContext,
                notifId = notifId,
                title = "Trusted ${remark.ifBlank { mac.uppercase() }}",
                message = "Saved as a known device (${mac.uppercase()}).",
              )
            }
          }

          ACTION_BLOCK -> {
            if (mac.isNotBlank()) {
              val blockResult =
                RouterSessionHolder.withAuthenticatedSession(prefs) { repo ->
                  val qos = repo.fetchQos()
                  val res =
                    repo.updateDeviceQos(
                      currentDevices = qos.onlineList,
                      currentMacFilter = qos.macFilter,
                      mac = mac,
                      remark = remark,
                      downLimitKbps = "38528.00",
                      upLimitKbps = "38528.00",
                      allowAccess = false,
                    )
                  if (res.errCode != 0) {
                    error("Router rejected block (errCode ${res.errCode})")
                  }
                  val refreshed = repo.fetchQos()
                  prefs.mergeSeenDevices(
                    onlineList = refreshed.onlineList,
                    filterList = refreshed.macFilter?.macFilterList.orEmpty(),
                  )
                }

              blockResult.onSuccess {
                prefs.updateIntruderAlertStatus(mac, IntruderAlertStatus.BLOCKED)
                IntruderNotificationHelper.showActionOutcome(
                  context = appContext,
                  notifId = notifId,
                  title = "Blocked ${remark.ifBlank { mac.uppercase() }}",
                  message = "${mac.uppercase()} added to DS-3WR12C Blacklist.",
                )
              }.onFailure {
                IntruderNotificationHelper.showActionOutcome(
                  context = appContext,
                  notifId = notifId,
                  title = "Block Failed",
                  message = "Could not reach router to block ${mac.uppercase()}. Open HikRouter to retry.",
                )
              }
            }
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_TRUST = "com.example.monitor.ACTION_TRUST_DEVICE"
    const val ACTION_BLOCK = "com.example.monitor.ACTION_BLOCK_DEVICE"
    const val ACTION_STOP_MONITOR = "com.example.monitor.ACTION_STOP_MONITOR"

    const val EXTRA_MAC = "extra_mac"
    const val EXTRA_REMARK = "extra_remark"
    const val EXTRA_NOTIF_ID = "extra_notif_id"
  }
}
