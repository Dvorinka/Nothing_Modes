package com.tdvorak.nothingmodes.capabilities

import android.content.Context
import com.tdvorak.nothingmodes.strings.R as StringsR

/** Resolves whether an automation's required capabilities are satisfied by the device. */
class CapabilityResolver(
    private val capabilities: DeviceCapabilities,
    private val context: Context? = null,
) {
    fun resolve(
        automationId: String,
        required: Set<String>,
    ): CapabilityResolution {
        val satisfied = required.filter { isSatisfied(it) }.toSet()
        val missing = required - satisfied
        val reasons = missing.associateWith { reasonFor(it) }
        return CapabilityResolution(
            automationId = automationId,
            satisfied = satisfied,
            missing = missing,
            canRun = missing.isEmpty(),
            missingReasons = reasons,
        )
    }

    private fun isSatisfied(capability: String): Boolean =
        CapabilityCatalog.ruleFor(capability)?.requirement?.satisfied(capabilities) ?: false

    private fun reasonFor(capability: String): String {
        val reason = CapabilityCatalog.ruleFor(capability)?.reason?.resolve(capabilities)
        return if (reason != null) {
            reason.res?.let { context?.getString(it) } ?: reason.fallback
        } else {
            context?.getString(StringsR.string.cap_unknown, capability) ?: "Capability not available: $capability"
        }
    }
}
