package com.android.purebilibili.feature.video.playback.policy

import com.android.purebilibili.feature.home.components.cards.shouldRequestVideoEntryPrewarm
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoEntryPlaybackPrefetchTest {

    @Test
    fun `entry head prefetch runs on any available network without data saver or slow network`() {
        assertTrue(
            shouldPrefetchVideoEntryPlaybackHead(
                hasActiveNetwork = true,
                isDataSaverActive = false,
                isSlowNetwork = false,
            )
        )
        assertFalse(
            shouldPrefetchVideoEntryPlaybackHead(
                hasActiveNetwork = false,
                isDataSaverActive = false,
                isSlowNetwork = false,
            )
        )
        assertFalse(
            shouldPrefetchVideoEntryPlaybackHead(
                hasActiveNetwork = true,
                isDataSaverActive = true,
                isSlowNetwork = false,
            )
        )
        assertFalse(
            shouldPrefetchVideoEntryPlaybackHead(
                hasActiveNetwork = true,
                isDataSaverActive = false,
                isSlowNetwork = true,
            )
        )
    }

    @Test
    fun `card visibility requests prewarm only when enabled and bvid present`() {
        assertTrue(
            shouldRequestVideoEntryPrewarm(
                visible = true,
                enabled = true,
                bvid = "BV1xx411c7mD",
            )
        )
        assertFalse(
            shouldRequestVideoEntryPrewarm(
                visible = false,
                enabled = true,
                bvid = "BV1xx411c7mD",
            )
        )
        assertFalse(
            shouldRequestVideoEntryPrewarm(
                visible = true,
                enabled = false,
                bvid = "BV1xx411c7mD",
            )
        )
        assertFalse(
            shouldRequestVideoEntryPrewarm(
                visible = true,
                enabled = true,
                bvid = "  ",
            )
        )
    }
}
