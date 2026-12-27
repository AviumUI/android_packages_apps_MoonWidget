/*
 *
 * Copyright (C) 2025-2026 The AviumUI Project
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

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import java.util.Calendar
import androidx.compose.ui.graphics.Color as ComposeColor

class CharacterConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    private val hairColors = listOf(
        Color.parseColor("#8D6E63"), // Brown
        Color.parseColor("#212121"), // Black
        Color.parseColor("#FFEB3B"), // Yellow
        Color.parseColor("#00BCD4"), // Cyan
        Color.parseColor("#F44336"), // Red
    )
    private val bowColors = listOf(
        Color.parseColor("#E91E63"), // Pink
        Color.parseColor("#3F51B5"), // Blue
        Color.parseColor("#4CAF50"), // Green
        Color.parseColor("#9C27B0"), // Purple
        Color.parseColor("#FF9800"), // Orange
    )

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

        val prefs = WidgetPrefs.forWidget(this, appWidgetId)
        val initialHair = prefs.getInt("hair_color", hairColors.first())
        val initialBow = prefs.getInt("bow_color", bowColors.first())

        setContent {
            MoonWidgetTheme {
                WidgetConfigScreen(
                    initialHairColor = initialHair,
                    initialBowColor = initialBow,
                    hairColorOptions = hairColors,
                    bowColorOptions = bowColors,
                    onCancel = { finish() },
                    onSaveClick = { hairColor, bowColor ->
                        saveColorPrefs(this, appWidgetId, hairColor, bowColor)
                        val appWidgetManager = AppWidgetManager.getInstance(this)
                        CharacterWidgetProvider.updateAppWidget(this, appWidgetManager, appWidgetId)
                        finishWidgetConfiguration(appWidgetId)
                    },
                )
            }
        }
    }

    private fun saveColorPrefs(context: Context, appWidgetId: Int, hair: Int, bow: Int) {
        val prefs = context.getSharedPreferences("WidgetPrefs_$appWidgetId", Context.MODE_PRIVATE).edit()
        prefs.putInt("hair_color", hair)
        prefs.putInt("bow_color", bow)
        prefs.apply()
    }
}

private enum class CustomColorTarget {
    HAIR,
    BOW,
}

private data class CharacterStylePreset(
    val labelRes: Int,
    val hairColor: Int,
    val bowColor: Int,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WidgetConfigScreen(
    initialHairColor: Int,
    initialBowColor: Int,
    hairColorOptions: List<Int>,
    bowColorOptions: List<Int>,
    onCancel: () -> Unit,
    onSaveClick: (hairColor: Int, bowColor: Int) -> Unit,
) {
    var hairColor by remember { mutableIntStateOf(initialHairColor) }
    var bowColor by remember { mutableIntStateOf(initialBowColor) }
    var customPickerTarget by remember { mutableStateOf<CustomColorTarget?>(null) }

    val presets = remember(hairColorOptions, bowColorOptions) {
        listOf(
            CharacterStylePreset(
                labelRes = R.string.character_preset_classic,
                hairColor = hairColorOptions[0],
                bowColor = bowColorOptions[0],
            ),
            CharacterStylePreset(
                labelRes = R.string.character_preset_midnight,
                hairColor = hairColorOptions[1],
                bowColor = bowColorOptions[1],
            ),
            CharacterStylePreset(
                labelRes = R.string.character_preset_mint,
                hairColor = hairColorOptions[3],
                bowColor = bowColorOptions[2],
            ),
        )
    }

    MoonWidgetConfigScaffold(
        title = stringResource(id = R.string.config_title),
        subtitle = stringResource(id = R.string.config_hint),
        onCancel = onCancel,
        onSave = { onSaveClick(hairColor, bowColor) },
        actions = {
            FilledTonalIconButton(
                onClick = {
                    hairColor = hairColorOptions.first()
                    bowColor = bowColorOptions.first()
                },
                shapes = IconButtonDefaults.shapes(
                    shape = IconButtonDefaults.smallRoundShape,
                    pressedShape = IconButtonDefaults.smallPressedShape,
                ),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.config_reset_default),
                )
            }
        },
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
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceBright,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    WidgetPreview(
                        hairColor = hairColor,
                        bowColor = bowColor,
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .aspectRatio(1f),
                    )
                }
            }

            MoonSectionLabel(text = stringResource(R.string.config_style_preset))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                presets.forEachIndexed { index, preset ->
                    val checked = hairColor == preset.hairColor && bowColor == preset.bowColor
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    TonalToggleButton(
                        checked = checked,
                        onCheckedChange = {
                            hairColor = preset.hairColor
                            bowColor = preset.bowColor
                        },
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

            MoonSectionLabel(text = stringResource(R.string.color))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ColorSettingItem(
                    title = stringResource(R.string.toufa),
                    icon = Icons.Rounded.Face,
                    colorOptions = hairColorOptions,
                    selectedColor = hairColor,
                    position = moonGroupPositionFor(0, 2),
                    onColorSelected = { hairColor = it },
                    onOpenCustomPicker = { customPickerTarget = CustomColorTarget.HAIR },
                )

                ColorSettingItem(
                    title = stringResource(R.string.hudiejie),
                    icon = Icons.Rounded.AutoAwesome,
                    colorOptions = bowColorOptions,
                    selectedColor = bowColor,
                    position = moonGroupPositionFor(1, 2),
                    onColorSelected = { bowColor = it },
                    onOpenCustomPicker = { customPickerTarget = CustomColorTarget.BOW },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    customPickerTarget?.let { target ->
        val sheetTitle = when (target) {
            CustomColorTarget.HAIR -> stringResource(R.string.toufa)
            CustomColorTarget.BOW -> stringResource(R.string.hudiejie)
        }
        val currentColor = when (target) {
            CustomColorTarget.HAIR -> hairColor
            CustomColorTarget.BOW -> bowColor
        }
        CustomColorBottomSheet(
            title = sheetTitle,
            initialColor = currentColor,
            onDismiss = { customPickerTarget = null },
            onApply = { picked ->
                when (target) {
                    CustomColorTarget.HAIR -> hairColor = picked
                    CustomColorTarget.BOW -> bowColor = picked
                }
                customPickerTarget = null
            },
        )
    }
}

@Composable
fun WidgetPreview(
    hairColor: Int,
    bowColor: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val hairBitmap = remember(hairColor) {
        createColoredBitmap(context, R.drawable.toufa, hairColor)
    }
    val bowBitmap = remember(bowColor) {
        createColoredBitmap(context, R.drawable.hudiejie, bowColor)
    }
    val greetingText = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> context.getString(R.string.character_morning)
            in 12..17 -> context.getString(R.string.character_afternoon)
            in 18..22 -> context.getString(R.string.character_evening)
            else -> context.getString(R.string.character_night)
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.mianbu),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
            bowBitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = stringResource(R.string.character_preview_bow),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            hairBitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = stringResource(R.string.character_preview_hair),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Image(
                painter = painterResource(R.drawable.yanjin),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )

            Surface(
                modifier = Modifier.align(Alignment.BottomCenter),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Text(
                    text = greetingText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ColorSettingItem(
    title: String,
    icon: ImageVector,
    colorOptions: List<Int>,
    selectedColor: Int,
    position: MoonGroupPosition,
    onColorSelected: (Int) -> Unit,
    onOpenCustomPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = moonGroupedItemShape(position)
    val isCustomSelected = selectedColor !in colorOptions

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceBright,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                modifier = Modifier.defaultMinSize(minHeight = 72.dp),
                colors = ListItemDefaults.colors(containerColor = ComposeColor.Transparent),
                leadingContent = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                headlineContent = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                },
                supportingContent = {
                    Text(
                        text = String.format("#%06X", 0xFFFFFF and selectedColor),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingContent = {
                    FilledTonalIconButton(
                        onClick = onOpenCustomPicker,
                        shapes = IconButtonDefaults.shapes(
                            shape = IconButtonDefaults.smallRoundShape,
                            pressedShape = IconButtonDefaults.smallPressedShape,
                        ),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isCustomSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            contentColor = if (isCustomSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        ),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ColorLens,
                            contentDescription = stringResource(R.string.config_custom_color),
                        )
                    }
                },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                colorOptions.forEach { colorInt ->
                    val isSelected = colorInt == selectedColor
                    val swatchSize by animateDpAsState(
                        targetValue = if (isSelected) 44.dp else 36.dp,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "swatchSize",
                    )
                    val swatchColor = ComposeColor(colorInt)
                    val checkTint = if (swatchColor.luminance() > 0.55f) {
                        ComposeColor.Black
                    } else {
                        ComposeColor.White
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(swatchSize)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 3.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = CircleShape,
                                        )
                                    } else {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape,
                                        )
                                    }
                                )
                                .clickable { onColorSelected(colorInt) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = checkTint,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CustomColorBottomSheet(
    title: String,
    initialColor: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var red by remember(initialColor) { mutableIntStateOf(Color.red(initialColor)) }
    var green by remember(initialColor) { mutableIntStateOf(Color.green(initialColor)) }
    var blue by remember(initialColor) { mutableIntStateOf(Color.blue(initialColor)) }

    val combinedInt = Color.rgb(red, green, blue)
    val animatedPreviewColor by animateColorAsState(
        targetValue = ComposeColor(combinedInt),
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "customColorPreview",
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    color = animatedPreviewColor,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = if (animatedPreviewColor.luminance() > 0.55f) {
                                ComposeColor.Black
                            } else {
                                ComposeColor.White
                            },
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                    )
                    Text(
                        text = String.format("#%06X", 0xFFFFFF and combinedInt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            RgbSliderRow(
                label = stringResource(R.string.config_color_red),
                value = red,
                accentColor = ComposeColor(0xFFE53935),
                onValueChange = { red = it },
            )
            RgbSliderRow(
                label = stringResource(R.string.config_color_green),
                value = green,
                accentColor = ComposeColor(0xFF43A047),
                onValueChange = { green = it },
            )
            RgbSliderRow(
                label = stringResource(R.string.config_color_blue),
                value = blue,
                accentColor = ComposeColor(0xFF1E88E5),
                onValueChange = { blue = it },
            )

            Button(
                onClick = { onApply(combinedInt) },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.done),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                )
            }
        }
    }
}

@Composable
private fun RgbSliderRow(
    label: String,
    value: Int,
    accentColor: ComposeColor,
    onValueChange: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
            ),
        )
    }
}

fun createColoredBitmap(context: Context, drawableId: Int, color: Int): Bitmap? {
    val drawable = ContextCompat.getDrawable(context, drawableId) ?: return null

    val width = drawable.intrinsicWidth.coerceAtMost(512)
    val height = drawable.intrinsicHeight.coerceAtMost(512)
    if (width <= 0 || height <= 0) return null

    val wrappedDrawable = DrawableCompat.wrap(drawable).mutate()
    wrappedDrawable.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    wrappedDrawable.setBounds(0, 0, canvas.width, canvas.height)
    wrappedDrawable.draw(canvas)
    return bitmap
}
