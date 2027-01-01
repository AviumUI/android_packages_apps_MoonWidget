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

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.os.Bundle
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import java.util.Calendar

class CharacterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, javaClass))
                ids.forEach { updateAppWidget(context, manager, it) }
            }
        }
    }

    companion object {
        private const val DEFAULT_HAIR_COLOR = 0xFF8D6E63.toInt()
        private const val DEFAULT_BOW_COLOR = 0xFFE91E63.toInt()
        private const val MAX_BITMAP_SIZE = 512

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = WidgetPrefs.forWidget(context, appWidgetId)
            val hairColor = prefs.getInt("hair_color", DEFAULT_HAIR_COLOR)
            val bowColor = prefs.getInt("bow_color", DEFAULT_BOW_COLOR)

            val views = RemoteViews(context.packageName, R.layout.widget_character)
            views.setTextViewText(R.id.text_character_greeting, greeting(context))

            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val widgetWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val widgetHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)

            val density = context.resources.displayMetrics.density
            val targetWidthPx = (widgetWidthDp * density).toInt().takeIf { it > 0 }?.coerceIn(64, MAX_BITMAP_SIZE) ?: 256
            val targetHeightPx = (widgetHeightDp * density).toInt().takeIf { it > 0 }?.coerceIn(64, MAX_BITMAP_SIZE) ?: 256

            getBitmapFromVectorDrawable(context, R.drawable.toufa, hairColor, targetWidthPx, targetHeightPx)?.let {
                views.setImageViewBitmap(R.id.image_toufa, it)
            }
            getBitmapFromVectorDrawable(context, R.drawable.hudiejie, bowColor, targetWidthPx, targetHeightPx)?.let {
                views.setImageViewBitmap(R.id.image_hudiejie, it)
            }

            val intent = Intent(context, CharacterConfigActivity::class.java)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun greeting(context: Context): String {
            return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
                in 5..11 -> context.getString(R.string.character_morning)
                in 12..17 -> context.getString(R.string.character_afternoon)
                in 18..22 -> context.getString(R.string.character_evening)
                else -> context.getString(R.string.character_night)
            }
        }

        private fun getBitmapFromVectorDrawable(
            context: Context,
            drawableId: Int,
            color: Int,
            targetWidth: Int,
            targetHeight: Int
        ): Bitmap? {
            val drawable = ContextCompat.getDrawable(context, drawableId) ?: return null

            val wrappedDrawable = DrawableCompat.wrap(drawable).mutate()
            wrappedDrawable.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)

            val intrinsicWidth = wrappedDrawable.intrinsicWidth
            val intrinsicHeight = wrappedDrawable.intrinsicHeight
            if (intrinsicWidth <= 0 || intrinsicHeight <= 0) {
                return null
            }
            val scale = minOf(
                targetWidth.toFloat() / intrinsicWidth.toFloat(),
                targetHeight.toFloat() / intrinsicHeight.toFloat()
            )
            val finalWidth = (intrinsicWidth * scale).toInt().coerceIn(64, MAX_BITMAP_SIZE)
            val finalHeight = (intrinsicHeight * scale).toInt().coerceIn(64, MAX_BITMAP_SIZE)

            val bitmap = Bitmap.createBitmap(finalWidth, finalHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            wrappedDrawable.setBounds(0, 0, canvas.width, canvas.height)
            wrappedDrawable.draw(canvas)
            return bitmap
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetPrefs.clear(context, it) }
    }
}
