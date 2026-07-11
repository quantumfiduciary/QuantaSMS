package org.quanta.messages.helpers

import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import org.quanta.messages.extensions.config

object ClipboardAutoClear {

    private val handler = Handler(Looper.getMainLooper())
    private var clearRunnable: Runnable? = null
    private var listener: ClipboardManager.OnPrimaryClipChangedListener? = null

    fun applyState(context: Context) {
        val appContext = context.applicationContext
        if (appContext.config.clipboardClearSeconds <= 0) {
            detach(appContext)
            return
        }
        if (listener != null) return
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val l = ClipboardManager.OnPrimaryClipChangedListener {
            schedule(appContext)
        }
        listener = l
        clipboard.addPrimaryClipChangedListener(l)
    }

    fun schedule(context: Context) {
        val seconds = context.applicationContext.config.clipboardClearSeconds
        if (seconds <= 0) return
        clearRunnable?.let { handler.removeCallbacks(it) }
        val runnable = Runnable { clearClipboard(context.applicationContext) }
        clearRunnable = runnable
        handler.postDelayed(runnable, seconds * 1000L)
    }

    private fun detach(context: Context) {
        clearRunnable?.let { handler.removeCallbacks(it) }
        clearRunnable = null
        val l = listener ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.removePrimaryClipChangedListener(l)
        listener = null
    }

    private fun clearClipboard(context: Context) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.clearPrimaryClip()
        }
    }
}
