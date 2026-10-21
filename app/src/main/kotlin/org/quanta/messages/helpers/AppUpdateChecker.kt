package org.quanta.messages.helpers

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.BuildConfig
import org.quanta.messages.R
import org.quanta.messages.extensions.config
import java.io.File
import java.util.concurrent.TimeUnit

object AppUpdateChecker {

    private const val GITHUB_LATEST_URL =
        "https://api.github.com/repos/quantumfiduciary/QuantaSMS/releases/latest"
    private const val CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L
    private const val UPDATE_CHANNEL_ID = "quanta_app_updates"
    private const val UPDATE_NOTIFICATION_ID = 53318

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    data class ReleaseInfo(
        val version: String,
        val downloadUrl: String,
        val releaseNotes: String,
    )

    fun maybeCheckOnLaunch(activity: Activity) {
        val config = activity.config
        if (config.localOnlyMode) return
        if (config.appUpdateMode == APP_UPDATE_MODE_OFF) return
        val now = System.currentTimeMillis()
        if (now - config.appUpdateLastCheckMs < CHECK_INTERVAL_MS) return
        config.appUpdateLastCheckMs = now
        checkForUpdate(
            activity = activity,
            manual = false,
            onComplete = null,
        )
    }

    fun checkForUpdate(
        activity: Activity,
        manual: Boolean,
        onComplete: ((Boolean) -> Unit)?,
    ) {
        if (activity.config.localOnlyMode) {
            activity.runOnUiThread {
                activity.toast(R.string.app_update_local_only_blocked)
                onComplete?.invoke(false)
            }
            return
        }
        if (manual) {
            activity.toast(org.fossify.commons.R.string.loading)
        }
        ensureBackgroundThread {
            val result = runCatching { fetchLatestRelease() }
            activity.runOnUiThread {
                result.fold(
                    onSuccess = { release ->
                        handleReleaseResult(activity, release, manual, onComplete)
                    },
                    onFailure = {
                        if (manual) {
                            activity.toast(getString(activity, R.string.app_update_check_failed))
                        }
                        onComplete?.invoke(false)
                    },
                )
            }
        }
    }

    private fun handleReleaseResult(
        activity: Activity,
        release: ReleaseInfo?,
        manual: Boolean,
        onComplete: ((Boolean) -> Unit)?,
    ) {
        if (release == null) {
            if (manual) {
                activity.toast(R.string.app_update_none)
            }
            onComplete?.invoke(false)
            return
        }
        if (!isNewerVersion(release.version, BuildConfig.VERSION_NAME)) {
            if (manual) {
                activity.toast(R.string.app_update_none)
            }
            onComplete?.invoke(false)
            return
        }
        if (!manual &&
            release.version == activity.config.appUpdateDismissedVersion &&
            activity.config.appUpdateMode == APP_UPDATE_MODE_NOTIFY
        ) {
            onComplete?.invoke(false)
            return
        }
        if (activity.config.appUpdateMode == APP_UPDATE_MODE_AUTO && isOnWifi(activity)) {
            downloadAndPromptInstall(activity, release, autoStarted = true)
            onComplete?.invoke(true)
            return
        }
        showUpdateDialog(activity, release)
        onComplete?.invoke(true)
    }

    private fun showUpdateDialog(activity: Activity, release: ReleaseInfo) {
        val notes = release.releaseNotes.trim().take(1200)
        val message = buildString {
            append(activity.getString(R.string.app_update_available, release.version))
            if (notes.isNotEmpty()) {
                append("\n\n")
                append(notes)
            }
        }
        ConfirmationDialog(
            activity = activity,
            message = message,
            positive = R.string.app_update_download,
            negative = org.fossify.commons.R.string.later,
        ) {
            downloadAndPromptInstall(activity, release, autoStarted = false)
        }
        activity.config.appUpdateDismissedVersion = release.version
    }

