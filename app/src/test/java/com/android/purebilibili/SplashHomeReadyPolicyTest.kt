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
    fun brandSplashWaitsForHomeFeedToSettleBeforeExit() {
        // 首页布局完成但首屏数据还在刷新：继续停留在开屏，避免退场撞上卡片刷新。
        assertFalse(
            shouldExitBrandSplashForHome(
                homeContentReady = true,
                homeFeedSettled = false,
                homeFirstCardDrawn = true,
                holdReleased = false,
            )
        )
        assertFalse(
            shouldExitBrandSplashForHome(
                homeContentReady = false,
                homeFeedSettled = true,
                homeFirstCardDrawn = true,
                holdReleased = false,
            )
        )
        // 数据落稳但首张真实卡片尚未绘制：继续等，避免列表首次渲染与退场动画重叠掉帧。
        assertFalse(
            shouldExitBrandSplashForHome(
                homeContentReady = true,
                homeFeedSettled = true,
                homeFirstCardDrawn = false,
                holdReleased = false,
            )
        )
        // 布局就绪、首屏数据落稳且首张卡片已绘制后才退场。
        assertTrue(
            shouldExitBrandSplashForHome(
                homeContentReady = true,
                homeFeedSettled = true,
                homeFirstCardDrawn = true,
                holdReleased = false,
            )
        )
        // 超时/退后台兜底放行时不再等待。
        assertTrue(
            shouldExitBrandSplashForHome(
                homeContentReady = false,
                homeFeedSettled = false,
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
}
