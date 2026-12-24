package com.mentalmath.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressMigrationTest {
    @Test
    fun ladderVersionTwoResetsUnlocksAndFrontierWhileKeepingPreferences() {
        val stale = AppProgress(
            categories = CategoryId.entries.associateWith { id ->
                CategoryProgress(unlockedTier = 4, highScore = 18, frontierBestStreak = 9)
            },
            soundEnabled = false,
            hapticsEnabled = false,
        )
        assertTrue(ProgressMigration.needsReset(null))
        assertTrue(ProgressMigration.needsReset(1))
        assertFalse(ProgressMigration.needsReset(ProgressMigration.LADDER_VERSION))
        assertFalse(ProgressMigration.needsReset(ProgressMigration.LADDER_VERSION + 1))

        val migrated = ProgressMigration.migrate(1, stale)
        CategoryId.entries.forEach { id ->
            val item = migrated.progress(id)
            assertEquals(1, item.unlockedTier)
            assertEquals(0, item.frontierBestStreak)
            assertEquals(18, item.highScore)
        }
        assertFalse(migrated.soundEnabled)
        assertFalse(migrated.hapticsEnabled)
        assertEquals(2, ProgressMigration.LADDER_VERSION)
    }

    @Test
    fun alreadyMigratedProgressIsLeftAlone() {
        val current = AppProgress(
            categories = mapOf(
                CategoryId.ADD_SUB to CategoryProgress(unlockedTier = 3, highScore = 40, frontierBestStreak = 12),
            ),
            soundEnabled = true,
            hapticsEnabled = false,
        )
        val migrated = ProgressMigration.migrate(ProgressMigration.LADDER_VERSION, current)
        assertEquals(3, migrated.progress(CategoryId.ADD_SUB).unlockedTier)
        assertEquals(12, migrated.progress(CategoryId.ADD_SUB).frontierBestStreak)
        assertEquals(40, migrated.progress(CategoryId.ADD_SUB).highScore)
        assertFalse(migrated.hapticsEnabled)
    }

    @Test
    fun resetProgressClearsTierStateAndKeepsSoundHaptics() {
        val current = AppProgress(
            categories = CategoryId.entries.associateWith {
                CategoryProgress(unlockedTier = 5, highScore = 22, frontierBestStreak = 7)
            },
            soundEnabled = false,
            hapticsEnabled = true,
        )
        val reset = ProgressRules.resetProgress(current)
        CategoryId.entries.forEach { id ->
            assertEquals(CategoryProgress(), reset.progress(id))
        }
        assertFalse(reset.soundEnabled)
        assertTrue(reset.hapticsEnabled)
    }
}
