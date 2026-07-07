package org.quanta.messages.nearby.helpers

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import org.quanta.messages.R
import org.quanta.messages.activities.NearbyThreadActivity
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.NOTIFICATION_CHANNEL_ID
import org.quanta.messages.nearby.NearbyPeerRegistry

object NearbyNotificationHelper {

    fun showIncoming(context: Context, fingerprint: String, alias: String, preview: String) {
        val peer = NearbyPeerRegistry.getPeer(fingerprint)
        val intent = Intent(context, NearbyThreadActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(NearbyThreadActivity.EXTRA_FINGERPRINT, fingerprint)
            putExtra(NearbyThreadActivity.EXTRA_ALIAS, alias)
            putExtra(NearbyThreadActivity.EXTRA_IP, peer?.ipAddress.orEmpty())
            putExtra(NearbyThreadActivity.EXTRA_PORT, peer?.port ?: context.config.nearbyPort)
        }
        val pending = PendingIntent.getActivity(
            context,
            fingerprint.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nearby_vector)
            .setContentTitle(context.getString(R.string.nearby_notification_incoming, alias))
            .setContentText(preview)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(NOTIFICATION_ID_BASE + fingerprint.hashCode().mod(1000), notification)
        org.quanta.messages.nearby.plugins.impl.NotificationRelayPlugin.relayNearby(
            context = context,
            fingerprint = fingerprint,
            alias = alias,
            body = preview,
        )
    }

    private const val NOTIFICATION_ID_BASE = 54000
}
