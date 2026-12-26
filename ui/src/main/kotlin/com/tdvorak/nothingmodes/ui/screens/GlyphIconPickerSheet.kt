package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.ui.platform.LocalResources
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.tdvorak.nothingmodes.data.community.CommunityApi
import com.tdvorak.nothingmodes.nothing.CustomGlyphStore
import com.tdvorak.nothingmodes.nothing.GlyphFrameCodec
import com.tdvorak.nothingmodes.nothing.GlyphIconLibrary
import com.tdvorak.nothingmodes.nothing.GlyphMuseumPresets
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingRedDot
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.ThemeManager
import kotlinx.coroutines.launch

private sealed class IconOption {
    abstract val key: String
    abstract val title: String
    abstract fun subtitle(context: Context): String

    data class Preset(
        val info: GlyphMuseumPresets.Info,
    ) : IconOption() {
        override val key: String get() = info.key
        override val title: String get() = info.title
        override fun subtitle(context: Context): String =
            buildString {
                append(context.getString(StringsR.string.glyph_prev_museum))
                info.author?.let { append(" · $it") }
                append(" · ${info.gridSize}×${info.gridSize}")
                if (info.frameCount > 1) {
                    append(" · ")
                    append(context.resources.getQuantityString(StringsR.plurals.glyph_pick_n_frames, info.frameCount, info.frameCount))
                }
            }
    }

    /** A bundled icon from [GlyphIconLibrary] — rendered on-device, no emoji shown. */
    data class Standard(
        override val key: String,
    ) : IconOption() {
        override val title: String
            get() = key.replace('_', ' ').replaceFirstChar { it.uppercase() }
        override fun subtitle(context: Context): String = context.getString(StringsR.string.glyph_pick_standard)
    }

    data class Custom(
        override val key: String,
    ) : IconOption() {
        override val title: String get() = key
        override fun subtitle(context: Context): String = context.getString(StringsR.string.glyph_pick_custom)
    }

    /** A glyph published on the community library — imported on first use. */
    data class Community(
        val item: CommunityApi.LibraryItem,
    ) : IconOption() {
        override val key: String get() = "community:${item.id}"
        override val title: String get() = item.title
        override fun subtitle(context: Context): String =
            buildString {
                append(context.getString(StringsR.string.glyph_pick_community_prefix, item.handle))
                if (item.summary.isNotBlank()) append(" · ").append(item.summary)
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlyphIconPickerDialog(
    initial: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    var importingId by remember { mutableStateOf<String?>(null) }

    var options by remember { mutableStateOf(emptyList<IconOption>()) }
    LaunchedEffect(Unit) {
        val presets = GlyphMuseumPresets(context).infos().map { IconOption.Preset(it) }
        val custom = CustomGlyphStore(context).names().map { IconOption.Custom(it) }
        val community =
            runCatching { CommunityApi.list(type = "glyph") }
                .getOrDefault(emptyList())
                .map { IconOption.Community(it) }
        val standard = GlyphIconLibrary.names.map { IconOption.Standard(it) }
        options = presets + custom + community + standard
    }

    val filtered =
        remember(query, options) {
            if (query.isBlank()) {
                options
            } else {
                options.filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.subtitle(context).contains(query, ignoreCase = true) ||
                        it.key.contains(query, ignoreCase = true)
                }
            }
        }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = NothingShapes.input,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            tonalElevation = 0.dp,
            modifier =
                Modifier
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 560.dp)
                    .padding(NothingSpacing.md),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(NothingSpacing.md),
            ) {
                Text(
                    text = stringResource(StringsR.string.glyph_pick_choose_icon),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.sans(),
                )

                Spacer(modifier = Modifier.height(NothingSpacing.md))

                NothingInput(
                    value = query,
                    onValueChange = { query = it },
                    label = stringResource(StringsR.string.action_search),
                    placeholder = stringResource(StringsR.string.glyph_pick_search_ph),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(NothingSpacing.sm))

                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(filtered, key = { it.key }) { option ->
                        GlyphIconRow(
                            option = option,
                            selected = selected == option.key,
                            busy = importingId == option.key,
                            onClick = {
                                when (option) {
                                    is IconOption.Community -> {
                                        if (importingId != null) return@GlyphIconRow
                                        importingId = option.key
                                        scope.launch {
                                            val stored =
                                                runCatching {
                                                    // Seed-fallback items carry
                                                    // the payload inline — no fetch.
                                                    val payload =
                                                        option.item.payload
                                                            ?: CommunityApi.fetchItem(option.item.id)
                                                    CustomGlyphStore(context)
                                                        .import(payload.toString(), option.item.title)
                                                }.getOrNull()
                                            importingId = null
                                            if (stored != null) {
                                                selected = option.key
                                                onSelect(stored)
                                            }
                                        }
                                    }
                                    else -> {
                                        selected = option.key
                                        onSelect(option.key)
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlyphIconRow(
    option: IconOption,
    selected: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .alpha(if (busy) 0.5f else 1f)
                .clickable(onClick = onClick)
                .padding(horizontal = NothingSpacing.md, vertical = NothingSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Every option previews as the real matrix frame — what you see is
        // what the hardware lights up.
        val design = remember(option.key) { option.previewDesign(context) }
        if (design != null) {
            GlyphDesignThumbnail(
                design = design,
                modifier = Modifier.padding(end = NothingSpacing.sm).height(36.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = NothingFonts.sans(),
            )
            Text(
                text = if (busy) stringResource(StringsR.string.glyph_pick_importing) else option.subtitle(context),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        }
        if (selected) {
            NothingRedDot(size = 6f)
        }
    }
}

/** Decode the first frame of [this] option into a thumbnail design. */
private fun IconOption.previewDesign(context: Context): GlyphFrameCodec.Design? =
    when (this) {
        is IconOption.Preset -> GlyphMuseumPresets(context).design(info.key)
        is IconOption.Custom -> CustomGlyphStore(context).design(key)
        is IconOption.Community -> glyphPreviewFromJson(item.preview)
        is IconOption.Standard ->
            GlyphIconLibrary.frameFor(key)?.let { pixels ->
                GlyphFrameCodec.Design(
                    version = 1,
                    gridSize = GlyphIconLibrary.SIZE,
                    frames = listOf(GlyphFrameCodec.Frame(pixels, null)),
                    author = null,
                    postId = null,
                    url = null,
                )
            }
    }

/** A readable title for [key] across bundled presets, standard icons, and custom glyphs. */
@Composable
fun glyphIconTitle(
    context: Context = LocalContext.current,
    key: String,
): String =
    remember(key) {
        GlyphMuseumPresets(context).info(key)?.title
            ?: key.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

/** Field that opens the full glyph icon/preset picker. */
@Composable
fun GlyphIconField(
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val title = glyphIconTitle(context, value)
    val subtitle =
        remember(value, context, resources) {
            GlyphMuseumPresets(context).info(value)?.let {
                resources.getString(
                    StringsR.string.glyph_pick_museum_author,
                    it.author ?: resources.getString(StringsR.string.state_unknown),
                )
            }
                ?: resources.getString(if (value in GlyphIconLibrary.names) StringsR.string.glyph_pick_standard else StringsR.string.glyph_pick_custom_glyph)
        }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(StringsR.string.glyph_pick_icon_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.padding(bottom = NothingSpacing.xs),
        )
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = NothingShapes.input,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NothingSpacing.md, vertical = NothingSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = NothingFonts.mono(),
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                }
                Text(
                    text = stringResource(StringsR.string.glyph_pick_open_bracket),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }
    }
}
