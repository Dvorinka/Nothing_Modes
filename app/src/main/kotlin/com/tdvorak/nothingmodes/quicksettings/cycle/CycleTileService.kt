package com.tdvorak.nothingmodes.quicksettings.cycle

import com.tdvorak.nothingmodes.strings.R as StringsR
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import android.widget.Toast
import com.tdvorak.nothingmodes.capabilities.controllers.ControllerResult
import com.tdvorak.nothingmodes.quicksettings.TileConfigActivity
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Base for tap-to-cycle Quick Settings tiles. Each tap applies the next step
 * of a [CycleSpec] — e.g. screen timeout 30s → 1m → 5m → back to 30s.
 *
 * Built-ins ship a default spec the user can override from the Quick settings
 * screen; the Custom* services hold no default at all and drop into the
 * editor on first tap.
 */
abstract class CycleTileService : TileService() {
    // Without a handler, any throw inside a tile coroutine (e.g. the
    // startActivity NEW_TASK crash on API < 34) propagates to the default
    // handler and kills the whole app process — a tile tap must never do that.
    private val handler = CoroutineExceptionHandler { _, e -> Log.w(TAG, "tile work failed", e) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + handler)

    /** The spec this tile runs. Null = unconfigured custom slot. */
    protected abstract fun spec(): CycleSpec?

    /** Prefs key whose cursor tracks stateless actions; null disables it. */
    protected abstract val storageKey: String?

    /** Which custom slot (1..N) this service is, 0 for built-ins. */
    protected open val slot: Int = 0

    @Volatile
    private var lastError: String? = null

