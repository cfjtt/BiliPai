package com.android.purebilibili.feature.video.screen

import com.android.purebilibili.core.util.IdUtils
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoDetailEntryCoverIdentityTest {

    @Test
    fun sameBvidMatchesDirectly() {
        assertTrue(isSameVideoBvid("BV1cZmUzyEMX", "BV1cZmUzyEMX"))
    }

    @Test
    fun avRouteMatchesCanonicalBvid() {
        val canonical = IdUtils.av2bv(117796826514660L)
        assertTrue(isSameVideoBvid("av117796826514660", canonical))
        assertTrue(isSameVideoBvid(canonical, "av117796826514660"))
        assertTrue(isSameVideoBvid("AV117796826514660", canonical))
    }

    @Test
    fun differentVideosDoNotMatch() {
        assertFalse(isSameVideoBvid("av117796826514660", "BV1qUCwz8ECd"))
        assertFalse(isSameVideoBvid("BV1cZmUzyEMX", "BV1qUCwz8ECd"))
    }

    @Test
    fun blankOrMalformedIdsDoNotMatch() {
        assertFalse(isSameVideoBvid("", "BV1cZmUzyEMX"))
        assertFalse(isSameVideoBvid("av", "BV1cZmUzyEMX"))
        assertFalse(isSameVideoBvid("av-not-a-number", "BV1cZmUzyEMX"))
    }
}
