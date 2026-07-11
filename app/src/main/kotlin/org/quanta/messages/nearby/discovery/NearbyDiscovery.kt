package org.quanta.messages.nearby.discovery

import android.content.Context
import org.fossify.commons.helpers.ensureBackgroundThread
import kotlinx.serialization.encodeToString
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.NEARBY_DEFAULT_PORT
import org.quanta.messages.helpers.NEARBY_MULTICAST_ADDRESS
import org.quanta.messages.helpers.NEARBY_PROTOCOL_VERSION
import org.quanta.messages.nearby.NearbyPeer
import org.quanta.messages.nearby.NearbyPeerRegistry
import org.quanta.messages.nearby.client.NearbyClient
import org.quanta.messages.nearby.protocol.DeviceInfoDto
import org.quanta.messages.nearby.protocol.NearbyJson
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.MulticastSocket
import java.util.concurrent.atomic.AtomicBoolean

class NearbyDiscovery(
    private val context: Context,
    private val fingerprint: String,
    private val onSelfInfo: () -> DeviceInfoDto,
) {
    private val running = AtomicBoolean(false)
    private var socket: MulticastSocket? = null
    private var announceThread: Thread? = null
    private var listenThread: Thread? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return
        listenThread = Thread({ listenLoop() }, "nearby-discovery-listen").apply { start() }
        announceThread = Thread({ announceLoop() }, "nearby-discovery-announce").apply { start() }
    }

    fun stop() {
        running.set(false)
        runCatching { socket?.close() }
        socket = null
        announceThread?.interrupt()
        listenThread?.interrupt()
    }

    private fun listenLoop() {
        runCatching {
            val group = InetAddress.getByName(NEARBY_MULTICAST_ADDRESS)
            MulticastSocket(NEARBY_DEFAULT_PORT).use { multicast ->
                socket = multicast
                multicast.soTimeout = 2000
                multicast.joinGroup(group)
                val buffer = ByteArray(8192)
                while (running.get()) {
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        multicast.receive(packet)
                        handlePacket(packet.address.hostAddress ?: continue, packet.data, packet.length)
                    } catch (_: java.net.SocketTimeoutException) {
                        // continue
                    }
                }
                runCatching { multicast.leaveGroup(group) }
            }
        }
    }

    private fun announceLoop() {
        while (running.get()) {
            if (!context.config.nearbyStealthMode) {
                broadcastAnnouncement()
            }
            Thread.sleep(3000)
        }
    }

    private fun broadcastAnnouncement() {
        runCatching {
            val info = onSelfInfo().copy(announce = true)
            val json = NearbyJson.instance.encodeToString(info)
            val group = InetAddress.getByName(NEARBY_MULTICAST_ADDRESS)
            DatagramPacket(
                json.toByteArray(),
                json.length,
                group,
                NEARBY_DEFAULT_PORT,
            ).let { packet ->
                MulticastSocket().use { it.send(packet) }
            }
        }.onFailure {
            android.util.Log.w("NearbyDiscovery", "announce failed", it)
        }
    }

    private fun handlePacket(sourceIp: String, data: ByteArray, length: Int) {
        val json = String(data, 0, length, Charsets.UTF_8)
        val remote = runCatching {
            NearbyJson.instance.decodeFromString<DeviceInfoDto>(json)
        }.getOrNull() ?: return

        if (remote.fingerprint == fingerprint) return

        val peer = NearbyPeer(
            fingerprint = remote.fingerprint,
            alias = remote.alias,
            ipAddress = sourceIp,
            port = remote.port,
            protocol = remote.protocol,
            deviceModel = remote.deviceModel,
            deviceType = remote.deviceType,
        )
        NearbyPeerRegistry.upsert(peer)

        if (remote.announce == true) {
            ensureBackgroundThread {
                NearbyClient(context).register(peer, onSelfInfo())
            }
        }
    }
}
