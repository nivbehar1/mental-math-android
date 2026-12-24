package com.mentalmath.app.domain

import kotlin.math.abs

enum class FailureType {
    WRONG_ANSWER,
    TIMEOUT,
}

enum class ErrorPattern {
    TIMEOUT,
    OFF_BY_TEN,
    OFF_BY_HUNDRED,
    PLACE_VALUE_CARRY,
    CONVERSION_DIRECTION_SWAP,
    WRONG_ANSWER,
}

data class MistakeEvent(
    val categoryId: CategoryId,
    val sourceCategoryId: CategoryId,
    val tier: Int,
    val skillTag: String,
    val failureType: FailureType,
    val errorPattern: ErrorPattern,
    val prompt: String,
    val timestampMs: Long,
)

data class Weakness(
    val categoryId: CategoryId,
    val skillTag: String,
    val errorPattern: ErrorPattern?,
    val count: Int,
    val title: String,
    val tip: String,
)

object MistakeClassifier {
    fun classify(
        problem: Problem,
        userAnswer: Double?,
        timedOut: Boolean,
    ): Pair<FailureType, ErrorPattern> {
        if (timedOut) return FailureType.TIMEOUT to ErrorPattern.TIMEOUT
        val answer = userAnswer ?: return FailureType.WRONG_ANSWER to ErrorPattern.WRONG_ANSWER
        val exact = problem.exactAnswer
        problem.inverseAnswer?.let { inverse ->
            if (abs(answer - inverse) + 1e-9 < abs(answer - exact) && abs(answer - inverse) / maxOf(abs(inverse), 1e-6) <= 0.08) {
                return FailureType.WRONG_ANSWER to ErrorPattern.CONVERSION_DIRECTION_SWAP
            }
        }
        if (exact != 0.0) {
            val ratio = answer / exact
            if (near(ratio, 10.0) || near(ratio, 0.1)) {
                return FailureType.WRONG_ANSWER to ErrorPattern.OFF_BY_TEN
            }
            if (near(ratio, 100.0) || near(ratio, 0.01)) {
                return FailureType.WRONG_ANSWER to ErrorPattern.OFF_BY_HUNDRED
            }
        }
        val delta = abs(answer - exact)
        if (delta == 1.0 || delta == 9.0 || delta == 10.0 || delta == 90.0 || delta == 100.0 || delta == 99.0 || delta == 1000.0) {
            return FailureType.WRONG_ANSWER to ErrorPattern.PLACE_VALUE_CARRY
        }
        return FailureType.WRONG_ANSWER to ErrorPattern.WRONG_ANSWER
    }

    private fun near(value: Double, target: Double): Boolean =
        abs(value - target) <= 0.02 * target
}

object MistakeAnalyzer {
    private const val RECENT_LIMIT = 40
    private const val SKILL_THRESHOLD = 2
    private const val PATTERN_THRESHOLD = 3

    fun analyze(events: List<MistakeEvent>): List<Weakness> {
        if (events.isEmpty()) return emptyList()
        val recent = events.sortedByDescending { it.timestampMs }.take(RECENT_LIMIT)
        val weaknesses = mutableListOf<Weakness>()

        recent.groupBy { it.sourceCategoryId to it.skillTag }
            .filter { it.value.size >= SKILL_THRESHOLD }
            .forEach { (key, group) ->
                val (category, skill) = key
                weaknesses += Weakness(
                    categoryId = category,
                    skillTag = skill,
                    errorPattern = dominantPattern(group),
                    count = group.size,
                    title = skillTitle(category, skill),
                    tip = skillTip(category, skill, dominantPattern(group)),
                )
            }

        recent.groupBy { it.errorPattern }
            .filter { it.key != ErrorPattern.WRONG_ANSWER && it.value.size >= PATTERN_THRESHOLD }
            .forEach { (pattern, group) ->
                val category = group.groupingBy { it.sourceCategoryId }.eachCount().maxBy { it.value }.key
                weaknesses += Weakness(
                    categoryId = category,
                    skillTag = "pattern:${pattern.name.lowercase()}",
                    errorPattern = pattern,
                    count = group.size,
                    title = patternTitle(pattern),
                    tip = patternTip(pattern),
                )
            }

        return weaknesses
            .distinctBy { it.categoryId to it.skillTag }
            .sortedWith(compareByDescending<Weakness> { it.count }.thenBy { it.title })
    }

