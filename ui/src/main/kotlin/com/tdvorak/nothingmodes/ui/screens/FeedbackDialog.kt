package com.tdvorak.nothingmodes.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.data.feedback.Feedback
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSegmentedControl
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val CATEGORIES = listOf("bug", "idea", "other")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackDialog(
    onDismiss: () -> Unit,
    diagnosticContext: String? = null,
    initialCategory: String = "bug",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var categoryIndex by remember {
        mutableStateOf(CATEGORIES.indexOf(initialCategory).coerceAtLeast(0))
    }
    var message by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var imageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var loadingImage by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    val previewBitmap = remember(imageBytes) {
        imageBytes?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull() }
    }
    val imagePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                loadingImage = true
                imageError = false
                scope.launch {
                    val prepared = withContext(Dispatchers.IO) { Feedback.prepareImage(context, uri) }
                    imageBytes = prepared
                    imageError = prepared == null
                    loadingImage = false
                }
            }
        }
    // null = untouched, true = sent, false = failed
    var sent by remember { mutableStateOf<Boolean?>(null) }

    BasicAlertDialog(onDismissRequest = { if (!sending) onDismiss() }) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = NothingShapes.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(NothingSpacing.md),
                verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
            ) {
                Text(
                    text = stringResource(StringsR.string.fb_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.sans(),
                )
                Text(
                    text = stringResource(StringsR.string.fb_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                NothingSegmentedControl(
                    segments =
                        listOf(
                            stringResource(StringsR.string.fb_cat_bug),
                            stringResource(StringsR.string.fb_cat_idea),
                            stringResource(StringsR.string.fb_cat_other),
                        ),
                    selectedIndex = categoryIndex,
                    onSelected = { categoryIndex = it },
                )
                diagnosticContext?.let { contextText ->
                    Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs)) {
                        Text(
                            text = stringResource(StringsR.string.fb_diag_header),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = NothingShapes.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = contextText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.padding(NothingSpacing.sm),
                            )
                        }
                    }
                }
                NothingInput(
                    value = message,
                    onValueChange = { message = it.take(4000) },
                    label = stringResource(if (diagnosticContext == null) StringsR.string.fb_msg_label else StringsR.string.fb_note_label),
                    placeholder =
                        stringResource(
                            if (diagnosticContext == null) {
                                StringsR.string.fb_msg_placeholder
                            } else {
                                StringsR.string.fb_note_placeholder
                            },
                        ),
                    singleLine = false,
                )
                NothingInput(
                    value = contact,
                    onValueChange = { contact = it.take(200) },
                    label = stringResource(StringsR.string.fb_email_label),
                    placeholder = stringResource(StringsR.string.fb_email_placeholder),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                Text(
                    text = stringResource(StringsR.string.fb_image_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                if (previewBitmap != null) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(12.dp)),
                    ) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = stringResource(StringsR.string.fb_image_preview),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .clickable(enabled = !sending) { imageBytes = null },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(StringsR.string.fb_image_remove),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(StringsR.string.fb_image_replace),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = NothingFonts.mono(),
                        modifier = Modifier.clickable(enabled = !sending && !loadingImage) { imagePicker.launch("image/*") },
                    )
                } else {
                    NothingSecondaryButton(
                        text =
                            stringResource(
                                if (loadingImage) StringsR.string.fb_image_processing else StringsR.string.fb_image_attach,
                            ),
                        onClick = { imagePicker.launch("image/*") },
                        enabled = !sending && !loadingImage,
                        icon = Icons.Outlined.AttachFile,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (imageError) {
                    Text(
                        text = stringResource(StringsR.string.fb_image_failed),
                        style = MaterialTheme.typography.labelSmall,
                        color = NothingColors.accent,
                        fontFamily = NothingFonts.mono(),
                    )
                }
                Text(
                    text = stringResource(StringsR.string.fb_image_privacy),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                sent?.let { ok ->
                    Text(
                        text = stringResource(if (ok) StringsR.string.fb_sent_ok else StringsR.string.fb_sent_fail),
                        style = MaterialTheme.typography.labelSmall,
                        color =
                            if (ok) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                NothingColors.accent
                            },
                        fontFamily = NothingFonts.mono(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !sending,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            stringResource(if (sent == true) StringsR.string.action_close else StringsR.string.action_cancel).uppercase(),
                            fontFamily = NothingFonts.mono(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (sent != true) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    sending = true
                                    sent =
                                        Feedback.send(
                                            context,
                                            CATEGORIES[categoryIndex],
                                            feedbackPayload(diagnosticContext, message),
                                            contact,
                                            imageBytes,
                                        )
                                    sending = false
                                }
                            },
                            enabled = !sending && (message.isNotBlank() || diagnosticContext != null),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                stringResource(if (sending) StringsR.string.fb_sending else StringsR.string.fb_send),
                                fontFamily = NothingFonts.mono(),
                                color =
                                    if (!sending && (message.isNotBlank() || diagnosticContext != null)) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Visible context first, user note second — the user can see exactly what
 *  leaves the device, and the report stays useful when the note is empty. */
internal fun feedbackPayload(
    diagnosticContext: String?,
    userMessage: String,
): String =
    when {
        diagnosticContext.isNullOrBlank() -> userMessage.trim()
        userMessage.isBlank() -> diagnosticContext.trim()
        else -> diagnosticContext.trim() + "\n\nUser note:\n" + userMessage.trim()
    }
