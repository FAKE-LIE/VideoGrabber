package com.videograbber.app.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

enum class AppUpdateInstallResult {
    STARTED,
    UNKNOWN_SOURCES_REQUIRED,
    FAILED
}

class AppUpdateInstaller(private val context: Context) {

    fun install(apkFile: File): AppUpdateInstallResult {
        if (!apkFile.isFile) return AppUpdateInstallResult.FAILED
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            return try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                AppUpdateInstallResult.UNKNOWN_SOURCES_REQUIRED
            } catch (_: Exception) {
                AppUpdateInstallResult.FAILED
            }
        }
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            AppUpdateInstallResult.STARTED
        } catch (_: Exception) {
            AppUpdateInstallResult.FAILED
        }
    }
}
