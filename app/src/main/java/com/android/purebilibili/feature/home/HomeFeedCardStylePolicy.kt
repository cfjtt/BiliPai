package com.android.purebilibili.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.layout.ContentScale
import com.android.purebilibili.core.store.HomeCoverDisplayStrategy
import com.android.purebilibili.core.store.HomeFeedCardStyle
import com.android.purebilibili.core.store.SingleColumnCardStyle
import com.android.purebilibili.core.ui.LocalHomeCoverDisplayStrategy
import com.android.purebilibili.core.util.WindowWidthSizeClass

/** 封面留边区域如何补齐。 */
internal enum class HomeCoverBackdrop {
    /** 不额外绘制背景，透出卡片/容器底色。 */
    NONE,
    /** 用主题页面背景色补齐留白（浅色白底 / 深色暗底）。 */
    THEME_COLOR,
    /** 用同一张封面的模糊图铺底。 */
    BLUR,
}

internal data class HomeFeedCardLayout(
    val coverAspectRatio: Float,
    val outerPaddingDp: Int,
    val itemSpacingDp: Int,
    val verticalItemSpacingDp: Int = itemSpacingDp,
    val storyCardHorizontalPaddingDp: Int,
    val density: HomeFeedCardDensityPolicy,
    val cardCornerOverrideDp: Int? = null,
    /** 封面框固定为 [coverAspectRatio] 并用对应绘制策略铺满/完整显示。 */
    val fillCoverFrame: Boolean = false,
) {
    val compactMetadata: Boolean get() = density.compactMetadata
    val titleMinLines: Int get() = density.titleMinLines
    val titleMaxLines: Int get() = density.titleMaxLines
    val compactStatsOnCover: Boolean get() = density.compactStatsOnCover
}

/** 4:3 列表框，优先服务端 4:3 资产并裁切铺满。 */
internal const val HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO = 4f / 3f

/** 16:10，介于 16:9 与 4:3 之间，CDN 居中裁切铺满。 */
internal const val HOME_FEED_BILIPAI_COVER_ASPECT_RATIO = 16f / 10f

/** 完整显示档的封面框比例。 */
internal const val HOME_FEED_FULL_COVER_ASPECT_RATIO = 16f / 9f

/** @deprecated 使用 [HOME_FEED_FULL_COVER_ASPECT_RATIO] */
internal const val HOME_FEED_CURRENT_COVER_ASPECT_RATIO = HOME_FEED_FULL_COVER_ASPECT_RATIO

/**
 * 封面绘制方式（所有入口共用同一策略）：
 * - [HomeCoverDisplayStrategy.AUTO]（旧行为）：16:9 Fit 完整显示；16:10 裁切铺满；4:3 优先服务端 4:3 资产并 Fit 完整显示；
 * - [HomeCoverDisplayStrategy.FILL]：Crop 铺满；
 * - [HomeCoverDisplayStrategy.FIT] / [HomeCoverDisplayStrategy.BLUR] / [HomeCoverDisplayStrategy.LETTERBOX]：Fit 完整显示。
 */
internal fun resolveHomeFeedCoverContentScale(
    coverAspectRatio: Float,
    strategy: HomeCoverDisplayStrategy = HomeCoverDisplayStrategy.AUTO,
): ContentScale = when (strategy) {
    HomeCoverDisplayStrategy.FILL -> ContentScale.Crop
    HomeCoverDisplayStrategy.FIT,
    HomeCoverDisplayStrategy.BLUR,
    HomeCoverDisplayStrategy.LETTERBOX -> ContentScale.Fit
    HomeCoverDisplayStrategy.AUTO ->
        if (resolveHomeCoverCropsToFrame(coverAspectRatio)) ContentScale.Crop else ContentScale.Fit
}

/** 封面留边补齐方式；仅 Fit 类策略生效。 */
internal fun resolveHomeCoverBackdrop(
    coverAspectRatio: Float,
    strategy: HomeCoverDisplayStrategy = HomeCoverDisplayStrategy.AUTO,
): HomeCoverBackdrop = when (strategy) {
    HomeCoverDisplayStrategy.FILL -> HomeCoverBackdrop.NONE
    HomeCoverDisplayStrategy.FIT -> HomeCoverBackdrop.NONE
    HomeCoverDisplayStrategy.BLUR -> HomeCoverBackdrop.BLUR
    HomeCoverDisplayStrategy.LETTERBOX -> HomeCoverBackdrop.THEME_COLOR
    HomeCoverDisplayStrategy.AUTO ->
        if (coverAspectRatio <= HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO + 0.01f) {
            HomeCoverBackdrop.THEME_COLOR
        } else {
            HomeCoverBackdrop.NONE
        }
}

