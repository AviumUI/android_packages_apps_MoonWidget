/*
 *
 * Copyright (C) 2025 The AviumUI Project
 *
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package org.exthm.moonwidget

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews

class TextClockWidgetProvider : AppWidgetProvider() {

    companion object {
        private const val ACTION_TICK = "org.exthm.moonwidget.ACTION_TICK"

        private fun nextMinuteTrigger(): Long {
            val now = System.currentTimeMillis()
            return (now / 60000 + 1) * 60000
        }

        private fun getUpdateIntent(context: Context): PendingIntent {
            val intent = Intent(context, TextClockWidgetProvider::class.java)
                .setAction(ACTION_TICK)
            return PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun getWidgetIds(context: Context): IntArray {
            val mgr = AppWidgetManager.getInstance(context)
            return mgr.getAppWidgetIds(ComponentName(context, TextClockWidgetProvider::class.java))
        }

        @SuppressLint("ScheduleExactAlarm")
        private fun scheduleNextTick(context: Context) {
            if (getWidgetIds(context).isEmpty()) {
                cancelNextTick(context)
                return
            }

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val triggerAtMillis = nextMinuteTrigger()
            val pendingIntent = getUpdateIntent(context)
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

        private fun cancelNextTick(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(getUpdateIntent(context))
        }

        internal fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val time = TimeUtil.getFormattedTime(context)
            val views = RemoteViews(context.packageName, R.layout.widget_text_clock)

            val accentColor = getAccentColor(context)
            views.setTextColor(R.id.text_intro, accentColor)
            views.setTextViewText(R.id.text_intro, time.intro)
            views.setTextViewText(R.id.text_hour, time.hour)
            views.setTextViewText(R.id.text_minute, time.minute)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun getAccentColor(context: Context): Int {
            return runCatching {
                context.getColor(android.R.color.system_accent1_200)
            }.getOrElse {
                val tv = TypedValue()
                if (context.theme.resolveAttribute(android.R.attr.colorAccent, tv, true) && tv.data != 0) {
                    tv.data
                } else {
                    context.getColor(R.color.widget_primary)
                }
            }
        }
    }

    override fun onEnabled(context: Context) {
        scheduleNextTick(context)
    }

    override fun onDisabled(context: Context) {
        cancelNextTick(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) {
            cancelNextTick(context)
            return
        }
        for (id in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, id)
        }
        scheduleNextTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TICK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_WALLPAPER_CHANGED -> {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = getWidgetIds(context)
                if (ids.isEmpty()) {
                    cancelNextTick(context)
                    return
                }
                onUpdate(context, mgr, ids)
            }
        }
    }
}
