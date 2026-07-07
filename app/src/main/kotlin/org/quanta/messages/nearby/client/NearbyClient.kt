package org.quanta.messages.nearby.client

import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.NEARBY_TEXT_FILE_NAME
import org.quanta.messages.helpers.NEARBY_TEXT_MIME
import org.quanta.messages.nearby.NearbyPeer
import org.quanta.messages.nearby.NearbyRepository
import org.quanta.messages.nearby.crypto.NearbyCertificate
import org.quanta.messages.nearby.crypto.NearbyE2EEncryption
import org.quanta.messages.nearby.crypto.NearbyPinnedTrustManager
import org.quanta.messages.nearby.protocol.DeviceInfoDto
import org.quanta.messages.nearby.protocol.FileMetadataDto
import org.quanta.messages.nearby.protocol.NearbyJson
import org.quanta.messages.nearby.protocol.PrepareUploadRequest
import org.quanta.messages.nearby.protocol.PrepareUploadResponse
import org.quanta.messages.nearby.plugins.QuantaPacket
import org.quanta.messages.nearby.plugins.QuantaPacketEnvelope
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class NearbyClient(
    private val context: Context,
    private val peer: NearbyPeer? = null,
) {

    private val certBundle = NearbyCertificate.loadOrCreate(context)
    private val client = buildHttpClient()

    fun register(peer: NearbyPeer, selfInfo: DeviceInfoDto): DeviceInfoDto? {
        val url = "${peer.baseUrl}/api/localsend/v2/register"
        val body = NearbyJson.instance.encodeToString(selfInfo)
        val request = Request.Builder()
            .url(url)
            .post(body.toRequestBody(JSON_MEDIA))
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val text = response.body?.string().orEmpty()
                NearbyJson.instance.decodeFromString<DeviceInfoDto>(text)
            }
        }.getOrNull()
    }

    fun sendText(peer: NearbyPeer, text: String, selfInfo: DeviceInfoDto): Boolean {
        val fileId = UUID.randomUUID().toString()
        val rawBytes = text.toByteArray(Charsets.UTF_8)
        val bytes = NearbyE2EEncryption.encryptPayload(context, peer.fingerprint, rawBytes)
        val files = mapOf(
            fileId to FileMetadataDto(
                id = fileId,
                fileName = NEARBY_TEXT_FILE_NAME,
                size = bytes.size.toLong(),
                fileType = NEARBY_TEXT_MIME,
            ),
        )
        return sendFiles(peer, selfInfo, files, mapOf(fileId to bytes)) { success ->
            if (success) {
                NearbyRepository.saveOutgoing(
                    context = context,
                    peerFingerprint = peer.fingerprint,
                    peerAlias = peer.alias,
                    body = text,
                    filePath = null,
                    fileName = null,
                    mimeType = null,
                )
            }
        }
    }

    fun sendFile(peer: NearbyPeer, uri: Uri, selfInfo: DeviceInfoDto, fileName: String, mimeType: String): Boolean {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return false
        val bytes = NearbyE2EEncryption.encryptPayload(context, peer.fingerprint, rawBytes)
        val fileId = UUID.randomUUID().toString()
        val files = mapOf(
            fileId to FileMetadataDto(
                id = fileId,
                fileName = fileName,
                size = bytes.size.toLong(),
                fileType = mimeType,
            ),
        )
        return sendFiles(peer, selfInfo, files, mapOf(fileId to bytes)) { success ->
            if (success) {
                NearbyRepository.saveOutgoing(
                    context = context,
                    peerFingerprint = peer.fingerprint,
                    peerAlias = peer.alias,
                    body = null,
                    filePath = uri.toString(),
                    fileName = fileName,
                    mimeType = mimeType,
                )
            }
        }
    }

    private fun sendFiles(
        peer: NearbyPeer,
        selfInfo: DeviceInfoDto,
        files: Map<String, FileMetadataDto>,
        payloads: Map<String, ByteArray>,
        onComplete: (Boolean) -> Unit,
    ): Boolean {
        val prepareUrl = buildString {
            append("${peer.baseUrl}/api/localsend/v2/prepare-upload")
            val pin = context.config.nearbyPin
            if (pin.isNotEmpty()) append("?pin=$pin")
        }
        val prepareBody = NearbyJson.instance.encodeToString(
            PrepareUploadRequest(info = selfInfo, files = files),
        )
        val prepareRequest = Request.Builder()
            .url(prepareUrl)
            .post(prepareBody.toRequestBody(JSON_MEDIA))
            .build()

        val prepareResponse = runCatching {
            client.newCall(prepareRequest).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val text = response.body?.string().orEmpty()
                NearbyJson.instance.decodeFromString<PrepareUploadResponse>(text)
            }
        }.getOrNull() ?: run {
            onComplete(false)
            return false
        }

        var allOk = true
        for ((fileId, token) in prepareResponse.files) {
            val bytes = payloads[fileId] ?: continue
            val uploadUrl =
                "${peer.baseUrl}/api/localsend/v2/upload" +
                    "?sessionId=${prepareResponse.sessionId}&fileId=$fileId&token=$token"
            val uploadRequest = Request.Builder()
                .url(uploadUrl)
                .post(bytes.toRequestBody("application/octet-stream".toMediaType()))
                .build()
            val ok = runCatching {
                client.newCall(uploadRequest).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (!ok) allOk = false
        }
        onComplete(allOk)
        return allOk
    }

    fun sendPacket(peer: NearbyPeer, packet: QuantaPacket): Boolean {
        val envelope = QuantaPacketEnvelope(
            senderFingerprint = certBundle.fingerprint,
            senderAlias = context.config.nearbyAlias,
            packet = packet,
        )
        val url = "${peer.baseUrl}/api/quanta/v1/packet"
        val body = NearbyJson.instance.encodeToString(envelope)
        val request = Request.Builder()
            .url(url)
            .post(body.toRequestBody(JSON_MEDIA))
            .build()
        return runCatching {
            client.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    private fun buildHttpClient(): OkHttpClient {
        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val pinEnabled = context.config.nearbyCertPinning
        val isTrusted = peer != null && context.config.isNearbyTrusted(peer.fingerprint)
        val trustManager = NearbyPinnedTrustManager(
            expectedFingerprint = peer?.fingerprint,
            pinEnabled = pinEnabled,
            isTrustedPeer = isTrusted,
            fallback = trustAll,
        )
        val trustManagers = arrayOf<TrustManager>(trustManager)
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, trustManagers, SecureRandom())
        return OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustManager)
            .hostnameVerifier { _, _ -> true }
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
