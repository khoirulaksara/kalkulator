package com.example.kalkulator.data

import android.content.Context
import androidx.core.content.edit
import com.example.kalkulator.domain.CalculatorState

interface MagicPreferences {
    fun loadCustomText(): String
    fun saveCustomText(text: String)
    fun loadShakeEnabled(): Boolean
    fun saveShakeEnabled(enabled: Boolean)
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

    private companion object {
        const val PREFS_NAME = "magic_kalkulator_prefs"
        const val KEY_CUSTOM_TEXT = "custom_text"
        const val KEY_SHAKE_ENABLED = "shake_enabled"
    }
}
