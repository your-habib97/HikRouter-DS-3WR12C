package com.example.monitor

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.IntruderAlertRecord

object IntruderNotificationHelper {

  const val CHANNEL_MONITOR_STATUS = "hikrouter_monitor_status"
  const val CHANNEL_INTRUDER_ALERTS = "hikrouter_intruder_alerts"
  const val ONGOING_NOTIFICATION_ID = 1001

  const val EXTRA_NAV_ROUTE = "extra_nav_route"
  const val ROUTE_DEVICES = "devices"
  const val ROUTE_TOOLS = "tools"

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

    val statusChannel =
      NotificationChannel(
        CHANNEL_MONITOR_STATUS,
        context.getString(R.string.monitor_channel_name),
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = context.getString(R.string.monitor_channel_desc)
        setShowBadge(false)
      }

    val alertChannel =
      NotificationChannel(
        CHANNEL_INTRUDER_ALERTS,
        context.getString(R.string.alert_channel_name),
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = context.getString(R.string.alert_channel_desc)
        enableVibration(true)
      }

    manager.createNotificationChannel(statusChannel)
    manager.createNotificationChannel(alertChannel)
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun buildMonitorStatusNotification(
    context: Context,
    statusText: String,
    intervalSec: Int,
  ): Notification {
    ensureChannels(context)
    val openToolsIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_NAV_ROUTE, ROUTE_TOOLS)
      }
    val openToolsPending =
      PendingIntent.getActivity(
        context,
        101,
        openToolsIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val stopIntent =
      Intent(context, IntruderActionReceiver::class.java).apply {
        action = IntruderActionReceiver.ACTION_STOP_MONITOR
      }
    val stopPending =
      PendingIntent.getBroadcast(
        context,
        102,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(context, CHANNEL_MONITOR_STATUS)
      .setSmallIcon(R.drawable.ic_shield_monitor)
      .setContentTitle("HikRouter Intruder Watch (${intervalSec}s)")
      .setContentText(statusText)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setContentIntent(openToolsPending)
      .addAction(0, "Turn Off", stopPending)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .build()
  }

  fun updateMonitorStatusNotification(
    context: Context,
    statusText: String,
    intervalSec: Int,
  ) {
    if (!hasNotificationPermission(context)) return
    val notification = buildMonitorStatusNotification(context, statusText, intervalSec)
    NotificationManagerCompat.from(context).notify(ONGOING_NOTIFICATION_ID, notification)
  }

  fun showIntruderAlert(context: Context, alert: IntruderAlertRecord) {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val notifId = alert.notificationId
    val openDevicesIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_NAV_ROUTE, ROUTE_DEVICES)
      }
    val openDevicesPending =
      PendingIntent.getActivity(
        context,
        notifId + 1,
        openDevicesIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val trustIntent =
      Intent(context, IntruderActionReceiver::class.java).apply {
        action = IntruderActionReceiver.ACTION_TRUST
        putExtra(IntruderActionReceiver.EXTRA_MAC, alert.mac)
        putExtra(IntruderActionReceiver.EXTRA_REMARK, alert.displayName)
        putExtra(IntruderActionReceiver.EXTRA_NOTIF_ID, notifId)
      }
    val trustPending =
      PendingIntent.getBroadcast(
        context,
        notifId + 2,
        trustIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val blockIntent =
      Intent(context, IntruderActionReceiver::class.java).apply {
        action = IntruderActionReceiver.ACTION_BLOCK
        putExtra(IntruderActionReceiver.EXTRA_MAC, alert.mac)
        putExtra(IntruderActionReceiver.EXTRA_REMARK, alert.hostname.ifBlank { alert.remark })
        putExtra(IntruderActionReceiver.EXTRA_NOTIF_ID, notifId)
      }
    val blockPending =
      PendingIntent.getBroadcast(
        context,
        notifId + 3,
        blockIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val bandLabel =
      when {
        alert.connectType.equals("wires", ignoreCase = true) ||
          alert.connectType.equals("wired", ignoreCase = true) -> "Wired"
        alert.accessType.contains("5G", ignoreCase = true) -> "5 GHz"
        else -> "2.4 GHz"
      }

    val ipLabel = alert.ip.ifBlank { "IP pending" }
    val bodyText = "$ipLabel • $bandLabel • ${alert.mac.uppercase()}"

    val notification =
      NotificationCompat.Builder(context, CHANNEL_INTRUDER_ALERTS)
        .setSmallIcon(R.drawable.ic_shield_monitor)
        .setContentTitle("New Wi-Fi Device: ${alert.displayName}")
        .setContentText(bodyText)
        .setStyle(NotificationCompat.BigTextStyle().bigText("$bodyText\nTap Trust to remember or Block to kick off Wi-Fi."))
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setContentIntent(openDevicesPending)
        .addAction(0, context.getString(R.string.action_trust_device), trustPending)
        .addAction(0, context.getString(R.string.action_block_device), blockPending)
        .build()

    NotificationManagerCompat.from(context).notify(notifId, notification)
  }

  fun showActionOutcome(
    context: Context,
    notifId: Int,
    title: String,
    message: String,
  ) {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val openDevicesIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_NAV_ROUTE, ROUTE_DEVICES)
      }
    val openDevicesPending =
      PendingIntent.getActivity(
        context,
        notifId + 4,
        openDevicesIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_INTRUDER_ALERTS)
        .setSmallIcon(R.drawable.ic_shield_monitor)
        .setContentTitle(title)
        .setContentText(message)
        .setAutoCancel(true)
        .setOnlyAlertOnce(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setContentIntent(openDevicesPending)
        .build()

    NotificationManagerCompat.from(context).notify(notifId, notification)
  }

  fun cancelNotification(context: Context, notifId: Int) {
    NotificationManagerCompat.from(context).cancel(notifId)
  }
}
