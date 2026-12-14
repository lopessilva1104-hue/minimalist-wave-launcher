package com.minimalist.wavelauncher.data.system

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class WaveNotificationListenerService : NotificationListenerService() {

    @Inject
    lateinit var bridge: NotificationAndMediaBridge

    override fun onListenerConnected() {
        super.onListenerConnected()
        bridge.attachService(this)
    }

    override fun onListenerDisconnected() {
        bridge.detachService()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn != null) {
            bridge.onNotificationPosted(sbn)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        bridge.onNotificationRemoved()
    }
}
