package com.android.purebilibili.feature.home

import android.content.Context
import android.os.SystemClock
import com.android.purebilibili.core.coroutines.AppScope
import com.android.purebilibili.core.store.TokenManager
import com.android.purebilibili.data.model.response.VideoItem
import com.android.purebilibili.data.repository.FourByThreeCoverCache
import com.android.purebilibili.data.repository.HomeStartupFeedKey
import com.android.purebilibili.data.repository.VideoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 冷启动最早阶段（MainActivity.onCreate）就在 IO 线程读取上次成功落盘的推荐首屏快照，
 * 让首页首帧直接展示缓存卡片，而不是先显示骨架/占位再等 activateHomeFeed 之后的异步读取。
 * 这里只读取原始快照（含 4:3 封面补全）；过滤/屏蔽规则由 HomeViewModel 展示后异步复核。
 */
internal object HomeStartupFeedPreload {
    /** 冷启动首屏阶段之外不再复用这份内存快照，避免长时间运行后覆盖更新的缓存/网络内容。 */
    private const val FRESH_WINDOW_MS = 15_000L

    private val lock = Any()
    private var started = false
    private var result: Pair<HomeStartupFeedKey, List<VideoItem>>? = null
    private var resultAtElapsedMs = 0L
    private val settled = CompletableDeferred<Unit>()
    private val consumed = MutableStateFlow(false)

    fun start(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            if (started) return
            started = true
        }
        AppScope.ioScope.launch {
            try {
                TokenManager.sessionRestored.first { it }
                FourByThreeCoverCache.preload(appContext)
                val key = withContext(Dispatchers.IO) { VideoRepository.currentHomeStartupFeedKey() }
                val cached = HomeStartupFeedStore.read(appContext, key)
                if (cached.isNotEmpty()) {
                    synchronized(lock) {
                        result = key to cached
                        resultAtElapsedMs = SystemClock.elapsedRealtime()
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // 冷启动缓存只是加速路径，失败时退回正常网络加载。
            } finally {
                settled.complete(Unit)
            }
        }
    }

    private fun freshResult(): Pair<HomeStartupFeedKey, List<VideoItem>>? = synchronized(lock) {
        val snapshot = result ?: return null
        if (SystemClock.elapsedRealtime() - resultAtElapsedMs > FRESH_WINDOW_MS) return null
        snapshot
    }

    /** 非阻塞读取：预加载已完成且仍处于冷启动窗口时返回缓存快照。 */
    fun peek(): Pair<HomeStartupFeedKey, List<VideoItem>>? = freshResult()

    fun isSettled(): Boolean = settled.isCompleted

    fun hasResult(): Boolean = freshResult() != null

    fun isConsumed(): Boolean = consumed.value

    fun markConsumed() {
        consumed.value = true
    }

    suspend fun await(): Pair<HomeStartupFeedKey, List<VideoItem>>? {
        settled.await()
        return freshResult()
    }

    suspend fun awaitSettled() {
        settled.await()
    }

    suspend fun awaitConsumed() {
        consumed.first { it }
    }
}
