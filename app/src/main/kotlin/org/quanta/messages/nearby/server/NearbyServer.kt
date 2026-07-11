package org.quanta.messages.nearby.server

import android.content.Context
import android.util.Log
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.cio.CIOApplicationEngine
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.connector
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.request.receiveChannel
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.runBlocking
import kotlinx.io.readByteArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.NEARBY_DEFAULT_PORT
import org.quanta.messages.helpers.NEARBY_PROTOCOL_VERSION
import org.quanta.messages.nearby.NearbyPeerRegistry
import org.quanta.messages.nearby.NearbyRepository
import org.quanta.messages.nearby.PendingTransferRequest
import org.quanta.messages.nearby.NearbyTransferApproval
import org.quanta.messages.nearby.companion.CompanionWebPage
import org.quanta.messages.nearby.crypto.NearbyE2EEncryption
import org.quanta.messages.nearby.crypto.NearbyPeerKeyStore
import org.quanta.messages.nearby.crypto.NearbyCertificate
import org.quanta.messages.nearby.plugins.CompanionAuth
import org.quanta.messages.nearby.plugins.NearbyPluginHub
import org.quanta.messages.nearby.plugins.QuantaPacket
import org.quanta.messages.nearby.plugins.QuantaPacketEnvelope
import org.quanta.messages.nearby.plugins.impl.FindMyPhonePlugin
import org.quanta.messages.nearby.plugins.sms.SmsSyncService
import org.quanta.messages.nearby.protocol.DeviceInfoDto
import org.quanta.messages.nearby.protocol.NearbyJson
import org.quanta.messages.nearby.protocol.PrepareUploadRequest
import org.quanta.messages.nearby.protocol.PrepareUploadResponse
import java.net.BindException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

