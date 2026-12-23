package com.android.purebilibili

import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 冷启动开屏动画：「音浪跳字 · 缩放淡出」(Wave Wordmark Splash)。
 *
 * 纯黑全屏（浅色模式为纯白），不含任何 App 图标，用字标与音浪完成一次完整开屏：
 * 1. 系统开屏窗口只做一次极短的整窗淡出（仅 View.alpha），与 Compose 全屏开屏同底色交叉溶解；
 * 2. Compose 全屏开屏层接管：小写粗圆体 "bilipai"（bili 白、pai 品牌粉）整体淡入并逐字波浪跳起，
 *    下方五根粉白音浪条随之淡入并持续律动；
 * 3. 停留 120ms 让字标与音浪落稳，停留与等待首页并行：等待期间音浪继续律动，不定格；
 * 4. 首页布局就绪且首张真实卡片已绘制后，整层以缓入缓出曲线轻微放大到 1.06 并淡出（fade-through），
 *    同时首页在下方从 1.04 倍、下移 12dp 落稳到 1.0 / 0；
 * 5. 入场后最多再等首页 500ms（超时直接退场，由首页骨架屏/缓存接管），
 *    全程约 1.1 秒起、最长约 1.5 秒，首页完全落稳后整层从组合中移除，稳态零开销。
 *
 * 性能约束：字母与音浪只改 graphicsLayer 的 alpha / translationY / scaleY，
 * 整层只改 translationY（RenderNode 属性），无渐变重绘、无 RenderEffect 实时模糊、无 3D 或额外图层，
 * 帧回调内不分配对象。
 */

/** 系统开屏窗口淡出时长（与 Compose 全屏开屏交叉溶解）。 */
internal fun splashSystemFadeDurationMs(): Long = 180L

/** 全屏开屏入场（字母波浪跳起 + 音浪律动）时长。 */
internal fun splashBrandIntroDurationMs(): Long = 600L

/** 入场完成后到开始退场的停留，让字标落稳。 */
internal fun splashBrandDwellDurationMs(): Long = 120L

/** 全屏开屏退场（整层缩放淡出）时长。 */
internal fun splashBrandExitDurationMs(): Long = 420L

/**
 * 停留结束后的剩余等待预算：等待首页期间音浪继续按该时长律动（与停留无缝衔接），
 * 首页就绪则提前结束等待并开始退场。
 */
internal fun splashBrandHoldDurationMs(): Long =
    (splashHomeSettleTimeoutMs() - splashBrandDwellDurationMs()).coerceAtLeast(0L)

internal fun splashExitDurationMs(): Long = splashSystemFadeDurationMs()

/** 首页入场（1.04 → 1.00 落稳 + 上移 12dp → 0）时长；与开屏淡出同时开始、重叠进行。 */
internal fun splashContentRevealDurationMs(): Long = 600L

/** 等待系统开屏开始退场的兜底超时。 */
internal fun splashExitWaitTimeoutMs(): Long = splashExitDurationMs() + 500L

/** 首页内容入场等待总超时（含全屏开屏完整播放时长）。 */
internal fun splashContentRevealWaitTimeoutMs(): Long =
    splashExitWaitTimeoutMs() + splashHomeReadyTimeoutMs() +
        splashBrandIntroDurationMs() + splashBrandDwellDurationMs() + splashBrandExitDurationMs()

/** 首页入场缩放起始值：1.04 → 1.00（开屏淡出下方同步落稳）。 */
internal const val SPLASH_CONTENT_REVEAL_START_SCALE = 1.04f

/** 首页入场起始下移（dp）：12 → 0。 */
internal const val SPLASH_CONTENT_REVEAL_RISE_DP = 12f

/** 自定义开屏壁纸淡出时轻微推近的最大比例：1.00 → 1.06。 */
internal const val SPLASH_OVERLAY_FADE_ZOOM = 0.06f

/** 音浪跳字：7 个小写字母 "bilipai"，后 3 个（pai）用品牌粉。 */
internal const val SPLASH_WAVE_LETTER_COUNT = 7
internal const val SPLASH_WAVE_TEXT = "bilipai"
internal const val SPLASH_WAVE_PINK_START_INDEX = 4

/** 字母波浪节奏：每 40ms 依次起跳，单个字母动画 360ms（6*40+360 = 600ms，正好在入场结束时全部落稳）。 */
internal const val SPLASH_WAVE_LETTER_STAGGER_MS = 40f
internal const val SPLASH_WAVE_LETTER_DURATION_MS = 360f

/** 字母波浪位移（dp）：起跳前在下方 20dp，弹到上方 -15dp，回落到 +3dp 过冲，最后落稳到 0。 */
internal const val SPLASH_WAVE_LETTER_DROP_DP = 20f
internal const val SPLASH_WAVE_LETTER_RISE_DP = -15f
internal const val SPLASH_WAVE_LETTER_OVERSHOOT_DP = 3f

