package com.mentalmath.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    @Test
    fun highScoreUpdatesOnlyWhenBeaten() {
        var progress = AppProgress()
        val first = ProgressRules.applyRun(progress, RunRecord(CategoryId.ADD_SUB, 1, 4))
        assertTrue(first.newHighScore)
        assertEquals(4, first.progress.progress(CategoryId.ADD_SUB).highScore)
        progress = first.progress
        val second = ProgressRules.applyRun(progress, RunRecord(CategoryId.ADD_SUB, 1, 3))
        assertFalse(second.newHighScore)
        assertEquals(4, second.progress.progress(CategoryId.ADD_SUB).highScore)
        val third = ProgressRules.applyRun(second.progress, RunRecord(CategoryId.ADD_SUB, 1, 9))
        assertTrue(third.newHighScore)
        assertEquals(9, third.progress.progress(CategoryId.ADD_SUB).highScore)
    }

    @Test
    fun reachingThresholdOnFrontierUnlocksNextTier() {
        val progress = AppProgress()
        val miss = ProgressRules.applyRun(progress, RunRecord(CategoryId.ADD_SUB, 1, 24))
        assertFalse(miss.unlockedNextTier)
        assertEquals(1, miss.progress.progress(CategoryId.ADD_SUB).unlockedTier)

        val unlock = ProgressRules.applyRun(progress, RunRecord(CategoryId.ADD_SUB, 1, 25))
        assertTrue(unlock.unlockedNextTier)
        assertEquals(2, unlock.nextTier)
        assertEquals(2, unlock.progress.progress(CategoryId.ADD_SUB).unlockedTier)
    }

    @Test
    fun replayingLowerTierDoesNotUnlockFurther() {
        val unlocked = ProgressRules.applyRun(
            AppProgress(),
            RunRecord(CategoryId.ADD_SUB, 1, 30),
        ).progress
        val replay = ProgressRules.applyRun(unlocked, RunRecord(CategoryId.ADD_SUB, 1, 40))
        assertFalse(replay.unlockedNextTier)
        assertEquals(2, replay.progress.progress(CategoryId.ADD_SUB).unlockedTier)
        assertEquals(40, replay.progress.progress(CategoryId.ADD_SUB).highScore)
    }

    @Test
    fun cannotUnlockPastLastTier() {
        var progress = AppProgress()
        val maxTier = Catalog.maxTier(CategoryId.ADVANCED_MUL)
        val streak = Catalog.spec(CategoryId.ADVANCED_MUL).streakToUnlock
        repeat(maxTier - 1) { index ->
            val tier = index + 1
            progress = ProgressRules.applyRun(
                progress,
                RunRecord(CategoryId.ADVANCED_MUL, tier, streak),
            ).progress
        }
        assertEquals(maxTier, progress.progress(CategoryId.ADVANCED_MUL).unlockedTier)
        val last = ProgressRules.applyRun(progress, RunRecord(CategoryId.ADVANCED_MUL, maxTier, 40))
        assertFalse(last.unlockedNextTier)
        assertEquals(maxTier, last.progress.progress(CategoryId.ADVANCED_MUL).unlockedTier)
    }

    @Test
    fun lockedTiersAreNotPlayable() {
        val progress = AppProgress()
        assertTrue(ProgressRules.canPlay(progress, CategoryId.DIVISION, 1))
        assertFalse(ProgressRules.canPlay(progress, CategoryId.DIVISION, 2))
        assertFalse(ProgressRules.canPlay(progress, CategoryId.DIVISION, 8))
    }

    @Test
    fun soundAndHapticsTogglesPersistInSnapshot() {
        val muted = ProgressRules.withSound(AppProgress(), false)
        val still = ProgressRules.withHaptics(muted, false)
        assertFalse(still.soundEnabled)
        assertFalse(still.hapticsEnabled)
    }
}
