package com.android.purebilibili.feature.video.usecase

import com.android.purebilibili.R
import com.android.purebilibili.core.network.NetworkModule
import com.android.purebilibili.data.model.response.PlayUrlData
import com.android.purebilibili.data.model.response.PlayerInfoData
import com.android.purebilibili.data.model.response.ViewInfo
import com.android.purebilibili.data.repository.VideoRepository.InitialPlayback
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

enum class PlaybackDataLoadStage {
    // 当前分 P 的播放数据已选定，不含观看进度等待；不是原始 HTTP 响应时刻。
    PLAY_URL_READY,
    HISTORY_REQUEST_STARTED,
    // 读取结束包含返回未知进度的失败结果，不等同于成功获得进度。
    HISTORY_REQUEST_FINISHED,
}

internal data class ConfirmedPlaybackData(
    val info: ViewInfo,
    val playData: PlayUrlData,
    val selection: PlaybackSelectionResult,
    val qualitySupplement: Deferred<PlayUrlData?>?,
    // 观看进度与取流并行，且不阻塞起播结果；由调用方作用域持有并异步应用。
    val history: Deferred<PlayerInfoData?>?,
)

internal class NoPlayableStreamException : Exception(
    NetworkModule.appContext?.getString(R.string.w10b_play_url_empty) ?: "播放地址为空",
)

/**
 * 详情已确认当前分 P；观看进度与该分 P 的取流并行，不阻塞首帧起播。
 * 传入 [historyScope] 时历史请求挂在该作用域上异步返回，结果随 [ConfirmedPlaybackData.history] 交给调用方；
 * 未传入时保持原有行为，在返回前等待历史完成。
 */
internal suspend fun loadConfirmedPlaybackData(
    info: ViewInfo,
    loadPlayData: suspend () -> InitialPlayback?,
    loadHistory: suspend (ViewInfo) -> PlayerInfoData?,
    selectPlayback: suspend (PlayUrlData) -> PlaybackSelectionResult?,
    onStage: (PlaybackDataLoadStage) -> Unit = {},
    onPlaybackSelectionReady: suspend (Long, PlaybackSelectionResult) -> Unit = { _, _ -> },
    historyScope: CoroutineScope? = null,
): Result<ConfirmedPlaybackData> = coroutineScope {
    val historyDeferred: Deferred<PlayerInfoData?>? = historyScope?.async {
        requestPlaybackHistory(info, loadHistory, onStage)
    }
    // 未指定外部作用域时保持旧行为：与取流并行读取，但在返回前等待完成。
    val localHistoryDeferred: Deferred<PlayerInfoData?>? = if (historyScope == null) {
        async { requestPlaybackHistory(info, loadHistory, onStage) }
    } else null
    val initial = loadPlayData()
    if (initial == null) {
        historyDeferred?.cancel()
        localHistoryDeferred?.cancel()
        Result.failure(Exception(NetworkModule.appContext?.getString(R.string.w10b_play_url_unavailable) ?: "无法获取播放地址"))
    } else {
        onStage(PlaybackDataLoadStage.PLAY_URL_READY)
        // 同一分 P 只选一次轨道；预缓冲与正式播放使用同一份选择。
        val selection = selectPlayback(initial.data)
        if (selection == null) {
            historyDeferred?.cancel()
            localHistoryDeferred?.cancel()
            Result.failure(NoPlayableStreamException())
        } else {
            onPlaybackSelectionReady(info.cid, selection)
            val resolvedHistory = historyDeferred
                ?: CompletableDeferred(requireNotNull(localHistoryDeferred).await())
            Result.success(
                ConfirmedPlaybackData(info, initial.data, selection, initial.supplement, resolvedHistory)
            )
        }
    }
}

private suspend fun requestPlaybackHistory(
    info: ViewInfo,
    loadHistory: suspend (ViewInfo) -> PlayerInfoData?,
    onStage: (PlaybackDataLoadStage) -> Unit,
): PlayerInfoData? {
    onStage(PlaybackDataLoadStage.HISTORY_REQUEST_STARTED)
    return loadHistory(info).also {
        onStage(PlaybackDataLoadStage.HISTORY_REQUEST_FINISHED)
    }
}
