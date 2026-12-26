package com.vikasdubey.unplugg.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Every schema version bump from v5 onward needs a [Migration] here.
 *
 * Versions 1–4 have no migrations and no exported schema: `exportSchema` was only turned on once
 * the database had reached v5, so there was nothing to preserve and
 * no way to reconstruct those schemas retroactively. **v5 is the baseline.**
 *
 * `fallbackToDestructiveMigration` was deliberately removed at the same time. A missing
 * migration now crashes on open instead of silently wiping the database — `daily_snapshots`
 * holds `blockedCount`/`sessionCount`/`delayCount`, which nothing on the system can reconstruct.
 * A loud failure is recoverable; a silent wipe is not.
 */
object Migrations {

    /**
     * Adds `delayCount` to `daily_snapshots`.
     *
     * Nullable with no default, so pre-existing rows read back as `null` — "we weren't recording
     * delays yet" rather than a fabricated zero.
     */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `daily_snapshots` ADD COLUMN `delayCount` INTEGER")
        }
    }

    /**
     * Adds the `folders` and `folder_apps` tables.
     *
     * Purely additive — no existing table is touched, so nothing can be lost here. The DDL is copied
     * **verbatim from the exported `7.json`** rather than hand-written: Room validates the migrated
     * database against that schema by identity hash, and a difference as small as a missing
     * `AUTOINCREMENT` or a reordered column would fail validation on open. Hand-writing it and
     * hoping is how a migration passes review and crashes on a real device.
     *
     * `folder_apps` carries the foreign key with `ON DELETE CASCADE`, so deleting a folder takes its
     * memberships with it. Note SQLite enforces foreign keys only when `foreign_keys` is ON, which
     * Room enables for normal connections — the constraint is declared here so the schema matches,
     * not relied upon as the only cleanup path.
     */
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `folders` " +
                    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, `position` INTEGER NOT NULL)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `folder_apps` " +
                    "(`folderId` INTEGER NOT NULL, `packageName` TEXT NOT NULL, " +
                    "`position` INTEGER NOT NULL, PRIMARY KEY(`folderId`, `packageName`), " +
                    "FOREIGN KEY(`folderId`) REFERENCES `folders`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_folder_apps_folderId` " +
                    "ON `folder_apps` (`folderId`)"
            )
        }
    }

    /** Every migration known to the app, in order. Passed to the builder in `DatabaseModule`. */
    val ALL = arrayOf(MIGRATION_5_6, MIGRATION_6_7)
}
