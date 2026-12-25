package com.tdvorak.nothingmodes.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiTethering
import android.content.Context
import androidx.compose.ui.graphics.vector.ImageVector
import com.tdvorak.nothingmodes.engine.model.StateKeys
import com.tdvorak.nothingmodes.strings.R as StringsR

internal data class BooleanStateItem(
    val key: String,
    val label: String,
    val category: String,
    val icon: ImageVector,
    val labelRes: Int,
    val categoryRes: Int,
)

internal val BOOLEAN_STATE_ITEMS: List<BooleanStateItem> =
    listOf(
        BooleanStateItem(
            StateKeys.DEVICE_LOCKED,
            "Device locked",
            "Device status",
            Icons.Outlined.ScreenLockPortrait,
            StringsR.string.bs_device_locked,
            StringsR.string.cat_device_status,
        ),
        BooleanStateItem(
            StateKeys.WIFI_RADIO,
            "Wi-Fi radio on",
            "Connections",
            Icons.Outlined.Wifi,
            StringsR.string.bs_wifi_radio_on,
            StringsR.string.cat_connections,
        ),
        BooleanStateItem(
            StateKeys.BLUETOOTH_RADIO,
            "Bluetooth radio on",
            "Connections",
            Icons.Outlined.Bluetooth,
            StringsR.string.bs_bt_radio_on,
            StringsR.string.cat_connections,
        ),
        BooleanStateItem(
            StateKeys.MOBILE_DATA,
            "Mobile data on",
            "Connections",
            Icons.Outlined.SignalCellularAlt,
            StringsR.string.bs_mobile_data_on,
            StringsR.string.cat_connections,
        ),
        BooleanStateItem(
            StateKeys.AOD_ENABLED,
            "Always-on display on",
            "Device status",
            Icons.Outlined.WbSunny,
            StringsR.string.bs_aod_on,
            StringsR.string.cat_device_status,
        ),
        BooleanStateItem(
            StateKeys.DND_ACTIVE,
            "Do not disturb on",
            "Sound",
            Icons.Outlined.DoNotDisturbOn,
            StringsR.string.bs_dnd_on,
            StringsR.string.cat_sound,
        ),
        BooleanStateItem(
            StateKeys.HOTSPOT_ENABLED,
            "Hotspot on",
            "Connections",
            Icons.Outlined.WifiTethering,
            StringsR.string.bs_hotspot_on,
            StringsR.string.cat_connections,
        ),
        BooleanStateItem(
            StateKeys.TORCH,
            "Flashlight on",
            "Device status",
            Icons.Outlined.FlashlightOn,
            StringsR.string.bs_flashlight_on,
            StringsR.string.cat_device_status,
        ),
    )

internal fun booleanStateLabel(
    key: String,
    context: Context? = null,
): String {
    val item = BOOLEAN_STATE_ITEMS.find { it.key == key }
    if (item != null) {
        return if (context != null) context.getString(item.labelRes) else item.label
    }
    return key.replace("_", " ").replaceFirstChar { it.uppercase() }
}
