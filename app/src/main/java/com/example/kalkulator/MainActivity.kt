package com.example.kalkulator

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kalkulator.data.SharedPreferencesMagicPreferences
import com.example.kalkulator.domain.CalculatorAction
import com.example.kalkulator.sensor.SensorDebugInfo
import com.example.kalkulator.sensor.hasCoverSensor
import com.example.kalkulator.sensor.liveSensorDebugFlow
import com.example.kalkulator.sensor.magicTriggerEvents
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

        setContent {
            MagicKalkulatorTheme {
                val viewModel: CalculatorViewModel = viewModel(
                    factory = CalculatorViewModel.factory(preferences),
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val coverSensorAvailable = remember(context) { context.hasCoverSensor() }
                var sensorDebug by remember { mutableStateOf(SensorDebugInfo()) }

                LaunchedEffect(state.isEditorOpen, lifecycleOwner) {
                    if (!state.isEditorOpen) return@LaunchedEffect
                    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        context.liveSensorDebugFlow().collect { sensorDebug = it }
                    }
                }

                LaunchedEffect(state.canTriggerMagic, state.triggerMode, lifecycleOwner) {
                    if (!state.canTriggerMagic) return@LaunchedEffect
                    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        context.magicTriggerEvents(
                            mode = state.triggerMode,
                            isWindowFocused = { hasWindowFocus() },
                        ).collect {
                            viewModel.onAction(CalculatorAction.MagicTriggered)
                        }
                    }
                }

                if (state.isEditorOpen) {
                    CustomTextEditorScreen(
                        initialText = state.customText,
                        magicEnabled = state.shakeEnabled,
                        oneShotAntiCopy = state.oneShotAntiCopy,
                        wordByWordReveal = state.wordByWordReveal,
                        selectedMode = state.triggerMode,
                        hasCoverSensor = coverSensorAvailable,
                        sensorDebug = sensorDebug,
                        onToggleMagic = { viewModel.onAction(CalculatorAction.ToggleShakeFeature) },
                        onToggleOneShotAntiCopy = {
                            viewModel.onAction(CalculatorAction.ToggleOneShotAntiCopy)
                        },
                        onToggleWordByWordReveal = {
                            viewModel.onAction(CalculatorAction.ToggleWordByWordReveal)
                        },
                        onSelectMode = { viewModel.onAction(CalculatorAction.SetTriggerMode(it)) },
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
}
