package com.example.kalkulator.domain

import java.math.BigDecimal
import java.math.MathContext

/**
 * Pure, stateless calculator reducer using [BigDecimal] for exact decimal arithmetic.
 */
object CalculatorEngine {

    private val mathContext = MathContext.DECIMAL64
    private const val MAX_INPUT_LENGTH = 15
    private const val SECRET_REARM_AC_TAPS = 3

    fun reduce(state: CalculatorState, action: CalculatorAction): CalculatorState = when (action) {
        is CalculatorAction.Digit -> handleDigit(state, action.value)
        CalculatorAction.Decimal -> handleDecimal(state)
        is CalculatorAction.OperatorPressed -> handleOperator(state, action.operator)
        CalculatorAction.Equals -> handleEquals(state)
        CalculatorAction.ClearOrBackspace -> handleClearOrBackspace(state)
        CalculatorAction.ClearAll -> clearCalculation(state)
        CalculatorAction.ToggleSign -> handleToggleSign(state)
        CalculatorAction.Percentage -> handlePercentage(state)
        CalculatorAction.MagicTriggered -> handleMagicTrigger(state)
        CalculatorAction.ToggleShakeFeature -> {
            val nextEnabled = !state.shakeEnabled
            state.copy(shakeEnabled = nextEnabled, isMagicArmed = nextEnabled)
        }
        CalculatorAction.ToggleOneShotAntiCopy -> {
            val nextOneShot = !state.oneShotAntiCopy
            state.copy(oneShotAntiCopy = nextOneShot, isMagicArmed = state.shakeEnabled, acTapCount = 0)
        }
        CalculatorAction.ToggleWordByWordReveal -> state.copy(
            wordByWordReveal = !state.wordByWordReveal,
            revealedWordCount = 0,
        )
        is CalculatorAction.SetTriggerMode -> state.copy(triggerMode = action.mode)
        is CalculatorAction.SaveCustomText -> clearCalculation(state).copy(
            customText = action.text.ifBlank { CalculatorState.DEFAULT_CUSTOM_TEXT },
            isEditorOpen = false,
            isMagicArmed = state.shakeEnabled,
        )
        CalculatorAction.DismissEditor -> clearCalculation(state).copy(
            isEditorOpen = false,
        )
    }

    private fun handleDigit(state: CalculatorState, digit: Char): CalculatorState {
        if (digit !in '0'..'9') return state

        val base = if (state.isError) clearCalculation(state) else state
        val startingFresh = base.isEnteringNewNumber || base.showCustomText

        val nextDisplay = when {
            startingFresh -> digit.toString()
            base.display == CalculatorState.ZERO -> digit.toString()
            base.display.length >= MAX_INPUT_LENGTH -> return base
            else -> base.display + digit
        }

        val startingNewCalculation = startingFresh && base.activeOperator == null
        val nextSecret = (if (startingNewCalculation) {
            digit.toString()
        } else {
            base.secretBuffer + digit
        }).takeLast(CalculatorState.SECRET_CODE.length)

        return base.copy(
            display = nextDisplay,
            history = if (startingNewCalculation) "" else base.history,
            isError = false,
            showCustomText = false,
            revealedWordCount = 0,
            isMagicArmed = nextArmedAfterDismiss(base),
            isEnteringNewNumber = false,
            lastResult = if (startingNewCalculation) null else base.lastResult,
            lastOperand = if (startingNewCalculation) null else base.lastOperand,
            lastOperator = if (startingNewCalculation) null else base.lastOperator,
            secretBuffer = nextSecret,
            acTapCount = 0,
        )
    }

