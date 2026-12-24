package com.mentalmath.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LadderTest {
    @Test
    fun everyCategoryHasSixToEightTiers() {
        Catalog.categories.forEach { spec ->
            assertTrue("${spec.id} should have 6–8 tiers, had ${spec.tiers.size}", spec.tiers.size in 6..8)
            spec.tiers.forEachIndexed { index, tier ->
                assertEquals(index + 1, tier.index)
            }
        }
        assertEquals(8, Catalog.spec(CategoryId.ADD_SUB).tiers.size)
    }

    @Test
    fun noTransitionIncreasesComplexityAndDecreasesTime() {
        Catalog.categories.forEach { spec ->
            spec.tiers.zipWithNext().forEach { (prev, next) ->
                val complexityChanged = prev.complexityKey != next.complexityKey
                val timeDecreased = next.timeSeconds < prev.timeSeconds
                val toleranceTightened = tighterTolerance(prev.tolerancePercent, next.tolerancePercent)
                assertTrue(
                    "${spec.id} T${prev.index}->T${next.index} increased complexity and decreased time",
                    !(complexityChanged && timeDecreased),
                )
                assertTrue(
                    "${spec.id} T${prev.index}->T${next.index} tightened tolerance and decreased time",
                    !(toleranceTightened && timeDecreased),
                )
                when (next.axis) {
                    LadderAxis.SPEED -> {
                        assertTrue("${spec.id} T${next.index} speed unlock must tighten time", next.timeSeconds < prev.timeSeconds)
                        assertEquals("${spec.id} T${next.index} speed unlock must keep complexity", prev.complexityKey, next.complexityKey)
                        assertEquals("${spec.id} T${next.index} speed unlock must keep tolerance", prev.tolerancePercent, next.tolerancePercent)
                    }
                    LadderAxis.COMPLEXITY -> {
                        assertTrue(
                            "${spec.id} T${next.index} complexity unlock must change complexity or tolerance",
                            complexityChanged || toleranceTightened,
                        )
                        assertTrue(
                            "${spec.id} T${next.index} complexity unlock must give added or equal time",
                            next.timeSeconds >= prev.timeSeconds,
                        )
                    }
                    LadderAxis.START -> error("Tier ${next.index} cannot be START")
                }
            }
            assertEquals(LadderAxis.START, spec.tiers.first().axis)
        }
    }

    @Test
    fun streakThresholdsAreScaledByAboutTwoPointFive() {
        assertEquals(25, Catalog.spec(CategoryId.ADD_SUB).streakToUnlock)
        assertEquals(25, Catalog.spec(CategoryId.MULTIPLY_SQUARE).streakToUnlock)
        assertEquals(20, Catalog.spec(CategoryId.INTERMEDIATE_MUL).streakToUnlock)
        assertEquals(25, Catalog.spec(CategoryId.DIVISION).streakToUnlock)
        assertEquals(20, Catalog.spec(CategoryId.GUESSTIMATION).streakToUnlock)
        assertEquals(15, Catalog.spec(CategoryId.ADVANCED_MUL).streakToUnlock)
        assertEquals(20, Catalog.spec(CategoryId.CONVERSIONS).streakToUnlock)
        assertEquals(20, Catalog.spec(CategoryId.WILD_CARD).streakToUnlock)
        Catalog.categories.forEach { spec ->
            assertTrue("${spec.id} unlock streak should be at least 15", spec.streakToUnlock >= 15)
        }
    }

    @Test
    fun additionLadderMatchesCalibratedSpec() {
        val tiers = Catalog.spec(CategoryId.ADD_SUB).tiers
        assertEquals(
            listOf("2d", "2d", "3d2d", "3d2d", "3d", "3d", "4d3d", "4d3d"),
            tiers.map { it.complexityKey },
        )
        assertEquals(listOf(12, 7, 14, 9, 16, 10, 18, 12), tiers.map { it.timeSeconds })
        assertEquals(List(8) { 25 }, List(8) { Catalog.spec(CategoryId.ADD_SUB).streakToUnlock })
    }

    private fun tighterTolerance(prev: Double?, next: Double?): Boolean {
        if (prev == null || next == null) return false
        return next < prev
    }
}
