package com.gathin.phonehome.ui.dashboard

import java.math.BigDecimal
import java.math.RoundingMode

object CalculatorEngine {

    fun evaluate(expression: String): Double? {
        val text = expression.trim()
        if (text.isEmpty()) return null
        return try {
            val parser = Parser(text)
            val value = parser.parseExpression()
            parser.skipSpaces()
            if (!parser.atEnd()) return null
            if (value.isNaN() || value.isInfinite()) null else value
        } catch (e: Exception) {
            null
        }
    }

    fun format(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return ""
        val rounded = BigDecimal.valueOf(value).setScale(8, RoundingMode.HALF_UP).stripTrailingZeros()
        val plain = rounded.toPlainString()
        return if (plain == "-0") "0" else plain
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun atEnd(): Boolean = pos >= src.length

        fun skipSpaces() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                skipSpaces()
                if (atEnd()) break
                when (src[pos]) {
                    '+' -> { pos++; value += parseTerm() }
                    '-' -> { pos++; value -= parseTerm() }
                    else -> break
                }
            }
            return value
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                skipSpaces()
                if (atEnd()) break
                when (src[pos]) {
                    '*' -> { pos++; value *= parseFactor() }
                    '/' -> { pos++; value /= parseFactor() }
                    else -> break
                }
            }
            return value
        }

        private fun parseFactor(): Double {
            skipSpaces()
            if (atEnd()) throw IllegalArgumentException("empty")
            var value: Double
            when (src[pos]) {
                '+' -> { pos++; value = parseFactor() }
                '-' -> { pos++; value = -parseFactor() }
                '(' -> {
                    pos++
                    value = parseExpression()
                    skipSpaces()
                    if (atEnd() || src[pos] != ')') throw IllegalArgumentException("bracket")
                    pos++
                }
                else -> value = parseNumber()
            }
            skipSpaces()
            while (!atEnd() && src[pos] == '%') {
                pos++
                value /= 100.0
                skipSpaces()
            }
            return value
        }

        private fun parseNumber(): Double {
            val start = pos
            var seenDot = false
            while (pos < src.length) {
                val ch = src[pos]
                if (ch.isDigit()) { pos++; continue }
                if (ch == '.' && !seenDot) { seenDot = true; pos++; continue }
                break
            }
            if (pos == start) throw IllegalArgumentException("number expected")
            val text = src.substring(start, pos)
            if (text == ".") throw IllegalArgumentException("number expected")
            return text.toDouble()
        }
    }
}
