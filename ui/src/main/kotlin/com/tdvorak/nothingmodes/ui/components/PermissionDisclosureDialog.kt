package com.tdvorak.nothingmodes.ui.components

import android.Manifest
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing

/**
 * Prominent disclosure dialog shown before a sensitive runtime permission request.
 *
 * Styled to match the Nothing UI: wide card, mono body text, doto title,
 * and non-wrapping action labels.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionDisclosureDialog(
    title: String,
    body: String,
    confirmText: String = stringResource(StringsR.string.action_continue),
    dismissText: String = stringResource(StringsR.string.action_cancel),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = NothingShapes.shapes.medium,
            modifier =
                Modifier
                    .fillMaxWidth(0.9f)
                    .padding(horizontal = NothingSpacing.md),
        ) {
            Column(
                modifier = Modifier.padding(NothingSpacing.md),
                verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.sans(),
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = dismissText,
                            fontFamily = NothingFonts.mono(),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(modifier = Modifier.width(NothingSpacing.sm))
                    NothingPillButton(
                        text = confirmText,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
        }
    }
}

/** Title and body shown before the system permission dialog. */
data class PermissionDisclosure(
    val title: String,
    val body: String,
)

/**
 * Prominent disclosure for one runtime permission. Play requires this inside
 * the app, immediately before the system prompt, naming the data and the use.
 */
fun permissionDisclosure(
    permission: String,
    context: Context,
): PermissionDisclosure {
    val (titleRes, bodyRes) =
        when (permission) {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            -> StringsR.string.disc_location_title to StringsR.string.disc_location_body
            Manifest.permission.ACCESS_BACKGROUND_LOCATION ->
                StringsR.string.disc_bg_location_title to StringsR.string.disc_bg_location_body
            Manifest.permission.READ_CALENDAR ->
                StringsR.string.disc_calendar_title to StringsR.string.disc_calendar_body
            Manifest.permission.SEND_SMS ->
                StringsR.string.disc_send_sms_title to StringsR.string.disc_send_sms_body
            Manifest.permission.RECEIVE_SMS ->
                StringsR.string.disc_receive_sms_title to StringsR.string.disc_receive_sms_body
            Manifest.permission.READ_PHONE_STATE ->
                StringsR.string.disc_phone_state_title to StringsR.string.disc_phone_state_body
            Manifest.permission.READ_CALL_LOG ->
                StringsR.string.disc_call_log_title to StringsR.string.disc_call_log_body
            Manifest.permission.RECORD_AUDIO ->
                StringsR.string.disc_mic_title to StringsR.string.disc_mic_body
            Manifest.permission.READ_CONTACTS ->
                StringsR.string.disc_contacts_title to StringsR.string.disc_contacts_body
            Manifest.permission.POST_NOTIFICATIONS ->
                StringsR.string.disc_notifs_title to StringsR.string.disc_notifs_body
            Manifest.permission.BLUETOOTH_CONNECT ->
                StringsR.string.disc_bt_connect_title to StringsR.string.disc_bt_connect_body
            Manifest.permission.BLUETOOTH_SCAN ->
                StringsR.string.disc_bt_connect_title to StringsR.string.disc_bt_scan_body
            else -> StringsR.string.disc_default_title to StringsR.string.disc_default_body
        }
    return PermissionDisclosure(context.getString(titleRes), context.getString(bodyRes))
}

/** One disclosure body for a gate that asks for several permissions at once. */
fun combinedDisclosure(
    permissions: List<String>,
    context: Context,
): String = permissions.map { permissionDisclosure(it, context).body }.distinct().joinToString("\n\n")

/**
 * Special-access screens (not runtime permission dialogs). Play still wants
 * the data use named in the app before Android's settings page opens.
 */
enum class SpecialAccess {
    WRITE_SETTINGS,
    NOTIFICATION_POLICY,
    NOTIFICATION_LISTENER,
    USAGE_ACCESS,
    EXACT_ALARM,
    BATTERY_OPTIMIZATION,
    OVERLAY,
}

fun specialAccessDisclosure(
    access: SpecialAccess,
    context: Context,
): PermissionDisclosure {
    val (titleRes, bodyRes) =
        when (access) {
            SpecialAccess.WRITE_SETTINGS ->
                StringsR.string.disc_write_settings_title to StringsR.string.disc_write_settings_body
            SpecialAccess.NOTIFICATION_POLICY ->
                StringsR.string.perm_health_dnd to StringsR.string.disc_dnd_body
            SpecialAccess.NOTIFICATION_LISTENER ->
                StringsR.string.disc_notif_access_title to StringsR.string.disc_notif_access_body
            SpecialAccess.USAGE_ACCESS ->
                StringsR.string.perm_health_usage to StringsR.string.disc_usage_access_body
            SpecialAccess.EXACT_ALARM ->
                StringsR.string.perm_health_exact_alarms to StringsR.string.disc_exact_alarm_body
            SpecialAccess.BATTERY_OPTIMIZATION ->
                StringsR.string.disc_battery_opt_title to StringsR.string.disc_battery_opt_body
            SpecialAccess.OVERLAY ->
                StringsR.string.perm_health_overlay to StringsR.string.disc_overlay_body
        }
    return PermissionDisclosure(context.getString(titleRes), context.getString(bodyRes))
}

/** Screen-capture prompt for the Glyph visualizer. Not a runtime permission. */
fun audioCaptureDisclosure(context: Context): PermissionDisclosure =
    PermissionDisclosure(
        title = context.getString(StringsR.string.disc_audio_capture_title),
        body = context.getString(StringsR.string.disc_audio_capture_body),
    )
