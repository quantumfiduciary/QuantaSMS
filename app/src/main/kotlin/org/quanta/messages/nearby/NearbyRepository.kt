package org.quanta.messages.nearby

import android.content.Context
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.AuditLogger
import org.quanta.messages.helpers.NEARBY_TEXT_FILE_NAME
import org.quanta.messages.helpers.NEARBY_TEXT_MIME
import org.quanta.messages.models.Events
import org.quanta.messages.nearby.crypto.NearbyFileEncryption
import org.quanta.messages.crypto.QuantaSecureFile
import android.util.Base64
import org.quanta.messages.nearby.db.NearbyDatabase
import org.quanta.messages.nearby.db.NearbyMessageEntity
import org.quanta.messages.nearby.db.NearbyPeerEntity
import org.quanta.messages.nearby.helpers.NearbyNotificationHelper
import org.greenrobot.eventbus.EventBus
import java.io.File
import java.util.UUID

object NearbyRepository {

    private fun filesDir(context: Context) = File(context.filesDir, "nearby_files").apply { mkdirs() }

    fun saveIncoming(
        context: Context,
        senderFingerprint: String,
        senderAlias: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String?,
    ) {
        ensureBackgroundThread {
            val isTextMessage = fileName == NEARBY_TEXT_FILE_NAME ||
                (mimeType == NEARBY_TEXT_MIME && bytes.size < 64_000)
            val body = if (isTextMessage) bytes.toString(Charsets.UTF_8) else null
            val filePath = if (body == null) {
                val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val out = File(filesDir(context), "${System.currentTimeMillis()}_$safeName")
                NearbyFileEncryption.writeFile(context, out, bytes)
                out.absolutePath
            } else {
                null
            }
            persistMessage(
                context = context,
                peerFingerprint = senderFingerprint,
                peerAlias = senderAlias,
                body = body,
                filePath = filePath,
                fileName = if (body == null) fileName else null,
                mimeType = if (body == null) mimeType else null,
                isIncoming = true,
            )
            if (!context.config.isNearbyIncognito(senderFingerprint)) {
                NearbyNotificationHelper.showIncoming(
                    context = context,
                    fingerprint = senderFingerprint,
                    alias = senderAlias,
                    preview = body ?: fileName,
                )
            }
            AuditLogger.log(context, "nearby_receive from=$senderAlias")
        }
    }

    fun saveOutgoing(
        context: Context,
        peerFingerprint: String,
        peerAlias: String,
        body: String?,
        filePath: String?,
        fileName: String?,
        mimeType: String?,
    ) {
        ensureBackgroundThread {
            persistMessage(
                context = context,
                peerFingerprint = peerFingerprint,
                peerAlias = peerAlias,
                body = body,
                filePath = filePath,
                fileName = fileName,
                mimeType = mimeType,
                isIncoming = false,
            )
            AuditLogger.log(context, "nearby_send to=$peerAlias")
        }
    }

    private fun persistMessage(
        context: Context,
        peerFingerprint: String,
        peerAlias: String,
        body: String?,
        filePath: String?,
        fileName: String?,
        mimeType: String?,
        isIncoming: Boolean,
    ) {
        val dao = NearbyDatabase.getInstance(context).nearbyDao()
        val timestamp = System.currentTimeMillis()
        val preview = body?.take(120) ?: fileName ?: "File"
        val storedBody = encryptBodyIfNeeded(context, body)
        val message = NearbyMessageEntity(
            id = UUID.randomUUID().toString(),
            peerFingerprint = peerFingerprint,
            peerAlias = peerAlias,
            body = storedBody,
            filePath = filePath,
            fileName = fileName,
            mimeType = mimeType,
            isIncoming = isIncoming,
            timestamp = timestamp,
        )
        kotlinx.coroutines.runBlocking {
            dao.insertMessage(message)
            val existing = dao.getPeer(peerFingerprint)
            val unread = (existing?.unreadCount ?: 0) + if (isIncoming) 1 else 0
            dao.upsertPeer(
                NearbyPeerEntity(
                    fingerprint = peerFingerprint,
                    alias = peerAlias,
                    lastMessage = preview,
                    lastTimestamp = timestamp,
                    unreadCount = unread,
                ),
            )
        }
        EventBus.getDefault().post(Events.NearbyMessagesUpdated())
        EventBus.getDefault().post(Events.NearbyInboxUpdated())
    }

    fun getPeers(context: Context, includeIncognito: Boolean = true): List<NearbyPeerEntity> {
        return kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            NearbyDatabase.getInstance(context).nearbyDao().getPeers()
                .filter { includeIncognito || !context.config.isNearbyIncognito(it.fingerprint) }
        }
    }

    fun getInboxPeers(context: Context): List<NearbyPeerEntity> {
        return getPeers(context, includeIncognito = false).take(5)
    }

    fun getMessages(context: Context, fingerprint: String): List<NearbyMessageEntity> {
        return kotlinx.coroutines.runBlocking {
            NearbyDatabase.getInstance(context).nearbyDao().getMessages(fingerprint)
                .map { message ->
                    message.copy(body = decryptBodyIfNeeded(context, message.body))
                }
        }
    }

    fun markPeerRead(context: Context, fingerprint: String) {
        kotlinx.coroutines.runBlocking {
            NearbyDatabase.getInstance(context).nearbyDao().clearUnread(fingerprint)
        }
        EventBus.getDefault().post(Events.NearbyInboxUpdated())
    }

    fun readFileBytes(context: Context, path: String): ByteArray {
        return NearbyFileEncryption.readFile(context, File(path))
    }

    private fun encryptBodyIfNeeded(context: Context, body: String?): String? {
        if (body.isNullOrBlank() || !context.config.nearbyEncryptAtRest) return body
        val wrapped = QuantaSecureFile.encrypt(body.toByteArray(Charsets.UTF_8))
        return BODY_PREFIX + Base64.encodeToString(wrapped, Base64.NO_WRAP)
    }

    private fun decryptBodyIfNeeded(context: Context, body: String?): String? {
        if (body.isNullOrBlank() || !body.startsWith(BODY_PREFIX)) return body
        if (!context.config.nearbyEncryptAtRest) return body
        val bytes = Base64.decode(body.removePrefix(BODY_PREFIX), Base64.NO_WRAP)
        return runCatching {
            String(QuantaSecureFile.decrypt(bytes), Charsets.UTF_8)
        }.getOrDefault(body)
    }

    private const val BODY_PREFIX = "QNBODY1:"
}
