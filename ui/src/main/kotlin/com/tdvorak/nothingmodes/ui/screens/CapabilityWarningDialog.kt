package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosureDialog
import com.tdvorak.nothingmodes.ui.util.CapabilityGap

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapabilityWarningDialog(
    gaps: List<CapabilityGap>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var pendingGap by remember { mutableStateOf<CapabilityGap?>(null) }
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = NothingShapes.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(NothingSpacing.md),
                verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
            ) {
                Text(
                    text = stringResource(StringsR.string.cap_warn_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.sans(),
                )
                Text(
                    text = stringResource(StringsR.string.cap_warn_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
                    gaps.forEach { gap ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NothingIconCircle(size = 36f) {
                                Icon(
                                    imageVector = gap.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            Text(
                                text = gap.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.weight(1f),
                            )
                            gap.fixLabel?.let { label ->
                                Spacer(modifier = Modifier.width(NothingSpacing.sm))
                                Text(
                                    text = label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NothingColors.accent,
                                    fontFamily = NothingFonts.mono(),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier =
                                        Modifier
                                            .clickable {
                                                if (gap.disclosure == null) {
                                                    gap.onFix()
                                                } else {
                                                    pendingGap = gap
                                                }
                                            }
                                            .padding(vertical = NothingSpacing.xs),
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            stringResource(StringsR.string.action_cancel).uppercase(),
                            fontFamily = NothingFonts.mono(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            stringResource(StringsR.string.action_continue).uppercase(),
                            fontFamily = NothingFonts.mono(),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
    pendingGap?.disclosure?.let { copy ->
        val gap = pendingGap
        PermissionDisclosureDialog(
            title = copy.title,
            body = copy.body,
            onConfirm = {
                pendingGap = null
                gap?.onFix()
            },
            onDismiss = { pendingGap = null },
        )
    }
}
