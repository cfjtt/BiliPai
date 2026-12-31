package com.android.purebilibili.feature.live

import com.android.purebilibili.core.util.toUserFriendlyMessage

import com.android.purebilibili.core.ui.components.PageAwareAsyncImage
import androidx.compose.ui.res.stringResource
import com.android.purebilibili.R
import com.android.purebilibili.app.StatusBarScrollToTopHandler

import com.android.purebilibili.navigation3.NavigationControlMotionGroup
import androidx.compose.foundation.border

import com.android.purebilibili.core.ui.AppContentColors
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.core.ui.LocalGlobalWallpaperBackdropVisible
import com.android.purebilibili.core.ui.resolveGlobalWallpaperProtectiveColor
import com.android.purebilibili.core.ui.wallpaper.sharedGlobalWallpaperBackground
import com.android.purebilibili.core.ui.adaptive.onSecondaryClick

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.android.purebilibili.core.ui.components.appCombinedClickable
import androidx.compose.foundation.layout.*
import com.android.purebilibili.core.ui.components.AppLazyRow as LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import com.android.purebilibili.core.ui.components.AppLazyVerticalGrid as LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import com.android.purebilibili.navigation3.BiliPaiNavKey
import com.android.purebilibili.navigation3.rememberSystemWindowControlNeighborModifier
import com.android.purebilibili.navigation3.rememberSystemWindowNavigationControl
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.input.nestedscroll.nestedScroll
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.distinctUntilChanged
import android.widget.Toast
import com.android.purebilibili.core.ui.components.AppBadge
import com.android.purebilibili.core.ui.components.AppIcon
import androidx.compose.material3.MaterialTheme
import com.android.purebilibili.core.ui.components.AppOutlinedButton
import com.android.purebilibili.core.ui.components.AppSurface
import com.android.purebilibili.core.ui.components.AppText
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.purebilibili.core.ui.ImmersiveAppScaffold
import com.android.purebilibili.core.ui.AdaptivePullToRefreshBox
import com.android.purebilibili.core.ui.AppShapes
import com.android.purebilibili.core.ui.AppSpacingTokens
import com.android.purebilibili.core.ui.ContainerLevel
import com.android.purebilibili.core.ui.LocalBottomBarContentPadding
import com.android.purebilibili.core.ui.components.AppIconButton
import com.android.purebilibili.core.ui.AppAlertDialog
import com.android.purebilibili.core.ui.components.AppTextButton
import com.android.purebilibili.core.ui.components.AppDropdownMenu
import com.android.purebilibili.core.ui.components.AppDropdownMenuItem
import com.android.purebilibili.core.store.LiveBlockField
import com.android.purebilibili.core.store.resolveEffectiveHomeSettings
import com.android.purebilibili.feature.home.components.resolveHomeTopChromeLiquidGlassEnabled
import com.android.purebilibili.feature.home.components.biliPaiFloatingDockShell
import com.android.purebilibili.feature.home.components.resolveFloatingDockGeometryScale
import com.android.purebilibili.feature.home.components.resolveHomeTopPresetStyle
import com.android.purebilibili.feature.home.components.resolveHomeTopSearchLiquidGlassEnabled
import com.android.purebilibili.feature.home.resolvePopularSubBarFollowHeaderOffsetPx
import com.android.purebilibili.feature.home.resolvePopularSubBarRevealFraction
import com.android.purebilibili.feature.home.resolvePopularSubBarTranslationYPx
import com.android.purebilibili.core.theme.AppUiStyle
import com.android.purebilibili.core.theme.LocalAppUiStyle
import com.android.purebilibili.core.ui.AppChromeSizeTokens
import com.android.purebilibili.core.ui.components.AppSegmentOption
import com.android.purebilibili.core.ui.components.AppThemeAdaptiveTabRow
import com.android.purebilibili.core.ui.rememberAppTopChromePolicy
import com.android.purebilibili.core.ui.LocalComponentMotionEnabled
import com.android.purebilibili.core.ui.LocalSystemReduceMotion
import com.android.purebilibili.core.util.animateScrollWhileActive
import com.android.purebilibili.core.util.responsiveContentWidth
import com.android.purebilibili.data.model.response.LiveAreaParent
import com.android.purebilibili.data.repository.LiveRepository
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@androidx.compose.runtime.Immutable
data class LiveRoomItem(
    val roomId: Long,
    val title: String,
    val cover: String,
    val systemCover: String = "",
    val uname: String,
    val face: String,
    val online: Int,
    val areaName: String,
    val parentAreaName: String = "",
    val liveStatus: Int = 1,
    val uid: Long = 0,
    val viewerText: String = "",
    val feedback: List<com.android.purebilibili.data.model.response.LiveFeedbackGroup> = emptyList(),
) {
    fun resolvedCover(preferFirstFrame: Boolean): String {
        return if (preferFirstFrame) {
            listOf(systemCover, cover, face).firstOrNull { it.isNotBlank() }.orEmpty()
        } else {
            listOf(cover, systemCover, face).firstOrNull { it.isNotBlank() }.orEmpty()
        }
    }
}

@androidx.compose.runtime.Immutable
data class LiveListUiState(
    val accountIdentity: com.android.purebilibili.core.store.AccountSessionIdentity = com.android.purebilibili.core.store.AccountSessionIdentity(),
    val contentItems: List<LiveRoomItem> = emptyList(),
    val followItems: List<LiveRoomItem> = emptyList(),
    val areaEntries: List<com.android.purebilibili.data.model.response.LiveFeedAreaEntry> = emptyList(),
    val areaList: List<LiveAreaParent> = emptyList(),
    /** 0 = 推荐；1 = 已关注；其余对应 [areaEntries] 下标 + 2 */
    val selectedAreaIndex: Int = 0,
    val selectedParentAreaId: Int = 0,
    val selectedAreaId: Int = 0,
    val sortTags: List<com.android.purebilibili.data.model.response.LiveSecondSortTag> = emptyList(),
    val selectedSortType: String? = null,
    val isLoading: Boolean = false,
    /** 账号首轮模块结束前，整页只显示骨架。 */
    val initialLoadComplete: Boolean = false,
    /** 切分区时重新置为 false；普通刷新保留已有内容。 */
    val contentLoadComplete: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val page: Int = 1,
    val showFirstFrame: Boolean = false,
    val error: String? = null,
    val loadMoreError: String? = null,
    val livingCount: Int? = null,
    val followError: String? = null,
    val refreshCompletion: Long = 0L,
)

class LiveListViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(LiveListUiState(isLoading = true, accountIdentity = com.android.purebilibili.core.store.TokenManager.accountIdentity.value))
    val uiState = _uiState.filteredLiveContent(viewModelScope)
    private val requests = LiveBrowseRequestPolicy()
    private var refreshEpoch = 0L
    private var refreshJob: kotlinx.coroutines.Job? = null
    private var pageLoadJob: kotlinx.coroutines.Job? = null
    private var topRefreshJob: kotlinx.coroutines.Job? = null
    private var accountIdentity = com.android.purebilibili.core.store.TokenManager.accountIdentity.value
    private var recommendBackfillTarget = LIVE_RECOMMEND_MIN_VISIBLE_ITEMS
    private var recommendAutoBackfillPages = 0
    private var pendingLoadMoreAfterRefresh = false

    init {
        refresh()
        viewModelScope.launch {
            com.android.purebilibili.core.store.ContentFilterRules.current
                .collect { snapshot ->
                    if (snapshot == null) return@collect
                    val state = _uiState.value
                    if (state.selectedAreaIndex == LIVE_HOME_RECOMMEND_INDEX && state.contentLoadComplete) {
                        recommendBackfillTarget = LIVE_RECOMMEND_MIN_VISIBLE_ITEMS
                        recommendAutoBackfillPages = 0
                        maybeAutoBackfillRecommendRooms(lastAppendAddedRawRooms = true)
                    }
                }
        }
    }

    fun onAccountChanged() {
        val current = com.android.purebilibili.core.store.TokenManager.accountIdentity.value
        if (current == accountIdentity) return
        accountIdentity = current
        topRefreshJob?.cancel()
        refreshJob?.cancel()
        pageLoadJob?.cancel()
        requests.invalidate()
        _uiState.update {
            it.copy(
                accountIdentity = current,
                initialLoadComplete = false,
                contentLoadComplete = false,
                contentItems = emptyList(),
                followItems = emptyList(),
                livingCount = null,
                followError = null,
                areaEntries = emptyList()
            )
        }
        refresh()
    }

    fun refresh() {
        val request = requests.refresh(replace = true) ?: return
        topRefreshJob?.cancel()
        refreshJob?.cancel()
        pageLoadJob?.cancel()
        recommendBackfillTarget = LIVE_RECOMMEND_MIN_VISIBLE_ITEMS
        recommendAutoBackfillPages = 0
        pendingLoadMoreAfterRefresh = false
        val state = _uiState.value
        val epoch = ++refreshEpoch
        val identity = com.android.purebilibili.core.store.TokenManager.accountIdentity.value
        _uiState.update { it.copy(isLoading = true, isLoadingMore = false, error = null, loadMoreError = null) }
        refreshJob = viewModelScope.launch {
            // 目录与顶部模块独立补齐，推荐/分区结果不等待它们结束骨架。
            if (state.areaList.isEmpty()) launch {
                LiveRepository.getLiveAreaIndex().onSuccess { areas ->
                    if (epoch == refreshEpoch && identity == com.android.purebilibili.core.store.TokenManager.accountIdentity.value) {
                        _uiState.update { it.copy(areaList = areas) }
                    }
                }
            }
            if (state.selectedAreaIndex != LIVE_HOME_RECOMMEND_INDEX) launch {
                LiveRepository.getLiveFeedHome(page = 1, moduleSelect = true).onSuccess { snapshot ->
                    if (epoch == refreshEpoch && identity == com.android.purebilibili.core.store.TokenManager.accountIdentity.value) {
                        if (snapshot.followError == null) markTopRefreshed()
                        val mappedFollow = if (snapshot.hasFollowModule && snapshot.followError == null) {
                            snapshot.followRooms.map { it.toLiveRoomItem() }
                        } else null
                        _uiState.update { current ->
                            val entries = snapshot.areaEntries.ifEmpty { current.areaEntries }
                            // 解析失败（-1，如快照缺少该分区）视为未知，保留当前选中，
                            // 不能用 -1 覆盖导致指示器退回推荐。
                            val resolvedIndex = resolveRefreshedLiveHomeAreaIndex(current.selectedAreaIndex, current.selectedParentAreaId, current.selectedAreaId, entries)
                            current.copy(
                                selectedAreaIndex = if (resolvedIndex >= 0) resolvedIndex else current.selectedAreaIndex,
                                followItems = mappedFollow ?: current.followItems,
                                livingCount = if (mappedFollow != null) snapshot.totalCount else current.livingCount,
                                followError = snapshot.followError,
                                areaEntries = entries,
                            )
                        }
                    }
                }
            }
            loadPage(request, state)
            if (epoch == refreshEpoch && identity == com.android.purebilibili.core.store.TokenManager.accountIdentity.value) {
                // 列表请求独立结束加载；顶部慢请求继续由本轮任务持有。
                _uiState.update { it.copy(isLoading = false, initialLoadComplete = true, contentLoadComplete = true, refreshCompletion = epoch) }
            }
        }
    }

    private var lastTopRefreshMs = 0L
    private var lastTopAccount = com.android.purebilibili.core.store.TokenManager.accountIdentity.value

    private fun markTopRefreshed() {
        lastTopAccount = com.android.purebilibili.core.store.TokenManager.accountIdentity.value
        lastTopRefreshMs = android.os.SystemClock.elapsedRealtime()
    }

    fun refreshTop() {
        if (_uiState.value.isLoading || !_uiState.value.initialLoadComplete || refreshJob?.isActive == true) return
        if (topRefreshJob?.isActive == true) return
        if (lastTopRefreshMs > 0 && lastTopAccount == com.android.purebilibili.core.store.TokenManager.accountIdentity.value &&
            android.os.SystemClock.elapsedRealtime() - lastTopRefreshMs < 20_000L
        ) return
        val identity = com.android.purebilibili.core.store.TokenManager.accountIdentity.value
        val epoch = refreshEpoch
        topRefreshJob = viewModelScope.launch {
            LiveRepository.getLiveFeedHome(page = 1, moduleSelect = true).onSuccess { snapshot ->
                if (epoch != refreshEpoch || identity != com.android.purebilibili.core.store.TokenManager.accountIdentity.value) return@onSuccess
                if (snapshot.followError == null) markTopRefreshed()
                val mappedFollow = if (snapshot.hasFollowModule && snapshot.followError == null) {
                    snapshot.followRooms.map { it.toLiveRoomItem() }
                } else null
                _uiState.update { current ->
                    val entries = snapshot.areaEntries
                    // 同 refresh()：解析失败视为未知，保留当前选中，避免指示器退回推荐。
                    val resolvedIndex = resolveRefreshedLiveHomeAreaIndex(current.selectedAreaIndex, current.selectedParentAreaId, current.selectedAreaId, entries)
                    current.copy(
                        followItems = mappedFollow ?: current.followItems,
                        livingCount = if (mappedFollow != null) snapshot.totalCount else current.livingCount,
                        followError = snapshot.followError,
                        areaEntries = entries,
                        selectedAreaIndex = if (resolvedIndex >= 0) resolvedIndex else current.selectedAreaIndex,
                    )
                }
            }
        }
    }

    suspend fun submitFeedback(
        roomId: Long,
        reason: com.android.purebilibili.data.model.response.LiveFeedbackReason,
    ): Result<Unit> {
        val identity = com.android.purebilibili.core.store.TokenManager.accountIdentity.value
        return LiveRepository.submitLiveFeedFeedback(roomId, reason).onSuccess {
            if (identity == com.android.purebilibili.core.store.TokenManager.accountIdentity.value) {
                _uiState.update { current ->
                    current.copy(contentItems = current.contentItems.filterNot { it.roomId == roomId })
                }
            }
        }
    }

    fun loadMore() {
        loadMoreInternal(isAutoBackfill = false)
    }

    private fun loadMoreInternal(isAutoBackfill: Boolean) {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore) return
        val request = requests.loadMore(state.hasMore)
        if (request == null) {
            if (!isAutoBackfill && state.hasMore) {
                pendingLoadMoreAfterRefresh = true
            }
            return
        }
        pendingLoadMoreAfterRefresh = false
        if (!isAutoBackfill && state.selectedAreaIndex == LIVE_HOME_RECOMMEND_INDEX) {
            val currentVisible = countVisibleLiveRecommendRooms(
                rooms = state.contentItems,
                rules = com.android.purebilibili.core.store.ContentFilterRules.current.value,
            )
            recommendBackfillTarget = maxOf(LIVE_RECOMMEND_MIN_VISIBLE_ITEMS, currentVisible + 1)
            recommendAutoBackfillPages = 0
        }
        _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        pageLoadJob = viewModelScope.launch { loadPage(request, state) }
    }

    private fun maybeAutoBackfillRecommendRooms(lastAppendAddedRawRooms: Boolean) {
        val state = _uiState.value
        if (pendingLoadMoreAfterRefresh && state.hasMore && !state.isLoading && !state.isLoadingMore &&
            state.error == null && state.loadMoreError == null
        ) {
            pendingLoadMoreAfterRefresh = false
            loadMoreInternal(isAutoBackfill = false)
            return
        }
        val visibleCount = countVisibleLiveRecommendRooms(
            rooms = state.contentItems,
            rules = com.android.purebilibili.core.store.ContentFilterRules.current.value,
        )
        if (shouldAutoBackfillLiveRecommend(
                isRecommendTab = state.selectedAreaIndex == LIVE_HOME_RECOMMEND_INDEX,
                visibleCount = visibleCount,
                targetVisibleCount = recommendBackfillTarget,
                hasMore = state.hasMore,
                isLoading = state.isLoading,
                isLoadingMore = state.isLoadingMore,
                hasError = state.error != null || state.loadMoreError != null,
                autoBackfillPagesLoaded = recommendAutoBackfillPages,
                lastAppendAddedRawRooms = lastAppendAddedRawRooms,
            )
        ) {
            recommendAutoBackfillPages += 1
            loadMoreInternal(isAutoBackfill = true)
        }
    }

    private fun reloadSelection() {
        refreshEpoch += 1L
        requests.invalidate()
        _uiState.update {
            it.copy(
                contentItems = emptyList(), contentLoadComplete = false, isLoadingMore = false, loadMoreError = null,
            )
        }
        refresh()
    }

    // 首屏内容可先显示；请求归属保留到关注补取完成，避免与分页相互覆盖。
    private suspend fun loadPage(request: LiveBrowseRequestPolicy.Request, state: LiveListUiState) {
        when {
            state.selectedAreaIndex == LIVE_HOME_RECOMMEND_INDEX -> loadRecommendPage(request)
            isLiveHomeFollowedTab(state.selectedAreaIndex) -> loadFollowedPage(request)
            else -> loadAreaPage(request, state)
        }
    }

    fun selectHomeArea(index: Int) {
        val state = _uiState.value
        // 加载中也允许改选：新的 reloadSelection 递增 refreshEpoch，旧加载结果按 epoch 丢弃。
        if (index == state.selectedAreaIndex) return
        if (index <= LIVE_HOME_RECOMMEND_INDEX) {
            _uiState.update {
                it.copy(
                    selectedAreaIndex = LIVE_HOME_RECOMMEND_INDEX,
                    selectedParentAreaId = 0,
                    selectedAreaId = 0,
                    selectedSortType = null,
                    sortTags = emptyList(),
                    page = 1,
                    hasMore = true,
                    isLoading = true,
                    error = null,
                )
            }
            reloadSelection()
            return
        }
        if (isLiveHomeFollowedTab(index)) {
            _uiState.update {
                it.copy(
                    selectedAreaIndex = LIVE_HOME_FOLLOWED_INDEX,
                    selectedParentAreaId = 0,
                    selectedAreaId = 0,
                    selectedSortType = null,
                    sortTags = emptyList(),
                    page = 1,
                    hasMore = true,
                    isLoading = true,
                    error = null,
                )
            }
            reloadSelection()
            return
        }
        val entry = resolveLiveHomeAreaEntries(
            feedEntries = state.areaEntries,
            areaParents = state.areaList
        ).getOrNull(resolveLiveHomeAreaListIndex(index)) ?: return
        _uiState.update {
            it.copy(
                selectedAreaIndex = index,
                selectedParentAreaId = entry.parentAreaId,
                selectedAreaId = entry.areaId,
                selectedSortType = null,
                sortTags = emptyList(),
                page = 1,
                hasMore = true,
                isLoading = true,
                error = null,
            )
        }
        reloadSelection()
    }

    fun selectSortTag(sortType: String?) {
        val state = _uiState.value
        // 加载中也允许改选：reloadSelection 的 refreshEpoch 会让旧结果失效。
        if (state.selectedParentAreaId <= 0) return
        _uiState.update {
            it.copy(
                selectedSortType = sortType,
                page = 1,
                hasMore = true,
                isLoading = true,
                error = null,
            )
        }
        reloadSelection()
    }

    fun toggleShowFirstFrame() {
        _uiState.update { it.copy(showFirstFrame = !it.showFirstFrame) }
    }

    private suspend fun loadRecommendPage(request: LiveBrowseRequestPolicy.Request) {
        val page = request.page
        val append = request.append
        val startedAtMs = android.os.SystemClock.elapsedRealtime()
        var roomsPublished = false
        val previousRawCount = _uiState.value.contentItems.size
        var addedRawRooms = !append
        fun publishRooms(snapshot: com.android.purebilibili.data.model.response.LiveFeedHomeSnapshot, complete: Boolean) {
            if (!requests.owns(request)) return
            if (!roomsPublished || complete) {
                com.android.purebilibili.core.util.Logger.d(
                    "LiveStartup", "feed page=$page stage=${if (complete) "complete" else "rooms_ready"} elapsedMs=${android.os.SystemClock.elapsedRealtime() - startedAtMs}"
                )
                roomsPublished = true
            }
            val mapped = snapshot.rooms.map { it.toLiveRoomItem() }
            val followMapped = snapshot.followRooms.map { it.toLiveRoomItem() }
            _uiState.update { current ->
                val mergedRooms = if (append) {
                    (current.contentItems + mapped).distinctBy { it.roomId }
                } else {
                    mapped.distinctBy { it.roomId }
                }
                if (complete) {
                    addedRawRooms = !append || mergedRooms.size > previousRawCount
                }
                val areaEntries = when {
                    snapshot.areaEntries.isNotEmpty() -> snapshot.areaEntries
                    !append -> current.areaEntries
                    else -> current.areaEntries
                }.ifEmpty {
                    current.areaList.map {
                        com.android.purebilibili.data.model.response.LiveFeedAreaEntry(
                            title = it.name,
                            areaId = 0,
                            parentAreaId = it.id,
                        )
                    }
                }
                current.copy(
                    contentItems = mergedRooms,
                    followItems = if (!append && snapshot.hasFollowModule && snapshot.followError == null) followMapped else current.followItems,
                    livingCount = if (!append && snapshot.hasFollowModule && snapshot.followError == null) snapshot.totalCount ?: current.livingCount else current.livingCount,
                    followError = if (!append) snapshot.followError else current.followError,
                    areaEntries = areaEntries,
                    page = page,
                    hasMore = snapshot.hasMore,
                    // 刷新指示器随推荐内容就绪结束；关注补取结果由 complete 阶段单独落地，不拖住转圈。
                    isLoading = false,
                    initialLoadComplete = true,
                    contentLoadComplete = true,
                    isLoadingMore = false,
                    error = if (mergedRooms.isEmpty() && !append) getApplication<Application>().getString(R.string.sm_live_none) else null,
                )
            }
        }
        LiveRepository.getLiveFeedHome(
            page = page,
            onRoomsReady = { snapshot ->
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                    publishRooms(snapshot, complete = false)
                }
            },
        ).fold(
            onSuccess = { snapshot ->
                if (!append && snapshot.followError == null && requests.owns(request)) markTopRefreshed()
                publishRooms(snapshot, complete = true)
                if (requests.succeed(request)) {
                    maybeAutoBackfillRecommendRooms(lastAppendAddedRawRooms = addedRawRooms)
                }
            },
            onFailure = { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (!requests.fail(request)) return@fold
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = if (!append) error.toUserFriendlyMessage(getApplication<Application>().getString(R.string.sm_live_load_failed)) else current.error,
                        loadMoreError = if (append) error.toUserFriendlyMessage(getApplication<Application>().getString(R.string.sm_live_load_more_failed)) else null,
                    )
                }
            }
        )
    }

    private suspend fun loadFollowedPage(request: LiveBrowseRequestPolicy.Request) {
        val page = request.page
        val append = request.append
        LiveRepository.getFollowedLivePage(page = page).fold(
            onSuccess = { snapshot ->
                if (!requests.succeed(request)) return@fold
                val mapped = snapshot.items.map { it.toLiveRoomItem() }
                _uiState.update { current ->
                    val mergedRooms = if (append) {
                        (current.contentItems + mapped).distinctBy { it.roomId }
                    } else {
                        mapped.distinctBy { it.roomId }
                    }
                    current.copy(
                        contentItems = mergedRooms,
                        followItems = if (!append) mapped else current.followItems,
                        livingCount = if (!append) snapshot.totalCount else current.livingCount,
                        followError = if (!append) null else current.followError,
                        page = page,
                        hasMore = snapshot.hasMore && (!append || mapped.isEmpty() || mergedRooms.size > current.contentItems.size),
                        isLoading = false,
                        isLoadingMore = false,
                        // 空关注列表是正常内容状态，仍需保留顶部分类，方便切回推荐直播。
                        error = null,
                    )
                }
            },
            onFailure = { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (!requests.fail(request)) return@fold
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = if (!append) error.toUserFriendlyMessage(getApplication<Application>().getString(R.string.sm_live_follow_load_failed)) else current.error,
                        loadMoreError = if (append) error.toUserFriendlyMessage(getApplication<Application>().getString(R.string.sm_live_load_more_failed)) else null,
                    )
                }
            }
        )
    }

    private suspend fun loadAreaPage(
        request: LiveBrowseRequestPolicy.Request,
        state: LiveListUiState,
    ) {
        val page = request.page
        val append = request.append
        val query = resolveLiveAreaRoomQuery(
            parentAreaId = state.selectedParentAreaId,
            areaId = state.selectedAreaId
        ) ?: run {
            if (!requests.fail(request)) return
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    error = getApplication<Application>().getString(R.string.sm_live_invalid_area)
                )
            }
            return
        }
        LiveRepository.getLiveSecondHome(
            parentAreaId = query.parentAreaId,
            areaId = query.areaId,
            page = page,
            sortType = state.selectedSortType,
        ).fold(
            onSuccess = { snapshot ->
                if (!requests.succeed(request)) return@fold
                val mapped = snapshot.rooms.map { it.toLiveRoomItem() }
                _uiState.update { current ->
                    val merged = if (append) {
                        (current.contentItems + mapped).distinctBy { it.roomId }
                    } else {
                        mapped.distinctBy { it.roomId }
                    }
                    current.copy(
                        contentItems = merged,
                        sortTags = if (snapshot.sortTags.isNotEmpty()) snapshot.sortTags else current.sortTags,
                        page = page,
                        hasMore = snapshot.hasMore,
                        isLoading = false,
                        isLoadingMore = false,
                        error = if (merged.isEmpty() && !append) getApplication<Application>().getString(R.string.sm_live_no_content) else null,
                    )
                }
            },
            onFailure = { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (!requests.fail(request)) return@fold
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = if (!append) error.toUserFriendlyMessage(getApplication<Application>().getString(R.string.sm_live_load_failed)) else current.error,
                        loadMoreError = if (append) error.toUserFriendlyMessage(getApplication<Application>().getString(R.string.sm_live_load_more_failed)) else null,
                    )
                }
            }
        )
    }
}

