package com.mentalmath.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mentalmath.app.domain.AppProgress
import com.mentalmath.app.domain.Catalog
import com.mentalmath.app.domain.CategoryId
import com.mentalmath.app.domain.CategoryProgress
import com.mentalmath.app.domain.MistakeCodec
import com.mentalmath.app.domain.MistakeEvent
import com.mentalmath.app.domain.ProgressMigration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.progressDataStore by preferencesDataStore(name = "mental_math_progress")

class ProgressStore(private val context: Context) {
    val progress: Flow<AppProgress> = context.progressDataStore.data.map { prefs ->
        readProgress(prefs)
    }

    val mistakes: Flow<List<MistakeEvent>> = context.progressDataStore.data.map { prefs ->
        MistakeCodec.decode(prefs[MISTAKES])
    }

    suspend fun migrateIfNeeded() {
        context.progressDataStore.edit { prefs ->
            val storedVersion = prefs[LADDER_VERSION]
            if (!ProgressMigration.needsReset(storedVersion)) {
                if (storedVersion != ProgressMigration.LADDER_VERSION) {
                    prefs[LADDER_VERSION] = ProgressMigration.LADDER_VERSION
                }
                return@edit
            }
            CategoryId.entries.forEach { id ->
                prefs[unlockedKey(id)] = 1
                prefs[frontierKey(id)] = 0
            }
            prefs[LADDER_VERSION] = ProgressMigration.LADDER_VERSION
        }
    }

    suspend fun save(progress: AppProgress) {
        context.progressDataStore.edit { prefs ->
            writeProgress(prefs, progress)
            prefs[LADDER_VERSION] = ProgressMigration.LADDER_VERSION
        }
    }

    suspend fun resetProgress(current: AppProgress) {
        save(ProgressMigration.resetTierProgress(current))
    }

    suspend fun appendMistake(event: MistakeEvent) {
        context.progressDataStore.edit { prefs ->
            val current = MistakeCodec.decode(prefs[MISTAKES]).toMutableList()
            current += event
            prefs[MISTAKES] = MistakeCodec.encode(current.takeLast(80))
        }
    }

    private fun readProgress(prefs: androidx.datastore.preferences.core.Preferences): AppProgress {
        val storedVersion = prefs[LADDER_VERSION]
        val categories = CategoryId.entries.associateWith { id ->
            val maxTier = Catalog.maxTier(id)
            CategoryProgress(
                unlockedTier = (prefs[unlockedKey(id)] ?: 1).coerceIn(1, maxTier),
                highScore = prefs[highScoreKey(id)] ?: 0,
                frontierBestStreak = prefs[frontierKey(id)] ?: 0,
            )
        }
        val raw = AppProgress(
            categories = categories,
            soundEnabled = prefs[SOUND] ?: true,
            hapticsEnabled = prefs[HAPTICS] ?: true,
        )
        return ProgressMigration.migrate(storedVersion, raw)
    }

    private fun writeProgress(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        progress: AppProgress,
    ) {
        CategoryId.entries.forEach { id ->
            val item = progress.progress(id)
            val maxTier = Catalog.maxTier(id)
            prefs[unlockedKey(id)] = item.unlockedTier.coerceIn(1, maxTier)
            prefs[highScoreKey(id)] = item.highScore.coerceAtLeast(0)
            prefs[frontierKey(id)] = item.frontierBestStreak.coerceAtLeast(0)
        }
        prefs[SOUND] = progress.soundEnabled
        prefs[HAPTICS] = progress.hapticsEnabled
    }

    companion object {
        private val SOUND = booleanPreferencesKey("sound_enabled")
        private val HAPTICS = booleanPreferencesKey("haptics_enabled")
        private val MISTAKES = stringPreferencesKey("mistake_log")
        private val LADDER_VERSION = intPreferencesKey("ladder_version")
        private fun unlockedKey(id: CategoryId) = intPreferencesKey("unlocked_${id.name}")
        private fun highScoreKey(id: CategoryId) = intPreferencesKey("high_${id.name}")
        private fun frontierKey(id: CategoryId) = intPreferencesKey("frontier_${id.name}")
    }
}
