package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "music_settings")

class PlaybackPreferencesManager(private val context: Context) {

    companion object {
        val KEY_SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val KEY_SMART_SHUFFLE_ENABLED = booleanPreferencesKey("smart_shuffle_enabled")
        val KEY_REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val KEY_LAST_PLAYED_SONG_ID = stringPreferencesKey("last_played_song_id")
        val KEY_ACTIVE_QUEUE_IDS = stringPreferencesKey("active_queue_ids")
        val KEY_ACTIVE_QUEUE_INDEX = intPreferencesKey("active_queue_index")
        val KEY_CROSSFADE_SECONDS = floatPreferencesKey("crossfade_seconds")
        val KEY_VOLUME_NORMALIZED = booleanPreferencesKey("volume_normalized")
        val KEY_STREAM_QUALITY = stringPreferencesKey("stream_quality")
        val KEY_AUTOPLAY_HEADPHONES = booleanPreferencesKey("autoplay_headphones")
        val KEY_GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_PRIMARY_ACCENT_HEX = stringPreferencesKey("primary_accent_hex")
        val KEY_START_SCREEN = stringPreferencesKey("start_screen")
        val KEY_CAST_AUTO_DISCOVER = booleanPreferencesKey("cast_auto_discover")
        val KEY_DLNA_AUTO_SEARCH = booleanPreferencesKey("dlna_auto_search")
        val KEY_AUTO_RESUME_ON_STARTUP = booleanPreferencesKey("auto_resume_on_startup")
        val KEY_IS_SETUP_COMPLETED = booleanPreferencesKey("is_setup_completed")
    }

    val shuffleEnabled: Flow<Boolean> = context.dataStore.data.map { it[KEY_SHUFFLE_ENABLED] ?: false }
    val smartShuffleEnabled: Flow<Boolean> = context.dataStore.data.map { it[KEY_SMART_SHUFFLE_ENABLED] ?: false }
    val repeatMode: Flow<String> = context.dataStore.data.map { it[KEY_REPEAT_MODE] ?: "OFF" }
    val themeMode: Flow<String> = context.dataStore.data.map { it[KEY_THEME_MODE] ?: "Dark" }
    val primaryAccentHex: Flow<String> = context.dataStore.data.map { it[KEY_PRIMARY_ACCENT_HEX] ?: "#FA2D48" }
    val primaryAccentColor: Flow<String> = context.dataStore.data.map { it[KEY_PRIMARY_ACCENT_HEX] ?: "#FA2D48" }
    val crossfadeSeconds: Flow<Float> = context.dataStore.data.map { it[KEY_CROSSFADE_SECONDS] ?: 0f }
    val volumeNormalized: Flow<Boolean> = context.dataStore.data.map { it[KEY_VOLUME_NORMALIZED] ?: true }
    val streamQuality: Flow<String> = context.dataStore.data.map { it[KEY_STREAM_QUALITY] ?: "High (320kbps)" }
    val autoplayHeadphones: Flow<Boolean> = context.dataStore.data.map { it[KEY_AUTOPLAY_HEADPHONES] ?: true }
    val gaplessPlayback: Flow<Boolean> = context.dataStore.data.map { it[KEY_GAPLESS_PLAYBACK] ?: true }
    val startScreen: Flow<String> = context.dataStore.data.map { it[KEY_START_SCREEN] ?: "Library" }
    val castAutoDiscover: Flow<Boolean> = context.dataStore.data.map { it[KEY_CAST_AUTO_DISCOVER] ?: true }
    val dlnaAutoSearch: Flow<Boolean> = context.dataStore.data.map { it[KEY_DLNA_AUTO_SEARCH] ?: true }
    val autoResumeOnStartup: Flow<Boolean> = context.dataStore.data.map { it[KEY_AUTO_RESUME_ON_STARTUP] ?: false }
    val isSetupCompleted: Flow<Boolean> = context.dataStore.data.map { it[KEY_IS_SETUP_COMPLETED] ?: false }

    suspend fun setSetupCompleted(completed: Boolean) {
        context.dataStore.edit { it[KEY_IS_SETUP_COMPLETED] = completed }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setSmartShuffleEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SMART_SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setRepeatMode(mode: String) {
        context.dataStore.edit { it[KEY_REPEAT_MODE] = mode }
    }

    suspend fun setPlaybackState(songId: String, queueIdsStr: String, queueIndex: Int) {
        context.dataStore.edit {
            it[KEY_LAST_PLAYED_SONG_ID] = songId
            it[KEY_ACTIVE_QUEUE_IDS] = queueIdsStr
            it[KEY_ACTIVE_QUEUE_INDEX] = queueIndex
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode }
    }

    suspend fun setPrimaryAccentHex(hex: String) {
        context.dataStore.edit { it[KEY_PRIMARY_ACCENT_HEX] = hex }
    }

    suspend fun setCrossfadeSeconds(seconds: Float) {
        context.dataStore.edit { it[KEY_CROSSFADE_SECONDS] = seconds }
    }

    suspend fun setVolumeNormalized(normalized: Boolean) {
        context.dataStore.edit { it[KEY_VOLUME_NORMALIZED] = normalized }
    }

    suspend fun setStreamQuality(quality: String) {
        context.dataStore.edit { it[KEY_STREAM_QUALITY] = quality }
    }

    suspend fun setAutoplayHeadphones(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTOPLAY_HEADPHONES] = enabled }
    }

    suspend fun setGaplessPlayback(enabled: Boolean) {
        context.dataStore.edit { it[KEY_GAPLESS_PLAYBACK] = enabled }
    }

    suspend fun setStartScreen(screen: String) {
        context.dataStore.edit { it[KEY_START_SCREEN] = screen }
    }

    suspend fun setCastAutoDiscover(enabled: Boolean) {
        context.dataStore.edit { it[KEY_CAST_AUTO_DISCOVER] = enabled }
    }

    suspend fun setDlnaAutoSearch(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DLNA_AUTO_SEARCH] = enabled }
    }

    suspend fun setAutoResumeOnStartup(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_RESUME_ON_STARTUP] = enabled }
    }
}
