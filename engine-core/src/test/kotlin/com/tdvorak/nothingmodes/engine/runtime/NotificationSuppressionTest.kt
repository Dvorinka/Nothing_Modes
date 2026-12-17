package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Trigger
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NotificationSuppressionTest {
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
    fun `no exception action means no suppression`() {
        val (requested, allowed) = exceptionPackages(listOf(automation(emptyList())))
        assertFalse(requested)
        assertTrue(allowed.isEmpty())
    }

    @Test
    fun `exception packages union across automations`() {
        val (requested, allowed) =
            exceptionPackages(
                listOf(
                    automation(listOf(Action.DndExceptions(packageNames = listOf("com.a")))),
                    automation(listOf(Action.DndExceptions(packageNames = listOf("com.b", "com.c")))),
                ),
            )
        assertTrue(requested)
        assertEquals(setOf("com.a", "com.b", "com.c"), allowed)
    }

    @Test
    fun `empty exception list still requests suppression`() {
        // "Silence everything" is a valid focus configuration.
        val (requested, allowed) =
            exceptionPackages(listOf(automation(listOf(Action.DndExceptions()))))
        assertTrue(requested)
        assertTrue(allowed.isEmpty())
    }

    @Test
    fun `remove-mode action contributes nothing`() {
        val (requested, _) =
            exceptionPackages(
                listOf(automation(listOf(Action.DndExceptions(packageNames = listOf("com.a"), add = false)))),
            )
        assertFalse(requested)
    }

    @Test
    fun `nested group actions are scanned`() {
        val (requested, allowed) =
            exceptionPackages(
                listOf(
                    automation(
                        listOf(
                            Action.Group(
                                actions = listOf(Action.DndExceptions(packageNames = listOf("com.nested"))),
                            ),
                        ),
                    ),
                ),
            )
        assertTrue(requested)
        assertEquals(setOf("com.nested"), allowed)
    }

    @Test
    fun `configure round trips through the holder`() {
        NotificationSuppression.configure(requested = true, allowed = setOf("com.x"))
        assertTrue(NotificationSuppression.active)
        assertEquals(setOf("com.x"), NotificationSuppression.allowedPackages)
        NotificationSuppression.reset()
        assertFalse(NotificationSuppression.active)
    }
}
