package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.runtime.FireContext
import com.tdvorak.nothingmodes.engine.runtime.substitutePayload
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FireContextPayloadTest {
    private fun context(
        title: String? = null,
        text: String? = null,
        sender: String? = null,
        pkg: String? = null,
    ) = FireContext(
        eventId = "e1",
        executionId = "x1",
        automationId = AutomationId("a1"),
        actionIndex = 0,
        priority = 1,
        notificationTitle = title,
        notificationText = text,
        notificationSender = sender,
        notificationPackage = pkg,
    )

    @Test
    fun `substitutes notification placeholders`() {
        val ctx = context(title = "Mom", text = "Call me", sender = "Mom", pkg = "com.whatsapp")
        assertEquals(
            "Mom in com.whatsapp: Call me",
            ctx.substitutePayload("%sender in %package: %text"),
        )
        assertEquals("Mom", ctx.substitutePayload("%title"))
    }

    @Test
    fun `missing payload becomes empty and static text passes through`() {
        assertEquals("hello ", context().substitutePayload("hello %text"))
        assertEquals("static", context().substitutePayload("static"))
    }

    @Test
    fun `repeated placeholders all substitute`() {
        val ctx = context(text = "OTP 123456")
        assertEquals("OTP 123456 / OTP 123456", ctx.substitutePayload("%text / %text"))
    }
}
