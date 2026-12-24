package com.mentalmath.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class GeneratorTest {
    private val progress = AppProgress()

    @Test
    fun allCategoriesAndTiersProduceValidProblems() {
        CategoryId.entries.forEach { category ->
            Catalog.spec(category).tiers.forEach { specTier ->
                val tier = specTier.index
                repeat(40) { seed ->
                    val problem = ProblemFactory.next(category, tier, progress, Random(seed * 31L + tier))
                    assertTrue(problem.prompt.isNotBlank())
                    assertTrue(problem.trickHint.isNotBlank())
                    assertTrue(problem.exactAnswer.isFinite())
                    assertTrue(problem.exactDisplay.isNotBlank())
                    assertEquals(category, problem.categoryId)
                    if (category != CategoryId.WILD_CARD) {
                        assertEquals(category, problem.sourceCategoryId)
                        assertEquals(tier, problem.sourceTier)
                    }
                    val specTier = Catalog.tier(problem.sourceCategoryId, problem.sourceTier)
                    if (specTier.tolerancePercent != null) {
                        assertEquals(GradingMode.TOLERANCE, problem.gradingMode)
                        assertEquals(specTier.tolerancePercent, problem.tolerancePercent)
                        assertTrue(problem.allowDecimal)
                    } else if (problem.sourceCategoryId != CategoryId.WILD_CARD) {
                        assertTrue(
                            problem.gradingMode == GradingMode.EXACT_INTEGER ||
                                problem.gradingMode == GradingMode.EXACT_DECIMAL,
                        )
                    }
                    assertInvariants(problem)
                }
            }
        }
    }

    @Test
    fun arithmeticAnswersAreExactIntegers() {
        val exactCategories = listOf(
            CategoryId.ADD_SUB,
            CategoryId.MULTIPLY_SQUARE,
            CategoryId.INTERMEDIATE_MUL,
            CategoryId.DIVISION,
            CategoryId.ADVANCED_MUL,
        )
        exactCategories.forEach { category ->
            Catalog.spec(category).tiers.forEach { specTier ->
                val tier = specTier.index
                repeat(25) { seed ->
                    val problem = ProblemFactory.next(category, tier, progress, Random(seed.toLong() + 99))
                    assertEquals(GradingMode.EXACT_INTEGER, problem.gradingMode)
                    assertEquals(problem.exactAnswer, problem.exactAnswer.toLong().toDouble(), 0.0)
                    assertTrue(problem.exactAnswer >= 0.0)
                    val graded = Grading.grade(problem, problem.exactAnswer.toLong().toString())
                    assertTrue("${problem.prompt} should accept ${problem.exactAnswer}", graded.correct)
                }
            }
        }
    }

    @Test
    fun subtractionNeverGoesNegative() {
        Catalog.spec(CategoryId.ADD_SUB).tiers.forEach { specTier ->
            val tier = specTier.index
            repeat(50) { seed ->
                val problem = ProblemFactory.next(CategoryId.ADD_SUB, tier, progress, Random(seed + 7L))
                if ("−" in problem.prompt) {
                    assertTrue(problem.exactAnswer >= 0.0)
                    val parts = problem.prompt.split("−").map { it.trim().replace(",", "").toInt() }
                    assertEquals(parts[0] - parts[1], problem.exactAnswer.toInt())
                    assertTrue(parts[0] > parts[1])
                }
            }
        }
    }

    @Test
    fun divisionIsExactAndNeverByZero() {
        Catalog.spec(CategoryId.DIVISION).tiers.forEach { specTier ->
            val tier = specTier.index
            repeat(50) { seed ->
                val problem = ProblemFactory.next(CategoryId.DIVISION, tier, progress, Random(seed + 3L))
                if (problem.prompt.startsWith("Divisible?")) {
                    assertTrue(problem.exactAnswer == 0.0 || problem.exactAnswer == 1.0)
                    val match = Regex("""Divisible\? ([0-9,]+) by ([0-9]+)""").find(problem.prompt)
                    assertNotNull(match)
                    val n = match!!.groupValues[1].replace(",", "").toInt()
                    val d = match.groupValues[2].toInt()
                    assertTrue(d != 0)
                    val yes = n % d == 0
                    assertEquals(if (yes) 1.0 else 0.0, problem.exactAnswer, 0.0)
                } else {
                    val parts = problem.prompt.split("÷").map { it.trim().replace(",", "").toInt() }
                    assertTrue(parts[1] != 0)
                    assertEquals(0, parts[0] % parts[1])
                    assertEquals(parts[0] / parts[1], problem.exactAnswer.toInt())
                    if (tier in 1..2) {
                        assertTrue(parts[0] in 100..999)
                        assertTrue(parts[1] in 3..9)
                    }
                    if (tier in 3..4) {
                        assertTrue(parts[0] in 1000..9999)
                    }
                    if (tier in 5..6) {
                        assertTrue(parts[0] in 100..999)
                        assertTrue(parts[1] in 11..36)
                    }
                    if (tier in 7..8) {
                        assertTrue(parts[0] in 1000..9999)
                        assertTrue(parts[1] in 11..36)
                    }
                }
            }
        }
    }

    @Test
    fun multiplicationPromptsMatchAnswers() {
        listOf(CategoryId.MULTIPLY_SQUARE, CategoryId.INTERMEDIATE_MUL, CategoryId.ADVANCED_MUL).forEach { category ->
            Catalog.spec(category).tiers.forEach { specTier ->
                val tier = specTier.index
                repeat(20) { seed ->
                    val problem = ProblemFactory.next(category, tier, progress, Random(seed + 11L))
                    when {
                        "³" in problem.prompt -> {
                            val n = problem.prompt.removeSuffix("³").toInt()
                            assertEquals((n * n * n).toDouble(), problem.exactAnswer, 0.0)
                        }
                        "²" in problem.prompt -> {
                            val n = problem.prompt.removeSuffix("²").toInt()
                            assertEquals((n * n).toDouble(), problem.exactAnswer, 0.0)
                        }
                        "×" in problem.prompt -> {
                            val parts = problem.prompt.split("×").map { it.trim().replace(",", "").toInt() }
                            assertEquals((parts[0] * parts[1]).toDouble(), problem.exactAnswer, 0.0)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun generatedHintsStayOneLine() {
        CategoryId.entries.forEach { category ->
            Catalog.spec(category).tiers.forEach { specTier ->
                val tier = specTier.index
                val problem = ProblemFactory.next(category, tier, progress, Random(1234))
                assertFalse(problem.trickHint.contains('\n'))
                assertTrue(problem.trickHint.length <= 180)
            }
        }
    }

    private fun assertInvariants(problem: Problem) {
        if (problem.gradingMode == GradingMode.TOLERANCE) {
            val pct = problem.tolerancePercent ?: error("tolerance missing")
            assertTrue(pct == 2.0 || pct == 3.0)
            val exact = problem.exactAnswer
            assertTrue(Grading.grade(problem, Format.compactNumber(exact, 4).replace(",", "")).correct)
            val inside = exact * (1.0 + (pct - 0.2) / 100.0)
            assertTrue(Grading.withinTolerance(inside, exact, pct))
            val outside = exact * (1.0 + (pct + 1.5) / 100.0)
            if (abs(exact) > 1.0) {
                assertFalse(Grading.withinTolerance(outside, exact, pct))
            }
        }
        if ("÷" in problem.prompt) {
            val divisor = problem.prompt.substringAfter("÷").trim().replace(",", "").toDoubleOrNull()
            if (divisor != null) assertTrue(divisor != 0.0)
        }
    }
}
