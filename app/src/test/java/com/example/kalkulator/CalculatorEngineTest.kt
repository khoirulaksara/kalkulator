package com.example.kalkulator

import com.example.kalkulator.domain.CalculatorAction
import com.example.kalkulator.domain.CalculatorEngine
import com.example.kalkulator.domain.CalculatorState
import com.example.kalkulator.domain.MagicTriggerMode
import com.example.kalkulator.domain.Operator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    private fun runActions(
        initial: CalculatorState = CalculatorState(),
        vararg actions: CalculatorAction,
    ): CalculatorState = actions.fold(initial, CalculatorEngine::reduce)

    private fun digits(number: String): Array<CalculatorAction> =
        number.map { ch ->
            if (ch == '.') CalculatorAction.Decimal else CalculatorAction.Digit(ch)
        }.toTypedArray()

    @Test
    fun `exact decimal addition avoids floating point drift`() {
        val state = runActions(
            CalculatorState(),
            *digits("0.1"),
            CalculatorAction.OperatorPressed(Operator.ADD),
            *digits("0.2"),
            CalculatorAction.Equals,
        )
        assertEquals("0.3", state.display)
        assertEquals("0.1 + 0.2 =", state.history)
    }

    @Test
    fun `division by zero enters error state and recovers on next digit`() {
        val errorState = runActions(
            CalculatorState(),
            *digits("8"),
            CalculatorAction.OperatorPressed(Operator.DIVIDE),
            *digits("0"),
            CalculatorAction.Equals,
        )
        assertTrue(errorState.isError)
        assertEquals(CalculatorState.ERROR_TEXT, errorState.display)

        val recovered = CalculatorEngine.reduce(errorState, CalculatorAction.Digit('5'))
        assertFalse(recovered.isError)
        assertEquals("5", recovered.display)
    }

    @Test
    fun `switching operator before entering second number updates operator without calculating`() {
        val state = runActions(
            CalculatorState(),
            *digits("9"),
            CalculatorAction.OperatorPressed(Operator.ADD),
            CalculatorAction.OperatorPressed(Operator.MULTIPLY),
            *digits("3"),
            CalculatorAction.Equals,
        )
        assertEquals("27", state.display)
    }

    @Test
    fun `repeated equals repeats last operation`() {
        val state = runActions(
            CalculatorState(),
            *digits("5"),
            CalculatorAction.OperatorPressed(Operator.ADD),
            *digits("2"),
            CalculatorAction.Equals,
            CalculatorAction.Equals,
            CalculatorAction.Equals,
        )
        assertEquals("11", state.display)
    }

    @Test
    fun `backspace handles negative single digit safely`() {
        val state = runActions(
            CalculatorState(),
            *digits("5"),
            CalculatorAction.ToggleSign,
            CalculatorAction.ClearOrBackspace,
        )
        assertEquals("0", state.display)
    }

    @Test
    fun `percentage divides display value by 100`() {
        val state = runActions(
            CalculatorState(),
            *digits("25"),
            CalculatorAction.Percentage,
        )
        assertEquals("0.25", state.display)
    }

    @Test
    fun `secret code 1337 followed by equals opens custom text editor and resets display to zero on OK`() {
        val state = runActions(
            CalculatorState(),
            *digits("1337"),
            CalculatorAction.Equals,
        )
        assertTrue(state.isEditorOpen)

        val saved = CalculatorEngine.reduce(state, CalculatorAction.SaveCustomText("Halo Dunia"))
        assertFalse(saved.isEditorOpen)
        assertEquals("Halo Dunia", saved.customText)
        assertEquals("0", saved.display)
        assertEquals("", saved.history)

        val dismissed = CalculatorEngine.reduce(state, CalculatorAction.DismissEditor)
        assertFalse(dismissed.isEditorOpen)
        assertEquals("0", dismissed.display)
    }

    @Test
    fun `magic trigger reveals custom text only when enabled and display is non-zero`() {
        val atZero = runActions(
            CalculatorState(customText = "Magic!"),
            CalculatorAction.MagicTriggered,
        )
        assertFalse(atZero.showCustomText)

        val nonZero = runActions(
            CalculatorState(customText = "Magic!"),
            *digits("42"),
            CalculatorAction.MagicTriggered,
        )
        assertTrue(nonZero.showCustomText)
        assertEquals("Magic!", nonZero.visibleDisplay)

        val disabled = runActions(
            CalculatorState(customText = "Magic!", shakeEnabled = false),
            *digits("42"),
            CalculatorAction.MagicTriggered,
        )
        assertFalse(disabled.showCustomText)
    }

    @Test
    fun `one-shot anti-copy auto-locks after reveal and silently re-arms on triple-tap AC`() {
        val revealed = runActions(
            CalculatorState(customText = "Sulap!", oneShotAntiCopy = true, isMagicArmed = true),
            *digits("77"),
            CalculatorAction.MagicTriggered,
        )
        assertTrue(revealed.showCustomText)

        // Clearing disarms automatically so friends can't copy the trick
        val afterClear = runActions(
            revealed,
            CalculatorAction.ClearOrBackspace,
            *digits("99"),
            CalculatorAction.MagicTriggered,
        )
        assertFalse(afterClear.isMagicArmed)
        assertFalse(afterClear.showCustomText)
        assertEquals("99", afterClear.visibleDisplay)

        // 1 or 2 taps on AC at 0 stay locked
        val twoAcTaps = runActions(
            afterClear,
            CalculatorAction.ClearAll,
            CalculatorAction.ClearOrBackspace,
            CalculatorAction.ClearOrBackspace,
        )
        assertFalse(twoAcTaps.isMagicArmed)

        // 3rd consecutive tap on AC naturally re-arms for 1 more trick
        val reArmed = runActions(
            twoAcTaps,
            CalculatorAction.ClearOrBackspace,
            *digits("42"),
            CalculatorAction.MagicTriggered,
        )
        assertTrue(reArmed.showCustomText)
        assertEquals("Sulap!", reArmed.visibleDisplay)
    }

    @Test
    fun `word by word reveal shows one additional word per trigger and locks after clear`() {
        val initial = CalculatorState(
            customText = "Kamu Pasti Kaget",
            wordByWordReveal = true,
            oneShotAntiCopy = true,
            isMagicArmed = true,
        )

        val step1 = runActions(initial, *digits("12"), CalculatorAction.MagicTriggered)
        assertTrue(step1.showCustomText)
        assertEquals("Kamu", step1.visibleDisplay)

        val step2 = CalculatorEngine.reduce(step1, CalculatorAction.MagicTriggered)
        assertEquals("Kamu Pasti", step2.visibleDisplay)

        val step3 = CalculatorEngine.reduce(step2, CalculatorAction.MagicTriggered)
        assertEquals("Kamu Pasti Kaget", step3.visibleDisplay)

        // Extra trigger stays cleanly at full text
        val step4 = CalculatorEngine.reduce(step3, CalculatorAction.MagicTriggered)
        assertEquals("Kamu Pasti Kaget", step4.visibleDisplay)

        // Clearing resets word progress and auto-locks anti-copy
        val cleared = CalculatorEngine.reduce(step4, CalculatorAction.ClearOrBackspace)
        assertEquals("0", cleared.visibleDisplay)
        assertFalse(cleared.isMagicArmed)
    }

    @Test
    fun `set trigger mode updates state cleanly`() {
        val updated = CalculatorEngine.reduce(
            CalculatorState(),
            CalculatorAction.SetTriggerMode(MagicTriggerMode.PROXIMITY_AND_SHAKE),
        )
        assertEquals(MagicTriggerMode.PROXIMITY_AND_SHAKE, updated.triggerMode)
    }

    @Test
    fun `starting a new number after equals clears previous history and last operation`() {
        val state = runActions(
            CalculatorState(),
            *digits("5"),
            CalculatorAction.OperatorPressed(Operator.ADD),
            *digits("3"),
            CalculatorAction.Equals,
            *digits("2"),
            CalculatorAction.Equals,
        )
        assertEquals("2", state.display)
        assertEquals("", state.history)
    }

    @Test
    fun `toggle shake feature flips shakeEnabled flag`() {
        val initial = CalculatorState(shakeEnabled = true)
        val toggledOff = CalculatorEngine.reduce(initial, CalculatorAction.ToggleShakeFeature)
        assertFalse(toggledOff.shakeEnabled)
        val toggledOn = CalculatorEngine.reduce(toggledOff, CalculatorAction.ToggleShakeFeature)
        assertTrue(toggledOn.shakeEnabled)
    }
}
