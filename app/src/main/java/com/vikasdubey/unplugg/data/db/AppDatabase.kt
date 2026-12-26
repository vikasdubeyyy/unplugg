package com.vikasdubey.unplugg.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        BlockedApp::class,
        BlockSchedule::class,
        SessionConfig::class,
        FilteredNotification::class,
        DailySnapshot::class,
        Folder::class,
        FolderApp::class
    ],
    version = 7,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun blockedAppDao(): BlockedAppDao
    abstract fun blockScheduleDao(): BlockScheduleDao
    abstract fun sessionConfigDao(): SessionConfigDao
    abstract fun filteredNotificationDao(): FilteredNotificationDao
    abstract fun dailySnapshotDao(): DailySnapshotDao
    abstract fun folderDao(): FolderDao
}
