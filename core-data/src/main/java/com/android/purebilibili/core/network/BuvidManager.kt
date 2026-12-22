package com.android.purebilibili.core.network

import com.android.purebilibili.core.store.StoredAccountSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 设备标识跟随账号 Cookie 保持稳定；每个会话在进程内至多激活一次。 */
object BuvidManager {
    private val mutex = Mutex()
    private val activatedSessions = mutableSetOf<String>()
    private val inFlight = mutableMapOf<String, CompletableDeferred<Unit>>()

    // 激活属于尽力完成的设备预热：等待方超时/取消不打断底层请求，后台完成后下一次请求直接命中。
    private val activationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun ensureBuvid3(account: StoredAccountSession? = null) {
        val session = account?.let(AccountCookieSession::from) ?: AccountCookieSession.main()
        val cookies = AccountCookieStore.read(NetworkModule.appContext, session)
        val key = session.storageKey + ":" + cookies["buvid3"].orEmpty()

        // 锁内只做登记/取进行中的任务，网络请求放在锁外：
        // 否则后台预加载触发的设备激活会持锁阻塞评论、排行等后续请求。
        var alreadyActivated = false
        var waiter: CompletableDeferred<Unit>? = null
        var startActivation = false
        mutex.withLock {
            if (key in activatedSessions) {
                alreadyActivated = true
            } else {
                val existing = inFlight[key]
                if (existing != null) {
                    waiter = existing
                } else {
                    val deferred = CompletableDeferred<Unit>()
                    inFlight[key] = deferred
                    waiter = deferred
                    startActivation = true
                }
            }
        }
        if (alreadyActivated) return
        val pending = waiter ?: return
        if (startActivation) {
            activationScope.launch { activate(session, key, account, pending) }
        }
        pending.await()
    }

    private suspend fun activate(
        session: AccountCookieSession,
        key: String,
        account: StoredAccountSession?,
        waiter: CompletableDeferred<Unit>,
    ) {
        val api = if (account != null) NetworkModule.playbackApi() else NetworkModule.api
        try {
            val random = kotlin.random.Random
            val bytes = ByteArray(32) { random.nextInt(256).toByte() } +
                byteArrayOf(0, 0, 0, 0, 73, 69, 78, 68) + ByteArray(4) { random.nextInt(256).toByte() }
            val pngEnd = java.util.Base64.getEncoder().encodeToString(bytes).takeLast(50)
            val payload = org.json.JSONObject().apply {
                put("3064", 1)
                put("39c8", "333.1387.fp.risk")
                put("3c43", org.json.JSONObject().apply {
                    put("adca", "Linux")
                    put("bfe9", pngEnd)
                })
            }.toString()
            api.activateSessionBuvid(mapOf("payload" to payload))
            mutex.withLock {
                activatedSessions.add(key)
                inFlight.remove(key)
            }
            waiter.complete(Unit)
        } catch (cancelled: CancellationException) {
            mutex.withLock { inFlight.remove(key) }
            waiter.complete(Unit)
            throw cancelled
        } catch (error: Exception) {
            CoreDataLog.w("BuvidManager", "Device activation failed: ${error.message}")
            // 与既有行为一致：激活失败也记入已处理，避免同一会话反复重试。
            mutex.withLock {
                activatedSessions.add(key)
                inFlight.remove(key)
            }
            waiter.complete(Unit)
        }
    }
}
