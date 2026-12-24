package com.mentalmath.app.domain

import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

internal class Rng(private val random: Random) {
    fun int(range: IntRange): Int = random.nextInt(range.first, range.last + 1)
    fun <T> pick(items: List<T>): T = items[random.nextInt(items.size)]
    fun <T> pick(items: Array<T>): T = items[random.nextInt(items.size)]
    fun chance(p: Double): Boolean = random.nextDouble() < p
    fun bool(): Boolean = random.nextBoolean()
}

object Generators {
    fun generate(
        categoryId: CategoryId,
        tier: Int,
        random: Random,
        unlocked: Map<CategoryId, Int> = emptyMap(),
    ): Problem {
        val rng = Rng(random)
        return when (categoryId) {
            CategoryId.ADD_SUB -> addSub(tier, rng)
            CategoryId.MULTIPLY_SQUARE -> basicMul(tier, rng)
            CategoryId.INTERMEDIATE_MUL -> intermediate(tier, rng)
            CategoryId.DIVISION -> division(tier, rng)
            CategoryId.GUESSTIMATION -> guesstimation(tier, rng)
            CategoryId.ADVANCED_MUL -> squaringCubes(tier, rng)
            CategoryId.CONVERSIONS -> conversions(tier, rng)
            CategoryId.WILD_CARD -> wildCard(tier, rng, unlocked, random)
        }
    }

    private fun addSub(tier: Int, rng: Rng): Problem {
        val addition = rng.bool()
        return when (tier) {
            1, 2 -> if (addition) add2(rng) else sub2(rng)
            3, 4 -> if (addition) add3x2(rng) else sub3x2(rng)
            5, 6 -> if (addition) add3(rng) else sub3(rng)
            else -> if (addition) add4(rng) else sub4(rng)
        }.copy(sourceTier = tier)
    }

    private fun add2(rng: Rng): Problem {
        val roundUp = rng.chance(0.55)
        val a = rng.int(13..89)
        val b = if (roundUp) rng.pick(listOf(18, 19, 28, 29, 38, 39, 48, 49, 58, 59)) else rng.int(12..79)
        val sum = a + b
        val hint = if (endsHigh(b) || endsHigh(a)) {
            val near = if (endsHigh(b)) b else a
            val other = if (endsHigh(b)) a else b
            val up = ((near + 9) / 10) * 10
            val over = up - near
            "Round $near up to $up: $other + $up − $over = $sum"
        } else {
            val tens = (b / 10) * 10
            val ones = b % 10
            "Left to right: $a + $tens = ${a + tens}, then + $ones = $sum"
        }
        return exactInt(
            CategoryId.ADD_SUB,
            "${Format.groupedInt(a)} + ${Format.groupedInt(b)}",
            sum.toLong(),
            hint,
            if (endsHigh(b) || endsHigh(a)) "add_round_up" else "add_left_to_right",
        )
    }

    private fun sub2(rng: Rng): Problem {
        val a = rng.int(32..99)
        val b = if (rng.chance(0.6)) {
            rng.pick(listOf(17, 18, 19, 27, 28, 29, 37, 38, 39).filter { it < a })
        } else {
            rng.int(11 until a)
        }
        val diff = a - b
        val hint = if (needsBorrow(a, b) || endsHigh(b)) {
            val up = ((b + 9) / 10) * 10
            val comp = up - b
            "Round $b up to $up: $a − $up + $comp = $diff"
        } else {
            "Left to right: $a − ${(b / 10) * 10} = ${a - (b / 10) * 10}, then − ${b % 10} = $diff"
        }
        return exactInt(
            CategoryId.ADD_SUB,
            "$a − $b",
            diff.toLong(),
            hint,
            if (needsBorrow(a, b) || endsHigh(b)) "sub_complement" else "sub_left_to_right",
        )
    }

    private fun add3x2(rng: Rng): Problem {
        val a = rng.int(124..876)
        val b = if (rng.chance(0.55)) {
            rng.pick(listOf(18, 19, 28, 29, 38, 39, 48, 49, 58, 59, 68, 69, 78, 79))
        } else {
            rng.int(12..89)
        }
        val sum = a + b
        val hint = if (endsHigh(b)) {
            val up = ((b + 9) / 10) * 10
            val over = up - b
            "Round $b up to $up: ${Format.groupedInt(a)} + $up − $over = ${Format.groupedInt(sum)}"
        } else {
            val tens = (b / 10) * 10
            val ones = b % 10
            "Left to right: ${Format.groupedInt(a)} + $tens = ${Format.groupedInt(a + tens)}, then + $ones = ${Format.groupedInt(sum)}"
        }
        return exactInt(
            CategoryId.ADD_SUB,
            "${Format.groupedInt(a)} + $b",
            sum.toLong(),
            hint,
            if (endsHigh(b)) "add_round_up" else "add_left_to_right",
        )
    }

