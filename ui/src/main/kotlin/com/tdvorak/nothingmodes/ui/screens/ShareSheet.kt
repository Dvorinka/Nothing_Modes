package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.data.community.CommunityApi
import com.tdvorak.nothingmodes.engine.model.CreatorProfile
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.prefs.CreatorPreferences
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingPrimaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTag

/**
 * Publish-to-community sheet shared by automations, templates and glyph designs.
 * Submissions go to admin review; the handle is public, email stays private.
 *
 * Creator fields live only here, save automatically on-device as they change,
 * and can be reopened from the sharing surfaces later.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareSheet(
    initialTitle: String,
    initialDescription: String,
    profile: CreatorProfile,
    sharing: Boolean,
    result: CommunityApi.SubmitResult?,
    onPublish: (title: String, description: String, handle: String, email: String, github: String) -> Unit,
    onDismiss: () -> Unit,
    scrubbedFields: List<String> = emptyList(),
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    val context = LocalContext.current
    val creatorPrefs = remember { CreatorPreferences(context) }
    var creator by remember { mutableStateOf(creatorPrefs.get().sanitized()) }
    var creatorExpanded by remember { mutableStateOf(creator.displayName.isBlank() || creator.handle.isBlank()) }

    fun saveCreator(updated: CreatorProfile) {
        val sanitized = updated.sanitized()
        creator = sanitized
        creatorPrefs.save(sanitized)
    }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(NothingSpacing.lg)
                .navigationBarsPadding(),
    ) {
        NothingLabel(text = stringResource(StringsR.string.share_header))
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = stringResource(StringsR.string.share_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(NothingSpacing.md))

        NothingInput(value = title, onValueChange = { title = it }, label = stringResource(StringsR.string.share_title_label))
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = description,
            onValueChange = { description = it },
            label = stringResource(StringsR.string.share_desc_label),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.md))

        // ── Creator profile: auto-saved, editable via quick link ────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NothingLabel(text = stringResource(StringsR.string.share_creator_section))
            Text(
                text =
                    stringResource(
                        if (creatorExpanded) StringsR.string.share_creator_done else StringsR.string.share_creator_edit,
                    ),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = NothingFonts.mono(),
                modifier =
                    Modifier
                        .clickable { creatorExpanded = !creatorExpanded }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        if (creatorExpanded) {
            NothingInput(
                value = creator.displayName,
                onValueChange = { saveCreator(creator.copy(displayName = it)) },
                label = stringResource(StringsR.string.share_display_name),
                placeholder = stringResource(StringsR.string.share_display_name_ph),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = creator.handle,
                onValueChange = { saveCreator(creator.copy(handle = it)) },
                label = stringResource(StringsR.string.share_handle),
                placeholder = stringResource(StringsR.string.share_handle_ph),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = creator.email,
                onValueChange = { saveCreator(creator.copy(email = it)) },
                label = stringResource(StringsR.string.share_email),
                placeholder = stringResource(StringsR.string.share_optional_ph),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = creator.github,
                onValueChange = { saveCreator(creator.copy(github = it)) },
                label = stringResource(StringsR.string.share_github),
                placeholder = stringResource(StringsR.string.share_github_ph),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Text(
                text = stringResource(StringsR.string.share_creator_autosaved),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        } else {
            NothingCardCompact {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text =
                                creator.displayName.ifBlank {
                                    creator.handle.ifBlank { stringResource(StringsR.string.share_creator_empty) }
                                },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val meta =
                            listOfNotNull(
                                creator.handle.takeIf { it.isNotBlank() }?.let { "@${it.removePrefix("@")}" },
                                creator.github.takeIf { it.isNotBlank() },
                                creator.email.takeIf { it.isNotBlank() }?.let { stringResource(StringsR.string.share_email_private) },
                            ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                                maxLines = 2,
                            )
                        }
                    }
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.showcase_chev),
                        contentDescription = stringResource(StringsR.string.share_creator_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp).clickable { creatorExpanded = true },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(NothingSpacing.md))

        // ── Privacy and single license disclosure ─────────────────────────--──
        NothingCardCompact {
            Row(
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.showcase_shield),
                    contentDescription = null,
                    tint = NothingColors.accent,
                    modifier = Modifier.size(18.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(StringsR.string.share_privacy_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(StringsR.string.share_privacy_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (scrubbedFields.isNotEmpty()) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                Text(
                    text = stringResource(StringsR.string.share_privacy_blanked_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    scrubbedFields.forEach { field ->
                        NothingTag(text = field, active = false)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                Text(
                    text = stringResource(StringsR.string.share_privacy_no_fields),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            Text(
                text = stringResource(StringsR.string.share_license_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        }

        when (result) {
            is CommunityApi.SubmitResult.Queued -> {
                Spacer(modifier = Modifier.height(NothingSpacing.md))
                Text(
                    text = stringResource(StringsR.string.share_queued),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(StringsR.string.share_profile_saved),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                result.findings.filter { it.severity != "info" }.forEach { f ->
                    Text(
                        text = "- ${f.detail}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                }
            }
            is CommunityApi.SubmitResult.Rejected -> {
                Spacer(modifier = Modifier.height(NothingSpacing.md))
                NothingLabel(text = stringResource(StringsR.string.share_rejected))
                result.findings.forEach { f ->
                    Text(
                        text = "- ${f.detail}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NothingColors.accent,
                        fontFamily = NothingFonts.mono(),
                    )
                }
            }
            is CommunityApi.SubmitResult.Duplicate -> {
                Spacer(modifier = Modifier.height(NothingSpacing.md))
                Text(
                    text = stringResource(StringsR.string.share_duplicate),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            is CommunityApi.SubmitResult.Failed -> {
                Spacer(modifier = Modifier.height(NothingSpacing.md))
                Text(
                    text = result.error,
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingColors.accent,
                )
            }
            null -> Unit
        }

        Spacer(modifier = Modifier.height(NothingSpacing.lg))
        NothingPrimaryButton(
            text =
                stringResource(
                    when {
                        sharing -> StringsR.string.share_submitting
                        result is CommunityApi.SubmitResult.Queued -> StringsR.string.action_done
                        else -> StringsR.string.share_submit
                    },
                ),
            onClick = {
                if (result is CommunityApi.SubmitResult.Queued) {
                    onDismiss()
                } else {
                    saveCreator(creator)
                    onPublish(title, description, creator.handle, creator.email, creator.github)
                }
            },
            enabled = !sharing && title.isNotBlank() && creator.handle.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.md))
    }
}

/**
 * Compact quick-edit surface for the saved creator profile, linked from the
 * "My templates" area and share flows without living in main Settings.
 */
