package com.android.purebilibili.feature.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.SigningInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import java.security.MessageDigest
import com.android.purebilibili.R
import com.android.purebilibili.core.util.localizedString

internal fun installDownloadedAppUpdate(
    context: Context,
    apkFile: File
): AppUpdateInstallAction {
    require(apkFile.exists()) { localizedString(R.string.w16a_upd_apk_missing_fmt, "APK 文件不存在: ${apkFile.absolutePath}", apkFile.absolutePath) }

    // 覆盖安装前先核对签名：本地调试签名包与 GitHub 发布签名包不一致时，
    // 系统安装器只会给出笼统的失败提示，这里提前拦截并返回明确原因。
    if (!isAppUpdateSignatureCompatible(
            installedCertificateDigests = readInstalledAppCertificateDigests(context),
            updateCertificateDigests = readApkCertificateDigests(context, apkFile)
        )
    ) {
        return AppUpdateInstallAction.SIGNATURE_MISMATCH
    }

    val canRequestPackageInstalls = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.packageManager.canRequestPackageInstalls()
    } else {
        true
    }
    val installAction = resolveAppUpdateInstallAction(
        sdkInt = Build.VERSION.SDK_INT,
        canRequestPackageInstalls = canRequestPackageInstalls
    )

    if (installAction == AppUpdateInstallAction.OPEN_UNKNOWN_SOURCES_SETTINGS) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return installAction
    }

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(intent)
    com.android.purebilibili.core.performance.Android17Diagnostics.markAppUpdateInstallStarted(context)
    return installAction
}

private fun readInstalledAppCertificateDigests(context: Context): Set<String> {
    val packageManager = context.packageManager
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
            info.signingInfo?.let(::signingInfoDigests).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            val info = packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            info.signatures?.mapNotNull { signature -> signature?.toByteArray()?.sha256Hex() }?.toSet().orEmpty()
        }
    } catch (_: Exception) {
        emptySet()
    }
}

private fun readApkCertificateDigests(context: Context, apkFile: File): Set<String> {
    val packageManager = context.packageManager
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = packageManager.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.GET_SIGNING_CERTIFICATES
            ) ?: return emptySet()
            info.signingInfo?.let(::signingInfoDigests).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            val info = packageManager.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.GET_SIGNATURES
            ) ?: return emptySet()
            @Suppress("DEPRECATION")
            info.signatures?.mapNotNull { signature -> signature?.toByteArray()?.sha256Hex() }?.toSet().orEmpty()
        }
    } catch (_: Exception) {
        emptySet()
    }
}

@RequiresApi(Build.VERSION_CODES.P)
private fun signingInfoDigests(signingInfo: SigningInfo): Set<String> {
    val signers = if (signingInfo.hasMultipleSigners()) {
        signingInfo.apkContentsSigners
    } else {
        signingInfo.signingCertificateHistory
    }
    return signers.mapNotNull { signature -> signature?.toByteArray()?.sha256Hex() }.toSet()
}

private fun ByteArray.sha256Hex(): String =
    MessageDigest.getInstance("SHA-256").digest(this).joinToString("") { byte -> "%02x".format(byte) }
