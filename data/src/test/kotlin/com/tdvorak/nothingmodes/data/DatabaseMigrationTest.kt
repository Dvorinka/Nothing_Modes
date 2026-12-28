package com.tdvorak.nothingmodes.data

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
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
    fun migrate2To3CreatesNotificationLogAndPreservesExistingAuditData() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.deleteDatabase(TEST_DB)
        val configuration =
            SupportSQLiteOpenHelper.Configuration
                .builder(context)
                .name(TEST_DB)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(2) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            schemaSql(version = 2).forEach(db::execSQL)
                        }

                        override fun onUpgrade(
                            db: SupportSQLiteDatabase,
                            oldVersion: Int,
                            newVersion: Int,
                        ) = Unit
                    },
                ).build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
        try {
            val db = helper.writableDatabase
            db.execSQL(
                "INSERT INTO audit_log(automationId, kind, atMillis, detail, eventIdHash, eventId, executionId, latencyMillis) " +
                    "VALUES ('night', 'FIRED', 1000, '', 'hash-1', 'evt-1', 'exec-1', 42)",
            )
            assertEquals(false, tableExists(db, "notification_log"))

            NothingModesDatabase.MIGRATION_2_3.migrate(db)

            assertEquals(true, tableExists(db, "notification_log"))
            db.execSQL(
                "INSERT INTO notification_log(packageName, title, text, postTime) " +
                    "VALUES ('com.example', 'Test', 'Body', 2000)",
            )
            db.query("SELECT eventId, executionId, latencyMillis FROM audit_log WHERE automationId = 'night'").use { cursor ->
                assertEquals(true, cursor.moveToFirst())
                assertEquals("evt-1", cursor.getString(0))
                assertEquals("exec-1", cursor.getString(1))
                assertEquals(42L, cursor.getLong(2))
            }
            db.query("SELECT COUNT(*) FROM notification_log WHERE packageName = 'com.example'").use { cursor ->
                assertEquals(true, cursor.moveToFirst())
                assertEquals(1L, cursor.getLong(0))
            }
        } finally {
            helper.close()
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
        schemaSql(version).forEach(db::execSQL)
    }

    private fun schemaSql(version: Int): List<String> {
        val root =
            generateSequence(File(System.getProperty("user.dir") ?: ".").absoluteFile) { it.parentFile }
                .first { File(it, "data/schemas").exists() }
        val schema =
            JSONObject(
                File(root, "data/schemas/com.tdvorak.nothingmodes.data.NothingModesDatabase/$version.json").readText(),
            )
        val entities = schema.getJSONObject("database").getJSONArray("entities")
        return buildList {
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                add(
                    entity.getString("createSql").replace(
                        "`\${TABLE_NAME}`",
                        "`${entity.getString("tableName")}`",
                    ),
                )
            }
        }
    }

    private fun tableExists(
        db: SupportSQLiteDatabase,
        table: String,
    ): Boolean =
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(table)).use { cursor ->
            cursor.moveToFirst()
        }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}