    private fun sub3x2(rng: Rng): Problem {
        val a = rng.int(124..876)
        val b = if (rng.chance(0.6)) {
            rng.pick(listOf(17, 18, 19, 27, 28, 29, 37, 38, 39, 47, 48, 49).filter { it < a })
        } else {
            rng.int(12..minOf(89, a - 1))
        }
        val diff = a - b
        val hint = if (needsBorrow(a, b) || endsHigh(b)) {
            val up = ((b + 9) / 10) * 10
            val comp = up - b
            "Round $b up to $up: ${Format.groupedInt(a)} − $up + $comp = ${Format.groupedInt(diff)}"
        } else {
            "Left to right: ${Format.groupedInt(a)} − ${(b / 10) * 10} = ${Format.groupedInt(a - (b / 10) * 10)}, then − ${b % 10} = ${Format.groupedInt(diff)}"
        }
        return exactInt(
            CategoryId.ADD_SUB,
            "${Format.groupedInt(a)} − $b",
            diff.toLong(),
            hint,
            if (needsBorrow(a, b) || endsHigh(b)) "sub_complement" else "sub_left_to_right",
        )
    }

    private fun add3(rng: Rng): Problem {
        val a = rng.int(124..876)
        val b = if (rng.chance(0.6)) {
            rng.pick(listOf(178, 189, 196, 248, 279, 296, 348, 389, 397, 468, 479, 496, 548, 579, 596))
        } else {
            rng.int(112..689)
        }
        val sum = a + b
        val hint = if (endsHigh(b) || b % 100 >= 90) {
            val up = ((b + 99) / 100) * 100
            val over = up - b
            "Round $b up to ${Format.groupedInt(up)}: ${Format.groupedInt(a)} + ${Format.groupedInt(up)} − $over = ${Format.groupedInt(sum)}"
        } else {
            val hundreds = (b / 100) * 100
            val rest = b - hundreds
            "Left to right: ${Format.groupedInt(a)} + $hundreds = ${Format.groupedInt(a + hundreds)}, then + $rest = ${Format.groupedInt(sum)}"
        }
        return exactInt(
            CategoryId.ADD_SUB,
            "${Format.groupedInt(a)} + ${Format.groupedInt(b)}",
            sum.toLong(),
            hint,
            if (endsHigh(b) || b % 100 >= 90) "add_carry_hundreds" else "add_left_to_right",
        )
    }

    private fun sub3(rng: Rng): Problem {
        val a = rng.int(420..980)
        val b = if (rng.chance(0.65)) {
            rng.pick(listOf(178, 189, 237, 279, 348, 369, 458, 479, 537, 568, 579).filter { it < a })
        } else {
            rng.int(112 until a)
        }
        val diff = a - b
        val hint = if (needsBorrow(a, b) || endsHigh(b)) {
            val up = ((b + 99) / 100) * 100
            val comp = up - b
            "Complement: $a − $up + $comp = $diff"
        } else {
            "Left to right subtraction from ${Format.groupedInt(a)}: result $diff"
        }
        return exactInt(
            CategoryId.ADD_SUB,
            "${Format.groupedInt(a)} − ${Format.groupedInt(b)}",
            diff.toLong(),
            hint,
            if (needsBorrow(a, b) || endsHigh(b)) "sub_complement" else "sub_left_to_right",
        )
    }

    private fun add4(rng: Rng): Problem {
        val a = rng.int(1246..8642)
        val b = if (rng.chance(0.6)) {
            rng.pick(listOf(178, 189, 279, 348, 389, 468, 496, 579, 596, 678, 689))
        } else {
            rng.int(126..897)
        }
        val sum = a + b
        val hint = if (endsHigh(b) || b % 100 >= 90) {
            val up = ((b + 99) / 100) * 100
            "Round $b up to $up: ${Format.groupedInt(a)} + $up − ${up - b} = ${Format.groupedInt(sum)}"
        } else {
            "Left to right: add hundreds of $b first, then the rest → ${Format.groupedInt(sum)}"
        }
        return exactInt(
            CategoryId.ADD_SUB,
            "${Format.groupedInt(a)} + ${Format.groupedInt(b)}",
            sum.toLong(),
            hint,
            if (endsHigh(b) || b % 100 >= 90) "add_carry_hundreds" else "add_left_to_right",
        )
    }

    private fun sub4(rng: Rng): Problem {
        val a = rng.int(1246..8765)
        val b = if (rng.chance(0.65)) {
            rng.pick(listOf(178, 189, 279, 348, 389, 468, 479, 537, 568, 579, 648).filter { it < a })
        } else {
            rng.int(126 until minOf(a, 980))
        }
        val diff = a - b
        val up = ((b + 99) / 100) * 100
        val hint = if (needsBorrow(a, b) || endsHigh(b) || b % 100 >= 70) {
            "Complement: ${Format.groupedInt(a)} − $up + ${up - b} = ${Format.groupedInt(diff)}"
        } else {
            "Left to right: ${Format.groupedInt(a)} − ${Format.groupedInt(b)} = ${Format.groupedInt(diff)}"
        }
        return exactInt(
            CategoryId.ADD_SUB,
            "${Format.groupedInt(a)} − ${Format.groupedInt(b)}",
            diff.toLong(),
            hint,
            if (needsBorrow(a, b) || endsHigh(b) || b % 100 >= 70) "sub_complement" else "sub_left_to_right",
        )
    }

    private fun basicMul(tier: Int, rng: Rng): Problem {
        val problem = when (tier) {
            1, 2 -> mul2x1(rng)
            3, 4 -> mul3x1(rng)
            else -> mul4x1(rng)
        }
        return problem.copy(sourceTier = tier)
    }

