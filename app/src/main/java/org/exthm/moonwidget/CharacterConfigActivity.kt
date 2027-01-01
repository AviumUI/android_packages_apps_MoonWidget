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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import org.exthm.moonwidget.ui.MoonWidgetScaffold
import org.exthm.moonwidget.ui.MoonWidgetTheme
import org.exthm.moonwidget.ui.WidgetBottomActionBar
import org.exthm.moonwidget.ui.WidgetCardGroup
import org.exthm.moonwidget.ui.WidgetCardPosition
import org.exthm.moonwidget.ui.WidgetSectionHeader
import org.exthm.moonwidget.ui.WidgetSegmentedCard

class CharacterConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    private val hairColors = listOf(
        Color.parseColor("#8D6E63"),
        Color.parseColor("#212121"),
        Color.parseColor("#FFEB3B"),
        Color.parseColor("#00BCD4"),
        Color.parseColor("#F44336"),
    )
    private val bowColors = listOf(
        Color.parseColor("#E91E63"),
        Color.parseColor("#3F51B5"),
        Color.parseColor("#4CAF50"),
        Color.parseColor("#9C27B0"),
        Color.parseColor("#FF9800"),
    )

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

        val prefs = WidgetPrefs.forWidget(this, appWidgetId)
        val initialHair = prefs.getInt("hair_color", hairColors.first())
        val initialBow = prefs.getInt("bow_color", bowColors.first())

        setContent {
            MoonWidgetTheme {
                WidgetConfigScreen(
                    hairColorOptions = hairColors,
                    bowColorOptions = bowColors,
                    initialHairColor = initialHair,
                    initialBowColor = initialBow,
                    onBack = { finish() },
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

@Composable
fun WidgetConfigScreen(
    hairColorOptions: List<Int>,
    bowColorOptions: List<Int>,
    initialHairColor: Int = hairColorOptions.first(),
    initialBowColor: Int = bowColorOptions.first(),
    onBack: () -> Unit = {},
    onSaveClick: (hairColor: Int, bowColor: Int) -> Unit,
) {
    var hairColor by remember { mutableStateOf(initialHairColor) }
    var bowColor by remember { mutableStateOf(initialBowColor) }

    MoonWidgetScaffold(
        title = stringResource(R.string.config_title),
        onBack = onBack,
        bottomBar = {
            WidgetBottomActionBar(
                label = stringResource(R.string.save),
                onClick = { onSaveClick(hairColor, bowColor) },
            )
        },
    ) { innerPadding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceBright,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WidgetPreview(
                        hairColor = hairColor,
                        bowColor = bowColor,
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .aspectRatio(1f),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.config_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            WidgetSectionHeader(title = stringResource(R.string.color))

            WidgetCardGroup {
                ColorSettingItem(
                    title = stringResource(R.string.toufa),
                    colorOptions = hairColorOptions,
                    selectedColor = hairColor,
                    onColorSelected = { hairColor = it },
                    position = WidgetCardPosition.First,
                )
                ColorSettingItem(
                    title = stringResource(R.string.hudiejie),
                    colorOptions = bowColorOptions,
                    selectedColor = bowColor,
                    onColorSelected = { bowColor = it },
                    position = WidgetCardPosition.Last,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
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

    Box(
        modifier = modifier.clip(RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center,
    ) {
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
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ColorSettingItem(
    title: String,
    colorOptions: List<Int>,
    selectedColor: Int,
    onColorSelected: (Int) -> Unit,
    position: WidgetCardPosition = WidgetCardPosition.Single,
    modifier: Modifier = Modifier,
) {
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    WidgetSegmentedCard(
        position = position,
        modifier = modifier,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            colorOptions.forEach { color ->
                val isSelected = color == selectedColor
                val swatchColor = androidx.compose.ui.graphics.Color(color)
                val swatchSize by animateDpAsState(
                    targetValue = if (isSelected) 44.dp else 36.dp,
                    animationSpec = spatialSpec,
                    label = "swatchSize",
                )
                Box(
                    modifier = Modifier
                        .size(swatchSize)
                        .clip(CircleShape)
                        .background(color = swatchColor)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = CircleShape,
                        )
                        .clickable { onColorSelected(color) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (swatchColor.luminance() > 0.5f) {
                                MaterialTheme.colorScheme.scrim
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

fun createColoredBitmap(context: Context, drawableId: Int, color: Int): Bitmap? {
    val drawable = ContextCompat.getDrawable(context, drawableId) ?: return null

    val width = (drawable.intrinsicWidth).coerceAtMost(512)
    val height = (drawable.intrinsicHeight).coerceAtMost(512)
    if (width <= 0 || height <= 0) return null

    val wrappedDrawable = DrawableCompat.wrap(drawable).mutate()
    wrappedDrawable.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    wrappedDrawable.setBounds(0, 0, canvas.width, canvas.height)
    wrappedDrawable.draw(canvas)
    return bitmap
}
