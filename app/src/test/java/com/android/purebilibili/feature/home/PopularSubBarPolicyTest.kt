package com.android.purebilibili.feature.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PopularSubBarPolicyTest {

    @Test
    fun `revealFraction follows header collapse offset`() {
        assertEquals(1f, resolvePopularSubBarRevealFraction(headerOffsetPx = 0f, collapseDistancePx = 96f))
        assertEquals(0f, resolvePopularSubBarRevealFraction(headerOffsetPx = -96f, collapseDistancePx = 96f))
        assertEquals(0.5f, resolvePopularSubBarRevealFraction(headerOffsetPx = -48f, collapseDistancePx = 96f))
        // 越界偏移钳制在 0..1
        assertEquals(0f, resolvePopularSubBarRevealFraction(headerOffsetPx = -200f, collapseDistancePx = 96f))
        assertEquals(1f, resolvePopularSubBarRevealFraction(headerOffsetPx = 12f, collapseDistancePx = 96f))
    }

    @Test
    fun `revealFraction stays expanded when header collapse is disabled`() {
        assertEquals(1f, resolvePopularSubBarRevealFraction(headerOffsetPx = -96f, collapseDistancePx = 0f))
        assertEquals(1f, resolvePopularSubBarRevealFraction(headerOffsetPx = 0f, collapseDistancePx = -1f))
    }

    @Test
    fun `translation slides the whole bar above the container when collapsed`() {
        assertEquals(
            0f,
            resolvePopularSubBarTranslationYPx(revealFraction = 1f, subBarTopPx = 160f, subBarHeightPx = 64f),
        )
        assertEquals(
            -224f,
            resolvePopularSubBarTranslationYPx(revealFraction = 0f, subBarTopPx = 160f, subBarHeightPx = 64f),
        )
        assertEquals(
            -112f,
            resolvePopularSubBarTranslationYPx(revealFraction = 0.5f, subBarTopPx = 160f, subBarHeightPx = 64f),
        )
    }

    @Test
    fun `follow offset moves sub bar with collapsed search row`() {
        // 未滚动：不位移
        assertEquals(
            0f,
            resolvePopularSubBarFollowHeaderOffsetPx(
                headerOffsetPx = 0f,
                collapseDistancePx = 96f,
                headerRowHeightPx = 56f,
            ),
        )
        // 搜索行完全收起：子分类栏上移搜索行高度
        assertEquals(
            -56f,
            resolvePopularSubBarFollowHeaderOffsetPx(
                headerOffsetPx = -96f,
                collapseDistancePx = 96f,
                headerRowHeightPx = 56f,
            ),
        )
        // 半程跟随
        assertEquals(
            -28f,
            resolvePopularSubBarFollowHeaderOffsetPx(
                headerOffsetPx = -48f,
                collapseDistancePx = 96f,
                headerRowHeightPx = 56f,
            ),
        )
        // 越界钳制
        assertEquals(
            -56f,
            resolvePopularSubBarFollowHeaderOffsetPx(
                headerOffsetPx = -300f,
                collapseDistancePx = 96f,
                headerRowHeightPx = 56f,
            ),
        )
        // 非「仅搜索」模式不跟随
        assertEquals(
            0f,
            resolvePopularSubBarFollowHeaderOffsetPx(
                headerOffsetPx = -48f,
                collapseDistancePx = 0f,
                headerRowHeightPx = 56f,
            ),
        )
    }

    @Test
    fun `top padding keeps list padding while top tabs are visible`() {
        assertEquals(
            184f,
            resolvePopularSubBarTopPaddingDp(
                listTopPaddingDp = 184f,
                statusBarHeightDp = 40f,
                searchBarHeightDp = 56f,
                hideTopTabs = false,
                unifiedPanelInsetDp = 10f,
                unifiedPanelChromeDrawn = false,
                tabsToContentSpacingDp = 6f,
                floatingDockLiftDp = 0f,
                tabsToContentTighteningDp = 12f,
                legacySafetyGapDp = 0f,
            ),
        )
    }

    @Test
    fun `top padding drops reserved panel inset when top tabs are hidden without panel chrome`() {
        // 旧值：statusBar + search + 2*inset + Small = 40 + 56 + 20 + 8 = 124
        val resolved = resolvePopularSubBarTopPaddingDp(
            listTopPaddingDp = 124f,
            statusBarHeightDp = 40f,
            searchBarHeightDp = 56f,
            hideTopTabs = true,
            unifiedPanelInsetDp = 10f,
            unifiedPanelChromeDrawn = false,
            tabsToContentSpacingDp = 6f,
            floatingDockLiftDp = 0f,
            tabsToContentTighteningDp = 12f,
            legacySafetyGapDp = 0f,
        )
        // 搜索胶囊底 = 40 + 10 + 56 = 106
        assertEquals(106f, resolved)
        assertTrue(resolved < 124f)
    }

    @Test
    fun `top padding keeps panel bottom inset when unified panel chrome is drawn`() {
        val resolved = resolvePopularSubBarTopPaddingDp(
            listTopPaddingDp = 124f,
            statusBarHeightDp = 40f,
            searchBarHeightDp = 56f,
            hideTopTabs = true,
            unifiedPanelInsetDp = 10f,
            unifiedPanelChromeDrawn = true,
            tabsToContentSpacingDp = 6f,
            floatingDockLiftDp = 0f,
            tabsToContentTighteningDp = 0f,
            legacySafetyGapDp = 0f,
        )
        // 面板底 = 40 + 10 + 56 + 10 = 116，再留 6dp 内容间距
        assertEquals(122f, resolved)
    }
}
