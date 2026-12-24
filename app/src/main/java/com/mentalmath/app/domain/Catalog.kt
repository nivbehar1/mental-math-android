package com.mentalmath.app.domain

object Catalog {
    val categories: List<CategorySpec> = listOf(
        addSub(),
        multiplySquare(),
        intermediateMul(),
        division(),
        guesstimation(),
        advancedMul(),
        conversions(),
        wildCard(),
    )

    private val byId = categories.associateBy { it.id }

    fun spec(id: CategoryId): CategorySpec = byId.getValue(id)

    fun tier(id: CategoryId, index: Int): TierSpec =
        spec(id).tiers.first { it.index == index }

    fun playableCategories(): List<CategoryId> =
        CategoryId.entries.filter { it != CategoryId.WILD_CARD }

    private fun addSub() = CategorySpec(
        id = CategoryId.ADD_SUB,
        title = "Addition & Subtraction",
        shortTitle = "Add / Sub",
        symbol = "+−",
        bestPractices = "Always calculate left to right — hundreds, then tens, then ones — simplifying into a single running total as you go. When a number ends in 8 or 9 (or subtraction requires borrowing), round up to a clean 10 or 100 and adjust back using the complement.",
        tricks = listOf(
            Trick("Left-to-right addition", "Add the largest place value first and update one running total (47 + 32 → 77 + 2 = 79). Swap operands if starting with the other number is cleaner."),
            Trick("Round-up addition", "Round a number near a ten or hundred up, add, then subtract the overshoot (759 + 496 → 759 + 500 − 4 = 1,255)."),
            Trick("Left-to-right subtraction", "Subtract tens then ones when no borrowing is needed."),
            Trick("Round-up & complements", "Round the subtrahend up to the next 10 or 100, subtract, and add back the complement (81 − 37 → 81 − 40 + 3 = 44; 1,246 − 579 → 1,246 − 600 + 21 = 667)."),
        ),
        streakToUnlock = 10,
        tiers = listOf(
            tier(1, LadderAxis.START, "2d", "2-digit +/− 2-digit", 12, null, "Starting tier"),
            tier(2, LadderAxis.SPEED, "2d", "2-digit +/− 2-digit", 7, null, "Tighter time"),
            tier(3, LadderAxis.COMPLEXITY, "3d", "3-digit +/− 3-digit (complements)", 7, null, "Harder complexity"),
            tier(4, LadderAxis.SPEED, "3d", "3-digit +/− 3-digit (complements)", 5, null, "Tighter time"),
            tier(5, LadderAxis.COMPLEXITY, "4d3d", "4-digit +/− 3-digit", 5, null, "Harder complexity"),
        ),
    )

    private fun multiplySquare() = CategorySpec(
        id = CategoryId.MULTIPLY_SQUARE,
        title = "Multiplication & Squaring",
        shortTitle = "Multiply",
        symbol = "×",
        bestPractices = "Work left to right using the distributive split: multiply tens (or hundreds) first, then add the smaller parts (42 × 7 = 280 + 14). If a number ends in 8 or 9, round up and subtract (69 × 6 = 420 − 6). To square any 2-digit number, shift it up and down by d to hit a multiple of 10, multiply, and add d².",
        tricks = listOf(
            Trick("2-digit × 1-digit split", "Break into tens + ones and add left to right (42 × 7 = 280 + 14 = 294)."),
            Trick("2-digit × 1-digit round-up", "When ending in 8 or 9, round up to the next 10, multiply, and subtract (69 × 6 = 70 × 6 − 6 = 414)."),
            Trick("3-digit × 1-digit", "Multiply hundreds, tens, and ones left to right, holding a single running total. Watch for shortcuts (0 in tens place, or familiar endings like 25, 50, 75)."),
            Trick("Squaring 2-digit numbers", "Shift up and down by d to reach the nearest multiple of 10, multiply those two numbers, and add d² (77² → (77 + 3)(77 − 3) + 3² = 80 × 74 + 9 = 5,929)."),
        ),
        streakToUnlock = 10,
        tiers = listOf(
            tier(1, LadderAxis.START, "2x1", "2-digit × 1-digit", 12, null, "Starting tier"),
            tier(2, LadderAxis.SPEED, "2x1", "2-digit × 1-digit", 7, null, "Tighter time"),
            tier(3, LadderAxis.COMPLEXITY, "3x1", "3-digit × 1-digit", 7, null, "Harder complexity"),
            tier(4, LadderAxis.COMPLEXITY, "sq2", "2-digit squares (11²–99²)", 7, null, "Harder complexity"),
            tier(5, LadderAxis.SPEED, "sq2", "2-digit squares (11²–99²)", 5, null, "Tighter time"),
        ),
    )

