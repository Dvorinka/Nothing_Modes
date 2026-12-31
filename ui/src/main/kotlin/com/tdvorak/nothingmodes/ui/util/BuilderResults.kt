package com.tdvorak.nothingmodes.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.Trigger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Typed contract for the picker-screen → builder result channel.
 *
 * TriggerConfigScreen, ActionCatalogScreen and ConditionCatalogScreen post a
 * JSON payload into the *previous* back-stack entry's SavedStateHandle; the
 * builder and graph screens consume it on their side. Each key holds exactly
 * one pending result — a reader must clear the key after consuming, which
 * [collectBuilderResult] does for you.
 */
object BuilderResults {
    const val TRIGGER = "trigger_result"
    const val TRIGGER_EXTRA = "trigger_extra_result"
    const val ACTIONS = "action_results"
    const val END_ACTIONS = "end_action_results"
    const val CONDITIONS = "condition_results"
}

/** Edit result for an additional trigger slot (0-based within additionalTriggers). */
@Serializable
data class TriggerSlotResult(
    val slot: Int,
    val trigger: Trigger,
)

/** [slot] 0 edits the primary trigger; 1+ edits additionalTriggers[slot - 1]. */
fun SavedStateHandle.postTriggerResult(
    trigger: Trigger,
    slot: Int = 0,
) {
    if (slot <= 0) {
        set(BuilderResults.TRIGGER, Json.encodeToString(trigger))
    } else {
        set(BuilderResults.TRIGGER_EXTRA, Json.encodeToString(TriggerSlotResult(slot - 1, trigger)))
    }
}

fun SavedStateHandle.postActionResults(actions: List<Action>) {
    set(BuilderResults.ACTIONS, Json.encodeToString(actions))
}

fun SavedStateHandle.postEndActionResults(actions: List<Action>) {
    set(BuilderResults.END_ACTIONS, Json.encodeToString(actions))
}

fun SavedStateHandle.postConditionResults(conditions: List<Condition>) {
    set(BuilderResults.CONDITIONS, Json.encodeToString(conditions))
}

/** Collects a posted builder result: decodes the JSON into [T], hands it to
 *  [onResult] once, then clears the key so the same result can't be applied
 *  twice on recomposition. A corrupt payload is dropped the same way — a lost
 *  picker result beats a decode crash loop. */
@Composable
inline fun <reified T> NavBackStackEntry?.collectBuilderResult(
    key: String,
    crossinline onResult: (T) -> Unit,
) {
    val entry = this
    val flow =
        remember(entry) {
            entry?.savedStateHandle?.getStateFlow(key, "") ?: MutableStateFlow("")
        }
    val raw by flow.collectAsStateWithLifecycle()
    LaunchedEffect(raw, entry) {
        if (raw.isNotEmpty()) {
            runCatching { Json.decodeFromString<T>(raw) }.getOrNull()?.let(onResult)
            entry?.savedStateHandle?.set(key, "")
        }
    }
}
