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
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.exthm.moonwidget.ui.MoonWidgetScaffold
import org.exthm.moonwidget.ui.MoonWidgetTheme
import org.exthm.moonwidget.ui.WidgetBottomActionBar
import org.exthm.moonwidget.ui.WidgetCardGroup
import org.exthm.moonwidget.ui.WidgetCardPosition
import org.exthm.moonwidget.ui.WidgetSectionHeader
import org.exthm.moonwidget.ui.WidgetSwitchCard

class MoonPhaseConfigActivity : ComponentActivity() {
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

        val initialShowDetails = WidgetPrefs.forWidget(this, appWidgetId)
            .getBoolean("moon_show_details", true)
        setContent {
            MoonWidgetTheme {
                MoonPhaseConfigScreen(
                    initialShowDetails = initialShowDetails,
                    onBack = { finish() },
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
    onBack: () -> Unit = {},
    onSave: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val moonInfo = remember(context) { MoonPhaseUtil.current(context) }
    var showDetails by remember { mutableStateOf(initialShowDetails) }

    MoonWidgetScaffold(
        title = stringResource(R.string.moon_phase_config_title),
        onBack = onBack,
        bottomBar = {
            WidgetBottomActionBar(
                label = stringResource(R.string.save),
                onClick = { onSave(showDetails) },
            )
        },
    ) { innerPadding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceBright,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.moon_phase_today),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = moonInfo.phaseName,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        AnimatedVisibility(visible = showDetails) {
                            Column {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(
                                        R.string.moon_phase_illumination,
                                        moonInfo.illumination,
                                    ) + " · " + stringResource(
                                        R.string.moon_phase_next,
                                        moonInfo.nextPhaseName,
                                        moonInfo.daysToNextPhase,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            WidgetSectionHeader(title = stringResource(R.string.moon_phase_options_section))

            WidgetCardGroup {
                WidgetSwitchCard(
                    title = stringResource(R.string.moon_phase_show_details),
                    summary = stringResource(R.string.moon_phase_description),
                    checked = showDetails,
                    onCheckedChange = { showDetails = it },
                    position = WidgetCardPosition.Single,
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
