package org.quanta.messages.ai

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.quanta.messages.extensions.config
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object GgufDownloadManager {

    data class Progress(val bytesRead: Long, val totalBytes: Long?, val done: Boolean, val error: String? = null)

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .build()

    fun download(
        context: Context,
        preset: QuantaAiModelPreset,
        onProgress: (Progress) -> Unit,
    ) {
        val url = preset.ggufUrl ?: run {
            onProgress(Progress(0, null, true, "No download URL"))
            return
        }
        val dest = QuantaAiModelCatalog.localGgufFile(context, preset)
            ?: run {
                onProgress(Progress(0, null, true, "Invalid model file"))
                return
            }

        runCatching {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Download failed: HTTP ${response.code}")
                }
                val body = response.body ?: error("Empty body")
                val total = body.contentLength().takeIf { it > 0 }
                dest.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    FileOutputStream(dest).use { output ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        var downloaded = 0L
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            onProgress(Progress(downloaded, total, false))
                        }
                    }
                }
                context.config.aiDownloadedModelId = preset.id
                onProgress(Progress(dest.length(), total, true))
            }
        }.onFailure {
            dest.delete()
            onProgress(Progress(0, null, true, it.message ?: "Download failed"))
        }
    }

    fun deleteModel(context: Context, preset: QuantaAiModelPreset) {
        QuantaAiModelCatalog.localGgufFile(context, preset)?.delete()
        if (context.config.aiDownloadedModelId == preset.id) {
            context.config.aiDownloadedModelId = ""
        }
    }

    fun downloadedSize(context: Context, preset: QuantaAiModelPreset): String {
        val file = QuantaAiModelCatalog.localGgufFile(context, preset) ?: return ""
        if (!file.exists()) return ""
        val mb = file.length() / (1024 * 1024)
        return "${mb} MB"
    }
}
