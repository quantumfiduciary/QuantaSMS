package org.quanta.messages.helpers

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import org.quanta.messages.extensions.config

object UiSoundHelper {

    fun playClick(context: Context) {
        if (!context.config.uiClickSoundEnabled) return
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 40)
            try {
                tone.startTone(ToneGenerator.TONE_PROP_ACK, 35)
            } finally {
                tone.release()
            }
        }
    }
}