    private fun mul2x1(rng: Rng): Problem {
        val a = if (rng.chance(0.5)) {
            rng.pick(listOf(18, 19, 28, 29, 38, 39, 48, 49, 58, 59, 68, 69, 78, 79, 88, 89))
        } else {
            rng.int(12..87)
        }
        val b = rng.int(3..9)
        val product = a * b
        val hint = if (endsHigh(a)) {
            val up = ((a + 9) / 10) * 10
            "Round $a up to $up: $up × $b − ${up - a} × $b = $product"
        } else {
            val tens = (a / 10) * 10
            "Split: $tens × $b + ${a % 10} × $b = $product"
        }
        return exactInt(
            CategoryId.MULTIPLY_SQUARE,
            "$a × $b",
            product.toLong(),
            hint,
            if (endsHigh(a)) "mul_2x1_round_up" else "mul_2x1_split",
        )
    }

    private fun mul3x1(rng: Rng): Problem {
        val a = if (rng.chance(0.35)) {
            rng.pick(listOf(125, 150, 175, 225, 250, 275, 304, 320, 405, 450, 508, 625, 750))
        } else {
            rng.int(112..876)
        }
        val b = rng.int(3..9)
        val product = a * b
        val hint = if (a % 10 >= 8) {
            val up = ((a + 9) / 10) * 10
            "Round $a up to $up: $up × $b − ${(up - a) * b} = ${Format.groupedInt(product)}"
        } else {
            "Left to right: ${a / 100}00 × $b, then tens, then ones → ${Format.groupedInt(product)}"
        }
        return exactInt(
            CategoryId.MULTIPLY_SQUARE,
            "${Format.groupedInt(a)} × $b",
            product.toLong(),
            hint,
            "mul_3x1",
        )
    }

    private fun mul4x1(rng: Rng): Problem {
        val a = if (rng.chance(0.3)) {
            rng.pick(listOf(1_025, 1_250, 1_500, 2_040, 2_500, 3_200, 4_050, 4_500, 5_008, 6_250, 7_500))
        } else {
            rng.int(1_112..8_764)
        }
        val b = rng.int(3..9)
        val product = a * b
        val hint = if (a % 10 >= 8) {
            val up = ((a + 9) / 10) * 10
            "Round ${Format.groupedInt(a)} up to ${Format.groupedInt(up)}: ${Format.groupedInt(up)} × $b − ${(up - a) * b} = ${Format.groupedInt(product)}"
        } else {
            "Left to right: thousands, hundreds, tens, then ones → ${Format.groupedInt(product)}"
        }
        return exactInt(
            CategoryId.MULTIPLY_SQUARE,
            "${Format.groupedInt(a)} × $b",
            product.toLong(),
            hint,
            "mul_4x1",
        )
    }

    private fun square2(rng: Rng): Problem {
        val n = rng.int(11..99)
        val nearest = ((n + 5) / 10) * 10
        val d = abs(n - nearest)
        val other = n - (nearest - n)
        val square = n * n
        val hint = if (d == 0) {
            "$n² = ${Format.groupedInt(square)}"
        } else {
            "Shift by $d: $nearest × $other + ${d * d} = ${Format.groupedInt(square)}"
        }
        return exactInt(CategoryId.ADVANCED_MUL, "$n²", square.toLong(), hint, "square_2digit")
    }

    private fun intermediate(tier: Int, rng: Rng): Problem {
        val problem = when (tier) {
            1, 2 -> factor2x2(rng)
            3, 4 -> friendly2x2(rng)
            5, 6 -> any2x2(rng)
            else -> mul3x2General(rng)
        }
        return problem.copy(sourceTier = tier)
    }

    private val factorable = listOf(
        12, 14, 15, 16, 18, 21, 24, 25, 27, 28, 32, 35, 36, 42, 45, 48, 49, 54, 56, 63, 64, 72, 81,
    )

    private fun factorPair(n: Int): Pair<Int, Int> {
        for (f in 9 downTo 2) {
            if (n % f == 0) {
                val g = n / f
                if (g in 2..9) return f to g
            }
        }
        return n to 1
    }

    private fun factor2x2(rng: Rng): Problem {
        val factorableN = rng.pick(factorable)
        val other = rng.int(12..89)
        val (left, right) = if (rng.bool()) factorableN to other else other to factorableN
        val product = left * right
        val (f, g) = factorPair(factorableN)
        val hint = "Factor $factorableN = $f × $g: $other × $f × $g = ${Format.groupedInt(product)}"
        return exactInt(CategoryId.INTERMEDIATE_MUL, "$left × $right", product.toLong(), hint, "mul_factor")
    }

    private fun friendly2x2(rng: Rng): Problem {
        val friendly = rng.pick(
            listOf(11, 12, 18, 19, 21, 22, 28, 29, 31, 32, 38, 39, 41, 48, 49, 51, 58, 59, 61, 68, 69, 71, 78, 79, 81, 88, 89, 91, 92, 96, 97, 98, 99),
        )
        val other = rng.int(13..87)
        val (a, b) = if (rng.bool()) friendly to other else other to friendly
        val product = a * b
        val hint = when {
            friendly % 10 >= 8 || friendly >= 96 -> {
                val up = if (friendly >= 96) 100 else ((friendly + 9) / 10) * 10
                "Round $friendly up to $up: $up × $other − ${(up - friendly) * other} = ${Format.groupedInt(product)}"
            }
            friendly % 10 <= 2 -> {
                val tens = (friendly / 10) * 10
                "Split $friendly = $tens + ${friendly % 10}: $tens × $other + ${(friendly % 10) * other} = ${Format.groupedInt(product)}"
            }
            else -> "Use the cleaner split on $friendly × $other = ${Format.groupedInt(product)}"
        }
        return exactInt(
            CategoryId.INTERMEDIATE_MUL,
            "$a × $b",
            product.toLong(),
            hint,
            if (friendly % 10 >= 8 || friendly >= 96) "mul_sub_split" else "mul_add_split",
        )
    }

