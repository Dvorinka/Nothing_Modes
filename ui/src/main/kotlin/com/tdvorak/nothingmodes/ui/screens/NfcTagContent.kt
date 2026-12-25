package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.res.stringResource
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.tdvorak.nothingmodes.automation.quickactions.NfcTagActivity
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.ui.theme.NothingPrimaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import java.util.UUID

/**
 * NFC tag trigger config (#77): gives the trigger a random tag id and writes
 * `nothingmodes://nfc/<id>` to a tag held against the phone.
 */
@Composable
internal fun NfcTagContent(
    trigger: Trigger.NfcTag,
    onUpdate: (Trigger.NfcTag) -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val adapter = remember(context) { NfcAdapter.getDefaultAdapter(context) }
    var writing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(trigger.tagId) {
        if (trigger.tagId.isBlank()) onUpdate(trigger.copy(tagId = UUID.randomUUID().toString().take(12)))
    }

    if (writing && activity != null && adapter != null) {
        DisposableEffect(activity, trigger.tagId) {
            val uri = NfcTagActivity.uriFor(trigger.tagId).toString()
            adapter.enableReaderMode(
                activity,
                { tag ->
                    val result = writeUri(context, tag, uri)
                    activity.runOnUiThread {
                        status = result
                        writing = false
                    }
                },
                NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V,
                null,
            )
            onDispose { runCatching { adapter.disableReaderMode(activity) } }
        }
    }

    Column {
        HelpText(
            text =
                stringResource(StringsR.string.nfc_write_help),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        when {
            adapter == null -> HelpText(text = stringResource(StringsR.string.nfc_no_nfc))
            !adapter.isEnabled -> HelpText(text = stringResource(StringsR.string.nfc_disabled))
            else ->
                NothingPrimaryButton(
                    text = stringResource(if (writing) StringsR.string.nfc_hold_tag else StringsR.string.nfc_write_tag),
                    onClick = {
                        status = null
                        writing = !writing
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = trigger.tagId.isNotBlank(),
                )
        }
        status?.let {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            HelpText(text = it)
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = stringResource(StringsR.string.nfc_tag_id, trigger.tagId))
    }
}

/** Writes a single URI record; formats blank tags. Returns a status line. */
private fun writeUri(
    context: Context,
    tag: Tag,
    uri: String,
): String {
    val message = NdefMessage(arrayOf(NdefRecord.createUri(uri)))
    return runCatching {
        val ndef = Ndef.get(tag)
        if (ndef != null) {
            ndef.use {
                it.connect()
                when {
                    !it.isWritable -> return context.getString(StringsR.string.nfc_read_only)
                    it.maxSize < message.byteArrayLength -> return context.getString(StringsR.string.nfc_too_small)
                }
                it.writeNdefMessage(message)
            }
        } else {
            val formatable = NdefFormatable.get(tag) ?: return context.getString(StringsR.string.nfc_no_ndef)
            formatable.use {
                it.connect()
                it.format(message)
            }
        }
        context.getString(StringsR.string.nfc_written)
    }.getOrElse { context.getString(StringsR.string.nfc_write_failed, it.message ?: context.getString(StringsR.string.nfc_move_tag)) }
}

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
