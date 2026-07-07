package org.quanta.messages.voice

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.util.UUID
import java.util.concurrent.TimeUnit

object EdgeTtsClient {

    private const val TRUSTED_CLIENT_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4"
    private const val CHROMIUM_FULL_VERSION = "130.0.2849.68"
    private const val OUTPUT_FORMAT = "audio-24khz-48kbitrate-mono-mp3"

    val POPULAR_VOICES = listOf(
        "en-US-JennyNeural" to "Jenny (US English)",
        "en-US-GuyNeural" to "Guy (US English)",
        "en-GB-SoniaNeural" to "Sonia (British)",
        "en-GB-RyanNeural" to "Ryan (British)",
        "es-ES-ElviraNeural" to "Elvira (Spanish)",
        "fr-FR-DeniseNeural" to "Denise (French)",
        "de-DE-KatjaNeural" to "Katja (German)",
        "ja-JP-NanamiNeural" to "Nanami (Japanese)",
        "zh-CN-XiaoxiaoNeural" to "Xiaoxiao (Chinese)",
    )

    private val client = OkHttpClient.Builder()
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun synthesize(
        text: String,
        voice: String,
        rate: String = "+0%",
        pitch: String = "+0Hz",
    ): ByteArray {
        val connectionId = UUID.randomUUID().toString().replace("-", "")
        val requestId = UUID.randomUUID().toString().replace("-", "")
        val url =
            "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1" +
                "?TrustedClientToken=$TRUSTED_CLIENT_TOKEN&ConnectionId=$connectionId"

        val request = Request.Builder()
            .url(url)
            .header("Pragma", "no-cache")
            .header("Cache-Control", "no-cache")
            .header("Origin", "chrome-extension://jdiccldimpdaiknpchoillixfnmmhnmm")
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/$CHROMIUM_FULL_VERSION Safari/537.36 Edg/$CHROMIUM_FULL_VERSION"
            )
            .build()

        val audioBuffer = mutableListOf<Byte>()
        val lock = Object()
        var error: Exception? = null
        var completed = false

        val escaped = text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

        val ssml = """
            <speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='en-US'>
              <voice name='$voice'>
                <prosody rate='$rate' pitch='$pitch' volume='+0%'>
                  $escaped
                </prosody>
              </voice>
            </speak>
        """.trimIndent()

        val configMessage = buildMessage(
            path = "speech.config",
            requestId = requestId,
            contentType = "application/json; charset=utf-8",
            body = """
                {
                  "context": {
                    "synthesis": {
                      "audio": {
                        "metadataoptions": {
                          "sentenceBoundaryEnabled": "false",
                          "wordBoundaryEnabled": "false"
                        },
                        "outputFormat": "$OUTPUT_FORMAT"
                      }
                    }
                  }
                }
            """.trimIndent()
        )

        val ssmlMessage = buildMessage(
            path = "ssml",
            requestId = requestId,
            contentType = "application/ssml+xml",
            body = ssml
        )

        val ws = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(configMessage)
                webSocket.send(ssmlMessage)
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val data = bytes.toByteArray()
                if (data.size < 2) return
                val headerEnd = findHeaderEnd(data) ?: return
                val header = String(data, 0, headerEnd, Charsets.UTF_8)
                if (header.contains("Path:audio")) {
                    val audioStart = headerEnd + 2
                    if (audioStart < data.size) {
                        synchronized(audioBuffer) {
                            for (i in audioStart until data.size) {
                                audioBuffer.add(data[i])
                            }
                        }
                    }
                } else if (header.contains("Path:turn.end")) {
                    synchronized(lock) {
                        completed = true
                        lock.notifyAll()
                    }
                    webSocket.close(1000, null)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                error = Exception(t.message ?: "Edge TTS connection failed")
                synchronized(lock) {
                    completed = true
                    lock.notifyAll()
                }
            }
        })

        synchronized(lock) {
            if (!completed) {
                lock.wait(30_000)
            }
        }

        ws.cancel()
        error?.let { throw it }
        if (audioBuffer.isEmpty()) {
            throw IllegalStateException("No audio received from Edge TTS")
        }
        return audioBuffer.toByteArray()
    }

    private fun buildMessage(path: String, requestId: String, contentType: String, body: String): String {
        val timestamp = java.time.Instant.now().toString()
        return "Path: $path\r\n" +
            "X-RequestId: $requestId\r\n" +
            "X-Timestamp: $timestamp\r\n" +
            "Content-Type: $contentType\r\n" +
            "\r\n" +
            body
    }

    private fun findHeaderEnd(data: ByteArray): Int? {
        for (i in 0 until data.size - 3) {
            if (data[i] == '\r'.code.toByte() &&
                data[i + 1] == '\n'.code.toByte() &&
                data[i + 2] == '\r'.code.toByte() &&
                data[i + 3] == '\n'.code.toByte()
            ) {
                return i
            }
        }
        return null
    }
}