    private fun any2x2(rng: Rng): Problem {
        val a = rng.int(12..89)
        val b = rng.int(12..89)
        val product = a * b
        val hint = when {
            a in factorable || b in factorable -> {
                val f = if (a in factorable) a else b
                val other = if (f == a) b else a
                val (x, y) = factorPair(f)
                "Factor $f = $x × $y: $other × $x × $y = ${Format.groupedInt(product)}"
            }
            a % 10 >= 8 || b % 10 >= 8 -> {
                val near = if (a % 10 >= 8) a else b
                val other = if (near == a) b else a
                val up = ((near + 9) / 10) * 10
                "Round $near up to $up: $up × $other − ${(up - near) * other} = ${Format.groupedInt(product)}"
            }
            else -> {
                val split = if (a % 10 <= b % 10) a else b
                val other = if (split == a) b else a
                val tens = (split / 10) * 10
                "Split $split = $tens + ${split % 10}: $tens × $other + ${(split % 10) * other} = ${Format.groupedInt(product)}"
            }
        }
        return exactInt(CategoryId.INTERMEDIATE_MUL, "$a × $b", product.toLong(), hint, "mul_2x2_general")
    }

    private fun division(tier: Int, rng: Rng): Problem {
        val problem = when (tier) {
            1, 2 -> div1(rng, digits = 3)
            3, 4 -> if (rng.chance(0.45)) divisibility(rng, tier) else div1(rng, digits = 4)
            5, 6 -> div2(rng, fourDigit = false)
            else -> div2(rng, fourDigit = true)
        }
        return problem.copy(sourceTier = tier)
    }

    private fun div1(rng: Rng, digits: Int): Problem {
        val divisor = rng.int(3..9)
        val minDividend = if (digits == 3) 100 else 1000
        val maxDividend = if (digits == 3) 999 else 9999
        val minQ = (minDividend + divisor - 1) / divisor
        val maxQ = maxDividend / divisor
        val quotient = rng.int(minQ..maxQ)
        val dividend = divisor * quotient
        val q = dividend / divisor
        val hint = if (dividend % 2 == 0 && divisor % 2 == 0) {
            "Halve both: ${dividend / 2} ÷ ${divisor / 2} = $q"
        } else {
            "Left to right: pull the largest clean multiple of $divisor from ${Format.groupedInt(dividend)} → $q"
        }
        return exactInt(
            CategoryId.DIVISION,
            "${Format.groupedInt(dividend)} ÷ $divisor",
            q.toLong(),
            hint,
            "div_1digit",
        )
    }

    private fun divisibility(rng: Rng, tier: Int): Problem {
        val divisor = rng.pick(listOf(3, 4, 5, 6, 7, 8, 9, 11, 13))
        val yes = rng.bool()
        var n = rng.int(120..9876)
        n = if (yes) {
            val q = maxOf(2, n / divisor)
            q * divisor
        } else {
            val candidate = n + (1 + rng.int(0 until (divisor - 1).coerceAtLeast(1)))
            if (candidate % divisor == 0) candidate + 1 else candidate
        }
        val divisible = n % divisor == 0
        val answer = if (divisible) 1L else 0L
        val hint = divisibilityHint(n, divisor, divisible)
        return Problem(
            categoryId = CategoryId.DIVISION,
            sourceCategoryId = CategoryId.DIVISION,
            sourceTier = tier,
            prompt = "Divisible? ${Format.groupedInt(n)} by $divisor",
            exactAnswer = answer.toDouble(),
            exactDisplay = if (divisible) "1 (yes)" else "0 (no)",
            trickHint = hint,
            gradingMode = GradingMode.EXACT_INTEGER,
            tolerancePercent = null,
            allowDecimal = false,
            inputHint = "Enter 1 for yes, 0 for no",
            skillTag = "divisibility",
        )
    }

    private fun divisibilityHint(n: Int, d: Int, yes: Boolean): String {
        val verdict = if (yes) "yes" else "no"
        return when (d) {
            3, 9 -> {
                val sum = n.toString().sumOf { it - '0' }
                "Digit sum $sum ${if (sum % d == 0) "is" else "is not"} divisible by $d → $verdict"
            }
            4 -> {
                val last = n % 100
                "Last two digits $last ${if (last % 4 == 0) "are" else "are not"} divisible by 4 → $verdict"
            }
            8 -> {
                val last = n % 1000
                "Last three digits $last ${if (last % 8 == 0) "are" else "are not"} divisible by 8 → $verdict"
            }
            5 -> "Ends in ${n % 10} → $verdict for ÷5"
            6 -> "Needs ÷2 and ÷3; ${Format.groupedInt(n)} ÷ 6 → $verdict"
            11 -> {
                val digits = n.toString().map { it - '0' }
                val alt = digits.mapIndexed { i, v -> if (i % 2 == 0) v else -v }.sum()
                "Alternating sum $alt ${if (alt % 11 == 0) "is" else "is not"} divisible by 11 → $verdict"
            }
            else -> "${Format.groupedInt(n)} ÷ $d = ${n / d} remainder ${n % d} → $verdict"
        }
    }

