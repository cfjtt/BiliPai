package com.android.purebilibili.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import com.android.purebilibili.core.store.HomeCoverDisplayStrategy

/** 默认全局视频卡片封面比例（16:10）。 */
internal const val DEFAULT_VIDEO_CARD_COVER_ASPECT_RATIO = 16f / 10f

/** Selected video-cover ratio shared by global video cards (both grid and horizontal lists).
 * Poster, article and collection artwork keep their explicit content-specific ratios.
 */
internal val LocalVideoCardCoverAspectRatio = compositionLocalOf { DEFAULT_VIDEO_CARD_COVER_ASPECT_RATIO }

/** Selected global cover display strategy (fill / fit / blur backdrop / letterbox).
 * 由导航根节点按设置注入，卡片与封面请求策略共同读取，保证展示方式与 CDN 参数一致。
 */
internal val LocalHomeCoverDisplayStrategy = compositionLocalOf { HomeCoverDisplayStrategy.AUTO }

@Composable
@ReadOnlyComposable
internal fun videoCardCoverAspectRatio(): Float = LocalVideoCardCoverAspectRatio.current

@Composable
@ReadOnlyComposable
internal fun homeCoverDisplayStrategy(): HomeCoverDisplayStrategy = LocalHomeCoverDisplayStrategy.current
