package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingMicroTag
import com.tdvorak.nothingmodes.ui.theme.NothingPrimaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTag

private enum class InstallChannel { PLAY, GITHUB, FDROID }

/**
 * Guided installer-channel migration: back up, uninstall the old signed build,
 * install the target channel, then restore. Android cannot update across
 * different signing keys, so this makes the required steps explicit and
 * interactive without collecting any personal data.
 */
@Composable
fun ChannelSwitchSheet(
    currentChannel: String,
    backupSaved: Boolean,
    onExportBackup: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onImportBackup: () -> Unit,
    onDismiss: () -> Unit,
) {
    var target by remember {
        mutableStateOf(
            if (currentChannel.equals("play", ignoreCase = true)) InstallChannel.GITHUB else InstallChannel.PLAY,
        )
    }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(NothingSpacing.lg)
                .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
    ) {
        NothingLabel(text = stringResource(StringsR.string.channel_switch_title))
        Text(
            text = stringResource(StringsR.string.channel_switch_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(StringsR.string.channel_switch_current, channelLabel(currentChannel)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontFamily = NothingFonts.mono(),
            fontWeight = FontWeight.SemiBold,
        )

        NothingLabel(text = stringResource(StringsR.string.channel_switch_target))
        Row(horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs)) {
            InstallChannel.entries.forEach { channel ->
                val selected = target == channel
                NothingTag(
                    text = channelLabel(channel.id()),
                    active = selected,
                    onClick = { target = channel },
                )
            }
        }

        ChannelStep(
            number = 1,
            title = stringResource(StringsR.string.channel_switch_step_backup),
            body = stringResource(StringsR.string.channel_switch_step_backup_desc),
            status =
                if (backupSaved) {
                    { NothingMicroTag(text = stringResource(StringsR.string.channel_switch_backup_saved), tone = NothingBadgeTone.GREEN) }
                } else {
                    null
                },
        ) {
            NothingSecondaryButton(
                text =
                    stringResource(
                        if (backupSaved) StringsR.string.channel_switch_export_again else StringsR.string.channel_switch_export,
                    ),
                onClick = onExportBackup,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ChannelStep(
            number = 2,
            title = stringResource(StringsR.string.channel_switch_step_uninstall),
            body = stringResource(StringsR.string.channel_switch_step_uninstall_desc),
        ) {
            NothingSecondaryButton(
                text = stringResource(StringsR.string.channel_switch_open_app_settings),
                onClick = onOpenAppSettings,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ChannelStep(
            number = 3,
            title = stringResource(StringsR.string.channel_switch_step_install),
            body = stringResource(StringsR.string.channel_switch_step_install_desc),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs)) {
                NothingPrimaryButton(
                    text = stringResource(StringsR.string.channel_switch_open_channel, channelLabel(target.id())),
                    onClick = { onOpenChannel(target.id()) },
                    modifier = Modifier.fillMaxWidth(),
                )
                NothingSecondaryButton(
                    text = stringResource(StringsR.string.channel_switch_import),
                    onClick = onImportBackup,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Text(
            text = stringResource(StringsR.string.channel_switch_privacy_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
        )
        NothingSecondaryButton(
            text = stringResource(StringsR.string.action_close),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
    }
}

@Composable
private fun ChannelStep(
    number: Int,
    title: String,
    body: String,
    status: (@Composable () -> Unit)? = null,
    action: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(NothingSpacing.md),
        verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
            Box(
                modifier =
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(NothingColors.accentSubtle),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = NothingColors.accent,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NothingFonts.mono(),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            status?.invoke()
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        action()
    }
}

private fun InstallChannel.id(): String =
    when (this) {
        InstallChannel.PLAY -> "play"
        InstallChannel.GITHUB -> "github"
        InstallChannel.FDROID -> "fdroid"
    }

@Composable
private fun channelLabel(id: String): String =
    stringResource(
        when (id.lowercase()) {
            "play" -> StringsR.string.channel_play
            "fdroid" -> StringsR.string.channel_fdroid
            else -> StringsR.string.channel_github
        },
    )
