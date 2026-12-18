package com.android.purebilibili

import android.content.Intent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupSplashPolicyTest {

    @Test
    fun alwaysReadsCustomSplashPreferences() {
        assertTrue(shouldReadCustomSplashPreferences())
    }

    @Test
    fun doesNotStartLocalProxyDuringColdStartByDefault() {
        assertFalse(shouldStartLocalProxyOnAppLaunch())
    }

    @Test
    fun splashWallpaperAlignmentBias_prefersTabletBiasOnTabletLayout() {
        assertEquals(
            0.55f,
            resolveSplashWallpaperAlignmentBias(
                isTabletLayout = true,
                mobileBias = -0.2f,
                tabletBias = 0.55f
            ),
            0.001f
        )
        assertEquals(
            -0.2f,
            resolveSplashWallpaperAlignmentBias(
                isTabletLayout = false,
                mobileBias = -0.2f,
                tabletBias = 0.55f
            ),
            0.001f
        )
    }

    @Test
    fun customSplashOverlayRenderPolicy_keepsOverlayDuringFadeTail() {
        assertTrue(customSplashShouldRender(showSplash = true, overlayAlpha = 1f))
        assertTrue(customSplashShouldRender(showSplash = false, overlayAlpha = 0.12f))
        assertFalse(customSplashShouldRender(showSplash = false, overlayAlpha = 0.01f))
    }

    @Test
    fun resolveSplashWallpaperUriForLaunch_usesVisiblePoolWhenRandomEnabled() {
        val resolved = resolveSplashWallpaperUriForLaunch(
            randomEnabled = true,
            fixedSplashUri = "content://fixed",
            poolUris = listOf("content://a", "content://b", "content://c"),
            launchSeed = 4L
        )
        assertEquals("content://b", resolved)
    }

    @Test
    fun resolveSplashWallpaperUriForLaunch_fallsBackToFixedWhenPoolUnavailable() {
        assertEquals(
            "content://fixed",
            resolveSplashWallpaperUriForLaunch(
                randomEnabled = true,
                fixedSplashUri = "content://fixed",
                poolUris = emptyList(),
                launchSeed = 9L
            )
        )
        assertEquals(
            "content://fixed",
            resolveSplashWallpaperUriForLaunch(
                randomEnabled = false,
                fixedSplashUri = "content://fixed",
                poolUris = listOf("content://a", "content://b"),
                launchSeed = 9L
            )
        )
    }

    @Test
    fun enablesSplashFlyoutOnlyAfterPrivacyAgreementOnSupportedAndroidWithAnimationEnabled() {
        assertFalse(
            shouldEnableSplashFlyoutAnimation(
                sdkInt = 31,
                agreementAccepted = false,
                splashIconAnimationEnabled = true
            )
        )
        assertFalse(
            shouldEnableSplashFlyoutAnimation(
                sdkInt = 30,
                agreementAccepted = true,
                splashIconAnimationEnabled = true
            )
        )
        assertFalse(
            shouldEnableSplashFlyoutAnimation(
                sdkInt = 31,
                agreementAccepted = true,
                splashIconAnimationEnabled = false
            )
        )
        assertTrue(
            shouldEnableSplashFlyoutAnimation(
                sdkInt = 31,
                agreementAccepted = true,
                splashIconAnimationEnabled = true
            )
        )
    }

    @Test
    fun launcherAndExternalTargetsHaveDifferentStartupPriority() {
        assertFalse(isExplicitNavigationEntry(Intent.ACTION_MAIN, false, false, false))
        assertTrue(isExplicitNavigationEntry(Intent.ACTION_MAIN, false, false, true))
        assertTrue(isExplicitNavigationEntry(Intent.ACTION_SEARCH, false, false, false))
        assertTrue(isExplicitNavigationEntry(Intent.ACTION_VIEW, true, false, false))
        assertTrue(isExplicitNavigationEntry(Intent.ACTION_SEND, false, true, false))
        assertFalse(isExplicitNavigationEntry(Intent.ACTION_VIEW, false, false, false))
        assertFalse(isExplicitNavigationEntry(Intent.ACTION_SEND, false, false, false))
    }

    @Test
    fun coldStartSplash_runsOnlyWithoutSavedInstanceState() {
        assertTrue(shouldRunColdStartSplash(savedInstanceStatePresent = false))
        assertFalse(shouldRunColdStartSplash(savedInstanceStatePresent = true))
    }

    @Test
    fun startupSplashWaitsForHomeOnlyOnNormalColdLauncherEntry() {
        assertTrue(
            shouldWaitForHomeFirstCardBeforeSplashExit(
                coldStartSplash = true,
                userAgreementAccepted = true,
                explicitNavigation = false,
                isMainLaunch = true,
                launchToPortraitFeed = false,
            )
        )
        assertTrue(
            shouldWaitForHomeFirstCardBeforeSplashExit(
                coldStartSplash = true,
                userAgreementAccepted = true,
                explicitNavigation = false,
                isMainLaunch = true,
                launchToPortraitFeed = null,
            )
        )
        assertFalse(
            shouldWaitForHomeFirstCardBeforeSplashExit(
                coldStartSplash = false,
                userAgreementAccepted = true,
                explicitNavigation = false,
                isMainLaunch = true,
                launchToPortraitFeed = false,
            )
        )
        assertFalse(
            shouldWaitForHomeFirstCardBeforeSplashExit(
                coldStartSplash = true,
                userAgreementAccepted = false,
                explicitNavigation = false,
                isMainLaunch = true,
                launchToPortraitFeed = false,
            )
        )
        assertFalse(
            shouldWaitForHomeFirstCardBeforeSplashExit(
                coldStartSplash = true,
                userAgreementAccepted = true,
                explicitNavigation = true,
                isMainLaunch = true,
                launchToPortraitFeed = false,
            )
        )
        assertFalse(
            shouldWaitForHomeFirstCardBeforeSplashExit(
                coldStartSplash = true,
                userAgreementAccepted = true,
                explicitNavigation = false,
                isMainLaunch = false,
                launchToPortraitFeed = false,
            )
        )
        assertFalse(
            shouldWaitForHomeFirstCardBeforeSplashExit(
                coldStartSplash = true,
                userAgreementAccepted = true,
                explicitNavigation = false,
                isMainLaunch = true,
                launchToPortraitFeed = true,
            )
        )
    }

    @Test
    fun startupSplashStaysUntilFirstHomeCardDrawsOrFallbackTimesOut() {
        assertTrue(
            shouldKeepSplashOnScreenUntilHomeFirstCardDrawn(
                shouldWaitForHome = true,
                homeFirstCardDrawn = false,
                fallbackTimedOut = false,
            )
        )
        assertFalse(
            shouldKeepSplashOnScreenUntilHomeFirstCardDrawn(
                shouldWaitForHome = true,
                homeFirstCardDrawn = true,
                fallbackTimedOut = false,
            )
        )
        assertFalse(
            shouldKeepSplashOnScreenUntilHomeFirstCardDrawn(
                shouldWaitForHome = true,
                homeFirstCardDrawn = false,
                fallbackTimedOut = true,
            )
        )
        assertFalse(
            shouldKeepSplashOnScreenUntilHomeFirstCardDrawn(
                shouldWaitForHome = false,
                homeFirstCardDrawn = false,
                fallbackTimedOut = false,
            )
        )
    }
}
