package com.example.data

import kotlin.math.*

class ExpressionParser {

    fun parse(expression: String, isDegreeMode: Boolean = true): Double {
        val prepared = preprocess(expression)
        return parsePrepared(prepared, isDegreeMode)
    }

    private fun preprocess(expr: String): String {
        val s = expr.replace("×", "*").replace("÷", "/")
        val result = StringBuilder()
        for (i in s.indices) {
            val curr = s[i]
            result.append(curr)
            if (i + 1 < s.length) {
                val next = s[i + 1]
                
                // Cases to insert implicit multiplication '*'
                val isCurrDigitOrDotOrPercent = curr.isDigit() || curr == '.' || curr == '%'
                val isNextOpenParensOrLetterOrConstant = next == '(' || next.isLetter() || next == 'π' || next == 'e'
                
                if (isCurrDigitOrDotOrPercent && isNextOpenParensOrLetterOrConstant) {
                    result.append('*')
                } else if (curr == ')' && (next.isDigit() || next == '.' || next.isLetter() || next == '(' || next == 'π' || next == 'e')) {
                    result.append('*')
                } else if (curr == 'π' && (next.isDigit() || next == '.' || next == '(' || next.isLetter() || next == 'e')) {
                    result.append('*')
                } else if (curr == 'e' && (next.isDigit() || next == '.' || next == '(' || next.isLetter() || next == 'π')) {
                    result.append('*')
                }
            }
        }
        return result.toString()
    }

    private fun parsePrepared(str: String, isDegreeMode: Boolean): Double {
        return object : Any() {
            var pos = -1
            var ch = 0

            fun nextChar() {
                ch = if (++pos < str.length) str[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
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
                if (pos < str.length) {
                    throw IllegalArgumentException("Syntax error at: " + ch.toChar())
                }
                return x
            }

            // Grammar rules
            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    if (eat('+'.code)) x += parseTerm() // addition
                    else if (eat('-'.code)) x -= parseTerm() // subtraction
                    else return x
                }
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    if (eat('*'.code)) x *= parseFactor() // multiplication
                    else if (eat('/'.code)) {
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        x /= divisor // division
                    } else return x
                }
            }

            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor() // unary plus
                if (eat('-'.code)) return -parseFactor() // unary minus

                var x: Double
                val startPos = pos
                if (eat('('.code)) { // parentheses
                    x = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
                } else if (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) { // numbers
                    while (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) nextChar()
                    val numStr = str.substring(startPos, pos)
                    x = numStr.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: $numStr")
                } else if (ch >= 'a'.code && ch <= 'z'.code || ch == 'π'.code || ch == 'e'.code) { // functions, variables, or constants
                    if (ch == 'π'.code) {
                        nextChar()
                        x = Math.PI
                    } else if (ch == 'e'.code && (pos + 1 >= str.length || !str[pos + 1].isLetter())) {
                        // Single 'e' constant
                        nextChar()
                        x = Math.E
                    } else {
                        // Function name
                        while (ch >= 'a'.code && ch <= 'z'.code || ch >= '0'.code && ch <= '9'.code) nextChar()
                        val func = str.substring(startPos, pos)
                        if (func == "pi") {
                            x = Math.PI
                        } else if (func == "e") {
                            x = Math.E
                        } else {
                            if (eat('('.code)) {
                                val arg = parseExpression()
                                if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis for function $func")
                                x = when (func) {
                                    "sqrt" -> {
                                        if (arg < 0.0) throw ArithmeticException("Square root of negative number")
                                        sqrt(arg)
                                    }
                                    "cbrt" -> Math.cbrt(arg)
                                    "sin" -> sin(if (isDegreeMode) Math.toRadians(arg) else arg)
                                    "cos" -> cos(if (isDegreeMode) Math.toRadians(arg) else arg)
                                    "tan" -> {
                                        val angleRad = if (isDegreeMode) Math.toRadians(arg) else arg
                                        if (abs(cos(angleRad)) < 1e-15) throw ArithmeticException("Tangent undefined")
                                        tan(angleRad)
                                    }
                                    "asin" -> {
                                        if (arg < -1.0 || arg > 1.0) throw ArithmeticException("Arcsin domain error")
                                        val rad = asin(arg)
                                        if (isDegreeMode) Math.toDegrees(rad) else rad
                                    }
                                    "acos" -> {
                                        if (arg < -1.0 || arg > 1.0) throw ArithmeticException("Arccos domain error")
                                        val rad = acos(arg)
                                        if (isDegreeMode) Math.toDegrees(rad) else rad
                                    }
                                    "atan" -> {
                                        val rad = atan(arg)
                                        if (isDegreeMode) Math.toDegrees(rad) else rad
                                    }
                                    "log" -> {
                                        if (arg <= 0.0) throw ArithmeticException("Log of non-positive number")
                                        log10(arg)
                                    }
                                    "ln" -> {
                                        if (arg <= 0.0) throw ArithmeticException("Ln of non-positive number")
                                        ln(arg)
                                    }
                                    else -> throw IllegalArgumentException("Unknown function: $func")
                                }
                            } else {
                                throw IllegalArgumentException("Missing parenthesis after function $func")
                            }
                        }
                    }
                } else {
                    throw IllegalArgumentException("Unexpected character: " + ch.toChar())
                }

                if (eat('^'.code)) {
                    val exponent = parseFactor()
                    x = x.pow(exponent) // exponentiation
                }

                // Postfix percentage: e.g., 5% = 0.05
                while (eat('%'.code)) {
                    x /= 100.0
                }

                // Postfix factorial: e.g., 5! = 120
                while (eat('!'.code)) {
                    x = calculateFactorial(x)
                }

                return x
            }

            fun calculateFactorial(value: Double): Double {
                val n = value.toLong()
                if (n < 0 || n.toDouble() != value) {
                    throw ArithmeticException("Factorial is only defined for non-negative integers")
                }
                if (n > 100) {
                    throw ArithmeticException("Factorial overflow")
                }
                var fact = 1.0
                for (i in 1..n) {
                    fact *= i
                }
                return fact
            }
        }.parse()
    }
}
