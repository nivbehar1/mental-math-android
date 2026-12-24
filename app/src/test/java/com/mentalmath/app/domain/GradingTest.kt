package com.mentalmath.app.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GradingTest {
    private val exact = Problem(
        categoryId = CategoryId.ADD_SUB,
        sourceCategoryId = CategoryId.ADD_SUB,
        sourceTier = 1,
        prompt = "47 + 32",
        exactAnswer = 79.0,
        exactDisplay = "79",
        trickHint = "Left to right",
        gradingMode = GradingMode.EXACT_INTEGER,
        tolerancePercent = null,
        allowDecimal = false,
        inputHint = null,
    )

    private val estimate = exact.copy(
        categoryId = CategoryId.GUESSTIMATION,
        sourceCategoryId = CategoryId.GUESSTIMATION,
        prompt = "Estimate 40 × 40",
        exactAnswer = 1600.0,
        exactDisplay = "1,600",
        gradingMode = GradingMode.TOLERANCE,
        tolerancePercent = 3.0,
        allowDecimal = true,
    )

    @Test
    fun exactIntegerAcceptsTheTrueAnswer() {
        assertTrue(Grading.grade(exact, "79").correct)
        assertTrue(Grading.grade(exact, "79.0").correct)
        assertFalse(Grading.grade(exact, "80").correct)
        assertFalse(Grading.grade(exact, "").correct)
        assertFalse(Grading.grade(exact, "79.2").correct)
    }

    @Test
    fun toleranceAcceptsEarlyAndRejectsFarAnswers() {
        assertTrue(Grading.grade(estimate, "1600").correct)
        assertTrue(Grading.grade(estimate, "1640").correct) // +2.5%
        assertTrue(Grading.grade(estimate, "1552").correct) // -3%
        assertFalse(Grading.grade(estimate, "1660").correct) // +3.75%
        assertFalse(Grading.grade(estimate, "1500").correct)
    }

    @Test
    fun tighterToleranceOnHigherTiers() {
        val tight = estimate.copy(tolerancePercent = 2.0)
        assertTrue(Grading.grade(tight, "1632").correct) // +2%
        assertFalse(Grading.grade(tight, "1640").correct) // +2.5%
    }

    @Test
    fun parseStripsGroupingCommas() {
        assertTrue(Grading.parse("1,255") == 1255.0)
        assertTrue(Grading.parse(" 12.6 ") == 12.6)
    }
}
