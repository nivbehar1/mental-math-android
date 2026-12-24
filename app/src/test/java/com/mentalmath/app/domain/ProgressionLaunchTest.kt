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
    fun replayingClearedTierDoesNotUnlockFurther() {
        val unlocked = ProgressRules.applyCorrectAnswer(AppProgress(), CategoryId.ADD_SUB, 1, 10).progress
        val replay = ProgressRules.applyCorrectAnswer(unlocked, CategoryId.ADD_SUB, 1, 12)
        assertFalse(replay.unlockedNextTier)
        assertEquals(2, replay.progress.progress(CategoryId.ADD_SUB).unlockedTier)
    }
}