    private fun div2(rng: Rng, fourDigit: Boolean): Problem {
        val divisor = rng.pick(listOf(11, 12, 13, 14, 15, 16, 18, 21, 22, 24, 25, 27, 28, 32, 35, 36))
        val minDividend = if (fourDigit) 1000 else 100
        val maxDividend = if (fourDigit) 9999 else 999
        val minQ = maxOf(2, (minDividend + divisor - 1) / divisor)
        val maxQ = maxDividend / divisor
        val quotient = rng.int(minQ..maxQ)
        val dividend = divisor * quotient
        val q = dividend / divisor
        val hint = when {
            divisor % 5 == 0 -> "Double both to simplify ÷$divisor, then divide → $q"
            dividend % 2 == 0 && divisor % 2 == 0 -> "Halve both numbers, then divide left to right → $q"
            else -> "Round $divisor to estimate each digit of ${Format.groupedInt(dividend)} ÷ $divisor → $q"
        }
        return exactInt(
            CategoryId.DIVISION,
            "${Format.groupedInt(dividend)} ÷ $divisor",
            q.toLong(),
            hint,
            "div_2digit",
        )
    }

    private fun guesstimation(tier: Int, rng: Rng): Problem {
        val tol = Catalog.tier(CategoryId.GUESSTIMATION, tier).tolerancePercent
        val problem = when (tier) {
            1, 2 -> if (rng.bool()) tip(rng) else estimateAddSub(rng)
            3, 4 -> if (rng.bool()) estimateMul(rng) else estimateDiv(rng)
            else -> rng.pick(
                listOf(
                    { tip(rng) },
                    { estimateAddSub(rng) },
                    { estimateMul(rng) },
                    { estimateDiv(rng) },
                    { squareRoot(rng) },
                    { rule70110(rng) },
                ),
            ).invoke()
        }
        return problem.copy(
            sourceTier = tier,
            tolerancePercent = tol,
            gradingMode = GradingMode.TOLERANCE,
            allowDecimal = true,
        )
    }

    private fun tip(rng: Rng): Problem {
        val bill = rng.pick(listOf(24, 28, 36, 42, 48, 54, 64, 72, 80, 84, 96, 120, 16, 18, 32, 45, 60, 75))
        val pct = rng.pick(listOf(10, 15, 20, 25))
        val exact = bill * pct / 100.0
        val hint = when (pct) {
            10 -> "10% of $bill is ${Format.compactNumber(bill / 10.0, 2)}"
            15 -> "10% is ${Format.compactNumber(bill / 10.0, 2)}; add half of that for 15% → ${Format.compactNumber(exact, 2)}"
            20 -> "20% is twice 10% of $bill → ${Format.compactNumber(exact, 2)}"
            else -> "25% is $bill ÷ 4 → ${Format.compactNumber(exact, 2)}"
        }
        return Problem(
            categoryId = CategoryId.GUESSTIMATION,
            sourceCategoryId = CategoryId.GUESSTIMATION,
            sourceTier = 1,
            prompt = "$pct% tip on ${Format.money(bill.toDouble())}",
            exactAnswer = exact,
            exactDisplay = Format.compactNumber(exact, 2),
            trickHint = hint,
            gradingMode = GradingMode.TOLERANCE,
            tolerancePercent = 3.0,
            allowDecimal = true,
            inputHint = null,
            skillTag = "tip_percent",
        )
    }

    private fun estimateAddSub(rng: Rng): Problem {
        val add = rng.bool()
        val a = rng.int(1240..8765)
        val b = rng.int(318..2987)
        return if (add) {
            val exact = (a + b).toDouble()
            Problem(
                categoryId = CategoryId.GUESSTIMATION,
                sourceCategoryId = CategoryId.GUESSTIMATION,
                sourceTier = 1,
                prompt = "Estimate ${Format.groupedInt(a)} + ${Format.groupedInt(b)}",
                exactAnswer = exact,
                exactDisplay = Format.groupedInt(a + b),
                trickHint = "Round to leading digits: ${roundTo(a, 2)} + ${roundTo(b, 2)} ≈ ${Format.groupedInt((exact).toInt())}",
                gradingMode = GradingMode.TOLERANCE,
                tolerancePercent = 3.0,
                allowDecimal = true,
                inputHint = null,
            skillTag = "estimate_add_sub",
            )
        } else {
            val hi = maxOf(a, b + 400)
            val lo = minOf(b, hi - 50)
            val exact = (hi - lo).toDouble()
            Problem(
                categoryId = CategoryId.GUESSTIMATION,
                sourceCategoryId = CategoryId.GUESSTIMATION,
                sourceTier = 1,
                prompt = "Estimate ${Format.groupedInt(hi)} − ${Format.groupedInt(lo)}",
                exactAnswer = exact,
                exactDisplay = Format.groupedInt(hi - lo),
                trickHint = "Round to leading digits: ${roundTo(hi, 2)} − ${roundTo(lo, 2)} ≈ ${Format.groupedInt(hi - lo)}",
                gradingMode = GradingMode.TOLERANCE,
                tolerancePercent = 3.0,
                allowDecimal = true,
                inputHint = null,
            skillTag = "estimate_add_sub",
            )
        }
    }

