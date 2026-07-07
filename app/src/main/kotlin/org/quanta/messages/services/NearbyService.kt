package org.quanta.messages.services

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import org.quanta.messages.R
import org.quanta.messages.activities.NearbyActivity
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.NearbyNotificationChannels
import org.quanta.messages.nearby.NearbyManager

class NearbyService : Service() {

    override fun onCreate() {
        super.onCreate()
        NearbyNotificationChannels.ensureServiceChannel(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!config.nearbyEnabled) {
            stopSelf()
            return START_NOT_STICKY
        }
        return try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            START_STICKY
        } catch (e: Exception) {
            android.util.Log.e("NearbyService", "Failed to start foreground service", e)
            stopSelf()
            START_NOT_STICKY
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, NearbyActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, NearbyNotificationChannels.NEARBY_SERVICE_CHANNEL_ID)
            .setContentTitle(getString(R.string.nearby_notification_title))
            .setContentText(getString(R.string.nearby_notification_text))
            .setSmallIcon(R.drawable.ic_nearby_vector)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 53317

        fun start(context: Context) {
            NearbyNotificationChannels.ensureServiceChannel(context)
            val intent = Intent(context, NearbyService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                android.util.Log.e("NearbyService", "Unable to start service", e)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, NearbyService::class.java))
        }
    }
}