    private fun downloadAndPromptInstall(
        activity: Activity,
        release: ReleaseInfo,
        autoStarted: Boolean,
    ) {
        if (!autoStarted) {
            activity.toast(org.fossify.commons.R.string.loading)
        }
        ensureBackgroundThread {
            ensureUpdateChannel(activity)
            showDownloadProgress(activity, release.version, indeterminate = true)
            val file = runCatching { downloadApk(activity, release) }.getOrNull()
            activity.runOnUiThread {
                cancelDownloadProgress(activity)
                if (file == null) {
                    activity.toast(R.string.app_update_download_failed)
                    return@runOnUiThread
                }
                val verified = ApkSignatureVerifier.verifyUpdateApk(activity, file)
                if (!verified.ok) {
                    file.delete()
                    activity.toast(R.string.app_update_signature_failed)
                    return@runOnUiThread
                }
                ConfirmationDialog(
                    activity = activity,
                    message = activity.getString(R.string.app_update_ready, release.version),
                    positive = R.string.app_update_install,
                    negative = org.fossify.commons.R.string.cancel,
                ) {
                    installApk(activity, file)
                }
            }
        }
    }

    private fun fetchLatestRelease(): ReleaseInfo? {
        val request = Request.Builder()
            .url(GITHUB_LATEST_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "QuantaSMS/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            val payload = json.decodeFromString(GithubReleaseResponse.serializer(), body)
            val version = payload.tagName.removePrefix("v").trim()
            val asset = payload.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?: return null
            return ReleaseInfo(
                version = version,
                downloadUrl = asset.browserDownloadUrl,
                releaseNotes = payload.body.orEmpty(),
            )
        }
    }

    private fun downloadApk(context: Context, release: ReleaseInfo): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, "QuantaSMS-${release.version}.apk")
        val request = Request.Builder()
            .url(release.downloadUrl)
            .header("User-Agent", "QuantaSMS/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body ?: error("empty body")
            val totalBytes = body.contentLength()
            body.byteStream().use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            val percent = ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100)
                            if (percent != lastPercent && percent % 5 == 0) {
                                lastPercent = percent
                                showDownloadProgress(context, release.version, percent = percent)
                            }
                        }
                    }
                }
            }
        }
        return file
    }

    private fun ensureUpdateChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(UPDATE_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            UPDATE_CHANNEL_ID,
            context.getString(R.string.app_update_download),
            NotificationManager.IMPORTANCE_LOW,
        )
        manager.createNotificationChannel(channel)
    }

    private fun showDownloadProgress(
        context: Context,
        version: String,
        percent: Int = 0,
        indeterminate: Boolean = false,
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_settings_about_vector)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (indeterminate) {
            builder.setContentTitle(context.getString(R.string.app_update_download))
                .setContentText(version)
                .setProgress(0, 0, true)
        } else {
            builder.setContentTitle(context.getString(R.string.app_update_download))
                .setContentText(context.getString(R.string.app_update_downloading, percent))
                .setProgress(100, percent, false)
        }
        manager.notify(UPDATE_NOTIFICATION_ID, builder.build())
    }

    private fun cancelDownloadProgress(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(UPDATE_NOTIFICATION_ID)
    }

    fun installApk(activity: Activity, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            activity,
            "${activity.packageName}.provider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(intent)
    }

    fun isNewerVersion(latest: String, current: String): Boolean {
        fun parse(version: String): List<Int> {
            return version.removePrefix("v").trim()
                .split(".", "-", "_")
                .map { part -> part.filter(Char::isDigit).toIntOrNull() ?: 0 }
        }
        val latestParts = parse(latest)
        val currentParts = parse(current)
        val max = maxOf(latestParts.size, currentParts.size)
        for (index in 0 until max) {
            val lv = latestParts.getOrElse(index) { 0 }
            val cv = currentParts.getOrElse(index) { 0 }
            if (lv != cv) return lv > cv
        }
        return false
    }

    fun updateModeLabel(context: Context): String {
        return when (context.config.appUpdateMode) {
            APP_UPDATE_MODE_AUTO -> context.getString(R.string.app_update_mode_auto)
            APP_UPDATE_MODE_OFF -> context.getString(R.string.app_update_mode_off)
            else -> context.getString(R.string.app_update_mode_notify)
        }
    }

    private fun isOnWifi(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun getString(context: Context, id: Int): String = context.getString(id)

    @Serializable
    private data class GithubReleaseResponse(
        @SerialName("tag_name") val tagName: String,
        val body: String? = null,
        val assets: List<GithubAsset> = emptyList(),
    )

    @Serializable
    private data class GithubAsset(
        val name: String,
        @SerialName("browser_download_url") val browserDownloadUrl: String,
    )
}
