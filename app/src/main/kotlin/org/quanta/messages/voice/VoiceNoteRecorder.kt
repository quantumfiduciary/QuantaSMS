package org.quanta.messages.voice

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import org.quanta.messages.helpers.PersonalNotesRepository
import java.io.File

data class VoiceRecording(val path: String, val durationMs: Long)

class VoiceNoteRecorder(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAt = 0L

    val isRecording: Boolean
        get() = mediaRecorder != null

    fun start(): Boolean {
        if (isRecording) return false
        val dir = PersonalNotesRepository.voiceNotesDir(context)
        val file = File(dir, "note_${System.currentTimeMillis()}.m4a")
        outputFile = file
        return try {
            mediaRecorder = createRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            startedAt = System.currentTimeMillis()
            true
        } catch (_: Exception) {
            cancel()
            false
        }
    }

    fun stop(): VoiceRecording? {
        val recorder = mediaRecorder ?: return null
        val file = outputFile
        mediaRecorder = null
        outputFile = null
        return try {
            recorder.stop()
            recorder.release()
            val duration = System.currentTimeMillis() - startedAt
            val path = file?.absolutePath
            if (path != null && duration >= MIN_DURATION_MS && file.exists()) {
                VoiceRecording(path, duration)
            } else {
                file?.delete()
                null
            }
        } catch (_: Exception) {
            file?.delete()
            null
        }
    }

    fun cancel() {
        runCatching { mediaRecorder?.stop() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        outputFile?.delete()
        outputFile = null
    }

    private fun createRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    companion object {
        private const val MIN_DURATION_MS = 500L
    }
}
