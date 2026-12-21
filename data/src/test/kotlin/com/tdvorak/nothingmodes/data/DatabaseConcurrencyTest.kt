package com.tdvorak.nothingmodes.data

import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.data.entities.AuditEntity
import com.tdvorak.nothingmodes.data.entities.NotificationLogEntity
import com.tdvorak.nothingmodes.data.entities.StateSnapshotEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DatabaseConcurrencyTest {
    @After
    fun deleteDatabase() {
        ApplicationProvider.getApplicationContext<android.content.Context>().deleteDatabase(TEST_DB)
    }

    @Test
    fun sharedDatabaseInstanceSurvivesConcurrentWrites() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            context.deleteDatabase(TEST_DB)
            val first = NothingModesDatabase.build(context, TEST_DB)
            val second = NothingModesDatabase.build(context, TEST_DB)

            assertSame(first, second)

            coroutineScope {
                repeat(4) { lane ->
                    launch(Dispatchers.IO) {
                        val db = if (lane % 2 == 0) first else second
                        repeat(20) { index ->
                            val at = 1_000L + lane * 1_000L + index
                            db.notificationLogDao().insert(
                                NotificationLogEntity(
                                    packageName = "test.package",
                                    title = "title-$lane-$index",
                                    text = "text",
                                    postTime = at,
                                ),
                            )
                            db.auditDao().insert(
                                AuditEntity(
                                    automationId = "automation-$lane",
                                    kind = "TRIGGERED",
                                    atMillis = at,
                                ),
                            )
                            db.stateSnapshotDao().insert(
                                StateSnapshotEntity(
                                    automationId = "automation-$lane",
                                    settingKey = "brightness",
                                    previousValue = "100",
                                    capturedAtMillis = at,
                                ),
                            )
                        }
                    }
                }
            }

            assertEquals(80, first.notificationLogDao().getRecent(100).size)
            val auditCount =
                (0..3).sumOf { lane ->
                    first.auditDao().forAutomation("automation-$lane", 100).size
                }
            assertEquals(80, auditCount)
            first.openHelper.writableDatabase.query("PRAGMA journal_mode").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("wal", cursor.getString(0).lowercase())
            }
        }

    private companion object {
        const val TEST_DB = "concurrency-test"
    }
}
