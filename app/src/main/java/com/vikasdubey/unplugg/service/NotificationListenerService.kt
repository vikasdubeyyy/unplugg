package com.vikasdubey.unplugg.service

import android.app.Notification
import android.service.notification.NotificationListenerService as BaseNotificationListenerService
import android.service.notification.StatusBarNotification
import com.vikasdubey.unplugg.data.db.FilteredNotification
import com.vikasdubey.unplugg.data.repository.NotificationRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationListenerService : BaseNotificationListenerService() {

    @Inject lateinit var notificationRepository: NotificationRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        val packageName = notification.packageName ?: return

        // Never touch our own notifications.
        if (packageName == applicationContext.packageName) return

        // Leave ongoing/persistent notifications (foreground services, media transport controls)
        // alone — they can't be dismissed meaningfully and aren't the noise this filter targets.
        if (!notification.isClearable) return

        // Allowed apps pass through untouched.
        if (!notificationRepository.isFiltered(packageName)) return

        // Suppress it from the shade, then archive it for the filtered inbox.
        cancelNotification(notification.key)

        val extras = notification.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        serviceScope.launch {
            notificationRepository.record(
                FilteredNotification(
                    packageName = packageName,
                    title = title,
                    text = text,
                    timestamp = notification.postTime
                )
            )
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // No-op: we archive on post, not on removal.
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
