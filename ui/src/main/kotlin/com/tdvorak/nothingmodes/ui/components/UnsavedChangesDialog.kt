package com.tdvorak.nothingmodes.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.ui.theme.NothingDestructiveButton
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing

/**
 * Leave-with-work prompt for screens that commit through an explicit action
 * (catalog "Add N", config "Done") but silently drop everything on back.
 * [confirmText] mirrors that action's label so the choice reads as
 * "do the thing I came here for / throw it away / keep editing".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnsavedChangesDialog(
    title: String,
    body: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDiscard: () -> Unit,
    onCancel: () -> Unit,
    confirmEnabled: Boolean = true,
) {
    BasicAlertDialog(
        onDismissRequest = onCancel,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = NothingSpacing.md),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = NothingShapes.dialog,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(NothingSpacing.lg)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.mono(),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(NothingSpacing.lg))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    NothingPillButton(
                        text = confirmText,
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    ) {
                        NothingSecondaryButton(
                            text = stringResource(StringsR.string.action_cancel),
                            onClick = onCancel,
                            modifier = Modifier.weight(1f),
                        )
                        NothingDestructiveButton(
                            text = stringResource(StringsR.string.action_discard),
                            onClick = onDiscard,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
