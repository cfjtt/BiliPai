package com.android.purebilibili.feature.video.playback.loader

import android.content.Context
import android.net.NetworkCapabilities
import com.android.purebilibili.core.player.audio.AudioOutputRouteMonitor
import com.android.purebilibili.core.player.audio.resolveRouteAwareAudioQualityPreference
import com.android.purebilibili.core.store.SettingsManager
import com.android.purebilibili.core.store.player.PiliPlayerMenuStore
import com.android.purebilibili.core.store.player.PlayerSettingsStore
import com.android.purebilibili.core.util.NetworkUtils
import com.android.purebilibili.feature.video.playback.audio.resolveRequestedAudioQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** 仅在当前加载请求内复用；后续请求重新读取网络与偏好。 */
internal data class PlaybackLoadPreferences(
    val storedQuality: Int,
    val autoHighestQuality: Boolean,
    val preferredAudioQuality: Int,
    val routeAudioQuality: Int,
    val videoCodec: String,
    val secondVideoCodec: String,
    val clickToPlay: Boolean,
    val isOnMobileNetwork: Boolean,
    val dataSaverMode: SettingsManager.DataSaverMode,
    val preferredPlaybackSpeed: Float,
)

internal suspend fun readPlaybackLoadPreferences(
    context: Context,
    audioSessionId: Int,
): PlaybackLoadPreferences =
    withContext(Dispatchers.IO) {
        val dataSaverMode = SettingsManager.getDataSaverMode(context).first()
        val network = NetworkUtils.getActiveNetworkCapabilities(context)
        val preferredAudioQuality = resolveRequestedAudioQuality(
            defaultAudioQuality = PlayerSettingsStore.getCachedDefaultAudioQuality(context),
            rememberedAudioQuality = PlayerSettingsStore.getCachedLastSelectedAudioQuality(context),
        )
        PlaybackLoadPreferences(
            storedQuality = NetworkUtils.getDefaultQualityId(
                context,
                isOnWifi = network?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
            ),
            autoHighestQuality = SettingsManager.getAutoHighestQualitySync(context),
            preferredAudioQuality = preferredAudioQuality,
            routeAudioQuality = resolveAudioQualityForPlaybackLoad(context, preferredAudioQuality, audioSessionId),
            videoCodec = SettingsManager.getVideoCodecSync(context),
            secondVideoCodec = SettingsManager.getVideoSecondCodecSync(context),
            clickToPlay = SettingsManager.getClickToPlaySync(context),
            isOnMobileNetwork = network?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
            dataSaverMode = dataSaverMode,
            preferredPlaybackSpeed = SettingsManager.getPreferredPlaybackSpeedSync(context),
        )
    }

internal suspend fun resolveAudioQualityForPlaybackLoad(
    context: Context,
    preferredAudioQuality: Int,
    audioSessionId: Int,
): Int {
    if (!PiliPlayerMenuStore.bluetoothHeadphoneHiResPolicyEnabled(context).first()) return preferredAudioQuality
    return resolveRouteAwareAudioQualityPreference(
        requestedAudioQuality = preferredAudioQuality,
        outputDevice = AudioOutputRouteMonitor.snapshot(context, audioSessionId),
        headphoneHiResPolicyEnabled = true,
    )
}

/**
 * 点击入口预取播放地址时使用的目标画质：与正式加载的默认画质、省流量限制保持一致，
 * 只读取画质相关设置，不读取音频路由等无关偏好。仅在 IO 线程调用。
 */
internal fun resolvePlaybackPrefetchQuality(context: Context): Int {
    val network = NetworkUtils.getActiveNetworkCapabilities(context)
    val isOnWifi = network?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    val storedQuality = NetworkUtils.getDefaultQualityId(context, isOnWifi = isOnWifi)
    val defaultQuality = com.android.purebilibili.core.util.resolvePlaybackDefaultQualityId(
        storedQuality = storedQuality,
        autoHighestEnabled = SettingsManager.getAutoHighestQualitySync(context),
        isLoggedIn = com.android.purebilibili.data.repository.VideoRepository.isPlaybackLoggedIn(),
        isVip = com.android.purebilibili.data.repository.VideoRepository.isPlaybackVip(),
    )
    val isOnMobileNetwork = network?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
    val shouldLimitQuality = when (SettingsManager.getDataSaverModeSync(context)) {
        SettingsManager.DataSaverMode.OFF -> false
        SettingsManager.DataSaverMode.ALWAYS -> true
        SettingsManager.DataSaverMode.MOBILE_ONLY -> isOnMobileNetwork
    }
    return if (shouldLimitQuality && defaultQuality > 32) 32 else defaultQuality
}
