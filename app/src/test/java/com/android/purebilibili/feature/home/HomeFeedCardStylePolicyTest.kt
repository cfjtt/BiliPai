package com.android.purebilibili.feature.home

import androidx.compose.ui.layout.ContentScale
import com.android.purebilibili.core.store.HomeCoverDisplayStrategy
import com.android.purebilibili.core.store.HomeFeedCardStyle
import com.android.purebilibili.core.store.SingleColumnCardStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeFeedCardStylePolicyTest {

    @Test
    fun currentStyle_usesSixteenByNineFullCover() {
        val layout = resolveHomeFeedCardLayout(HomeFeedCardStyle.CURRENT)

        assertEquals(ContentScale.Fit, resolveHomeFeedCoverContentScale(layout.coverAspectRatio))

        assertEquals(HOME_FEED_FULL_COVER_ASPECT_RATIO, layout.coverAspectRatio, 0.0001f)
        assertEquals(16f / 9f, resolveHomeFeedCoverAspectRatio(HomeFeedCardStyle.CURRENT), 0.0001f)
        assertEquals(2, layout.outerPaddingDp)
        assertEquals(4, layout.itemSpacingDp)
        assertEquals(6, layout.verticalItemSpacingDp)
        assertEquals(16, layout.storyCardHorizontalPaddingDp)
        assertEquals(false, layout.compactMetadata)
        assertEquals("16:9", HomeFeedCardStyle.CURRENT.label)
    }

    @Test
    fun officialStyle_showsFullFourByThreeCoverWithBlurredBackdrop() {
        val layout = resolveHomeFeedCardLayout(HomeFeedCardStyle.OFFICIAL)

        assertEquals(ContentScale.Fit, resolveHomeFeedCoverContentScale(layout.coverAspectRatio))
        assertTrue(resolveHomeFeedCoverUsesBlurredBackdrop(layout.coverAspectRatio))

        assertEquals(HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO, layout.coverAspectRatio, 0.0001f)
        assertEquals(4f / 3f, resolveHomeFeedCoverAspectRatio(HomeFeedCardStyle.OFFICIAL), 0.0001f)
        assertEquals(2, layout.outerPaddingDp)
        assertEquals(4, layout.itemSpacingDp)
        assertEquals(6, layout.verticalItemSpacingDp)
        assertEquals(0, layout.storyCardHorizontalPaddingDp)
        assertEquals(true, layout.compactMetadata)
        assertEquals("4:3", HomeFeedCardStyle.OFFICIAL.label)
    }

    @Test
    fun biliPaiStyle_usesSixteenByTenBetweenFullAndTall() {
        val layout = resolveHomeFeedCardLayout(HomeFeedCardStyle.BILIPAI)

        assertEquals(ContentScale.Crop, resolveHomeFeedCoverContentScale(layout.coverAspectRatio))

        assertEquals(HOME_FEED_BILIPAI_COVER_ASPECT_RATIO, layout.coverAspectRatio, 0.0001f)
        assertEquals(16f / 10f, resolveHomeFeedCoverAspectRatio(HomeFeedCardStyle.BILIPAI), 0.0001f)
        assertEquals(2, layout.outerPaddingDp)
        assertEquals(4, layout.itemSpacingDp)
        assertEquals(6, layout.verticalItemSpacingDp)
        assertEquals(8, layout.storyCardHorizontalPaddingDp)
        assertEquals(false, layout.compactMetadata)
        assertEquals("16:10", HomeFeedCardStyle.BILIPAI.label)
        assertTrue(HomeFeedCardStyle.BILIPAI.subtitle.contains("封面"))
        assertEquals(2, HomeFeedCardStyle.BILIPAI.value)
        assertEquals(HomeFeedCardStyle.BILIPAI, HomeFeedCardStyle.fromValue(2))
    }

    @Test
    fun selectedCoverRatio_isPreservedAcrossColumnsAndWindowSizes() {
        val cases = listOf(
            HomeFeedCardStyle.CURRENT to 16f / 9f,
            HomeFeedCardStyle.OFFICIAL to 4f / 3f,
            HomeFeedCardStyle.BILIPAI to 16f / 10f,
        )
        cases.forEach { (style, ratio) ->
            com.android.purebilibili.core.util.WindowWidthSizeClass.entries.forEach { width ->
                (1..6).forEach { columns ->
                    assertEquals(
                        ratio,
                        resolveHomeFeedCardLayout(style, columns, width).coverAspectRatio,
                        0.0001f,
                        "Selected $style must survive $columns columns on $width",
                    )
                }
            }
        }
    }

    @Test
    fun multipleColumns_keepSelectedCardStyleRatio() {
        assertEquals(
            HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO,
            resolveHomeFeedCoverAspectRatio(
                style = HomeFeedCardStyle.OFFICIAL,
                gridColumns = 2,
            ),
            0.0001f,
        )
        assertEquals(
            HOME_FEED_BILIPAI_COVER_ASPECT_RATIO,
            resolveHomeFeedCoverAspectRatio(
                style = HomeFeedCardStyle.BILIPAI,
                gridColumns = 3,
            ),
            0.0001f,
        )
    }

    @Test
    fun defaultStyle_alignsWithBiliPaiAndLeadsDisplayOrder() {
        assertEquals(HomeFeedCardStyle.BILIPAI, HomeFeedCardStyle.DEFAULT)
        assertEquals(16f / 10f, resolveHomeFeedCoverAspectRatio(HomeFeedCardStyle.DEFAULT), 0.0001f)
        assertEquals(HomeFeedCardStyle.BILIPAI, HomeFeedCardStyle.fromValue(99))
        assertEquals(
            listOf(
                HomeFeedCardStyle.BILIPAI,
                HomeFeedCardStyle.CURRENT,
                HomeFeedCardStyle.OFFICIAL,
            ),
            HomeFeedCardStyle.displayOrder,
        )
    }

    @Test
    fun onlyFourByThreeUsesFitBackdrop() {
        assertTrue(resolveHomeFeedCoverUsesBlurredBackdrop(HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO))
        assertFalse(resolveHomeFeedCoverUsesBlurredBackdrop(HOME_FEED_BILIPAI_COVER_ASPECT_RATIO))
        assertFalse(resolveHomeFeedCoverUsesBlurredBackdrop(HOME_FEED_FULL_COVER_ASPECT_RATIO))
    }

    @Test
    fun officialFourByThree_prefersPic43AndFallsBackToStandardPic() {
        val with43 = com.android.purebilibili.data.model.response.VideoItem(
            bvid = "BV1test43",
            pic = "https://i0.hdslb.com/bfs/archive/wide.jpg",
            pic43 = "https://i0.hdslb.com/bfs/aistory/official_43.jpg",
        )
        val without43 = com.android.purebilibili.data.model.response.VideoItem(
            bvid = "BV1testWide",
            pic = "https://i0.hdslb.com/bfs/archive/wide_only.jpg",
            pic43 = "",
        )
        val spec43 = resolveHomeCoverRequestSpec(180f, 2f, false, HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO)
        val spec1610 = resolveHomeCoverRequestSpec(180f, 2f, false, HOME_FEED_BILIPAI_COVER_ASPECT_RATIO)

        assertTrue(spec43.preferOfficial43)
        assertFalse(spec1610.preferOfficial43)
        assertTrue(resolveHomeCoverImageSource(with43, false, spec43).url.contains("official_43.jpg"))
        assertTrue(resolveHomeCoverImageSource(with43, false, spec1610).url.contains("wide.jpg"))
        assertTrue(resolveHomeCoverImageSource(without43, false, spec43).url.contains("wide_only.jpg"))
    }

    @Test
    fun coverDisplayStrategies_overrideScaleBackdropAndRequestCrop() {
        val ratio = HOME_FEED_BILIPAI_COVER_ASPECT_RATIO

        assertEquals(ContentScale.Crop, resolveHomeFeedCoverContentScale(ratio, HomeCoverDisplayStrategy.FILL))
        assertEquals(HomeCoverBackdrop.NONE, resolveHomeCoverBackdrop(ratio, HomeCoverDisplayStrategy.FILL))

        listOf(HomeCoverDisplayStrategy.FIT, HomeCoverDisplayStrategy.BLUR, HomeCoverDisplayStrategy.LETTERBOX).forEach { strategy ->
            assertEquals(ContentScale.Fit, resolveHomeFeedCoverContentScale(ratio, strategy))
        }
        assertEquals(HomeCoverBackdrop.NONE, resolveHomeCoverBackdrop(ratio, HomeCoverDisplayStrategy.FIT))
        assertEquals(HomeCoverBackdrop.BLUR, resolveHomeCoverBackdrop(ratio, HomeCoverDisplayStrategy.BLUR))
        assertEquals(HomeCoverBackdrop.THEME_COLOR, resolveHomeCoverBackdrop(ratio, HomeCoverDisplayStrategy.LETTERBOX))
        assertTrue(resolveHomeFeedCoverUsesBlurredBackdrop(ratio, HomeCoverDisplayStrategy.BLUR))
        assertFalse(resolveHomeFeedCoverUsesBlurredBackdrop(ratio, HomeCoverDisplayStrategy.FIT))

        val fillSpec = resolveHomeCoverRequestSpec(180f, 2f, false, ratio, HomeCoverDisplayStrategy.FILL)
        assertTrue(fillSpec.crop)
        assertTrue(fillSpec.resolveUrl("https://i0.hdslb.com/bfs/archive/cover.jpg").endsWith("_1c.webp"))
        listOf(HomeCoverDisplayStrategy.FIT, HomeCoverDisplayStrategy.BLUR, HomeCoverDisplayStrategy.LETTERBOX).forEach { strategy ->
            val spec = resolveHomeCoverRequestSpec(180f, 2f, false, ratio, strategy)
            assertFalse(spec.crop)
            assertFalse(spec.resolveUrl("https://i0.hdslb.com/bfs/archive/cover.jpg").endsWith("_1c.webp"))
        }
        // 4:3 在任意策略下仍优先官方 4:3 资产，仅裁切参数跟随策略。
        val officialFill = resolveHomeCoverRequestSpec(
            180f, 2f, false, HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO, HomeCoverDisplayStrategy.FILL,
        )
        assertTrue(officialFill.preferOfficial43)
        assertTrue(officialFill.crop)
        val officialAuto = resolveHomeCoverRequestSpec(
            180f, 2f, false, HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO, HomeCoverDisplayStrategy.AUTO,
        )
        assertTrue(officialAuto.preferOfficial43)
        assertFalse(officialAuto.crop)
    }

    @Test
    fun coverDisplayStrategy_defaultsToAutoAndFallsBackSafely() {
        assertEquals(HomeCoverDisplayStrategy.AUTO, HomeCoverDisplayStrategy.DEFAULT)
        assertEquals(HomeCoverDisplayStrategy.AUTO, HomeCoverDisplayStrategy.fromValue(99))
        assertEquals(
            listOf(
                HomeCoverDisplayStrategy.AUTO,
                HomeCoverDisplayStrategy.FILL,
                HomeCoverDisplayStrategy.FIT,
                HomeCoverDisplayStrategy.BLUR,
                HomeCoverDisplayStrategy.LETTERBOX,
            ),
            HomeCoverDisplayStrategy.displayOrder,
        )
        HomeCoverDisplayStrategy.entries.forEach { strategy ->
            assertTrue(strategy.label.isNotBlank())
            assertTrue(strategy.subtitle.isNotBlank())
        }
    }

    @Test
    fun singleColumnUsesHorizontalCardsUntilLargeCoverIsSelected() {
        assertTrue(useHorizontalSingleColumnCard(1, SingleColumnCardStyle.HORIZONTAL))
        assertFalse(useHorizontalSingleColumnCard(1, SingleColumnCardStyle.LARGE_COVER))
        assertFalse(useHorizontalSingleColumnCard(2, SingleColumnCardStyle.LARGE_COVER))
        assertEquals(SingleColumnCardStyle.HORIZONTAL, SingleColumnCardStyle.fromValue(9))
    }
}
