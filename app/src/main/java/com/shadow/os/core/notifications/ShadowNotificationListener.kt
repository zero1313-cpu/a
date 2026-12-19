package com.shadow.os.core.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Optional notification listener. Only active if user explicitly grants Notification Access.
 * No notification content is transmitted off-device. This MVP does not persist notifications
 * automatically; it provides the hook for user-enabled summarization features.
 */
class ShadowNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Intentionally minimal: do not store or transmit notification content by default.
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // No-op
    }
}
