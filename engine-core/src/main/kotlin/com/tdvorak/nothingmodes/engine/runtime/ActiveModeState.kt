package com.tdvorak.nothingmodes.engine.runtime

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Names of currently active modes, published on every activation edge.
 *
 * The persistent monitor renders them into its ongoing notification — the
 * same notification Wear OS mirrors onto paired watches, which is the only
 * standard-Android wearable sync path there is (#77). In-memory by design:
 * after process death the repost path republishes from Room before any mode
 * could meaningfully have changed.
 */
object ActiveModeState {
    private val _activeNames = MutableStateFlow<List<String>>(emptyList())
    val activeNames: StateFlow<List<String>> = _activeNames.asStateFlow()

    fun publish(names: List<String>) {
        _activeNames.value = names
    }
}
