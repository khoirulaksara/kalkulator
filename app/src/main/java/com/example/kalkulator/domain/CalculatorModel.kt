package com.example.kalkulator.domain

import java.math.BigDecimal

enum class Operator(val symbol: String) {
    ADD("+"),
    SUBTRACT("-"),
    MULTIPLY("×"),
    DIVIDE("÷"),
}

sealed interface CalculatorAction {
    data class Digit(val value: Char) : CalculatorAction
    data object Decimal : CalculatorAction
    data class OperatorPressed(val operator: Operator) : CalculatorAction
    data object Equals : CalculatorAction
    data object ClearOrBackspace : CalculatorAction
    data object ClearAll : CalculatorAction
    data object ToggleSign : CalculatorAction
    data object Percentage : CalculatorAction
    data object ShakeDetected : CalculatorAction
    data object ToggleShakeFeature : CalculatorAction
    data class SaveCustomText(val text: String) : CalculatorAction
    data object DismissEditor : CalculatorAction
}

data class CalculatorState(
    val display: String = ZERO,
    val history: String = "",
    val isError: Boolean = false,
    val showCustomText: Boolean = false,
    val customText: String = DEFAULT_CUSTOM_TEXT,
    val shakeEnabled: Boolean = true,
    val isEditorOpen: Boolean = false,
    internal val firstOperand: BigDecimal? = null,
    internal val activeOperator: Operator? = null,
    internal val isEnteringNewNumber: Boolean = true,
    internal val lastResult: BigDecimal? = null,
    internal val lastOperand: BigDecimal? = null,
    internal val lastOperator: Operator? = null,
    internal val secretBuffer: String = "",
) {
    val clearButtonLabel: String
        get() = if (display == ZERO || showCustomText || isError) "AC" else "⌫"

    val visibleDisplay: String
        get() = if (showCustomText) customText else display

    companion object {
        const val ZERO = "0"
        const val ERROR_TEXT = "Error"
        const val DEFAULT_CUSTOM_TEXT = "Custom Text"
        const val SECRET_CODE = "1337"
    }
}
