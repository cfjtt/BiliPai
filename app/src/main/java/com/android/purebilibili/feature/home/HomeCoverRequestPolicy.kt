package com.android.purebilibili.feature.home

import com.android.purebilibili.core.store.HomeCoverDisplayStrategy
import com.android.purebilibili.core.util.FormatUtils
import com.android.purebilibili.data.model.response.VideoItem
import com.android.purebilibili.feature.home.components.cards.resolveVideoCardCoverCacheKey
import kotlin.math.abs
import kotlin.math.ceil

internal fun isOfficialFourByThreeCoverRatio(coverAspectRatio: Float): Boolean =
    abs(coverAspectRatio - HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO) < 0.01f

/** 4:3 档位优先使用官方 pic_4_3 / cover43 封面，无专用封面时回退原 pic。 */
internal fun VideoItem.resolvePreferredCoverUrl(preferOfficial43: Boolean): String =
    if (preferOfficial43 && pic43.isNotBlank()) pic43 else pic

/**
 * 封面请求参数：宽高按卡片实际尺寸推导，是否让 CDN 裁切由卡片比例决定。
 * - [crop]：CDN 追加 `_1c` 按目标宽高居中裁切；
 * - [preferOfficial43]：优先取服务端下发的 4:3 资产（pic43 / cover43 / 推荐流 4:3 cover）。
 */
internal data class HomeCoverRequestSpec(
    val widthPx: Int,
    val heightPx: Int,
    val crop: Boolean = false,
    val preferOfficial43: Boolean = false,
) {
    // 不裁切档与裁切铺满档使用不同后缀，避免两档共用同一份内存/磁盘缓存。
    val cacheKeySuffix: String = "${if (crop) "fill" else "full"}_${widthPx}x$heightPx"

    fun resolveUrl(url: String?): String =
        FormatUtils.buildSizedImageUrl(url, width = widthPx, height = heightPx, crop = crop)
}

/** Shared identity for the visible cover and its ahead-of-scroll preload. */
internal data class HomeCoverImageSource(val url: String, val cacheKey: String)

internal fun resolveHomeCoverImageSource(
    video: VideoItem,
    useLowQualityCover: Boolean,
    requestSpec: HomeCoverRequestSpec? = null,
    coverAspectRatio: Float? = null,
): HomeCoverImageSource {
    val preferOfficial43 = requestSpec?.preferOfficial43 == true ||
        (requestSpec == null && coverAspectRatio != null && resolveHomeCoverPrefersOfficial43(coverAspectRatio))
    val rawCoverUrl = video.resolvePreferredCoverUrl(preferOfficial43)
    return HomeCoverImageSource(
        url = requestSpec?.resolveUrl(rawCoverUrl)
            ?: FormatUtils.resolveVideoCoverUrl(rawCoverUrl, useLowQuality = useLowQualityCover),
        cacheKey = resolveVideoCardCoverCacheKey(
            video = video,
            useLowQualityCover = useLowQualityCover,
            requestSpec = requestSpec,
            rawCoverUrl = rawCoverUrl,
        ),
    )
}

internal fun resolveHomeCoverRequestSpec(
    cardWidthDp: Float,
    density: Float,
    useLowQualityCover: Boolean,
    coverAspectRatio: Float,
    strategy: HomeCoverDisplayStrategy = HomeCoverDisplayStrategy.AUTO,
): HomeCoverRequestSpec {
    val widthPx = if (useLowQualityCover) {
        240
    } else {
        val sampledWidthPx = ceil(cardWidthDp.coerceAtLeast(0f) * density.coerceAtLeast(0f)).toInt()
        // Small buckets preserve cache reuse across nearby viewport widths.
        (((sampledWidthPx + 31) / 32) * 32).coerceIn(64, 1280)
    }
    val ratio = coverAspectRatio.takeIf { it.isFinite() && it > 0f } ?: HOME_FEED_FULL_COVER_ASPECT_RATIO
    val crop = resolveHomeCoverCropsToFrame(ratio, strategy)
    val heightPx = if (!crop && ratio >= 1.5f) {
        // 完整显示档：方形解码上限，原图按 Fit 完整展示，不裁切。
        widthPx
    } else {
        ceil(widthPx / ratio).toInt().coerceAtLeast(1)
    }
    val preferOfficial43 = resolveHomeCoverPrefersOfficial43(ratio)
    return HomeCoverRequestSpec(
        widthPx = widthPx,
        heightPx = heightPx,
        crop = crop,
        preferOfficial43 = preferOfficial43,
    )
}

/** 4:3 优先使用服务端 4:3 封面资产并完整显示（原图非 4:3 时留白用主题背景色补齐）。 */
internal fun resolveHomeCoverPrefersOfficial43(coverAspectRatio: Float): Boolean =
    coverAspectRatio <= HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO + 0.01f

/**
 * 需要用 CDN 居中裁切铺满的档位：
 * - [HomeCoverDisplayStrategy.FILL]：任何比例都按封面框比例居中裁切（`_1c`）；
 * - [HomeCoverDisplayStrategy.FIT] / [HomeCoverDisplayStrategy.BLUR] / [HomeCoverDisplayStrategy.LETTERBOX]：
 *   保留完整画面，不裁切，由展示策略在本地做留边 / 模糊底 / 纯色留白；
 * - [HomeCoverDisplayStrategy.AUTO]（旧行为）：仅 16:10 裁切铺满，4:3 优先服务端 4:3 资产并保留完整画面，
 *   16:9 同样保留完整画面。
 */
internal fun resolveHomeCoverCropsToFrame(
    coverAspectRatio: Float,
    strategy: HomeCoverDisplayStrategy = HomeCoverDisplayStrategy.AUTO,
): Boolean = when (strategy) {
    HomeCoverDisplayStrategy.FILL -> true
    HomeCoverDisplayStrategy.FIT,
    HomeCoverDisplayStrategy.BLUR,
    HomeCoverDisplayStrategy.LETTERBOX -> false
    HomeCoverDisplayStrategy.AUTO ->
        abs(coverAspectRatio - HOME_FEED_BILIPAI_COVER_ASPECT_RATIO) <= 0.01f
}
