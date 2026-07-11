package org.quanta.messages.helpers

import android.content.Context
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.NearbyManager
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Fail-safe crash handler. Persists the last crash stack trace and breaks Nearby crash loops by
 * disabling Nearby on any uncaught exception while it is enabled.
 */
object QuantaCrashGuard {

    private const val CRASH_FILE = "quanta_last_crash.txt"

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val trace = stackTraceString(throwable)
                writeCrashFile(appContext, trace)
                if (appContext.config.nearbyEnabled) {
                    if (isRecoverableNearbyFailure(throwable)) {
                        NearbyManager.gracefulDisable(
                            appContext,
                            nearbyFailureReason(throwable),
                        )
                        return@setDefaultUncaughtExceptionHandler
                    }
                    appContext.config.setNearbyEnabledCommit(false)
                    appContext.config.nearbyStartPending = false
                    appContext.config.nearbyCrashCount = appContext.config.nearbyCrashCount + 1
                    appContext.config.nearbyLastDisableReason =
                        "App crashed while Nearby was active (${throwable.javaClass.simpleName})"
                }
            } catch (_: Throwable) {
                // Never let the guard itself get in the way of the real crash report.
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun readCrashLog(context: Context): String {
        val file = File(context.applicationContext.filesDir, CRASH_FILE)
        if (!file.exists()) return "(no crash log yet)"
        return file.readText().takeLast(12_000)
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

    private fun isRecoverableNearbyFailure(throwable: Throwable): Boolean {
        return isPortBindFailure(throwable) ||
            isCioHttpsUnsupported(throwable) ||
            isCryptoProviderFailure(throwable)
    }

    private fun isCryptoProviderFailure(throwable: Throwable): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            if (current is java.security.NoSuchAlgorithmException &&
                current.message?.contains("X25519", ignoreCase = true) == true
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun isCioHttpsUnsupported(throwable: Throwable): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            if (current is UnsupportedOperationException &&
                current.message?.contains("HTTPS", ignoreCase = true) == true
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun nearbyFailureReason(throwable: Throwable): String {
        return when {
            isCryptoProviderFailure(throwable) ->
                "Nearby crypto error (X25519). Update the app and try enabling again."
            isCioHttpsUnsupported(throwable) ->
                "Nearby server error (HTTPS unsupported on this device). Update the app and try again."
            isPortBindFailure(throwable) ->
                "Nearby port conflict (${throwable.javaClass.simpleName}). Try enabling again."
            else -> "Nearby error (${throwable.javaClass.simpleName})"
        }
    }

    private fun isPortBindFailure(throwable: Throwable): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            if (current is java.net.BindException) return true
            val message = current.message.orEmpty()
            if (message.contains("Address already in use", ignoreCase = true)) return true
            if (message.contains("EADDRINUSE", ignoreCase = true)) return true
            current = current.cause
        }
        return false
    }
}
