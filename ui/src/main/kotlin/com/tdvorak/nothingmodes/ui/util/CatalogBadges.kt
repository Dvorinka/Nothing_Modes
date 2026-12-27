package com.tdvorak.nothingmodes.ui.util

import android.content.Context
import com.tdvorak.nothingmodes.capabilities.CapabilityBadge
import com.tdvorak.nothingmodes.capabilities.CapabilityCatalog
import com.tdvorak.nothingmodes.capabilities.CapabilityResolution
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.engine.model.DeviceStateKeys
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.strings.R as StringsR

fun isHardwareBlocked(
    required: Iterable<String>,
    caps: DeviceCapabilities,
): Boolean = required.any { CapabilityCatalog.ruleFor(it)?.blockedOn(caps) == true }

/** Glyph state triggers read Nothing hardware and cannot work elsewhere. */
fun isDeviceStateTriggerSupported(
    trigger: Trigger,
    caps: DeviceCapabilities,
): Boolean =
    when (trigger) {
        is Trigger.DeviceState -> trigger.key !in GLYPH_DEVICE_STATE_KEYS ||
            CapabilityCatalog.ruleFor(CapabilityIds.ACTION_SET_GLYPH_INTERFACE)?.blockedOn(caps) != true
        else -> true
    }

private val GLYPH_DEVICE_STATE_KEYS = setOf(DeviceStateKeys.GLYPH_INTERFACE, DeviceStateKeys.GLYPH_CHARGE_LED)

/** A specific badge takes precedence over the generic setup hint. */
fun requirementBadges(
    required: Set<String>,
    ready: Boolean = false,
): List<String> {
    val badges = mutableSetOf<CapabilityBadge>()
    for (id in required) {
        val rule = CapabilityCatalog.ruleFor(id)
        if (rule == null) badges += CapabilityBadge.SETUP else rule.badge?.let { badges += it }
    }
    if (ready || badges.size > 1) badges.remove(CapabilityBadge.SETUP)
    return badges.sorted().map { it.key }
}

/** Explain only missing requirements, even when the row also shows granted ones. */
fun missingCapabilityHint(
    resolution: CapabilityResolution,
    fallback: String,
    context: Context,
): String {
    val badges = resolution.missing.mapNotNull { CapabilityCatalog.ruleFor(it)?.badge }
    val res =
        when {
            CapabilityBadge.SHIZUKU in badges -> StringsR.string.req_shizuku_detail
            CapabilityBadge.LOCATION in badges -> StringsR.string.req_location
            CapabilityBadge.PHONE in badges -> StringsR.string.req_phone
            CapabilityBadge.NOTIFICATIONS in badges -> StringsR.string.req_notif
            CapabilityBadge.USAGE_ACCESS in badges -> StringsR.string.req_usage
            CapabilityBadge.CALENDAR in badges -> StringsR.string.req_calendar
            CapabilityBadge.GLYPH in badges -> StringsR.string.req_nothing_phone
            else -> return resolution.missingReasons.values.firstOrNull() ?: fallback
        }
    return context.getString(res)
}
