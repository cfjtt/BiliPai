package com.android.purebilibili.feature.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStartupFeedCachePolicyTest {

    @Test
    fun servesCacheOnlyForEmptyInitialRecommendLoad() {
        assertTrue(
            shouldServeStartupRecommendCache(
                category = HomeCategory.RECOMMEND,
                isLoadMore = false,
                isManualRefresh = false,
                currentVideosEmpty = true,
            )
        )
    }

    @Test
    fun startupRefreshHintShowsOnlyOnActiveRecommendPage() {
        assertTrue(
            shouldShowStartupRefreshHint(
                hintPending = true,
                category = HomeCategory.RECOMMEND,
                pageActive = true,
            )
        )
        assertFalse(
            shouldShowStartupRefreshHint(
                hintPending = false,
                category = HomeCategory.RECOMMEND,
                pageActive = true,
            )
        )
        assertFalse(
            shouldShowStartupRefreshHint(
                hintPending = true,
                category = HomeCategory.POPULAR,
                pageActive = true,
            )
        )
        assertFalse(
            shouldShowStartupRefreshHint(
                hintPending = true,
                category = HomeCategory.RECOMMEND,
                pageActive = false,
            )
        )
    }

    @Test
    fun skipsCacheForOtherCategoriesPaginationManualRefreshOrExistingContent() {
        assertFalse(
            shouldServeStartupRecommendCache(
                category = HomeCategory.POPULAR,
                isLoadMore = false,
                isManualRefresh = false,
                currentVideosEmpty = true,
            )
        )
        assertFalse(
            shouldServeStartupRecommendCache(
                category = HomeCategory.RECOMMEND,
                isLoadMore = true,
                isManualRefresh = false,
                currentVideosEmpty = true,
            )
        )
        assertFalse(
            shouldServeStartupRecommendCache(
                category = HomeCategory.RECOMMEND,
                isLoadMore = false,
                isManualRefresh = true,
                currentVideosEmpty = true,
            )
        )
        assertFalse(
            shouldServeStartupRecommendCache(
                category = HomeCategory.RECOMMEND,
                isLoadMore = false,
                isManualRefresh = false,
                currentVideosEmpty = false,
            )
        )
    }
}
