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
        assertEquals("0 / 25", start.label)
        assertEquals(0f, start.fraction, 0.001f)

        val mid = ProgressRules.meter(progress, CategoryId.ADD_SUB, 1, 10)
        assertEquals("10 / 25", mid.label)
        assertEquals(0.4f, mid.fraction, 0.001f)
        assertTrue(mid.trackingUnlock)
    }

    @Test
    fun hittingThresholdUnlocksImmediately() {
        val afterTwentyFour = ProgressRules.applyCorrectAnswer(AppProgress(), CategoryId.ADD_SUB, 1, 24)
        assertFalse(afterTwentyFour.unlockedNextTier)
        assertEquals(1, afterTwentyFour.progress.progress(CategoryId.ADD_SUB).unlockedTier)

        val afterTwentyFive = ProgressRules.applyCorrectAnswer(afterTwentyFour.progress, CategoryId.ADD_SUB, 1, 25)
        assertTrue(afterTwentyFive.unlockedNextTier)
        assertEquals(2, afterTwentyFive.nextTier)
        assertEquals(2, afterTwentyFive.progress.progress(CategoryId.ADD_SUB).unlockedTier)
        assertEquals(0, afterTwentyFive.progress.progress(CategoryId.ADD_SUB).frontierBestStreak)
    }

    @Test
    fun unlockedTierCanBeLaunchedDirectlyLockedCannot() {
        val progress = AppProgress()
        assertEquals(1, ProgressRules.launchTier(progress, CategoryId.DIVISION, 1))
        assertNull(ProgressRules.launchTier(progress, CategoryId.DIVISION, 2))

        val unlocked = ProgressRules.applyCorrectAnswer(progress, CategoryId.DIVISION, 1, 25).progress
        assertEquals(2, ProgressRules.launchTier(unlocked, CategoryId.DIVISION, 2))
        assertNull(ProgressRules.launchTier(unlocked, CategoryId.DIVISION, 3))
    }

    @Test
    fun hittingUnlockThresholdAdvancesLiveRunIntoNextTier() {
        var progress = AppProgress()
        var activeTier = 1
        var runStreak = 0
        var tierStreak = 0
        repeat(24) {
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
        assertEquals(25, unlock.runStreak)
        assertEquals(0, unlock.tierStreak)
        assertEquals(2, unlock.progress.progress(CategoryId.ADD_SUB).unlockedTier)
        assertEquals(25, unlock.progress.progress(CategoryId.ADD_SUB).highScore)
        val meter = ProgressRules.meter(unlock.progress, CategoryId.ADD_SUB, unlock.activeTier, unlock.tierStreak)
        assertEquals("0 / 25", meter.label)
        assertEquals(7, Catalog.tier(CategoryId.ADD_SUB, unlock.activeTier).timeSeconds)
    }

    @Test
    fun continuousRunCanClimbThroughEveryAddSubTier() {
        var progress = AppProgress()
        var activeTier = 1
        var runStreak = 0
        var tierStreak = 0
        val unlocked = mutableListOf<Int>()
        val maxTier = Catalog.maxTier(CategoryId.ADD_SUB)
        val needed = Catalog.spec(CategoryId.ADD_SUB).streakToUnlock * (maxTier - 1)
        repeat(needed) {
            val step = ProgressRules.advanceLiveRun(progress, CategoryId.ADD_SUB, activeTier, runStreak, tierStreak)
            progress = step.progress
            activeTier = step.activeTier
            runStreak = step.runStreak
            tierStreak = step.tierStreak
            if (step.unlockedNextTier) unlocked += step.nextTier!!
        }
        assertEquals((2..maxTier).toList(), unlocked)
        assertEquals(maxTier, activeTier)
        assertEquals(maxTier, progress.progress(CategoryId.ADD_SUB).unlockedTier)
        assertEquals(needed, progress.progress(CategoryId.ADD_SUB).highScore)
        assertEquals(needed, runStreak)
        assertEquals(12, Catalog.tier(CategoryId.ADD_SUB, activeTier).timeSeconds)
    }

    @Test
    fun autoAdvanceWorksAcrossEveryWidenedLadder() {
        Catalog.categories.forEach { spec ->
            var progress = AppProgress()
            var activeTier = 1
            var runStreak = 0
            var tierStreak = 0
            val unlocked = mutableListOf<Int>()
            val needed = spec.streakToUnlock * (spec.maxTier - 1)
            repeat(needed) {
                val step = ProgressRules.advanceLiveRun(progress, spec.id, activeTier, runStreak, tierStreak)
                progress = step.progress
                activeTier = step.activeTier
                runStreak = step.runStreak
                tierStreak = step.tierStreak
                if (step.unlockedNextTier) unlocked += step.nextTier!!
            }
            assertEquals("${spec.id} should unlock every later tier", (2..spec.maxTier).toList(), unlocked)
            assertEquals(spec.maxTier, activeTier)
            assertEquals(spec.maxTier, progress.progress(spec.id).unlockedTier)
        }
    }

    @Test
    fun replayingClearedTierDoesNotUnlockFurther() {
        val unlocked = ProgressRules.applyCorrectAnswer(AppProgress(), CategoryId.ADD_SUB, 1, 25).progress
        val replay = ProgressRules.applyCorrectAnswer(unlocked, CategoryId.ADD_SUB, 1, 30)
        assertFalse(replay.unlockedNextTier)
        assertEquals(2, replay.progress.progress(CategoryId.ADD_SUB).unlockedTier)
    }
}
