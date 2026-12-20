package com.android.purebilibili.feature.list

import com.android.purebilibili.core.store.HomeCoverDisplayStrategy
import com.android.purebilibili.data.model.response.HistoryBusiness
import com.android.purebilibili.data.model.response.HistoryItem
import com.android.purebilibili.data.model.response.VideoItem
import com.android.purebilibili.feature.home.HomeCoverBackdrop
import com.android.purebilibili.feature.home.resolveHomeCoverBackdrop
import com.android.purebilibili.feature.home.resolveHomeFeedCoverContentScale
import androidx.compose.ui.layout.ContentScale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HistoryPersonalCardPolicyTest {

    @Test
    fun coverRequest_isFixedToSixteenByTenAndCropsLikeRelatedList() {
        assertEquals(16f / 10f, HISTORY_CARD_COVER_ASPECT_RATIO, 0.0001f)
        assertTrue(HISTORY_CARD_COVER_MAX_WIDTH_DP == 140f)

        val spec = resolveHistoryCardCoverRequestSpec(
            screenWidthDp = 360,
            density = 3f,
            strategy = HomeCoverDisplayStrategy.AUTO,
        )

        assertTrue(spec.crop)
        assertFalse(spec.preferOfficial43)
        // 360dp * 0.42 = 151.2dp -> 453.6px -> 480px bucket; 16:10 height = 300px.
        assertEquals(480, spec.widthPx)
        assertEquals(300, spec.heightPx)
        assertEquals("fill_480x300", spec.cacheKeySuffix)
        assertEquals(
            "https://i0.hdslb.com/bfs/archive/cover.jpg@480w_300h_1c.webp",
            spec.resolveUrl("https://i0.hdslb.com/bfs/archive/cover.jpg"),
        )
    }

    @Test
    fun coverRequest_followsDisplayStrategyLikeRelatedList() {
        val fill = resolveHistoryCardCoverRequestSpec(360, 3f, HomeCoverDisplayStrategy.FILL)
        val fit = resolveHistoryCardCoverRequestSpec(360, 3f, HomeCoverDisplayStrategy.FIT)
        val blur = resolveHistoryCardCoverRequestSpec(360, 3f, HomeCoverDisplayStrategy.BLUR)

        assertTrue(fill.crop)
        assertFalse(fit.crop)
        assertFalse(blur.crop)
        assertTrue(
            resolveHomeFeedCoverContentScale(
                HISTORY_CARD_COVER_ASPECT_RATIO,
                HomeCoverDisplayStrategy.AUTO,
            ) == ContentScale.Crop,
        )
        assertTrue(
            resolveHomeCoverBackdrop(
                HISTORY_CARD_COVER_ASPECT_RATIO,
                HomeCoverDisplayStrategy.AUTO,
            ) == HomeCoverBackdrop.NONE,
        )
        assertTrue(
            resolveHomeCoverBackdrop(
                HISTORY_CARD_COVER_ASPECT_RATIO,
                HomeCoverDisplayStrategy.BLUR,
            ) == HomeCoverBackdrop.BLUR,
        )
    }

    @Test
    fun progressLabel_distinguishesCompletedCurrentAndDurationOnly() {
        assertEquals("已看完", resolveHistoryProgressLabel(-1, 120))
        assertEquals("00:30/02:00", resolveHistoryProgressLabel(30, 120))
        assertEquals("02:00", resolveHistoryProgressLabel(0, 120))
    }

    @Test
    fun kindLabel_matchesHistoryBusiness() {
        assertEquals("视频", resolveHistoryKindLabel(HistoryBusiness.ARCHIVE))
        assertEquals("番剧", resolveHistoryKindLabel(HistoryBusiness.PGC))
        assertEquals("直播", resolveHistoryKindLabel(HistoryBusiness.LIVE))
        assertEquals("专栏", resolveHistoryKindLabel(HistoryBusiness.ARTICLE))
    }

    @Test
    fun playbackStats_followTheHomeCoverPlacementWhenEnabled() {
        assertEquals(
            PersonalCardPlaybackStatPlacement.HIDDEN,
            resolvePersonalCardPlaybackStatPlacement(enabled = false, compactOnCover = true),
        )
        assertEquals(
            PersonalCardPlaybackStatPlacement.INFO,
            resolvePersonalCardPlaybackStatPlacement(enabled = true, compactOnCover = false),
        )
        assertEquals(
            PersonalCardPlaybackStatPlacement.COVER,
            resolvePersonalCardPlaybackStatPlacement(enabled = true, compactOnCover = true),
        )
    }

    @Test
    fun watchLater_isOnlyAvailableForArchiveWithAid() {
        assertTrue(canAddHistoryToWatchLater(HistoryItem(VideoItem(id = 42), HistoryBusiness.ARCHIVE)))
        assertFalse(canAddHistoryToWatchLater(HistoryItem(VideoItem(id = 42), HistoryBusiness.PGC)))
        assertFalse(canAddHistoryToWatchLater(HistoryItem(VideoItem(id = 0), HistoryBusiness.ARCHIVE)))
    }
}