    private fun handleDecimal(state: CalculatorState): CalculatorState {
        val base = if (state.isError) clearCalculation(state) else state
        val startingFresh = base.isEnteringNewNumber || base.showCustomText

        if (!startingFresh && '.' in base.display) return base

        val startingNewCalculation = startingFresh && base.activeOperator == null
        val nextDisplay = if (startingFresh) "0." else "${base.display}."
        return base.copy(
            display = nextDisplay,
            history = if (startingNewCalculation) "" else base.history,
            isError = false,
            showCustomText = false,
            revealedWordCount = 0,
            isMagicArmed = nextArmedAfterDismiss(base),
            isEnteringNewNumber = false,
            lastResult = if (startingNewCalculation) null else base.lastResult,
            lastOperand = if (startingNewCalculation) null else base.lastOperand,
            lastOperator = if (startingNewCalculation) null else base.lastOperator,
            secretBuffer = "",
            acTapCount = 0,
        )
    }

    private fun handleOperator(state: CalculatorState, operator: Operator): CalculatorState {
        if (state.isError) return state

        val currentValue = state.display.toBigDecimalOrNull() ?: return state

        // Allow switching the active operator without recalculating when no second operand was typed yet.
        if (state.activeOperator != null && state.isEnteringNewNumber) {
            val first = state.firstOperand ?: currentValue
            return state.copy(
                activeOperator = operator,
                history = "${formatNumber(first)} ${operator.symbol}",
                showCustomText = false,
                secretBuffer = "",
            )
        }

        if (state.activeOperator != null && state.firstOperand != null) {
            val result = evaluate(state.firstOperand, currentValue, state.activeOperator)
                ?: return errorState(state)
            val formatted = formatNumber(result)
            return state.copy(
                display = formatted,
                history = "$formatted ${operator.symbol}",
                firstOperand = result,
                activeOperator = operator,
                isEnteringNewNumber = true,
                showCustomText = false,
                secretBuffer = "",
            )
        }

        return state.copy(
            firstOperand = currentValue,
            activeOperator = operator,
            history = "${formatNumber(currentValue)} ${operator.symbol}",
            isEnteringNewNumber = true,
            showCustomText = false,
            secretBuffer = "",
        )
    }

    private fun handleEquals(state: CalculatorState): CalculatorState {
        if (state.secretBuffer == CalculatorState.SECRET_CODE && state.activeOperator == null) {
            return state.copy(
                isEditorOpen = true,
                showCustomText = false,
                secretBuffer = "",
            )
        }

        if (state.isError) return clearCalculation(state)

        val currentValue = state.display.toBigDecimalOrNull() ?: return state

        return when {
            state.activeOperator != null && state.firstOperand != null -> {
                val op = state.activeOperator
                val result = evaluate(state.firstOperand, currentValue, op)
                    ?: return errorState(state)
                state.copy(
                    display = formatNumber(result),
                    history = "${formatNumber(state.firstOperand)} ${op.symbol} ${formatNumber(currentValue)} =",
                    firstOperand = null,
                    activeOperator = null,
                    isEnteringNewNumber = true,
                    showCustomText = false,
                    lastResult = result,
                    lastOperand = currentValue,
                    lastOperator = op,
                    secretBuffer = "",
                )
            }

            state.lastOperator != null && state.lastOperand != null -> {
                val left = state.lastResult ?: currentValue
                val op = state.lastOperator
                val right = state.lastOperand
                val result = evaluate(left, right, op) ?: return errorState(state)
                state.copy(
                    display = formatNumber(result),
                    history = "${formatNumber(left)} ${op.symbol} ${formatNumber(right)} =",
                    isEnteringNewNumber = true,
                    showCustomText = false,
                    lastResult = result,
                    secretBuffer = "",
                )
            }

            else -> state.copy(secretBuffer = "")
        }
    }

