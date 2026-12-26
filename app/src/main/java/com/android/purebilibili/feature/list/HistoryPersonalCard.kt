package com.android.purebilibili.feature.list

import com.android.purebilibili.core.ui.components.VideoStatusBadges
import com.android.purebilibili.core.ui.components.wallpaperAwareMediaCardBackground
import com.android.purebilibili.core.ui.AppContentColors

import com.android.purebilibili.feature.home.components.cards.videoEntryPrewarm
import com.android.purebilibili.feature.personal.PersonalMediaCardFrame
import com.android.purebilibili.feature.personal.rememberPersonalCardVideoTransition
import coil3.request.crossfade

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import com.android.purebilibili.core.ui.components.appCombinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.android.purebilibili.R
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.ui.components.PageAwareAsyncImage
import coil3.request.ImageRequest
import com.android.purebilibili.core.ui.AppShapes
import com.android.purebilibili.core.ui.AppSpacingTokens
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.core.ui.ContainerLevel
import com.android.purebilibili.core.ui.FeedTitleHierarchy
import com.android.purebilibili.core.ui.LocalAnimatedVisibilityScope
import com.android.purebilibili.core.ui.LocalSharedTransitionScope
import com.android.purebilibili.core.ui.MediaContrastPalette
import com.android.purebilibili.core.ui.components.AppWindowAction
import com.android.purebilibili.core.ui.components.AppWindowActionMenu
import com.android.purebilibili.core.ui.components.AppIcon
import com.android.purebilibili.core.ui.components.AppIconButton
import com.android.purebilibili.core.ui.components.AppLinearProgressIndicator
import com.android.purebilibili.core.ui.LocalUpBadgeVisibility
import com.android.purebilibili.core.ui.components.AppText
import com.android.purebilibili.core.ui.components.UpBadgeName
import com.android.purebilibili.core.util.LocalizedFormatUtils
import com.android.purebilibili.core.ui.feedContentTypography
import com.android.purebilibili.core.ui.skeleton.ContentSkeletonBlock
import com.android.purebilibili.core.ui.skeleton.rememberContentSkeletonBlockColor
import com.android.purebilibili.core.ui.skeleton.rememberContentSkeletonPulseState
import com.android.purebilibili.core.ui.transition.LocalVideoCardSharedElementSourceRoute
import com.android.purebilibili.core.ui.transition.LocalVideoSharedTransitionSpeedSettings
import com.android.purebilibili.core.ui.transition.VideoCardSourceChromeSnapshot
import com.android.purebilibili.core.ui.transition.VideoCardSourceCoverPresentation
import com.android.purebilibili.core.ui.transition.VideoCardSourceLayout
import com.android.purebilibili.core.ui.transition.rememberNativeVideoCardSnapshotController
import com.android.purebilibili.core.ui.transition.resolveVideoCardSharedTransitionMotionSpec
import com.android.purebilibili.core.ui.transition.shouldUseVideoCardShellSharedBounds
import com.android.purebilibili.core.ui.transition.withMeasuredCoverDecodeSize
import com.android.purebilibili.core.util.CardPositionManager
import com.android.purebilibili.core.util.FormatUtils
import com.android.purebilibili.data.model.response.HistoryBusiness
import com.android.purebilibili.data.model.response.HistoryItem
import com.android.purebilibili.core.ui.videoCardCoverAspectRatio
import com.android.purebilibili.feature.home.HomeCoverRequestSpec
import com.android.purebilibili.feature.home.components.cards.HomeCardCoverImage
import com.android.purebilibili.feature.home.components.cards.resolveVideoCardCoverOverlayTextShadow
import com.android.purebilibili.feature.home.components.cards.HorizontalVideoCardFrame
import com.android.purebilibili.feature.home.homeCoverBackdrop
import com.android.purebilibili.feature.home.homeCoverContentScale
import com.android.purebilibili.feature.home.resolveHomeCoverRequestSpec
import com.android.purebilibili.feature.plugin.rememberSponsorFeedBadgeLabel
import com.android.purebilibili.feature.personal.PersonalCardSelectMask
import com.android.purebilibili.core.store.HomeCoverDisplayStrategy
import com.android.purebilibili.core.ui.LocalHomeCoverDisplayStrategy
import com.android.purebilibili.core.util.localizedString

