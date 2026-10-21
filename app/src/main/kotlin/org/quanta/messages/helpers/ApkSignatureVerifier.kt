package org.quanta.messages.helpers

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import java.io.File
import java.security.MessageDigest

/**
 * Ensures a downloaded APK is signed with the same certificate(s) as the
 * currently installed QuantaSMS build before prompting the user to install.
 * Mitigates supply-chain / release-hijack attacks on the update path.
 */
object ApkSignatureVerifier {

    data class VerifyResult(
        val ok: Boolean,
        val reason: String? = null,
    )

    fun verifyUpdateApk(context: Context, apkFile: File): VerifyResult {
        if (!apkFile.isFile || apkFile.length() < 1024L) {
            return VerifyResult(false, "invalid_apk")
        }

        val archiveInfo = getArchivePackageInfo(context, apkFile)
            ?: return VerifyResult(false, "unreadable_apk")

        if (archiveInfo.packageName != context.packageName) {
            return VerifyResult(false, "package_mismatch")
        }

        val installedSigs = getInstalledSignatures(context)
        val apkSigs = getArchiveSignatures(archiveInfo)
        if (installedSigs.isEmpty() || apkSigs.isEmpty()) {
            return VerifyResult(false, "missing_signatures")
        }

        val installedDigests = installedSigs.map { sha256(it.toByteArray()) }.toSet()
        val apkDigests = apkSigs.map { sha256(it.toByteArray()) }.toSet()
        if (installedDigests.intersect(apkDigests).isEmpty()) {
            return VerifyResult(false, "signer_mismatch")
        }
        return VerifyResult(true)
    }

    private fun getArchivePackageInfo(context: Context, apkFile: File) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            context.packageManager.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.GET_SIGNING_CERTIFICATES,
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.GET_SIGNATURES,
            )
        }

    private fun getInstalledSignatures(context: Context): List<Signature> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES,
                )
                val signingInfo = info.signingInfo ?: return emptyList()
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners.toList()
                } else {
                    signingInfo.signingCertificateHistory.toList()
                }
            } else {
                @Suppress("DEPRECATION")
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES,
                )
                @Suppress("DEPRECATION")
                info.signatures?.toList().orEmpty()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun getArchiveSignatures(
        archiveInfo: android.content.pm.PackageInfo,
    ): List<Signature> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = archiveInfo.signingInfo ?: return emptyList()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners.toList()
            } else {
                signingInfo.signingCertificateHistory.toList()
            }
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.signatures?.toList().orEmpty()
        }
    }

    private fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
