package com.android.purebilibili.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 冷启动首屏缓存命中、后台仍在刷新时，搜索框下方的一条细渐变流光：
 * 不占位、不打断阅读，刷新结束自动淡出；失败由首页现有错误提示接管。
 */
@Composable
internal fun HomeStartupRefreshLine(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(220)),
        modifier = modifier,
    ) {
        val primary = MaterialTheme.colorScheme.primary
        val transition = rememberInfiniteTransition(label = "startupRefreshLine")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase",
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp),
        ) {
            val width = size.width
            if (width <= 0f) return@Canvas
            drawRect(color = primary.copy(alpha = 0.08f))
            val segment = width * 0.38f
            val start = -segment + (width + segment) * phase
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0f to Color.Transparent,
                        0.5f to primary.copy(alpha = 0.90f),
                        1f to Color.Transparent,
                    ),
                    startX = start,
                    endX = start + segment,
                ),
                topLeft = Offset(start, 0f),
                size = Size(segment, size.height),
            )
        }
    }
}
