package com.android.purebilibili.feature.video.screen

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
internal fun VideoDetailScreenContent(
    transitionState: VideoDetailTransitionState,
    routeSheetMotion: VideoDetailRouteSheetMotion,
    isFullscreenMode: Boolean,
    backgroundColor: Color,
    modifier: Modifier,
    isPortraitFullscreen: Boolean = false,
    backgroundAlphaProvider: () -> Float = { 1f },
    mainContent: @Composable BoxScope.() -> Unit,
    overlayContent: @Composable BoxScope.() -> Unit
) {
    // 竖屏全屏播放页必须整屏不透明（黑底）且不缩进，否则独立播放窗口入场时
    // 页面四周会透出下层首页；横屏全屏/小窗同理。
    VideoDetailRouteSheetHost(
        frameProvider = transitionState.routeSheetFrameProvider,
        motion = routeSheetMotion,
        isFullscreenMode = isFullscreenMode || isPortraitFullscreen,
        backgroundColor = backgroundColor,
        backgroundAlphaProvider = backgroundAlphaProvider,
        modifier = modifier,
        content = mainContent,
        overlayContent = overlayContent
    )
}