    private fun intermediateMul() = CategorySpec(
        id = CategoryId.INTERMEDIATE_MUL,
        title = "Intermediate Multiplication",
        shortTitle = "2-by-2",
        symbol = "××",
        bestPractices = "Pick the cleanest weapon for the pair: Factor first whenever one number splits into two 1-digit factors (35 × 32 = 35 × 8 × 4, zero memory load). Otherwise split one number by addition (42 = 40 + 2) or subtraction when near a round ten or 100 (96 × 75 = 7,500 − 300).",
        tricks = listOf(
            Trick("Factoring method", "Break one 2-digit number into two 1-digit factors and multiply sequentially so you never add partial products (35 × 32 → 35 × 8 × 4 = 280 × 4 = 1,120; 48 × 74 → 74 × 6 × 8 = 3,552)."),
            Trick("Addition method", "Split the easier number into tens + ones and add left to right (42 × 36 → 40 × 36 + 2 × 36 = 1,440 + 72 = 1,512)."),
            Trick("Subtraction method", "Round a number ending in 8 or 9 (or near 100) up, multiply, and subtract (96 × 75 → 100 × 75 − 4 × 75 = 7,200)."),
        ),
        streakToUnlock = 8,
        tiers = listOf(
            tier(1, LadderAxis.START, "factor", "Factor-friendly 2×2 pairs", 18, null, "Starting tier"),
            tier(2, LadderAxis.SPEED, "factor", "Factor-friendly 2×2 pairs", 12, null, "Tighter time"),
            tier(3, LadderAxis.COMPLEXITY, "addsub", "Addition & subtraction-friendly 2×2", 12, null, "Harder complexity"),
            tier(4, LadderAxis.COMPLEXITY, "any2x2", "Any 2-digit × 2-digit", 12, null, "Harder complexity"),
            tier(5, LadderAxis.SPEED, "any2x2", "Any 2-digit × 2-digit", 8, null, "Tighter time"),
        ),
    )

    private fun division() = CategorySpec(
        id = CategoryId.DIVISION,
        title = "Division & Divisibility",
        shortTitle = "Division",
        symbol = "÷",
        bestPractices = "Divide left to right: find the biggest clean multiple, subtract, and repeat on the remainder. Simplify first by halving both numbers or canceling common factors (for ÷5 or ÷25, double/quadruple and shift the decimal). Memorize 1-digit fraction decimals (1/7 = .142857 repeating) and digit-sum rules for 3, 9, and 11.",
        tricks = listOf(
            Trick("1-digit division", "Determine answer length, pull out the largest round multiple, subtract, and repeat. Simplify by halving both numbers when even."),
            Trick("2-digit division", "Round the divisor to estimate each quotient digit; if you overshoot, adjust using (divisor − remainder). Simplify common factors (divide by 2 twice, or double both when ending in 5)."),
            Trick("Fraction-to-decimal", "Instant recall for halves through elevenths (including the cyclic 142857 for sevenths); scale denominators like 5, 25, 75 into powers of 10."),
            Trick("Divisibility rules", "2 even; 4 last 2 digits; 8 last 3 digits; 3 & 9 digit sum; 5 ends in 0 or 5; 6 needs 2 and 3; 11 alternating digit sum; 7 & 13 add/subtract a nearby multiple to end in 0, drop 0, repeat."),
        ),
        streakToUnlock = 10,
        tiers = listOf(
            tier(1, LadderAxis.START, "3d1", "Clean 3-digit ÷ 1-digit", 12, null, "Starting tier"),
            tier(2, LadderAxis.COMPLEXITY, "4d1div", "4-digit ÷ 1-digit & divisibility checks", 12, null, "Harder complexity"),
            tier(3, LadderAxis.COMPLEXITY, "div2", "Clean 3-digit & 4-digit ÷ 2-digit", 12, null, "Harder complexity"),
            tier(4, LadderAxis.SPEED, "div2", "Clean 3-digit & 4-digit ÷ 2-digit", 8, null, "Tighter time"),
            tier(5, LadderAxis.SPEED, "div2", "Clean 3-digit & 4-digit ÷ 2-digit", 5, null, "Tighter time"),
        ),
    )

