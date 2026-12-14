package com.minimalist.wavelauncher.domain.usecase

import com.minimalist.wavelauncher.domain.model.CalculatorResult
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure recursive-descent mathematical expression evaluator for Universal Search.
 * Evaluates expressions like "25*4", "(120 + 30) / 3", "2^10", "sqrt(144)" without external deps.
 */
class InlineCalculatorUseCase @Inject constructor() {

    fun evaluateOrNull(rawInput: String): CalculatorResult? {
        val cleaned = rawInput.trim()
            .removePrefix("=")
            .trim()
            .replace('×', '*')
            .replace('÷', '/')
            .replace(',', '.')

        if (cleaned.length < 2) return null
        val hasOperatorOrFunc = cleaned.any { it in charArrayOf('+', '-', '*', '/', '%', '^') } ||
            cleaned.contains("sqrt", ignoreCase = true) ||
            cleaned.contains("sin", ignoreCase = true) ||
            cleaned.contains("cos", ignoreCase = true) ||
            cleaned.contains("tan", ignoreCase = true)
        val hasDigit = cleaned.any { it.isDigit() }
        if (!hasOperatorOrFunc || !hasDigit) return null

        // Reject queries that look like app/contact text searches rather than math
        val strippedFuncs = cleaned
            .replace("sqrt", "", ignoreCase = true)
            .replace("sin", "", ignoreCase = true)
            .replace("cos", "", ignoreCase = true)
            .replace("tan", "", ignoreCase = true)
            .replace("pi", "", ignoreCase = true)
        if (strippedFuncs.any { it.isLetter() }) return null

        return runCatching {
            val parser = ExpressionParser(cleaned)
            val result = parser.parse()
            if (!result.isFinite()) return null
            val formatted = BigDecimal.valueOf(result)
                .setScale(6, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
            // Don't show trivial identity like "+25" -> "25"
            if (formatted == cleaned) return null
            CalculatorResult(expression = rawInput.trim(), formattedValue = formatted)
        }.getOrNull()
    }

    private class ExpressionParser(private val input: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < input.length) input[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < input.length) throw IllegalArgumentException("Unexpected char: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val denom = parseFactor()
                        if (denom == 0.0) throw ArithmeticException("Division by zero")
                        x /= denom
                    }
                    eat('%'.code) -> {
                        val denom = parseFactor()
                        if (denom == 0.0) throw ArithmeticException("Modulo by zero")
                        x %= denom
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
            } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                x = input.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val func = input.substring(startPos, pos).lowercase()
                if (func == "pi") {
                    x = Math.PI
                } else {
                    x = parseFactor()
                    x = when (func) {
                        "sqrt" -> sqrt(x)
                        "sin" -> sin(Math.toRadians(x))
                        "cos" -> cos(Math.toRadians(x))
                        "tan" -> tan(Math.toRadians(x))
                        else -> throw IllegalArgumentException("Unknown function: $func")
                    }
                }
            } else {
                throw IllegalArgumentException("Unexpected token")
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }
            return x
        }
    }
}
