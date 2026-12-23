package com.android.purebilibili

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashHomeReadyPolicyTest {

    @Test
    fun holdsSplashOnlyForPlainColdStartIntoHome() {
        assertTrue(
            shouldHoldSplashUntilHomeReady(
                coldStart = true,
                agreementAccepted = true,
                explicitNavigationEntry = false,
            )
        )
    }

    @Test
    fun doesNotHoldSplashOnWarmStartOrExplicitEntryOrBeforeAgreement() {
        assertFalse(
            shouldHoldSplashUntilHomeReady(
                coldStart = false,
                agreementAccepted = true,
                explicitNavigationEntry = false,
            )
        )
        assertFalse(
            shouldHoldSplashUntilHomeReady(
                coldStart = true,
                agreementAccepted = false,
                explicitNavigationEntry = false,
            )
        )
        assertFalse(
            shouldHoldSplashUntilHomeReady(
                coldStart = true,
                agreementAccepted = true,
                explicitNavigationEntry = true,
            )
        )
    }

    @Test
    fun routesHoldToSystemSplashOrCustomWallpaperOverlay() {
        assertTrue(shouldHoldSystemSplashForHome(holdUntilHomeReady = true, customSplashWallpaperActive = false))
        assertFalse(shouldHoldCustomSplashOverlayForHome(holdUntilHomeReady = true, customSplashWallpaperActive = false))

        assertFalse(shouldHoldSystemSplashForHome(holdUntilHomeReady = true, customSplashWallpaperActive = true))
        assertTrue(shouldHoldCustomSplashOverlayForHome(holdUntilHomeReady = true, customSplashWallpaperActive = true))

        assertFalse(shouldHoldSystemSplashForHome(holdUntilHomeReady = false, customSplashWallpaperActive = false))
        assertFalse(shouldHoldCustomSplashOverlayForHome(holdUntilHomeReady = false, customSplashWallpaperActive = true))
    }

    @Test
    fun keepsSystemSplashUntilHomeReadyOrReleased() {
        assertTrue(
            shouldKeepSystemSplashOnScreen(
                holdUntilHomeReady = true,
                homeContentReady = false,
                holdReleased = false,
            )
        )
        assertFalse(
            shouldKeepSystemSplashOnScreen(
                holdUntilHomeReady = true,
                homeContentReady = true,
                holdReleased = false,
            )
        )
        assertFalse(
            shouldKeepSystemSplashOnScreen(
                holdUntilHomeReady = true,
                homeContentReady = false,
                holdReleased = true,
            )
        )
        // 未启用等待时沿用原有首帧即退出的行为。
        assertFalse(
            shouldKeepSystemSplashOnScreen(
                holdUntilHomeReady = false,
                homeContentReady = false,
                holdReleased = false,
            )
        )
    }

    @Test
    fun customOverlayWaitsForSystemSplashExitThenHomeReady() {
        // 系统开屏尚未开始退出：壁纸层不能提前淡出。
        assertTrue(
            shouldKeepCustomSplashOverlayVisible(
                splashExitStarted = false,
                holdUntilHomeReady = true,
                homeContentReady = true,
                holdReleased = false,
            )
        )
        // 系统开屏已退出、首页未就绪：壁纸层继续显示。
        assertTrue(
            shouldKeepCustomSplashOverlayVisible(
                splashExitStarted = true,
                holdUntilHomeReady = true,
                homeContentReady = false,
                holdReleased = false,
            )
        )
        // 首页就绪或超时/退后台放行后淡出。
        assertFalse(
            shouldKeepCustomSplashOverlayVisible(
                splashExitStarted = true,
                holdUntilHomeReady = true,
                homeContentReady = true,
                holdReleased = false,
            )
        )
        assertFalse(
            shouldKeepCustomSplashOverlayVisible(
                splashExitStarted = true,
                holdUntilHomeReady = true,
                homeContentReady = false,
                holdReleased = true,
            )
        )
        // 未启用等待时沿用原有行为：系统开屏一开始退出就淡出。
        assertFalse(
            shouldKeepCustomSplashOverlayVisible(
                splashExitStarted = true,
                holdUntilHomeReady = false,
                homeContentReady = false,
                holdReleased = false,
            )
        )
    }

    @Test
    fun homeReadyTimeoutIsBoundedAndLongEnoughForSlowNetworks() {
        assertEquals(6_000L, splashHomeReadyTimeoutMs())
        assertTrue(splashHomeReadyTimeoutMs() in 3_000L..10_000L)
    }

    @Test
    fun brandSplashExitsOnceHomeLayoutAndFirstCardAreReady() {
        // 首页布局尚未就绪：即使首卡标记已置位也继续等。
        assertFalse(
            shouldExitBrandSplashForHome(
                homeContentReady = false,
                homeFirstCardDrawn = true,
                holdReleased = false,
            )
        )
        // 布局就绪但首张真实卡片尚未绘制：继续等，避免列表首次渲染与退场动画重叠掉帧。
        assertFalse(
            shouldExitBrandSplashForHome(
                homeContentReady = true,
                homeFirstCardDrawn = false,
                holdReleased = false,
            )
        )
        // 布局就绪且首张卡片已绘制即退场，不再等首刷彻底落稳（避免后台补拉拖长开屏）。
        assertTrue(
            shouldExitBrandSplashForHome(
                homeContentReady = true,
                homeFirstCardDrawn = true,
                holdReleased = false,
            )
        )
        // 超时/退后台兜底放行时不再等待。
        assertTrue(
            shouldExitBrandSplashForHome(
                homeContentReady = false,
                homeFirstCardDrawn = false,
                holdReleased = true,
            )
        )
    }

    @Test
    fun homeSettleWindowAndTimeoutAreBounded() {
        assertEquals(120L, splashHomeSettleStableMs())
        assertEquals(500L, splashHomeSettleTimeoutMs())
        assertTrue(splashHomeSettleStableMs() in 100L..500L)
        assertTrue(splashHomeSettleTimeoutMs() in 300L..1_200L)
    }

    @Test
    fun startupCacheHoldOnlyAppliesToPlainColdStartHomeEntry() {
        assertTrue(
            shouldHoldSplashForStartupCache(
                coldStart = true,
                agreementAccepted = true,
                explicitNavigationEntry = false,
                launchFromHomeEntry = true,
                portraitFeedPreferred = false,
            )
        )
        assertFalse(
            shouldHoldSplashForStartupCache(
                coldStart = true,
                agreementAccepted = true,
                explicitNavigationEntry = false,
                launchFromHomeEntry = true,
                portraitFeedPreferred = true,
            )
        )
        assertFalse(
            shouldHoldSplashForStartupCache(
                coldStart = true,
                agreementAccepted = true,
                explicitNavigationEntry = true,
                launchFromHomeEntry = true,
                portraitFeedPreferred = false,
            )
        )
        assertFalse(
            shouldHoldSplashForStartupCache(
                coldStart = false,
                agreementAccepted = true,
                explicitNavigationEntry = false,
                launchFromHomeEntry = true,
                portraitFeedPreferred = false,
            )
        )
    }

    @Test
    fun startupCacheSplashReleasesWhenSettledWithoutResultOrConsumed() {
        // 预加载未完成：继续保留开屏，避免先露出骨架屏。
        assertTrue(
            shouldKeepSplashForStartupCache(
                holdForStartupCache = true,
                startupCacheSettled = false,
                startupCacheHasResult = false,
                startupCacheConsumed = false,
                holdReleased = false,
            )
        )
        // 已结束且没有可用缓存：立即放行，交给首页正常加载流程。
        assertFalse(
            shouldKeepSplashForStartupCache(
                holdForStartupCache = true,
                startupCacheSettled = true,
                startupCacheHasResult = false,
                startupCacheConsumed = false,
                holdReleased = false,
            )
        )
        // 有缓存但 HomeViewModel 还没铺到首帧：继续保留。
        assertTrue(
            shouldKeepSplashForStartupCache(
                holdForStartupCache = true,
                startupCacheSettled = true,
                startupCacheHasResult = true,
                startupCacheConsumed = false,
                holdReleased = false,
            )
        )
        // 缓存已铺上或超时/退后台放行：退出开屏。
        assertFalse(
            shouldKeepSplashForStartupCache(
                holdForStartupCache = true,
                startupCacheSettled = true,
                startupCacheHasResult = true,
                startupCacheConsumed = true,
                holdReleased = false,
            )
        )
        assertFalse(
            shouldKeepSplashForStartupCache(
                holdForStartupCache = true,
                startupCacheSettled = false,
                startupCacheHasResult = false,
                startupCacheConsumed = false,
                holdReleased = true,
            )
        )
        // 未启用该保持逻辑时不影响原有行为。
        assertFalse(
            shouldKeepSplashForStartupCache(
                holdForStartupCache = false,
                startupCacheSettled = false,
                startupCacheHasResult = false,
                startupCacheConsumed = false,
                holdReleased = false,
            )
        )
        assertTrue(STARTUP_CACHE_SPLASH_HOLD_TIMEOUT_MS in 200L..600L)
    }
}