    private fun guesstimation() = CategorySpec(
        id = CategoryId.GUESSTIMATION,
        title = "Guesstimation",
        shortTitle = "Estimate",
        symbol = "≈",
        bestPractices = "Lock in the order of magnitude first, then round to 2–3 leading digits. For multiplication, round operands in opposite directions so errors cancel. For tips, build from 10% (÷10) and 5% (half of 10%). For square roots, guess a nearby square, divide into the target, and average the guess and quotient.",
        tricks = listOf(
            Trick("Addition & subtraction estimates", "Round to the 2nd or 3rd leading digit for under 1% error."),
            Trick("Multiplication & division estimates", "Place the magnitude first; in multiplication, round one factor up and the other down to offset rounding error."),
            Trick("Square roots", "Pick the closest known square root g, compute N ÷ g, and average g and N ÷ g."),
            Trick("Everyday money math", "Tips: 10%, 15% = 10% + half, 20% = 2×10%, 25% = ÷4. Rule of 70 for doubling time ≈ 70 ÷ rate; Rule of 110 for tripling time ≈ 110 ÷ rate."),
        ),
        streakToUnlock = 8,
        tiers = listOf(
            tier(1, LadderAxis.START, "tips", "Tips & 3–4 digit add/sub estimates", 12, 3.0, "Starting tier"),
            tier(2, LadderAxis.COMPLEXITY, "muldiv", "Large multiplication & division estimates", 12, 3.0, "Harder complexity"),
            tier(3, LadderAxis.COMPLEXITY, "full", "Full mix, including square roots & Rule of 70/110", 12, 2.0, "Harder complexity"),
            tier(4, LadderAxis.SPEED, "full", "Full Guesstimation mix", 8, 2.0, "Tighter time"),
            tier(5, LadderAxis.SPEED, "full", "Full Guesstimation mix", 5, 2.0, "Tighter time"),
        ),
    )

    private fun advancedMul() = CategorySpec(
        id = CategoryId.ADVANCED_MUL,
        title = "Advanced Multiplication",
        shortTitle = "Advanced ×",
        symbol = "×²",
        bestPractices = "For numbers near a shared base (like 100 or 200), use the close-together method: z(z + a + b) + ab (107 × 104 = 100 × 111 + 28 = 11,128). For 3-by-2, look for factoring or a zero in the middle first; when nothing simplifies, break into (3×1) + (2×2) + (1×1) left to right.",
        tricks = listOf(
            Trick("Close-together method", "(z + a)(z + b) = z(z + a + b) + ab, above or below base z. You can halve one number and double the other to pull them close together."),
            Trick("3-digit × 2-digit", "Factor first when possible (288 = 9 × 8 × 4), use addition/subtraction splits when a digit is 0 or near a round number, or fall back to (3×1) + (2×2) + (1×1)."),
            Trick("3-digit squares", "Same add-and-subtract d trick around the nearest hundred (308² → 300 × 316 + 8² = 94,864)."),
            Trick("3-digit × 3-digit", "Combine close-together, factoring, and distributive splitting."),
        ),
        streakToUnlock = 6,
        tiers = listOf(
            tier(1, LadderAxis.START, "close", "Close-together 3×3 near 100 & nearby squares", 20, null, "Starting tier"),
            tier(2, LadderAxis.COMPLEXITY, "3x2easy", "3-digit × 2-digit (factorable or easy splits)", 20, null, "Harder complexity"),
            tier(3, LadderAxis.COMPLEXITY, "3x2sq", "General 3-digit × 2-digit & any 3-digit square", 20, null, "Harder complexity"),
            tier(4, LadderAxis.SPEED, "3x2sq", "General 3-digit × 2-digit & any 3-digit square", 13, null, "Tighter time"),
            tier(5, LadderAxis.COMPLEXITY, "3x3", "General 3-digit × 3-digit", 13, null, "Harder complexity"),
        ),
    )

