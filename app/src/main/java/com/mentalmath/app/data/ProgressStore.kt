package com.mentalmath.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mentalmath.app.domain.AppProgress
import com.mentalmath.app.domain.CategoryId
import com.mentalmath.app.domain.CategoryProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.progressDataStore by preferencesDataStore(name = "mental_math_progress")

class ProgressStore(private val context: Context) {
    val progress: Flow<AppProgress> = context.progressDataStore.data.map { prefs ->
        val categories = CategoryId.entries.associateWith { id ->
            CategoryProgress(
                unlockedTier = prefs[unlockedKey(id)] ?: 1,
                highScore = prefs[highScoreKey(id)] ?: 0,
            )
        }
        AppProgress(
            categories = categories,
            soundEnabled = prefs[SOUND] ?: true,
            hapticsEnabled = prefs[HAPTICS] ?: true,
        )
    }

    suspend fun save(progress: AppProgress) {
        context.progressDataStore.edit { prefs ->
            CategoryId.entries.forEach { id ->
                val item = progress.progress(id)
                prefs[unlockedKey(id)] = item.unlockedTier.coerceIn(1, 5)
                prefs[highScoreKey(id)] = item.highScore.coerceAtLeast(0)
            }
            prefs[SOUND] = progress.soundEnabled
            prefs[HAPTICS] = progress.hapticsEnabled
        }
    }

    companion object {
        private val SOUND = booleanPreferencesKey("sound_enabled")
        private val HAPTICS = booleanPreferencesKey("haptics_enabled")
        private fun unlockedKey(id: CategoryId) = intPreferencesKey("unlocked_${id.name}")
        private fun highScoreKey(id: CategoryId) = intPreferencesKey("high_${id.name}")
    }
}
