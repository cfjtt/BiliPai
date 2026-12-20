package com.android.purebilibili.feature.home

import com.android.purebilibili.core.store.HomeCoverDisplayStrategy
import com.android.purebilibili.data.model.response.VideoItem
import com.android.purebilibili.feature.home.components.cards.resolveVideoCardCoverCacheKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeCoverRequestPolicyTest {

    @Test
    fun `preload source uses the displayed cover identity and sized URL`() {
        val video = VideoItem(bvid = "BV1cover", pic = "https://i0.hdslb.com/bfs/archive/cover.jpg")
        val spec = HomeCoverRequestSpec(640, 400)
        val source = resolveHomeCoverImageSource(video, false, spec)

        assertEquals("${video.pic}@640w_400h.webp", source.url)
        assertEquals(resolveVideoCardCoverCacheKey(video, false, spec), source.cacheKey)
        assertTrue(source.cacheKey.endsWith("full_640x400"))
    }

    @Test
    fun `changing decode size or quality cannot reuse a differently sized cover`() {
        val video = VideoItem(bvid = "BV1cover", pic = "https://i0.hdslb.com/bfs/archive/cover.jpg")
        val normal = resolveHomeCoverImageSource(video, false, HomeCoverRequestSpec(640, 400))
        val larger = resolveHomeCoverImageSource(video, false, HomeCoverRequestSpec(960, 600))
        val saver = resolveHomeCoverImageSource(video, true, HomeCoverRequestSpec(240, 150))

        assertTrue(normal.cacheKey != larger.cacheKey)
        assertTrue(normal.cacheKey != saver.cacheKey)
        assertTrue(normal.url != larger.url)
        assertTrue(normal.url != saver.url)
    }

    @Test
    fun `normal cover selects a tier sufficient for displayed device pixels`() {
        val spec = resolveHomeCoverRequestSpec(
            cardWidthDp = 180f,
            density = 3f,
            useLowQualityCover = false,
            coverAspectRatio = HOME_FEED_BILIPAI_COVER_ASPECT_RATIO,
        )

        assertEquals(544, spec.widthPx)
        assertEquals(340, spec.heightPx)
        assertTrue(spec.crop)
        assertTrue(spec.preferOfficial43.not())
        assertEquals("fill_544x340", spec.cacheKeySuffix)
    }

    @Test
    fun `narrow columns avoid oversized covers and small resizes share a bucket`() {
        val ratio = HOME_FEED_BILIPAI_COVER_ASPECT_RATIO
        assertEquals(HomeCoverRequestSpec(192, 120, crop = true), resolveHomeCoverRequestSpec(64f, 3f, false, ratio))
        assertEquals(
            resolveHomeCoverRequestSpec(179f, 3f, false, ratio),
            resolveHomeCoverRequestSpec(180f, 3f, false, ratio),
        )
        assertTrue(resolveHomeCoverRequestSpec(182f, 3f, false, ratio).widthPx >= 546)
    }

    @Test
    fun `large cover clamps to largest tier instead of requesting original`() {
        val spec = resolveHomeCoverRequestSpec(
            cardWidthDp = 600f,
            density = 3f,
            useLowQualityCover = false,
            coverAspectRatio = HOME_FEED_BILIPAI_COVER_ASPECT_RATIO,
        )

        assertEquals(1280, spec.widthPx)
        assertTrue(spec.resolveUrl("https://i0.hdslb.com/bfs/archive/cover.jpg").endsWith("@1280w_800h_1c.webp"))
    }

    @Test
    fun `each frame uses its own decode size and shares the proportional data saver thumbnail`() {
        val url = "https://i0.hdslb.com/bfs/archive/cover.jpg"
        val cases = listOf(
            // ratio, height, crop, preferOfficial43, expected suffix
            listOf(HOME_FEED_FULL_COVER_ASPECT_RATIO, 240, false, false, "@240w_240h.webp"),
            // 4:3 保留完整画面：按 4:3 解码上限但不追加 _1c，原图按 Fit 完整展示。
            listOf(HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO, 180, false, true, "@240w_180h.webp"),
            listOf(HOME_FEED_BILIPAI_COVER_ASPECT_RATIO, 150, true, false, "@240w_150h_1c.webp"),
        )
        val cacheKeys = cases.map { row ->
            val ratio = row[0] as Float
            val height = row[1] as Int
            val spec = resolveHomeCoverRequestSpec(
                cardWidthDp = 600f,
                density = 4f,
                useLowQualityCover = true,
                coverAspectRatio = ratio,
            )
            assertEquals(HomeCoverRequestSpec(240, height, crop = row[2] as Boolean, preferOfficial43 = row[3] as Boolean), spec)
            assertEquals("$url${row[4] as String}", spec.resolveUrl(url))
            spec.cacheKeySuffix
        }
        assertEquals(cases.size, cacheKeys.toSet().size)
    }

    @Test
    fun `official four by three prefers server four by three asset and keeps full frame`() {
        val spec = resolveHomeCoverRequestSpec(
            cardWidthDp = 180f,
            density = 2f,
            useLowQualityCover = false,
            coverAspectRatio = HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO,
        )
        assertFalse(spec.crop)
        assertTrue(spec.preferOfficial43)
        val video = VideoItem(
            bvid = "BV1test43",
            pic = "https://i0.hdslb.com/bfs/archive/wide.jpg",
            pic43 = "https://i0.hdslb.com/bfs/aistory/official_43.jpg",
        )
        val source = resolveHomeCoverImageSource(video, false, spec)
        assertTrue(source.url.contains("official_43.jpg"))
        assertFalse(source.url.contains("_1c"))
        assertTrue(resolveHomeCoverCropsToFrame(HOME_FEED_BILIPAI_COVER_ASPECT_RATIO))
        assertFalse(resolveHomeCoverCropsToFrame(HOME_FEED_FULL_COVER_ASPECT_RATIO))
        assertFalse(resolveHomeCoverCropsToFrame(HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO))
    }

    @Test
    fun `official four by three without server asset keeps wide cover uncropped in auto`() {
        val spec = resolveHomeCoverRequestSpec(
            cardWidthDp = 180f,
            density = 2f,
            useLowQualityCover = false,
            coverAspectRatio = HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO,
        )
        assertTrue(spec.preferOfficial43)
        assertFalse(spec.crop)

        // 关注流动态接口只返回 16:9 的 archive.cover（无 pic_4_3）：AUTO 策略不自动裁切，保持原图 + 主题色留边。
        val dynamicVideo = VideoItem(
            bvid = "BV1followWide",
            pic = "https://i0.hdslb.com/bfs/archive/follow_wide.jpg",
            pic43 = "",
        )
        val autoSource = resolveHomeCoverImageSource(dynamicVideo, false, spec)
        assertTrue(autoSource.url.endsWith("follow_wide.jpg@384w_288h.webp"))
        assertFalse(autoSource.url.contains("_1c"))

        // 用户显式选择「铺满裁切 (FILL)」策略时才追加 CDN `_1c` 居中裁切。
        val fillSpec = resolveHomeCoverRequestSpec(
            cardWidthDp = 180f,
            density = 2f,
            useLowQualityCover = false,
            coverAspectRatio = HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO,
            strategy = HomeCoverDisplayStrategy.FILL,
        )
        assertTrue(fillSpec.crop)
        val fillSource = resolveHomeCoverImageSource(dynamicVideo, false, fillSpec)
        assertTrue(fillSource.url.endsWith("follow_wide.jpg@384w_288h_1c.webp"))

        // 有服务端 4:3 资产时优先使用 4:3 图，不追加 _1c。
        val officialVideo = dynamicVideo.copy(
            pic43 = "https://i0.hdslb.com/bfs/aistory/official_43.jpg",
        )
        val official = resolveHomeCoverImageSource(officialVideo, false, spec)
        assertTrue(official.url.contains("official_43.jpg"))
        assertFalse(official.url.contains("_1c"))
    }
}
