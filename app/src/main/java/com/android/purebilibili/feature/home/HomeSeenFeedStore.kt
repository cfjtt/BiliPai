package com.android.purebilibili.feature.home

import android.content.Context
import android.util.AtomicFile
import com.android.purebilibili.core.util.Logger
import com.android.purebilibili.data.repository.HomeStartupFeedKey
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
private data class HomeSeenFeedSnapshot(
    val key: HomeStartupFeedKey,
    val savedAtMs: Long,
    val keys: List<String>,
)

/**
 * 推荐流「已经展示过」的视频键记录（按账号/推荐来源/封面列数隔离，保留最近 1000 条，24 小时有效）。
 *
 * 下拉刷新与后台补页只应把真正没出现过的视频插到「新内容」区；
 * 旧内容超过上限被裁剪后，之前刷新过的视频若被服务端再次下发，不应被当成新视频重新排到最前。
 */
internal object HomeSeenFeedStore {
    private const val TAG = "HomeSeenFeed"
    private const val MAX_KEYS = 1000
    private const val MAX_AGE_MS = 24 * 60 * 60 * 1_000L
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()

    private fun file(context: Context) = AtomicFile(File(context.cacheDir, "home_seen_feed_v1.json"))

    suspend fun read(context: Context, key: HomeStartupFeedKey): List<String> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val snapshot = try {
                    json.decodeFromString(
                        HomeSeenFeedSnapshot.serializer(),
                        file(context).readFully().decodeToString(),
                    )
                } catch (_: FileNotFoundException) {
                    return@withLock emptyList()
                } catch (error: SerializationException) {
                    Logger.w(TAG, "Invalid seen feed snapshot", error)
                    return@withLock emptyList()
                } catch (error: IOException) {
                    Logger.w(TAG, "Could not read seen feed snapshot", error)
                    return@withLock emptyList()
                }
                val ageMs = System.currentTimeMillis() - snapshot.savedAtMs
                if (snapshot.key == key && ageMs in 0L..MAX_AGE_MS) {
                    snapshot.keys.takeLast(MAX_KEYS)
                } else emptyList()
            }
        }

    suspend fun save(
        context: Context,
        key: HomeStartupFeedKey,
        keys: List<String>,
        isCurrent: suspend () -> Boolean,
    ) = withContext(Dispatchers.IO) {
        val snapshot = HomeSeenFeedSnapshot(key, System.currentTimeMillis(), keys.takeLast(MAX_KEYS))
        val bytes = json.encodeToString(HomeSeenFeedSnapshot.serializer(), snapshot).encodeToByteArray()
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
                Logger.w(TAG, "Could not save seen feed snapshot", error)
            }
        }
    }
}