/** 音浪条：5 根，粉白交替（索引 1、3 为白）。 */
internal const val SPLASH_EQUALIZER_BAR_COUNT = 5

/** 字标顶部纵向位置（相对屏幕高度），与预览一致：44%。 */
internal const val SPLASH_WORDMARK_TOP_RATIO = 0.44f

/** 开屏退场缩放淡出：整层从 1.00 轻微放大到 1.06 的同时淡出到全透明。 */
internal const val SPLASH_EXIT_ZOOM = 0.06f

private val SPLASH_EQUALIZER_PERIODS_MS = floatArrayOf(720f, 580f, 820f, 640f, 760f)
private val SPLASH_EQUALIZER_PHASES = floatArrayOf(0f, 1.7f, 3.1f, 0.9f, 4.4f)

private const val WAVE_RISE_END = 0.42f
private const val WAVE_FALL_END = 0.72f
private const val LETTER_FADE_IN_END = 0.16f

/** 某个字母当前的局部进度（0..1）：随入场进度依次延迟 40ms 起跳，单字母持续 360ms。 */
internal fun splashWaveLetterProgress(progress: Float, index: Int): Float {
    val elapsedMs = progress.coerceIn(0f, 1f) * splashBrandIntroDurationMs().toFloat()
    return ((elapsedMs - index * SPLASH_WAVE_LETTER_STAGGER_MS) / SPLASH_WAVE_LETTER_DURATION_MS)
        .coerceIn(0f, 1f)
}

/** 字母透明度：局部进度前 16% 淡入。 */
internal fun splashWaveLetterOpacity(letterProgress: Float): Float =
    (letterProgress.coerceIn(0f, 1f) / LETTER_FADE_IN_END).coerceIn(0f, 1f)

/**
 * 字母纵向位移（dp）：20 → -15（弹起）→ +3（回落过冲）→ 0（落稳）。
 * 只做纯算术，不分配对象。
 */
internal fun splashWaveLetterOffsetDp(letterProgress: Float): Float {
    val p = letterProgress.coerceIn(0f, 1f)
    return when {
        p < WAVE_RISE_END ->
            SPLASH_WAVE_LETTER_DROP_DP +
                (SPLASH_WAVE_LETTER_RISE_DP - SPLASH_WAVE_LETTER_DROP_DP) *
                easeOutCubic(p / WAVE_RISE_END)
        p < WAVE_FALL_END ->
            SPLASH_WAVE_LETTER_RISE_DP +
                (SPLASH_WAVE_LETTER_OVERSHOOT_DP - SPLASH_WAVE_LETTER_RISE_DP) *
                easeInOutCubic((p - WAVE_RISE_END) / (WAVE_FALL_END - WAVE_RISE_END))
        else ->
            SPLASH_WAVE_LETTER_OVERSHOOT_DP +
                (0f - SPLASH_WAVE_LETTER_OVERSHOOT_DP) *
                easeInOutCubic((p - WAVE_FALL_END) / (1f - WAVE_FALL_END))
    }
}

/** 开屏内容（字标 + 音浪）整体淡入时长：入场前 150ms 从透明淡入，随后字标逐字跳起、音浪律动。 */
internal fun splashBrandContentFadeInDurationMs(): Long = 150L

/**
 * 开屏内容整体淡入透明度：入场前 150ms 从 0 → 1（ease-out cubic），之后保持 1。
 * 纯色幕布背景保持不透明（与系统开屏同底色交叉溶解），只让字标与音浪淡入，
 * 避免整层透明淡入时闪出一帧窗口背景。
 */
internal fun splashBrandContentAlpha(progress: Float): Float {
    val elapsedMs = progress.coerceIn(0f, 1f) * splashBrandIntroDurationMs().toFloat()
    return easeOutCubic(
        (elapsedMs / splashBrandContentFadeInDurationMs().coerceAtLeast(1L)).coerceIn(0f, 1f)
    )
}

/** 入场已进行的毫秒数（用于音浪律动的时间轴）。 */
internal fun splashWaveElapsedMs(progress: Float): Float =
    progress.coerceIn(0f, 1f) * splashBrandIntroDurationMs().toFloat()

/** 音浪条整体透明度：120ms 后开始淡入，320ms 完全显现。 */
internal fun splashEqualizerAlpha(progress: Float): Float {
    val elapsedMs = splashWaveElapsedMs(progress)
    return easeOutCubic(((elapsedMs - 120f) / 200f).coerceIn(0f, 1f))
}

/** 单根音浪条缩放（0.30..1.00）：按各自周期与相位做正弦律动，帧内零分配。 */
internal fun splashEqualizerBarScale(progress: Float, barIndex: Int): Float =
    splashEqualizerBarScaleAt(splashWaveElapsedMs(progress), barIndex)

