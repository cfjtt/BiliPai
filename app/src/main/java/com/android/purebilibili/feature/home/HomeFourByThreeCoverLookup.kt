package com.android.purebilibili.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.android.purebilibili.core.ui.nonGridVideoCardCoverAspectRatio
import com.android.purebilibili.core.util.FormatUtils
import com.android.purebilibili.data.model.response.VideoItem
import com.android.purebilibili.data.repository.FourByThreeCoverCache

internal sealed interface Official43CoverState {
    data object NotNeeded : Official43CoverState

    /** 正在按 aid 获取 cover43；期间保留已有 pic 作为占位。 */
    data object Loading : Official43CoverState

    data class Ready(val url: String) : Official43CoverState

    /** 该稿件没有 cover43，退回 pic + _1c。 */
    data object Unavailable : Official43CoverState
}

/** 4:3 档卡片按需取官方 cover43；预取命中时首帧即 Ready。 */
@Composable
internal fun rememberOfficial43CoverState(video: VideoItem, requestSpec: HomeCoverRequestSpec?): Official43CoverState {
    val key = FourByThreeCoverCache.keyOf(video)
    val needsLookup = requestSpec?.preferOfficial43 == true && video.pic43.isBlank() && key != null
    val initial: Official43CoverState = when {
        !needsLookup || key == null -> Official43CoverState.NotNeeded
        else -> FourByThreeCoverCache.cached(key)
            ?.let { Official43CoverState.Ready(it) }
            ?: Official43CoverState.Loading
    }
    var state by remember(key, needsLookup) { mutableStateOf(initial) }
    LaunchedEffect(key, needsLookup) {
        if (!needsLookup || key == null || state !is Official43CoverState.Loading) return@LaunchedEffect
        val cover = FourByThreeCoverCache.load(key, video.aid, video.bvid)
        state = if (cover != null) Official43CoverState.Ready(cover) else Official43CoverState.Unavailable
    }
    return if (needsLookup) state else Official43CoverState.NotNeeded
}

/** 卡片用：Ready 填 pic43；Loading 保留已有 pic 占位，避免冷启动缓存卡片先露出空白/占位图标。 */
internal fun VideoItem.withOfficial43CoverState(state: Official43CoverState): VideoItem = when (state) {
    is Official43CoverState.Ready -> if (pic43.isBlank()) copy(pic43 = state.url) else this
    // 4:3 封面仍在请求时继续展示已有封面（按当前卡片策略 Fit/Crop），等 cover43 到了再替换；
    // 直接清空 pic 会让首屏缓存卡片出现整屏占位图标，观感比短暂的 16:9→4:3 切换更差。
    Official43CoverState.Loading -> this
    else -> this
}

/**
 * 预取窗口用：命中缓存填 pic43；未命中触发后台拉取，同时保留原 pic 让预取窗口照常预取兜底封面。
 * 之前这里把 pic 置空会让预取窗口直接跳过这张卡（url 为空），滚到眼前才开始下载封面。
 */
internal fun resolvePreloadOfficial43Video(video: VideoItem, requestSpec: HomeCoverRequestSpec): VideoItem {
    if (!requestSpec.preferOfficial43 || video.pic43.isNotBlank()) return video
    val key = FourByThreeCoverCache.keyOf(video) ?: return video
    FourByThreeCoverCache.cached(key)?.let { return video.copy(pic43 = it) }
    FourByThreeCoverCache.prefetch(video)
    return video
}

/** 个人列表卡片（历史/收藏）用：按卡片框比例决定是否补官方 cover43。 */
@Composable
internal fun rememberPersonalCardCoverUrl(
    video: VideoItem,
    coverAspectRatio: Float? = null,
): String {
    val aspectRatio = coverAspectRatio ?: nonGridVideoCardCoverAspectRatio()
    val preferOfficial43 = isOfficialFourByThreeCoverRatio(aspectRatio)
    val requestSpec = remember(aspectRatio) {
        HomeCoverRequestSpec(widthPx = 0, heightPx = 0, preferOfficial43 = preferOfficial43)
    }
    val cover = video.withOfficial43CoverState(rememberOfficial43CoverState(video, requestSpec))
    val raw = if (preferOfficial43) cover.pic43.ifBlank { cover.pic } else cover.pic
    return remember(raw) { FormatUtils.fixImageUrl(raw) }
}