    private fun estimateMul(rng: Rng): Problem {
        val a = rng.int(18..87)
        val b = rng.int(23..96)
        val exact = (a * b).toDouble()
        val ra = roundTo(a, 1)
        val rb = if (ra >= a) roundDownish(b) else roundUpish(b)
        return Problem(
            categoryId = CategoryId.GUESSTIMATION,
            sourceCategoryId = CategoryId.GUESSTIMATION,
            sourceTier = 2,
            prompt = "Estimate $a × $b",
            exactAnswer = exact,
            exactDisplay = Format.groupedInt(a * b),
            trickHint = "Round opposite ways: $ra × $rb ≈ ${Format.groupedInt(a * b)}",
            gradingMode = GradingMode.TOLERANCE,
            tolerancePercent = 3.0,
            allowDecimal = true,
            inputHint = null,
            skillTag = "estimate_mul",
        )
    }

    private fun estimateDiv(rng: Rng): Problem {
        val divisor = rng.int(12..48)
        val quotient = rng.int(14..76)
        val dividend = divisor * quotient + rng.int(0 until divisor)
        val exact = dividend.toDouble() / divisor.toDouble()
        return Problem(
            categoryId = CategoryId.GUESSTIMATION,
            sourceCategoryId = CategoryId.GUESSTIMATION,
            sourceTier = 2,
            prompt = "Estimate ${Format.groupedInt(dividend)} ÷ $divisor",
            exactAnswer = exact,
            exactDisplay = Format.compactNumber(exact, 2),
            trickHint = "Round $divisor toward a clean factor; ${Format.groupedInt(dividend)} ÷ $divisor ≈ ${Format.compactNumber(exact, 2)}",
            gradingMode = GradingMode.TOLERANCE,
            tolerancePercent = 3.0,
            allowDecimal = true,
            inputHint = null,
            skillTag = "estimate_div",
        )
    }

    private fun squareRoot(rng: Rng): Problem {
        var n = rng.int(20..360)
        val root = sqrt(n.toDouble())
        if (abs(root - root.toInt()) < 1e-9) n += 1
        val exact = sqrt(n.toDouble())
        val g = exact.toInt().coerceAtLeast(1)
        return Problem(
            categoryId = CategoryId.GUESSTIMATION,
            sourceCategoryId = CategoryId.GUESSTIMATION,
            sourceTier = 3,
            prompt = "Estimate √$n",
            exactAnswer = exact,
            exactDisplay = Format.compactNumber(exact, 3),
            trickHint = "Guess $g: $n ÷ $g ≈ ${Format.compactNumber(n.toDouble() / g, 2)}, average with $g → ${Format.compactNumber(exact, 2)}",
            gradingMode = GradingMode.TOLERANCE,
            tolerancePercent = 2.0,
            allowDecimal = true,
            inputHint = null,
            skillTag = "square_root",
        )
    }

    private fun rule70110(rng: Rng): Problem {
        val rate = rng.pick(listOf(2, 3, 4, 5, 6, 7, 8, 9, 10))
        val triple = rng.bool()
        val exact = if (triple) 110.0 / rate else 70.0 / rate
        val rule = if (triple) 110 else 70
        val verb = if (triple) "triple" else "double"
        return Problem(
            categoryId = CategoryId.GUESSTIMATION,
            sourceCategoryId = CategoryId.GUESSTIMATION,
            sourceTier = 3,
            prompt = "Years to $verb at $rate%",
            exactAnswer = exact,
            exactDisplay = Format.compactNumber(exact, 2),
            trickHint = "Rule of $rule: $rule ÷ $rate ≈ ${Format.compactNumber(exact, 2)} years",
            gradingMode = GradingMode.TOLERANCE,
            tolerancePercent = 2.0,
            allowDecimal = true,
            inputHint = null,
            skillTag = "rule_70_110",
        )
    }

    private fun squaringCubes(tier: Int, rng: Rng): Problem {
        val problem = when (tier) {
            1, 2 -> square2(rng)
            3, 4 -> square3Near(rng)
            5, 6 -> square3Any(rng)
            else -> cube2(rng)
        }
        return problem.copy(sourceTier = tier)
    }

    private fun cube2(rng: Rng): Problem {
        val n = rng.int(11..25)
        val square = n * n
        val cube = square * n
        val hint = "Square first: $n² = ${Format.groupedInt(square)}, then × $n = ${Format.groupedInt(cube)}"
        return exactInt(CategoryId.ADVANCED_MUL, "$n³", cube.toLong(), hint, "cube_2digit")
    }

    private fun square3Near(rng: Rng): Problem {
        val hundred = rng.pick(listOf(100, 200, 300, 400, 500))
        val d = rng.int(1..8) * if (rng.bool()) 1 else -1
        val n = hundred + d
        val square = n * n
        val hint = "Shift by ${abs(d)}: ${n + d} × ${n - d} + ${d * d} = ${Format.groupedInt(square)}"
        return exactInt(CategoryId.ADVANCED_MUL, "$n²", square.toLong(), hint, "square_3digit")
    }

    private fun mul3x2General(rng: Rng): Problem {
        val three = rng.int(112..876)
        val two = rng.int(13..89)
        val product = three * two
        val hint = "Left to right: $three × ${(two / 10) * 10} + $three × ${two % 10} = ${Format.groupedInt(product)}"
        return exactInt(
            CategoryId.INTERMEDIATE_MUL,
            "${Format.groupedInt(three)} × $two",
            product.toLong(),
            hint,
            "mul_3x2",
        )
    }

