package org.quanta.messages.voice

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import java.util.Locale

object VoiceNotePlayer {

    private var player: MediaPlayer? = null
    private var currentPath: String? = null
    private var progressHandler: Handler? = null
    var onPlaybackChanged: ((playingPath: String?) -> Unit)? = null
    var onProgress: ((path: String, positionMs: Int, durationMs: Int) -> Unit)? = null

    fun isPlaying(path: String): Boolean {
        return currentPath == path && player?.isPlaying == true
    }

    fun isActive(path: String): Boolean = currentPath == path && player != null

    fun toggle(context: Context, path: String, knownDurationMs: Long = 0) {
        if (currentPath == path && player != null) {
            if (player?.isPlaying == true) {
                player?.pause()
                stopProgressLoop()
                onPlaybackChanged?.invoke(path)
            } else {
                player?.start()
                startProgressLoop(knownDurationMs)
                onPlaybackChanged?.invoke(path)
            }
        } else {
            play(context, path, knownDurationMs)
        }
    }

    fun play(context: Context, path: String, knownDurationMs: Long = 0) {
        stop()
        try {
            player = MediaPlayer().apply {
                setDataSource(path)
                setOnCompletionListener {
                    currentPath = null
                    stopProgressLoop()
                    onPlaybackChanged?.invoke(null)
                    releasePlayer()
                }
                setOnPreparedListener { mp ->
                    mp.start()
                    currentPath = path
                    onPlaybackChanged?.invoke(path)
                    startProgressLoop(knownDurationMs)
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            releasePlayer()
            currentPath = null
            onPlaybackChanged?.invoke(null)
        }
    }

    fun seekTo(path: String, fraction: Float, knownDurationMs: Long) {
        val mp = player ?: return
        if (currentPath != path) return
        val duration = if (mp.duration > 0) mp.duration else knownDurationMs.toInt()
        if (duration <= 0) return
        val target = (duration * fraction.coerceIn(0f, 1f)).toInt()
        mp.seekTo(target)
        onProgress?.invoke(path, target, duration)
    }

    fun stop() {
        stopProgressLoop()
        runCatching { player?.stop() }
        releasePlayer()
        currentPath = null
        onPlaybackChanged?.invoke(null)
    }

    fun release() {
        stop()
        onPlaybackChanged = null
        onProgress = null
    }

    private fun releasePlayer() {
        runCatching { player?.release() }
        player = null
    }

    private fun startProgressLoop(fallbackDurationMs: Long) {
        stopProgressLoop()
        progressHandler = Handler(Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                val mp = player
                val path = currentPath
                if (mp != null && path != null && mp.isPlaying) {
                    val duration = if (mp.duration > 0) mp.duration else fallbackDurationMs.toInt()
                    onProgress?.invoke(path, mp.currentPosition, duration)
                    progressHandler?.postDelayed(this, 80)
                }
            }
        }
        progressHandler?.post(runnable)
    }

    private fun stopProgressLoop() {
        progressHandler?.removeCallbacksAndMessages(null)
        progressHandler = null
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}
