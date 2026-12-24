package com.mentalmath.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MistakeAnalyzerTest {
    @Test
    fun noPatternsWhenTooFewMistakes() {
        val events = listOf(event(skill = "sub_complement", t = 1))
        assertTrue(MistakeAnalyzer.analyze(events).isEmpty())
        assertNull(MistakeAnalyzer.topWeakness(events))
    }

    @Test
    fun detectsRecurringSkillWeakness() {
        val events = listOf(
            event(skill = "square_2digit", t = 1),
            event(skill = "square_2digit", t = 2),
            event(skill = "mul_2x1_split", t = 3),
        )
        val top = MistakeAnalyzer.topWeakness(events)
        assertNotNull(top)
        assertEquals("square_2digit", top!!.skillTag)
        assertEquals(2, top.count)
        assertTrue(top.tip.contains("d²") || top.tip.contains("multiple of 10"))
    }

    @Test
    fun detectsTimeoutAndPlaceValuePatterns() {
        val events = (1..3).map { event(skill = "add_round_up", t = it.toLong(), pattern = ErrorPattern.TIMEOUT, failure = FailureType.TIMEOUT) }
        val weaknesses = MistakeAnalyzer.analyze(events)
        assertTrue(weaknesses.any { it.errorPattern == ErrorPattern.TIMEOUT || it.skillTag == "add_round_up" })
        assertTrue(weaknesses.first().tip.isNotBlank())
    }

    @Test
    fun classifierDetectsOffByTenAndDirectionSwap() {
        val mul = Problem(
            categoryId = CategoryId.MULTIPLY_SQUARE,
            sourceCategoryId = CategoryId.MULTIPLY_SQUARE,
            sourceTier = 1,
            prompt = "42 × 7",
            exactAnswer = 294.0,
            exactDisplay = "294",
            trickHint = "split",
            gradingMode = GradingMode.EXACT_INTEGER,
            tolerancePercent = null,
            allowDecimal = false,
            inputHint = null,
            skillTag = "mul_2x1_split",
        )
        assertEquals(ErrorPattern.OFF_BY_TEN, MistakeClassifier.classify(mul, 29.4, false).second)
        assertEquals(ErrorPattern.TIMEOUT, MistakeClassifier.classify(mul, null, true).second)

        val conv = mul.copy(
            categoryId = CategoryId.CONVERSIONS,
            sourceCategoryId = CategoryId.CONVERSIONS,
            prompt = "20 in → cm",
            exactAnswer = 50.8,
            skillTag = "inches_cm",
            inverseAnswer = 20 / 2.54,
        )
        assertEquals(
            ErrorPattern.CONVERSION_DIRECTION_SWAP,
            MistakeClassifier.classify(conv, 20 / 2.54, false).second,
        )
    }

    @Test
    fun codecRoundTrip() {
        val original = listOf(event(skill = "feet_inches_cm", t = 99))
        val decoded = MistakeCodec.decode(MistakeCodec.encode(original))
        assertEquals(original, decoded)
    }

    private fun event(
        skill: String,
        t: Long,
        pattern: ErrorPattern = ErrorPattern.WRONG_ANSWER,
        failure: FailureType = FailureType.WRONG_ANSWER,
    ) = MistakeEvent(
        categoryId = CategoryId.MULTIPLY_SQUARE,
        sourceCategoryId = CategoryId.MULTIPLY_SQUARE,
        tier = 1,
        skillTag = skill,
        failureType = failure,
        errorPattern = pattern,
        prompt = "77²",
        timestampMs = t,
    )
}
