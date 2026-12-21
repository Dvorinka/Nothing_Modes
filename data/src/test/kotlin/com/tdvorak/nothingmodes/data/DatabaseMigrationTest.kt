package com.tdvorak.nothingmodes.data

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DatabaseMigrationTest {
    @After
    fun deleteDatabase() {
        ApplicationProvider.getApplicationContext<android.content.Context>().deleteDatabase(TEST_DB)
    }

    @Test
    fun migrate3To4PreservesActiveModesAndDefaultsEffectivePlan() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            context.deleteDatabase(TEST_DB)
            context.openOrCreateDatabase(TEST_DB, 0, null).use { db ->
                createVersion3Schema(db)
                db.execSQL(
                    "INSERT INTO mode_activations(modeId, activatedAtMillis, status) VALUES ('sleep', 1000, 'ACTIVE')",
                )
                db.version = 3
            }

            val room =
                Room
                    .databaseBuilder(context, NothingModesDatabase::class.java, TEST_DB)
                    .addMigrations(NothingModesDatabase.MIGRATION_3_4)
                    .allowMainThreadQueries()
                    .build()
            try {
                val rows = room.modeActivationDao().activeRows()
                assertEquals(1, rows.size)
                assertEquals("sleep", rows.single().modeId)
                assertEquals("", rows.single().effectiveActionsJson)
            } finally {
                room.close()
            }
        }

    @Test
    fun migrate1To4PreservesAuditRowsAndAddsNewTablesAndColumns() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            context.deleteDatabase(TEST_DB)
            context.openOrCreateDatabase(TEST_DB, 0, null).use { db ->
                createVersionSchema(db, version = 1)
                db.execSQL(
                    "INSERT INTO audit_log(automationId, kind, atMillis, detail, eventId, executionId) " +
                        "VALUES ('night', 'FIRED', 1000, '', 'evt-1', 'exec-1')",
                )
                db.execSQL(
                    "INSERT INTO mode_activations(modeId, activatedAtMillis, status) VALUES ('night', 1000, 'ACTIVE')",
                )
                db.version = 1
            }

            val room =
                Room
                    .databaseBuilder(context, NothingModesDatabase::class.java, TEST_DB)
                    .addMigrations(
                        NothingModesDatabase.MIGRATION_1_2,
                        NothingModesDatabase.MIGRATION_2_3,
                        NothingModesDatabase.MIGRATION_3_4,
                    ).allowMainThreadQueries()
                    .build()
            try {
                val audits = room.auditDao().forAutomation("night")
                assertEquals(1, audits.size)
                assertEquals(0L, audits.single().latencyMillis)
                val rows = room.modeActivationDao().activeRows()
                assertEquals(1, rows.size)
                assertEquals("", rows.single().effectiveActionsJson)
                // Confirm notification_log table created by MIGRATION_2_3 is queryable.
                val insertedId =
                    room.notificationLogDao().insert(
                        com.tdvorak.nothingmodes.data.entities.NotificationLogEntity(
                            packageName = "com.example",
                            title = "Test",
                            text = "Body",
                            postTime = 2000L,
                        ),
                    )
                org.junit.Assert.assertTrue(insertedId > 0L)
            } finally {
                room.close()
            }
        }

    private fun createVersion3Schema(db: SQLiteDatabase) = createVersionSchema(db, version = 3)

    private fun createVersionSchema(
        db: SQLiteDatabase,
        version: Int,
    ) {
        val root =
            generateSequence(File(System.getProperty("user.dir") ?: ".").absoluteFile) { it.parentFile }
                .first { File(it, "data/schemas").exists() }
        val schema =
            JSONObject(
                File(root, "data/schemas/com.tdvorak.nothingmodes.data.NothingModesDatabase/$version.json").readText(),
            )
        val entities = schema.getJSONObject("database").getJSONArray("entities")
        for (index in 0 until entities.length()) {
            val entity = entities.getJSONObject(index)
            val sql =
                entity.getString("createSql").replace(
                    "`\${TABLE_NAME}`",
                    "`${entity.getString("tableName")}`",
                )
            db.execSQL(sql)
        }
    }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}