/** 单根音浪条在指定时间轴毫秒处的缩放（0.30..1.00）：入场、停留、退场期间都可持续律动。 */
internal fun splashEqualizerBarScaleAt(elapsedMs: Float, barIndex: Int): Float {
    val safeIndex = barIndex.coerceIn(0, SPLASH_EQUALIZER_BAR_COUNT - 1)
    val period = SPLASH_EQUALIZER_PERIODS_MS[safeIndex]
    val phase = SPLASH_EQUALIZER_PHASES[safeIndex]
    val angle = (2.0 * Math.PI * (elapsedMs / period) + phase).toFloat()
    val wave = 0.5f + 0.5f * sin(angle)
    return 0.30f + 0.70f * wave
}

/** 开屏退场透明度：1 → 0，缓入缓出（ease-in-out cubic），与首页落稳交叉溶解。 */
internal fun splashExitAlpha(progress: Float): Float {
    val t = progress.coerceIn(0f, 1f)
    return 1f - easeInOutCubic(t)
}

/** 开屏退场缩放：1.00 → 1.06，ease-out cubic，轻微推近同时淡出。 */
internal fun splashExitScale(progress: Float): Float {
    val t = easeOutCubic(progress.coerceIn(0f, 1f))
    return 1f + SPLASH_EXIT_ZOOM * t
}

/** 首页入场透明度：首页在开屏层下方始终不透明，由开屏层淡出负责露出。 */
internal fun splashContentRevealAlpha(@Suppress("UNUSED_PARAMETER") progress: Float): Float = 1f

/** 首页入场缩放：1.04 → 1.00（ease-out cubic）。 */
internal fun splashContentRevealScale(progress: Float): Float {
    val t = easeOutCubic(progress.coerceIn(0f, 1f))
    return SPLASH_CONTENT_REVEAL_START_SCALE +
        (1f - SPLASH_CONTENT_REVEAL_START_SCALE) * t
}

/** 首页入场下移：12dp → 0（ease-out cubic），与开屏淡出重叠落稳。 */
internal fun splashContentRevealTranslationDp(progress: Float): Float =
    (1f - easeOutCubic(progress.coerceIn(0f, 1f))) * SPLASH_CONTENT_REVEAL_RISE_DP

/** 自定义开屏壁纸淡出时的推近比例：overlayAlpha = 1 时为 1.0，淡出到 0 时放大到 1.06。 */
internal fun splashOverlayFadeScale(overlayAlpha: Float): Float {
    val alpha = overlayAlpha.coerceIn(0f, 1f)
    return 1f + SPLASH_OVERLAY_FADE_ZOOM * (1f - alpha)
}

internal fun splashFlyoutCornerRadiusPx(sizePx: Int): Float {
    return sizePx.coerceAtLeast(0) * 0.24f
}

internal fun resolveSplashFlyoutTargetSizePx(
    systemIconWidthPx: Int,
    systemIconHeightPx: Int,
    density: Float,
): Int {
    val safeDensity = density.coerceAtLeast(0.1f)
    return if (hasSplashFlyoutIconSize(systemIconWidthPx, systemIconHeightPx, safeDensity)) {
        minOf(systemIconWidthPx, systemIconHeightPx)
    } else {
        (112f * safeDensity).roundToInt().coerceAtLeast(1)
    }
}

internal fun hasSplashFlyoutIconSize(widthPx: Int, heightPx: Int, density: Float): Boolean {
    val shortSidePx = minOf(widthPx, heightPx)
    return maxOf(widthPx, heightPx) <= shortSidePx * 1.2f && shortSidePx / density in 72f..160f
}

internal fun splashProgressAfter(progress: Float, start: Float): Float =
    ((progress - start) / (1f - start)).coerceIn(0f, 1f)

internal enum class SplashFlyoutTargetType {
    SYSTEM_ICON,
    FALLBACK_ICON,
    SPLASH_ROOT
}

internal fun resolveSplashFlyoutTargetType(
    hasSystemIcon: Boolean,
    hasFallbackIcon: Boolean
): SplashFlyoutTargetType {
    return when {
        hasSystemIcon -> SplashFlyoutTargetType.SYSTEM_ICON
        hasFallbackIcon -> SplashFlyoutTargetType.FALLBACK_ICON
        else -> SplashFlyoutTargetType.SPLASH_ROOT
    }
}

private fun easeOutCubic(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    val inv = 1f - t
    return 1f - inv * inv * inv
}

private fun easeInOutCubic(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    if (t < 0.5f) return 4f * t * t * t
    val inv = -2f * t + 2f
    return 1f - (inv * inv * inv) / 2f
}
