package com.tdvorak.nothingmodes.ui.screens
import com.tdvorak.nothingmodes.strings.AppLinks

import androidx.compose.ui.platform.LocalResources
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.nothing.GlyphToysBridge
import com.tdvorak.nothingmodes.nothing.NothingGlyphMatrixProvider
import com.tdvorak.nothingmodes.nothing.NothingGlyphProvider
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class GlyphPreviewViewModel
    @Inject
    constructor(
        private val stripeProvider: NothingGlyphProvider,
        private val matrixProvider: NothingGlyphMatrixProvider,
    ) : ViewModel() {
        val glyphAvailable: Boolean
            get() = stripeProvider.isAvailable() || matrixProvider.isAvailable()
    }

@Composable
fun GlyphPreviewScreen(
    onBack: () -> Unit,
    onOpenEditor: () -> Unit = {},
    onOpenMuseum: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    viewModel: GlyphPreviewViewModel = hiltViewModel(),
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val toysBridge = remember { GlyphToysBridge(context) }
    var systemInstalled by remember { mutableStateOf(toysBridge.isGlyphSystemInstalled()) }
    var systemToys by remember { mutableStateOf(toysBridge.listSystemToys()) }
    var activeAodToy by remember { mutableStateOf(toysBridge.activeAodToy()) }
    val capabilities by CapabilitiesCache.current.collectAsState()
    LaunchedEffect(Unit) { runCatching { CapabilitiesCache.refresh(context) } }
    val hasGlyphHardware =
        capabilities?.let { it.hasGlyphLightStripe || it.hasGlyphMatrix }
            ?: viewModel.glyphAvailable

    // Refresh when the user returns from the system Glyph settings.
    val lifecycleOwner = LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer =
            androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    systemInstalled = toysBridge.isGlyphSystemInstalled()
                    systemToys = toysBridge.listSystemToys()
                    activeAodToy = toysBridge.activeAodToy()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(title = stringResource(StringsR.string.screen_glyph_preview), onBack = onBack)
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding =
                PaddingValues(
                    start = NothingSpacing.md,
                    end = NothingSpacing.md,
                    top = NothingSpacing.lg,
                    bottom = NothingSpacing.xxxl,
                ),
        ) {
            if (!hasGlyphHardware) {
                item {
                    NothingSectionHeader(text = stringResource(StringsR.string.glyph_prev_no_hw))
                    NothingCard {
                        Text(
                            text = stringResource(StringsR.string.studio_glyph_hidden_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(StringsR.string.glyph_prev_hidden_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = NothingSpacing.sm),
                        )
                    }
                }
            } else {
            // ── System Glyph Toys integration ──────────────────────────────
            item {
                NothingSectionHeader(text = stringResource(StringsR.string.glyph_prev_toys_system))
                NothingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NothingLabel(text = stringResource(StringsR.string.glyph_prev_system_app))
                        Text(
                            text = stringResource(if (systemInstalled) StringsR.string.glyph_prev_found else StringsR.string.glyph_prev_not_found),
                            style = MaterialTheme.typography.bodyMedium,
                            color =
                                if (systemInstalled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            fontFamily = NothingFonts.mono(),
                        )
                    }

                    // Ownership verdict — Nothing arbitrates the matrix:
                    // exactly one toy can drive the lights at a time.
                    // is_active means "enabled in the carousel", not "on the
                    // lights" — interactive ownership is tracked live.
                    val weOwnMatrix = toysBridge.ownsMatrix()
                    NothingDivider(modifier = Modifier.padding(top = NothingSpacing.md))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = NothingSpacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        NothingLabel(text = stringResource(StringsR.string.studio_matrix_owner))
                        Text(
                            text = stringResource(if (weOwnMatrix) StringsR.string.glyph_prev_owner_nm else StringsR.string.glyph_prev_owner_other),
                            style = MaterialTheme.typography.bodyMedium,
                            color =
                                if (weOwnMatrix) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    NothingColors.accent
                                },
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                    Text(
                        text = stringResource(if (weOwnMatrix) StringsR.string.glyph_prev_owner_nm_body else StringsR.string.glyph_prev_owner_other_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    activeAodToy?.let {
                        Text(
                            text = stringResource(StringsR.string.glyph_prev_aod_toy, it),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(top = NothingSpacing.sm),
                        )
                    }

                    NothingDivider(modifier = Modifier.padding(vertical = NothingSpacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    ) {
                        GlyphLinkButton(
                            stringResource(StringsR.string.glyph_prev_open_settings),
                            Modifier.weight(1f),
                        ) {
                            // Light-stripe devices (e.g. Phone (4a)) have no Glyph
                            // Toys manager; fall back to system Settings, where the
                            // Glyph section lives, instead of a dead-end toast (#78).
                            toysBridge.openToysManager() ||
                                toysBridge.openAodToyPicker() ||
                                openSystemSettings(context)
                        }
                    }
                    if (!systemInstalled) {
                        Text(
                            text = stringResource(StringsR.string.glyph_prev_settings_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(top = NothingSpacing.sm),
                        )
                    }
                    NothingDivider(modifier = Modifier.padding(vertical = NothingSpacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    ) {
                        GlyphLinkButton(
                            stringResource(StringsR.string.glyph_prev_studio),
                            Modifier.weight(1f),
                        ) {
                            onOpenEditor()
                            true
                        }
                        GlyphLinkButton(
                            stringResource(StringsR.string.glyph_prev_museum),
                            Modifier.weight(1f),
                        ) {
                            onOpenMuseum()
                            true
                        }
                    }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(top = NothingSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    ) {
                        GlyphLinkButton(
                            stringResource(StringsR.string.glyph_prev_feature_lib),
                            Modifier.weight(1f),
                        ) {
                            onOpenLibrary()
                            true
                        }
                        GlyphLinkButton(
                            stringResource(StringsR.string.glyph_prev_museum_app),
                            Modifier.weight(1f),
                        ) {
                            openGlyphMuseum(context)
                            true
                        }
                    }
                }
            }

            // ── Device capability summary ───────────────────────────────────
            item {
                Spacer(modifier = Modifier.height(NothingSpacing.md))
                NothingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NothingLabel(text = stringResource(StringsR.string.glyph_prev_output))
                        Text(
                            text = stringResource(if (viewModel.glyphAvailable) StringsR.string.glyph_prev_hw_detected else StringsR.string.glyph_prev_no_hw_device),
                            style = MaterialTheme.typography.bodyMedium,
                            color =
                                if (viewModel.glyphAvailable) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                    Text(
                        text = stringResource(StringsR.string.glyph_prev_output_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = NothingSpacing.sm),
                    )
                }
            }
            }
        }
    }
}

private fun openSystemSettings(context: Context): Boolean {
    val intent =
        Intent(android.provider.Settings.ACTION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { context.startActivity(intent) }.isSuccess
}

private const val GLYPH_MUSEUM_PKG = AppLinks.GLYPH_MUSEUM_ANDROID_PACKAGE

private fun openGlyphMuseum(context: Context) {
    val launch = context.packageManager.getLaunchIntentForPackage(GLYPH_MUSEUM_PKG)
    if (launch != null) {
        context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } else {
        val store =
            Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse(AppLinks.playStoreUrl(GLYPH_MUSEUM_PKG))
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        runCatching { context.startActivity(store) }
    }
}

@Composable
private fun GlyphLinkButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Boolean,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = LocalResources.current
    Box(
        modifier =
            modifier
                .clip(NothingShapes.input)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = NothingSpacing.sm)
                .clickable {
                    if (!onClick()) {
                        Toast
                            .makeText(
                                context,
                                resources.getString(StringsR.string.glyph_prev_unavailable_toast),
                                Toast.LENGTH_SHORT,
                            ).show()
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontFamily = NothingFonts.mono(),
        )
    }
}
