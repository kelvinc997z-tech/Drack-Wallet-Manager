package com.example.moneymanager

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

internal const val TRANSACTION_KEYPAD_DIGITS = 12
internal const val TRANSACTION_KEYPAD_MAX = 999_999_999_999L
internal const val CALCULATOR_OPERATORS = "+−×÷"

private const val MAX_EXPRESSION_LENGTH = 72
private val COMPLETE_EXPRESSION = Regex("[0-9]+(?:[+−×÷][0-9]+)*")

/** Enter an operand or operator using the same keys as the transaction keypad. */
internal fun appendCalculatorKey(expression: String, key: String): String {
    if (key.length == 1 && key[0] in CALCULATOR_OPERATORS) {
        if (expression.isEmpty()) return expression
        if (expression.last() in CALCULATOR_OPERATORS) return expression.dropLast(1) + key
        return if (expression.length < MAX_EXPRESSION_LENGTH - 1) expression + key else expression
    }
    if (key.isEmpty() || key.any { it !in '0'..'9' }) return expression
    val operand = expression.takeLastWhile { it in '0'..'9' }
    if (operand.length >= TRANSACTION_KEYPAD_DIGITS) return expression
    val prefix = expression.dropLast(operand.length)
    val digits = (operand + key).trimStart('0').ifEmpty { "0" }
    return prefix + digits.take(minOf(TRANSACTION_KEYPAD_DIGITS, MAX_EXPRESSION_LENGTH - prefix.length))
}

/** Multiplication and division bind before addition and subtraction. Round only the final amount. */
internal fun calculatorAmount(expression: String): Long? {
    if (expression.length > MAX_EXPRESSION_LENGTH || !COMPLETE_EXPRESSION.matches(expression)) return null
    val operands = expression.split('+', '−', '×', '÷')
    val operators = expression.filter { it in CALCULATOR_OPERATORS }
    var total = BigDecimal.ZERO
    var term = operands.first().toBigDecimal()
    var sign = '+'
    for ((index, operator) in operators.withIndex()) {
        val next = operands[index + 1].toBigDecimal()
        when (operator) {
            '×' -> term *= next
            '÷' -> {
                if (next.signum() == 0) return null
                term = term.divide(next, MathContext.DECIMAL128)
            }
            else -> {
                total = if (sign == '+') total + term else total - term
                term = next
                sign = operator
            }
        }
    }
    val result = if (sign == '+') total + term else total - term
    val rounded = result.setScale(0, RoundingMode.HALF_UP)
    return rounded.takeIf { it.signum() > 0 && it <= BigDecimal.valueOf(TRANSACTION_KEYPAD_MAX) }?.toLong()
}
