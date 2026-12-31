package com.tdvorak.nothingmodes.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.data.entities.NotificationLogEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NotificationLogCoalesceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val db = NothingModesDatabase.inMemory(context)

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun `repeated same title updates coalesce within window and older bursts insert`() =
        runBlocking {
            val dao = db.notificationLogDao()
            val first =
                NotificationLogEntity(
                    packageName = "com.example",
                    title = "Update available",
                    text = "v1",
                    postTime = 10_000L,
                )
            dao.insert(first)

            val updated =
                dao.updateRecent(
                    packageName = "com.example",
                    title = "Update available",
                    text = "v2",
                    postTime = 20_000L,
                    sinceMillis = 20_000L - 300_000L,
                )
            assertEquals(1, updated)
            // Second update in the same burst refreshes the single row.
            assertEquals(
                1,
                dao.updateRecent("com.example", "Update available", "v3", 30_000L, 30_000L - 300_000L),
            )

            val rows = dao.getRecent(10)
            assertEquals(1, rows.size)
            assertEquals("v3", rows.single().text)
            assertEquals(30_000L, rows.single().postTime)

            // A different title or an update past the window inserts a new row.
            assertEquals(
                0,
                dao.updateRecent("com.example", "Other", "x", 40_000L, 40_000L - 300_000L),
            )
            assertEquals(
                0,
                dao.updateRecent("com.example", "Update available", "v4", 400_000L, 400_000L - 300_000L),
            )
            dao.insert(
                NotificationLogEntity(
                    packageName = "com.example",
                    title = "Update available",
                    text = "v4",
                    postTime = 400_000L,
                ),
            )
            assertEquals(2, dao.getRecent(10).size)
        }
}
