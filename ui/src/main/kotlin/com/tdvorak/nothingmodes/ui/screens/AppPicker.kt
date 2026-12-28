package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.ShizukuCapabilityStatus
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AppTarget
import com.tdvorak.nothingmodes.engine.model.SettingsScreen
import com.tdvorak.nothingmodes.engine.model.targetsApp
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTypedSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.tdvorak.nothingmodes.strings.R as StringsR

private data class InstalledApp(
    val label: String,
    val pkg: String,
    val system: Boolean,
)

/**
 * Package name → user-facing app label, cached per composition.
 * Falls back to the raw package when the app isn't installed.
 */
@Composable
fun rememberAppLabelResolver(): (String) -> String {
    val context = LocalContext.current
    return remember(context) {
        val pm = context.packageManager
        val cache = mutableMapOf<String, String>()
        val resolver: (String) -> String = { pkg ->
            cache.getOrPut(pkg) {
                runCatching {
                    val info =
                        if (android.os.Build.VERSION.SDK_INT >= 33) {
                            pm.getApplicationInfo(pkg, android.content.pm.PackageManager.ApplicationInfoFlags.of(0))
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getApplicationInfo(pkg, 0)
                        }
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg)
            }
        }
        resolver
    }
}

/**
 * Package name → app icon bitmap, cached per composition.
 * Returns null for blank/unknown packages.
 */
@Composable
fun rememberAppIconResolver(): (String) -> androidx.compose.ui.graphics.ImageBitmap? {
    val context = LocalContext.current
    return remember(context) {
        val pm = context.packageManager
        val cache = mutableMapOf<String, androidx.compose.ui.graphics.ImageBitmap?>()
        val resolver: (String) -> androidx.compose.ui.graphics.ImageBitmap? = { pkg ->
            if (pkg.isBlank()) {
                null
            } else {
                cache.getOrPut(pkg) {
                    runCatching {
                        pm.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
                    }.getOrNull()
                }
            }
        }
        resolver
    }
}

internal fun validAppTarget(action: Action, context: Context): Boolean =
    when (action) {
        is Action.ForceStopApp -> AppTarget.canForceStop(action.packageName, context.packageName)
        is Action.OpenSettingsScreen -> !action.screen.targetsApp || AppTarget.valid(action.pkg.orEmpty())
        else -> true
    }

@Composable
internal fun AppSettingsPicker(action: Action.OpenSettingsScreen, update: (Action) -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
        NothingTypedSelector(
            label = stringResource(StringsR.string.cfg_settings_screen),
            selected = action.screen,
            options = SettingsScreen.entries,
            optionLabel = { localizedEnumLabel(context, it) },
            onSelect = { screen -> update(action.copy(screen = screen, pkg = action.pkg.takeIf { screen.targetsApp })) },
        )
        if (action.screen.targetsApp) {
            HelpText(stringResource(StringsR.string.app_settings_background))
            AppPicker(action.pkg.orEmpty(), { update(action.copy(pkg = it)) }, initiallyExpanded = true)
        } else {
            HelpText(stringResource(StringsR.string.cfg_settings_screen_desc))
        }
    }
}

