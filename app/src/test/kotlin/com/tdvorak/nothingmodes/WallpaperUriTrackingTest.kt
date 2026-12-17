package com.tdvorak.nothingmodes

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Trigger
import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperUriTrackingTest {
    @Test
    fun `sweep references include image uris inside grouped actions`() {
        val automation =
            Automation(
                id = AutomationId("test"),
                name = "Test",
                type = AutomationType.ROUTINE,
                createdBy = CreatedBy.USER,
                status = AutomationStatus.ARMED,
                trigger = Trigger.Manual,
                actions =
                    listOf(
                        Action.Group(
                            actions =
                                listOf(
                                    Action.SetWallpaper("file:///files/wallpapers/wallpaper.jpg"),
                                    Action.OcrText("file:///files/wallpapers/ocr-source.jpg"),
                                ),
                        ),
                    ),
            )

        assertEquals(
            listOf(
                "file:///files/wallpapers/wallpaper.jpg",
                "file:///files/wallpapers/ocr-source.jpg",
            ),
            automation.wallpaperUris(),
        )
    }
}
