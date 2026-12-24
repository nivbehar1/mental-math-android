package com.mentalmath.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WildCardTest {
    @Test
    fun wildCardDrawsFromPlayableCategories() {
        val progress = AppProgress()
        val seen = mutableSetOf<CategoryId>()
        repeat(200) { seed ->
            val problem = ProblemFactory.next(CategoryId.WILD_CARD, 1, progress, Random(seed.toLong()))
            assertEquals(CategoryId.WILD_CARD, problem.categoryId)
            assertTrue(problem.sourceCategoryId != CategoryId.WILD_CARD)
            assertTrue(problem.sourceTier in 1..progress.progress(problem.sourceCategoryId).unlockedTier)
            seen += problem.sourceCategoryId
        }
        assertEquals(Catalog.playableCategories().toSet(), seen)
    }

    @Test
    fun wildCardRespectsUnlockedTiers() {
        val unlocked = AppProgress(
            categories = CategoryId.entries.associateWith { id ->
                CategoryProgress(unlockedTier = if (id == CategoryId.DIVISION) 4 else 1, highScore = 0)
            },
        )
        val divisionTiers = mutableSetOf<Int>()
        repeat(250) { seed ->
            val problem = ProblemFactory.next(CategoryId.WILD_CARD, 3, unlocked, Random(seed + 50L))
            assertTrue(problem.sourceTier <= unlocked.progress(problem.sourceCategoryId).unlockedTier)
            if (problem.sourceCategoryId == CategoryId.DIVISION) {
                divisionTiers += problem.sourceTier
            }
        }
        assertTrue(divisionTiers.any { it > 1 })
        assertTrue(divisionTiers.all { it in 1..4 })
    }

    @Test
    fun wildCardKeepsSourceGrading() {
        val progress = AppProgress()
        repeat(80) { seed ->
            val problem = ProblemFactory.next(CategoryId.WILD_CARD, 2, progress, Random(seed + 9L))
            val sourceTier = Catalog.tier(problem.sourceCategoryId, problem.sourceTier)
            assertEquals(sourceTier.tolerancePercent, problem.tolerancePercent)
        }
    }

    @Test
    fun wildCardTimeComesFromItsOwnLadder() {
        assertEquals(16, ProblemFactory.timeSeconds(CategoryId.WILD_CARD, 1))
        assertEquals(12, ProblemFactory.timeSeconds(CategoryId.WILD_CARD, 2))
        assertEquals(16, ProblemFactory.timeSeconds(CategoryId.WILD_CARD, 3))
        assertEquals(12, ProblemFactory.timeSeconds(CategoryId.WILD_CARD, 4))
        assertEquals(16, ProblemFactory.timeSeconds(CategoryId.WILD_CARD, 5))
        assertEquals(12, ProblemFactory.timeSeconds(CategoryId.WILD_CARD, 6))
        assertEquals(9, ProblemFactory.timeSeconds(CategoryId.WILD_CARD, 7))
        assertEquals(6, ProblemFactory.timeSeconds(CategoryId.WILD_CARD, 8))
    }
}
