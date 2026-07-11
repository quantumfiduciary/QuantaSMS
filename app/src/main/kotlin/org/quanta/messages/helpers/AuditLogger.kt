package org.quanta.messages.helpers

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import org.quanta.messages.extensions.config

object AuditLogger {
    private const val FILE_NAME = "quanta_audit.log"

    fun log(context: Context, event: String) {
        if (!context.config.auditLogEnabled) return
        val line = "${timestamp()} $event\n"
        runCatching {
            File(context.filesDir, FILE_NAME).appendText(line)
        }
    }

    fun readAll(context: Context): String {
        val file = File(context.filesDir, FILE_NAME)
        return if (file.exists()) file.readText() else ""
    }

    fun clear(context: Context) {
        runCatching {
            File(context.filesDir, FILE_NAME).delete()
        }
    }

    private fun timestamp(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
}
