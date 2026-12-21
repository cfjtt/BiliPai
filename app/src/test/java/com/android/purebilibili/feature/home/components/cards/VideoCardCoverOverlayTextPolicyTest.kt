package com.android.purebilibili.feature.home.components.cards

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoCardCoverOverlayTextPolicyTest {

    @Test
    fun coverOverlayTextShadowIsStrongEnoughWithoutScrim() {
        val shadow = resolveVideoCardCoverOverlayTextShadow()
        assertTrue(shadow.blurRadius in 4.5f..7f)
        assertTrue(shadow.color.alpha in 0.75f..0.95f)
        assertTrue(shadow.offset.y > 0f)
    }

    @Test
    fun elegantVideoCardAppliesCoverOverlayTextShadow() {
        val source = File(
            "src/main/java/com/android/purebilibili/feature/home/components/cards/VideoCard.kt"
        ).readText()
        assertTrue(source.contains("resolveVideoCardCoverOverlayTextShadow()"))
        assertTrue(source.contains("style = coverOverlayTextStyle"))
    }

    @Test
    fun coverDurationTextUsesLayeredSoftShadow() {
        val source = File(
            "src/main/java/com/android/purebilibili/feature/home/components/cards/VideoCardCoverDurationText.kt"
        ).readText()
        assertTrue(source.contains("VideoCardCoverShadowText("))
        assertTrue(source.contains("feedContentTypography().coverBadge"))
        assertFalse(source.contains("Color.Black.copy"))
        assertFalse(source.contains("AppSurface("))
    }

    @Test
    fun homeCoverRemovesBottomScrimAndUsesLayeredShadowText() {
        val cardSource = File(
            "src/main/java/com/android/purebilibili/feature/home/components/cards/VideoCard.kt"
        ).readText()
        assertFalse(cardSource.contains("VideoCardCoverScrimBrush"))
        assertFalse(cardSource.contains("showCoverGradientMask"))
        assertTrue(cardSource.contains("VideoCardCoverShadowText("))

        val shadowTextSource = File(
            "src/main/java/com/android/purebilibili/feature/home/components/cards/VideoCardCoverShadowText.kt"
        ).readText()
        assertTrue(shadowTextSource.contains("fun VideoCardCoverShadowText("))
        assertTrue(shadowTextSource.contains("COVER_OVERLAY_HALO_ALPHA"))
        assertTrue(shadowTextSource.contains("COVER_OVERLAY_CORE_ALPHA"))

        val statLabelSource = File(
            "src/main/java/com/android/purebilibili/feature/home/components/cards/VideoCardCoverMetadataLayout.kt"
        ).readText()
        assertTrue(statLabelSource.contains("VideoCardCoverShadowText("))
        assertTrue(statLabelSource.contains("drawCircle("))
    }
}