/**
 * 历史记录卡片封面跟随「首页与动态 → 视频卡片」全局封面比例设置
 * （16:10 / 4:3 / 16:9），4:3 档与首页、收藏一致优先使用官方 cover43 封面。
 */

/** 历史横卡封面宽度上限与相关推荐透明横卡一致（140dp）。 */
internal const val HISTORY_CARD_COVER_MAX_WIDTH_DP = 140f

/**
 * 历史卡片封面请求：沿用相关推荐的尺寸估算与裁切策略，
 * 16:10 下 AUTO 追加 `_1c` 居中裁切铺满；4:3 下优先官方 cover43 并完整显示；
 * 其他展示策略按设置完整显示并补齐背景。
 */
internal fun resolveHistoryCardCoverRequestSpec(
    screenWidthDp: Int,
    density: Float,
    strategy: HomeCoverDisplayStrategy,
    stacked: Boolean = false,
    coverAspectRatio: Float,
): HomeCoverRequestSpec = resolveHomeCoverRequestSpec(
    cardWidthDp = (screenWidthDp * if (stacked) 0.5f else 0.42f).coerceAtLeast(120f),
    density = density,
    useLowQualityCover = false,
    coverAspectRatio = coverAspectRatio,
    strategy = strategy,
)

internal fun resolveHistoryKindLabel(business: HistoryBusiness): String = when (business) {
    HistoryBusiness.ARCHIVE -> localizedString(R.string.w13_video, "视频")
    HistoryBusiness.PGC -> localizedString(R.string.w13_bangumi, "番剧")
    HistoryBusiness.CHEESE -> localizedString(R.string.w13_classroom, "课堂")
    HistoryBusiness.LIVE -> localizedString(R.string.w13_live, "直播")
    HistoryBusiness.ARTICLE -> localizedString(R.string.w13_article, "专栏")
    HistoryBusiness.UNKNOWN -> localizedString(R.string.w13_unknown, "未知")
}

internal fun resolveHistoryProgressLabel(progress: Int, duration: Int): String =
    com.android.purebilibili.data.model.resolveHistoryProgressLabel(progress, duration)

/** 收藏和稍后再看的统计位置跟随首页封面统计设置。 */
internal enum class PersonalCardPlaybackStatPlacement { HIDDEN, INFO, COVER }

internal fun resolvePersonalCardPlaybackStatPlacement(
    enabled: Boolean,
    compactOnCover: Boolean,
): PersonalCardPlaybackStatPlacement = when {
    !enabled -> PersonalCardPlaybackStatPlacement.HIDDEN
    compactOnCover -> PersonalCardPlaybackStatPlacement.COVER
    else -> PersonalCardPlaybackStatPlacement.INFO
}

internal fun canAddHistoryToWatchLater(item: HistoryItem): Boolean =
    item.business == HistoryBusiness.ARCHIVE && item.videoItem.id > 0L

