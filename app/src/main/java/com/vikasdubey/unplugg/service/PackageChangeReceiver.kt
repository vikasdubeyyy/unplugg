package com.vikasdubey.unplugg.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.vikasdubey.unplugg.data.repository.AppRepository

/**
 * Keeps [AppRepository]'s cached app list in step with installs and uninstalls.
 *
 * Registered at runtime from `UnpluggApplication` rather than in the manifest: since Android 8 a
 * manifest-declared receiver doesn't reliably get these implicit broadcasts, whereas a
 * runtime-registered one does for as long as the process lives. If the process is dead there's
 * nothing to keep fresh anyway — the next start re-queries from scratch.
 */
class PackageChangeReceiver(private val appRepository: AppRepository) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // ACTION_PACKAGE_REPLACED also fires as REMOVED+ADDED with EXTRA_REPLACING; refreshing
        // more than once is harmless since the query is idempotent.
        appRepository.refresh()
    }

    companion object {
        fun register(context: Context, appRepository: AppRepository) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            }
            ContextCompat.registerReceiver(
                context,
                PackageChangeReceiver(appRepository),
                filter,
                // Protected system broadcasts — nothing outside the platform may send these to us.
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
    }
}