    override fun onStartListening() {
        super.onStartListening()
        scope.launch { updateTile() }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val spec = spec()
            if (spec == null) {
                // Unconfigured slot — drop the user straight into the editor.
                launchAndCollapse(
                    Intent(this@CycleTileService, TileConfigActivity::class.java)
                        .putExtra(TileConfigActivity.EXTRA_KEY, storageKey)
                        .putExtra(TileConfigActivity.EXTRA_TITLE, getString(StringsR.string.qs_custom_tile_n, slot)),
                )
                return@launch
            }
            val action = CycleActions.byId(spec.actionId) ?: return@launch
            action.permissionFix(this@CycleTileService)?.let { fix ->
                launchAndCollapse(fix)
                return@launch
            }
            val advance =
                withContext(Dispatchers.IO) {
                    CycleEngine.advance(this@CycleTileService, spec, storageKey)
                }
            val result = advance.result
            lastError =
                when (result) {
                    is ControllerResult.Failure -> result.reason
                    is ControllerResult.PermissionRequired -> getString(StringsR.string.qs_needs_permission)
                    is ControllerResult.Unsupported -> getString(StringsR.string.ct_not_supported)
                    else -> null
                }
            // Nothing OS hides tile labels — the toast is the only visible
            // confirmation of what the tap set.
            Toast
                .makeText(
                    this@CycleTileService,
                    when (result) {
                        is ControllerResult.Success ->
                            getString(StringsR.string.ct_toast_success, action.localizedLabel(this@CycleTileService), action.describe(this@CycleTileService, advance.applied ?: ""))
                        is ControllerResult.PermissionRequired -> getString(StringsR.string.ct_toast_needs_permission, action.localizedLabel(this@CycleTileService))
                        is ControllerResult.Unsupported -> getString(StringsR.string.ct_toast_unsupported, action.localizedLabel(this@CycleTileService))
                        is ControllerResult.Failure -> getString(StringsR.string.ct_toast_failure, action.localizedLabel(this@CycleTileService), result.reason)
                    },
                    Toast.LENGTH_SHORT,
                ).show()
            updateTile()
        }
    }

    private suspend fun updateTile() {
        val tile = qsTile ?: return
        val spec = spec()
        val action = spec?.let { CycleActions.byId(it.actionId) }
        if (spec == null || action == null) {
            tile.label = getString(StringsR.string.qs_custom_tile_n, slot)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = getString(StringsR.string.ct_tap_setup)
            tile.state = Tile.STATE_INACTIVE
            tile.updateTile()
            return
        }

        tile.label = action.localizedLabel(this)
        tile.icon = Icon.createWithResource(this, action.iconRes)
        val missingPermission = action.permissionFix(this) != null
        val steps =
            if (missingPermission) {
                emptyList()
            } else {
                withContext(Dispatchers.IO) { CycleEngine.steps(this@CycleTileService, spec) }
            }
        val current =
            if (missingPermission) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    action.current(this@CycleTileService) ?: storageKey?.let { CycleTilePrefs.cursor(this@CycleTileService, it) }
                }
            }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle =
                when {
                    missingPermission -> getString(StringsR.string.qs_needs_permission)
                    lastError != null -> getString(StringsR.string.ct_failed)
                    action.showsNext -> {
                        val next = CycleEngine.nextValue(current, steps)
                        if (next != null) getString(StringsR.string.ct_next, action.describe(this, next)) else getString(StringsR.string.ct_nothing_to_run)
                    }
                    current != null -> action.describe(this, current)
                    else -> steps.joinToString(" › ") { action.localizedFormat(this, it) }
                }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tile.stateDescription = tile.subtitle
        }
        tile.state =
            when {
                missingPermission || current == null -> Tile.STATE_INACTIVE
                action.isOn(current) -> Tile.STATE_ACTIVE
                else -> Tile.STATE_INACTIVE
            }
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun launchAndCollapse(intent: Intent) {
        // A TileService is not an Activity context — the pre-34 Intent
        // overload throws AndroidRuntimeException without NEW_TASK.
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

private const val TAG = "CycleTile"

/** Screen timeout cycler — 30s → 1m → 5m by default, steps are editable. */
class ScreenTimeoutTileService : CycleTileService() {
    override val storageKey = CycleTilePrefs.builtinKey(CycleActions.screenTimeout.id)
    override fun spec(): CycleSpec =
        CycleTilePrefs.load(this, storageKey)
            ?: CycleSpec(CycleActions.screenTimeout.id, CycleActions.screenTimeout.defaultSteps)
}

/** Brightness cycler — auto → 25% → 50% → 100% by default, steps editable. */
class BrightnessTileService : CycleTileService() {
    override val storageKey = CycleTilePrefs.builtinKey(CycleActions.brightness.id)
    override fun spec(): CycleSpec =
        CycleTilePrefs.load(this, storageKey)
            ?: CycleSpec(CycleActions.brightness.id, CycleActions.brightness.defaultSteps)
}

/** User-configured cycle slot 1. */
class CustomCycleTileService1 : CycleTileService() {
    override val slot = 1
    override val storageKey = CycleTilePrefs.tileKey(1)
    override fun spec(): CycleSpec? = CycleTilePrefs.load(this, storageKey)
}

/** User-configured cycle slot 2. */
class CustomCycleTileService2 : CycleTileService() {
    override val slot = 2
    override val storageKey = CycleTilePrefs.tileKey(2)
    override fun spec(): CycleSpec? = CycleTilePrefs.load(this, storageKey)
}

/** User-configured cycle slot 3. */
class CustomCycleTileService3 : CycleTileService() {
    override val slot = 3
    override val storageKey = CycleTilePrefs.tileKey(3)
    override fun spec(): CycleSpec? = CycleTilePrefs.load(this, storageKey)
}

/** User-configured cycle slot 4. */
class CustomCycleTileService4 : CycleTileService() {
    override val slot = 4
    override val storageKey = CycleTilePrefs.tileKey(4)
    override fun spec(): CycleSpec? = CycleTilePrefs.load(this, storageKey)
}

/** User-configured cycle slot 5. */
class CustomCycleTileService5 : CycleTileService() {
    override val slot = 5
    override val storageKey = CycleTilePrefs.tileKey(5)
    override fun spec(): CycleSpec? = CycleTilePrefs.load(this, storageKey)
}

/** User-configured cycle slot 6. */
class CustomCycleTileService6 : CycleTileService() {
    override val slot = 6
    override val storageKey = CycleTilePrefs.tileKey(6)
    override fun spec(): CycleSpec? = CycleTilePrefs.load(this, storageKey)
}
