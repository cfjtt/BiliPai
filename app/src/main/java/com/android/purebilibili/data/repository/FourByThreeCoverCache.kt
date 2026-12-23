package com.android.purebilibili.data.repository

import android.content.Context
import android.os.SystemClock
import android.util.AtomicFile
import com.android.purebilibili.core.network.NetworkModule
import com.android.purebilibili.data.model.response.VideoItem
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** 4:3 档按 aid/bvid 取官方 cover43（/x/v2/view），LRU + 在途去重 + 并发 16，并落盘供冷启动复用。 */
internal object FourByThreeCoverCache {
    private const val MAX_ENTRIES = 512
    /**
     * 并发请求 /x/v2/view 的上限。该接口与推荐 feed 同属 app.bilibili.com（OkHttp 每 host 默认 5 并发），
     * 并发太高会让后台补 cover43 的请求挤占刷新/翻页的 feed 请求，拖慢整屏刷新。
     */
    private const val MAX_CONCURRENCY = 4
    /** 接口明确返回无 cover43 时的负缓存时长，避免卡片回收或翻页时重复请求同一稿件。 */
    private const val MISSING_TTL_MS = 5 * 60_000L
    /** 网络/接口临时失败只做很短冷却，过后可重试，避免一次抖动让卡片整个会话都停在旧封面。 */
    private const val FAILURE_TTL_MS = 20_000L
    private const val CACHE_FILE_NAME = "four_by_three_covers_v1.json"
    private const val PERSIST_DEBOUNCE_MS = 600L

    private val json = Json { ignoreUnknownKeys = true }

    private val entries = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > MAX_ENTRIES
    }
    private val unavailable = object : LinkedHashMap<String, Long>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?) = size > MAX_ENTRIES
    }
    private val pending = mutableMapOf<String, CompletableDeferred<String?>>()
    private val limiter = Semaphore(MAX_CONCURRENCY)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val preloadMutex = Mutex()
    private val persistMutex = Mutex()
    @Volatile
    private var preloaded = false
    @Volatile
    private var appContext: Context? = null
    private var persistJob: Job? = null

    fun keyOf(video: VideoItem): String? = when {
        video.aid > 0L -> "a${video.aid}"
        video.bvid.startsWith("BV") && ':' !in video.bvid -> "b${video.bvid}"
        else -> null
    }

    /**
     * 启动时把上次落盘的 aid → cover43 映射读回内存，冷启动首屏缓存卡片可直接命中，
     * 不必等 /x/v2/view 往返。幂等；未 preload 时 [cached] 仍可正常查询内存缓存。
     */
    suspend fun preload(context: Context) {
        val targetContext = context.applicationContext
        appContext = targetContext
        preloadMutex.withLock {
            if (preloaded) return
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val text = AtomicFile(File(targetContext.cacheDir, CACHE_FILE_NAME))
                        .readFully()
                        .decodeToString()
                    json.decodeFromString<Map<String, String>>(text)
                }.getOrNull().orEmpty()
            }
            synchronized(entries) {
                for ((key, url) in loaded) {
                    if (url.isNotBlank() && key !in entries) entries[key] = url
                }
            }
            preloaded = true
        }
    }

    fun cached(key: String): String? = synchronized(entries) { entries[key] }

    private fun schedulePersist() {
        val context = appContext ?: NetworkModule.appContext ?: return
        if (persistJob?.isActive == true) return
        persistJob = scope.launch {
            delay(PERSIST_DEBOUNCE_MS)
            val snapshot = synchronized(entries) { entries.toMap() }
            val bytes = runCatching { json.encodeToString<Map<String, String>>(snapshot) }.getOrNull() ?: return@launch
            persistMutex.withLock {
                val target = AtomicFile(File(context.cacheDir, CACHE_FILE_NAME))
                try {
                    val output = target.startWrite()
                    try {
                        output.write(bytes.encodeToByteArray())
                        target.finishWrite(output)
                    } catch (error: IOException) {
                        target.failWrite(output)
                    }
                } catch (_: IOException) {
                    // 缓存落盘失败只影响下次冷启动命中率，不阻断当前请求。
                }
            }
        }
    }

    private fun isRecentlyUnavailable(key: String): Boolean {
        val now = SystemClock.elapsedRealtime()
        synchronized(unavailable) {
            val expiresAt = unavailable[key] ?: return false
            if (now < expiresAt) return true
            unavailable.remove(key)
        }
        return false
    }

    private fun markUnavailable(key: String, ttlMs: Long) {
        synchronized(unavailable) { unavailable[key] = SystemClock.elapsedRealtime() + ttlMs }
    }

    fun prefetch(video: VideoItem) {
        if (video.pic43.isNotBlank()) return
        val key = keyOf(video) ?: return
        if (cached(key) != null || isRecentlyUnavailable(key)) return
        synchronized(pending) { if (pending.containsKey(key)) return }
        scope.launch { load(key, video.aid, video.bvid) }
    }

    suspend fun load(key: String, aid: Long, bvid: String): String? {
        cached(key)?.let { return it }
        if (isRecentlyUnavailable(key)) return null
        val deferred = synchronized(pending) {
            pending[key] ?: CompletableDeferred<String?>().also { created ->
                pending[key] = created
                scope.launch {
                    val outcome = try {
                        limiter.withPermit { VideoRepository.fetchArchiveCover43(aid, bvid) }
                    } catch (e: Exception) {
                        ArchiveCover43Lookup.Failed
                    }
                    val result = when (outcome) {
                        is ArchiveCover43Lookup.Available -> {
                            synchronized(entries) { entries[key] = outcome.url }
                            synchronized(unavailable) { unavailable.remove(key) }
                            schedulePersist()
                            outcome.url
                        }
                        ArchiveCover43Lookup.Missing -> {
                            markUnavailable(key, MISSING_TTL_MS)
                            null
                        }
                        ArchiveCover43Lookup.Failed -> {
                            markUnavailable(key, FAILURE_TTL_MS)
                            null
                        }
                    }
                    synchronized(pending) { pending.remove(key) }
                    created.complete(result)
                }
            }
        }
        return deferred.await()
    }
}
