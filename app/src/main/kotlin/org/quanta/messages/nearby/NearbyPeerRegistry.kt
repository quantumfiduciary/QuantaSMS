package org.quanta.messages.nearby

import org.quanta.messages.models.Events
import org.greenrobot.eventbus.EventBus
import java.util.concurrent.ConcurrentHashMap

object NearbyPeerRegistry {

    private val peers = ConcurrentHashMap<String, NearbyPeer>()

    fun upsert(peer: NearbyPeer) {
        peers[peer.fingerprint] = peer.copy(lastSeen = System.currentTimeMillis())
        EventBus.getDefault().post(Events.NearbyPeersUpdated())
    }

    fun remove(fingerprint: String) {
        if (peers.remove(fingerprint) != null) {
            EventBus.getDefault().post(Events.NearbyPeersUpdated())
        }
    }

    fun getPeers(): List<NearbyPeer> {
        val cutoff = System.currentTimeMillis() - PEER_TTL_MS
        peers.entries.removeIf { it.value.lastSeen < cutoff }
        return peers.values.sortedBy { it.alias.lowercase() }
    }

    fun getPeer(fingerprint: String): NearbyPeer? = peers[fingerprint]

    fun clear() {
        peers.clear()
        EventBus.getDefault().post(Events.NearbyPeersUpdated())
    }

    private const val PEER_TTL_MS = 120_000L
}
