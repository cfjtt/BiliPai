package com.android.purebilibili.feature.home

/**
 * 热门页子分类栏（综合热门 / 排行榜 / 每周必看 / 入站必刷）的定位与收起策略。
 *
 * 子分类栏与首页顶栏共用同一份收起进度：上滑浏览时随顶栏一起滑出屏幕，
 * 下拉 / 回顶时再随顶栏滑回。收起距离为 0（关闭顶栏收起）时始终保持展开。
 */
internal fun resolvePopularSubBarRevealFraction(
    headerOffsetPx: Float,
    collapseDistancePx: Float,
): Float {
    if (collapseDistancePx <= 0f) return 1f
    return (1f + headerOffsetPx / collapseDistancePx).coerceIn(0f, 1f)
}

/** 展开时 translationY = 0；完全收起时整条滑出容器上沿（含顶栏预留高度）。 */
internal fun resolvePopularSubBarTranslationYPx(
    revealFraction: Float,
    subBarTopPx: Float,
    subBarHeightPx: Float,
): Float {
    val hiddenFraction = 1f - revealFraction.coerceIn(0f, 1f)
    if (hiddenFraction <= 0f) return 0f
    val hiddenTravelPx = subBarTopPx.coerceAtLeast(0f) + subBarHeightPx.coerceAtLeast(0f)
    return -hiddenTravelPx * hiddenFraction
}

/**
 * 「仅搜索」收起模式下子分类栏跟随顶栏上移的位移。
 *
 * 该模式只收起搜索行、保留分类 Tab；顶栏分类 Tab 会随搜索行收起上移搜索行高度，
 * 子分类栏同步上移同样距离，避免与顶栏之间出现空隙。其他模式由收起/展开进度处理。
 */
internal fun resolvePopularSubBarFollowHeaderOffsetPx(
    headerOffsetPx: Float,
    collapseDistancePx: Float,
    headerRowHeightPx: Float,
): Float {
    if (collapseDistancePx <= 0f || headerRowHeightPx <= 0f) return 0f
    val progress = (headerOffsetPx / collapseDistancePx).coerceIn(-1f, 0f)
    return progress * headerRowHeightPx
}

/**
 * 子分类栏与顶部的间距。
 *
 * 顶部 Tab 显示时沿用列表的 listTopPadding；隐藏顶部 Tab 后顶部只剩搜索行 / 控件行，
 * 不能再把统一面板为顶部 Tab 预留的下内边距叠加在搜索行下方，否则子分类栏与搜索行
 * 之间会出现明显大于显示顶部 Tab 时的空隙。
 */
internal fun resolvePopularSubBarTopPaddingDp(
    listTopPaddingDp: Float,
    statusBarHeightDp: Float,
    searchBarHeightDp: Float,
    hideTopTabs: Boolean,
    unifiedPanelInsetDp: Float,
    unifiedPanelChromeDrawn: Boolean,
    tabsToContentSpacingDp: Float,
    floatingDockLiftDp: Float,
    tabsToContentTighteningDp: Float,
    legacySafetyGapDp: Float,
): Float {
    if (!hideTopTabs) return listTopPaddingDp
    val searchRowTopInset = unifiedPanelInsetDp.coerceAtLeast(0f)
    val panelBottomInset = if (unifiedPanelChromeDrawn) searchRowTopInset else 0f
    val contentGap = (
        tabsToContentSpacingDp + floatingDockLiftDp - tabsToContentTighteningDp
    ).coerceAtLeast(0f)
    return statusBarHeightDp +
        searchRowTopInset +
        searchBarHeightDp +
        panelBottomInset +
        contentGap +
        legacySafetyGapDp
}
