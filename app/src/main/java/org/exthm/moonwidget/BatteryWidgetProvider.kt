/*
 *
 * Copyright (C) 2025 The AviumUI Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 *
 */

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
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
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
                    if (info.level != lastRenderedLevel || uiMode != lastRenderedUiMode) {
                        val manager = AppWidgetManager.getInstance(context)
                        ids.forEach { updateAppWidgetInternal(context, manager, it, info) }
                        lastRenderedLevel = info.level
                        lastRenderedUiMode = uiMode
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
            if (!forceRedraw && info.level == lastRenderedLevel && uiMode == lastRenderedUiMode) {
                return
            }
            ids.forEach { updateAppWidgetInternal(context, manager, it, info) }
            lastRenderedLevel = info.level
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
            views.setImageViewBitmap(
                R.id.image_battery,
                createBatteryBitmap(context, info, appWidgetManager.getAppWidgetOptions(appWidgetId))
            )
            views.setOnClickPendingIntent(R.id.widget_root, batterySettingsIntent(context, appWidgetId))
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun readBatteryInfo(context: Context, batteryIntent: Intent? = null): BatteryInfo {
            val intent = batteryIntent
                ?: context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val percent = if (level >= 0 && scale > 0) {
                level * 100 / scale
            } else {
                val bm = context.getSystemService(BatteryManager::class.java)
                bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 0
            }
            return BatteryInfo(level = percent.coerceIn(0, 100))
        }

        private fun createBatteryBitmap(context: Context, info: BatteryInfo, options: Bundle): Bitmap {
            val density = context.resources.displayMetrics.density
            val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val rawWidthDp = if (isLandscape) {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 140)
            } else {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 140)
            }
            val rawHeightDp = if (isLandscape) {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 80)
            } else {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 80)
            }
            val widthDp = (if (rawWidthDp > 0) rawWidthDp else 140).coerceAtLeast(110)
            val heightDp = (if (rawHeightDp > 0) rawHeightDp else 80).coerceAtLeast(48)
            val width = (widthDp * density).toInt().coerceIn(220, 900)
            val height = (heightDp * density).toInt().coerceIn(160, 720)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val lightColor = resolveColor(context, R.color.widget_surface, 0xFFEADDFF.toInt())
            val deepColor = blend(lightColor, Color.BLACK, 0.58f)
            val lightContentColor = bestContentColor(lightColor)
            val deepContentColor = bestContentColor(deepColor)
            val shortSide = minOf(width, height).toFloat()
            val inset = shortSide * 0.11f

            val card = RectF(0f, 0f, width.toFloat(), height.toFloat())
            val cardRadius = (shortSide * 0.22f).coerceAtMost(28f * density)
            val cardPath = Path().apply {
                addRoundRect(card, cardRadius, cardRadius, Path.Direction.CW)
            }
            val deepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepColor
                style = Paint.Style.FILL
            }
            canvas.drawPath(cardPath, deepPaint)

            val fillRight = card.left + card.width() * (info.level / 100f)
            canvas.save()
            canvas.clipPath(cardPath)
            val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = lightColor
                style = Paint.Style.FILL
            }
            canvas.drawRect(card.left, card.top, fillRight, card.bottom, lightPaint)
            canvas.restore()

            val boltSize = shortSide * 0.22f
            val levelText = "${info.level}%"
            val levelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = shortSide * 0.25f
            }
            val maxTextWidth = (width - inset * 2f).coerceAtLeast(1f)
            val measuredWidth = levelPaint.measureText(levelText)
            if (measuredWidth > maxTextWidth) {
                levelPaint.textSize *= (maxTextWidth / measuredWidth)
            }
            val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }

            // Draw foreground content clipped per fill/unfilled half for crisp contrast at any level
            if (fillRight > 0f) {
                canvas.save()
                canvas.clipPath(cardPath)
                canvas.clipRect(0f, 0f, fillRight, height.toFloat())
                boltPaint.color = lightContentColor
                levelPaint.color = lightContentColor
                drawBolt(canvas, inset, inset * 0.92f, boltSize, boltPaint)
                canvas.drawText(levelText, inset, height - inset, levelPaint)
                canvas.restore()
            }
            if (fillRight < width.toFloat()) {
                canvas.save()
                canvas.clipPath(cardPath)
                canvas.clipRect(fillRight, 0f, width.toFloat(), height.toFloat())
                boltPaint.color = deepContentColor
                levelPaint.color = deepContentColor
                drawBolt(canvas, inset, inset * 0.92f, boltSize, boltPaint)
                canvas.drawText(levelText, inset, height - inset, levelPaint)
                canvas.restore()
            }
            return bitmap
        }

        private fun drawBolt(canvas: Canvas, x: Float, y: Float, size: Float, paint: Paint) {
            val path = Path().apply {
                moveTo(x + size * 0.42f, y)
                lineTo(x + size * 0.14f, y + size * 0.48f)
                lineTo(x + size * 0.42f, y + size * 0.48f)
                lineTo(x + size * 0.26f, y + size)
                lineTo(x + size * 0.86f, y + size * 0.36f)
                lineTo(x + size * 0.56f, y + size * 0.36f)
                lineTo(x + size * 0.72f, y)
                close()
            }
            canvas.drawPath(path, paint)
        }

        private fun resolveColor(context: Context, resId: Int, fallback: Int): Int {
            return runCatching { context.getColor(resId) }.getOrDefault(fallback)
        }

        private fun blend(foreground: Int, background: Int, ratio: Float): Int {
            val inverse = 1f - ratio
            return Color.argb(
                255,
                (Color.red(foreground) * inverse + Color.red(background) * ratio).toInt(),
                (Color.green(foreground) * inverse + Color.green(background) * ratio).toInt(),
                (Color.blue(foreground) * inverse + Color.blue(background) * ratio).toInt()
            )
        }

        private fun bestContentColor(color: Int): Int {
            val luminance = (0.299f * Color.red(color) + 0.587f * Color.green(color) + 0.114f * Color.blue(color)) / 255f
            return if (luminance > 0.55f) Color.argb(230, 0, 0, 0) else Color.WHITE
        }

        private fun batterySettingsIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
    val level: Int
)
