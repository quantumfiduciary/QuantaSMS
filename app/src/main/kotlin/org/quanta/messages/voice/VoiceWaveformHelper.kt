package org.quanta.messages.voice

import java.io.File
import kotlin.math.max

object VoiceWaveformHelper {

    private const val DEFAULT_BARS = 32

    private val cache = mutableMapOf<String, IntArray>()

    fun getWaveform(path: String, bars: Int = DEFAULT_BARS): IntArray {
        return cache.getOrPut(path) {
            computeWaveform(path, bars)
        }
    }

    private fun computeWaveform(path: String, bars: Int): IntArray {
        val file = File(path)
        if (!file.exists() || file.length() == 0L) {
            return IntArray(bars) { 8 }
        }
        val bytes = file.readBytes()
        if (bytes.isEmpty()) {
            return IntArray(bars) { 8 }
        }
        val chunkSize = max(1, bytes.size / bars)
        return IntArray(bars) { index ->
            val start = index * chunkSize
            val end = minOf((index + 1) * chunkSize, bytes.size)
            var peak = 0
            for (i in start until end) {
                peak = max(peak, kotlin.math.abs(bytes[i].toInt()))
            }
            peak.coerceIn(4, 255)
        }
    }
}
