package org.quanta.messages.helpers

import android.content.Context
import org.quanta.messages.extensions.config
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Fail-safe crash handler. Two goals:
 *  1. Persist the last crash stack trace to a file so it can be inspected after the fact.
 *  2. Break crash loops caused by an optional subsystem (currently Quanta Nearby): if a crash
 *     mentions the Nearby stack, disable Nearby so the next launch starts clean instead of
 *     crashing again immediately.
 *
 * The original (default) handler is always invoked afterwards so the OS still reports the crash.
 */
object QuantaCrashGuard {

    private const val CRASH_FILE = "quanta_last_crash.txt"

    private val nearbyMarkers = listOf(
        "org.quanta.messages.nearby",
        "org.quanta.messages.services.NearbyService",
        "org.quanta.messages.services.ClipboardRelayService",
        "NearbyManager",
        "NearbyDatabase",
        "sqlcipher",
        "io.ktor",
        "io.netty",
    )

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val trace = stackTraceString(throwable)
                writeCrashFile(appContext, trace)
                if (nearbyMarkers.any { trace.contains(it, ignoreCase = true) }) {
                    runCatching { appContext.config.nearbyEnabled = false }
                }
            } catch (_: Throwable) {
                // Never let the guard itself get in the way of the real crash report.
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun writeCrashFile(context: Context, trace: String) {
        runCatching {
            val header = "QuantaSMS crash @ ${System.currentTimeMillis()}\n\n"
            File(context.filesDir, CRASH_FILE).writeText(header + trace)
        }
    }

    private fun stackTraceString(throwable: Throwable): String {
        val writer = StringWriter()
        PrintWriter(writer).use { throwable.printStackTrace(it) }
        return writer.toString()
    }
}
