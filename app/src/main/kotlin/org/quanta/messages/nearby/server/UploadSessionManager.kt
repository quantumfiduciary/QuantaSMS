package org.quanta.messages.nearby.server

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class UploadSession(
    val sessionId: String,
    val tokens: Map<String, String>,
    val fileMeta: Map<String, FileMeta>,
    val senderFingerprint: String,
)

data class FileMeta(
    val fileName: String,
    val size: Long,
    val fileType: String?,
)

object UploadSessionManager {

    private val sessions = ConcurrentHashMap<String, UploadSession>()
    private val tokenIndex = ConcurrentHashMap<String, Pair<String, String>>()

    fun createSession(
        senderFingerprint: String,
        files: Map<String, FileMeta>,
    ): UploadSession {
        val sessionId = UUID.randomUUID().toString()
        val tokens = files.mapValues { UUID.randomUUID().toString() }
        val session = UploadSession(sessionId, tokens, files, senderFingerprint)
        sessions[sessionId] = session
        tokens.forEach { (fileId, token) ->
            tokenIndex[token] = sessionId to fileId
        }
        return session
    }

    fun validate(sessionId: String?, fileId: String?, token: String?): UploadSession? {
        if (sessionId == null || fileId == null || token == null) return null
        val session = sessions[sessionId] ?: return null
        if (session.tokens[fileId] != token) return null
        return session
    }

    fun getSession(sessionId: String): UploadSession? = sessions[sessionId]

    fun cancel(sessionId: String) {
        sessions.remove(sessionId)?.tokens?.values?.forEach { tokenIndex.remove(it) }
    }

    fun complete(sessionId: String) {
        cancel(sessionId)
    }
}
