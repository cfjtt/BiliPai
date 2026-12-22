package com.android.purebilibili.feature.video.screen

import com.android.purebilibili.data.model.response.Dimension
import com.android.purebilibili.data.model.response.Page
import com.android.purebilibili.data.model.response.ViewInfo
import com.android.purebilibili.feature.video.state.resolvePlayerDisplayedVideoAspectRatio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PhoneInlineVideoAspectRatioFallbackTest {
    @Test
    fun fallbackAspectRatioAppliesBeforeDetailInfoArrives() {
        // 详情尚未返回：4:3 视频应立即按 4:3 占位，而不是先按 16:9 黑屏再跳变。
        assertEquals(
            4f / 3f,
            resolvePhoneInlineVideoAspectRatio(
                info = null,
                bvid = "video-a",
                cid = 1,
                fallbackAspectRatio = 4f / 3f,
            ),
            0.001f,
        )
        // 其它视频的详情尺寸不能当作当前视频的比例。
        val otherInfo = ViewInfo(bvid = "video-b", cid = 1, dimension = Dimension(1920, 1080))
        assertEquals(
            4f / 3f,
            resolvePhoneInlineVideoAspectRatio(
                info = otherInfo,
                bvid = "video-a",
                cid = 1,
                fallbackAspectRatio = 4f / 3f,
            ),
            0.001f,
        )
        // 分 P 缺少尺寸时同样回退到兜底比例。
        val multiPageInfo = ViewInfo(
            bvid = "video-a",
            cid = 1,
            dimension = Dimension(1920, 1080),
            pages = listOf(Page(cid = 1), Page(cid = 2)),
        )
        assertEquals(
            4f / 3f,
            resolvePhoneInlineVideoAspectRatio(
                info = multiPageInfo,
                bvid = "video-a",
                cid = 2,
                fallbackAspectRatio = 4f / 3f,
            ),
            0.001f,
        )
    }

    @Test
    fun detailDimensionStillWinsOverFallback() {
        val info = ViewInfo(bvid = "video-a", cid = 1, dimension = Dimension(1440, 1080))
        assertEquals(
            4f / 3f,
            resolvePhoneInlineVideoAspectRatio(info, "video-a", 1, fallbackAspectRatio = 16f / 9f),
            0.001f,
        )
    }

    @Test
    fun verticalAndUltraWideFallbacksKeepExistingSixteenNineFrame() {
        assertEquals(
            PHONE_DETAIL_VIDEO_ASPECT_RATIO,
            resolvePhoneInlineVideoAspectRatio(null, "video-a", 1, fallbackAspectRatio = 9f / 16f),
            0.001f,
        )
        assertEquals(
            PHONE_DETAIL_VIDEO_ASPECT_RATIO,
            resolvePhoneInlineVideoAspectRatio(null, "video-a", 1, fallbackAspectRatio = 21f / 9f),
            0.001f,
        )
        assertEquals(
            PHONE_DETAIL_VIDEO_ASPECT_RATIO,
            resolvePhoneInlineVideoAspectRatio(null, "video-a", 1, fallbackAspectRatio = 0f),
            0.001f,
        )
    }

    @Test
    fun fallbackPrefersPlayerTrackThenApiDimensionThenDashStream() {
        assertEquals(
            4f / 3f,
            resolvePhoneInlineVideoFallbackAspectRatio(
                playerVideoAspectRatio = 4f / 3f,
                apiDimension = 1920 to 1080,
                dashVideoDimensions = listOf(1280 to 720),
            )!!,
            0.001f,
        )
        assertEquals(
            3f / 4f,
            resolvePhoneInlineVideoFallbackAspectRatio(
                playerVideoAspectRatio = 0f,
                apiDimension = 1080 to 1440,
                dashVideoDimensions = listOf(1280 to 720),
            )!!,
            0.001f,
        )
        assertEquals(
            16f / 9f,
            resolvePhoneInlineVideoFallbackAspectRatio(
                playerVideoAspectRatio = 0f,
                apiDimension = null,
                dashVideoDimensions = listOf(0 to 0, 1280 to 720),
            )!!,
            0.001f,
        )
        assertNull(
            resolvePhoneInlineVideoFallbackAspectRatio(
                playerVideoAspectRatio = 0f,
                apiDimension = null,
                dashVideoDimensions = listOf(0 to 720),
            )
        )
    }

    @Test
    fun playerTrackAspectHonorsPixelRatioAndUnappliedRotation() {
        assertEquals(
            4f / 3f,
            resolvePlayerDisplayedVideoAspectRatio(1440, 1080, 1f, 0)!!,
            0.001f,
        )
        assertEquals(
            4f / 3f,
            resolvePlayerDisplayedVideoAspectRatio(1080, 1080, 4f / 3f, 0)!!,
            0.001f,
        )
        // 未应用到 Surface 的 90 度旋转需要取倒数：1920x1080 旋转后按竖屏比例占位。
        assertEquals(
            9f / 16f,
            resolvePlayerDisplayedVideoAspectRatio(1920, 1080, 1f, 90)!!,
            0.001f,
        )
        assertNull(resolvePlayerDisplayedVideoAspectRatio(0, 1920))
    }
}
