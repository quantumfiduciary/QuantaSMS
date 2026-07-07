package org.quanta.messages.nearby.server

import android.content.Context
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.engine.sslConnector
import io.ktor.server.netty.Netty
import io.ktor.server.netty.NettyApplicationEngine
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

class NearbyServer(
    private val context: Context,
    private val certBundle: NearbyCertificate.CertBundle,
    private val onRegister: (DeviceInfoDto, String) -> Unit,
) {
    private var server: EmbeddedServer<NettyApplicationEngine, NettyApplicationEngine.Configuration>? = null

    fun deviceInfo(): DeviceInfoDto {
        val config = context.config
        return DeviceInfoDto(
            alias = config.nearbyAlias,
            version = NEARBY_PROTOCOL_VERSION,
            deviceModel = android.os.Build.MODEL,
            deviceType = "mobile",
            fingerprint = certBundle.fingerprint,
            port = config.nearbyPort,
            protocol = "https",
            download = true,
            publicKey = org.quanta.messages.crypto.QuantaIdentity.getPublicKeyBase64(context),
            capabilities = NearbyPluginHub.enabledCapabilities(context),
        )
    }

    fun start() {
        stop()
        CompanionAuth.reset()
        val serverPort = context.config.nearbyPort
        server = embeddedServer(
            factory = Netty,
            configure = {
                sslConnector(
                    keyStore = certBundle.keyStore,
                    keyAlias = certBundle.alias,
                    keyStorePassword = { certBundle.password },
                    privateKeyPassword = { certBundle.password },
                ) {
                    host = "0.0.0.0"
                    port = serverPort
                }
            },
        ) {
            install(ContentNegotiation) { json(NearbyJson.instance) }
            configureRoutes()
        }.start(wait = false)
    }

    fun stop() {
        server?.stop(500, 1500)
        server = null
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
}
