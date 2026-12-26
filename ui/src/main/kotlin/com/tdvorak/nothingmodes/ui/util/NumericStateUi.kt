package com.tdvorak.nothingmodes.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.Speed
import android.content.Context
import androidx.compose.ui.graphics.vector.ImageVector
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.StateKeys
import com.tdvorak.nothingmodes.strings.R as StringsR

internal data class NumericStateItem(
    val key: String,
    val label: String,
    val unit: String,
    val category: String,
    val icon: ImageVector,
    val defaultValue: Double,
    val defaultOp: CmpOp,
    val labelRes: Int,
    val categoryRes: Int,
)

internal val NUMERIC_STATE_ITEMS: List<NumericStateItem> =
    listOf(
        NumericStateItem(
            StateKeys.BRIGHTNESS,
            "Brightness",
            "0-255",
            "Display",
            Icons.Outlined.BrightnessLow,
            128.0,
            CmpOp.GTE,
            StringsR.string.act_label_brightness,
            StringsR.string.cat_display,
        ),
        NumericStateItem(
            StateKeys.REFRESH_RATE,
            "Refresh rate",
            "Hz",
            "Display",
            Icons.Outlined.Speed,
            60.0,
            CmpOp.GTE,
            StringsR.string.act_label_refresh_rate,
            StringsR.string.cat_display,
        ),
        NumericStateItem(
            StateKeys.SCREEN_TIMEOUT,
            "Screen timeout",
            "ms",
            "Display",
            Icons.Outlined.Bedtime,
            30000.0,
            CmpOp.GTE,
            StringsR.string.act_label_screen_timeout,
            StringsR.string.cat_display,
        ),
    )

internal fun numericStateLabel(
    key: String,
    context: Context? = null,
): String {
    val item = NUMERIC_STATE_ITEMS.find { it.key == key }
    if (item != null) {
        return if (context != null) context.getString(item.labelRes) else item.label
    }
    return key.replace("_", " ").replaceFirstChar { it.uppercase() }
}
