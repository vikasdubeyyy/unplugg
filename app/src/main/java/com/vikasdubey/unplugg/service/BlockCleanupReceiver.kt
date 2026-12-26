package com.vikasdubey.unplugg.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vikasdubey.unplugg.data.repository.BlockRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BlockCleanupReceiver : BroadcastReceiver() {

    @Inject lateinit var blockRepository: BlockRepository

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                blockRepository.cleanup()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
