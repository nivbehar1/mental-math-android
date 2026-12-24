package com.mentalmath.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LadderTest {
    @Test
    fun everyCategoryHasFiveTiers() {
        Catalog.categories.forEach { spec ->
            assertEquals(spec.id.name, 5, spec.tiers.size)
            spec.tiers.forEachIndexed { index, tier ->
                assertEquals(index + 1, tier.index)
            }
        }
    }

    @Test
    fun eachUnlockStepsExactlyOneAxis() {
        Catalog.categories.forEach { spec ->
            spec.tiers.zipWithNext().forEach { (prev, next) ->
                val complexityChanged = prev.complexityKey != next.complexityKey
                val timeChanged = prev.timeSeconds != next.timeSeconds
                val toleranceChanged = prev.tolerancePercent != next.tolerancePercent
                assertTrue(
                    "${spec.id} T${prev.index}->T${next.index} changed nothing",
                    complexityChanged || timeChanged || toleranceChanged,
                )
                assertTrue(
                    "${spec.id} T${prev.index}->T${next.index} changed both complexity and time",
                    !(complexityChanged && timeChanged),
                )
                when (next.axis) {
                    LadderAxis.SPEED -> {
                        assertTrue("${spec.id} T${next.index} speed unlock must tighten time", next.timeSeconds < prev.timeSeconds)
                        assertEquals("${spec.id} T${next.index} speed unlock must keep complexity", prev.complexityKey, next.complexityKey)
                    }
                    LadderAxis.COMPLEXITY -> {
                        assertTrue("${spec.id} T${next.index} complexity unlock must change complexity", complexityChanged)
                        assertEquals("${spec.id} T${next.index} complexity unlock must keep time", prev.timeSeconds, next.timeSeconds)
                    }
                    LadderAxis.START -> error("Tier ${next.index} cannot be START")
                }
            }
            assertEquals(LadderAxis.START, spec.tiers.first().axis)
        }
    }

    @Test
    fun streakThresholdsMatchSpec() {
        assertEquals(10, Catalog.spec(CategoryId.ADD_SUB).streakToUnlock)
        assertEquals(10, Catalog.spec(CategoryId.MULTIPLY_SQUARE).streakToUnlock)
        assertEquals(8, Catalog.spec(CategoryId.INTERMEDIATE_MUL).streakToUnlock)
        assertEquals(10, Catalog.spec(CategoryId.DIVISION).streakToUnlock)
        assertEquals(8, Catalog.spec(CategoryId.GUESSTIMATION).streakToUnlock)
        assertEquals(6, Catalog.spec(CategoryId.ADVANCED_MUL).streakToUnlock)
        assertEquals(8, Catalog.spec(CategoryId.CONVERSIONS).streakToUnlock)
    }

    @Test
    fun timesMatchSpec() {
        assertEquals(listOf(12, 7, 7, 5, 5), Catalog.spec(CategoryId.ADD_SUB).tiers.map { it.timeSeconds })
        assertEquals(listOf(12, 7, 7, 7, 5), Catalog.spec(CategoryId.MULTIPLY_SQUARE).tiers.map { it.timeSeconds })
        assertEquals(listOf(18, 12, 12, 12, 8), Catalog.spec(CategoryId.INTERMEDIATE_MUL).tiers.map { it.timeSeconds })
        assertEquals(listOf(12, 12, 12, 8, 5), Catalog.spec(CategoryId.DIVISION).tiers.map { it.timeSeconds })
        assertEquals(listOf(12, 12, 12, 8, 5), Catalog.spec(CategoryId.GUESSTIMATION).tiers.map { it.timeSeconds })
        assertEquals(listOf(20, 20, 20, 13, 13), Catalog.spec(CategoryId.ADVANCED_MUL).tiers.map { it.timeSeconds })
        assertEquals(listOf(14, 14, 14, 9, 6), Catalog.spec(CategoryId.CONVERSIONS).tiers.map { it.timeSeconds })
    }
}
