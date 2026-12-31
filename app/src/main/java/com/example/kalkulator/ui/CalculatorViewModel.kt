package com.example.kalkulator.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.kalkulator.data.MagicPreferences
import com.example.kalkulator.domain.CalculatorAction
import com.example.kalkulator.domain.CalculatorEngine
import com.example.kalkulator.domain.CalculatorState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CalculatorViewModel(
    private val preferences: MagicPreferences,
) : ViewModel() {

    private val _state = MutableStateFlow(
        CalculatorState(
            customText = preferences.loadCustomText(),
            shakeEnabled = preferences.loadShakeEnabled(),
            oneShotAntiCopy = preferences.loadOneShotAntiCopy(),
            wordByWordReveal = preferences.loadWordByWordReveal(),
            isMagicArmed = preferences.loadShakeEnabled(),
            triggerMode = preferences.loadTriggerMode(),
        )
    )
    val state: StateFlow<CalculatorState> = _state.asStateFlow()

    fun onAction(action: CalculatorAction) {
        var updatedState: CalculatorState? = null
        _state.update { current ->
            CalculatorEngine.reduce(current, action).also { updatedState = it }
        }

        val next = updatedState ?: return
        when (action) {
            is CalculatorAction.SaveCustomText -> preferences.saveCustomText(next.customText)
            CalculatorAction.ToggleShakeFeature -> preferences.saveShakeEnabled(next.shakeEnabled)
            CalculatorAction.ToggleOneShotAntiCopy -> preferences.saveOneShotAntiCopy(next.oneShotAntiCopy)
            CalculatorAction.ToggleWordByWordReveal -> preferences.saveWordByWordReveal(next.wordByWordReveal)
            is CalculatorAction.SetTriggerMode -> preferences.saveTriggerMode(next.triggerMode)
            else -> Unit
        }
    }

    companion object {
        fun factory(preferences: MagicPreferences): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(CalculatorViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return CalculatorViewModel(preferences) as T
                }
            }
    }
}
