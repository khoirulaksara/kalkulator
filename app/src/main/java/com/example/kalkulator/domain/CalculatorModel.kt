package com.example.kalkulator.domain

import java.math.BigDecimal

enum class Operator(val symbol: String) {
    ADD("+"),
    SUBTRACT("-"),
    MULTIPLY("×"),
    DIVIDE("÷"),
}

enum class MagicTriggerMode(
    val storageKey: String,
    val title: String,
    val subtitle: String,
    val usesProximity: Boolean,
    val isHiddenReveal: Boolean,
) {
    PROXIMITY_WAVE(
        storageKey = "proximity_wave",
        title = "Tutup / Melayang di Atas Layar",
        subtitle = "Tahan telapak tangan 2–3 cm di atas sensor (~0,65 dtk) tanpa menyentuh layar — berubah diam-diam",
        usesProximity = true,
        isHiddenReveal = true,
    ),
    PROXIMITY_AND_SHAKE(
        storageKey = "proximity_and_shake",
        title = "Tutup Layar + Goyang",
        subtitle = "Tutup sensor atas sambil goyang ringan — paling aman dari salah picu",
        usesProximity = true,
        isHiddenReveal = true,
    ),
    FACE_DOWN_FLIP(
        storageKey = "face_down_flip",
        title = "Balik HP ke Meja",
        subtitle = "Tengkurapkan HP lalu balikkan kembali — angka sudah berubah jadi prediksi",
        usesProximity = false,
        isHiddenReveal = true,
    ),
    SHAKE(
        storageKey = "shake",
        title = "Goyang HP",
        subtitle = "Goyangkan HP untuk mengubah angka dengan animasi morph sulap",
        usesProximity = false,
        isHiddenReveal = false,
    );

    companion object {
        fun fromKey(key: String?): MagicTriggerMode =
            entries.firstOrNull { it.storageKey == key } ?: PROXIMITY_WAVE
    }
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
    data object MagicTriggered : CalculatorAction
    data object ToggleShakeFeature : CalculatorAction
    data object ToggleOneShotAntiCopy : CalculatorAction
    data object ToggleWordByWordReveal : CalculatorAction
    data class SetTriggerMode(val mode: MagicTriggerMode) : CalculatorAction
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
    val oneShotAntiCopy: Boolean = true,
    val wordByWordReveal: Boolean = false,
    val isMagicArmed: Boolean = true,
    val revealedWordCount: Int = 0,
    val triggerMode: MagicTriggerMode = MagicTriggerMode.PROXIMITY_WAVE,
    val isEditorOpen: Boolean = false,
    internal val firstOperand: BigDecimal? = null,
    internal val activeOperator: Operator? = null,
    internal val isEnteringNewNumber: Boolean = true,
    internal val lastResult: BigDecimal? = null,
    internal val lastOperand: BigDecimal? = null,
    internal val lastOperator: Operator? = null,
    internal val secretBuffer: String = "",
    internal val acTapCount: Int = 0,
) {
    val clearButtonLabel: String
        get() = if (display == ZERO || showCustomText || isError) "AC" else "⌫"

    val visibleDisplay: String
        get() = when {
            !showCustomText -> display
            wordByWordReveal -> {
                val words = customText.trim().split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
                if (words.isEmpty()) {
                    customText
                } else {
                    words.take(revealedWordCount.coerceAtLeast(1)).joinToString(" ")
                }
            }
            else -> customText
        }

    val canTriggerMagic: Boolean
        get() = shakeEnabled && (!oneShotAntiCopy || isMagicArmed)

    companion object {
        const val ZERO = "0"
        const val ERROR_TEXT = "Error"
        const val DEFAULT_CUSTOM_TEXT = "Custom Text"
        const val SECRET_CODE = "1337"
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