    private fun handleClearOrBackspace(state: CalculatorState): CalculatorState {
        if (state.showCustomText || state.isError) {
            return clearCalculation(state)
        }

        if (state.display == CalculatorState.ZERO) {
            val nextTaps = state.acTapCount + 1
            return if (nextTaps >= SECRET_REARM_AC_TAPS) {
                clearCalculation(state).copy(
                    isMagicArmed = if (state.shakeEnabled) true else state.isMagicArmed,
                    acTapCount = 0,
                )
            } else {
                clearCalculation(state).copy(acTapCount = nextTaps)
            }
        }

        val trimmed = state.display.dropLast(1)
        val isEmptyOrMinusOnly = trimmed.isEmpty() || trimmed == "-"

        return state.copy(
            display = if (isEmptyOrMinusOnly) CalculatorState.ZERO else trimmed,
            isEnteringNewNumber = isEmptyOrMinusOnly,
            lastResult = null,
            lastOperand = null,
            lastOperator = null,
            secretBuffer = state.secretBuffer.dropLast(1),
            acTapCount = 0,
        )
    }

    private fun handleToggleSign(state: CalculatorState): CalculatorState {
        if (state.isError || state.display == CalculatorState.ZERO) {
            return state.copy(showCustomText = false)
        }
        val value = state.display.toBigDecimalOrNull() ?: return state
        val negated = value.negate()
        return state.copy(
            display = formatNumber(negated),
            showCustomText = false,
            lastResult = if (state.isEnteringNewNumber) negated else state.lastResult,
        )
    }

    private fun handlePercentage(state: CalculatorState): CalculatorState {
        if (state.isError || state.display == CalculatorState.ZERO) {
            return state.copy(showCustomText = false)
        }
        val value = state.display.toBigDecimalOrNull() ?: return state
        val percent = value.divide(BigDecimal(100), mathContext)
        return state.copy(
            display = formatNumber(percent),
            showCustomText = false,
            lastResult = if (state.isEnteringNewNumber) percent else state.lastResult,
        )
    }

    private fun handleMagicTrigger(state: CalculatorState): CalculatorState {
        if (!state.canTriggerMagic || state.isEditorOpen || state.isError) return state
        if (!state.showCustomText && state.display == CalculatorState.ZERO) return state

        if (state.wordByWordReveal) {
            val totalWords = state.customText.trim()
                .split(Regex("\\s+"))
                .count { it.isNotEmpty() }
                .coerceAtLeast(1)
            val nextCount = (if (state.showCustomText) state.revealedWordCount + 1 else 1)
                .coerceAtMost(totalWords)
            return state.copy(
                showCustomText = true,
                revealedWordCount = nextCount,
            )
        }

        return state.copy(
            showCustomText = true,
            revealedWordCount = 0,
        )
    }

    private fun nextArmedAfterDismiss(state: CalculatorState): Boolean =
        if (state.showCustomText && state.oneShotAntiCopy) false else state.isMagicArmed

    private fun clearCalculation(state: CalculatorState): CalculatorState = state.copy(
        display = CalculatorState.ZERO,
        history = "",
        isError = false,
        showCustomText = false,
        revealedWordCount = 0,
        isMagicArmed = nextArmedAfterDismiss(state),
        firstOperand = null,
        activeOperator = null,
        isEnteringNewNumber = true,
        lastResult = null,
        lastOperand = null,
        lastOperator = null,
        secretBuffer = "",
        acTapCount = 0,
    )

    private fun errorState(state: CalculatorState): CalculatorState = clearCalculation(state).copy(
        display = CalculatorState.ERROR_TEXT,
        isError = true,
    )

    fun evaluate(first: BigDecimal, second: BigDecimal, operator: Operator): BigDecimal? = when (operator) {
        Operator.ADD -> first.add(second, mathContext)
        Operator.SUBTRACT -> first.subtract(second, mathContext)
        Operator.MULTIPLY -> first.multiply(second, mathContext)
        Operator.DIVIDE -> if (second.compareTo(BigDecimal.ZERO) == 0) {
            null
        } else {
            first.divide(second, mathContext)
        }
    }

    fun formatNumber(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return CalculatorState.ZERO
        val normalized = value.stripTrailingZeros()
        val plain = normalized.toPlainString()
        return if (plain.length > MAX_INPUT_LENGTH) {
            normalized.round(MathContext(9)).toString()
        } else {
            plain
        }
    }
}
