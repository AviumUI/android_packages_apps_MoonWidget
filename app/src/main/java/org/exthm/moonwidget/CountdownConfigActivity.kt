/*
 * Copyright (C) 2025-2026 The AviumUI Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.exthm.moonwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.exthm.moonwidget.ui.MoonWidgetScaffold
import org.exthm.moonwidget.ui.MoonWidgetTheme
import org.exthm.moonwidget.ui.WidgetBottomActionBar
import org.exthm.moonwidget.ui.WidgetCardGroup
import org.exthm.moonwidget.ui.WidgetCardPosition
import org.exthm.moonwidget.ui.WidgetSectionHeader
import org.exthm.moonwidget.ui.WidgetSegmentedCard
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

class CountdownConfigActivity : ComponentActivity() {
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val incomingWidgetId = intent.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (incomingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
            && incomingWidgetId != appWidgetId
        ) {
            setIntent(intent)
            recreate()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val initialTitle = CountdownWidgetProvider.loadTitle(this, appWidgetId)
        val initialDate = CountdownWidgetProvider.loadTargetDate(this, appWidgetId)
        setContent {
            MoonWidgetTheme {
                CountdownConfigScreen(
                    initialTitle = initialTitle,
                    initialDate = initialDate,
                    onBack = { finish() },
                    onSave = { title, targetDate ->
                        CountdownWidgetProvider.savePrefs(this, appWidgetId, title, targetDate)
                        CountdownWidgetProvider.updateAppWidget(
                            this,
                            AppWidgetManager.getInstance(this),
                            appWidgetId,
                        )
                        finishWidgetConfiguration(appWidgetId)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CountdownConfigScreen(
    initialTitle: String,
    initialDate: LocalDate,
    onBack: () -> Unit = {},
    onSave: (String, LocalDate) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var year by remember { mutableStateOf(initialDate.year.toString()) }
    var month by remember { mutableStateOf(initialDate.monthValue.toString()) }
    var day by remember { mutableStateOf(initialDate.dayOfMonth.toString()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedDate = remember(year, month, day) { parseDateOrNull(year, month, day) }
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    MoonWidgetScaffold(
        title = stringResource(R.string.countdown_config_title),
        onBack = onBack,
        bottomBar = {
            WidgetBottomActionBar(
                label = stringResource(R.string.save),
                enabled = parsedDate != null,
                onClick = { parsedDate?.let { onSave(title, it) } },
            )
        },
    ) { innerPadding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            WidgetSectionHeader(title = stringResource(R.string.countdown_details_section))

            WidgetCardGroup {
                WidgetSegmentedCard(position = WidgetCardPosition.First) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.countdown_title_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                WidgetSegmentedCard(
                    position = WidgetCardPosition.Middle,
                    onClick = { showDatePicker = true },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.countdown_pick_date),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = parsedDate?.let {
                                    stringResource(
                                        R.string.countdown_target_date,
                                        it.format(dateFormatter),
                                    )
                                } ?: stringResource(R.string.countdown_invalid_date),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (parsedDate != null) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                WidgetSegmentedCard(position = WidgetCardPosition.Last) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NumberField(
                            value = year,
                            onValueChange = { year = it },
                            label = stringResource(R.string.countdown_year),
                            modifier = Modifier.weight(1.3f),
                        )
                        NumberField(
                            value = month,
                            onValueChange = { month = it },
                            label = stringResource(R.string.countdown_month),
                            modifier = Modifier.weight(1f),
                        )
                        NumberField(
                            value = day,
                            onValueChange = { day = it },
                            label = stringResource(R.string.countdown_day),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (parsedDate == null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.countdown_invalid_date),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(parsedDate, initialDate) {
            val candidate = parsedDate ?: initialDate
            val safeYear = candidate.year.coerceIn(
                DatePickerDefaults.YearRange.first,
                DatePickerDefaults.YearRange.last,
            )
            val clampedDate = candidate.withYear(safeYear)
            clampedDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            shape = RoundedCornerShape(28.dp),
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            confirmButton = {
                Button(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            year = picked.year.toString()
                            month = picked.monthValue.toString()
                            day = picked.dayOfMonth.toString()
                        }
                        showDatePicker = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.done))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDatePicker = false },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit).take(4)) },
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
private fun parseDateOrNull(year: String, month: String, day: String): LocalDate? {
    return try {
        val y = year.toInt()
        if (y !in DatePickerDefaults.YearRange) return null
        LocalDate.of(y, month.toInt(), day.toInt())
    } catch (_: NumberFormatException) {
        null
    } catch (_: DateTimeException) {
        null
    }
}
