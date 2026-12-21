package com.android.purebilibili.feature.home.components.cards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow

/**
 * 封面叠字单层阴影：供未接入两层柔影的列表复用（历史 / 空间 / 动态 / 搜索等），
 * 比原来的 0.55 / 3.2px 更实，保证没有遮罩时浅色封面上依然可读。
 */
internal fun resolveVideoCardCoverOverlayTextShadow(): Shadow {
    return Shadow(
        color = Color.Black.copy(alpha = 0.84f),
        offset = Offset(0f, 1.4f),
        blurRadius = 5.5f,
    )
}