private fun com.android.purebilibili.data.model.response.LiveRoom.toLiveRoomItem(): LiveRoomItem =
    LiveRoomItem(
        roomId = roomid,
        uid = uid,
        title = title,
        cover = displayCover(preferFirstFrame = false),
        systemCover = systemCover.ifBlank { keyframe },
        uname = uname,
        face = face,
        online = viewerCount(),
        viewerText = watchedShow?.textLarge.orEmpty(),
        areaName = areaName,
        parentAreaName = parentName,
        feedback = feedback,
    )

@Composable
internal fun LiveListScreen(
    onBack: () -> Unit,
    onLiveClick: (Long, String, String) -> Unit,
    onSearchClick: () -> Unit,
    onAreaListClick: () -> Unit,
    onFollowingClick: () -> Unit,
    onAreaDetailClick: (Int, Int, String) -> Unit,
    onMatchClick: () -> Unit,
    matchTarget: BiliPaiNavKey.Web?,
    onUserClick: (Long) -> Unit = {},
    /** 底栏主入口时隐藏返回，更接近 BiliPai 主 tab 形态。 */
    showNavigationBack: Boolean = true,
    user: com.android.purebilibili.feature.home.UserState = com.android.purebilibili.feature.home.UserState(),
    onAvatarClick: () -> Unit = {},
    /** 嵌入首页时共用首页顶栏和采样层，顶部避让通过列表内容内边距提供。 */
    modifier: Modifier = Modifier,
    embeddedInHome: Boolean = false,
    isCurrentPage: Boolean = true,
    /**
     * 嵌入首页时由首页顶栏收起进度驱动的内容顶部避让。
     * 传入 State 而不是 Dp：避让值只在 [liveContent] 自己的重组作用域里读取，
     * 顶栏收起动画逐帧改值不会让整个直播页主体跟着逐帧重组。
     */
    contentTopPaddingState: androidx.compose.runtime.State<androidx.compose.ui.unit.Dp>? = null,
    scrollToTopRequestId: Int = 0,
    scrollToTopChannel: Channel<Unit>? = null,
    /** 嵌入首页时与首页顶栏共用收起进度，分类栏随顶栏一起滑出/滑回。 */
    headerOffsetProvider: (() -> Float)? = null,
    headerCollapseDistancePx: Float = 0f,
    /** 嵌入首页时首页搜索行高度，用于「仅搜索」模式下分类栏跟随搜索行上移。 */
    headerSearchRowHeightPx: Float = 0f,
    subBarTopPadding: androidx.compose.ui.unit.Dp? = null,
    subBarHorizontalPadding: androidx.compose.ui.unit.Dp? = null,
    viewModel: LiveListViewModel = viewModel(),
    globalHazeState: HazeState? = null
) {
    val collectedState by viewModel.uiState.collectAsStateWithLifecycle()
    val accountIdentity by com.android.purebilibili.core.store.TokenManager.accountIdentity.collectAsStateWithLifecycle()
    val state = if (collectedState.accountIdentity == accountIdentity) collectedState
        else LiveListUiState(isLoading = true, accountIdentity = accountIdentity)
    LaunchedEffect(accountIdentity) { viewModel.onAccountChanged() }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        if (isCurrentPage) viewModel.refreshTop()
    }
    val context = LocalContext.current
    val palette = rememberLiveChromePalette()
    // 直播页沿用首页顶栏的液态玻璃等设置，避免全局主题与首页设置不一致。
    val homeSettings = com.android.purebilibili.feature.settings.rememberSettingsHomeConfiguration()
    val effectiveHomeSettings = remember(homeSettings) {
        resolveEffectiveHomeSettings(homeSettings)
    }
    val liveTabLiquidGlassEnabled = resolveHomeTopChromeLiquidGlassEnabled(effectiveHomeSettings)
    val liveSearchLiquidGlassEnabled = resolveHomeTopSearchLiquidGlassEnabled(effectiveHomeSettings)
    val homeHeaderCollapseMode = effectiveHomeSettings.homeHeaderCollapseMode
    // 「隐藏首页分类栏」同时作用于直播页的子分类栏（推荐/网游…）：隐藏时只保留头像+搜索行。
    val liveSubBarVisible = !effectiveHomeSettings.hideTopTabs
    val liveHeaderCollapseSearch = homeHeaderCollapseMode.collapseSearch
    // 隐藏分类栏后没有可收起的子分类栏，只保留搜索行的收起逻辑。
    val liveHeaderCollapseTabs = homeHeaderCollapseMode.collapseTabs && liveSubBarVisible
    val liveHeaderCollapseEnabled = liveHeaderCollapseSearch || liveHeaderCollapseTabs
    val coroutineScope = rememberCoroutineScope()
    var actionCard by remember { mutableStateOf<LiveRoomCardUiModel?>(null) }
    var actionCardBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var editingBlockField by remember { mutableStateOf<LiveBlockField?>(null) }
    var editingBlockValue by remember { mutableStateOf("") }
    var coverToSave by remember { mutableStateOf<LiveRoomCardUiModel?>(null) }
    var feedbackCard by remember { mutableStateOf<LiveRoomCardUiModel?>(null) }
    var feedbackSource by remember { mutableStateOf<com.android.purebilibili.core.ui.components.AppGlassMenuSource?>(null) }

    val topChromePolicy = rememberAppTopChromePolicy()
    val liveCoverAspectRatio = com.android.purebilibili.core.ui.videoCardCoverAspectRatio()
    val visualSpec = remember(topChromePolicy.tabPresentation, liveCoverAspectRatio) {
        resolveLiveVisualSpec(topChromePolicy.tabPresentation, liveCoverAspectRatio)
    }
    val metrics = visualSpec.homeMetrics
    val gridBottomPadding = LocalBottomBarContentPadding.current
    val liveGridState = rememberLazyGridState()
    val followRowState = rememberLiveFollowRowState(accountIdentity, state.refreshCompletion)
    // 与动态列表共用底栏滚动增量，未激活的 Pager 页面不写入全局状态。
    val navigationSettings by remember(context) {
        com.android.purebilibili.core.store.SettingsManager.getAppNavigationSettings(context)
    }.collectAsStateWithLifecycle(initialValue = com.android.purebilibili.core.store.SettingsManager.getInitialAppNavigationSettings())
    val chromeScrollOffset = com.android.purebilibili.feature.home.LocalHomeScrollOffset.current
    val feedScrolling = com.android.purebilibili.feature.home.LocalHomeFeedScrollInProgress.current
    val setBottomBarVisible = com.android.purebilibili.core.ui.LocalSetBottomBarVisible.current
    val scrollWorkActive = isCurrentPage && com.android.purebilibili.core.ui.rememberVisualWorkActive()
    val latestReturnMotionAllowed by rememberUpdatedState(
        scrollWorkActive && LocalComponentMotionEnabled.current && !LocalSystemReduceMotion.current,
    )
    val bottomBarScrollConnection = com.android.purebilibili.core.ui.rememberBottomBarScrollHideConnection(
        chromeScrollOffset = chromeScrollOffset,
        autoHideEnabled = com.android.purebilibili.core.ui.shouldAutoHideBottomBarOnScroll(navigationSettings.bottomBarVisibilityMode),
        isAtTop = { liveGridState.firstVisibleItemIndex == 0 &&
            liveGridState.firstVisibleItemScrollOffset < com.android.purebilibili.core.ui.BottomBarScrollHideTopRevealPx },
        isActivePage = scrollWorkActive,
        onVisibilityIntent = { intent ->
            setBottomBarVisible(intent == com.android.purebilibili.core.ui.BottomBarScrollHideIntent.SHOW)
        },
    )
    LaunchedEffect(scrollWorkActive, liveGridState) {
        if (!scrollWorkActive) return@LaunchedEffect
        snapshotFlow { liveGridState.isScrollInProgress }
            .distinctUntilChanged().collect { feedScrolling.value = it }
    }
    DisposableEffect(scrollWorkActive) {
        onDispose { if (scrollWorkActive) feedScrolling.value = false }
    }
    LaunchedEffect(scrollWorkActive) {
        if (scrollWorkActive) {
            chromeScrollOffset.floatValue = com.android.purebilibili.feature.home.policy.resolveBottomBarChromeScrollOffset(
                liveGridState.firstVisibleItemIndex, liveGridState.firstVisibleItemScrollOffset,
            )
        }
    }

    suspend fun scrollLiveHomeToTop(refreshAtTop: Boolean = true) {
        val atTop = liveGridState.firstVisibleItemIndex == 0 &&
            liveGridState.firstVisibleItemScrollOffset < 50
        if (refreshAtTop && atTop) {
            if (!viewModel.uiState.value.isLoading) {
                viewModel.refresh()
            }
        } else if (liveGridState.canScrollBackward) {
            if (latestReturnMotionAllowed) {
                animateScrollWhileActive(isActive = { latestReturnMotionAllowed }) {
                    liveGridState.animateScrollToItem(0)
                }
            } else {
                liveGridState.scrollToItem(0)
            }
        }
    }
    StatusBarScrollToTopHandler(enabled = isCurrentPage && !embeddedInHome) {
        coroutineScope.launch { scrollLiveHomeToTop(refreshAtTop = false) }
    }
    LaunchedEffect(scrollToTopRequestId) {
        if (scrollToTopRequestId <= 0) return@LaunchedEffect
        scrollLiveHomeToTop(refreshAtTop = false)
    }
    LaunchedEffect(scrollToTopChannel) {
        scrollToTopChannel?.receiveAsFlow()?.collectLatest {
            scrollLiveHomeToTop()
        }
    }

    // 直播页只维护一份采样源，挂在直播网格上（不含顶栏与子 tab 浮层）：
    // 顶栏头像/搜索/分区按钮与直播子 tab 共用这份 backdrop，避免采样源嵌套或把玻璃自身录进背景。
    val standaloneGlassActive = !embeddedInHome &&
        (liveTabLiquidGlassEnabled || liveSearchLiquidGlassEnabled)
    val liveBackdropSource = if (liveTabLiquidGlassEnabled || liveSearchLiquidGlassEnabled) {
        com.android.purebilibili.core.ui.blur.rememberChromeBackdropSource(
            isolateContentDrawing = true,
            recordingEnabled = isCurrentPage,
            backdropBackground = if (LocalGlobalWallpaperBackdropVisible.current) {
                Color.Unspecified
            } else {
                palette.backgroundTop
            },
        )
    } else null
    val liveBackdrop = liveBackdropSource?.takeIf { it.isReady }?.backdrop

    // 独立直播页的顶栏高度、内容行高度与收起位移；嵌入首页时由首页顶栏驱动，这里保持 0。
    var liveTopBarHeightPx by remember { mutableIntStateOf(0) }
    var liveTopBarRowHeightPx by remember { mutableIntStateOf(0) }
    val liveHeaderOffsetPx = remember { mutableFloatStateOf(0f) }
    // 独立入口没有首页传入的收起进度：分类栏与网格位移改为跟随直播页自己的顶栏收起位移，
    // 否则顶栏滑出后分类栏仍停在原位，看起来像顶栏没有完全收起。
    val liveHeaderOffsetProvider: () -> Float = remember(headerOffsetProvider) {
        headerOffsetProvider ?: { liveHeaderOffsetPx.floatValue }
    }
    val liveHeaderCollapseDistancePx = if (headerOffsetProvider != null) {
        headerCollapseDistancePx
    } else {
        liveTopBarHeightPx.toFloat()
    }
    // 子分类栏的收起进度与「首页顶栏显示」设置同步：
    // 「仅搜索」/「始终显示」不收起分类栏；「仅标签」/「都收起」/「仅回顶显示」随顶栏收起。
    val liveSubBarCollapseDistancePx = when {
        !liveSubBarVisible -> 0f
        headerOffsetProvider != null -> if (liveHeaderCollapseTabs) headerCollapseDistancePx else 0f
        else -> if (liveHeaderCollapseTabs) liveTopBarHeightPx.toFloat() else 0f
    }
    // 「仅搜索」模式只收起搜索行、保留分类栏：分类栏跟随顶栏分类 Tab 上移搜索行高度。
    val liveSubBarFollowCollapseDistancePx = when {
        !liveSubBarVisible || !liveHeaderCollapseSearch || liveHeaderCollapseTabs -> 0f
        headerOffsetProvider != null -> headerCollapseDistancePx
        else -> liveTopBarHeightPx.toFloat()
    }
    val liveSubBarSearchRowHeightPx = if (headerOffsetProvider != null) {
        headerSearchRowHeightPx
    } else {
        liveTopBarRowHeightPx.toFloat()
    }

    // 顶部避让属于可滚动内容；视口保持全高，让卡片经过顶栏下方供模糊采样。
    // 避让值通过 provider 在内容 lambda 自己的重组作用域内读取，避免嵌入首页时整页逐帧重组。
    val liveContent: @Composable (() -> androidx.compose.ui.unit.Dp) -> Unit = { topPaddingProvider ->
        val topInset = topPaddingProvider()
        AdaptivePullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = viewModel::refresh,
            modifier = modifier.fillMaxSize().nestedScroll(bottomBarScrollConnection),
            indicatorTopInset = topInset,
        ) {
            LiveGridPagination(
                grid = liveGridState,
                enabled = scrollWorkActive && state.hasMore && !state.isLoading && !state.isLoadingMore &&
                    state.error == null && state.loadMoreError == null,
                nextPage = state.page + 1,
                onLoadMore = viewModel::loadMore,
            )
            LiveHomeContent(
                gridState = liveGridState,
                followRowState = followRowState,
                contentItems = state.contentItems,
                followItems = state.followItems,
                areaEntries = state.areaEntries,
                areaList = state.areaList,
                selectedAreaIndex = state.selectedAreaIndex,
                selectedParentAreaId = state.selectedParentAreaId,
                sortTags = state.sortTags,
                selectedSortType = state.selectedSortType,
                livingCount = state.livingCount,
                showFollowSection = accountIdentity.mid != null || state.followItems.isNotEmpty() || state.livingCount != null,
                followError = state.followError,
                isLoading = state.isLoading,
                showInitialSkeleton = !state.initialLoadComplete,
                showContentSkeleton = !state.contentLoadComplete,
                error = state.error,
                onRetry = viewModel::refresh,
                isLoadingMore = state.isLoadingMore,
                hasMore = state.hasMore,
                loadMoreError = state.loadMoreError,
                showFirstFrame = state.showFirstFrame,
                bottomPadding = gridBottomPadding,
                topPadding = topInset,
                subBarTopPadding = subBarTopPadding ?: topInset,
                subBarHorizontalPadding = subBarHorizontalPadding ?: 10.dp,
                showCategoryBar = liveSubBarVisible,
                headerOffsetProvider = liveHeaderOffsetProvider,
                headerCollapseDistancePx = liveSubBarCollapseDistancePx,
                subBarFollowCollapseDistancePx = liveSubBarFollowCollapseDistancePx,
                subBarSearchRowHeightPx = liveSubBarSearchRowHeightPx,
                liquidGlassEnabled = liveTabLiquidGlassEnabled,
                miuixBackdrop = liveBackdrop,
                gridBackdropModifier = liveBackdropSource?.modifier ?: Modifier,
                metrics = metrics,
                visualSpec = visualSpec,
                onLiveClick = onLiveClick,
                onUserClick = onUserClick,
                onAreaSelected = { index ->
                    // 加载中允许改选：reloadSelection 用 epoch 让旧结果失效，旧请求不会写回。
                    // 静默丢弃会让拖动松手后的选中被吞掉，指示器弹回旧分 Tab。
                    if (index != state.selectedAreaIndex) {
                        viewModel.selectHomeArea(index)
                    }
                },
                onToggleFirstFrame = viewModel::toggleShowFirstFrame,
                onAreaListClick = onAreaListClick,
                onMatchClick = onMatchClick,
                matchTarget = matchTarget,
                onSortTagSelected = { sort ->
                    if (!state.isLoading) {
                        viewModel.selectSortTag(sort)
                    }
                },
                onLoadMore = viewModel::loadMore,
                onAreaDetailClick = onAreaDetailClick,
                onFollowingClick = onFollowingClick,
                onLongPressCard = { card, bounds ->
                    actionCardBounds = bounds
                    actionCard = card
                },
                onFeedback = { card, source -> feedbackSource = source; feedbackCard = card },
            )
        }
    }
    val wallpaperVisible = LocalGlobalWallpaperBackdropVisible.current
    val wallpaperScrim = resolveGlobalWallpaperProtectiveColor(
        baseColor = AppSurfaceTokens.chromeBackground(),
        lightAlpha = 0.47f,
        darkAlpha = 0.56f,
    )
    // 全局壁纸根层已统一负责亮度压暗；直播页不再二次叠盖全屏暗罩，避免与首页其他标签产生亮度断层。
    val pageBackground = when {
        wallpaperVisible && embeddedInHome -> Modifier
        wallpaperVisible -> Modifier.sharedGlobalWallpaperBackground(Color.Transparent)
        else -> Modifier.background(palette.backgroundBrush())
    }
    if (embeddedInHome) {
        // 首页负责顶栏，直播内容与独立入口共用同一张壁纸。
        Box(Modifier.fillMaxSize().then(pageBackground)) {
            liveContent { contentTopPaddingState?.value ?: AppSpacingTokens.None }
        }
    } else {
        // 独立直播页的搜索胶囊只采样列表兄弟层，不能把顶栏录入自己的玻璃背景。
        val config = com.android.purebilibili.core.ui.LocalAppThemeConfig.current
        val searchBackdrop = if (config.liquidGlassEnabled) {
            com.android.purebilibili.core.ui.blur.rememberChromeBackdropSource(
                progressiveTopBlur = config.progressiveTopBlurEnabled && !config.headerBlurEnabled,
            )
        } else null
        val liveHeaderNestedScrollConnection = remember(
            liveHeaderCollapseEnabled,
            homeHeaderCollapseMode,
        ) {
            object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                override fun onPreScroll(
                    available: androidx.compose.ui.geometry.Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                ): androidx.compose.ui.geometry.Offset {
                    if (!liveHeaderCollapseEnabled ||
                        homeHeaderCollapseMode == com.android.purebilibili.core.store.HomeHeaderCollapseMode.SHOW_AT_TOP_ONLY
                    ) {
                        return androidx.compose.ui.geometry.Offset.Zero
                    }
                    if (source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput &&
                        available.y != 0f && liveTopBarHeightPx > 0
                    ) {
                        liveHeaderOffsetPx.floatValue = (
                            liveHeaderOffsetPx.floatValue + available.y
                            ).coerceIn(-liveTopBarHeightPx.toFloat(), 0f)
                    }
                    return androidx.compose.ui.geometry.Offset.Zero
                }

                override suspend fun onPreFling(
                    available: androidx.compose.ui.unit.Velocity,
                ): androidx.compose.ui.unit.Velocity {
                    if (!liveHeaderCollapseEnabled ||
                        homeHeaderCollapseMode == com.android.purebilibili.core.store.HomeHeaderCollapseMode.SHOW_AT_TOP_ONLY
                    ) {
                        return androidx.compose.ui.unit.Velocity.Zero
                    }
                    val maxCollapse = liveTopBarHeightPx.toFloat()
                    if (maxCollapse > 0f) {
                        val target = if (
                            liveHeaderOffsetPx.floatValue <= -maxCollapse * 0.35f ||
                            available.y < -250f
                        ) -maxCollapse else 0f
                        androidx.compose.animation.core.animate(
                            initialValue = liveHeaderOffsetPx.floatValue,
                            targetValue = target,
                            initialVelocity = 0f,
                        ) { value, _ ->
                            liveHeaderOffsetPx.floatValue = value
                        }
                    }
                    return androidx.compose.ui.unit.Velocity.Zero
                }
            }
        }
        // 切换顶栏显示模式或隐藏分类栏时复位收起进度，避免残留旧位移。
        LaunchedEffect(homeHeaderCollapseMode, liveSubBarVisible) {
            liveHeaderOffsetPx.floatValue = 0f
        }
        // 关闭收起时立即复位；「仅回顶显示」只在列表回到顶部时显示顶栏。
        LaunchedEffect(
            liveHeaderCollapseEnabled,
            liveHeaderCollapseSearch,
            liveHeaderCollapseTabs,
            homeHeaderCollapseMode,
            liveSubBarVisible,
            liveGridState,
            liveTopBarHeightPx,
        ) {
            if (!liveHeaderCollapseEnabled) {
                liveHeaderOffsetPx.floatValue = 0f
                return@LaunchedEffect
            }
            if (homeHeaderCollapseMode ==
                com.android.purebilibili.core.store.HomeHeaderCollapseMode.SHOW_AT_TOP_ONLY
            ) {
                snapshotFlow {
                    liveGridState.firstVisibleItemIndex == 0 &&
                        liveGridState.firstVisibleItemScrollOffset < 24
                }.collect { atTop ->
                    liveHeaderOffsetPx.floatValue = if (atTop) 0f else -liveTopBarHeightPx.toFloat()
                }
            }
        }
        ImmersiveAppScaffold(
            // 与首页/通用列表一致：滚动连接挂在 Scaffold 最外层，保证列表滚动一定能冒泡到顶栏收起逻辑。
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(liveHeaderNestedScrollConnection),
            containerColor = if (wallpaperVisible) Color.Transparent else palette.backgroundTop,
            topBarSurfaceColor = when {
                standaloneGlassActive -> Color.Transparent
                wallpaperVisible -> wallpaperScrim.copy(alpha = 0.24f)
                else -> palette.backgroundTop
            },
            wallpaperChrome = wallpaperVisible,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            blurContentReady = state.initialLoadComplete && state.contentLoadComplete,
            chromeBackdropSource = liveBackdropSource,
            topBarLiquidGlassOverride = standaloneGlassActive,
            // 整个顶栏（含底色/玻璃模糊层）一起上移，避免只移动内容导致顶部残留背景条。
            // 「仅标签」模式不收起头像/搜索行，只有「仅搜索」「都收起」「仅回顶显示」才收起。
            topBarModifier = Modifier.graphicsLayer {
                translationY = if (liveHeaderCollapseSearch) liveHeaderOffsetPx.floatValue else 0f
            },
            topBar = {
                Box(
                    Modifier
                        // onSizeChanged 必须放在 windowInsetsPadding 之前，否则测到的只是不含状态栏
                        // 安全区的内容高度，收起距离不足，头像/搜索栏会在状态栏区域残留一截。
                        .onSizeChanged { liveTopBarHeightPx = it.height }
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                        ),
                ) {
                    Box(Modifier.onSizeChanged { liveTopBarRowHeightPx = it.height }) {
                        LiveListHeader(
                            metrics = metrics,
                            user = user,
                            onAvatarClick = onAvatarClick,
                            showNavigationBack = showNavigationBack,
                            onBack = onBack,
                            onSearchClick = onSearchClick,
                            onAreaListClick = onAreaListClick,
                            searchBackdrop = liveBackdrop,
                            searchLiquidGlassEnabled = liveSearchLiquidGlassEnabled,
                            topLiquidGlassEnabled = liveTabLiquidGlassEnabled,
                            homeSettings = effectiveHomeSettings,
                        )
                    }
                }
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .then(pageBackground)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                // 列表不再整体平移（否则滚动 + 平移会双重位移）；顶栏只由自身图层滑出，
                // 分类栏占位由网格内的低开销图层位移补偿，避免滚动时每帧重排。
                Box(Modifier.fillMaxSize()) {
                    liveContent { padding.calculateTopPadding() }
                }
            }
        }
    }
    feedbackCard?.let { card ->
        LiveFeedbackDialog(
            card = card,
            source = feedbackSource,
            onSubmit = { reason -> viewModel.submitFeedback(card.roomId, reason) },
            onDismiss = { feedbackCard = null },
        )
    }
    actionCard?.let { card ->
        LiveCardActionMenu(
            card = card,
            anchorBounds = actionCardBounds,
            onDismiss = { actionCard = null },
            onBlock = { field ->
                actionCard = null
                editingBlockValue = field.prefill(card)
                editingBlockField = field
            },
            onSaveCover = { actionCard = null; coverToSave = card },
        )
    }
    editingBlockField?.let { field ->
        LiveBlockEditor(field, editingBlockValue, quick = true) {
            editingBlockField = null
            editingBlockValue = ""
        }
    }
    coverToSave?.let { card -> LiveCoverSaveDialog(card) { coverToSave = null } }

}

