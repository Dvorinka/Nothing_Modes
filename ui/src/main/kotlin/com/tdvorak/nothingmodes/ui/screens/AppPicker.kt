package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import android.content.pm.ResolveInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing

private data class InstalledApp(
    val label: String,
    val pkg: String,
    val resolveInfo: ResolveInfo,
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

@Composable
fun AppPicker(
    currentPackage: String,
    onPkgChange: (String) -> Unit,
    browserOnly: Boolean = false,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showList by remember { mutableStateOf(false) }

    val installedApps =
        remember(browserOnly) {
            runCatching {
                val pm = context.packageManager
                val intent =
                    if (browserOnly) {
                        android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                            data = android.net.Uri.parse("https://")
                        }
                    } else {
                        android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
                        }
                    }
                pm
                    .queryIntentActivities(intent, 0)
                    .map { ri ->
                        InstalledApp(
                            label = ri.loadLabel(pm).toString(),
                            pkg = ri.activityInfo.packageName,
                            resolveInfo = ri,
                        )
                    }.distinctBy { it.pkg }
                    .sortedBy { it.label.lowercase() }
            }.getOrDefault(emptyList())
        }

    val filteredApps =
        remember(searchQuery, installedApps) {
            if (searchQuery.isBlank()) {
                installedApps
            } else {
                installedApps.filter {
                    it.label.contains(searchQuery, ignoreCase = true) ||
                        it.pkg.contains(searchQuery, ignoreCase = true)
                }
            }
        }

    val selectedApp = installedApps.find { it.pkg == currentPackage }
    val selectedLabel = selectedApp?.label ?: currentPackage
    val selectedIcon =
        remember(selectedApp?.pkg) {
            selectedApp?.let {
                runCatching { it.resolveInfo.loadIcon(context.packageManager)?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
            }
        }

    Column {
        Text(
            text = stringResource(StringsR.string.app_pick_selected),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = NothingShapes.input,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { showList = !showList },
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(NothingSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
            ) {
                if (selectedIcon != null) {
                    Image(
                        bitmap = selectedIcon,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text(
                    text = selectedLabel.ifBlank { stringResource(StringsR.string.app_pick_tap_select) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.mono(),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (showList) stringResource(StringsR.string.cal_pick_close_bracket) else stringResource(StringsR.string.cal_pick_open_bracket),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }

        if (showList) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = stringResource(StringsR.string.action_search),
                placeholder = stringResource(StringsR.string.app_pick_search_ph),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
            ) {
                items(filteredApps, key = { it.pkg }) { app ->
                    val icon =
                        remember(app.pkg) {
                            runCatching {
                                app.resolveInfo
                                    .loadIcon(context.packageManager)
                                    ?.toBitmap(96, 96)
                                    ?.asImageBitmap()
                            }.getOrNull()
                        }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = NothingShapes.input,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPkgChange(app.pkg)
                                    showList = false
                                    searchQuery = ""
                                },
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(NothingSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            if (app.pkg == currentPackage) {
                                Box(
                                    modifier =
                                        Modifier
                                            .width(2.dp)
                                            .height(20.dp)
                                            .background(NothingColors.accent),
                                )
                            }
                            if (icon != null) {
                                Image(
                                    bitmap = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp),
                                )
                            } else {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(32.dp)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFamily = NothingFonts.mono(),
                                )
                                Text(
                                    text = app.pkg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = NothingFonts.mono(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MultiAppPicker(
    currentPackages: List<String>,
    onChange: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val selected = remember(currentPackages) { currentPackages.toSortedSet() }

    val installedApps =
        remember {
            runCatching {
                val pm = context.packageManager
                val mainIntent =
                    android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                        addCategory(android.content.Intent.CATEGORY_LAUNCHER)
                    }
                pm
                    .queryIntentActivities(mainIntent, 0)
                    .map { ri ->
                        InstalledApp(
                            label = ri.loadLabel(pm).toString(),
                            pkg = ri.activityInfo.packageName,
                            resolveInfo = ri,
                        )
                    }.distinctBy { it.pkg }
                    .sortedBy { it.label.lowercase() }
            }.getOrDefault(emptyList())
        }

    val filteredApps =
        remember(searchQuery, installedApps) {
            if (searchQuery.isBlank()) {
                installedApps
            } else {
                installedApps.filter {
                    it.label.contains(searchQuery, ignoreCase = true) ||
                        it.pkg.contains(searchQuery, ignoreCase = true)
                }
            }
        }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(StringsR.string.app_pick_selected_apps),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            if (selected.isNotEmpty()) {
                NothingPillButton(
                    text = stringResource(StringsR.string.action_clear),
                    onClick = { onChange(emptyList()) },
                )
            }
        }
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = NothingShapes.input,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(NothingSpacing.md),
        ) {
            Text(
                text =
                    if (selected.isEmpty()) {
                        stringResource(StringsR.string.app_pick_tap_below)
                    } else {
                        pluralStringResource(StringsR.plurals.app_pick_n_apps, selected.size, selected.size)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = NothingFonts.mono(),
                modifier = Modifier.padding(NothingSpacing.md),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = stringResource(StringsR.string.action_search),
            placeholder = stringResource(StringsR.string.app_pick_search_ph),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
        ) {
            items(filteredApps, key = { it.pkg }) { app ->
                val isSelected = app.pkg in selected
                val icon =
                    remember(app.pkg) {
                        runCatching {
                            app.resolveInfo
                                .loadIcon(context.packageManager)
                                ?.toBitmap(96, 96)
                                ?.asImageBitmap()
                        }.getOrNull()
                    }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = NothingShapes.input,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next =
                                    if (isSelected) {
                                        selected - app.pkg
                                    } else {
                                        selected + app.pkg
                                    }
                                onChange(next.toList())
                            },
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(NothingSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = null,
                        )
                        if (icon != null) {
                            Image(
                                bitmap = icon,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                            )
                        } else {
                            Box(
                                modifier =
                                    Modifier
                                        .size(40.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = NothingFonts.mono(),
                            )
                            Text(
                                text = app.pkg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                    }
                }
            }
        }
    }
}
