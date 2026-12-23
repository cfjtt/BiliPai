package com.android.purebilibili

/**
 * 冷启动开屏等待首页就绪的兜底超时。
 * 首页数据请求失败/网络极慢时不能无限停留在开屏，超时后直接放行，由首页自己的骨架屏/错误页接管。
 */
internal const val SPLASH_HOME_READY_TIMEOUT_MS = 6_000L

internal fun splashHomeReadyTimeoutMs(): Long = SPLASH_HOME_READY_TIMEOUT_MS

/**
 * 本次冷启动是否需要“等首页渲染完成后再退出开屏”。
 * 仅从桌面正常冷启动进入首页时等待；显式导航（深链/搜索/分享/继续播放）与未同意用户协议时
 * 首屏并不是首页内容，不应把开屏留在屏幕上。
 */
internal fun shouldHoldSplashUntilHomeReady(
    coldStart: Boolean,
    agreementAccepted: Boolean,
    explicitNavigationEntry: Boolean,
): Boolean = coldStart && agreementAccepted && !explicitNavigationEntry

/**
 * 冷启动首屏缓存落地的系统开屏保持上限：首屏快照通常几十毫秒内读完，
 * 超时立即放行，避免缓存读取异常时把开屏（深色下纯黑）拖长。
 */
internal const val STARTUP_CACHE_SPLASH_HOLD_TIMEOUT_MS = 350L

/**
 * 是否为了让首页首帧直接展示缓存而短暂保留系统开屏（仅普通冷启动进入首页、且未开启竖屏流优先时）。
 */
internal fun shouldHoldSplashForStartupCache(
    coldStart: Boolean,
    agreementAccepted: Boolean,
    explicitNavigationEntry: Boolean,
    launchFromHomeEntry: Boolean,
    portraitFeedPreferred: Boolean,
): Boolean = coldStart &&
    agreementAccepted &&
    !explicitNavigationEntry &&
    launchFromHomeEntry &&
    !portraitFeedPreferred

/**
 * 首屏缓存开屏保持：预加载尚未完成，或已有缓存但 HomeViewModel 尚未消费完时继续保留；
 * 预加载已结束且没有可用缓存时立即放行，由首页正常骨架/网络流程接管。
 */
internal fun shouldKeepSplashForStartupCache(
    holdForStartupCache: Boolean,
    startupCacheSettled: Boolean,
    startupCacheHasResult: Boolean,
    startupCacheConsumed: Boolean,
    holdReleased: Boolean,
): Boolean = holdForStartupCache &&
    !holdReleased &&
    (!startupCacheSettled || (startupCacheHasResult && !startupCacheConsumed))

/**
 * 无自定义开屏壁纸时：系统开屏（图标 + 背景）保持到首页就绪，再播放飞出/移除动画。
 * 有自定义开屏壁纸时：系统开屏先按原流程退出露出壁纸层，由壁纸层继续等待首页就绪。
 */
internal fun shouldHoldSystemSplashForHome(
    holdUntilHomeReady: Boolean,
    customSplashWallpaperActive: Boolean,
): Boolean = holdUntilHomeReady && !customSplashWallpaperActive

internal fun shouldHoldCustomSplashOverlayForHome(
    holdUntilHomeReady: Boolean,
    customSplashWallpaperActive: Boolean,
): Boolean = holdUntilHomeReady && customSplashWallpaperActive

/**
 * 系统开屏 keepOnScreenCondition：首页内容就绪或兜底放行（超时 / 进入后台）前保持开屏。
 * 注意 keepOnScreenCondition 返回 true 时系统会取消整窗绘制，因此首页就绪必须来自布局/组合信号，
 * 不能依赖首页卡片实际绘制完成。
 */
internal fun shouldKeepSystemSplashOnScreen(
    holdUntilHomeReady: Boolean,
    homeContentReady: Boolean,
    holdReleased: Boolean,
): Boolean = holdUntilHomeReady && !homeContentReady && !holdReleased

/**
 * 自定义开屏壁纸层是否继续保留。
 * 系统开屏退出前壁纸层被系统开屏遮挡，需要等系统开屏开始退出后再按首页就绪状态淡出。
 */
internal fun shouldKeepCustomSplashOverlayVisible(
    splashExitStarted: Boolean,
    holdUntilHomeReady: Boolean,
    homeContentReady: Boolean,
    holdReleased: Boolean,
): Boolean {
    if (!splashExitStarted) return true
    if (!holdUntilHomeReady) return false
    return !homeContentReady && !holdReleased
}

/**
 * 首页首屏数据落稳的稳定窗口：首刷完成且无刷新中后，再等一小段时间让卡片布局/入场动画收尾，
 * 避免开屏退场与首页卡片刷新/重排撞在一起产生“卡片抖动”的假象。
 */
internal const val SPLASH_HOME_SETTLE_STABLE_MS = 120L

/**
 * 全屏开屏等待首页首屏数据落稳的最长时间：网络很慢或失败时不能无限停留在开屏，
 * 超时后照常退场，由首页自己的骨架屏/错误页接管。
 */
internal const val SPLASH_HOME_SETTLE_TIMEOUT_MS = 500L

internal fun splashHomeSettleStableMs(): Long = SPLASH_HOME_SETTLE_STABLE_MS

internal fun splashHomeSettleTimeoutMs(): Long = SPLASH_HOME_SETTLE_TIMEOUT_MS

/**
 * 全屏开屏（音浪跳字）何时开始退场：
 * 首页布局就绪且首张真实卡片已绘制完成，或兜底放行（超时/退后台）。
 * 不再等首刷彻底结束：只要首卡真正画完就退场，把列表首次渲染与封面图解码/布局的开销留在开屏遮挡期间，
 * 避免开屏退场动画与列表出现撞在同一帧造成冷启动掉帧，同时不因后台补拉/刷新中状态把开屏拖长。
 */
internal fun shouldExitBrandSplashForHome(
    homeContentReady: Boolean,
    homeFirstCardDrawn: Boolean,
    holdReleased: Boolean,
): Boolean = (homeContentReady && homeFirstCardDrawn) || holdReleased
