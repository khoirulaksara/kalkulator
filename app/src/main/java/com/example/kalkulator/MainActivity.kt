package com.example.kalkulator

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kalkulator.data.SharedPreferencesMagicPreferences
import com.example.kalkulator.domain.CalculatorAction
import com.example.kalkulator.sensor.shakeEvents
import com.example.kalkulator.ui.CalculatorScreen
import com.example.kalkulator.ui.CalculatorViewModel
import com.example.kalkulator.ui.CustomTextEditorScreen
import com.example.kalkulator.ui.theme.MagicKalkulatorTheme

class MainActivity : ComponentActivity() {

    private val preferences by lazy { SharedPreferencesMagicPreferences(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        hideSystemNavigationBar()

        setContent {
            MagicKalkulatorTheme {
                val viewModel: CalculatorViewModel = viewModel(
                    factory = CalculatorViewModel.factory(preferences),
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current

                LaunchedEffect(state.shakeEnabled, lifecycleOwner) {
                    if (!state.shakeEnabled) return@LaunchedEffect
                    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        context.shakeEvents().collect {
                            viewModel.onAction(CalculatorAction.ShakeDetected)
                        }
                    }
                }

                if (state.isEditorOpen) {
                    CustomTextEditorScreen(
                        initialText = state.customText,
                        shakeEnabled = state.shakeEnabled,
                        onToggleShake = { viewModel.onAction(CalculatorAction.ToggleShakeFeature) },
                        onSave = { viewModel.onAction(CalculatorAction.SaveCustomText(it)) },
                        onBack = { viewModel.onAction(CalculatorAction.DismissEditor) },
                    )
                } else {
                    CalculatorScreen(
                        state = state,
                        onAction = viewModel::onAction,
                    )
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemNavigationBar()
        }
    }

    private fun hideSystemNavigationBar() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }
    }
}
