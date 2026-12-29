package com.tdvorak.nothingmodes.quicksettings

import com.tdvorak.nothingmodes.strings.R as StringsR
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.tdvorak.nothingmodes.R
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleActions
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleEngine
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleSpec
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleTilePrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Quick Settings tile for the ultra-dim overlay. Each tap cycles
 * 25% → 50% → 75% → off. Without "display over other apps" the tap opens
 * the system permission page instead.
 */
class UltraDimTileService : TileService() {
    private val steps = intArrayOf(25, 50, 75)

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        if (!UltraDimController.canDim(this)) {
            // NEW_TASK required — TileService is not an Activity context.
            val intent =
                UltraDimController.permissionIntent(this)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
                runCatching { startActivityAndCollapse(intent) }
            }
            return
        }

        if (UltraDimController.isTimedPauseActive) {
            // A paused dimmer is already at the level the user chose; tapping
            // the tile is the escape hatch back to exactly that level.
            UltraDimController.resumePause(this)
            updateTile()
        } else {
            // Same cycle engine as the other tiles so long-press edits
            // (steps, reset, full editor) take effect here too.
            scope.launch {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val key = CycleTilePrefs.builtinKey(CycleActions.ultraDim.id)
                        val spec =
                            CycleTilePrefs.load(this@UltraDimTileService, key)
                                ?: CycleSpec(CycleActions.ultraDim.id, CycleActions.ultraDim.defaultSteps)
                        CycleEngine.advance(this@UltraDimTileService, spec, key)
                    }
                }
                updateTile()
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun formatPauseMinutes(remainingMillis: Long): String =
        ((remainingMillis + 59_999L) / 60_000L).coerceAtLeast(1L).toString()

    private fun updateTile() {
        qsTile?.let { tile ->
            tile.label = getString(StringsR.string.tile_ultra_dim_label)
            tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_ultra_dim)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle =
                    when {
                        !UltraDimController.canDim(this) -> getString(StringsR.string.ud_tile_needs_overlay)
                        UltraDimController.isTimedPauseActive ->
                            if (UltraDimController.isPausedIndefinitely) {
                                getString(StringsR.string.ud_tile_paused_until_on)
                            } else {
                                getString(StringsR.string.ud_tile_paused, formatPauseMinutes(UltraDimController.pauseRemainingMillis()))
                            }
                        UltraDimController.isActive -> getString(StringsR.string.cfg_n_percent, UltraDimController.percent)
                        else -> getString(StringsR.string.state_off)
                    }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                tile.stateDescription = tile.subtitle
            }
            tile.state =
                if (UltraDimController.isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.updateTile()
        }
    }
}
