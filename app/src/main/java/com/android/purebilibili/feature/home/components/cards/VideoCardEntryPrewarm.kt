package com.android.purebilibili.feature.home.components.cards

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalContext
import com.android.purebilibili.feature.video.playback.policy.VideoEntryPrewarm

/** 卡片稳定可见多久后才开始预取，避免快速滑动时把沿途卡片全部排队。 */
internal const val VIDEO_CARD_ENTRY_PREWARM_VISIBLE_DELAY_MS = 360L

/** 卡片至少露出该比例（相对卡片自身面积）才算可见。 */
internal const val VIDEO_CARD_ENTRY_PREWARM_MIN_VISIBLE_FRACTION = 0.45f

internal fun shouldRequestVideoEntryPrewarm(
    visible: Boolean,
    enabled: Boolean,
    bvid: String,
): Boolean = visible && enabled && bvid.isNotBlank()

/**
 * 任意列表卡片挂上即可：卡片在窗口内稳定可见一段时间后，预取该视频的详情、
 * 播放地址与首段码流；滑出视口由可见性回调撤销等待。覆盖首页、搜索、空间、
 * 历史/收藏、稍后再看、动态与相关推荐等所有使用视频卡片的入口。
 */
@Composable
internal fun Modifier.videoEntryPrewarm(
    bvid: String,
    aid: Long = 0L,
    cid: Long = 0L,
    enabled: Boolean = true,
): Modifier {
    if (!enabled) return this
    val context = LocalContext.current
    val visibilityModifier = Modifier.onVisibilityChanged(
        minFractionVisible = VIDEO_CARD_ENTRY_PREWARM_MIN_VISIBLE_FRACTION,
        minDurationMs = VIDEO_CARD_ENTRY_PREWARM_VISIBLE_DELAY_MS,
    ) { visible ->
        if (shouldRequestVideoEntryPrewarm(visible, enabled, bvid)) {
            VideoEntryPrewarm.request(context, bvid, aid, cid)
        }
    }
    return this.then(visibilityModifier)
}
