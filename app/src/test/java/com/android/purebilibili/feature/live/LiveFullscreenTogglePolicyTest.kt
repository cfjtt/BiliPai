package com.android.purebilibili.feature.live

import android.content.res.Configuration
import android.view.Surface
import com.android.purebilibili.core.store.AppOrientationPolicy
import com.android.purebilibili.core.util.AppDisplayContextInput
import com.android.purebilibili.core.util.resolveAppDisplayContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LiveFullscreenTogglePolicyTest {
    private val phoneDisplay = resolveAppDisplayContext(
        AppDisplayContextInput(
            currentWindowWidthDp = 390,
            currentWindowHeightDp = 844,
            maximumWindowWidthDp = 390,
            maximumWindowHeightDp = 844,
            configurationOrientation = Configuration.ORIENTATION_PORTRAIT,
            displayRotation = Surface.ROTATION_0,
            smallestScreenWidthDp = 390,
        ),
    )

    @Test
    fun `portrait frame goes straight to portrait fullscreen even when room metadata is unconfirmed`() {
        // 房间元数据把方向预判成横屏（或尚未确认），但播放器已解析出竖屏画面。
        val decision = resolveLiveFullscreenToggleDecision(
            targetFullscreen = true,
            isPortraitLive = false,
            videoWidth = 720,
            videoHeight = 1280,
            pixelWidthHeightRatio = 1f,
            fallbackIsPortrait = false,
            displayContext = phoneDisplay,
            isInMultiWindowMode = false,
            appOrientationPolicy = AppOrientationPolicy.AUTO,
        )
        assertEquals(LiveRequestedOrientationMode.SensorPortrait, decision.orientationMode)
        assertFalse(decision.retainLandscapeFullscreen)
        assertTrue(
            shouldPresentLiveFullscreen(
                fullscreenRequested = true,
                isLandscape = false,
                orientationMode = decision.orientationMode,
            )
        )
        assertEquals(
            LiveRoomLayoutMode.PortraitVerticalOverlay,
            resolveLiveRoomLayoutMode(
                isLandscape = false,
                isTablet = false,
                isFullscreen = true,
                isPortraitLive = shouldPresentLiveAsPortrait(
                    isPortraitStream = true,
                    fullscreenRequested = true,
                    retainLandscapeFullscreen = decision.retainLandscapeFullscreen,
                ),
            ),
        )
    }

    @Test
    fun `landscape fullscreen latches before room orientation is confirmed`() {
        // 尚未拿到画面尺寸时按房间元数据请求横屏；即使后续画面回调迟到为竖屏，
        // 已提交的横屏全屏也保持锁存，不会先横屏再立即弹回竖屏。
        val decision = resolveLiveFullscreenToggleDecision(
            targetFullscreen = true,
            isPortraitLive = false,
            videoWidth = 0,
            videoHeight = 0,
            pixelWidthHeightRatio = 1f,
            fallbackIsPortrait = false,
            displayContext = phoneDisplay,
            isInMultiWindowMode = false,
            appOrientationPolicy = AppOrientationPolicy.AUTO,
        )
        assertEquals(LiveRequestedOrientationMode.SensorLandscape, decision.orientationMode)
        assertTrue(decision.retainLandscapeFullscreen)
        val portraitLate = shouldPresentLiveAsPortrait(
            isPortraitStream = true,
            fullscreenRequested = true,
            retainLandscapeFullscreen = decision.retainLandscapeFullscreen,
        )
        assertFalse(portraitLate)
        assertEquals(
            LiveRequestedOrientationMode.SensorLandscape,
            resolveLiveRequestedOrientationMode(
                displayContext = phoneDisplay,
                isFullscreen = true,
                isPortraitLive = portraitLate,
            ),
        )
    }

    @Test
    fun `exiting fullscreen clears landscape latch and restores portrait stream`() {
        val decision = resolveLiveFullscreenToggleDecision(
            targetFullscreen = false,
            isPortraitLive = false,
            videoWidth = 1080,
            videoHeight = 1920,
            pixelWidthHeightRatio = 1f,
            fallbackIsPortrait = true,
            displayContext = phoneDisplay,
            isInMultiWindowMode = false,
            appOrientationPolicy = AppOrientationPolicy.AUTO,
        )
        assertEquals(LiveRequestedOrientationMode.Portrait, decision.orientationMode)
        assertFalse(decision.retainLandscapeFullscreen)
    }

    @Test
    fun `landscape frame keeps landscape fullscreen request`() {
        val decision = resolveLiveFullscreenToggleDecision(
            targetFullscreen = true,
            isPortraitLive = false,
            videoWidth = 1920,
            videoHeight = 1080,
            pixelWidthHeightRatio = 1f,
            fallbackIsPortrait = true,
            displayContext = phoneDisplay,
            isInMultiWindowMode = false,
            appOrientationPolicy = AppOrientationPolicy.AUTO,
        )
        assertEquals(LiveRequestedOrientationMode.SensorLandscape, decision.orientationMode)
        assertTrue(decision.retainLandscapeFullscreen)
    }
}
