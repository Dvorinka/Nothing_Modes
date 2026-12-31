package com.tdvorak.nothingmodes.automation.lifecycle

import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers

/** Pure decisions about which broadcast streams need to wake AutomationService. */
object TriggerDispatch {
    /** Battery broadcasts arrive continuously; only wake the service when an
     *  armed automation actually listens for a battery-level or charging edge. */
    fun needsBatteryEvents(automations: List<Automation>): Boolean =
        automations.any { automation ->
            (automation.allTriggers + listOfNotNull(automation.endTrigger))
                .any { it is Trigger.BatteryLevel }
        }
}
