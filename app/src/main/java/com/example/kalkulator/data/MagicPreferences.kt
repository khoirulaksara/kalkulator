package com.example.kalkulator.data

import android.content.Context
import androidx.core.content.edit
import com.example.kalkulator.domain.CalculatorState
import com.example.kalkulator.domain.MagicTriggerMode

interface MagicPreferences {
    fun loadCustomText(): String
    fun saveCustomText(text: String)
    fun loadShakeEnabled(): Boolean
    fun saveShakeEnabled(enabled: Boolean)
    fun loadTriggerMode(): MagicTriggerMode
    fun saveTriggerMode(mode: MagicTriggerMode)
    fun loadOneShotAntiCopy(): Boolean
    fun saveOneShotAntiCopy(enabled: Boolean)
    fun loadWordByWordReveal(): Boolean
    fun saveWordByWordReveal(enabled: Boolean)
}

class SharedPreferencesMagicPreferences(context: Context) : MagicPreferences {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadCustomText(): String =
        prefs.getString(KEY_CUSTOM_TEXT, CalculatorState.DEFAULT_CUSTOM_TEXT)
            ?: CalculatorState.DEFAULT_CUSTOM_TEXT

    override fun saveCustomText(text: String) {
        prefs.edit { putString(KEY_CUSTOM_TEXT, text) }
    }

    override fun loadShakeEnabled(): Boolean =
        prefs.getBoolean(KEY_SHAKE_ENABLED, true)

    override fun saveShakeEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SHAKE_ENABLED, enabled) }
    }

    override fun loadTriggerMode(): MagicTriggerMode =
        MagicTriggerMode.fromKey(prefs.getString(KEY_TRIGGER_MODE, null))

    override fun saveTriggerMode(mode: MagicTriggerMode) {
        prefs.edit { putString(KEY_TRIGGER_MODE, mode.storageKey) }
    }

    override fun loadOneShotAntiCopy(): Boolean =
        prefs.getBoolean(KEY_ONE_SHOT_ANTI_COPY, true)

    override fun saveOneShotAntiCopy(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ONE_SHOT_ANTI_COPY, enabled) }
    }

    override fun loadWordByWordReveal(): Boolean =
        prefs.getBoolean(KEY_WORD_BY_WORD_REVEAL, false)

    override fun saveWordByWordReveal(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_WORD_BY_WORD_REVEAL, enabled) }
    }

    private companion object {
        const val PREFS_NAME = "magic_kalkulator_prefs"
        const val KEY_CUSTOM_TEXT = "custom_text"
        const val KEY_SHAKE_ENABLED = "shake_enabled"
        const val KEY_TRIGGER_MODE = "trigger_mode"
        const val KEY_ONE_SHOT_ANTI_COPY = "one_shot_anti_copy"
        const val KEY_WORD_BY_WORD_REVEAL = "word_by_word_reveal"
    }
}