    fun topWeakness(events: List<MistakeEvent>): Weakness? = analyze(events).firstOrNull()

    private fun dominantPattern(group: List<MistakeEvent>): ErrorPattern? {
        val counts = group.groupingBy { it.errorPattern }.eachCount()
        val best = counts.maxBy { it.value }
        return if (best.value >= 2) best.key else null
    }

    private fun skillTitle(category: CategoryId, skill: String): String {
        val categoryName = Catalog.spec(category).shortTitle
        return "$categoryName · ${skill.replace('_', ' ')}"
    }

    private fun skillTip(category: CategoryId, skill: String, pattern: ErrorPattern?): String {
        val base = when (skill) {
            "add_round_up" -> "When a number ends in 8 or 9, round it up to the next ten or hundred, add, then subtract the overshoot."
            "add_carry_hundreds" -> "Add hundreds first, then tens, then ones, and keep one running total so a carry across 100s stays visible."
            "add_left_to_right" -> "Work left to right: largest place first, then fold in the smaller places."
            "sub_complement" -> "Round the subtrahend up, subtract the clean number, then add back the complement."
            "sub_left_to_right" -> "Subtract tens first, then ones, and only borrow when a place is too small."
            "mul_2x1_round_up" -> "If the 2-digit number ends in 8 or 9, multiply the next ten and subtract one group."
            "mul_2x1_split" -> "Split into tens and ones: 42 × 7 = 280 + 14."
            "mul_3x1" -> "Multiply hundreds, then tens, then ones, holding a single running total."
            "mul_4x1" -> "Multiply thousands, hundreds, tens, then ones, holding a single running total."
            "square_2digit" -> "Shift up and down by d to a multiple of 10, multiply, then add d²."
            "cube_2digit" -> "Square the number first, then multiply that square by the original number."
            "mul_factor" -> "Factor one number into two 1-digit pieces and multiply in sequence."
            "mul_add_split" -> "Split the easier factor into tens + ones and add the two products."
            "mul_sub_split" -> "Round a factor ending in 8 or 9 up, multiply, then subtract the extra group."
            "mul_2x2_general" -> "Choose factor, addition, or subtraction before you start multiplying."
            "div_1digit" -> "Pull the largest clean multiple, subtract, and repeat on the remainder."
            "divisibility" -> "Use the matching rule: digit sum for 3/9, last digits for 4/8, alternating sum for 11."
            "div_2digit" -> "Round the divisor to estimate each quotient digit, then adjust if you overshoot."
            "tip_percent" -> "Build tips from 10%: 15% is 10% plus half, 20% is double 10%, 25% is divide by 4."
            "estimate_add_sub" -> "Round each number to two leading digits before adding or subtracting."
            "estimate_mul" -> "Round the two factors in opposite directions so the errors cancel."
            "estimate_div" -> "Fix the order of magnitude first, then refine the leading digits."
            "square_root" -> "Guess a nearby square root g, compute N ÷ g, and average the two values."
            "rule_70_110" -> "Doubling years ≈ 70 ÷ rate; tripling years ≈ 110 ÷ rate."
            "close_together" -> "Use z(z + a + b) + ab for numbers near a shared base such as 100."
            "square_3digit" -> "Shift around the nearest hundred, multiply, and add d²."
            "mul_3x2" -> "Look for a factor or a zero in the middle before splitting left to right."
            "mul_3x3" -> "Pull close-together pairs toward a base, otherwise split left to right."
            "inches_cm" -> "Inches to cm: ×2.5, then add about 1.5%. Reverse: ×0.4, then subtract about 1.5%."
            "feet_meters" -> "Feet to meters: ÷3, then subtract about 8.5%. Meters to feet: ×3.3."
            "feet_inches_cm" -> "Anchor 5 ft = 152 cm and 6 ft = 183 cm, then add 2.54 cm per inch."
            "sq_ft_sq_m" -> "Sq ft to m²: ÷10, then subtract about 7%. Reverse: ×10, then add about 7.5%."
            "yards_meters" -> "Yards to meters: subtract about 8.5%. Kilometers to yards: ×1,100, then subtract about 0.6%."
            "miles_km" -> "Miles to km: ×1.6. Kilometers to miles: ×0.6, then add about 3%."
            else -> Catalog.spec(category).bestPractices
        }
        val patternNote = when (pattern) {
            ErrorPattern.TIMEOUT -> " These misses are often timeouts — say the first step out loud before the clock gets tight."
            ErrorPattern.OFF_BY_TEN, ErrorPattern.OFF_BY_HUNDRED -> " Several answers were off by a factor of 10 or 100, so check place value before submitting."
            ErrorPattern.PLACE_VALUE_CARRY -> " Watch the carry or borrow; a slip of 1, 9, or 10 usually means a missed place-value step."
            ErrorPattern.CONVERSION_DIRECTION_SWAP -> " Confirm the arrow direction before converting; a swapped direction lands near the inverse value."
            else -> ""
        }
        return base + patternNote
    }

