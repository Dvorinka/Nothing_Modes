package com.tdvorak.nothingmodes.quicksettings

import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.res.stringResource
import android.content.Context
import android.os.Bundle
import android.provider.Settings
import com.tdvorak.nothingmodes.strings.AppLocales
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.tdvorak.nothingmodes.capabilities.SdkCompat
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingModesThemeDynamic
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Floating panel for live ultra-dim intensity — opened from the persistent
 * notification. Translucent so the user watches the screen dim as they drag.
 *
 * While paused, the same panel becomes the pause control surface: countdown,
 * stackable add/remove time, resume, and off. Pause presets deliberately stay
 * open so tapping 5 min twice really means 10 min.
 */
class DimAdjustActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocales.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (UltraDimController.isActive) {
            showPanel(UltraDimController.percent)
            return
        }
        // Off — only stay open when a live mode still owns the dimmer.
        val suggested = intent.getIntExtra(EXTRA_SUGGESTED_PERCENT, 0)
        lifecycleScope.launch {
            val engaged = UltraDimNotifier.engagedPercent(this@DimAdjustActivity)
            val startAt =
                when {
                    engaged != null -> engaged
                    suggested > 0 -> suggested
                    else -> {
                        finish()
                        return@launch
                    }
                }
            if (UltraDimController.isActive) {
                // Raced with a show() — let the live level win.
                showPanel(UltraDimController.percent)
            } else {
                showPanel(startAt)
            }
        }
    }

    private fun showPanel(startPercent: Int) {
        setContent { NothingModesThemeDynamic { DimAdjustPanel(startPercent) } }
    }

    @Composable
    private fun DimAdjustPanel(startPercent: Int) {
        var percent by remember { mutableIntStateOf(startPercent.coerceIn(5, 95)) }
        var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
        val scrimInteraction = remember { MutableInteractionSource() }
        val cardInteraction = remember { MutableInteractionSource() }
        var shieldTick by remember { mutableIntStateOf(0) }
        var fallbackEnabled by remember { mutableStateOf(UltraDimController.brightnessFallbackEnabled(this@DimAdjustActivity)) }
        val maxPanelHeight = LocalConfiguration.current.screenHeightDp.dp * 0.82f

        LaunchedEffect(Unit) {
            while (true) {
                delay(1_000)
                nowMillis = System.currentTimeMillis()
            }
        }

        fun refresh() {
            nowMillis = System.currentTimeMillis()
        }

        val paused = UltraDimController.isTimedPauseActive
        val pausedIndefinitely = UltraDimController.isPausedIndefinitely
        val active = UltraDimController.isActive
        val secureHidden = UltraDimController.isInteractionPaused && !paused
        val pauseRemaining = UltraDimController.pauseRemainingMillis(nowMillis)
        val pauseEndsAt = UltraDimController.timedPauseEndsAtMillis

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = scrimInteraction, indication = null) { finish() },
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .heightIn(max = maxPanelHeight)
                        // Consume taps so the scrim doesn't close the panel.
                        .clickable(interactionSource = cardInteraction, indication = null) {},
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier =
                        Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = stringResource(StringsR.string.ui_ultra_dim),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                    Spacer(modifier = Modifier.height(NothingSpacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    ) {
                        Text(
                            text = stringResource(StringsR.string.cfg_n_percent, percent),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = NothingFonts.mono(),
                        )
                        Slider(
                            value = percent.toFloat(),
                            onValueChange = { v ->
                                percent = v.toInt().coerceIn(5, 95)
                                if (UltraDimController.isActive) {
                                    UltraDimController.adjustTo(this@DimAdjustActivity, percent)
                                }
                            },
                            valueRange = 5f..95f,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    when {
                        paused -> {
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            Text(
                                text =
                                    if (pausedIndefinitely) {
                                        stringResource(StringsR.string.dim_paused_until_on)
                                    } else {
                                        stringResource(StringsR.string.dim_paused_left, formatRemaining(pauseRemaining))
                                    },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontFamily = NothingFonts.mono(),
                            )
                            if (!pausedIndefinitely) {
                                pauseEndsAt?.let {
                                    Text(
                                        text = stringResource(StringsR.string.dim_back_at, formatClock(it), percent),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PauseAdjustButton(stringResource(StringsR.string.dim_minus_5m), -5, ::refresh, Modifier.weight(1f))
                                    PauseAdjustButton(stringResource(StringsR.string.dim_minus_1m), -1, ::refresh, Modifier.weight(1f))
                                    PauseAdjustButton(stringResource(StringsR.string.dim_plus_1m), 1, ::refresh, Modifier.weight(1f))
                                    PauseAdjustButton(stringResource(StringsR.string.dim_plus_5m), 5, ::refresh, Modifier.weight(1f))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = {
                                        UltraDimController.resumePause(this@DimAdjustActivity)
                                        refresh()
                                    },
                                ) {
                                    Text(stringResource(StringsR.string.dim_resume_now))
                                }
                                TextButton(
                                    onClick = {
                                        UltraDimController.hide(this@DimAdjustActivity)
                                        finish()
                                    },
                                ) {
                                    Text(stringResource(StringsR.string.dim_turn_off))
                                }
                            }
                        }

                        active -> {
                            if (secureHidden) {
                                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                                Text(
                                    text = stringResource(StringsR.string.dim_secure_hidden),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            Text(
                                text = stringResource(StringsR.string.dim_pause_stack),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PauseButton(stringResource(StringsR.string.cfg_n_min, 1), 1, ::refresh)
                                PauseButton(stringResource(StringsR.string.cfg_n_min, 5), 5, ::refresh)
                                PauseButton(stringResource(StringsR.string.cfg_n_min, 15), 15, ::refresh)
                                PauseIndefiniteButton(stringResource(StringsR.string.dim_pause_until_on), ::refresh)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val baseline = UltraDimController.baselinePercent
                                TextButton(
                                    onClick = {
                                        UltraDimController.resetToBaseline(this@DimAdjustActivity)
                                        percent = UltraDimController.baselinePercent.coerceIn(5, 95)
                                        refresh()
                                    },
                                    enabled = baseline > 0 && baseline != UltraDimController.percent,
                                ) {
                                    Text(stringResource(StringsR.string.dim_reset_to, baseline))
                                }
                                TextButton(
                                    onClick = {
                                        UltraDimController.hide(this@DimAdjustActivity)
                                        finish()
                                    },
                                ) {
                                    Text(stringResource(StringsR.string.dim_turn_off))
                                }
                            }
                        }

                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = {
                                        UltraDimController.show(this@DimAdjustActivity, percent)
                                        finish()
                                    },
                                ) {
                                    Text(stringResource(StringsR.string.dim_turn_on, percent))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(NothingSpacing.md))
                    Text(
                        text = stringResource(StringsR.string.dim_app_shield_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                    val shieldPackages = remember(shieldTick) { UltraDimController.shieldPackages(this@DimAdjustActivity).sorted() }
                    val lastPkg = remember(shieldTick) { UltraDimController.lastForegroundPackage }
                    val activity = this@DimAdjustActivity
                    if (shieldPackages.isEmpty()) {
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                        Text(
                            text = stringResource(StringsR.string.dim_app_shield_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        shieldPackages.forEach { pkg ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = packageLabel(activity, pkg),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = {
                                        UltraDimController.removeShieldPackage(activity, pkg)
                                        shieldTick++
                                        refresh()
                                    },
                                ) {
                                    Text(stringResource(StringsR.string.dim_app_shield_remove))
                                }
                            }
                        }
                    }
                    if (lastPkg != null) {
                        val lastLabel = remember(shieldTick, lastPkg) { packageLabel(activity, lastPkg) }
                        val alreadyShielded = remember(shieldTick, lastPkg) { UltraDimController.isShieldedPackage(activity, lastPkg) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(StringsR.string.dim_app_shield_last_app, lastLabel),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    UltraDimController.addShieldPackage(activity, lastPkg)
                                    shieldTick++
                                    refresh()
                                },
                                enabled = !alreadyShielded,
                            ) {
                                Text(stringResource(StringsR.string.dim_app_shield_add))
                            }
                        }
                    }
                    Text(
                        text = stringResource(StringsR.string.dim_app_shield_system_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!SdkCompat.hasUsageAccess(activity) && !UltraDimController.hasTrustedHost) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(StringsR.string.dim_shield_usage_needed),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    runCatching {
                                        activity.startActivity(
                                            android.content.Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                },
                            ) {
                                Text(stringResource(StringsR.string.dim_shield_usage_grant))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(StringsR.string.dim_brightness_fallback),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = fallbackEnabled,
                            onCheckedChange = { checked ->
                                fallbackEnabled = checked
                                UltraDimController.setBrightnessFallbackEnabled(activity, checked)
                                refresh()
                            },
                        )
                    }
                    Text(
                        text = stringResource(StringsR.string.dim_brightness_fallback_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (fallbackEnabled && !UltraDimController.canWriteSystemBrightness(activity)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(StringsR.string.dim_brightness_fallback_needs),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    runCatching { activity.startActivity(UltraDimController.writeSettingsPermissionIntent(activity)) }
                                },
                            ) {
                                Text(stringResource(StringsR.string.dim_brightness_fallback_grant))
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun PauseButton(
        label: String,
        minutes: Int,
        refresh: () -> Unit,
    ) {
        TextButton(
            onClick = {
                UltraDimController.pauseFor(this@DimAdjustActivity, minutes * 60_000L)
                refresh()
            },
        ) {
            Text(label)
        }
    }

    @Composable
    private fun PauseIndefiniteButton(
        label: String,
        refresh: () -> Unit,
    ) {
        TextButton(
            onClick = {
                UltraDimController.pauseIndefinitely(this@DimAdjustActivity)
                refresh()
            },
        ) {
            Text(label)
        }
    }

    @Composable
    private fun PauseAdjustButton(
        label: String,
        minutes: Int,
        refresh: () -> Unit,
        modifier: Modifier = Modifier,
    ) {
        NothingCompactPillButton(
            text = label,
            onClick = {
                UltraDimController.adjustPauseBy(this@DimAdjustActivity, minutes * 60_000L)
                refresh()
            },
            modifier = modifier,
        )
    }

    companion object {
        /** Starting slider position when the overlay is currently off. */
        const val EXTRA_SUGGESTED_PERCENT = "suggested_percent"
    }
}

private fun packageLabel(
    context: Context,
    packageName: String,
): String =
    runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)

private fun formatRemaining(ms: Long): String {
    val totalSeconds = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

private fun formatClock(untilMillis: Long): String {
    val zone = java.time.ZoneId.systemDefault()
    val time = java.time.ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(untilMillis), zone)
    val now = java.time.ZonedDateTime.now(zone)
    val hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(time)
    return hm + if (time.toLocalDate() != now.toLocalDate()) " tomorrow" else ""
}
