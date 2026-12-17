package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Trigger
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AppLimitsTest {
    private fun automation(actions: List<Action>) =
        Automation(
            id = AutomationId("a1"),
            name = "Focus",
            type = AutomationType.MODE,
            createdBy = CreatedBy.USER,
            status = AutomationStatus.ARMED,
            trigger = Trigger.Manual,
            actions = actions,
        )

    @Test
    fun `no limit action means no limits`() {
        assertTrue(limitPackages(listOf(automation(emptyList()))).isEmpty())
    }

    @Test
    fun `smallest budget wins when two modes limit the same app`() {
        val limits =
            limitPackages(
                listOf(
                    automation(listOf(Action.AppUsageLimits("com.a", dailyMinutes = 60))),
                    automation(listOf(Action.AppUsageLimits("com.a", dailyMinutes = 15))),
                ),
            )
        assertEquals(15, limits["com.a"])
    }

    @Test
    fun `disabled enforcement contributes nothing`() {
        assertTrue(
            limitPackages(
                listOf(automation(listOf(Action.AppUsageLimits("com.a", 30, enforce = false)))),
            ).isEmpty(),
        )
    }

    @Test
    fun `zero budget contributes nothing`() {
        assertTrue(
            limitPackages(
                listOf(automation(listOf(Action.AppUsageLimits("com.a", 0)))),
            ).isEmpty(),
        )
    }

    @Test
    fun `nested group limits are scanned`() {
        val limits =
            limitPackages(
                listOf(
                    automation(
                        listOf(
                            Action.Group(actions = listOf(Action.AppUsageLimits("com.nested", 20))),
                        ),
                    ),
                ),
            )
        assertEquals(20, limits["com.nested"])
    }
}
