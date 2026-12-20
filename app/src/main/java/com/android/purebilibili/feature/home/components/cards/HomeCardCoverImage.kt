package com.android.purebilibili.feature.home.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.core.ui.components.PageAwareAsyncImage
import com.android.purebilibili.feature.home.HomeCoverBackdrop

/**
 * 列表/详情通用封面图：
 * - [HomeCoverBackdrop.NONE]：按 [contentScale] 直接绘制（铺满裁切或完整显示透出卡片底色）；
 * - [HomeCoverBackdrop.THEME_COLOR]（留白）：前景 Fit 完整显示，留白用主题页面背景色补齐
 *   （跟随深色风格：深色主题为暗色、浅色主题为白色），与页面底色一致不割裂；
 * - [HomeCoverBackdrop.BLUR]（模糊背景）：前景 Fit 完整显示，留白用同一张封面的模糊图铺底。
 */
@Composable
internal fun HomeCardCoverImage(
    model: Any?,
    contentScale: ContentScale,
    modifier: Modifier = Modifier,
    loadingAllowed: Boolean = true,
    dimInDarkTheme: Boolean = true,
    contentDescription: String? = null,
    colorFilter: androidx.compose.ui.graphics.ColorFilter? = null,
    backdrop: HomeCoverBackdrop = HomeCoverBackdrop.NONE,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
) {
    if (backdrop == HomeCoverBackdrop.NONE) {
        PageAwareAsyncImage(
            model = model,
            dimInDarkTheme = dimInDarkTheme,
            loadingAllowed = loadingAllowed,
            contentDescription = contentDescription,
            colorFilter = colorFilter,
            onSuccess = onSuccess,
            modifier = modifier,
            contentScale = contentScale,
            alignment = Alignment.Center,
        )
        return
    }
    val backdropColor = AppSurfaceTokens.background()
    Box(modifier = modifier.clipToBounds().background(backdropColor)) {
        if (backdrop == HomeCoverBackdrop.BLUR) {
            // 同一模型二次解码命中内存缓存；模糊层仅负责补边，不参与语义与成功回调。
            PageAwareAsyncImage(
                model = model,
                dimInDarkTheme = dimInDarkTheme,
                loadingAllowed = loadingAllowed,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.12f
                    }
                    .blur(20.dp),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
            )
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.16f)))
        }
        PageAwareAsyncImage(
            model = model,
            dimInDarkTheme = dimInDarkTheme,
            loadingAllowed = loadingAllowed,
            contentDescription = contentDescription,
            colorFilter = colorFilter,
            onSuccess = onSuccess,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Fit,
            alignment = Alignment.Center,
        )
    }
}
