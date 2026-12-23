package com.android.purebilibili.feature.video.playback.policy

import android.content.Context
import android.os.SystemClock
import com.android.purebilibili.core.cooldown.CooldownStatus
import com.android.purebilibili.core.cooldown.PlaybackCooldownManager
import com.android.purebilibili.core.coroutines.AppScope
import com.android.purebilibili.core.store.DataSaverState
import com.android.purebilibili.core.util.Logger
import com.android.purebilibili.core.util.NetworkQualityGuard
import com.android.purebilibili.data.model.response.PlayUrlData
import com.android.purebilibili.data.repository.VideoRepository
import com.android.purebilibili.data.repository.videoPlaybackAccountScope
import com.android.purebilibili.feature.video.playback.loader.readPlaybackLoadPreferences
import com.android.purebilibili.feature.video.playback.loader.resolvePlaybackPrefetchQuality
import com.android.purebilibili.feature.video.screen.canonicalizeVideoBvid
import com.android.purebilibili.feature.video.usecase.VideoPlaybackUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 列表卡片首段媒体预取的准入条件：只在纯 WiFi 无蜂窝、未开省流量且网络不慢时
 * 预拉首段字节，避免蜂窝流量与缓存浪费。
 */
internal fun shouldPrefetchVideoEntryPlaybackHead(
    isOnWifiWithoutCellular: Boolean,
    isDataSaverActive: Boolean,
    isSlowNetwork: Boolean,
): Boolean {
    return isOnWifiWithoutCellular && !isDataSaverActive && !isSlowNetwork
}

/**
 * 已取到播放地址后，按正式播放完全相同的选流参数解析音视频轨，
 * 并把首段码流写进 [com.android.purebilibili.core.player.PlaybackMediaCache]，
 * 让点击入场时播放器直接从 SimpleCache 命中首帧，而不必等待首包网络往返。
 *
 * @return 是否实际发起了首段预取。
 */
internal suspend fun prefetchVideoEntryPlaybackHead(
    context: Context,
    playUrlData: PlayUrlData,
    defaultQuality: Int,
    audioQualityPreference: Int,
    playbackSpeed: Float,
    videoCodecPreference: String,
    videoSecondCodecPreference: String,
    expectedAccountScope: String,
    playbackUseCase: VideoPlaybackUseCase,
): Boolean {
    val appContext = context.applicationContext
    return try {
        val saverState = DataSaverState.get(appContext)
        if (!shouldPrefetchVideoEntryPlaybackHead(
                isOnWifiWithoutCellular = saverState.isOnWifiWithoutCellular,
                isDataSaverActive = saverState.active.value,
                isSlowNetwork = NetworkQualityGuard.isSlowNetwork(),
            )
        ) {
            return false
        }
        if (videoPlaybackAccountScope() != expectedAccountScope) return false

        val selection = withContext(Dispatchers.Default) {
            playbackUseCase.resolveInitialPlaybackSelection(
                data = playUrlData,
                defaultQuality = defaultQuality,
                audioQuality = audioQualityPreference,
                speed = playbackSpeed,
                codec = videoCodecPreference,
                secondCodec = videoSecondCodecPreference,
                av1Supported = null,
                hdrSupported = null,
                dolbyVisionSupported = null,
            )
        } ?: return false
        if (videoPlaybackAccountScope() != expectedAccountScope) return false

        val headTargets = resolveEntryPlaybackHeadPrefetchTargets(
            videoUrl = selection.videoUrl,
            audioUrl = selection.audioUrl,
            cdnCacheKeysByUrl = buildNextContinuationCacheKeys(
                videoUrl = selection.videoUrl,
                audioUrl = selection.audioUrl,
                adaptiveDashSource = selection.adaptiveDashSource,
            ),
            hasProvisionalPlayer = false,
            playbackStartAllowed = false,
            isDataSaverActive = saverState.active.value,
            isAudioOnlyMode = false,
        )
        if (headTargets.isEmpty()) return false

        prefetchEntryPlaybackHead(appContext, headTargets, entryHead = false)
        Logger.d("VideoEntryPrefetch", "Prewarmed entry head: targets=${headTargets.size}")
        true
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Logger.d("VideoEntryPrefetch", "Skipped entry head prewarm: ${error.message}")
        false
    }
}

/**
 * 全局视频入口预取协调器：任何展示视频卡片的页面（首页、搜索、空间、历史/收藏、
 * 稍后再看、动态、相关推荐等）在卡片稳定可见后调用 [request]，
 * 由单个后台队列按顺序预取「详情 + 播放地址 + 首段码流」，点击进入时直接命中缓存。
 *
 * 队列串行执行避免与当前页面的可见性/滚动请求抢带宽；同一视频在 [PREFETCH_TTL_MS]
 * 内只预取一次，进行中的请求自动去重。
 */
internal object VideoEntryPrewarm {
    private const val PREFETCH_TTL_MS = 10 * 60 * 1000L
    private const val MAX_PENDING_REQUESTS = 8
    private const val HEAD_PREFETCH_TIMEOUT_MS = 2_500L

    private data class PrewarmRequest(
        val bvid: String,
        val aid: Long,
        val cid: Long,
    )

    private val queue = Channel<PrewarmRequest>(Channel.UNLIMITED)
    private val lock = Any()
    private val prefetchedAt = LinkedHashMap<String, Long>()
    private val inFlight = HashSet<String>()
    private var pendingCount = 0
    private var workerStarted = false

