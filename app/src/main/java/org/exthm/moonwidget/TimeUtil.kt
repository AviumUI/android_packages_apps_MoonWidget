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

import android.content.Context
import android.text.format.DateFormat
import java.util.Calendar
import java.util.Locale

data class FormattedTime(val intro: String, val hour: String, val minute: String)

object TimeUtil {

    private val chineseNum = arrayOf("〇", "一", "二", "三", "四", "五", "六", "七", "八", "九", "十")
    private val englishNum = arrayOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"
    )
    private val englishTens = arrayOf("", "", "twenty", "thirty", "forty", "fifty")

    fun getFormattedTime(context: Context): FormattedTime {
        val locale = context.resources.configuration.locales[0]
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val use24Hour = DateFormat.is24HourFormat(context)

        return if (locale.language == Locale.CHINESE.language) {
            getChineseFormattedTime(context, hour, minute, use24Hour)
        } else {
            getEnglishFormattedTime(context, hour, minute, use24Hour)
        }
    }

    private fun getChineseFormattedTime(
        context: Context,
        hour: Int,
        minute: Int,
        use24Hour: Boolean
    ): FormattedTime {
        val intro = context.getString(R.string.word_clock_intro)
        val displayHour = if (use24Hour) hour else if (hour % 12 == 0) 12 else hour % 12
        val hourText = toChineseHour(displayHour) + "点"
        val minuteText = if (minute == 0) toChineseMinute(minute) else toChineseMinute(minute) + "分"
        return FormattedTime(intro, hourText, minuteText)
    }

    private fun getEnglishFormattedTime(
        context: Context,
        hour: Int,
        minute: Int,
        use24Hour: Boolean
    ): FormattedTime {
        val intro = context.getString(R.string.word_clock_intro)
        val displayHour = if (use24Hour) hour else if (hour % 12 == 0) 12 else hour % 12
        val hourText = if (displayHour == 0) "zero" else toEnglishNumber(displayHour)
        val minuteText = toEnglishNumber(minute)
        return FormattedTime(intro, hourText, minuteText)
    }

    private fun toChineseHour(hour: Int): String {
        return if (hour == 2) "两" else numberToChinese(hour)
    }

    private fun toChineseMinute(minute: Int): String {
        return when {
            minute == 0 -> "整"
            minute < 10 -> chineseNum[0] + chineseNum[minute]
            minute == 10 -> "十"
            minute < 20 -> "十" + chineseNum[minute % 10]
            minute % 10 == 0 -> chineseNum[minute / 10] + "十"
            else -> chineseNum[minute / 10] + "十" + chineseNum[minute % 10]
        }
    }

    private fun numberToChinese(num: Int): String {
        return if (num <= 10) chineseNum[num] else toChineseMinute(num)
    }

    private fun toEnglishNumber(num: Int): String {
        return when {
            num == 0 -> "o'clock"
            num < 20 -> englishNum[num]
            else -> {
                val ten = num / 10
                val one = num % 10
                if (one == 0) {
                    englishTens[ten]
                } else {
                    "${englishTens[ten]}-${englishNum[one]}"
                }
            }
        }
    }
}
