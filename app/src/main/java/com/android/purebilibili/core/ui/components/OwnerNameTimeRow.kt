package com.android.purebilibili.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 作者名与时间同一行：作者名左对齐、时间右对齐；
 * 宽度不足时优先完整显示作者名，时间先占用剩余宽度并在必要时省略。
 */
@Composable
internal fun OwnerNameTimeRow(
    name: @Composable () -> Unit,
    time: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 4.dp,
    minTimeWidth: Dp = 56.dp,
) {
    Layout(
        content = {
            // 用固有宽度测量作者名，避免内部 weight 把整行撑满，从而让时间只拿到剩余空间。
            Box(modifier = Modifier.width(IntrinsicSize.Max)) { name() }
            Box { time() }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val totalWidth = constraints.maxWidth
        val spacingPx = spacing.roundToPx()
        val minTimePx = minTimeWidth.roundToPx().coerceAtMost(totalWidth)
        // 时间最多占 minTimeWidth（短时间按自然宽度），其余宽度优先给作者名。
        val timePlaceable = measurables[1].measure(
            Constraints(
                minWidth = 0,
                maxWidth = minTimePx,
                minHeight = 0,
                maxHeight = constraints.maxHeight,
            )
        )
        val nameMaxWidth = (totalWidth - spacingPx - timePlaceable.width).coerceAtLeast(0)
        val namePlaceable = measurables[0].measure(
            Constraints(
                minWidth = 0,
                maxWidth = nameMaxWidth,
                minHeight = 0,
                maxHeight = constraints.maxHeight,
            )
        )
        val height = maxOf(namePlaceable.height, timePlaceable.height)
        layout(totalWidth, height) {
            namePlaceable.placeRelative(0, (height - namePlaceable.height) / 2)
            timePlaceable.placeRelative(totalWidth - timePlaceable.width, (height - timePlaceable.height) / 2)
        }
    }
}