    private fun square3Any(rng: Rng): Problem {
        val n = rng.int(101..499)
        val nearest = ((n + 50) / 100) * 100
        val d = n - nearest
        val square = n * n
        val hint = if (d == 0) {
            "$n² = ${Format.groupedInt(square)}"
        } else {
            "Shift by ${abs(d)}: ${n + d} × ${n - d} + ${d * d} = ${Format.groupedInt(square)}"
        }
        return exactInt(CategoryId.ADVANCED_MUL, "$n²", square.toLong(), hint, "square_3digit")
    }

    private fun conversions(tier: Int, rng: Rng): Problem {
        val tol = Catalog.tier(CategoryId.CONVERSIONS, tier).tolerancePercent ?: 3.0
        val problem = when (tier) {
            1, 2 -> if (rng.bool()) inchesCm(rng) else feetMeters(rng)
            3, 4 -> if (rng.bool()) feetInches(rng) else squareFeet(rng)
            else -> rng.pick(
                listOf(
                    { inchesCm(rng) },
                    { feetMeters(rng) },
                    { feetInches(rng) },
                    { squareFeet(rng) },
                    { yardsMeters(rng) },
                    { milesKm(rng) },
                ),
            ).invoke()
        }
        return problem.copy(
            sourceTier = tier,
            tolerancePercent = tol,
            gradingMode = GradingMode.TOLERANCE,
            allowDecimal = true,
        )
    }

    private fun inchesCm(rng: Rng): Problem {
        val toCm = rng.bool()
        return if (toCm) {
            val inches = rng.pick(listOf(6, 8, 10, 12, 15, 18, 20, 24, 30, 36))
            val exact = inches * 2.54
            conversionProblem(
                "$inches in → cm",
                exact,
                "×2.5 then +1.5%: ${inches * 2.5} + ${Format.compactNumber(inches * 2.5 * 0.015, 2)} ≈ ${Format.compactNumber(exact, 1)} cm",
                "inches_cm",
                inches / 2.54,
            )
        } else {
            val cm = rng.pick(listOf(20, 30, 40, 50, 60, 80, 100, 120, 150, 180))
            val exact = cm / 2.54
            conversionProblem(
                "$cm cm → in",
                exact,
                "×0.4 then −1.5%: ${Format.compactNumber(cm * 0.4, 1)} − ${Format.compactNumber(cm * 0.4 * 0.015, 2)} ≈ ${Format.compactNumber(exact, 1)} in",
                "inches_cm",
                cm * 2.54,
            )
        }
    }

    private fun feetMeters(rng: Rng): Problem {
        val toM = rng.bool()
        return if (toM) {
            val feet = rng.pick(listOf(3, 5, 6, 10, 12, 15, 20, 30, 50))
            val exact = feet * 0.3048
            conversionProblem(
                "$feet ft → m",
                exact,
                "÷3 then −8.5%: ${Format.compactNumber(feet / 3.0, 2)} − 8.5% ≈ ${Format.compactNumber(exact, 2)} m",
                "feet_meters",
                feet / 0.3048,
            )
        } else {
            val meters = rng.pick(listOf(2, 3, 5, 8, 10, 12, 15, 20))
            val exact = meters / 0.3048
            conversionProblem(
                "$meters m → ft",
                exact,
                "×3.3: $meters × 3.3 ≈ ${Format.compactNumber(exact, 1)} ft",
                "feet_meters",
                meters * 0.3048,
            )
        }
    }

    private fun feetInches(rng: Rng): Problem {
        val feet = rng.int(4..6)
        val inches = rng.int(0..11)
        val totalIn = feet * 12 + inches
        val toCm = rng.bool()
        val label = "$feet'$inches\""
        return if (toCm) {
            val exact = totalIn * 2.54
            conversionProblem(
                "$label → cm",
                exact,
                "Anchor ${feet} ft ≈ ${Format.compactNumber(feet * 30.48, 1)} cm, then + ${Format.compactNumber(inches * 2.54, 1)} cm → ${Format.compactNumber(exact, 1)} cm",
                "feet_inches_cm",
                totalIn / 2.54,
            )
        } else {
            val exact = totalIn * 0.0254
            conversionProblem(
                "$label → m",
                exact,
                "$label ≈ ${Format.compactNumber(exact, 2)} m (each foot ≈ 0.305 m)",
                "feet_inches_cm",
                totalIn * 0.0254 * 3.28084,
            )
        }
    }

    private fun squareFeet(rng: Rng): Problem {
        val toM = rng.bool()
        return if (toM) {
            val sqft = rng.pick(listOf(400, 500, 750, 800, 1000, 1200, 1500, 2000, 2500))
            val exact = sqft * 0.09290304
            conversionProblem(
                "${Format.groupedInt(sqft)} sq ft → m²",
                exact,
                "÷10 then −7%: ${sqft / 10} − 7% ≈ ${Format.compactNumber(exact, 1)} m²",
                "sq_ft_sq_m",
                sqft / 0.09290304,
            )
        } else {
            val m2 = rng.pick(listOf(20, 40, 50, 75, 80, 100, 120, 150))
            val exact = m2 / 0.09290304
            conversionProblem(
                "$m2 m² → sq ft",
                exact,
                "×10 then +7.5%: ${m2 * 10} + 7.5% ≈ ${Format.groupedInt(round(exact).toInt())} sq ft",
                "sq_ft_sq_m",
                m2 * 0.09290304,
            )
        }
    }

