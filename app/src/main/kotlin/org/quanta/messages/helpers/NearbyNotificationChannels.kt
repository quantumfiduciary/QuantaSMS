package org.quanta.messages.helpers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import org.quanta.messages.R

object NearbyNotificationChannels {

    const val NEARBY_SERVICE_CHANNEL_ID = "quanta_nearby_service"

    fun ensureServiceChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(NEARBY_SERVICE_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            NEARBY_SERVICE_CHANNEL_ID,
            context.getString(R.string.nearby_notification_title),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.nearby_notification_text)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }
}
