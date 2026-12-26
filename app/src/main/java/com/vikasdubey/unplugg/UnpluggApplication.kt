package com.vikasdubey.unplugg

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.vikasdubey.unplugg.data.repository.AppRepository
import com.vikasdubey.unplugg.data.repository.BlockRepository
import com.vikasdubey.unplugg.service.BlockCleanupScheduler
import com.vikasdubey.unplugg.service.DailySnapshotWorker
import com.vikasdubey.unplugg.service.PackageChangeReceiver
import com.vikasdubey.unplugg.service.ScheduleCheckWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class UnpluggApplication : Application(), Configuration.Provider {

    @Inject lateinit var blockRepository: BlockRepository
    @Inject lateinit var appRepository: AppRepository
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()
        BlockCleanupScheduler.schedule(this)
        ScheduleCheckWorker.enqueuePeriodic(this)
        DailySnapshotWorker.enqueueDaily(this)
        PackageChangeReceiver.register(this, appRepository)
        CoroutineScope(Dispatchers.IO).launch {
            blockRepository.cleanup()
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
