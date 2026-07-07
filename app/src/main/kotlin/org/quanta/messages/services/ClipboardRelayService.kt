package org.quanta.messages.services

import android.content.ClipboardManager
import android.content.Context
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.plugins.impl.ClipboardSyncPlugin

object ClipboardRelayService {

    private var listener: ClipboardManager.OnPrimaryClipChangedListener? = null

    fun start(context: Context) {
        if (!context.config.companionClipboard) {
            stop(context)
            return
        }
        if (listener != null) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val l = ClipboardManager.OnPrimaryClipChangedListener {
            val clip = clipboard.primaryClip ?: return@OnPrimaryClipChangedListener
            if (clip.itemCount == 0) return@OnPrimaryClipChangedListener
            val text = clip.getItemAt(0).coerceToText(context)?.toString() ?: return@OnPrimaryClipChangedListener
            ClipboardSyncPlugin.onLocalClipboardChanged(context.applicationContext, text)
        }
        listener = l
        clipboard.addPrimaryClipChangedListener(l)
    }

    fun stop(context: Context) {
        val l = listener ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.removePrimaryClipChangedListener(l)
        listener = null
    }
}
