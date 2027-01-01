package org.exthm.moonwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class CountdownWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { updateAppWidget(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, javaClass))
                ids.forEach { updateAppWidget(context, manager, it) }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetPrefs.clear(context, it) }
    }

    companion object {
        private const val PREF_TITLE = "countdown_title"
        private const val PREF_TARGET_EPOCH_DAY = "countdown_target_epoch_day"

        fun savePrefs(context: Context, appWidgetId: Int, title: String, targetDate: LocalDate) {
            WidgetPrefs.forWidget(context, appWidgetId)
                .edit()
                .putString(PREF_TITLE, title.ifBlank { context.getString(R.string.countdown_default_title) })
                .putLong(PREF_TARGET_EPOCH_DAY, targetDate.toEpochDay())
                .apply()
        }

        fun loadTargetDate(context: Context, appWidgetId: Int): LocalDate {
            val defaultDate = LocalDate.now().plusDays(7)
            val epochDay = WidgetPrefs.forWidget(context, appWidgetId)
                .getLong(PREF_TARGET_EPOCH_DAY, defaultDate.toEpochDay())
            return LocalDate.ofEpochDay(epochDay)
        }

        fun loadTitle(context: Context, appWidgetId: Int): String {
            return WidgetPrefs.forWidget(context, appWidgetId)
                .getString(PREF_TITLE, context.getString(R.string.countdown_default_title))
                ?: context.getString(R.string.countdown_default_title)
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val targetDate = loadTargetDate(context, appWidgetId)
            val title = loadTitle(context, appWidgetId)
            val days = ChronoUnit.DAYS.between(LocalDate.now(), targetDate).toInt()

            val views = RemoteViews(context.packageName, R.layout.widget_countdown)
            views.setTextViewText(R.id.text_countdown_title, title)
            when {
                days > 0 -> {
                    views.setViewVisibility(R.id.text_countdown_status, View.VISIBLE)
                    views.setTextViewText(R.id.text_countdown_status, context.getString(R.string.countdown_status_left))
                    views.setTextViewText(R.id.text_countdown_days, days.toString())
                    views.setViewVisibility(R.id.text_countdown_unit, View.VISIBLE)
                    views.setTextViewText(R.id.text_countdown_unit, context.getString(R.string.countdown_unit_days))
                }
                days < 0 -> {
                    views.setViewVisibility(R.id.text_countdown_status, View.VISIBLE)
                    views.setTextViewText(R.id.text_countdown_status, context.getString(R.string.countdown_status_since))
                    views.setTextViewText(R.id.text_countdown_days, (-days).toString())
                    views.setViewVisibility(R.id.text_countdown_unit, View.VISIBLE)
                    views.setTextViewText(R.id.text_countdown_unit, context.getString(R.string.countdown_unit_days))
                }
                else -> {
                    views.setViewVisibility(R.id.text_countdown_status, View.GONE)
                    views.setTextViewText(R.id.text_countdown_days, context.getString(R.string.countdown_today))
                    views.setViewVisibility(R.id.text_countdown_unit, View.GONE)
                }
            }
            views.setOnClickPendingIntent(R.id.widget_root, configIntent(context, appWidgetId))
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun configIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, CountdownConfigActivity::class.java)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            return PendingIntent.getActivity(
                context,
                appWidgetId + 5000,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
