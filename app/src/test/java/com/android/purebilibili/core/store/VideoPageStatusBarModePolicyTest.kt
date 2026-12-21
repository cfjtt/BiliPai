package com.android.purebilibili.core.store

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.test.Test
import kotlin.test.assertEquals

class VideoPageStatusBarModePolicyTest {

    @Test
    fun legacyBooleanTrueMigratesToBlur() {
        val prefs = mutablePreferencesOf(
            booleanPreferencesKey("hide_video_page_status_bar") to true,
        )

        assertEquals(
            VideoPageStatusBarMode.BLUR,
            SettingsManager.resolveVideoPageStatusBarMode(prefs),
        )
    }

    @Test
    fun legacyBooleanFalseOrMissingDefaultsToBlack() {
        assertEquals(
            VideoPageStatusBarMode.BLACK,
            SettingsManager.resolveVideoPageStatusBarMode(mutablePreferencesOf()),
        )
        assertEquals(
            VideoPageStatusBarMode.BLACK,
            SettingsManager.resolveVideoPageStatusBarMode(
                mutablePreferencesOf(
                    booleanPreferencesKey("hide_video_page_status_bar") to false,
                ),
            ),
        )
    }

    @Test
    fun explicitModeWinsOverLegacyBoolean() {
        val prefs = mutablePreferencesOf(
            booleanPreferencesKey("hide_video_page_status_bar") to true,
            stringPreferencesKey("video_page_status_bar_mode") to "clear",
        )

        assertEquals(
            VideoPageStatusBarMode.CLEAR,
            SettingsManager.resolveVideoPageStatusBarMode(prefs),
        )
    }

    @Test
    fun unknownStoredModeFallsBackToBlack() {
        val prefs = mutablePreferencesOf(
            stringPreferencesKey("video_page_status_bar_mode") to "unknown",
        )

        assertEquals(
            VideoPageStatusBarMode.BLACK,
            SettingsManager.resolveVideoPageStatusBarMode(prefs),
        )
    }

    @Test
    fun modeValuesRoundTrip() {
        for (mode in VideoPageStatusBarMode.entries) {
            assertEquals(mode, VideoPageStatusBarMode.fromValue(mode.value))
        }
    }
}
