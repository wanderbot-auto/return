package com.wander.returnapp.data.store

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wander.returnapp.data.model.PlayerState
import com.wander.returnapp.domain.GamePolicies
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "player_prefs")

class PlayerPreferencesRepository(
    private val context: Context,
) {
    private object Keys {
        val hintCoins = intPreferencesKey("hint_coins")
        val musicEnabled = booleanPreferencesKey("music_enabled")
        val sfxEnabled = booleanPreferencesKey("sfx_enabled")
        val vibrationEnabled = booleanPreferencesKey("vibration_enabled")
        val lastPlayedLevelId = stringPreferencesKey("last_played_level_id")
        val tutorialCompleted = booleanPreferencesKey("tutorial_completed")
    }

    val playerState: Flow<PlayerState> = context.dataStore.data.map(::toPlayerState)

    suspend fun ensureInitialized() {
        context.dataStore.edit { prefs ->
            if (Keys.hintCoins !in prefs) prefs[Keys.hintCoins] = GamePolicies.InitialHintCoins
            if (Keys.musicEnabled !in prefs) prefs[Keys.musicEnabled] = true
            if (Keys.sfxEnabled !in prefs) prefs[Keys.sfxEnabled] = true
            if (Keys.vibrationEnabled !in prefs) prefs[Keys.vibrationEnabled] = true
            if (Keys.tutorialCompleted !in prefs) prefs[Keys.tutorialCompleted] = false
        }
    }

    suspend fun addHintCoins(amount: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.hintCoins] ?: GamePolicies.InitialHintCoins
            prefs[Keys.hintCoins] = current + amount
        }
    }

    suspend fun tryConsumeHintCoin(): Boolean {
        var consumed = false
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.hintCoins] ?: GamePolicies.InitialHintCoins
            if (current > 0) {
                prefs[Keys.hintCoins] = current - 1
                consumed = true
            }
        }
        return consumed
    }

    suspend fun setLastPlayedLevel(levelId: String?) {
        context.dataStore.edit { prefs ->
            if (levelId == null) {
                prefs.remove(Keys.lastPlayedLevelId)
            } else {
                prefs[Keys.lastPlayedLevelId] = levelId
            }
        }
    }

    suspend fun setTutorialCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.tutorialCompleted] = completed
        }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        updateBoolean(Keys.musicEnabled, enabled)
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        updateBoolean(Keys.sfxEnabled, enabled)
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        updateBoolean(Keys.vibrationEnabled, enabled)
    }

    suspend fun reset() {
        context.dataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.hintCoins] = GamePolicies.InitialHintCoins
            prefs[Keys.musicEnabled] = true
            prefs[Keys.sfxEnabled] = true
            prefs[Keys.vibrationEnabled] = true
            prefs[Keys.tutorialCompleted] = false
        }
    }

    private suspend fun updateBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[key] = value
        }
    }

    private fun toPlayerState(preferences: Preferences): PlayerState {
        return PlayerState(
            hintCoins = preferences[Keys.hintCoins] ?: GamePolicies.InitialHintCoins,
            musicEnabled = preferences[Keys.musicEnabled] ?: true,
            sfxEnabled = preferences[Keys.sfxEnabled] ?: true,
            vibrationEnabled = preferences[Keys.vibrationEnabled] ?: true,
            lastPlayedLevelId = preferences[Keys.lastPlayedLevelId],
            tutorialCompleted = preferences[Keys.tutorialCompleted] ?: false,
        )
    }
}
