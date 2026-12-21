package com.android.purebilibili.feature.home.components.cards

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.ui.MediaContrastPalette
import com.android.purebilibili.core.ui.components.AppText

/** 叠字外扩柔光：去掉底部遮罩后靠它让白字贴合封面又保持可读。 */
private const val COVER_OVERLAY_HALO_ALPHA = 0.46f
private val COVER_OVERLAY_HALO_BLUR = 9.dp
/** 叠字紧贴暗影：保证字边缘在浅色封面上依然清晰。 */
private const val COVER_OVERLAY_CORE_ALPHA = 0.92f
private val COVER_OVERLAY_CORE_BLUR = 1.6.dp
private val COVER_OVERLAY_CORE_OFFSET_Y = 0.7.dp

/**
 * 封面叠字（播放量 / 弹幕 / 时长）：两层文字叠画，底层大范围柔光晕 + 顶层紧贴暗影。
 * 不使用整条渐变遮罩，文字像印在封面上而不是盖了一层黑色蒙版。
 */
@Composable
internal fun VideoCardCoverShadowText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = MediaContrastPalette.Foreground,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    softWrap: Boolean = false,
) {
    val density = LocalDensity.current
    val haloStyle = remember(style, density) {
        style.copy(
            shadow = Shadow(
                color = Color.Black.copy(alpha = COVER_OVERLAY_HALO_ALPHA),
                offset = Offset.Zero,
                blurRadius = with(density) { COVER_OVERLAY_HALO_BLUR.toPx() },
            )
        )
    }
    val coreStyle = remember(style, density) {
        style.copy(
            shadow = Shadow(
                color = Color.Black.copy(alpha = COVER_OVERLAY_CORE_ALPHA),
                offset = Offset(0f, with(density) { COVER_OVERLAY_CORE_OFFSET_Y.toPx() }),
                blurRadius = with(density) { COVER_OVERLAY_CORE_BLUR.toPx() },
            )
        )
    }
    Box(modifier = modifier) {
        AppText(
            text = text,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            textAlign = textAlign,
            style = haloStyle,
            maxLines = maxLines,
            softWrap = softWrap,
            tapToCopyEnabled = false,
        )
        AppText(
            text = text,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            textAlign = textAlign,
            style = coreStyle,
            maxLines = maxLines,
            softWrap = softWrap,
            tapToCopyEnabled = false,
        )
    }
}
