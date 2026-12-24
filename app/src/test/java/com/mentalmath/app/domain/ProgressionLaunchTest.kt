package com.mentalmath.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionLaunchTest {
    @Test
    fun meterCountsTowardUnlockOnEveryCorrectAnswer() {
        val progress = AppProgress()
        val start = ProgressRules.meter(progress, CategoryId.ADD_SUB, 1, 0)
        assertEquals("0 / 10", start.label)
        assertEquals(0f, start.fraction, 0.001f)

        val mid = ProgressRules.meter(progress, CategoryId.ADD_SUB, 1, 4)
        assertEquals("4 / 10", mid.label)
        assertEquals(0.4f, mid.fraction, 0.001f)
        assertTrue(mid.trackingUnlock)
    }

    @Test
    fun hittingThresholdUnlocksImmediately() {
        val afterNine = ProgressRules.applyCorrectAnswer(AppProgress(), CategoryId.ADD_SUB, 1, 9)
        assertFalse(afterNine.unlockedNextTier)
        assertEquals(1, afterNine.progress.progress(CategoryId.ADD_SUB).unlockedTier)

        val afterTen = ProgressRules.applyCorrectAnswer(afterNine.progress, CategoryId.ADD_SUB, 1, 10)
        assertTrue(afterTen.unlockedNextTier)
        assertEquals(2, afterTen.nextTier)
        assertEquals(2, afterTen.progress.progress(CategoryId.ADD_SUB).unlockedTier)
        assertEquals(0, afterTen.progress.progress(CategoryId.ADD_SUB).frontierBestStreak)
    }

    @Test
    fun unlockedTierCanBeLaunchedDirectlyLockedCannot() {
        val progress = AppProgress()
        assertEquals(1, ProgressRules.launchTier(progress, CategoryId.DIVISION, 1))
        assertNull(ProgressRules.launchTier(progress, CategoryId.DIVISION, 2))

        val unlocked = ProgressRules.applyCorrectAnswer(progress, CategoryId.DIVISION, 1, 10).progress
        assertEquals(2, ProgressRules.launchTier(unlocked, CategoryId.DIVISION, 2))
        assertNull(ProgressRules.launchTier(unlocked, CategoryId.DIVISION, 3))
    }

    @Test
    fun hittingUnlockThresholdAdvancesLiveRunIntoNextTier() {
        var progress = AppProgress()
        var activeTier = 1
        var runStreak = 0
        var tierStreak = 0
        repeat(9) {
            val step = ProgressRules.advanceLiveRun(progress, CategoryId.ADD_SUB, activeTier, runStreak, tierStreak)
            progress = step.progress
            activeTier = step.activeTier
            runStreak = step.runStreak
            tierStreak = step.tierStreak
            assertFalse(step.unlockedNextTier)
            assertEquals(1, activeTier)
        }
        val unlock = ProgressRules.advanceLiveRun(progress, CategoryId.ADD_SUB, activeTier, runStreak, tierStreak)
        assertTrue(unlock.unlockedNextTier)
        assertEquals(2, unlock.nextTier)
        assertEquals(2, unlock.activeTier)
        assertEquals(10, unlock.runStreak)
        assertEquals(0, unlock.tierStreak)
        assertEquals(2, unlock.progress.progress(CategoryId.ADD_SUB).unlockedTier)
        assertEquals(10, unlock.progress.progress(CategoryId.ADD_SUB).highScore)
        val meter = ProgressRules.meter(unlock.progress, CategoryId.ADD_SUB, unlock.activeTier, unlock.tierStreak)
        assertEquals("0 / 10", meter.label)
        assertEquals(7, Catalog.tier(CategoryId.ADD_SUB, unlock.activeTier).timeSeconds)
    }

    @Test
    fun continuousRunCanClimbThroughTierFive() {
        var progress = AppProgress()
        var activeTier = 1
        var runStreak = 0
        var tierStreak = 0
        val unlocked = mutableListOf<Int>()
        repeat(40) {
            val step = ProgressRules.advanceLiveRun(progress, CategoryId.ADD_SUB, activeTier, runStreak, tierStreak)
            progress = step.progress
            activeTier = step.activeTier
            runStreak = step.runStreak
            tierStreak = step.tierStreak
            if (step.unlockedNextTier) unlocked += step.nextTier!!
        }
        assertEquals(listOf(2, 3, 4, 5), unlocked)
        assertEquals(5, activeTier)
        assertEquals(5, progress.progress(CategoryId.ADD_SUB).unlockedTier)
        assertEquals(40, progress.progress(CategoryId.ADD_SUB).highScore)
        assertEquals(40, runStreak)
    }

    @Test
    fun replayingClearedTierDoesNotUnlockFurther() {
        val unlocked = ProgressRules.applyCorrectAnswer(AppProgress(), CategoryId.ADD_SUB, 1, 10).progress
        val replay = ProgressRules.applyCorrectAnswer(unlocked, CategoryId.ADD_SUB, 1, 12)
        assertFalse(replay.unlockedNextTier)
        assertEquals(2, replay.progress.progress(CategoryId.ADD_SUB).unlockedTier)
    }
}
