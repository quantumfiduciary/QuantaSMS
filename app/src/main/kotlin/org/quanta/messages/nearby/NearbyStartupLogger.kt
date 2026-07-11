package org.quanta.messages.nearby

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NearbyStartupLogger {

    private const val LOG_FILE = "quanta_nearby_startup.log"
    private const val MAX_LOG_BYTES = 32_768

    fun log(context: Context, step: String, error: Throwable? = null) {
        runCatching {
            val file = File(context.applicationContext.filesDir, LOG_FILE)
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
            val line = buildString {
                append(timestamp)
                append(" | ")
                append(step)
                if (error != null) {
                    append("\n")
                    append(stackTraceString(error))
                }
                append("\n")
            }
            file.appendText(line)
            trimIfNeeded(file)
        }
    }

    fun readLog(context: Context): String {
        val file = File(context.applicationContext.filesDir, LOG_FILE)
        if (!file.exists()) return "(no startup log yet)"
        return file.readText().takeLast(12_000)
    }

    fun clear(context: Context) {
        runCatching {
            File(context.applicationContext.filesDir, LOG_FILE).delete()
        }
    }

    private fun trimIfNeeded(file: File) {
        if (file.length() <= MAX_LOG_BYTES) return
        val text = file.readText()
        file.writeText(text.takeLast(MAX_LOG_BYTES / 2))
    }

    private fun stackTraceString(throwable: Throwable): String {
        val writer = StringWriter()
        PrintWriter(writer).use { throwable.printStackTrace(it) }
        return writer.toString()
    }
}
