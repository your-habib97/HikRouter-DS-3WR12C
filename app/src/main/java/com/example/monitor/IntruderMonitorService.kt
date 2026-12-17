package com.example.monitor

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.data.repository.IntruderMonitorState
import com.example.data.repository.RouterSessionHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class IntruderMonitorService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var monitorLoopJob: Job? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    IntruderNotificationHelper.ensureChannels(this)
    val initialNotif =
      IntruderNotificationHelper.buildMonitorStatusNotification(
        context = this,
        statusText = "Starting router device watch...",
        intervalSec = 45,
      )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ServiceCompat.startForeground(
        this,
        IntruderNotificationHelper.ONGOING_NOTIFICATION_ID,
        initialNotif,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
      )
    } else {
      startForeground(IntruderNotificationHelper.ONGOING_NOTIFICATION_ID, initialNotif)
    }

    if (monitorLoopJob?.isActive != true) {
      monitorLoopJob = serviceScope.launch { runMonitorLoop() }
    }

    return START_STICKY
  }

  private suspend fun runMonitorLoop() {
    val prefs = RouterSessionHolder.preferences(applicationContext)

    while (serviceScope.isActive) {
      val userPrefs = prefs.getCurrentPrefs()
      if (!userPrefs.intruderMonitorEnabled) {
        RouterSessionHolder.updateMonitorRuntime(IntruderMonitorState.OFF)
        stopSelf()
        return
      }

      val intervalSec = userPrefs.intruderPollIntervalSec.coerceIn(30, 60)

      if (!isWifiOrVpnConnected(applicationContext)) {
        val statusText = "Paused — Waiting for Wi-Fi or Tailscale VPN"
        RouterSessionHolder.updateMonitorRuntime(
          state = IntruderMonitorState.PAUSED_NETWORK,
          detailMessage = statusText,
        )
        IntruderNotificationHelper.updateMonitorStatusNotification(
          context = applicationContext,
          statusText = statusText,
          intervalSec = intervalSec,
        )
        delay(intervalSec * 1000L)
        continue
      }

      val result =
        RouterSessionHolder.withAuthenticatedSession(prefs) { repo ->
          repo.fetchQos()
        }

      var nextDelayMs = intervalSec * 1000L

      result.onSuccess { qos ->
        val nowMs = System.currentTimeMillis()
        val seenSnapshot = prefs.getSeenDevicesSnapshot()
        val filterList = qos.macFilter?.macFilterList.orEmpty()
        val scan =
          IntruderDetector.evaluateScan(
            onlineList = qos.onlineList,
            filterList = filterList,
            knownDevices = seenSnapshot,
            baselineInitialized = userPrefs.intruderBaselineInitialized,
            nowMs = nowMs,
          )

        prefs.mergeSeenDevices(
          onlineList = qos.onlineList,
          filterList = filterList,
          markBaselineInitialized = scan.shouldInitializeBaseline || !userPrefs.intruderBaselineInitialized,
          alertedMacs = scan.newAlerts.map { it.normalizedMac }.toSet(),
        )

        if (scan.newAlerts.isNotEmpty()) {
          prefs.recordIntruderAlerts(scan.newAlerts)
          scan.newAlerts.forEach { alert ->
            IntruderNotificationHelper.showIntruderAlert(applicationContext, alert)
          }
        }

        val statusText = "Active • ${qos.onlineList.size} online device(s) • Checking every ${intervalSec}s"
        RouterSessionHolder.updateMonitorRuntime(
          state = IntruderMonitorState.ACTIVE,
          lastCheckedMs = nowMs,
          detailMessage = statusText,
        )
        IntruderNotificationHelper.updateMonitorStatusNotification(
          context = applicationContext,
          statusText = statusText,
          intervalSec = intervalSec,
        )
      }.onFailure { err ->
        val msg = err.message.orEmpty()
        when {
          msg.startsWith("SESSION_LIMIT:") -> {
            val statusText = "Paused 4 min — Router admin session limit (4) reached"
            RouterSessionHolder.updateMonitorRuntime(
              state = IntruderMonitorState.PAUSED_SESSION_LIMIT,
              detailMessage = statusText,
            )
            IntruderNotificationHelper.updateMonitorStatusNotification(
              context = applicationContext,
              statusText = statusText,
              intervalSec = intervalSec,
            )
            nextDelayMs = 240_000L
          }
          msg == "NO_PASSWORD" || msg == "WRONG_PASSWORD" -> {
            val statusText = "Paused — Sign in via HikRouter before enabling watch"
            RouterSessionHolder.updateMonitorRuntime(
              state = IntruderMonitorState.NEEDS_PASSWORD,
              detailMessage = statusText,
            )
            IntruderNotificationHelper.showActionOutcome(
              context = applicationContext,
              notifId = 1999,
              title = "Intruder Watch Paused",
              message = "Router password rejected or missing. Open HikRouter to reconnect.",
            )
            prefs.setIntruderMonitorEnabled(false)
            stopSelf()
            return
          }
          else -> {
            val statusText = "Paused — Router unreachable at ${userPrefs.gatewayUrl}"
            RouterSessionHolder.updateMonitorRuntime(
              state = IntruderMonitorState.UNREACHABLE,
              detailMessage = statusText,
            )
            IntruderNotificationHelper.updateMonitorStatusNotification(
              context = applicationContext,
              statusText = statusText,
              intervalSec = intervalSec,
            )
          }
        }
      }

      delay(nextDelayMs)
    }
  }

  override fun onDestroy() {
    monitorLoopJob?.cancel()
    serviceScope.cancel()
    RouterSessionHolder.updateMonitorRuntime(IntruderMonitorState.OFF)
    super.onDestroy()
  }

  companion object {
    fun start(context: Context) {
      val intent = Intent(context, IntruderMonitorService::class.java)
      ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
      context.stopService(Intent(context, IntruderMonitorService::class.java))
      RouterSessionHolder.updateMonitorRuntime(IntruderMonitorState.OFF)
    }

    fun isWifiOrVpnConnected(context: Context): Boolean {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
      val active = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(active) ?: return false
      return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }
  }
}
