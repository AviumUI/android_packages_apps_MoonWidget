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
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlin.math.cos

class MoonPhaseConfigActivity : ComponentActivity() {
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

        val initialShowDetails = WidgetPrefs.forWidget(this, appWidgetId)
            .getBoolean("moon_show_details", true)
        setContent {
            MoonWidgetTheme {
                MoonPhaseConfigScreen(
                    initialShowDetails = initialShowDetails,
                    onCancel = { finish() },
                    onSave = { showDetails ->
                        MoonPhaseWidgetProvider.savePrefs(this, appWidgetId, showDetails)
                        MoonPhaseWidgetProvider.updateAppWidget(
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MoonPhaseConfigScreen(
    initialShowDetails: Boolean,
    onCancel: () -> Unit,
    onSave: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var showDetails by remember { mutableStateOf(initialShowDetails) }
    val info = remember(context) { MoonPhaseUtil.current(context) }
    val moonBitmap = remember(context, info.age) {
        renderMoonPreviewBitmap(context, info.age, 216)
    }

    MoonWidgetConfigScaffold(
        title = stringResource(R.string.moon_phase_config_title),
        subtitle = stringResource(R.string.moon_phase_description),
        onCancel = onCancel,
        onSave = { onSave(showDetails) },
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

            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceBright,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Image(
                        bitmap = moonBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.moon_phase_widget_name),
                        modifier = Modifier.size(84.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.moon_phase_today),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = info.phaseName,
                            style = MaterialTheme.typography.headlineSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        AnimatedVisibility(visible = showDetails) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.moon_phase_illumination, info.illumination),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.moon_phase_next,
                                        info.nextPhaseName,
                                        info.daysToNextPhase,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            MoonSectionLabel(text = stringResource(R.string.moon_phase_display_mode))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val segmentShape = moonGroupedItemShape(moonGroupPositionFor(0, 2))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentShape,
                    color = MaterialTheme.colorScheme.surfaceBright,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.moon_phase_display_mode),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !showDetails,
                                onClick = {
                                    if (showDetails) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        showDetails = false
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                label = { Text(stringResource(R.string.moon_phase_style_compact)) },
                            )
                            SegmentedButton(
                                selected = showDetails,
                                onClick = {
                                    if (!showDetails) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        showDetails = true
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                label = { Text(stringResource(R.string.moon_phase_style_detailed)) },
                            )
                        }
                    }
                }

                val switchShape = moonGroupedItemShape(moonGroupPositionFor(1, 2))
                val interactionSource = remember { MutableInteractionSource() }
                val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(switchShape)
                        .toggleable(
                            value = showDetails,
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            role = Role.Switch,
                            onValueChange = { next ->
                                view.performHapticFeedback(
                                    if (next) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF,
                                )
                                showDetails = next
                            },
                        ),
                    shape = switchShape,
                    color = MaterialTheme.colorScheme.surfaceBright,
                ) {
                    ListItem(
                        modifier = Modifier.defaultMinSize(minHeight = 72.dp),
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.moon_phase_show_details),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = stringResource(R.string.moon_phase_show_details_summary),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingContent = {
                            Switch(
                                checked = showDetails,
                                onCheckedChange = null,
                                interactionSource = interactionSource,
                                thumbContent = {
                                    AnimatedContent(
                                        targetState = showDetails,
                                        transitionSpec = {
                                            (fadeIn(fastEffects) + scaleIn(initialScale = 0.6f, animationSpec = fastSpatial)) togetherWith
                                                (fadeOut(fastEffects) + scaleOut(targetScale = 0.6f, animationSpec = fastSpatial))
                                        },
                                        label = "moonSwitchThumb",
                                    ) { checked ->
                                        Icon(
                                            imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                        )
                                    }
                                },
                            )
                        },
                    )
                }
            }

            MoonSectionLabel(text = stringResource(R.string.moon_phase_astro_info))

            val astroRows = listOf(
                Triple(
                    Icons.Rounded.DarkMode,
                    info.phaseName,
                    stringResource(R.string.moon_phase_illumination, info.illumination),
                ),
                Triple(
                    Icons.Rounded.Today,
                    stringResource(R.string.moon_phase_next, info.nextPhaseName, info.daysToNextPhase),
                    null,
                ),
                Triple(
                    Icons.Rounded.AccessTime,
                    stringResource(R.string.moon_phase_age, info.age),
                    null,
                ),
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                astroRows.forEachIndexed { index, (icon, headline, supporting) ->
                    MoonInfoListItem(
                        icon = icon,
                        headline = headline,
                        supporting = supporting,
                        position = moonGroupPositionFor(index, astroRows.size),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MoonInfoListItem(
    icon: ImageVector,
    headline: String,
    supporting: String?,
    position: MoonGroupPosition,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = moonGroupedItemShape(position),
        color = MaterialTheme.colorScheme.surfaceBright,
    ) {
        ListItem(
            modifier = Modifier.defaultMinSize(minHeight = 72.dp),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            headlineContent = {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            supportingContent = supporting?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

private fun renderMoonPreviewBitmap(context: Context, age: Double, size: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.widget_moon_light)
    }
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.widget_moon_dark)
    }
    val rect = RectF(8f, 8f, size - 8f, size - 8f)
    canvas.drawOval(rect, moonPaint)

    val phase = age / 29.53058867
    val widthScale = cos(2.0 * Math.PI * phase).toFloat()
    val shadowWidth = (rect.width() * abs(widthScale)).coerceAtLeast(2f)
    val shadowRect = RectF(
        rect.centerX() - shadowWidth / 2f,
        rect.top,
        rect.centerX() + shadowWidth / 2f,
        rect.bottom,
    )
    if (phase < 0.5) {
        canvas.drawArc(rect, 90f, 180f, false, shadowPaint)
    } else {
        canvas.drawArc(rect, 270f, 180f, false, shadowPaint)
    }
    val overlayPaint = if (widthScale >= 0f) shadowPaint else moonPaint
    canvas.drawOval(shadowRect, overlayPaint)
    return bitmap
}