    private fun conversions() = CategorySpec(
        id = CategoryId.CONVERSIONS,
        title = "Imperial ↔ Metric",
        shortTitle = "Convert",
        symbol = "⇄",
        bestPractices = "Use fast mental anchors instead of ugly decimals: in → cm is ×2.5 plus a tiny ~1.5% nudge (cm → in is ×0.4 minus ~1.5%). ft → m is ÷3 minus ~8.5% (m → ft is ×3.3). sq ft → sq m is ÷10 minus ~7% (sq m → sq ft is ×10 + 7.5%). yd → m is minus ~8.5% (km → yd is ×1,100 minus ~0.6%).",
        tricks = listOf(
            Trick("Inches ↔ centimeters", "in → cm: double + half (×2.5), then add ~1.5%. 20 in → 50 + 0.8 ≈ 51 cm. cm → in: ×0.4, then subtract ~1.5%. 100 cm → 40 − 0.6 ≈ 39.4 in."),
            Trick("Feet + inches ↔ cm / meters", "Anchor on 5 ft = 152 cm, 6 ft = 183 cm, then add 2.54 cm per inch. 5'10\" → 152 + 25.4 ≈ 178 cm. ft → m: ÷3 then subtract ~8.5%. m → ft: ×3.3."),
            Trick("Yards ↔ meters & kilometers", "yd → m: subtract ~8.5%. 500 yd → 500 − 42.5 ≈ 457 m. km → yd: ×1,100 then subtract ~0.6%."),
            Trick("Square feet ↔ square meters", "sq ft → m²: ÷10 then subtract ~7%. 1,000 sq ft → 100 − 7 = 93 m². m² → sq ft: ×10 then add ~7.5%."),
            Trick("Miles ↔ kilometers", "mi → km: ×1.6, or Fibonacci pairs (5 mi ≈ 8 km, 8 ≈ 13, 13 ≈ 21). km → mi: ×0.6 plus a tiny ~3% bump."),
        ),
        streakToUnlock = 8,
        tiers = listOf(
            tier(1, LadderAxis.START, "inft", "Inches ↔ cm & feet ↔ meters", 14, 3.0, "Starting tier"),
            tier(2, LadderAxis.COMPLEXITY, "ftinsq", "Feet + inches ↔ cm/m & sq ft ↔ sq m", 14, 3.0, "Harder complexity"),
            tier(3, LadderAxis.COMPLEXITY, "full", "Yards, miles, & full bidirectional mix", 14, 2.0, "Harder complexity"),
            tier(4, LadderAxis.SPEED, "full", "Full bidirectional mix", 9, 2.0, "Tighter time"),
            tier(5, LadderAxis.SPEED, "full", "Full bidirectional mix", 6, 2.0, "Tighter time"),
        ),
    )

    private fun wildCard() = CategorySpec(
        id = CategoryId.WILD_CARD,
        title = "Wild Card Mix",
        shortTitle = "Wild Card",
        symbol = "★",
        bestPractices = "Identify the operation and fastest trick in the first second — left-to-right for add/sub, factor or round-up for multiply, simplify before dividing, or grab your anchor for conversions.",
        tricks = listOf(
            Trick("First-second identification", "Name the operation, then grab the matching chapter trick before you start calculating."),
            Trick("Weighted mix", "Problems are drawn from every category, leaning toward the highest tiers you have already unlocked."),
            Trick("Speed ladder", "Wild Card tiers keep the same mix and only tighten the clock as your streak climbs."),
        ),
        streakToUnlock = 8,
        tiers = listOf(
            tier(1, LadderAxis.START, "mix", "Mix of unlocked category tiers", 14, null, "Starting tier"),
            tier(2, LadderAxis.SPEED, "mix", "Mix of unlocked category tiers", 11, null, "Tighter time"),
            tier(3, LadderAxis.SPEED, "mix", "Mix of unlocked category tiers", 8, null, "Tighter time"),
            tier(4, LadderAxis.SPEED, "mix", "Mix of unlocked category tiers", 6, null, "Tighter time"),
            tier(5, LadderAxis.SPEED, "mix", "Mix of unlocked category tiers", 4, null, "Tighter time"),
        ),
    )

    private fun tier(
        index: Int,
        axis: LadderAxis,
        complexityKey: String,
        complexityLabel: String,
        timeSeconds: Int,
        tolerancePercent: Double?,
        unlockHint: String,
    ) = TierSpec(index, axis, complexityKey, complexityLabel, timeSeconds, tolerancePercent, unlockHint)
}