@Composable
internal fun LiveCardActionMenu(
    card: LiveRoomCardUiModel,
    anchorBounds: androidx.compose.ui.geometry.Rect?,
    onDismiss: () -> Unit,
    onBlock: (LiveBlockField) -> Unit,
    onSaveCover: () -> Unit,
) {
    // 玻璃菜单必须有真实卡片锚点；页面根部组合的隐藏锚点会落到右上角。
    AppDropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
        glassSource = null,
        glassAnchorBounds = anchorBounds,
    ) {
        LiveBlockField.entries
            .filter { it.prefill(card).isNotBlank() }
            .forEach { field ->
                AppDropdownMenuItem(
                    text = { AppText(stringResource(field.actionLabel)) },
                    onClick = { onDismiss(); onBlock(field) },
                )
            }
        AppDropdownMenuItem(
            text = { AppText(stringResource(R.string.w12_live_save_cover)) },
            onClick = { onDismiss(); onSaveCover() },
        )
    }
}

private const val LIVE_HOME_CATEGORY_KEY = "live_categories"

@Composable
internal fun LiveHomeContent(
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    followRowState: androidx.compose.foundation.lazy.LazyListState,
    contentItems: List<LiveRoomItem>,
    followItems: List<LiveRoomItem>,
    areaEntries: List<com.android.purebilibili.data.model.response.LiveFeedAreaEntry>,
    areaList: List<LiveAreaParent>,
    selectedAreaIndex: Int,
    selectedParentAreaId: Int,
    sortTags: List<com.android.purebilibili.data.model.response.LiveSecondSortTag>,
    selectedSortType: String?,
    livingCount: Int?,
    showFollowSection: Boolean,
    followError: String?,
    isLoading: Boolean,
    showInitialSkeleton: Boolean,
    showContentSkeleton: Boolean,
    error: String?,
    onRetry: () -> Unit,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    loadMoreError: String?,
    showFirstFrame: Boolean,
    bottomPadding: androidx.compose.ui.unit.Dp,
    topPadding: androidx.compose.ui.unit.Dp,
    subBarTopPadding: androidx.compose.ui.unit.Dp = topPadding,
    subBarHorizontalPadding: androidx.compose.ui.unit.Dp = 10.dp,
    /** 「隐藏首页分类栏」开启时为 false：不渲染子分类栏，也不为它预留列表顶部空间。 */
    showCategoryBar: Boolean = true,
    headerOffsetProvider: () -> Float = { 0f },
    headerCollapseDistancePx: Float = 0f,
    subBarFollowCollapseDistancePx: Float = 0f,
    subBarSearchRowHeightPx: Float = 0f,
    liquidGlassEnabled: Boolean = true,
    miuixBackdrop: top.yukonga.miuix.kmp.blur.Backdrop? = null,
    gridBackdropModifier: Modifier = Modifier,
    metrics: LiveBiliPaiHomeMetrics,
    visualSpec: LiveVisualSpec,
    onLiveClick: (Long, String, String) -> Unit,
    onUserClick: (Long) -> Unit,
    onAreaSelected: (Int) -> Unit,
    onToggleFirstFrame: () -> Unit,
    onAreaListClick: () -> Unit,
    onMatchClick: () -> Unit,
    matchTarget: BiliPaiNavKey.Web? = null,
    onSortTagSelected: (String?) -> Unit,
    onLoadMore: () -> Unit,
    onAreaDetailClick: (Int, Int, String) -> Unit,
    onFollowingClick: () -> Unit,
    onLongPressCard: (LiveRoomCardUiModel, androidx.compose.ui.geometry.Rect) -> Unit = { _, _ -> },
    onFeedback: (LiveRoomCardUiModel, com.android.purebilibili.core.ui.components.AppGlassMenuSource) -> Unit = { _, _ -> },
) {
    val skeletonAnimationGate = com.android.purebilibili.core.ui.rememberDecorativeAnimationGate(
        respectComponentMotion = false,
    )
    val skeletonVisible = showInitialSkeleton || (isLoading && contentItems.isEmpty())
    val window = androidx.compose.ui.platform.LocalWindowInfo.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val livePalette = rememberLiveChromePalette()
    var categoryBarHeightPx by remember { mutableIntStateOf(0) }
    val categoryBarHeightDp = with(density) { categoryBarHeightPx.toDp() }
    // 分类栏与首页顶栏共用同一份收起进度：上滑随顶栏滑出，下拉 / 回顶滑回。
    val revealFractionState = remember(headerOffsetProvider, headerCollapseDistancePx) {
        derivedStateOf {
            resolvePopularSubBarRevealFraction(
                headerOffsetPx = headerOffsetProvider(),
                collapseDistancePx = headerCollapseDistancePx,
            )
        }
    }
    Box(Modifier.fillMaxSize().then(skeletonAnimationGate.modifier)) {
        val skeletonLayout = if (skeletonVisible) {
            with(androidx.compose.ui.platform.LocalDensity.current) {
                rememberLiveSkeletonLayout(window.containerSize.width.toDp(), window.containerSize.height.toDp(), metrics)
            }
        } else LiveSkeletonLayout(0)
        val skeletonColor = com.android.purebilibili.core.ui.skeleton.rememberContentSkeletonBlockColor(
            com.android.purebilibili.core.ui.skeleton.rememberSkeletonSweepState(
                animated = (showInitialSkeleton || showContentSkeleton) && skeletonAnimationGate.active,
            ),
        )
        Box(modifier = Modifier.fillMaxSize().then(gridBackdropModifier)) {
        LazyVerticalGrid(
            columns = LiveRoomGridCells(),
            state = gridState,
            // 分类栏占位固定，收起进度只在绘制阶段补偿位移，避免滚动时逐帧重组/重排列表。
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = if (showCategoryBar) {
                        -categoryBarHeightPx.toFloat() * (1f - revealFractionState.value)
                    } else {
                        0f
                    }
                },
            contentPadding = PaddingValues(
                start = metrics.gridOuterPaddingDp.dp,
                end = metrics.gridOuterPaddingDp.dp,
                top = topPadding + (if (showCategoryBar) categoryBarHeightDp else 0.dp) +
                    AppSpacingTokens.ExtraSmall,
                bottom = maxOf(bottomPadding, 100.dp)
            ),
            horizontalArrangement = Arrangement.spacedBy(metrics.gridItemSpacingDp.dp),
            verticalArrangement = Arrangement.spacedBy(metrics.gridVerticalSpacingDp.dp)
        ) {
            if (showInitialSkeleton) {
                liveHomeHeaderSkeletonItems(showFollowSection, metrics, skeletonColor)
                liveRoomSkeletonItems(skeletonLayout.cardCount, metrics, skeletonColor)
                return@LazyVerticalGrid
            }
            if (showFollowSection) {
                item(key = "live_follow_header", contentType = "live_follow_header", span = { GridItemSpan(maxLineSpan) }) {
                    LiveFollowHeader(
                        livingCount = livingCount,
                        onActionClick = onFollowingClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (isLoading && followItems.isEmpty() && livingCount != 0 && followError == null) {
                    liveFollowAvatarsSkeletonItem(metrics, skeletonColor)
                }
                if (followItems.isNotEmpty()) item(key = "live_follow_avatars", span = { GridItemSpan(maxLineSpan) }) {
                    LiveFollowAvatarRow(
                        items = followItems,
                        listState = followRowState,
                        metrics = metrics,
                        onLiveClick = onLiveClick,
                        onUserClick = onUserClick,
                        onFollowingClick = onFollowingClick,
                        showMore = (livingCount ?: 0) > followItems.size,
                    )
                }
            }
            if (showFollowSection && followError != null) item(key = "live_follow_error", span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AppText(followError, modifier = Modifier.weight(1f), color = rememberLiveChromePalette().secondaryText)
                    AppTextButton(onClick = onRetry) { AppText(stringResource(R.string.common_retry)) }
                }
            }
            when {
                isLoading && contentItems.isEmpty() -> {
                    liveRoomSkeletonItems(skeletonLayout.cardCount, metrics, skeletonColor)
                }
                error != null && contentItems.isEmpty() -> item(
                    key = "live_error_state",
                    contentType = "live_error_state",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    LiveListErrorState(error, onRetry)
                }
                contentItems.isEmpty() -> item(
                    key = "live_empty_state",
                    contentType = "live_empty_state",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    EmptyState(
                        message = if (isLiveHomeFollowedTab(selectedAreaIndex)) {
                            stringResource(R.string.sm_live_follow_offline)
                        } else {
                            stringResource(R.string.sm_live_no_content)
                        },
                        visualSpec = visualSpec
                    )
                }
                else -> {
                    items(
                        items = contentItems,
                        key = { it.roomId },
                        contentType = { "live_room_card" },
                    ) { item ->
                        val model = remember(item, showFirstFrame) {
                            item.toLiveRoomCardUiModel(showFirstFrame)
                        }
                        LiveRoomCard(
                            model = model,
                            enableSharedCoverTransition = true,
                            onClick = { onLiveClick(item.roomId, item.title, item.uname) },
                            onLongPress = { bounds ->
                                onLongPressCard(model, bounds)
                            },
                            onFeedback = { source -> onFeedback(model, source) },
                        )
                    }
                }
            }
            if (hasMore && !isLoading && error == null) {
                item(
                    key = LIVE_GRID_LOAD_MORE_KEY,
                    contentType = "live_load_more",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    LiveHomeLoadMoreFooter(
                        isLoadingMore = isLoadingMore,
                        contentCount = contentItems.size,
                        hasMore = hasMore,
                        error = loadMoreError,
                        autoLoad = false,
                        onLoadMore = onLoadMore,
                    )
                }
            }
        }
        }
        if (!showInitialSkeleton && showCategoryBar) {
            // 顶部分类栏固定在列表上方，与首页顶栏共用收起进度：上滑滑出、下拉滑回。
            val barBackground = if (LocalGlobalWallpaperBackdropVisible.current || liquidGlassEnabled) {
                Color.Transparent
            } else {
                livePalette.backgroundTop
            }
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = subBarTopPadding)
                    .graphicsLayer {
                        translationY = resolvePopularSubBarTranslationYPx(
                            revealFraction = revealFractionState.value,
                            subBarTopPx = subBarTopPadding.toPx(),
                            subBarHeightPx = categoryBarHeightPx.toFloat(),
                        ) + resolvePopularSubBarFollowHeaderOffsetPx(
                            headerOffsetPx = headerOffsetProvider(),
                            collapseDistancePx = subBarFollowCollapseDistancePx,
                            headerRowHeightPx = subBarSearchRowHeightPx,
                        )
                    }
                    .onSizeChanged { categoryBarHeightPx = it.height }
                    .background(barBackground)
                    .padding(horizontal = subBarHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(metrics.cardSpaceDp.dp),
            ) {
                LiveAreaHomeChipRow(
                    areaEntries = resolveLiveHomeAreaEntries(areaEntries, areaList),
                    selectedAreaIndex = selectedAreaIndex,
                    showFirstFrame = showFirstFrame,
                    onAreaSelected = onAreaSelected,
                    onToggleFirstFrame = onToggleFirstFrame,
                    onAreaListClick = onAreaListClick,
                    onMatchClick = onMatchClick,
                    matchTarget = matchTarget,
                    liquidGlassEnabled = liquidGlassEnabled,
                    miuixBackdrop = miuixBackdrop,
                )
                if (selectedParentAreaId > 0 && sortTags.isNotEmpty()) {
                    LiveSortTagChipRow(
                        tags = sortTags,
                        selectedSortType = selectedSortType,
                        onSortTagSelected = onSortTagSelected,
                        liquidGlassEnabled = liquidGlassEnabled,
                        miuixBackdrop = miuixBackdrop,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveListHeader(
    metrics: LiveBiliPaiHomeMetrics,
    user: com.android.purebilibili.feature.home.UserState,
    onAvatarClick: () -> Unit,
    showNavigationBack: Boolean,
    onBack: () -> Unit,
    onSearchClick: () -> Unit,
    onAreaListClick: () -> Unit,
    searchBackdrop: top.yukonga.miuix.kmp.blur.Backdrop? = null,
    searchLiquidGlassEnabled: Boolean = true,
    topLiquidGlassEnabled: Boolean = true,
    homeSettings: com.android.purebilibili.core.store.HomeSettings? = null,
) = NavigationControlMotionGroup {
    val palette = rememberLiveChromePalette()
    val topChromePolicy = rememberAppTopChromePolicy()
    val compactChrome = topChromePolicy.compactChromeSpec
    val presetStyle = remember(topChromePolicy, homeSettings?.topTabLabelMode) {
        resolveHomeTopPresetStyle(topChromePolicy, homeSettings?.topTabLabelMode ?: 2)
    }
    val searchField = if (LocalGlobalWallpaperBackdropVisible.current) {
        resolveGlobalWallpaperProtectiveColor(palette.searchField, lightAlpha = 0.64f, darkAlpha = 0.72f)
    } else palette.searchField
    val searchShape = AppShapes.container(ContainerLevel.Pill)
    val search = rememberSystemWindowNavigationControl(BiliPaiNavKey.LiveSearch, searchShape, onSearchClick)
    val areas = rememberSystemWindowNavigationControl(BiliPaiNavKey.LiveArea, CircleShape, onAreaListClick)
    // 与首页顶栏头像/右侧按钮一致：开启顶栏液态玻璃时使用同一套浮动玻璃外壳与采样源。
    val topActionGlassModifier = if (topLiquidGlassEnabled && searchBackdrop != null) {
        Modifier.biliPaiFloatingDockShell(
            backdrop = searchBackdrop,
            containerColor = AppSurfaceTokens.surfaceContainerHigh(),
            pressProgress = 0f,
            shape = CircleShape,
            enabled = true,
            lensIntensity = resolveFloatingDockGeometryScale(48f),
        )
    } else Modifier
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = presetStyle.searchRowHorizontalPadding,
                vertical = AppSpacingTokens.Small,
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacingTokens.Small)
        ) {
            if (showNavigationBack) {
                AppSurface(
                    onClick = onBack,
                    color = Color.Transparent,
                    shape = CircleShape,
                    modifier = Modifier.size(AppSpacingTokens.TripleExtraLarge).then(topActionGlassModifier)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AppIcon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                            tint = palette.primaryText
                        )
                    }
                }
            } else {
                // 头像在玻璃与原生主题中共用账号来源和尺寸，材质由顶栏容器负责。
                val avatar = if (user.isLogin) {
                    rememberSystemWindowNavigationControl(BiliPaiNavKey.Profile, CircleShape, onAvatarClick)
                } else null
                AppSurface(
                    onClick = avatar?.onClick ?: onAvatarClick,
                    color = Color.Transparent,
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp).then(topActionGlassModifier),
                ) {
                    com.android.purebilibili.feature.home.components.HomeTopAvatarContent(
                        user = user,
                        shape = CircleShape,
                        fallbackBackgroundColor = palette.surface,
                        modifier = Modifier.padding(4.dp).then(avatar?.modifier ?: Modifier),
                    )
                }
            }
            // 中间槽位弹性占位，胶囊本身限制宽度；手机、窄分屏会按可用宽度收缩。
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (searchLiquidGlassEnabled) {
                    com.android.purebilibili.feature.home.components.BottomBarMatchedReusableLiquidDock(
                        shape = searchShape,
                        modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth(),
                        backdrop = searchBackdrop,
                        reuseEnabled = true,
                        materialEnabled = searchLiquidGlassEnabled,
                        elasticFeedbackEnabled = true,
                        useNeutralLiquidContainer = true,
                        shellLensIntensity = com.android.purebilibili.feature.home.components
                            .resolveFloatingDockGeometryScale(compactChrome.primaryHeightDp.toFloat()),
                        captureShellForContent = false,
                    ) { liquidChromeActive ->
                        // 玻璃外壳拥有材质；关闭时保留原生 Surface 的颜色、形状与点击行为。
                        LiveHeaderSearchPill(
                            onClick = search.onClick,
                            shape = searchShape,
                            height = compactChrome.primaryHeightDp.dp,
                            inputHorizontalPadding = compactChrome.inputHorizontalPaddingDp.dp,
                            containerColor = if (liquidChromeActive) Color.Transparent else searchField,
                            modifier = Modifier.fillMaxWidth().then(search.modifier),
                            palette = palette,
                        )
                    }
                } else {
                    // 跟随首页搜索玻璃设置：关闭时使用普通原生胶囊，不启用液态玻璃外壳。
                    LiveHeaderSearchPill(
                        onClick = search.onClick,
                        shape = searchShape,
                        height = compactChrome.primaryHeightDp.dp,
                        inputHorizontalPadding = compactChrome.inputHorizontalPaddingDp.dp,
                        containerColor = searchField,
                        modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth().then(search.modifier),
                        palette = palette,
                    )
                }
            }
            // 关注直播入口收敛到页内「已关注」分类与关注主播行，头部不再重复；
            // 分区入口使用诚实的分区图标，不再用关注主播头像伪装。
            val allAreasDesc = stringResource(R.string.sm_live_all_areas)
            AppSurface(
                onClick = areas.onClick,
                color = Color.Transparent,
                shape = CircleShape,
                modifier = Modifier
                    .size(AppSpacingTokens.TripleExtraLarge)
                    .then(areas.modifier)
                    .then(topActionGlassModifier)
                    .semantics { contentDescription = allAreasDesc }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AppIcon(
                        imageVector = Icons.Outlined.Apps,
                        contentDescription = null,
                        tint = palette.primaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveHeaderSearchPill(
    onClick: () -> Unit,
    shape: androidx.compose.ui.graphics.Shape,
    height: androidx.compose.ui.unit.Dp,
    inputHorizontalPadding: androidx.compose.ui.unit.Dp,
    containerColor: Color,
    modifier: Modifier = Modifier,
    palette: LiveChromePalette,
) {
    AppSurface(
        onClick = onClick,
        color = containerColor,
        shape = shape,
        modifier = modifier.height(height),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = inputHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = palette.secondaryText,
            )
            Spacer(Modifier.width(AppSpacingTokens.Medium))
            AppText(
                text = stringResource(R.string.sm_live_search_hint),
                color = palette.secondaryText,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LiveFollowHeader(
    livingCount: Int?,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) = NavigationControlMotionGroup {
    val palette = rememberLiveChromePalette()
    val following = rememberSystemWindowNavigationControl(
        BiliPaiNavKey.LiveFollowing, AppShapes.container(ContainerLevel.Card), onActionClick,
    )
    val myFollowLabel = stringResource(R.string.sm_live_my_follow)
    val streamingSuffixLabel = stringResource(R.string.sm_live_streaming_count_suffix)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppText(
            text = androidx.compose.ui.text.buildAnnotatedString {
                append(myFollowLabel)
                pushStyle(androidx.compose.ui.text.SpanStyle(color = palette.accentStrong))
                append(livingCount?.toString() ?: "—")
                pop()
                pushStyle(androidx.compose.ui.text.SpanStyle(color = palette.secondaryText))
                append(streamingSuffixLabel)
                pop()
            },
            modifier = Modifier.weight(1f).then(rememberSystemWindowControlNeighborModifier()),
            color = palette.primaryText,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(
            modifier = following.modifier.clickable(onClick = following.onClick).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                text = stringResource(R.string.sm_live_see_more),
                color = palette.secondaryText,
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.width(AppSpacingTokens.ExtraSmall))
            AppText(
                text = ">",
                color = palette.secondaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun LiveFollowAvatarRow(
    items: List<LiveRoomItem>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    metrics: LiveBiliPaiHomeMetrics,
    onLiveClick: (Long, String, String) -> Unit,
    onUserClick: (Long) -> Unit,
    onFollowingClick: () -> Unit,
    showMore: Boolean,
) = NavigationControlMotionGroup {
    val palette = rememberLiveChromePalette()
    LazyRow(state = listState) {
        items(items, key = { it.roomId }, contentType = { "followed_live_anchor" }) { item ->
            val room = rememberSystemWindowNavigationControl(
                BiliPaiNavKey.Live(roomId = item.roomId.toString(), title = item.title, uname = item.uname),
                AppShapes.container(ContainerLevel.Card),
            ) {
                onLiveClick(item.roomId, item.title, item.uname)
            }
            Column(
                modifier = Modifier
                    .width(metrics.followItemExtentDp.dp)
                    .then(room.modifier)
                    .onSecondaryClick { if (item.uid > 0) onUserClick(item.uid) }
                    .appCombinedClickable(
                        onClick = room.onClick,
                        onLongClick = { if (item.uid > 0) onUserClick(item.uid) },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size((metrics.followAvatarSizeDp + 4).dp)
                            .then(if (item.liveStatus == 1) Modifier.border(1.5.dp, palette.accentStrong, CircleShape) else Modifier)
                            .padding(2.dp)
                    ) {
                        PageAwareAsyncImage(
                            model = item.face.ifBlank { item.cover },
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(palette.surface)
                        )
                    }
                    if (item.liveStatus == 1) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                                .background(palette.accentStrong, CircleShape)
                                .border(1.5.dp, palette.backgroundTop, CircleShape)
                                .padding(5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            com.android.purebilibili.core.ui.components.PlaybackBarsIndicator(
                                isPlaying = true,
                                color = Color.White,
                                contentDescription = stringResource(R.string.sm_live_is_live_desc),
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                AppText(
                    text = item.uname,
                    color = palette.primaryText,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (showMore) {
            item(key = "more_following") {
                val moreFollowDesc = stringResource(R.string.sm_live_more_follow_desc)
                val following = rememberSystemWindowNavigationControl(BiliPaiNavKey.LiveFollowing, CircleShape, onFollowingClick)
                AppIconButton(onClick = following.onClick, modifier = Modifier.size(48.dp).then(following.modifier)) {
                    AppText(">", modifier = Modifier.semantics { contentDescription = moreFollowDesc })
                }
            }
        }
    }
}

@Composable
private fun LiveAreaHomeChipRow(
    areaEntries: List<com.android.purebilibili.data.model.response.LiveFeedAreaEntry>,
    selectedAreaIndex: Int,
    showFirstFrame: Boolean,
    onAreaSelected: (Int) -> Unit,
    onToggleFirstFrame: () -> Unit,
    onAreaListClick: () -> Unit,
    onMatchClick: () -> Unit,
    matchTarget: BiliPaiNavKey.Web?,
    liquidGlassEnabled: Boolean = true,
    miuixBackdrop: top.yukonga.miuix.kmp.blur.Backdrop? = null,
) = NavigationControlMotionGroup {
    val recommendLabel = stringResource(R.string.sm_live_tab_recommend)
    val categoryOptions = remember(areaEntries, recommendLabel) {
        buildList {
            add(AppSegmentOption(LIVE_HOME_RECOMMEND_INDEX, recommendLabel))
            areaEntries.forEachIndexed { index, entry ->
                add(
                    AppSegmentOption(
                        value = resolveLiveHomeSelectedIndexForArea(index),
                        label = entry.title,
                    ),
                )
            }
        }
    }
    val selectedCategory = selectedAreaIndex
    val allAreas = rememberSystemWindowNavigationControl(BiliPaiNavKey.LiveArea, CircleShape, onAreaListClick)
    val matches = rememberSystemWindowNavigationControl(matchTarget, CircleShape, onMatchClick)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (liquidGlassEnabled) {
            AppThemeAdaptiveTabRow(
                role = com.android.purebilibili.core.ui.components.AppTabRowRole.SECONDARY,
                centerContent = false,
                options = categoryOptions,
                selectedValue = selectedCategory,
                onSelectionChange = onAreaSelected,
                scrollable = true,
                minTabWidth = 40.dp,
                liquidGlassLabelHorizontalPadding = 4.dp,
                // 直播分类长短差异明显，玻璃指示器显式随标签宽度变化；
                // 标签集合异步更新时仍平滑调整槽宽，关闭玻璃后沿用原生标签布局。
                liquidGlassAdaptIndicatorToLabel = true,
                liquidGlassAnimateLabelWidthChanges = true,
                liquidGlassEnabledOverride = liquidGlassEnabled,
                miuixBackdrop = miuixBackdrop,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
        } else {
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(categoryOptions, key = { it.value }) { option ->
                    LiveHomeSelectableChip(
                        label = option.label,
                        selected = option.value == selectedCategory,
                        onClick = { onAreaSelected(option.value) },
                    )
                }
            }
        }
        AppIconButton(
            onClick = onToggleFirstFrame,
            modifier = Modifier.size(48.dp).then(rememberSystemWindowControlNeighborModifier()),
        ) {
            AppIcon(
                imageVector = if (showFirstFrame) {
                    LiveFirstFrameIcon
                } else {
                    Icons.Filled.Image
                },
                contentDescription = stringResource(if (showFirstFrame) R.string.sm_live_show_cover else R.string.sm_live_show_first_frame),
                modifier = Modifier.size(18.dp),
            )
        }
        AppIconButton(
            onClick = matches.onClick,
            modifier = Modifier.size(48.dp).then(matches.modifier),
        ) {
            AppIcon(
                imageVector = Icons.Filled.Gamepad,
                contentDescription = stringResource(R.string.sm_live_game_events),
                modifier = Modifier.size(16.dp),
            )
        }
        AppIconButton(
            onClick = allAreas.onClick,
            modifier = Modifier.size(48.dp).then(allAreas.modifier),
        ) {
            AppIcon(
                imageVector = Icons.Filled.Widgets,
                contentDescription = stringResource(R.string.sm_live_all_tags),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
internal fun LiveSortTagChipRow(
    tags: List<com.android.purebilibili.data.model.response.LiveSecondSortTag>,
    selectedSortType: String?,
    onSortTagSelected: (String?) -> Unit,
    liquidGlassEnabled: Boolean = true,
    miuixBackdrop: top.yukonga.miuix.kmp.blur.Backdrop? = null,
) {
    if (tags.isEmpty()) return
    val options = remember(tags) {
        tags.map { tag ->
            AppSegmentOption(
                value = tag.sortType,
                label = tag.name.ifBlank { tag.sortType },
            )
        }
    }
    val selectedValue = selectedSortType
        ?.takeIf { selected -> options.any { it.value == selected } }
        ?: options.first().value
    if (liquidGlassEnabled) {
        AppThemeAdaptiveTabRow(
            // 排序标签与分类共用玻璃动态宽度策略，原生分支保留自身布局。
            liquidGlassAdaptIndicatorToLabel = true,
            liquidGlassAnimateLabelWidthChanges = true,
            liquidGlassEnabledOverride = liquidGlassEnabled,
            miuixBackdrop = miuixBackdrop,
            role = com.android.purebilibili.core.ui.components.AppTabRowRole.FILTER,
            centerContent = false,
            compactMiuixWhenTwoOptions = false,
            options = options,
            selectedValue = selectedValue,
            onSelectionChange = { onSortTagSelected(it.takeIf(String::isNotBlank)) },
            scrollable = true,
            minTabWidth = 40.dp,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(options, key = { it.value }) { option ->
                LiveHomeSelectableChip(
                    label = option.label,
                    selected = selectedValue == option.value,
                    onClick = { onSortTagSelected(option.value.takeIf(String::isNotBlank)) },
                    compact = true,
                )
            }
        }
    }
}

@Composable
internal fun LiveHomeLoadMoreFooter(
    isLoadingMore: Boolean,
    contentCount: Int,
    hasMore: Boolean,
    error: String?,
    autoLoad: Boolean = true,
    onLoadMore: () -> Unit,
) {
    // 自行观察视口的列表关闭 autoLoad，避免预组合页脚时提前触发请求。
    LaunchedEffect(contentCount, isLoadingMore, hasMore, error, autoLoad) {
        if (autoLoad && hasMore && !isLoadingMore && error == null) {
            onLoadMore()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacingTokens.Medium),
        contentAlignment = Alignment.Center,
    ) {
        if (error != null) {
            AppOutlinedButton(onClick = onLoadMore) {
                AppText(stringResource(R.string.sm_live_error_retry, error))
            }
        } else {
            // 空闲时保留单行占位，加载状态切换不改变列表底部高度。
            AppText(
                text = if (isLoadingMore) stringResource(R.string.sm_live_loading_more) else " ",
                style = MaterialTheme.typography.bodySmall,
                color = AppContentColors.secondaryText(),
            )
        }
    }
}

@Composable
private fun LiveListErrorState(
    message: String,
    onRetry: () -> Unit
) {
    val palette = rememberLiveChromePalette()
    Column(
        modifier = Modifier.fillMaxWidth().height(240.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AppText(
            text = message,
            color = palette.primaryText,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(AppSpacingTokens.Medium))
        AppOutlinedButton(onClick = onRetry) {
            AppText(stringResource(R.string.common_retry))
        }
    }
}

@Composable
private fun EmptyState(
    message: String,
    visualSpec: LiveVisualSpec,
) {
    val palette = rememberLiveChromePalette()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacingTokens.DoubleExtraLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacingTokens.Medium)
    ) {
        Box(
            modifier = Modifier
                .size(visualSpec.emptyStateContainerSizeDp.dp)
                .clip(CircleShape)
                .background(palette.surfaceMuted),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                imageVector = Icons.Outlined.NotificationsNone,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(visualSpec.emptyStateIconSizeDp.dp)
            )
        }
        AppText(
            text = message,
            color = palette.secondaryText,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
    }
}

private fun LiveRoomItem.toLiveRoomCardUiModel(preferFirstFrame: Boolean) = LiveRoomCardUiModel(
    roomId = roomId,
    title = title,
    coverUrl = resolvedCover(preferFirstFrame).ifBlank { face },
    hostName = uname,
    viewerCount = online,
    viewerText = viewerText,
    areaName = areaName,
    feedback = feedback,
)
