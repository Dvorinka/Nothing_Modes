package com.tdvorak.nothingmodes.ui.screens
import com.tdvorak.nothingmodes.strings.AppLinks

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosureDialog
import com.tdvorak.nothingmodes.ui.components.SpecialAccess
import com.tdvorak.nothingmodes.ui.components.specialAccessDisclosure
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.data.crash.CrashReporting
import com.tdvorak.nothingmodes.shizuku.ShizukuGateway
import com.tdvorak.nothingmodes.shizuku.ShizukuGatewayStatus
import com.tdvorak.nothingmodes.ui.util.openSystemSettings
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingRedDot
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import android.provider.Settings as AndroidSettings

@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        private val shizukuGateway: ShizukuGateway,
    ) : ViewModel() {
        private val _capabilities = MutableStateFlow<DeviceCapabilities?>(null)
        val capabilities: StateFlow<DeviceCapabilities?> = _capabilities.asStateFlow()

        private val _shizukuStatus = MutableStateFlow(ShizukuGatewayStatus.NOT_INSTALLED)
        val shizukuStatus: StateFlow<ShizukuGatewayStatus> = _shizukuStatus.asStateFlow()

        fun detect(context: android.content.Context) {
            CapabilitiesCache.peek()?.let { _capabilities.value = it }
            viewModelScope.launch {
                _capabilities.value = CapabilitiesCache.refresh(context)
                _shizukuStatus.value = shizukuGateway.status()
            }
        }

        fun requestShizukuPermission() {
            viewModelScope.launch {
                shizukuGateway.requestPermission(rationaleShown = true)
                _shizukuStatus.value = shizukuGateway.status()
            }
        }
    }

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    onGuide: () -> Unit = {},
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val caps by viewModel.capabilities.collectAsState()
    val shizukuStatus by viewModel.shizukuStatus.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Re-detect capabilities every time the screen resumes so permission
    // grants done in system settings are reflected immediately.
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.detect(context)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { _ -> viewModel.detect(context) }
    var showLocationDisclosure by remember { mutableStateOf(false) }
    var setupPrompt by remember { mutableStateOf<SpecialAccess?>(null) }
    var optionalSetupOpen by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NothingSpacing.md),
        ) {
            // Hero - Doto headline, vast gap to content
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = NothingSpacing.xxxl),
            ) {
                NothingRedDot(size = 6f)
                Spacer(modifier = Modifier.width(NothingSpacing.xs))
                Text(
                    text = stringResource(StringsR.string.onb_eyebrow),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
            Text(
                text = stringResource(StringsR.string.app_name),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = NothingFonts.doto(),
                modifier = Modifier.padding(top = NothingSpacing.xs),
            )
            Text(
                text = stringResource(StringsR.string.onb_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = NothingSpacing.sm),
            )

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.onb_new_here))
            NothingCard {
                NothingListRow(
                    title = stringResource(StringsR.string.onb_how_modes_work),
                    subtitle = stringResource(StringsR.string.onb_how_modes_work_sub),
                    subtitleMaxLines = 3,
                    onClick = onGuide,
                    trailing = {
                        NothingCompactPillButton(
                            text = stringResource(StringsR.string.action_open),
                            active = true,
                            onClick = onGuide,
                        )
                    },
                )
            }

            // Vast gap - new context
            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.onb_reliable_modes))
            Text(
                text = stringResource(StringsR.string.onb_reliable_modes_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = NothingSpacing.sm),
            )

            caps?.let { capabilities ->
                NothingCardLarge {
                    OnboardingStep(
                        step = 1,
                        title = stringResource(StringsR.string.perm_health_exact_alarms),
                        description = stringResource(StringsR.string.onb_step_exact_alarm_desc),
                        done = capabilities.hasExactAlarm,
                        onAction = { setupPrompt = SpecialAccess.EXACT_ALARM },
                    )
                    OnboardingStep(
                        step = 2,
                        title = stringResource(StringsR.string.disc_battery_opt_title),
                        description = stringResource(StringsR.string.onb_step_battery_desc),
                        done = isIgnoringBatteryOptimizations(context),
                        onAction = { setupPrompt = SpecialAccess.BATTERY_OPTIMIZATION },
                    )
                }

                Spacer(modifier = Modifier.height(NothingSpacing.md))

                NothingCard {
                    NothingListRow(
                        title = stringResource(StringsR.string.onb_optional_perms),
                        subtitle = stringResource(StringsR.string.onb_optional_perms_sub),
                        subtitleMaxLines = Int.MAX_VALUE,
                        onClick = { optionalSetupOpen = !optionalSetupOpen },
                        trailing = {
                            NothingCompactPillButton(
                                text = stringResource(if (optionalSetupOpen) StringsR.string.onb_hide else StringsR.string.onb_show),
                                active = optionalSetupOpen,
                                onClick = { optionalSetupOpen = !optionalSetupOpen },
                            )
                        },
                    )

                    if (optionalSetupOpen) {
                        OnboardingStep(
                            step = 3,
                            title = stringResource(StringsR.string.onb_write_settings_title),
                            description = stringResource(StringsR.string.onb_write_settings_desc),
                            done = capabilities.hasWriteSettings,
                            onAction = { setupPrompt = SpecialAccess.WRITE_SETTINGS },
                        )
                        OnboardingStep(
                            step = 4,
                            title = stringResource(StringsR.string.onb_notif_policy_title),
                            description = stringResource(StringsR.string.onb_notif_policy_desc),
                            done = capabilities.hasNotificationPolicyAccess,
                            onAction = { setupPrompt = SpecialAccess.NOTIFICATION_POLICY },
                        )
                        OnboardingStep(
                            step = 5,
                            title = stringResource(StringsR.string.onb_notif_access_title),
                            description = stringResource(StringsR.string.onb_notif_access_desc),
                            done = capabilities.hasNotificationListenerAccess,
                            onAction = { setupPrompt = SpecialAccess.NOTIFICATION_LISTENER },
                        )
                        OnboardingStep(
                            step = 6,
                            title = stringResource(StringsR.string.perm_health_usage),
                            description = stringResource(StringsR.string.onb_usage_access_desc),
                            done = capabilities.hasUsageAccess,
                            onAction = { setupPrompt = SpecialAccess.USAGE_ACCESS },
                        )
                        OnboardingStep(
                            step = 7,
                            title = stringResource(StringsR.string.perm_health_location),
                            description = stringResource(StringsR.string.onb_location_desc),
                            done = capabilities.hasLocationPermission,
                            onAction = {
                                showLocationDisclosure = true
                            },
                        )

                        if (capabilities.isNothingDevice) {
                            OnboardingStep(
                                step = 8,
                                title = stringResource(StringsR.string.cat_glyph),
                                description =
                                    stringResource(
                                        StringsR.string.onb_glyph_status,
                                        stringResource(if (capabilities.hasGlyphLightStripe) StringsR.string.onb_available else StringsR.string.onb_unavailable),
                                        stringResource(if (capabilities.hasGlyphMatrix) StringsR.string.onb_available else StringsR.string.onb_unavailable),
                                    ),
                                done = capabilities.hasGlyphLightStripe || capabilities.hasGlyphMatrix,
                                onAction = {},
                            )
                        }

                        OnboardingStep(
                            step = if (capabilities.isNothingDevice) 9 else 8,
                            title = stringResource(StringsR.string.onb_shizuku_title),
                            description =
                                stringResource(
                                    when (shizukuStatus) {
                                        ShizukuGatewayStatus.NOT_INSTALLED -> StringsR.string.onb_shizuku_not_installed
                                        ShizukuGatewayStatus.INSTALLED_NOT_RUNNING -> StringsR.string.onb_shizuku_not_running
                                        ShizukuGatewayStatus.RUNNING_NOT_AUTHORIZED -> StringsR.string.onb_shizuku_not_auth
                                        ShizukuGatewayStatus.AUTHORIZED -> StringsR.string.onb_shizuku_auth
                                        ShizukuGatewayStatus.UNSUPPORTED -> StringsR.string.onb_shizuku_unsupported
                                    },
                                ),
                            done = shizukuStatus == ShizukuGatewayStatus.AUTHORIZED,
                            onAction = {
                                when (shizukuStatus) {
                                    ShizukuGatewayStatus.NOT_INSTALLED,
                                    ShizukuGatewayStatus.UNSUPPORTED,
                                    -> {
                                        val market =
                                            Intent(Intent.ACTION_VIEW, Uri.parse(AppLinks.marketUri(AppLinks.SHIZUKU_PACKAGE)))
                                        runCatching { context.startActivity(market) }.onFailure {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(
                                                        Intent.ACTION_VIEW,
                                                        Uri.parse(AppLinks.playStoreUrl(AppLinks.SHIZUKU_PACKAGE)),
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                    ShizukuGatewayStatus.INSTALLED_NOT_RUNNING ->
                                        runCatching {
                                            context.packageManager
                                                .getLaunchIntentForPackage(AppLinks.SHIZUKU_PACKAGE)
                                                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                ?.let(context::startActivity)
                                        }
                                    else -> viewModel.requestShizukuPermission()
                                }
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.onb_privacy))
            NothingCard {
                val crashEnabled by CrashReporting.enabled.collectAsState()
                NothingListRow(
                    title = stringResource(StringsR.string.onb_crash_title),
                    subtitle = stringResource(StringsR.string.onb_crash_sub),
                    subtitleMaxLines = Int.MAX_VALUE,
                    trailing = {
                        NothingToggle(
                            checked = crashEnabled,
                            onCheckedChange = { CrashReporting.setEnabled(it) },
                        )
                    },
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))
            NothingPillButton(
                text = stringResource(StringsR.string.onb_get_started),
                onClick = onComplete,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = NothingSpacing.lg),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
        }

        setupPrompt?.let { access ->
            val copy = specialAccessDisclosure(access, context)
            PermissionDisclosureDialog(
                title = copy.title,
                body = copy.body,
                onConfirm = {
                    setupPrompt = null
                    val intent =
                        when (access) {
                            SpecialAccess.WRITE_SETTINGS ->
                                Intent(AndroidSettings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            SpecialAccess.NOTIFICATION_POLICY ->
                                Intent(AndroidSettings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                            SpecialAccess.NOTIFICATION_LISTENER ->
                                Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            SpecialAccess.USAGE_ACCESS ->
                                Intent(AndroidSettings.ACTION_USAGE_ACCESS_SETTINGS)
                            SpecialAccess.EXACT_ALARM ->
                                Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            SpecialAccess.BATTERY_OPTIMIZATION ->
                                Intent(AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            SpecialAccess.OVERLAY ->
                                Intent(AndroidSettings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                        }
                    openSystemSettings(context, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                },
                onDismiss = { setupPrompt = null },
            )
        }

        if (showLocationDisclosure) {
            PermissionDisclosureDialog(
                title = stringResource(StringsR.string.onb_location_disc_title),
                body = stringResource(StringsR.string.onb_location_disc_body),
                onConfirm = {
                    showLocationDisclosure = false
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                },
                onDismiss = { showLocationDisclosure = false },
            )
        }
    }
}

private fun isIgnoringBatteryOptimizations(context: android.content.Context): Boolean {
    val powerManager = context.getSystemService(PowerManager::class.java) ?: return false
    return runCatching { powerManager.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
}

@Composable
private fun OnboardingStep(
    step: Int,
    title: String,
    description: String,
    done: Boolean,
    onAction: () -> Unit,
) {
    NothingListRow(
        title = title,
        subtitle = description,
        subtitleMaxLines = Int.MAX_VALUE,
        onClick = onAction,
        leading = {
            NothingIconCircle(size = 40f) {
                Text(
                    text = String.format("%02d", step),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        },
        trailing = {
            if (done) {
                Text(
                    text = stringResource(StringsR.string.onb_done),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = NothingFonts.mono(),
                )
            } else {
                NothingCompactPillButton(
                    text = stringResource(StringsR.string.onb_grant),
                    active = true,
                    onClick = onAction,
                )
            }
        },
    )
}
