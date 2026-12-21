package com.android.purebilibili.feature.home.components.cards

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.android.purebilibili.core.ui.feedContentTypography

/** Cover duration: white text + layered soft shadow, matching home feed overlay (no capsule, no scrim). */
@Composable
internal fun VideoCardCoverDurationText(
    text: String,
    modifier: Modifier = Modifier,
) {
    VideoCardCoverShadowText(
        text = text,
        style = feedContentTypography().coverBadge.copy(fontWeight = FontWeight.Medium),
        modifier = modifier,
    )
}