    private fun patternTitle(pattern: ErrorPattern): String = when (pattern) {
        ErrorPattern.TIMEOUT -> "Speed timeouts"
        ErrorPattern.OFF_BY_TEN -> "Off-by-10 place value"
        ErrorPattern.OFF_BY_HUNDRED -> "Off-by-100 place value"
        ErrorPattern.PLACE_VALUE_CARRY -> "Carry / place-value slips"
        ErrorPattern.CONVERSION_DIRECTION_SWAP -> "Conversion direction swaps"
        ErrorPattern.WRONG_ANSWER -> "Repeated misses"
    }

    private fun patternTip(pattern: ErrorPattern): String = when (pattern) {
        ErrorPattern.TIMEOUT -> "On tight clocks, lock the first trick in the opening second and submit a clean estimate rather than freezing."
        ErrorPattern.OFF_BY_TEN -> "After you finish, check whether the answer should be about 10 times larger or smaller."
        ErrorPattern.OFF_BY_HUNDRED -> "Write the hundreds place first so a missing or extra zero is obvious."
        ErrorPattern.PLACE_VALUE_CARRY -> "Keep a running total and re-check the ones digit; carry slips usually miss by 1, 9, or 10."
        ErrorPattern.CONVERSION_DIRECTION_SWAP -> "Read the arrow twice: the unit on the right is the unit you must produce."
        ErrorPattern.WRONG_ANSWER -> "Slow down on the first step of the matching chapter trick, then submit."
    }
}

object MistakeCodec {
    fun encode(events: List<MistakeEvent>): String =
        events.joinToString("\n") { event ->
            listOf(
                event.categoryId.name,
                event.sourceCategoryId.name,
                event.tier.toString(),
                event.skillTag,
                event.failureType.name,
                event.errorPattern.name,
                event.prompt.replace("|", "/").replace("\n", " "),
                event.timestampMs.toString(),
            ).joinToString("|")
        }

    fun decode(raw: String?): List<MistakeEvent> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 8) return@mapNotNull null
            runCatching {
                MistakeEvent(
                    categoryId = CategoryId.valueOf(parts[0]),
                    sourceCategoryId = CategoryId.valueOf(parts[1]),
                    tier = parts[2].toInt(),
                    skillTag = parts[3],
                    failureType = FailureType.valueOf(parts[4]),
                    errorPattern = ErrorPattern.valueOf(parts[5]),
                    prompt = parts[6],
                    timestampMs = parts[7].toLong(),
                )
            }.getOrNull()
        }.toList()
    }
}