@Composable
fun CreatorProfileSheet(
    initialProfile: CreatorProfile,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { CreatorPreferences(context) }
    var profile by remember { mutableStateOf(initialProfile.sanitized()) }

    fun save(updated: CreatorProfile) {
        profile = updated.sanitized()
        prefs.save(profile)
    }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(NothingSpacing.lg)
                .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
    ) {
        NothingLabel(text = stringResource(StringsR.string.share_creator_section))
        Text(
            text = stringResource(StringsR.string.share_creator_autosaved),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        NothingInput(
            value = profile.displayName,
            onValueChange = { save(profile.copy(displayName = it)) },
            label = stringResource(StringsR.string.share_display_name),
            placeholder = stringResource(StringsR.string.share_display_name_ph),
        )
        NothingInput(
            value = profile.handle,
            onValueChange = { save(profile.copy(handle = it)) },
            label = stringResource(StringsR.string.share_handle),
            placeholder = stringResource(StringsR.string.share_handle_ph),
        )
        NothingInput(
            value = profile.email,
            onValueChange = { save(profile.copy(email = it)) },
            label = stringResource(StringsR.string.share_email),
            placeholder = stringResource(StringsR.string.share_optional_ph),
        )
        NothingInput(
            value = profile.github,
            onValueChange = { save(profile.copy(github = it)) },
            label = stringResource(StringsR.string.share_github),
            placeholder = stringResource(StringsR.string.share_github_ph),
        )
        Text(
            text = stringResource(StringsR.string.share_license_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.md))
        NothingPrimaryButton(
            text = stringResource(StringsR.string.action_done),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.md))
    }
}
