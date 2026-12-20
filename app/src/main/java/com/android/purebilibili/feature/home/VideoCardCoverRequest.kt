package com.android.purebilibili.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import com.android.purebilibili.core.util.FormatUtils

/**
 * 按卡片当前比例生成带 CDN 尺寸/裁切参数的封面 URL，供首页流之外的卡片统一使用：
 * - 16:9 完整显示不裁切；
 * - 16:10 / 4:3 追加 `_1c` 居中裁切铺满；
 * - 4:3 完整显示（不裁切）。
 * 宽度按屏宽比例估算并向上 32 桶，保证同一屏内相邻卡片共享缓存。
 */
@Composable
internal fun rememberVideoCardCoverRequestUrl(
    rawUrl: String,
    coverAspectRatio: Float = com.android.purebilibili.core.ui.videoCardCoverAspectRatio(),
    widthFraction: Float = 0.5f,
): String {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val normalized = remember(rawUrl) { FormatUtils.fixImageUrl(rawUrl) }
    if (normalized.isBlank()) return normalized
    val strategy = com.android.purebilibili.core.ui.LocalHomeCoverDisplayStrategy.current
    val requestSpec = remember(
        coverAspectRatio, configuration.screenWidthDp, density.density, widthFraction, strategy,
    ) {
        resolveHomeCoverRequestSpec(
            cardWidthDp = (configuration.screenWidthDp * widthFraction).coerceAtLeast(120f),
            density = density.density,
            useLowQualityCover = false,
            coverAspectRatio = coverAspectRatio,
            strategy = strategy,
        )
    }
    return remember(normalized, requestSpec) { requestSpec.resolveUrl(normalized) }
}
