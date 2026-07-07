package org.quanta.messages.nearby.plugins

import android.content.Context

interface NearbyPlugin {
    val packetTypes: Set<String>

    fun isEnabled(context: Context): Boolean

    suspend fun onPacket(
        context: Context,
        peerFingerprint: String,
        packet: QuantaPacket,
    ): QuantaPacket?
}
