/*
 *
 * Copyright (C) 2025-2026 The AviumUI Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 *
 */

package org.exthm.moonwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

class CountdownConfigActivity : ComponentActivity() {
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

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
                    onCancel = { finish() },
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

private data class QuickDatePreset(
    val labelRes: Int,
    val offsetDays: Long,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CountdownConfigScreen(
    initialTitle: String,
    initialDate: LocalDate,
    onCancel: () -> Unit,
    onSave: (String, LocalDate) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var year by remember { mutableStateOf(initialDate.year.toString()) }
    var month by remember { mutableStateOf(initialDate.monthValue.toString()) }
    var day by remember { mutableStateOf(initialDate.dayOfMonth.toString()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedDate = remember(year, month, day) { parseDateOrNull(year, month, day) }
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val today = remember { LocalDate.now() }

    val applyLocalDate: (LocalDate) -> Unit = { date ->
        year = date.year.toString()
        month = date.monthValue.toString()
        day = date.dayOfMonth.toString()
    }

    val quickPresets = remember {
        listOf(
            QuickDatePreset(R.string.countdown_preset_week, 7L),
            QuickDatePreset(R.string.countdown_preset_month, 30L),
            QuickDatePreset(R.string.countdown_preset_hundred, 100L),
        )
    }

    MoonWidgetConfigScaffold(
        title = stringResource(R.string.countdown_config_title),
        subtitle = stringResource(R.string.countdown_description),
        onCancel = onCancel,
        onSave = { parsedDate?.let { onSave(title, it) } },
        saveEnabled = parsedDate != null,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MoonSectionLabel(text = stringResource(R.string.config_preview_label))

            CountdownPreviewCard(
                title = title.ifBlank { stringResource(R.string.countdown_default_title) },
                targetDate = parsedDate,
                today = today,
                dateFormatter = dateFormatter,
            )

            MoonSectionLabel(text = stringResource(R.string.countdown_title_label))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 72.dp),
                shape = moonGroupedItemShape(MoonGroupPosition.SINGLE),
                color = MaterialTheme.colorScheme.surfaceBright,
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.countdown_title_label)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                    },
                    trailingIcon = {
                        if (title.isNotEmpty()) {
                            IconButton(onClick = { title = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                )
            }

            MoonSectionLabel(text = stringResource(R.string.countdown_pick_date))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val pickerRowShape = moonGroupedItemShape(moonGroupPositionFor(0, 2))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(pickerRowShape)
                        .clickable { showDatePicker = true },
                    shape = pickerRowShape,
                    color = MaterialTheme.colorScheme.surfaceBright,
                ) {
                    ListItem(
                        modifier = Modifier.defaultMinSize(minHeight = 72.dp),
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.countdown_pick_date),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = if (parsedDate != null) {
                                    stringResource(
                                        R.string.countdown_target_date,
                                        parsedDate.format(dateFormatter),
                                    )
                                } else {
                                    stringResource(R.string.countdown_invalid_date)
                                },
                                color = if (parsedDate != null) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                            )
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                }

                val manualRowShape = moonGroupedItemShape(moonGroupPositionFor(1, 2))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = manualRowShape,
                    color = MaterialTheme.colorScheme.surfaceBright,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.countdown_manual_input),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            NumberField(
                                value = year,
                                onValueChange = { year = it },
                                label = stringResource(R.string.countdown_year),
                                isError = parsedDate == null,
                                maxDigits = 4,
                                modifier = Modifier.weight(1.3f),
                            )
                            NumberField(
                                value = month,
                                onValueChange = { month = it },
                                label = stringResource(R.string.countdown_month),
                                isError = parsedDate == null,
                                maxDigits = 2,
                                modifier = Modifier.weight(1f),
                            )
                            NumberField(
                                value = day,
                                onValueChange = { day = it },
                                label = stringResource(R.string.countdown_day),
                                isError = parsedDate == null,
                                maxDigits = 2,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        AnimatedVisibility(visible = parsedDate == null) {
                            Text(
                                text = stringResource(R.string.countdown_invalid_date),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            MoonSectionLabel(text = stringResource(R.string.countdown_quick_presets))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                quickPresets.forEachIndexed { index, preset ->
                    val presetDate = today.plusDays(preset.offsetDays)
                    val checked = parsedDate == presetDate
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        quickPresets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    TonalToggleButton(
                        checked = checked,
                        onCheckedChange = { applyLocalDate(presetDate) },
                        shapes = shapes,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(preset.labelRes),
                            maxLines = 1,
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
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
        )
        val datePickerColors = DatePickerDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            shape = RoundedCornerShape(28.dp),
            colors = datePickerColors,
            confirmButton = {
                Button(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            applyLocalDate(picked)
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
            DatePicker(
                state = datePickerState,
                colors = datePickerColors,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CountdownPreviewCard(
    title: String,
    targetDate: LocalDate?,
    today: LocalDate,
    dateFormatter: DateTimeFormatter,
) {
    val daysText = if (targetDate != null) {
        val days = ChronoUnit.DAYS.between(today, targetDate).toInt()
        when {
            days > 0 -> stringResource(R.string.countdown_days_left, days)
            days < 0 -> stringResource(R.string.countdown_days_since, -days)
            else -> stringResource(R.string.countdown_today)
        }
    } else {
        "--"
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceBright,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Event,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = daysText,
                style = MaterialTheme.typography.displaySmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (targetDate != null) {
                Text(
                    text = stringResource(
                        R.string.countdown_target_date,
                        targetDate.format(dateFormatter),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean,
    maxDigits: Int,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit).take(maxDigits)) },
        label = { Text(label) },
        singleLine = true,
        isError = isError,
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