class NearbyServer(
    private val context: Context,
    private val certBundle: NearbyCertificate.CertBundle,
    private val onRegister: (DeviceInfoDto, String) -> Unit,
) {
    private var server: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null
    private var activePort: Int = context.config.nearbyPort

    fun protocol(): String = "http"

    fun boundPort(): Int = activePort

    fun deviceInfo(): DeviceInfoDto {
        val config = context.config
        return DeviceInfoDto(
            alias = config.nearbyAlias,
            version = NEARBY_PROTOCOL_VERSION,
            deviceModel = android.os.Build.MODEL,
            deviceType = "mobile",
            fingerprint = certBundle.fingerprint,
            port = activePort,
            protocol = protocol(),
            download = true,
            publicKey = org.quanta.messages.crypto.QuantaIdentity.getPublicKeyBase64(context),
            capabilities = NearbyPluginHub.enabledCapabilities(context),
        )
    }

    fun start() {
        stop()
        Thread.sleep(350)
        CompanionAuth.reset()

        val preferred = context.config.nearbyPort.coerceIn(1024, 65_000)
        var lastError: Throwable? = null

        for (port in portCandidates(preferred)) {
            if (!isTcpPortAvailable(port)) {
                Log.w(TAG, "Port $port busy (pre-check), trying next")
                continue
            }
            try {
                server = createServer(port)
                activePort = port
                if (port != preferred) {
                    context.config.nearbyPort = port
                    Log.i(TAG, "Nearby HTTP listening on fallback port $port")
                } else {
                    Log.i(TAG, "Nearby HTTP listening on port $port")
                }
                return
            } catch (httpError: Throwable) {
                lastError = httpError
                stop()
                if (!isAddressInUse(httpError) && !isRecoverableEngineError(httpError)) {
                    throw httpError
                }
                Log.w(TAG, "Port $port unavailable, trying next", httpError)
            }
        }

        throw lastError ?: BindException("No available port for Nearby server")
    }

    private fun createServer(
        serverPort: Int,
    ): EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration> {
        val embedded = embeddedServer(
            factory = CIO,
            configure = {
                connector {
                    host = "0.0.0.0"
                    port = serverPort
                }
            },
        ) {
            install(ContentNegotiation) { json(NearbyJson.instance) }
            configureRoutes()
        }
        embedded.start(wait = false)
        if (!waitUntilListening(serverPort)) {
            runCatching { embedded.stop(500, 1_000) }
            throw BindException("Nearby server did not bind on port $serverPort")
        }
        return embedded
    }

    /** Ktor CIO binds asynchronously; poll localhost until the port accepts connections. */
    private fun waitUntilListening(port: Int, timeoutMs: Long = 5_000): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            try {
                Socket().use { socket ->
                    socket.soTimeout = 300
                    socket.connect(InetSocketAddress("127.0.0.1", port), 300)
                }
                return true
            } catch (_: Exception) {
                Thread.sleep(40)
            }
        }
        return false
    }

    fun stop() {
        server?.stop(1_000, 3_000)
        server = null
    }

    private fun portCandidates(preferred: Int): List<Int> {
        val base = if (preferred > 0) preferred else NEARBY_DEFAULT_PORT
        return listOf(base) + (1..24).map { base + it }
    }

    private fun isTcpPortAvailable(port: Int): Boolean {
        return try {
            ServerSocket().use { socket ->
                socket.reuseAddress = true
                socket.bind(InetSocketAddress("0.0.0.0", port))
            }
            true
        } catch (_: BindException) {
            false
        } catch (_: java.net.SocketException) {
            false
        }
    }

    private fun isRecoverableEngineError(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is UnsupportedOperationException &&
                current.message?.contains("HTTPS", ignoreCase = true) == true
            ) {
                return true
            }
            current = current.cause
        }
        return isAddressInUse(error)
    }

    private fun isAddressInUse(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is BindException) return true
            val message = current.message.orEmpty()
            if (message.contains("Address already in use", ignoreCase = true)) return true
            if (message.contains("EADDRINUSE", ignoreCase = true)) return true
            current = current.cause
        }
        return false
    }

    private fun Application.configureRoutes() {
        routing {
            get("/api/localsend/v2/info") {
                call.respond(deviceInfo())
            }

            post("/api/localsend/v2/register") {
                val remote = call.receive<DeviceInfoDto>()
                val ip = call.request.local.remoteHost
                if (context.config.isNearbyBlocked(remote.fingerprint)) {
                    call.respond(HttpStatusCode.Forbidden, "Blocked")
                    return@post
                }
                remote.publicKey?.let {
                    NearbyPeerKeyStore.savePublicKey(context, remote.fingerprint, it)
                }
                onRegister(remote, ip)
                call.respond(deviceInfo())
            }

            post("/api/localsend/v2/prepare-upload") {
                val pin = context.config.nearbyPin
                val providedPin = call.request.queryParameters["pin"].orEmpty()
                if (pin.isNotEmpty() && pin != providedPin) {
                    call.respond(HttpStatusCode.Unauthorized, "PIN required")
                    return@post
                }
                val body = call.receive<PrepareUploadRequest>()
                val senderFingerprint = body.info.fingerprint.ifBlank { body.info.alias }
                val senderAlias = body.info.alias

                if (context.config.isNearbyBlocked(senderFingerprint)) {
                    call.respond(HttpStatusCode.Forbidden, "Blocked")
                    return@post
                }

                val needsApproval = !context.config.nearbyAutoAccept &&
                    !context.config.isNearbyTrusted(senderFingerprint)
                if (needsApproval) {
                    val approved = NearbyTransferApproval.awaitApproval(
                        context = context,
                        request = PendingTransferRequest(
                            senderFingerprint = senderFingerprint,
                            senderAlias = senderAlias,
                            files = body.files,
                        ),
                    )
                    if (!approved) {
                        call.respond(HttpStatusCode.Forbidden, "Rejected")
                        return@post
                    }
                }

                val fileMeta = body.files.mapValues { (_, meta) ->
                    FileMeta(meta.fileName, meta.size, meta.fileType)
                }
                val session = UploadSessionManager.createSession(senderFingerprint, fileMeta)
                call.respond(
                    PrepareUploadResponse(
                        sessionId = session.sessionId,
                        files = session.tokens,
                    ),
                )
            }

            post("/api/localsend/v2/upload") {
                val sessionId = call.request.queryParameters["sessionId"]
                val fileId = call.request.queryParameters["fileId"]
                val token = call.request.queryParameters["token"]
                val session = UploadSessionManager.validate(sessionId, fileId, token)
                if (session == null) {
                    call.respond(HttpStatusCode.Forbidden, "Invalid token")
                    return@post
                }
                val meta = session.fileMeta[fileId!!]!!
                val channel = call.receiveChannel()
                val packet = channel.readRemaining()
                val rawBytes = packet.readByteArray()
                val bytes = NearbyE2EEncryption.decryptPayload(
                    context,
                    session.senderFingerprint,
                    rawBytes,
                )
                val senderAlias = NearbyPeerRegistry.getPeer(session.senderFingerprint)?.alias
                    ?: session.senderFingerprint
                NearbyRepository.saveIncoming(
                    context = context,
                    senderFingerprint = session.senderFingerprint,
                    senderAlias = senderAlias,
                    fileName = meta.fileName,
                    bytes = bytes,
                    mimeType = meta.fileType,
                )
                val remaining = session.tokens.keys.count { id ->
                    id != fileId && session.tokens.containsKey(id)
                }
                if (remaining == 0) {
                    UploadSessionManager.complete(session.sessionId)
                }
                call.respond(HttpStatusCode.OK)
            }

            post("/api/localsend/v2/cancel") {
                val sessionId = call.request.queryParameters["sessionId"]
                if (sessionId != null) {
                    UploadSessionManager.cancel(sessionId)
                }
                call.respond(HttpStatusCode.OK)
            }

            post("/api/localsend/v2/prepare-download") {
                call.respond(HttpStatusCode.Forbidden, "Not supported")
            }

            configureQuantaRoutes()
        }
    }

    private fun Application.configureQuantaRoutes() {
        routing {
        get("/companion") {
            if (!context.config.companionWebEnabled) {
                call.respond(HttpStatusCode.NotFound, "Companion disabled")
                return@get
            }
            val token = call.request.queryParameters["token"].orEmpty()
            if (!CompanionAuth.isValid(token)) {
                call.respond(HttpStatusCode.Unauthorized, "Invalid token")
                return@get
            }
            call.respondText(
                CompanionWebPage.html(context.config.nearbyAlias, token),
                ContentType.Text.Html,
            )
        }

        get("/api/quanta/v1/info") {
            if (!context.config.companionWebEnabled) {
                call.respond(HttpStatusCode.NotFound, "Companion disabled")
                return@get
            }
            if (!CompanionAuth.isValid(call.request.queryParameters["token"])) {
                call.respond(HttpStatusCode.Unauthorized, "Invalid token")
                return@get
            }
            call.respond(deviceInfo())
        }

        get("/api/quanta/v1/sms/conversations") {
            if (!context.config.companionWebEnabled) {
                call.respond(HttpStatusCode.NotFound, "Companion disabled")
                return@get
            }
            if (!CompanionAuth.isValid(call.request.queryParameters["token"])) {
                call.respond(HttpStatusCode.Unauthorized, "Invalid token")
                return@get
            }
            call.respond(SmsSyncService.conversationsJson(context))
        }

        get("/api/quanta/v1/sms/conversations/{threadId}/messages") {
            if (!context.config.companionWebEnabled) {
                call.respond(HttpStatusCode.NotFound, "Companion disabled")
                return@get
            }
            if (!CompanionAuth.isValid(call.request.queryParameters["token"])) {
                call.respond(HttpStatusCode.Unauthorized, "Invalid token")
                return@get
            }
            val threadId = call.parameters["threadId"]?.toLongOrNull()
                ?: return@get call.respond(HttpStatusCode.BadRequest)
            val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 50
            val offset = call.request.queryParameters["offset"]?.toIntOrNull() ?: 0
            call.respond(SmsSyncService.messagesJson(context, threadId, limit, offset))
        }

        post("/api/quanta/v1/sms/send") {
            if (!context.config.companionWebEnabled) {
                call.respond(HttpStatusCode.NotFound, "Companion disabled")
                return@post
            }
            if (!CompanionAuth.isValid(call.request.queryParameters["token"])) {
                call.respond(HttpStatusCode.Unauthorized, "Invalid token")
                return@post
            }
            val body = call.receive<SmsSendRequest>()
            val ok = SmsSyncService.sendMessage(context, body.addresses, body.messageBody, body.subId)
            call.respond(buildJsonObject { put("success", JsonPrimitive(ok)) })
        }

        post("/api/quanta/v1/findmyphone") {
            if (!context.config.companionWebEnabled) {
                call.respond(HttpStatusCode.NotFound, "Companion disabled")
                return@post
            }
            if (!CompanionAuth.isValid(call.request.queryParameters["token"])) {
                call.respond(HttpStatusCode.Unauthorized, "Invalid token")
                return@post
            }
            FindMyPhonePlugin.ringPhone(context)
            call.respond(HttpStatusCode.OK)
        }

        post("/api/quanta/v1/packet") {
            val envelope = call.receive<QuantaPacketEnvelope>()
            val peerFingerprint = envelope.senderFingerprint
            if (context.config.isNearbyBlocked(peerFingerprint)) {
                call.respond(HttpStatusCode.Forbidden, "Blocked")
                return@post
            }
            val packet = unwrapPacket(peerFingerprint, envelope.packet)
            val response = runBlocking {
                NearbyPluginHub.dispatch(context, peerFingerprint, packet)
            }
            if (response != null) {
                call.respond(response)
            } else {
                call.respond(HttpStatusCode.NoContent)
            }
        }
        }
    }

    private fun unwrapPacket(peerFingerprint: String, packet: QuantaPacket): QuantaPacket {
        if (packet.type != "quanta.encrypted") return packet
        val encoded = packet.body["payload"]?.toString()?.trim('"') ?: return packet
        val raw = android.util.Base64.decode(encoded, android.util.Base64.NO_WRAP)
        val decrypted = NearbyE2EEncryption.decryptPayload(context, peerFingerprint, raw)
            ?: return packet
        return NearbyJson.instance.decodeFromString<QuantaPacket>(String(decrypted, Charsets.UTF_8))
    }

    @kotlinx.serialization.Serializable
    private data class SmsSendRequest(
        val addresses: List<String>,
        val messageBody: String,
        val subId: Int? = null,
    )

    private companion object {
        const val TAG = "NearbyServer"
    }
}
