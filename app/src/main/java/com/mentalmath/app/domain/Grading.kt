package com.mentalmath.app.domain

import kotlin.math.abs
import kotlin.math.max

object Grading {
    fun parse(raw: String): Double? {
        val cleaned = raw.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty() || cleaned == "." || cleaned == "-") return null
        return cleaned.toDoubleOrNull()
    }

    fun grade(problem: Problem, raw: String): GradeResult {
        val parsed = parse(raw)
        val accepted = acceptedDisplay(problem)
        if (parsed == null) {
            return GradeResult(correct = false, parsedAnswer = null, acceptedDisplay = accepted)
        }
        val correct = when (problem.gradingMode) {
            GradingMode.EXACT_INTEGER -> parsed == problem.exactAnswer && parsed == parsed.toLong().toDouble()
            GradingMode.EXACT_DECIMAL -> abs(parsed - problem.exactAnswer) < 1e-6
            GradingMode.TOLERANCE -> withinTolerance(parsed, problem.exactAnswer, problem.tolerancePercent ?: 0.0)
        }
        return GradeResult(correct = correct, parsedAnswer = parsed, acceptedDisplay = accepted)
    }

    fun withinTolerance(answer: Double, exact: Double, percent: Double): Boolean {
        if (exact == 0.0) return abs(answer) < 1e-9
        val allowed = abs(exact) * (percent / 100.0)
        return abs(answer - exact) <= allowed + 1e-9
    }

    fun acceptedDisplay(problem: Problem): String {
        return when (problem.gradingMode) {
            GradingMode.TOLERANCE -> {
                val pct = problem.tolerancePercent ?: 0.0
                val delta = abs(problem.exactAnswer) * pct / 100.0
                val low = problem.exactAnswer - delta
                val high = problem.exactAnswer + delta
                "${problem.exactDisplay}  (±${trimPct(pct)}% → ${Format.compactNumber(low, 3)} to ${Format.compactNumber(high, 3)})"
            }
            else -> problem.exactDisplay
        }
    }

    fun toleranceHint(problem: Problem): String? {
        val pct = problem.tolerancePercent ?: return null
        return "±${trimPct(pct)}%"
    }

    private fun trimPct(pct: Double): String =
        if (pct == pct.toLong().toDouble()) pct.toLong().toString() else pct.toString()

    fun relativeError(answer: Double, exact: Double): Double {
        if (exact == 0.0) return abs(answer)
        return abs(answer - exact) / max(abs(exact), 1e-12)
    }
}
