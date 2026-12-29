package com.android.purebilibili.feature.home

import androidx.compose.ui.res.stringResource
import com.android.purebilibili.R
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.purebilibili.core.ui.AppSpacingTokens
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.core.ui.ContainerLevel
import com.android.purebilibili.core.ui.animation.MaybeDissolvableVideoCard
import com.android.purebilibili.core.ui.blur.LocalAppGlassContainer
import com.android.purebilibili.core.ui.components.AppIcon
import com.android.purebilibili.core.ui.components.AppText
import com.android.purebilibili.core.ui.components.appActionClickable
import top.yukonga.miuix.kmp.blur.Backdrop

/** 听视频横条的变化只更新撤销胶囊的底部避让。 */
@Composable
internal fun HomeRefreshUndoHost(
    undoVisible: Boolean,
    undoDismissed: Boolean,
    refreshNewItemsKey: Long,
    homeListBottomPadding: Dp,
    oldContentLocatorVisible: Boolean,
    backdrop: Backdrop?,
    onUndo: () -> Unit,
    onUndoDismiss: () -> Unit,
) {
    val nowPlayingBarOverlayVisible by com.android.purebilibili.feature.audio.player
        .AudioNowPlayingSession.barOverlayVisible
        .collectAsStateWithLifecycle()
    HomeRefreshUndoOverlay(
        undoVisible = undoVisible,
        undoDismissed = undoDismissed,
        nowPlayingBarOverlayVisible = nowPlayingBarOverlayVisible,
        refreshNewItemsKey = refreshNewItemsKey,
        homeListBottomPadding = homeListBottomPadding,
        oldContentLocatorVisible = oldContentLocatorVisible,
        backdrop = backdrop,
        onUndo = onUndo,
        onUndoDismiss = onUndoDismiss,
    )
}

@Composable
private fun HomeRefreshUndoOverlay(
    undoVisible: Boolean,
    undoDismissed: Boolean,
    nowPlayingBarOverlayVisible: Boolean,
    refreshNewItemsKey: Long,
    homeListBottomPadding: Dp,
    oldContentLocatorVisible: Boolean,
    backdrop: Backdrop?,
    onUndo: () -> Unit,
    onUndoDismiss: () -> Unit,
) {
    val overlayMotionSpec = remember { resolveHomeOverlayMotionSpec() }
    //  与「定位上次刷新」胶囊共用同一底部锚点：跟随听视频横条上浮，且在定位胶囊
    //  可见时再抬一个胶囊位（胶囊高约 36dp + 8dp 间距），避免两者互相遮挡。
    var undoDissolving by remember(refreshNewItemsKey) { mutableStateOf(false) }
    val undoPillBottomPadding = homeListBottomPadding + AppSpacingTokens.Medium +
        120.dp +
        (if (nowPlayingBarOverlayVisible) 76.dp else 0.dp) +
        (if (oldContentLocatorVisible) 52.dp else 0.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(95f),
        contentAlignment = Alignment.BottomEnd
    ) {
        AnimatedVisibility(
            visible = (undoVisible || undoDissolving) && !undoDismissed,
            enter = fadeIn(animationSpec = tween(overlayMotionSpec.undoFabFadeDurationMillis)) + slideInVertically(
                animationSpec = tween(overlayMotionSpec.undoFabSlideDurationMillis),
                initialOffsetY = { it }
            ),
            exit = if (undoDismissed) androidx.compose.animation.ExitTransition.None else
                fadeOut(animationSpec = tween(overlayMotionSpec.undoFabFadeDurationMillis)) + slideOutVertically(
                    animationSpec = tween(overlayMotionSpec.undoFabSlideDurationMillis),
                    targetOffsetY = { it }
                ),
            modifier = Modifier.padding(
                end = AppSpacingTokens.Large,
                bottom = undoPillBottomPadding,
            )
        ) {
            MaybeDissolvableVideoCard(
                isDissolving = undoDissolving,
                onDissolveComplete = {
                    undoDissolving = false
                    onUndoDismiss()
                },
                cardId = "undo-refresh-$refreshNewItemsKey",
                preset = com.android.purebilibili.core.ui.animation.DissolveAnimationPreset.TELEGRAM_FAST,
                collapseAfterDissolve = false,
                publishGlobalDissolveState = false,
                keepInvisibleAfterDissolve = true,
            ) {
                com.android.purebilibili.feature.home.components.HomeOverlayPillButton(
                    backdrop = backdrop,
                    onClick = { if (!undoDissolving) onUndo() },
                    modifier = Modifier.pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                        }
                    },
                ) {
                    AppText(
                        text = "⟲",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(AppSpacingTokens.ExtraSmall))
                    AppText(
                        text = stringResource(R.string.w8h_undo_refresh),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(AppSpacingTokens.ExtraSmall))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .appActionClickable(enabled = !undoDissolving) { undoDissolving = true },
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        AppIcon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.w8h_close),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
