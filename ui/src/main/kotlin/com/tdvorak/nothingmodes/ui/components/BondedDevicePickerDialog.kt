package com.tdvorak.nothingmodes.ui.components

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingListRow

/**
 * Lists the phone's bonded Bluetooth devices. Reached through a PermissionGate
 * by callers, but still distinguishes "permission denied" and "no adapter"
 * from a genuinely empty bond table instead of pretending the list is empty.
 */
// BLUETOOTH_CONNECT is checked explicitly below before touching bondedDevices;
// lint can't see through the runCatching boundary.
@SuppressLint("MissingPermission")
@Composable
fun BondedDevicePickerDialog(
    onSelect: (name: String?, address: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    // Read once at composition; a missing grant or SecurityException becomes a
    // distinct state instead of silently looking like "no paired devices".
    val devicesResult =
        remember {
            runCatching {
                val granted =
                    android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.BLUETOOTH_CONNECT,
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (!granted) throw SecurityException("BLUETOOTH_CONNECT not granted")
                val adapter =
                    (
                        context.getSystemService(android.content.Context.BLUETOOTH_SERVICE)
                            as? android.bluetooth.BluetoothManager
                    )?.adapter
                adapter?.bondedDevices?.map { it.name to it.address }
                    ?: throw IllegalStateException("no_adapter")
            }
        }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(StringsR.string.bonded_title), fontFamily = NothingFonts.mono())
        },
        text = {
            Column {
                NothingListRow(
                    title = stringResource(StringsR.string.bonded_any_device),
                    subtitle = stringResource(StringsR.string.bonded_any_sub),
                    onClick = { onSelect(null, null) },
                )
                devicesResult
                    .onSuccess { devices ->
                        if (devices.isEmpty()) {
                            Text(
                                text = stringResource(StringsR.string.bonded_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                        } else {
                            devices.forEach { (name, address) ->
                                NothingListRow(
                                    title = name ?: address,
                                    subtitle = address,
                                    onClick = { onSelect(name, address) },
                                )
                            }
                        }
                    }.onFailure { e ->
                        Text(
                            text =
                                when (e) {
                                    is SecurityException ->
                                        stringResource(StringsR.string.bonded_perm_missing)
                                    else ->
                                        stringResource(StringsR.string.bonded_read_failed)
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(StringsR.string.action_cancel)) }
        },
    )
}
