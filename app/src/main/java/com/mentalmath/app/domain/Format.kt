package com.mentalmath.app.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

object Format {
    fun groupedInt(value: Long): String = String.format(Locale.US, "%,d", value)

    fun groupedInt(value: Int): String = groupedInt(value.toLong())

    fun compactNumber(value: Double, maxDecimals: Int = 4): String {
        if (value.isNaN() || value.isInfinite()) return value.toString()
        val rounded = round(value * pow10(maxDecimals)) / pow10(maxDecimals)
        if (abs(rounded - rounded.toLong()) < 1e-9) {
            return groupedInt(rounded.toLong())
        }
        val raw = String.format(Locale.US, "%.${maxDecimals}f", rounded).trimEnd('0').trimEnd('.')
        val parts = raw.split('.')
        val whole = parts[0].toLongOrNull()?.let { groupedInt(it) } ?: parts[0]
        return if (parts.size == 2) "$whole.${parts[1]}" else whole
    }

    fun money(value: Double): String {
        val rounded = round(value * 100.0) / 100.0
        return if (abs(rounded - rounded.toLong()) < 1e-9) {
            "$${groupedInt(rounded.toLong())}"
        } else {
            "$" + String.format(Locale.US, "%,.2f", rounded)
        }
    }

    private fun pow10(n: Int): Double {
        var p = 1.0
        repeat(n) { p *= 10.0 }
        return p
    }
}