@Composable
fun AppPicker(
    currentPackage: String,
    onPkgChange: (String) -> Unit,
    browserOnly: Boolean = false,
    forceStop: Boolean = false,
    initiallyExpanded: Boolean = false,
) {
    var expanded by rememberSaveable { mutableStateOf((forceStop || initiallyExpanded) && currentPackage.isBlank()) }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
        if (forceStop) ForceStopStatus()
        if (currentPackage.isNotBlank()) {
            val label = rememberAppLabelResolver()(currentPackage)
            AppRow(currentPackage, label, null) { expanded = !expanded }
            if (forceStop && !AppTarget.canForceStop(currentPackage, context.packageName)) {
                HelpText(stringResource(StringsR.string.app_protected))
            } else if (label == currentPackage) {
                HelpText(stringResource(StringsR.string.app_unknown))
            }
            TextButton(onClick = {
                onPkgChange("")
                expanded = true
            }) { Text(stringResource(StringsR.string.action_clear)) }
        } else if (!expanded) {
            NothingPillButton(stringResource(StringsR.string.app_pick_tap_select), { expanded = true })
        }
        if (expanded) {
            AppChoices(null, browserOnly, forceStop) { pkg ->
                if (forceStop) pending = pkg else {
                    onPkgChange(pkg)
                    expanded = false
                }
            }
        }
    }
    pending?.let { pkg ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(StringsR.string.act_title_force_stop)) },
            text = { Text(stringResource(StringsR.string.app_stop_confirm, pkg)) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    expanded = false
                    onPkgChange(pkg)
                }) { Text(stringResource(StringsR.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(StringsR.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun ForceStopStatus() {
    val context = LocalContext.current
    val status by produceState(CapabilitiesCache.peek()?.shizukuStatus, context) {
        value = CapabilitiesCache.refresh(context).shizukuStatus
    }
    val hint = when (status) {
        ShizukuCapabilityStatus.AUTHORIZED -> StringsR.string.settings_shizuku_active
        ShizukuCapabilityStatus.NOT_INSTALLED -> StringsR.string.settings_shizuku_step_install
        ShizukuCapabilityStatus.INSTALLED_NOT_RUNNING -> StringsR.string.settings_shizuku_installed_not_running
        ShizukuCapabilityStatus.RUNNING_NOT_AUTHORIZED -> StringsR.string.settings_shizuku_running_not_auth
        ShizukuCapabilityStatus.UNSUPPORTED -> StringsR.string.settings_shizuku_too_old
        else -> StringsR.string.detail_loading
    }
    HelpText(stringResource(hint))
    if (status != ShizukuCapabilityStatus.AUTHORIZED) HelpText(stringResource(StringsR.string.app_stop_bridge))
}

@Composable
fun MultiAppPicker(currentPackages: List<String>, onChange: (List<String>) -> Unit) {
    val selected = currentPackages.toSet()
    Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
        if (selected.isNotEmpty()) {
            Text(pluralStringResource(StringsR.plurals.app_pick_n_apps, selected.size, selected.size))
            Text(selected.joinToString(), style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = { onChange(emptyList()) }) { Text(stringResource(StringsR.string.action_clear)) }
        }
        AppChoices(selected) { pkg ->
            onChange(if (pkg in selected) currentPackages - pkg else currentPackages + pkg)
        }
    }
}

@Suppress("DEPRECATION")
private fun PackageManager.visibleApps(browserOnly: Boolean): List<InstalledApp> {
    val apps = if (browserOnly) {
        queryIntentActivities(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")), 0)
            .map { it.activityInfo.applicationInfo }
    } else {
        getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS)
    }
    return apps.distinctBy { it.packageName }.map { info ->
        InstalledApp(
            runCatching { info.loadLabel(this).toString() }.getOrDefault(info.packageName),
            info.packageName,
            info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0,
        )
    }.sortedBy { it.label.lowercase() }
}

@Composable
private fun AppChoices(
    selected: Set<String>?,
    browserOnly: Boolean = false,
    forceStop: Boolean = false,
    choose: (String) -> Unit,
) {
    val context = LocalContext.current
    var manual by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(0) }
    val apps by produceState<List<InstalledApp>?>(null, browserOnly, context) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.packageManager.visibleApps(browserOnly) }.getOrDefault(emptyList())
        }
    }
    val pkg = query.trim()
    val filters = listOf(StringsR.string.action_all, StringsR.string.cat_apps, StringsR.string.app_system)
    if (!browserOnly) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs)) {
            filters.forEachIndexed { index, label ->
                FilterChip(
                    selected = !manual && filter == index,
                    onClick = {
                        manual = false
                        filter = index
                    },
                    label = { Text(stringResource(label)) },
                )
            }
            FilterChip(
                selected = manual,
                onClick = { manual = !manual },
                label = { Text(stringResource(StringsR.string.app_manual)) },
            )
        }
    }
    NothingInput(
        value = query,
        onValueChange = { query = it },
        label = stringResource(if (manual) StringsR.string.cfg_pkg_name else StringsR.string.app_search_package),
        placeholder = stringResource(if (manual) StringsR.string.trig_ph_pkg else StringsR.string.app_pick_search_ph),
    )
    if (manual) {
        val match = apps?.find { it.pkg == pkg }
        when {
            pkg.isEmpty() -> Unit
            !AppTarget.valid(pkg) -> HelpText(stringResource(StringsR.string.app_invalid))
            forceStop && !AppTarget.canForceStop(pkg, context.packageName) -> HelpText(stringResource(StringsR.string.app_protected))
            else -> {
                if (match == null && apps != null) HelpText(stringResource(StringsR.string.app_unknown))
                val label = match?.label ?: stringResource(StringsR.string.action_add)
                AppRow(pkg, label, selected?.contains(pkg)) {
                    choose(pkg)
                    if (selected != null) query = ""
                }
            }
        }
        return
    }
    val results = remember(pkg, filter, apps) {
        apps.orEmpty().filter {
            (filter == 0 || it.system == (filter == 2)) &&
                (it.label.contains(pkg, true) || it.pkg.contains(pkg, true))
        }
    }
    if (results.isEmpty()) {
        HelpText(stringResource(if (apps == null) StringsR.string.detail_loading else StringsR.string.app_empty))
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
        verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
    ) {
        items(results, key = { it.pkg }) { app ->
            val blocked = forceStop && !AppTarget.canForceStop(app.pkg, context.packageName)
            AppRow(app.pkg, app.label, selected?.contains(app.pkg), blocked) { choose(app.pkg) }
        }
    }
}

@Composable
private fun AppRow(pkg: String, label: String, checked: Boolean?, blocked: Boolean = false, onClick: () -> Unit) {
    val pm = LocalContext.current.packageManager
    val icon by produceState<ImageBitmap?>(null, pkg) {
        value = null
        value = withContext(Dispatchers.IO) {
            runCatching { pm.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()
        }
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = NothingShapes.input,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().clickable(enabled = !blocked, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(NothingSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
        ) {
            if (checked != null) Checkbox(checked, onCheckedChange = null)
            icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(36.dp)) }
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                if (pkg != label) Text(pkg, style = MaterialTheme.typography.labelSmall, fontFamily = NothingFonts.mono())
                if (blocked) Text(stringResource(StringsR.string.app_protected), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
