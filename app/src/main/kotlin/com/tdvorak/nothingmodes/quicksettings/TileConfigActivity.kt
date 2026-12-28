package com.tdvorak.nothingmodes.quicksettings

import com.tdvorak.nothingmodes.strings.R as StringsR
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.tdvorak.nothingmodes.strings.AppLocales
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.tdvorak.nothingmodes.automation.widget.WidgetRefreshHelper
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleActions
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleSpec
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleSpecEditorScreen
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleTilePrefs
import com.tdvorak.nothingmodes.quicksettings.cycle.localizedLabel
import com.tdvorak.nothingmodes.ui.theme.NothingModesThemeDynamic
import com.tdvorak.nothingmodes.ui.util.setupEdgeToEdge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Editor for one tile's cycle spec — a custom Quick Settings slot or a
 * built-in tile override. Opened from the Quick settings screen, when the
 * user taps an unconfigured custom tile, or via a tile long-press
 * (QS_TILE_PREFERENCES carries the tile's ComponentName in the extras).
 *
 * A long-press opens the compact [TileQuickEditSheet] so the tile can be
 * edited in place; the full editor stays one tap away.
 */
class TileConfigActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocales.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val key = intent.getStringExtra(EXTRA_KEY) ?: keyForTileComponent()
        if (key.isNullOrBlank()) {
            finish()
            return
        }
        val title = intent.getStringExtra(EXTRA_TITLE) ?: titleFor(key)
        val hasExistingSpec =
            CycleTilePrefs.load(this, key) != null ||
                CycleActions.all.any { CycleTilePrefs.builtinKey(it.id) == key }
        val openQuick =
            hasExistingSpec &&
                (
                    intent.getBooleanExtra(EXTRA_QUICK, false) ||
                        (
                            intent.action == QS_TILE_PREFERENCES_ACTION &&
                                intent.getStringExtra(EXTRA_KEY) == null
                        )
                )
        val addToShade = intent.getBooleanExtra(EXTRA_ADD_TO_SHADE, false)

        setupEdgeToEdge()
        setContent {
            NothingModesThemeDynamic {
                var fullEditor by remember { mutableStateOf(!openQuick) }
                val initial = remember {
                    CycleTilePrefs.load(this@TileConfigActivity, key)
                }
                if (fullEditor) {
                    CycleSpecEditorScreen(
                        title = title,
                        initial = initial,
                        onSave = { spec ->
                            saveAndFinish(key, spec, addToShade)
                        },
                        onBack = { finish() },
                    )
                } else {
                    val action = CycleActions.byId(initial?.actionId ?: defaultActionId(key))
                    if (action == null) {
                        finish()
                    } else {
                        var currentValue by remember { mutableStateOf<String?>(null) }
                        androidx.compose.runtime.LaunchedEffect(action) {
                            currentValue =
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        action.current(this@TileConfigActivity) ?: initial?.steps?.firstOrNull()
                                    }
                                }.getOrNull()
                        }
                        TileQuickEditSheet(
                            title = title,
                            action = action,
                            key = key,
                            currentSpec = initial,
                            currentValue = currentValue,
                            onDismiss = { finish() },
                            onSave = { spec -> saveAndFinish(key, spec, addToShade) },
                            onOpenFullEditor = { fullEditor = true },
                        )
                    }
                }
            }
        }
    }

    private fun saveAndFinish(
        key: String,
        spec: CycleSpec?,
        addToShade: Boolean = false,
    ) {
        CycleTilePrefs.save(this, key, spec)
        WidgetRefreshHelper.refresh(this)
        if (addToShade) {
            val action =
                spec?.let { CycleActions.byId(it.actionId) }
                    ?: CycleActions.byId(defaultActionId(key))
                    ?: CycleActions.screenTimeout
            requestTileAdd(this, key, action)
        }
        // Save is async on disk only; in-memory prefs already updated, so the
        // listening refresh above sees the new spec immediately.
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { CycleTilePrefs.load(this@TileConfigActivity, key) }
            }
            finish()
        }
    }

    /** The ComponentName the system attaches to QS_TILE_PREFERENCES. */
    private fun tileComponent(): ComponentName? =
        IntentCompat.getParcelableExtra(intent, Intent.EXTRA_COMPONENT_NAME, ComponentName::class.java)

    /** Maps a tile service component to its cycle-spec prefs key. */
    private fun keyForTileComponent(): String? =
        when (tileComponent()?.className?.substringAfterLast('.')) {
            "ScreenTimeoutTileService" -> CycleTilePrefs.builtinKey(CycleActions.screenTimeout.id)
            "BrightnessTileService" -> CycleTilePrefs.builtinKey(CycleActions.brightness.id)
            "UltraDimTileService" -> CycleTilePrefs.builtinKey(CycleActions.ultraDim.id)
            else ->
                Regex("""CustomCycleTileService(\d+)""")
                    .matchEntire(tileComponent()?.className?.substringAfterLast('.') ?: "")
                    ?.groupValues
                    ?.get(1)
                    ?.toIntOrNull()
                    ?.takeIf { it in 1..CycleTilePrefs.SLOT_COUNT }
                    ?.let { CycleTilePrefs.tileKey(it) }
        }

    private fun defaultActionId(key: String): String =
        CycleActions
            .all
            .firstOrNull { CycleTilePrefs.builtinKey(it.id) == key }
            ?.id
            ?: Regex("""tile_slot_(\d+)""")
                .matchEntire(key)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull()
                ?.takeIf { it in 1..CycleTilePrefs.SLOT_COUNT }
                ?.let { CycleActions.screenTimeout.id }
            ?: CycleActions.screenTimeout.id

    private fun titleFor(key: String): String =
        CycleActions
            .all
            .firstOrNull { CycleTilePrefs.builtinKey(it.id) == key }
            ?.localizedLabel(this)
            ?: Regex("""tile_slot_(\d+)""")
                .matchEntire(key)
                ?.let { getString(StringsR.string.qs_custom_tile_n, it.groupValues[1].toIntOrNull() ?: 0) }
            ?: getString(StringsR.string.qs_custom_tile_generic)

    companion object {
        private const val QS_TILE_PREFERENCES_ACTION = "android.service.quicksettings.action.QS_TILE_PREFERENCES"
        const val EXTRA_KEY = "key"
        const val EXTRA_TITLE = "title"
        const val EXTRA_QUICK = "quick_edit"
        const val EXTRA_ADD_TO_SHADE = "add_to_shade"
    }
}
