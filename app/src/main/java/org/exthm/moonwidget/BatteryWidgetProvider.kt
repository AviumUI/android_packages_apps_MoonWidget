package org.exthm.moonwidget

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews

class BatteryWidgetProvider : AppWidgetProvider() {
    override fun onEnabled(context: Context) {
        registerBatteryReceiver(context)
        updateAllWidgets(context)
        scheduleNextRefresh(context)
    }

    override fun onDisabled(context: Context) {
        unregisterBatteryReceiver(context)
        cancelNextRefresh(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) {
            unregisterBatteryReceiver(context)
            cancelNextRefresh(context)
            return
        }
        registerBatteryReceiver(context)
        appWidgetIds.forEach { updateAppWidget(context, appWidgetManager, it) }
        scheduleNextRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_BATTERY_CHANGED,
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            Intent.ACTION_BATTERY_LOW,
            Intent.ACTION_BATTERY_OKAY,
            Intent.ACTION_WALLPAPER_CHANGED,
            ACTION_REFRESH,
            ACTION_OVERLAY_CHANGED -> {
                val ids = getWidgetIds(context)
                if (ids.isEmpty()) {
                    unregisterBatteryReceiver(context)
                    cancelNextRefresh(context)
                    return
                }
                registerBatteryReceiver(context)
                val forceRedraw = intent.action == Intent.ACTION_WALLPAPER_CHANGED ||
                    intent.action == ACTION_OVERLAY_CHANGED
                updateAllWidgets(context, forceRedraw = forceRedraw)
                scheduleNextRefresh(context)
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
        scheduleNextRefresh(context)
    }

    companion object {
        private const val ACTION_OVERLAY_CHANGED = "android.intent.action.OVERLAY_CHANGED"
        private const val ACTION_REFRESH = "org.exthm.moonwidget.ACTION_BATTERY_REFRESH"
        private const val REFRESH_INTERVAL_MILLIS = 5 * 60 * 1000L
        private const val REQUEST_REFRESH = 7000
        private var batteryReceiverRegistered = false
        @Volatile
        private var lastRenderedLevel = -1
        @Volatile
        private var lastRenderedUiMode = -1
        @Volatile
        private var lastRenderedCharging = false

        private fun getWidgetIds(context: Context): IntArray {
            val manager = AppWidgetManager.getInstance(context)
            return manager.getAppWidgetIds(ComponentName(context, BatteryWidgetProvider::class.java))
        }

        private fun currentUiMode(context: Context): Int =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK

        private val batteryChangedReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                    val ids = getWidgetIds(context)
                    if (ids.isEmpty()) {
                        unregisterBatteryReceiver(context)
                        cancelNextRefresh(context)
                        return
                    }
                    val info = readBatteryInfo(context, intent)
                    val uiMode = currentUiMode(context)
                    if (info.level != lastRenderedLevel || info.isCharging != lastRenderedCharging || uiMode != lastRenderedUiMode) {
                        val manager = AppWidgetManager.getInstance(context)
                        ids.forEach { updateAppWidgetInternal(context, manager, it, info) }
                        lastRenderedLevel = info.level
                        lastRenderedCharging = info.isCharging
                        lastRenderedUiMode = uiMode
                        scheduleNextRefresh(context)
                    }
                }
            }
        }

        @Synchronized
        private fun registerBatteryReceiver(context: Context) {
            if (getWidgetIds(context).isEmpty()) {
                unregisterBatteryReceiver(context)
                return
            }
            if (batteryReceiverRegistered) return

            context.applicationContext.registerReceiver(
                batteryChangedReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                Context.RECEIVER_NOT_EXPORTED
            )
            batteryReceiverRegistered = true
        }

        @Synchronized
        private fun unregisterBatteryReceiver(context: Context) {
            if (!batteryReceiverRegistered) return

            runCatching {
                context.applicationContext.unregisterReceiver(batteryChangedReceiver)
            }
            batteryReceiverRegistered = false
            lastRenderedLevel = -1
            lastRenderedUiMode = -1
            lastRenderedCharging = false
        }

        private fun updateAllWidgets(context: Context, forceRedraw: Boolean = false) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = getWidgetIds(context)
            if (ids.isEmpty()) {
                unregisterBatteryReceiver(context)
                cancelNextRefresh(context)
                return
            }
            val info = readBatteryInfo(context)
            val uiMode = currentUiMode(context)
            if (!forceRedraw && info.level == lastRenderedLevel && info.isCharging == lastRenderedCharging && uiMode == lastRenderedUiMode) {
                return
            }
            ids.forEach { updateAppWidgetInternal(context, manager, it, info) }
            lastRenderedLevel = info.level
            lastRenderedCharging = info.isCharging
            lastRenderedUiMode = uiMode
        }

        @SuppressLint("ScheduleExactAlarm")
        private fun scheduleNextRefresh(context: Context) {
            val ids = getWidgetIds(context)
            if (ids.isEmpty()) {
                unregisterBatteryReceiver(context)
                cancelNextRefresh(context)
                return
            }

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val triggerAtMillis = System.currentTimeMillis() + REFRESH_INTERVAL_MILLIS
            val pendingIntent = refreshIntent(context)
            if (alarmManager.canScheduleExactAlarms()) {
                try {
                    alarmManager.setExact(
                        AlarmManager.RTC,
                        triggerAtMillis,
                        pendingIntent
                    )
                    return
                } catch (_: SecurityException) {
                }
            }
            alarmManager.set(
                AlarmManager.RTC,
                triggerAtMillis,
                pendingIntent
            )
        }

        private fun cancelNextRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(refreshIntent(context))
        }

        private fun refreshIntent(context: Context): PendingIntent {
            val intent = Intent(context, BatteryWidgetProvider::class.java)
                .setAction(ACTION_REFRESH)
            return PendingIntent.getBroadcast(
                context,
                REQUEST_REFRESH,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val info = readBatteryInfo(context)
            lastRenderedLevel = info.level
            lastRenderedCharging = info.isCharging
            lastRenderedUiMode = currentUiMode(context)
            updateAppWidgetInternal(context, appWidgetManager, appWidgetId, info)
        }

        private fun updateAppWidgetInternal(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            info: BatteryInfo
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            views.setViewVisibility(
                R.id.image_battery_bolt,
                if (info.isCharging) View.VISIBLE else View.GONE
            )
            val statusText = when {
                info.isFull -> context.getString(R.string.battery_short_full)
                info.isCharging -> context.getString(R.string.battery_short_charging)
                else -> context.getString(R.string.battery_short_normal)
            }
            views.setTextViewText(R.id.text_battery_status, statusText)
            views.setTextViewText(
                R.id.text_battery_level,
                context.getString(R.string.battery_level, info.level)
            )
            views.setProgressBar(R.id.progress_battery, 100, info.level, false)
            views.setOnClickPendingIntent(R.id.widget_root, batterySettingsIntent(context, appWidgetId))
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun readBatteryInfo(context: Context, batteryIntent: Intent? = null): BatteryInfo {
            val intent = batteryIntent
                ?: context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val percent = if (level >= 0 && scale > 0) {
                level * 100 / scale
            } else {
                val bm = context.getSystemService(BatteryManager::class.java)
                bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 0
            }
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val isFull = status == BatteryManager.BATTERY_STATUS_FULL || percent >= 100
            return BatteryInfo(
                level = percent.coerceIn(0, 100),
                isCharging = isCharging,
                isFull = isFull
            )
        }

        private fun batterySettingsIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val fallback = Intent(Settings.ACTION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val resolvedIntent = if (intent.resolveActivity(context.packageManager) != null) intent else fallback
            return PendingIntent.getActivity(
                context,
                appWidgetId + 6000,
                resolvedIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

private data class BatteryInfo(
    val level: Int,
    val isCharging: Boolean,
    val isFull: Boolean
)
