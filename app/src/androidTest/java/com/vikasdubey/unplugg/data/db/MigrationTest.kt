package com.vikasdubey.unplugg.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Migration tests for [AppDatabase].
 *
 * These are **instrumented** tests — they need a connected device, because `MigrationTestHelper`
 * creates a genuine SQLite database from the exported schema JSON in `app/schemas` (wired into the
 * androidTest assets by `build.gradle.kts`) rather than simulating one.
 *
 * Run with: `./gradlew :app:connectedDebugAndroidTest`
 *
 * The point of this harness is that the *next* schema change is testable before it reaches the
 * user's device. Every future migration should get a test here that seeds real rows at the old
 * version and asserts they survive with their values intact.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    /**
     * The migration that matters: `daily_snapshots` rows carry `blockedCount`/`sessionCount`, which
     * no other source on the system can reconstruct. This asserts they survive the schema change
     * with their exact values, which is precisely what `fallbackToDestructiveMigration` did not do.
     */
    @Test
    fun migrate5To6_preservesDailySnapshotRows() {
        helper.createDatabase(TEST_DB, 5).use { db ->
            db.execSQL(
                """
                INSERT INTO daily_snapshots (date, totalMs, blockedCount, sessionCount)
                VALUES ('2026-07-17', 7200000, 4, 9)
                """.trimIndent()
            )
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 6, true, Migrations.MIGRATION_5_6)

        db.query("SELECT date, totalMs, blockedCount, sessionCount, delayCount FROM daily_snapshots")
            .use { cursor ->
                assertTrue("the pre-migration row should still be there", cursor.moveToFirst())
                assertEquals("2026-07-17", cursor.getString(0))
                assertEquals(7_200_000L, cursor.getLong(1))
                assertEquals(4, cursor.getInt(2))
                assertEquals(9, cursor.getInt(3))
                assertTrue(
                    "a row written before delayCount existed must read back as null, not 0",
                    cursor.isNull(4)
                )
                assertFalse("exactly one row expected", cursor.moveToNext())
            }
        db.close()
    }

    /** The new column must accept a real value, not just tolerate nulls from old rows. */
    @Test
    fun migrate5To6_newColumnIsWritable() {
        helper.createDatabase(TEST_DB, 5).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 6, true, Migrations.MIGRATION_5_6)

        db.execSQL(
            """
            INSERT INTO daily_snapshots (date, totalMs, blockedCount, sessionCount, delayCount)
            VALUES ('2026-07-18', 3600000, 1, 2, 12)
            """.trimIndent()
        )

        db.query("SELECT delayCount FROM daily_snapshots WHERE date = '2026-07-18'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(12, cursor.getInt(0))
        }
        db.close()
    }

    /**
     * The other four tables are untouched by this migration, so nothing should have been dropped
     * or recreated along the way. Guards against a future migration quietly taking collateral.
     */
    @Test
    fun migrate5To6_leavesOtherTablesIntact() {
        helper.createDatabase(TEST_DB, 5).use { db ->
            db.execSQL(
                """
                INSERT INTO blocked_apps (packageName, blockedUntil, reason)
                VALUES ('com.example.app', 9999999999999, 'schedule:1')
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO session_configs (packageName, limitMinutes, delayEnabled)
                VALUES ('com.example.app', 15, 1)
                """.trimIndent()
            )
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 6, true, Migrations.MIGRATION_5_6)

        db.query("SELECT blockedUntil, reason FROM blocked_apps WHERE packageName = 'com.example.app'")
            .use { cursor ->
                assertTrue("blocked_apps row should survive", cursor.moveToFirst())
                assertEquals(9_999_999_999_999L, cursor.getLong(0))
                assertEquals("schedule:1", cursor.getString(1))
            }
        db.query("SELECT limitMinutes FROM session_configs WHERE packageName = 'com.example.app'")
            .use { cursor ->
                assertTrue("session_configs row should survive", cursor.moveToFirst())
                assertEquals(15, cursor.getInt(0))
            }
        db.close()
    }

    /**
     * Sanity check on the harness itself rather than on any one migration: the v5 schema JSON
     * committed to `app/schemas` must actually describe a database Room accepts as v5. If this
     * fails, the exported baseline is wrong and every migration test above is meaningless.
     */
    @Test
    fun v5SchemaIsUsable() {
        helper.createDatabase(TEST_DB, 5).use { db ->
            val columns = mutableListOf<String>()
            db.query("PRAGMA table_info(daily_snapshots)").use { cursor ->
                val nameIndex = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) columns += cursor.getString(nameIndex)
            }
            assertEquals(
                "v5 daily_snapshots columns",
                listOf("date", "totalMs", "blockedCount", "sessionCount"),
                columns
            )
        }
    }

    /**
     * The v6→v7 migration is additive, so the thing worth proving is the *absence* of collateral:
     * every table that already held data must come through untouched. This is the check that would
     * have caught a migration that recreated a table to add the new ones.
     */
    @Test
    fun migrate6To7_preservesExistingDataAcrossAllTables() {
        helper.createDatabase(TEST_DB, 6).use { db ->
            db.execSQL(
                """
                INSERT INTO daily_snapshots (date, totalMs, blockedCount, sessionCount, delayCount)
                VALUES ('2026-07-18', 5400000, 2, 6, 3)
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO blocked_apps (packageName, blockedUntil, reason)
                VALUES ('com.example.app', 9999999999999, 'schedule:2')
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO block_schedules
                    (name, startHour, startMinute, endHour, endMinute, daysOfWeek, packageNames)
                VALUES ('Mindful Morning', 23, 0, 10, 0, 127, 'com.example.app')
                """.trimIndent()
            )
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 7, true, Migrations.MIGRATION_6_7)

        db.query("SELECT totalMs, delayCount FROM daily_snapshots WHERE date = '2026-07-18'")
            .use { cursor ->
                assertTrue("daily_snapshots row should survive", cursor.moveToFirst())
                assertEquals(5_400_000L, cursor.getLong(0))
                assertEquals(3, cursor.getInt(1))
            }
        db.query("SELECT reason FROM blocked_apps WHERE packageName = 'com.example.app'")
            .use { cursor ->
                assertTrue("blocked_apps row should survive", cursor.moveToFirst())
                assertEquals("schedule:2", cursor.getString(0))
            }
        db.query("SELECT name, daysOfWeek FROM block_schedules").use { cursor ->
            assertTrue("block_schedules row should survive", cursor.moveToFirst())
            assertEquals("Mindful Morning", cursor.getString(0))
            assertEquals(127, cursor.getInt(1))
        }
        db.close()
    }

    /** The new tables must actually be usable, not merely present and shaped correctly. */
    @Test
    fun migrate6To7_newTablesAcceptRows() {
        helper.createDatabase(TEST_DB, 6).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 7, true, Migrations.MIGRATION_6_7)

        db.execSQL("INSERT INTO folders (name, position) VALUES ('Work', 0)")
        db.execSQL(
            """
            INSERT INTO folder_apps (folderId, packageName, position)
            VALUES (1, 'com.example.mail', 0), (1, 'com.example.chat', 1)
            """.trimIndent()
        )

        db.query("SELECT id, name FROM folders").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1L, cursor.getLong(0))
            assertEquals("Work", cursor.getString(1))
        }
        // Ordering is the whole reason folder_apps carries a position column.
        db.query("SELECT packageName FROM folder_apps WHERE folderId = 1 ORDER BY position ASC")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("com.example.mail", cursor.getString(0))
                assertTrue(cursor.moveToNext())
                assertEquals("com.example.chat", cursor.getString(0))
            }
        db.close()
    }

    /**
     * Deleting a folder must take its memberships with it. Without the cascade, a deleted folder
     * leaves orphaned rows that would silently reattach if SQLite ever reused the id.
     *
     * Foreign keys are enforced per-connection in SQLite and are **off by default**, so this turns
     * them on explicitly — which also documents that the constraint is real rather than decorative.
     */
    @Test
    fun migrate6To7_deletingAFolderCascadesToItsApps() {
        helper.createDatabase(TEST_DB, 6).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 7, true, Migrations.MIGRATION_6_7)

        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("INSERT INTO folders (name, position) VALUES ('Temp', 0)")
        db.execSQL(
            "INSERT INTO folder_apps (folderId, packageName, position) VALUES (1, 'com.example.a', 0)"
        )
        db.execSQL("DELETE FROM folders WHERE id = 1")

        db.query("SELECT COUNT(*) FROM folder_apps").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("memberships should have gone with the folder", 0, cursor.getInt(0))
        }
        db.close()
    }

    /**
     * Migrating the whole chain, not just the newest hop. A device that somehow sat at v5 must reach
     * v7 in one open, and each migration has only ever been proven against its immediate neighbour.
     */
    @Test
    fun migrate5To7_runsTheWholeChain() {
        helper.createDatabase(TEST_DB, 5).use { db ->
            db.execSQL(
                """
                INSERT INTO daily_snapshots (date, totalMs, blockedCount, sessionCount)
                VALUES ('2026-07-16', 1800000, 1, 2)
                """.trimIndent()
            )
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 7, true, *Migrations.ALL)

        db.query("SELECT totalMs, delayCount FROM daily_snapshots WHERE date = '2026-07-16'")
            .use { cursor ->
                assertTrue("the v5 row should survive both hops", cursor.moveToFirst())
                assertEquals(1_800_000L, cursor.getLong(0))
                assertTrue("still null -- v5 predates delay recording", cursor.isNull(1))
            }
        db.query("SELECT COUNT(*) FROM folders").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("folders should exist and be empty", 0, cursor.getInt(0))
        }
        db.close()
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
