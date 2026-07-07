package org.quanta.messages.crypto

import android.content.Context
import android.util.Base64
import org.quanta.messages.extensions.config

object DraftEncryption {

    private const val PREFIX = "QDRAFT1:"

    fun encryptIfEnabled(context: Context, body: String): String {
        if (!context.config.smsEncryptDrafts || body.isEmpty()) return body
        val wrapped = QuantaSecureFile.encrypt(body.toByteArray(Charsets.UTF_8))
        return PREFIX + Base64.encodeToString(wrapped, Base64.NO_WRAP)
    }

    fun decryptIfNeeded(context: Context, body: String): String {
        if (!body.startsWith(PREFIX)) return body
        val bytes = Base64.decode(body.removePrefix(PREFIX), Base64.NO_WRAP)
        return runCatching {
            String(QuantaSecureFile.decrypt(bytes), Charsets.UTF_8)
        }.getOrDefault(body)
    }
}