    private fun yardsMeters(rng: Rng): Problem {
        val kind = rng.int(0..2)
        return when (kind) {
            0 -> {
                val yd = rng.pick(listOf(50, 100, 200, 400, 500, 800, 1000))
                val exact = yd * 0.9144
                conversionProblem(
                    "${Format.groupedInt(yd)} yd → m",
                    exact,
                    "Subtract ~8.5%: $yd − ${Format.compactNumber(yd * 0.085, 1)} ≈ ${Format.compactNumber(exact, 1)} m",
                    "yards_meters",
                    yd / 0.9144,
                )
            }
            1 -> {
                val yd = rng.pick(listOf(1100, 2200, 3300, 5500))
                val exact = yd * 0.9144 / 1000.0
                conversionProblem(
                    "${Format.groupedInt(yd)} yd → km",
                    exact,
                    "1,100 yd ≈ 1 km, so ${Format.groupedInt(yd)} yd ≈ ${Format.compactNumber(exact, 2)} km",
                    "yards_meters",
                    yd / 0.9144,
                )
            }
            else -> {
                val km = rng.pick(listOf(1, 2, 3, 5, 8, 10))
                val exact = km * 1093.613298
                conversionProblem(
                    "$km km → yd",
                    exact,
                    "×1,100 then −0.6%: ${km * 1100} − ${Format.compactNumber(km * 1100 * 0.006, 1)} ≈ ${Format.groupedInt(round(exact).toInt())} yd",
                    "yards_meters",
                    km * 0.9144,
                )
            }
        }
    }

    private fun milesKm(rng: Rng): Problem {
        val toKm = rng.bool()
        return if (toKm) {
            val mi = rng.pick(listOf(5, 8, 10, 13, 21, 26, 50, 100))
            val exact = mi * 1.609344
            conversionProblem(
                "$mi mi → km",
                exact,
                "×1.6: $mi × 1.6 = ${Format.compactNumber(mi * 1.6, 1)}, nudge toward ${Format.compactNumber(exact, 1)} km",
                "miles_km",
                mi / 1.609344,
            )
        } else {
            val km = rng.pick(listOf(5, 8, 10, 13, 21, 42, 50, 100))
            val exact = km / 1.609344
            conversionProblem(
                "$km km → mi",
                exact,
                "×0.6 then +3%: ${Format.compactNumber(km * 0.6, 1)} + 3% ≈ ${Format.compactNumber(exact, 1)} mi",
                "miles_km",
                km * 1.609344,
            )
        }
    }

    private fun conversionProblem(
        prompt: String,
        exact: Double,
        hint: String,
        skillTag: String,
        inverseAnswer: Double,
    ) = Problem(
        categoryId = CategoryId.CONVERSIONS,
        sourceCategoryId = CategoryId.CONVERSIONS,
        sourceTier = 1,
        prompt = prompt,
        exactAnswer = exact,
        exactDisplay = Format.compactNumber(exact, 3),
        trickHint = hint,
        gradingMode = GradingMode.TOLERANCE,
        tolerancePercent = 3.0,
        allowDecimal = true,
        inputHint = null,
        skillTag = skillTag,
        inverseAnswer = inverseAnswer,
    )

    private fun wildCard(
        tier: Int,
        rng: Rng,
        unlocked: Map<CategoryId, Int>,
        random: Random,
    ): Problem {
        val sources = Catalog.playableCategories()
        val source = rng.pick(sources)
        val mixCap = when (tier) {
            1, 2 -> 2
            3, 4 -> 4
            else -> Catalog.maxTier(source)
        }
        val maxTier = minOf(unlocked[source] ?: 1, mixCap).coerceIn(1, Catalog.maxTier(source))
        val weights = (1..maxTier).flatMap { t -> List(t) { t } }
        val sourceTier = rng.pick(weights)
        val generated = generate(source, sourceTier, random, unlocked)
        return generated.copy(
            categoryId = CategoryId.WILD_CARD,
            sourceCategoryId = source,
            sourceTier = sourceTier,
        )
    }

    private fun exactInt(
        category: CategoryId,
        prompt: String,
        answer: Long,
        hint: String,
        skillTag: String,
    ) = Problem(
        categoryId = category,
        sourceCategoryId = category,
        sourceTier = 1,
        prompt = prompt,
        exactAnswer = answer.toDouble(),
        exactDisplay = Format.groupedInt(answer),
        trickHint = hint,
        gradingMode = GradingMode.EXACT_INTEGER,
        tolerancePercent = null,
        allowDecimal = false,
        inputHint = null,
        skillTag = skillTag,
    )

    private fun endsHigh(n: Int) = n % 10 >= 8

    private fun needsBorrow(a: Int, b: Int): Boolean {
        var x = a
        var y = b
        while (y > 0) {
            if (x % 10 < y % 10) return true
            x /= 10
            y /= 10
        }
        return false
    }

    private fun roundTo(n: Int, digits: Int): Int {
        val s = n.toString()
        if (s.length <= digits) return n
        val factor = Math.pow(10.0, (s.length - digits).toDouble()).toInt()
        return ((n + factor / 2) / factor) * factor
    }

    private fun roundUpish(n: Int) = ((n + 9) / 10) * 10
    private fun roundDownish(n: Int) = (n / 10) * 10
}