/** Fit 档下封面与封面框比例不一致时，是否用主题背景色填充留白（旧行为 4:3 档 / LETTERBOX 策略）。 */
internal fun resolveHomeFeedCoverUsesBlurredBackdrop(
    coverAspectRatio: Float,
    strategy: HomeCoverDisplayStrategy = HomeCoverDisplayStrategy.AUTO,
): Boolean = resolveHomeCoverBackdrop(coverAspectRatio, strategy) != HomeCoverBackdrop.NONE

/** 卡片组合内读取当前设置策略并解析 ContentScale，避免每个调用点重复读取 CompositionLocal。 */
@Composable
@ReadOnlyComposable
internal fun homeCoverContentScale(coverAspectRatio: Float): ContentScale =
    resolveHomeFeedCoverContentScale(coverAspectRatio, LocalHomeCoverDisplayStrategy.current)

/** 卡片组合内读取当前设置策略并解析留边补齐方式。 */
@Composable
@ReadOnlyComposable
internal fun homeCoverBackdrop(coverAspectRatio: Float): HomeCoverBackdrop =
    resolveHomeCoverBackdrop(coverAspectRatio, LocalHomeCoverDisplayStrategy.current)

/**
 * 解析网格和通栏视频卡封面框比例。
 */
@Suppress("UNUSED_PARAMETER") // Column count and window size affect layout, never the selected cover ratio.
internal fun resolveHomeFeedCoverAspectRatio(
    style: HomeFeedCardStyle,
    gridColumns: Int = 2,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
): Float {
    return when (style) {
        HomeFeedCardStyle.CURRENT -> HOME_FEED_FULL_COVER_ASPECT_RATIO
        HomeFeedCardStyle.OFFICIAL -> HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO
        HomeFeedCardStyle.BILIPAI -> HOME_FEED_BILIPAI_COVER_ASPECT_RATIO
    }
}

/** 旧版 4:3 官方紧凑比例下的 8dp 小圆角已废弃，全站统一使用 Card 圆角 token。 */
internal const val HOME_FEED_OFFICIAL_CARD_CORNER_DP = 8

/** 列数为 1 时是否使用左封面右文字。大封面继续走通栏封面在上的网格卡片。 */
internal fun useHorizontalSingleColumnCard(
    columns: Int,
    style: SingleColumnCardStyle,
): Boolean = columns == 1 && style == SingleColumnCardStyle.HORIZONTAL

@Suppress("UNUSED_PARAMETER")
internal fun resolveHomeFeedCardLayout(
    style: HomeFeedCardStyle,
    gridColumns: Int = 2,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    nativeMiuix: Boolean = false,
): HomeFeedCardLayout {
    val coverAspectRatio = resolveHomeFeedCoverAspectRatio(
        style = style,
        gridColumns = gridColumns,
        widthSizeClass = widthSizeClass,
    )
    val density = resolveHomeFeedCardDensityPolicy(
        style = style,
        gridColumns = gridColumns,
        widthSizeClass = widthSizeClass,
    )
    // 列表网格尽量铺满屏宽：左右贴边只留 2dp，卡片间 4dp，纵向 6dp；首页/热门/直播/分区统一使用该间距。
    return HomeFeedCardLayout(
        coverAspectRatio = coverAspectRatio,
        outerPaddingDp = 2,
        itemSpacingDp = 4,
        verticalItemSpacingDp = 6,
        storyCardHorizontalPaddingDp = when (style) {
            HomeFeedCardStyle.CURRENT -> 16
            HomeFeedCardStyle.OFFICIAL -> 0
            HomeFeedCardStyle.BILIPAI -> 8
        },
        density = density,
        // 全站封面与媒体卡片统一使用 ContainerLevel.Card 圆角 token，不再为 4:3 单独缩小圆角。
        cardCornerOverrideDp = null,
        fillCoverFrame = style != HomeFeedCardStyle.CURRENT,
    )
}