    /** 卡片可见时调用；不阻塞调用线程，是否真正预取由队列与门控决定。 */
    fun request(context: Context, bvid: String, aid: Long = 0L, cid: Long = 0L) {
        val canonicalBvid = canonicalizeVideoBvid(bvid)
        if (canonicalBvid.isBlank()) return
        val appContext = context.applicationContext
        synchronized(lock) {
            if (isRecentlyPrewarmedLocked(canonicalBvid)) return
            if (!inFlight.add(canonicalBvid)) return
            if (pendingCount >= MAX_PENDING_REQUESTS) {
                inFlight.remove(canonicalBvid)
                return
            }
            pendingCount += 1
            if (!workerStarted) {
                workerStarted = true
                AppScope.ioScope.launch { runWorker(appContext) }
            }
        }
        val result = queue.trySend(PrewarmRequest(canonicalBvid, aid, cid))
        if (result.isFailure) {
            synchronized(lock) {
                inFlight.remove(canonicalBvid)
                pendingCount = (pendingCount - 1).coerceAtLeast(0)
            }
        }
    }

    fun isRecentlyPrewarmed(bvid: String): Boolean {
        val canonicalBvid = canonicalizeVideoBvid(bvid)
        if (canonicalBvid.isBlank()) return false
        return synchronized(lock) { isRecentlyPrewarmedLocked(canonicalBvid) }
    }

    private fun isRecentlyPrewarmedLocked(canonicalBvid: String): Boolean {
        val now = SystemClock.elapsedRealtime()
        val timestamp = prefetchedAt[canonicalBvid] ?: return false
        if (now - timestamp < PREFETCH_TTL_MS) return true
        prefetchedAt.remove(canonicalBvid)
        return false
    }

    private fun markPrewarmed(canonicalBvid: String) {
        synchronized(lock) {
            prefetchedAt[canonicalBvid] = SystemClock.elapsedRealtime()
            if (prefetchedAt.size > 64) {
                val oldestKey = prefetchedAt.entries.minByOrNull { it.value }?.key
                if (oldestKey != null) prefetchedAt.remove(oldestKey)
            }
        }
    }

    private suspend fun runWorker(appContext: Context) {
        for (request in queue) {
            try {
                prewarmNow(appContext, request.bvid, request.aid, request.cid)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Logger.d("VideoEntryPrefetch", "Entry prewarm failed: ${error.message}")
            } finally {
                synchronized(lock) {
                    inFlight.remove(request.bvid)
                    pendingCount = (pendingCount - 1).coerceAtLeast(0)
                }
            }
        }
    }

    /**
     * 立即为单个视频预热详情、播放地址与首段码流。
     * 首页首个可见卡片与全局队列共用此入口，保证同一视频不会重复预取。
     */
    suspend fun prewarmNow(
        context: Context,
        bvid: String,
        aid: Long = 0L,
        cid: Long = 0L,
    ): Boolean {
        val appContext = context.applicationContext
        val canonicalBvid = canonicalizeVideoBvid(bvid)
        if (canonicalBvid.isBlank()) return false
        if (isRecentlyPrewarmed(canonicalBvid)) return false
        if (!isEntryPrewarmAllowed(appContext)) return false
        if (PlaybackCooldownManager.getCooldownStatus(canonicalBvid) !is CooldownStatus.Ready) return false

        val expectedAccountScope = videoPlaybackAccountScope()
        val info = VideoRepository.getVideoInfoOnly(
            bvid = canonicalBvid,
            aid = aid,
            requestedCid = cid,
        ).getOrNull() ?: return false
        val resolvedCid = info.cid.takeIf { it > 0L } ?: cid
        if (resolvedCid <= 0L) return false

        // 与点击入口预取、正式加载共用同一份画质推导（含自动最高画质与省流量限制），
        // 播放地址缓存键才能命中。
        val quality = resolvePlaybackPrefetchQuality(appContext)
        if (videoPlaybackAccountScope() != expectedAccountScope) return false
        val playData = VideoRepository.getInitialPlayUrlData(
            bvid = info.bvid,
            cid = resolvedCid,
            targetQuality = quality,
        ) ?: return false

        val preferences = readPlaybackLoadPreferences(
            appContext,
            androidx.media3.common.C.AUDIO_SESSION_ID_UNSET,
        )
        if (videoPlaybackAccountScope() != expectedAccountScope) return false
        val useCase = VideoPlaybackUseCase().apply { initWithContext(appContext) }
        val prefetched = withTimeoutOrNull(HEAD_PREFETCH_TIMEOUT_MS) {
            prefetchVideoEntryPlaybackHead(
                context = appContext,
                playUrlData = playData,
                defaultQuality = quality,
                audioQualityPreference = preferences.routeAudioQuality,
                playbackSpeed = preferences.preferredPlaybackSpeed,
                videoCodecPreference = preferences.videoCodec,
                videoSecondCodecPreference = preferences.secondVideoCodec,
                expectedAccountScope = expectedAccountScope,
                playbackUseCase = useCase,
            )
        } ?: false
        // 无论首段码流是否在限时内完成，播放地址与详情缓存都已写入，避免短时间内重复请求。
        markPrewarmed(canonicalBvid)
        return prefetched
    }

    private fun isEntryPrewarmAllowed(appContext: Context): Boolean {
        val saverState = DataSaverState.get(appContext)
        return shouldPrefetchVideoEntryPlaybackHead(
            isOnWifiWithoutCellular = saverState.isOnWifiWithoutCellular,
            isDataSaverActive = saverState.active.value,
            isSlowNetwork = NetworkQualityGuard.isSlowNetwork(),
        )
    }
}
