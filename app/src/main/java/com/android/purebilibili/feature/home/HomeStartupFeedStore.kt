package com.android.purebilibili.feature.home

import android.content.Context
import android.util.AtomicFile
import com.android.purebilibili.core.util.Logger
import com.android.purebilibili.data.model.response.VideoItem
import com.android.purebilibili.data.repository.FourByThreeCoverCache
import com.android.purebilibili.data.repository.HomeStartupFeedKey
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
private data class HomeStartupFeedSnapshot(
    val key: HomeStartupFeedKey,
    val savedAtMs: Long,
    val videos: List<VideoItem>,
)

/** 是否在本次推荐流首载时先用磁盘首屏缓存铺满首页（stale-while-revalidate）：仅冷启动首屏空内容时启用，翻页/手动刷新不启用。 */
/**
 * 冷启动缓存先展示、后台仍在刷新时的顶部细进度条是否可见：
 * 只在推荐页、当前页面处于活跃展示且确有未完成的后台刷新时显示。
 */
internal fun shouldShowStartupRefreshHint(
    hintPending: Boolean,
    category: HomeCategory,
    pageActive: Boolean,
): Boolean = hintPending && category == HomeCategory.RECOMMEND && pageActive

internal fun shouldServeStartupRecommendCache(
    category: HomeCategory,
    isLoadMore: Boolean,
    isManualRefresh: Boolean,
    currentVideosEmpty: Boolean,
): Boolean = category == HomeCategory.RECOMMEND &&
    !isLoadMore &&
    !isManualRefresh &&
    currentVideosEmpty

/**
 * 仅保留最近一次推荐首屏（最多 12 张卡片，按账号/推荐来源/卡片列数隔离，24 小时有效）：
 * 1. 冷启动网络请求在途时先展示缓存首屏，网络返回后静默替换（stale-while-revalidate）；
 * 2. 网络失败且首页为空时作为离线兜底。
 * 分页、网络请求身份和临时反馈仍由正式请求维护；展示前会重新套用当前过滤/屏蔽规则。
 */
internal object HomeStartupFeedStore {
    private const val TAG = "HomeStartupFeed"
    private const val MAX_CARDS = 12
    private const val MAX_AGE_MS = 24 * 60 * 60 * 1_000L
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()

    private fun file(context: Context) = AtomicFile(File(context.cacheDir, "home_startup_feed_v1.json"))

    suspend fun read(context: Context, key: HomeStartupFeedKey): List<VideoItem> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val snapshot = try {
                    json.decodeFromString(HomeStartupFeedSnapshot.serializer(), file(context).readFully().decodeToString())
                } catch (_: FileNotFoundException) {
                    return@withLock emptyList()
                } catch (error: SerializationException) {
                    Logger.w(TAG, "Invalid startup feed snapshot", error)
                    return@withLock emptyList()
                } catch (error: IOException) {
                    Logger.w(TAG, "Could not read startup feed snapshot", error)
                    return@withLock emptyList()
                }
                val ageMs = System.currentTimeMillis() - snapshot.savedAtMs
                if (snapshot.key == key && ageMs in 0L..MAX_AGE_MS) {
                    snapshot.videos.map(::withCachedCover43)
                } else emptyList()
            }
        }

    suspend fun save(
        context: Context,
        key: HomeStartupFeedKey,
        videos: List<VideoItem>,
        isCurrent: suspend () -> Boolean,
    ) = withContext(Dispatchers.IO) {
        val cards = videos.take(MAX_CARDS).map { video ->
            withCachedCover43(video).copy(trackId = "", recommendationFeedback = null)
        }
        val snapshot = HomeStartupFeedSnapshot(key, System.currentTimeMillis(), cards)
        val bytes = json.encodeToString(HomeStartupFeedSnapshot.serializer(), snapshot).encodeToByteArray()
        mutex.withLock {
            if (!isCurrent()) return@withLock
            val target = file(context)
            try {
                val output = target.startWrite()
                try {
                    output.write(bytes)
                    target.finishWrite(output)
                } catch (error: IOException) {
                    target.failWrite(output)
                    throw error
                }
            } catch (error: IOException) {
                Logger.w(TAG, "Could not save startup feed snapshot", error)
            }
        }
    }

    /**
     * 把已经取到的官方 4:3 封面写进首屏快照：4:3 档冷启动首帧即可直接用 pic43 从 Coil 磁盘缓存出图，
     * 不用先空着封面再等 /x/v2/view。
     */
    private fun withCachedCover43(video: VideoItem): VideoItem {
        if (video.pic43.isNotBlank()) return video
        val cover43 = FourByThreeCoverCache.keyOf(video)?.let(FourByThreeCoverCache::cached) ?: return video
        return video.copy(pic43 = cover43)
    }
}
