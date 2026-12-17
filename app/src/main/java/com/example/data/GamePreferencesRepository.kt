package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.GameMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.gummyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gummy_love_arcade_prefs"
)

data class ArcadePreferences(
    val bestLucky: Int = 0,
    val bestHeels: Int = 0,
    val bestFlight: Int = 0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
) {
    fun bestFor(mode: GameMode): Int = when (mode) {
        GameMode.LUCKY -> bestLucky
        GameMode.HEELS -> bestHeels
        GameMode.FLIGHT -> bestFlight
    }

    val totalBestHearts: Int
        get() = bestLucky + bestHeels + bestFlight
}

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val BEST_LUCKY = intPreferencesKey("best_lucky_in_love")
        val BEST_HEELS = intPreferencesKey("best_head_over_heels")
        val BEST_FLIGHT = intPreferencesKey("best_flight_of_fancy")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val preferencesFlow: Flow<ArcadePreferences> = context.gummyDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            ArcadePreferences(
                bestLucky = prefs[Keys.BEST_LUCKY] ?: 0,
                bestHeels = prefs[Keys.BEST_HEELS] ?: 0,
                bestFlight = prefs[Keys.BEST_FLIGHT] ?: 0,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
            )
        }

    suspend fun saveHighScoreIfBeaten(mode: GameMode, score: Int): Boolean {
        var isNewRecord = false
        context.gummyDataStore.edit { prefs ->
            val key = when (mode) {
                GameMode.LUCKY -> Keys.BEST_LUCKY
                GameMode.HEELS -> Keys.BEST_HEELS
                GameMode.FLIGHT -> Keys.BEST_FLIGHT
            }
            val currentBest = prefs[key] ?: 0
            if (score > currentBest) {
                prefs[key] = score
                isNewRecord = true
            }
        }
        return isNewRecord
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.gummyDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.gummyDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }
}
