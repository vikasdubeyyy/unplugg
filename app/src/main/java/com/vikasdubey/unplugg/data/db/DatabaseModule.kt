package com.vikasdubey.unplugg.data.db

import android.content.Context
import androidx.room.Room
import com.vikasdubey.unplugg.util.Constants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, Constants.DATABASE_NAME)
            .addMigrations(*Migrations.ALL)
            // Downgrades only. An *upgrade* with no matching migration must throw rather than
            // recreate the database: `daily_snapshots` counters cannot be rebuilt from any other
            // source, so silently wiping them is the worst possible outcome. A downgrade only
            // happens when installing an older APK over a newer one — a dev action, not a user
            // one, and there is no forward data to salvage in that direction anyway.
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides
    fun provideBlockedAppDao(database: AppDatabase): BlockedAppDao = database.blockedAppDao()

    @Provides
    fun provideBlockScheduleDao(database: AppDatabase): BlockScheduleDao = database.blockScheduleDao()

    @Provides
    fun provideSessionConfigDao(database: AppDatabase): SessionConfigDao = database.sessionConfigDao()

    @Provides
    fun provideFilteredNotificationDao(database: AppDatabase): FilteredNotificationDao =
        database.filteredNotificationDao()

    @Provides
    fun provideDailySnapshotDao(database: AppDatabase): DailySnapshotDao =
        database.dailySnapshotDao()

    @Provides
    fun provideFolderDao(database: AppDatabase): FolderDao = database.folderDao()
}
