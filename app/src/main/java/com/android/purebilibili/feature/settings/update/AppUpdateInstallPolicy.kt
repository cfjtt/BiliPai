package com.android.purebilibili.feature.settings

internal enum class AppUpdateInstallAction {
    START_INSTALL,
    OPEN_UNKNOWN_SOURCES_SETTINGS,
    SIGNATURE_MISMATCH
}

internal fun resolveAppUpdateInstallAction(
    sdkInt: Int,
    canRequestPackageInstalls: Boolean
): AppUpdateInstallAction {
    return if (sdkInt >= 26 && !canRequestPackageInstalls) {
        AppUpdateInstallAction.OPEN_UNKNOWN_SOURCES_SETTINGS
    } else {
        AppUpdateInstallAction.START_INSTALL
    }
}

/**
 * 判断更新包能否覆盖安装到当前应用：两侧至少有一个相同的签名证书才算兼容。
 * 任一侧读取不到证书时返回 true，交给系统安装器判断，避免误拦截。
 */
internal fun isAppUpdateSignatureCompatible(
    installedCertificateDigests: Set<String>?,
    updateCertificateDigests: Set<String>?
): Boolean {
    if (installedCertificateDigests.isNullOrEmpty() || updateCertificateDigests.isNullOrEmpty()) {
        return true
    }
    return installedCertificateDigests.any { it in updateCertificateDigests }
}