@Composable
internal fun HistoryPersonalCardSkeleton(
    modifier: Modifier = Modifier,
    blockColor: (() -> Color)? = null,
    stacked: Boolean = false,
) {
    val gateModifier: Modifier
    val color: () -> Color
    if (blockColor != null) {
        gateModifier = Modifier
        color = blockColor
    } else {
        val animationGate = com.android.purebilibili.core.ui.rememberDecorativeAnimationGate(
            respectComponentMotion = false,
        )
        gateModifier = animationGate.modifier
        color = rememberContentSkeletonBlockColor(rememberContentSkeletonPulseState(animated = animationGate.active))
    }
    val blockShape = AppShapes.container(ContainerLevel.Card)
    val coverAspectRatio = videoCardCoverAspectRatio()

    HorizontalVideoCardFrame(
        stacked = stacked,
        fillInfoHeight = !stacked,
        coverAspectRatio = coverAspectRatio,
        horizontalCoverMaxWidthDp = HISTORY_CARD_COVER_MAX_WIDTH_DP,
        modifier = modifier.then(gateModifier)
            .fillMaxWidth(),
        coverContent = {
            ContentSkeletonBlock(
                color = color,
                shape = blockShape,
                modifier = Modifier.fillMaxSize(),
            )
        },
        infoContent = {
            ContentSkeletonBlock(
                color = color,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(16.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            ContentSkeletonBlock(
                color = color,
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(16.dp),
            )
        },
        supportingContent = {
            ContentSkeletonBlock(
                color = color,
                modifier = Modifier.fillMaxWidth(0.68f).height(12.dp),
            )
            ContentSkeletonBlock(
                color = color,
                modifier = Modifier.fillMaxWidth(0.48f).height(12.dp),
            )
        },
        trailingContent = {
            ContentSkeletonBlock(
                color = color,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 2.dp).size(17.dp),
            )
        },
    )
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun HistoryPersonalCard(
    item: HistoryItem,
    selected: Boolean,
    batchMode: Boolean,
    transitionEnabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onUpClick: (() -> Unit)?,
    onAddToWatchLater: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    stacked: Boolean = false,
    matchRowHeight: Boolean = false,
    deleteActionLabel: String = "删除记录",
    @StringRes deleteActionLabelRes: Int? = null,
) {
    val lfmtContext = androidx.compose.ui.platform.LocalContext.current
    val video = item.videoItem
    // 历史/收藏搜索等入口共用此卡：稳定可见后预热详情、播放地址与首段码流。
    val entryPrewarmModifier = modifier.videoEntryPrewarm(
        bvid = video.bvid,
        aid = video.aid,
        cid = video.cid,
        enabled = !batchMode,
    )
    val context = LocalContext.current
    val sponsorStatusLabel = rememberSponsorFeedBadgeLabel(video.bvid)
    val coverShape = AppShapes.mediaCardShape()
    val containerTarget = if (batchMode) null else resolveHistoryCardContainerTarget(item)
    val usesVideoTransition = !batchMode && containerTarget == null && item.business != HistoryBusiness.ARTICLE
    val transition = rememberPersonalCardVideoTransition(
        bvid = video.bvid,
        transitionEnabled = transitionEnabled && usesVideoTransition,
        clipShape = coverShape,
        stacked = stacked,
    )
    val progressState = remember(item.progress, video.duration, video.view_at) {
        resolveVideoDisplayProgressState(
            serverProgressSec = item.progress,
            durationSec = video.duration,
            viewAt = video.view_at,
        )
    }
    val coverStrategy = LocalHomeCoverDisplayStrategy.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val coverAspectRatio = videoCardCoverAspectRatio()
    val coverBaseUrl = com.android.purebilibili.feature.home.rememberPersonalCardCoverUrl(
        video = video,
        coverAspectRatio = coverAspectRatio,
    )
    val stationaryCoverUrl = remember(
        coverBaseUrl,
        configuration.screenWidthDp,
        density.density,
        coverStrategy,
        stacked,
        coverAspectRatio,
    ) {
        val normalized = FormatUtils.fixImageUrl(coverBaseUrl)
        if (normalized.isBlank()) {
            normalized
        } else {
            resolveHistoryCardCoverRequestSpec(
                screenWidthDp = configuration.screenWidthDp,
                density = density.density,
                strategy = coverStrategy,
                stacked = stacked,
                coverAspectRatio = coverAspectRatio,
            ).resolveUrl(normalized)
        }
    }
    var lastCoverUrl by remember(video.bvid, video.id) { mutableStateOf<String?>(null) }
    val placeholderCoverUrl = lastCoverUrl?.takeIf { it != stationaryCoverUrl }
    LaunchedEffect(stationaryCoverUrl) {
        if (stationaryCoverUrl.isNotBlank()) lastCoverUrl = stationaryCoverUrl
    }
    val stationaryCoverRequest = remember(stationaryCoverUrl) {
        ImageRequest.Builder(context)
            .data(stationaryCoverUrl)
            .apply { placeholderCoverUrl?.let { placeholderMemoryCacheKey(it) } }
            .crossfade(false)
            .memoryCacheKey(stationaryCoverUrl)
            .diskCacheKey(stationaryCoverUrl)
            .build()
    }
    val legacyTriggerClick = {
        if (transitionEnabled && usesVideoTransition) {
            transition.recordPosition(
                bvid = video.bvid,
                stacked = stacked,
                sourceCornerDp = 12,
                chrome = VideoCardSourceChromeSnapshot(
                    title = video.title,
                    ownerName = video.owner.name.takeIf { it.isNotBlank() }
                        ?: context.getString(if (item.business == HistoryBusiness.PGC) R.string.w9u_history_kind_pgc else R.string.w9u_unknown_author),
                    ownerFaceUrl = video.owner.face,
                    durationText = resolveHistoryProgressLabel(progressState.progressSec, video.duration),
                    infoPresentation = com.android.purebilibili.core.ui.transition
                        .resolveVideoCardSourceInfoPresentation(
                            publishTimeText = LocalizedFormatUtils.formatHistoryViewTime(lfmtContext, video.view_at),
                            showStatsInInfo = false,
                            ownerBeforePublish = true,
                            showOverflowMenu = !batchMode,
                        ),
                    coverPresentation = VideoCardSourceCoverPresentation(
                        usePersonalCoverMetadata = true,
                        showDurationOnCover = true,
                        showHistoryProgressBar = progressState.showProgressBar,
                        historyProgressFraction = progressState.progressFraction,
                    ),
                    coverUrl = stationaryCoverUrl,
                    coverCacheKey = stationaryCoverUrl,
                ),
                onClick = onClick,
            )
        } else {
            onClick()
        }
    }

    val contentContainer = containerTarget?.let {
        com.android.purebilibili.core.ui.rememberNativeCardContainerTransition(
            target = it,
            onClick = legacyTriggerClick,
            enabled = transitionEnabled,
        )
    }
    val triggerClick = contentContainer?.onClick ?: legacyTriggerClick

    val coverOverlayTextStyle = remember {
        TextStyle(shadow = resolveVideoCardCoverOverlayTextShadow())
    }
    val contentTypography = com.android.purebilibili.feature.home.components.cards.horizontalVideoCardTypography()
    val owner = video.owner.name.takeIf { it.isNotBlank() }
        ?: stringResource(if (item.business == HistoryBusiness.PGC) R.string.w9u_history_kind_pgc else R.string.w9u_unknown_author)
    val viewedAt = LocalizedFormatUtils.formatHistoryViewTime(lfmtContext, video.view_at)
    val titleMaxLines = com.android.purebilibili.core.ui.videoCardTitleMaxLines()
    val actionContent: (@Composable () -> Unit)? = if (batchMode) null else {
        {
            val visitUpLabel = stringResource(R.string.w9u_visit_up)
            val addWatchLaterLabel = stringResource(R.string.w9u_add_watch_later)
            val resolvedDeleteLabel = deleteActionLabelRes?.let { stringResource(it) }
                ?: if (deleteActionLabel == "删除记录") stringResource(R.string.w9u_delete_record) else deleteActionLabel
            Box(
                modifier = Modifier.width(15.dp).height(29.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppWindowActionMenu(
                    groups = listOf(
                        buildList {
                            if (onUpClick != null) {
                                add(AppWindowAction(
                                    label = visitUpLabel,
                                    icon = Icons.Outlined.PersonOutline,
                                    onClick = onUpClick,
                                ))
                            }
                            if (onAddToWatchLater != null) {
                                add(AppWindowAction(
                                    label = addWatchLaterLabel,
                                    icon = Icons.Outlined.WatchLater,
                                    onClick = onAddToWatchLater,
                                ))
                            }
                        },
                        listOf(
                            AppWindowAction(
                                label = resolvedDeleteLabel,
                                icon = Icons.Outlined.DeleteOutline,
                                iconTint = AppContentColors.error(),
                                onClick = onDelete,
                            ),
                        ),
                    ),
                    modifier = Modifier.fillMaxSize(),
                    // 菜单源使用紧凑锚点；可见字形由外层
                    // 严格叠放在锚点右下角，绕开 IconButton 内容居中/裁切的内部布局。
                    anchorModifier = Modifier.fillMaxSize(),
                ) {
                    Spacer(Modifier)
                }
                AppIcon(
                    Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.w9u_history_actions_cd),
                    tint = AppContentColors.secondaryText(),
                    modifier = Modifier
                        // 字形与作者/时间行竖直居中，右侧留白与搜索发现列表一致。
                        .offset(x = 2.dp)
                        .size(17.dp),
                )
            }
        }
    }
    if (stacked) {
        PersonalMediaCardFrame(
            stacked = true,
            stackedSupportingContentAtBottom = matchRowHeight,
            supportingTrailingAlignment = Alignment.CenterVertically,
            selected = selected,
            coverAspectRatio = coverAspectRatio,
            modifier = entryPrewarmModifier
                .then(contentContainer?.modifier ?: transition.shellModifier)
                .then(transition.bounds.cardModifier),
            nativeSnapshotModifier = transition.nativeCardSnapshot.modifier,
            coverOverlayModifier = transition.nativeCardSnapshot.coverOverlayModifier,
            coverModifier = transition.bounds.coverModifier,
            headlineContent = {
                AppText(text = video.title, style = contentTypography.title, maxLines = titleMaxLines, overflow = com.android.purebilibili.core.ui.videoCardTitleOverflow())
            },
            supportingContent = {
                HistoryOwnerMetadata(
                    ownerName = owner,
                    ownerFaceUrl = video.owner.face,
                    viewedAt = viewedAt,
                    nameStyle = contentTypography.author,
                )
            },
            coverContent = {
                HomeCardCoverImage(
                    model = stationaryCoverRequest,
                    contentDescription = null,
                    contentScale = homeCoverContentScale(
                        com.android.purebilibili.core.ui.videoCardCoverAspectRatio()
                    ),
                    backdrop = homeCoverBackdrop(
                        com.android.purebilibili.core.ui.videoCardCoverAspectRatio()
                    ),
                    modifier = Modifier.fillMaxSize(),
                    dimInDarkTheme = true,
                )
            },
            coverOverlayContent = {
                VideoStatusBadges(
                    labels = video.statusLabels + listOfNotNull(sponsorStatusLabel),
                    modifier = Modifier.align(Alignment.TopEnd).padding(AppSpacingTokens.ExtraSmall),
                )
                HistoryCoverMetadata(
                    progressText = resolveHistoryProgressLabel(progressState.progressSec, video.duration),
                    textStyle = contentTypography.coverBadge.merge(coverOverlayTextStyle),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(
                        start = 6.dp,
                        end = 6.dp,
                        bottom = if (progressState.showProgressBar) 10.dp else 6.dp,
                    ),
                )
                if (progressState.showProgressBar) {
                    AppLinearProgressIndicator(progress = { progressState.progressFraction },
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth())
                }
                PersonalCardSelectMask(selected = selected)
            },
            trailingContent = actionContent?.let { action -> { action() } },
            onClick = triggerClick,
            onLongClick = onLongClick,
        )
        return
    }

    HorizontalVideoCardFrame(
        fillInfoHeight = true,
        coverAspectRatio = coverAspectRatio,
        horizontalCoverMaxWidthDp = HISTORY_CARD_COVER_MAX_WIDTH_DP,
        modifier = entryPrewarmModifier
            .fillMaxWidth()
            .then(contentContainer?.modifier ?: transition.shellModifier)
            .clip(coverShape)
            .then(transition.nativeCardSnapshot.modifier)
            .wallpaperAwareMediaCardBackground(AppSurfaceTokens.cardContainer(), coverShape)
            .appCombinedClickable(
                onClick = triggerClick,
                onLongClick = onLongClick,
            )
            .then(transition.bounds.cardModifier),
        coverModifier = transition.bounds.coverModifier,
        coverOverlayModifier = transition.nativeCardSnapshot.coverOverlayModifier,
        coverContent = {
            HomeCardCoverImage(
                dimInDarkTheme = true,
                model = stationaryCoverRequest,
                contentDescription = video.title,
                contentScale = homeCoverContentScale(
                    com.android.purebilibili.core.ui.videoCardCoverAspectRatio()
                ),
                backdrop = homeCoverBackdrop(
                    com.android.purebilibili.core.ui.videoCardCoverAspectRatio()
                ),
                modifier = Modifier.fillMaxSize(),
            )
        },
        coverOverlayContent = {
            VideoStatusBadges(
                labels = video.statusLabels + listOfNotNull(sponsorStatusLabel),
                modifier = Modifier.align(Alignment.TopEnd).padding(AppSpacingTokens.ExtraSmall),
            )
            HistoryCoverMetadata(
                progressText = resolveHistoryProgressLabel(progressState.progressSec, video.duration),
                textStyle = feedContentTypography().coverBadge
                    .copy(fontWeight = FontWeight.Medium)
                    .merge(coverOverlayTextStyle),
                modifier = Modifier.align(Alignment.BottomEnd).padding(
                    start = 6.dp,
                    end = 6.dp,
                    bottom = if (progressState.showProgressBar) 10.dp else 8.dp,
                ),
            )
            if (progressState.showProgressBar) {
                AppLinearProgressIndicator(
                    progress = { progressState.progressFraction },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                )
            }
            PersonalCardSelectMask(selected = selected)
        },
        infoContent = {
            AppText(
                text = video.title,
                modifier = Modifier.fillMaxWidth(),
                style = contentTypography.title,
                maxLines = titleMaxLines,
                overflow = com.android.purebilibili.core.ui.videoCardTitleOverflow(),
                tapToCopyEnabled = false,
            )
        },
        supportingContent = {
            HistoryOwnerMetadata(
                ownerName = owner,
                ownerFaceUrl = video.owner.face,
                viewedAt = viewedAt,
                nameStyle = contentTypography.author,
            )
        },
        trailingContent = actionContent?.let { action -> { action() } },
    )
}

@Composable
private fun HistoryOwnerMetadata(
    ownerName: String,
    ownerFaceUrl: String,
    viewedAt: String,
    nameStyle: TextStyle,
) {
    val showAvatar = LocalUpBadgeVisibility.current.showAvatars && ownerFaceUrl.isNotBlank()
    com.android.purebilibili.core.ui.components.OwnerNameTimeRow(
        modifier = Modifier.fillMaxWidth(),
        spacing = 4.dp,
        minTimeWidth = 56.dp,
        name = {
            UpBadgeName(
                name = ownerName,
                nameStyle = nameStyle,
                nameColor = AppContentColors.secondaryText(),
                spacing = 2.dp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
                leadingContent = if (showAvatar) {
                    { PersonalCardOwnerFace(ownerFaceUrl) }
                } else {
                    null
                },
            )
        },
        time = {
            if (viewedAt.isNotBlank()) {
                AppText(
                    text = viewedAt,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppContentColors.secondaryText(),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    tapToCopyEnabled = false,
                )
            }
        },
    )
}

@Composable
private fun HistoryCoverMetadata(
    progressText: String,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    AppText(
        text = progressText,
        modifier = modifier,
        color = MediaContrastPalette.Foreground,
        style = textStyle,
        maxLines = 1,
        tapToCopyEnabled = false,
    )
}

@Composable
internal fun PersonalCardOwnerFace(faceUrl: String) {
    val context = LocalContext.current
    val request = remember(faceUrl) {
        ImageRequest.Builder(context)
            .data(FormatUtils.fixImageUrl(faceUrl))
            .crossfade(false)
            .build()
    }
    PageAwareAsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}
