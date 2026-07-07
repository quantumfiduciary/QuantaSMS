package org.quanta.messages.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.R
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.TTS_ENGINE_EDGE
import org.quanta.messages.helpers.TTS_ENGINE_SYSTEM
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class TtsManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = AtomicBoolean(false)
    private var mediaPlayer: MediaPlayer? = null
    private var onDoneCallback: (() -> Unit)? = null

    init {
        textToSpeech = TextToSpeech(appContext) { status ->
            ttsReady.set(status == TextToSpeech.SUCCESS)
        }
    }

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        if (text.isBlank()) {
            onDone?.invoke()
            return
        }
        stop()
        onDoneCallback = onDone
        val engine = appContext.config.ttsEngine
        if (engine == TTS_ENGINE_EDGE && appContext.config.canUseEdgeTts()) {
            speakWithEdge(text, onDone)
        } else {
            speakWithSystem(text, onDone)
        }
    }

    fun speakSequence(texts: List<String>, onDone: (() -> Unit)? = null) {
        val queue = texts.map { it.trim() }.filter { it.isNotEmpty() }
        if (queue.isEmpty()) {
            onDone?.invoke()
            return
        }
        fun speakAt(index: Int) {
            if (index >= queue.size) {
                onDone?.invoke()
                return
            }
            speak(queue[index]) { speakAt(index + 1) }
        }
        speakAt(0)
    }

    fun stop() {
        try {
            textToSpeech?.stop()
            mediaPlayer?.run {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun shutdown() {
        stop()
        textToSpeech?.shutdown()
        textToSpeech = null
    }

    private fun speakWithSystem(text: String, onDone: (() -> Unit)?) {
        val tts = textToSpeech ?: return
        if (!ttsReady.get()) {
            appContext.toast(R.string.tts_not_ready)
            onDone?.invoke()
            return
        }
        val rate = appContext.config.ttsSpeechRate
        val pitch = appContext.config.ttsSpeechPitch
        tts.setSpeechRate(rate)
        tts.setPitch(pitch)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                onDone?.invoke()
                onDoneCallback = null
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onDone?.invoke()
                onDoneCallback = null
            }
        })
        val utteranceId = "quanta_${System.currentTimeMillis()}"
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), utteranceId)
    }

    private fun speakWithEdge(text: String, onDone: (() -> Unit)?) {
        ensureBackgroundThread {
            try {
                val voice = appContext.config.edgeTtsVoice
                val ratePercent = ((appContext.config.ttsSpeechRate - 1f) * 100).toInt()
                val pitchHz = ((appContext.config.ttsSpeechPitch - 1f) * 50).toInt()
                val audio = EdgeTtsClient.synthesize(
                    text = text,
                    voice = voice,
                    rate = "${if (ratePercent >= 0) "+" else ""}$ratePercent%",
                    pitch = "${if (pitchHz >= 0) "+" else ""}${pitchHz}Hz",
                )
                val cacheFile = File(appContext.cacheDir, "edge_tts_${System.currentTimeMillis()}.mp3")
                cacheFile.writeBytes(audio)
                playAudioFile(cacheFile, onDone)
            } catch (e: Exception) {
                appContext.toast(e.localizedMessage ?: appContext.getString(R.string.tts_edge_failed))
                speakWithSystem(text, onDone)
            }
        }
    }

    private fun playAudioFile(file: File, onDone: (() -> Unit)?) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            try {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(file.absolutePath)
                    setOnCompletionListener {
                        file.delete()
                        onDone?.invoke()
                        onDoneCallback = null
                    }
                    setOnErrorListener { _, _, _ ->
                        file.delete()
                        onDone?.invoke()
                        onDoneCallback = null
                        true
                    }
                    prepare()
                    start()
                }
            } catch (e: Exception) {
                file.delete()
                appContext.toast(R.string.tts_edge_failed)
                onDone?.invoke()
            }
        }
    }

    fun getAvailableSystemLocales(): List<Locale> {
        return textToSpeech?.availableLanguages?.toList().orEmpty().sortedBy { it.displayName }
    }

    companion object {
        @Volatile
        private var instance: TtsManager? = null

        fun getInstance(context: Context): TtsManager {
            return instance ?: synchronized(this) {
                instance ?: TtsManager(context).also { instance = it }
            }
        }
    }
}
