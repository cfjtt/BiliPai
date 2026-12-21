package com.android.purebilibili.feature.video.screen

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoDetailEntryPlaceholderPolicyTest {

    @Test
    fun autoPlayInlineEntryUsesBlackLoadingPlaceholderInsteadOfCardCover() {
        assertTrue(
            shouldUseBlackLoadingEntryPlaceholder(
                autoPlayOnOpen = true,
                keepCoverForManualStart = false,
                forceCoverDuringReturnAnimation = false,
                isFullscreen = false,
                isPortraitFullscreen = false,
                isInPipMode = false,
            )
        )
    }

    @Test
    fun manualStartAndReturnAnimationKeepExistingCoverHandoff() {
        assertFalse(
            shouldUseBlackLoadingEntryPlaceholder(
                autoPlayOnOpen = true,
                keepCoverForManualStart = true,
                forceCoverDuringReturnAnimation = false,
                isFullscreen = false,
                isPortraitFullscreen = false,
                isInPipMode = false,
            )
        )
        assertFalse(
            shouldUseBlackLoadingEntryPlaceholder(
                autoPlayOnOpen = true,
                keepCoverForManualStart = false,
                forceCoverDuringReturnAnimation = true,
                isFullscreen = false,
                isPortraitFullscreen = false,
                isInPipMode = false,
            )
        )
        assertFalse(
            shouldUseBlackLoadingEntryPlaceholder(
                autoPlayOnOpen = false,
                keepCoverForManualStart = false,
                forceCoverDuringReturnAnimation = false,
                isFullscreen = false,
                isPortraitFullscreen = false,
                isInPipMode = false,
            )
        )
    }

    @Test
    fun fullscreenPortraitFullscreenAndPipKeepExistingBehavior() {
        assertFalse(
            shouldUseBlackLoadingEntryPlaceholder(
                autoPlayOnOpen = true,
                keepCoverForManualStart = false,
                forceCoverDuringReturnAnimation = false,
                isFullscreen = true,
                isPortraitFullscreen = false,
                isInPipMode = false,
            )
        )
        assertFalse(
            shouldUseBlackLoadingEntryPlaceholder(
                autoPlayOnOpen = true,
                keepCoverForManualStart = false,
                forceCoverDuringReturnAnimation = false,
                isFullscreen = false,
                isPortraitFullscreen = true,
                isInPipMode = false,
            )
        )
        assertFalse(
            shouldUseBlackLoadingEntryPlaceholder(
                autoPlayOnOpen = true,
                keepCoverForManualStart = false,
                forceCoverDuringReturnAnimation = false,
                isFullscreen = false,
                isPortraitFullscreen = false,
                isInPipMode = true,
            )
        )
    }
}
