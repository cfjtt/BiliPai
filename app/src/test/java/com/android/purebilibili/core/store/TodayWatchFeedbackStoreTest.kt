package com.android.purebilibili.core.store

import android.content.Context
import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TodayWatchFeedbackStoreTest {

    @Test
    fun dislikedVideoFeedback_keepsRecentVideoMetadataAndSignals() {
        val snapshot = TodayWatchFeedbackSnapshot().withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV1",
                title = "吵闹整活合集",
                creatorName = "UP-X",
                creatorMid = 42L,
                dislikedAtMillis = 1_700_010_000_000L
            ),
            keywords = setOf("吵闹", "整活")
        )

        assertEquals(setOf("BV1"), snapshot.dislikedBvids)
        assertEquals(setOf(42L), snapshot.dislikedCreatorMids)
        assertTrue(snapshot.dislikedKeywords.contains("吵闹"))
        assertTrue(snapshot.dislikedKeywords.contains("整活"))
        assertEquals("吵闹整活合集", snapshot.recentDislikedVideos.single().title)
        assertEquals("UP-X", snapshot.recentDislikedVideos.single().creatorName)
    }

    @Test
    fun dislikedVideoFeedback_movesRepeatedVideoToLatestPosition() {
        val first = TodayWatchFeedbackSnapshot().withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV1",
                title = "旧标题",
                creatorName = "UP-A",
                creatorMid = 1L,
                dislikedAtMillis = 100L
            ),
            keywords = emptySet()
        )
        val second = first.withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV2",
                title = "另一个视频",
                creatorName = "UP-B",
                creatorMid = 2L,
                dislikedAtMillis = 200L
            ),
            keywords = emptySet()
        )
        val repeated = second.withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV1",
                title = "新标题",
                creatorName = "UP-A",
                creatorMid = 1L,
                dislikedAtMillis = 300L
            ),
            keywords = emptySet()
        )

        assertEquals(listOf("BV2", "BV1"), repeated.recentDislikedVideos.map { it.bvid })
        assertEquals("新标题", repeated.recentDislikedVideos.last().title)
    }

    @Test
    fun dislikedVideoFeedback_canAvoidAddingCreatorSignal() {
        val snapshot = TodayWatchFeedbackSnapshot().withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV1",
                title = "普通内容",
                creatorName = "UP-X",
                creatorMid = 42L,
                dislikedAtMillis = 100L
            ),
            keywords = emptySet(),
            includeCreatorSignal = false
        )

        assertEquals(setOf("BV1"), snapshot.dislikedBvids)
        assertTrue(snapshot.dislikedCreatorMids.isEmpty())
    }

    @Test
    fun snapshotIsCachedInMemoryUntilSavedOrCleared() {
        val prefs = mockk<SharedPreferences>(relaxed = true)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { editor.putString(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        every { editor.commit() } returns true
        every { prefs.edit() } returns editor
        every { prefs.getString("feedback_payload_v1", null) } returns null
        val context = mockk<Context>(relaxed = true)
        every { context.applicationContext } returns context
        every { context.getSharedPreferences("today_watch_feedback", Context.MODE_PRIVATE) } returns prefs

        val first = TodayWatchFeedbackStore.getSnapshot(context)
        val second = TodayWatchFeedbackStore.getSnapshot(context)
        assertSame(first, second)
        verify(exactly = 1) { prefs.getString("feedback_payload_v1", null) }

        TodayWatchFeedbackStore.saveSnapshot(
            context,
            TodayWatchFeedbackSnapshot(dislikedBvids = setOf("BV1"), dislikedKeywords = setOf("吵闹")),
        )
        val afterSave = TodayWatchFeedbackStore.getSnapshot(context)
        assertEquals(setOf("BV1"), afterSave.dislikedBvids)
        assertEquals(setOf("吵闹"), afterSave.dislikedKeywords)
        verify(exactly = 1) { prefs.getString("feedback_payload_v1", null) }

        assertTrue(TodayWatchFeedbackStore.clear(context))
        assertTrue(TodayWatchFeedbackStore.getSnapshot(context).dislikedBvids.isEmpty())
        verify(exactly = 1) { prefs.getString("feedback_payload_v1", null) }
    }

    @Test
    fun undoHelpersRemoveIndividualCreatorVideoAndKeywordAndResolveName() {
        val snapshot = TodayWatchFeedbackSnapshot().withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV1",
                title = "不想看的视频",
                creatorName = "某UP主",
                creatorMid = 99L,
                dislikedAtMillis = 500L,
            ),
            keywords = setOf("标题党", "吵闹"),
            includeCreatorSignal = true,
        )

        assertEquals("某UP主", snapshot.resolveDislikedCreatorName(99L))
        assertEquals("UP主77", snapshot.resolveDislikedCreatorName(77L))

        val afterCreatorUndo = snapshot.withoutDislikedCreator(99L)
        assertTrue(afterCreatorUndo.dislikedCreatorMids.isEmpty())
        assertEquals(setOf("BV1"), afterCreatorUndo.dislikedBvids)

        val afterKeywordUndo = afterCreatorUndo.withoutDislikedKeyword("标题党")
        assertEquals(setOf("吵闹"), afterKeywordUndo.dislikedKeywords)

        val afterVideoUndo = afterKeywordUndo.withoutDislikedVideo("BV1")
        assertTrue(afterVideoUndo.dislikedBvids.isEmpty())
        assertTrue(afterVideoUndo.recentDislikedVideos.isEmpty())
    }
}
