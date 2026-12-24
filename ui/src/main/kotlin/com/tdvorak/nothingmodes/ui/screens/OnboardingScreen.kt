package com.tdvorak.nothingmodes.ui.screens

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
                    text = "NOTHING MODES 3.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
            Text(
                text = "Nothing Modes",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = NothingFonts.doto(),
                modifier = Modifier.padding(top = NothingSpacing.xs),
            )
            Text(
                text = "Set up once. Your phone can dim, silence, charge, or change settings automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = NothingSpacing.sm),
            )

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "New Here?")
            NothingCard {
                NothingListRow(
                    title = "How modes work",
                    subtitle = "Plain-language tour: when something happens, what your phone does, and what needs permission.",
                    onClick = onGuide,
                    trailing = {
                        NothingCompactPillButton(
                            text = "Open",
                            active = true,
                            onClick = onGuide,
                        )
                    },
                )
            }

            // Vast gap - new context
            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "Reliable modes")
            Text(
                text = "Only the first two are needed for basic time modes. Optional features stay hidden until you want them.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = NothingSpacing.sm),
            )

            caps?.let { capabilities ->
                NothingCardLarge {
                    OnboardingStep(
                        step = 1,
                        title = "Exact alarms",
                        description = "Time modes start on the minute instead of several minutes late.",
                        done = capabilities.hasExactAlarm,
                        onAction = { setupPrompt = SpecialAccess.EXACT_ALARM },
                    )
                    OnboardingStep(
                        step = 2,
                        title = "Uninterrupted running",
                        description = "Stops Android from delaying or killing modes while the app is closed.",
                        done = isIgnoringBatteryOptimizations(context),
                        onAction = { setupPrompt = SpecialAccess.BATTERY_OPTIMIZATION },
                    )
                }

                Spacer(modifier = Modifier.height(NothingSpacing.md))

                NothingCard {
                    NothingListRow(
                        title = "Optional feature permissions",
                        subtitle = "Brightness, Do Not Disturb, notifications, places, app triggers, Glyph, and Shizuku. Glyph and Light-Stripe editors stay hidden on phones without that hardware.",
                        onClick = { optionalSetupOpen = !optionalSetupOpen },
                        trailing = {
                            NothingCompactPillButton(
                                text = if (optionalSetupOpen) "Hide" else "Show",
                                active = optionalSetupOpen,
                                onClick = { optionalSetupOpen = !optionalSetupOpen },
                            )
                        },
                    )

                    if (optionalSetupOpen) {
                        OnboardingStep(
                            step = 3,
                            title = "Write Settings",
                            description = "Needed for brightness, screen timeout, and display controls.",
                            done = capabilities.hasWriteSettings,
                            onAction = { setupPrompt = SpecialAccess.WRITE_SETTINGS },
                        )
                        OnboardingStep(
                            step = 4,
                            title = "Notification Policy",
                            description = "Needed to silence the phone or restore sound automatically.",
                            done = capabilities.hasNotificationPolicyAccess,
                            onAction = { setupPrompt = SpecialAccess.NOTIFICATION_POLICY },
                        )
                        OnboardingStep(
                            step = 5,
                            title = "Notification Access",
                            description = "Only needed when a mode should react to a notification.",
                            done = capabilities.hasNotificationListenerAccess,
                            onAction = { setupPrompt = SpecialAccess.NOTIFICATION_LISTENER },
                        )
                        OnboardingStep(
                            step = 6,
                            title = "Usage Access",
                            description = "App-opened triggers, plus Ultra Dim auto-pause in secure apps.",
                            done = capabilities.hasUsageAccess,
                            onAction = { setupPrompt = SpecialAccess.USAGE_ACCESS },
                        )
                        OnboardingStep(
                            step = 7,
                            title = "Location",
                            description = "Needed for places, sunrise/sunset, and Wi-Fi network names. Stays on this phone.",
                            done = capabilities.hasLocationPermission,
                            onAction = {
                                showLocationDisclosure = true
                            },
                        )

                        if (capabilities.isNothingDevice) {
                            OnboardingStep(
                                step = 8,
                                title = "Glyph",
                                description = "Stripe: ${if (capabilities.hasGlyphLightStripe) "Available" else "Unavailable"}. Matrix: ${if (capabilities.hasGlyphMatrix) "Available" else "Unavailable"}.",
                                done = capabilities.hasGlyphLightStripe || capabilities.hasGlyphMatrix,
                                onAction = {},
                            )
                        }

                        OnboardingStep(
                            step = if (capabilities.isNothingDevice) 9 else 8,
                            title = "Shizuku (Optional)",
                            description =
                                when (shizukuStatus) {
                                    ShizukuGatewayStatus.NOT_INSTALLED ->
                                        "Shizuku is a free companion app that lets Nothing Modes change settings Android normally blocks - dark mode, mobile data, and more. Optional; skip if you don't need those."
                                    ShizukuGatewayStatus.INSTALLED_NOT_RUNNING -> "Installed - open Shizuku and tap Start in it first."
                                    ShizukuGatewayStatus.RUNNING_NOT_AUTHORIZED -> "Running - tap to allow Nothing Modes to use it."
                                    ShizukuGatewayStatus.AUTHORIZED -> "Connected - system-level actions are available."
                                    ShizukuGatewayStatus.UNSUPPORTED -> "Shizuku is installed but too old - update it first."
                                },
                            done = shizukuStatus == ShizukuGatewayStatus.AUTHORIZED,
                            onAction = {
                                when (shizukuStatus) {
                                    ShizukuGatewayStatus.NOT_INSTALLED,
                                    ShizukuGatewayStatus.UNSUPPORTED,
                                    -> {
                                        val market =
                                            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=moe.shizuku.privileged.api"))
                                        runCatching { context.startActivity(market) }.onFailure {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api"),
                                                ),
                                            )
                                        }
                                    }
                                    ShizukuGatewayStatus.INSTALLED_NOT_RUNNING ->
                                        context.packageManager
                                            .getLaunchIntentForPackage("moe.shizuku.privileged.api")
                                            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            ?.let(context::startActivity)
                                    else -> viewModel.requestShizukuPermission()
                                }
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "Privacy")
            NothingCard {
                val crashEnabled by CrashReporting.enabled.collectAsState()
                NothingListRow(
                    title = "Crash & error reports",
                    subtitle =
                        "Optional - anonymous reports go to the developer's own server, " +
                            "no third-party SDKs. Off unless you turn it on; change anytime in Settings.",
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
                text = "Get Started",
                onClick = onComplete,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = NothingSpacing.lg),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
        }

        setupPrompt?.let { access ->
            val copy = specialAccessDisclosure(access)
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
                title = "Location disclosure",
                body =
                    "Nothing Modes uses your location to run geofence automations when you enter or leave an area you define. " +
                        "This works in the background so your rules fire even when the app is closed. " +
                        "Your location is processed on your device and is never sold, shared, or transmitted.",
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
                    text = "DONE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = NothingFonts.mono(),
                )
            } else {
                NothingCompactPillButton(
                    text = "Grant",
                    active = true,
                    onClick = onAction,
                )
            }
        },
    )
}
