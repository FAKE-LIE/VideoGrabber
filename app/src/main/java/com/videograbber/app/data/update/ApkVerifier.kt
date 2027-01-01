package com.videograbber.app.data.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import java.io.File

class ApkVerifier(private val context: Context) {

    fun verify(apkFile: File, expectedVersionCode: Int): AppUpdateVerification {
        if (!apkFile.isFile) return AppUpdateVerification.UNREADABLE
        val packageManager = context.packageManager
        val archiveInfo = readArchiveInfo(packageManager, apkFile)
            ?: return AppUpdateVerification.UNREADABLE
        if (archiveInfo.packageName != context.packageName) {
            return AppUpdateVerification.PACKAGE_MISMATCH
        }
        val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archiveInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.versionCode.toLong()
        }
        if (archiveVersionCode != expectedVersionCode.toLong()) {
            return AppUpdateVerification.VERSION_CODE_MISMATCH
        }
        val currentVersionCode = try {
            InstalledAppVersion.versionCode(context)
        } catch (_: Exception) {
            return AppUpdateVerification.UNREADABLE
        }
        if (archiveVersionCode <= currentVersionCode) {
            return AppUpdateVerification.CURRENT_VERSION_MISMATCH
        }

        val archiveSigners = signerDigests(archiveInfo)
            ?: return AppUpdateVerification.SIGNATURE_UNREADABLE
        val currentSigners = currentAppSignerDigests(packageManager)
            ?: return AppUpdateVerification.SIGNATURE_UNREADABLE
        return if (AppUpdateSignerComparison.matches(currentSigners, archiveSigners)) {
            AppUpdateVerification.OK
        } else {
            AppUpdateVerification.SIGNATURE_MISMATCH
        }
    }

    private fun readArchiveInfo(
        packageManager: PackageManager,
        apkFile: File,
    ): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val modern = packageManager.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                if (modern != null && signerDigests(modern) != null) {
                    return modern
                }
            }
            @Suppress("DEPRECATION")
            packageManager.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.GET_SIGNATURES
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun currentAppSignerDigests(packageManager: PackageManager): Set<String>? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val modern = packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                signerDigests(modern)?.let { return it }
            }
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNATURES
            ).let(::signerDigests)
        } catch (_: Exception) {
            null
        }
    }

    private fun signerDigests(info: PackageInfo): Set<String>? {
        val signatures: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.takeIf { it.isNotEmpty() }
                ?: info.signatures
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        }
        if (signatures.isNullOrEmpty()) return null
        return AppUpdateSignerComparison.digestSet(signatures.map { it.toByteArray() })
    }
}
