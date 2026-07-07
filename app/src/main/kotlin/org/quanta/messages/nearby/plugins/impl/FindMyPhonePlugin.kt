package org.quanta.messages.nearby.plugins.impl

import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.plugins.NearbyPlugin
import org.quanta.messages.nearby.plugins.QuantaPacket
import org.quanta.messages.nearby.plugins.QuantaPacketTypes

class FindMyPhonePlugin : NearbyPlugin {
    override val packetTypes = setOf(QuantaPacketTypes.FINDMYPHONE)

    override fun isEnabled(context: Context) = context.config.companionFindPhone

    override suspend fun onPacket(
        context: Context,
        peerFingerprint: String,
        packet: QuantaPacket,
    ): QuantaPacket? {
        ringPhone(context)
        return null
    }

    companion object {
        fun ringPhone(context: Context) {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500, 200, 500), -1),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 200, 500, 200, 500), -1)
            }
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
            }
            ringtone.play()
        }
    }
}
