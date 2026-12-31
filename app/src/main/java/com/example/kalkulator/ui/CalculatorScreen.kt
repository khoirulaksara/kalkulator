package com.example.kalkulator.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalkulator.domain.CalculatorAction
import com.example.kalkulator.domain.CalculatorState
import com.example.kalkulator.domain.Operator
import com.example.kalkulator.ui.theme.CalculatorColors
import com.example.kalkulator.ui.theme.SfProDisplay

@Composable
fun CalculatorScreen(
    state: CalculatorState,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val buttonSpacing = 14.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CalculatorColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.Bottom,
    ) {
        // iPhone-style display area
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End,
        ) {
            if (state.history.isNotEmpty()) {
                Text(
                    text = state.history,
                    style = TextStyle(
                        color = CalculatorColors.SecondaryText,
                        fontSize = 26.sp,
                        fontFamily = SfProDisplay,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                        textAlign = TextAlign.End,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            AnimatedContent(
                targetState = state.showCustomText to state.visibleDisplay,
                transitionSpec = {
                    if (targetState.first && !initialState.first) {
                        fadeIn(animationSpec = tween(durationMillis = 420)) togetherWith
                            fadeOut(animationSpec = tween(durationMillis = 150))
                    } else {
                        fadeIn(animationSpec = tween(durationMillis = 60)) togetherWith
                            fadeOut(animationSpec = tween(durationMillis = 60))
                    }
                },
                label = "ios_calculator_display",
            ) { (isCustom, text) ->
                val displaySize = computeDisplayFontSize(text, isCustom)
                Text(
                    text = text,
                    style = TextStyle(
                        color = CalculatorColors.PrimaryText,
                        fontSize = displaySize,
                        lineHeight = displaySize * 1.08f,
                        letterSpacing = if (isCustom) (-0.5).sp else (-2).sp,
                        fontFamily = SfProDisplay,
                        fontWeight = if (isCustom) FontWeight.Medium else FontWeight.Normal,
                        fontFeatureSettings = if (isCustom) null else "tnum",
                        textAlign = TextAlign.End,
                    ),
                    maxLines = if (isCustom) 3 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Pixel-perfect iPhone keypad geometry
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val buttonSize = (maxWidth - buttonSpacing * 3) / 4

            Column(verticalArrangement = Arrangement.spacedBy(buttonSpacing)) {
                Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
                    IosCalcButton(
                        label = state.clearButtonLabel,
                        containerColor = CalculatorColors.FunctionButton,
                        pressedColor = CalculatorColors.FunctionButtonPressed,
                        contentColor = CalculatorColors.DarkText,
                        size = buttonSize,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Medium,
                        onClick = { onAction(CalculatorAction.ClearOrBackspace) },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAction(CalculatorAction.ClearAll)
                        },
                    )
                    IosCalcButton(
                        label = "±",
                        containerColor = CalculatorColors.FunctionButton,
                        pressedColor = CalculatorColors.FunctionButtonPressed,
                        contentColor = CalculatorColors.DarkText,
                        size = buttonSize,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Medium,
                        onClick = { onAction(CalculatorAction.ToggleSign) },
                    )
                    IosCalcButton(
                        label = "%",
                        containerColor = CalculatorColors.FunctionButton,
                        pressedColor = CalculatorColors.FunctionButtonPressed,
                        contentColor = CalculatorColors.DarkText,
                        size = buttonSize,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Medium,
                        onClick = { onAction(CalculatorAction.Percentage) },
                    )
                    IosOperatorButton(
                        operator = Operator.DIVIDE,
                        displaySymbol = "÷",
                        isActive = state.activeOperator == Operator.DIVIDE && state.isEnteringNewNumber,
                        size = buttonSize,
                        onClick = { onAction(CalculatorAction.OperatorPressed(Operator.DIVIDE)) },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
                    IosDigitButton('7', buttonSize, onAction)
                    IosDigitButton('8', buttonSize, onAction)
                    IosDigitButton('9', buttonSize, onAction)
                    IosOperatorButton(
                        operator = Operator.MULTIPLY,
                        displaySymbol = "×",
                        isActive = state.activeOperator == Operator.MULTIPLY && state.isEnteringNewNumber,
                        size = buttonSize,
                        onClick = { onAction(CalculatorAction.OperatorPressed(Operator.MULTIPLY)) },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
                    IosDigitButton('4', buttonSize, onAction)
                    IosDigitButton('5', buttonSize, onAction)
                    IosDigitButton('6', buttonSize, onAction)
                    IosOperatorButton(
                        operator = Operator.SUBTRACT,
                        displaySymbol = "−",
                        isActive = state.activeOperator == Operator.SUBTRACT && state.isEnteringNewNumber,
                        size = buttonSize,
                        onClick = { onAction(CalculatorAction.OperatorPressed(Operator.SUBTRACT)) },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
                    IosDigitButton('1', buttonSize, onAction)
                    IosDigitButton('2', buttonSize, onAction)
                    IosDigitButton('3', buttonSize, onAction)
                    IosOperatorButton(
                        operator = Operator.ADD,
                        displaySymbol = "+",
                        isActive = state.activeOperator == Operator.ADD && state.isEnteringNewNumber,
                        size = buttonSize,
                        onClick = { onAction(CalculatorAction.OperatorPressed(Operator.ADD)) },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
                    IosZeroButton(
                        buttonSize = buttonSize,
                        spacing = buttonSpacing,
                        onClick = { onAction(CalculatorAction.Digit('0')) },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAction(CalculatorAction.ToggleShakeFeature)
                        },
                    )
                    IosCalcButton(
                        label = ".",
                        containerColor = CalculatorColors.DigitButton,
                        pressedColor = CalculatorColors.DigitButtonPressed,
                        contentColor = CalculatorColors.PrimaryText,
                        size = buttonSize,
                        fontSize = 36.sp,
                        onClick = { onAction(CalculatorAction.Decimal) },
                    )
                    IosCalcButton(
                        label = "=",
                        containerColor = CalculatorColors.OperatorButton,
                        pressedColor = CalculatorColors.OperatorButtonPressed,
                        contentColor = CalculatorColors.PrimaryText,
                        size = buttonSize,
                        fontSize = 40.sp,
                        onClick = { onAction(CalculatorAction.Equals) },
                    )
                }
            }
        }
    }
}

@Composable
private fun IosDigitButton(
    digit: Char,
    size: Dp,
    onAction: (CalculatorAction) -> Unit,
) {
    IosCalcButton(
        label = digit.toString(),
        containerColor = CalculatorColors.DigitButton,
        pressedColor = CalculatorColors.DigitButtonPressed,
        contentColor = CalculatorColors.PrimaryText,
        size = size,
        fontSize = 36.sp,
        onClick = { onAction(CalculatorAction.Digit(digit)) },
    )
}

@Composable
private fun IosOperatorButton(
    operator: Operator,
    displaySymbol: String,
    isActive: Boolean,
    size: Dp,
    onClick: () -> Unit,
) {
    IosCalcButton(
        label = displaySymbol,
        containerColor = if (isActive) {
            CalculatorColors.OperatorActiveBackground
        } else {
            CalculatorColors.OperatorButton
        },
        pressedColor = CalculatorColors.OperatorButtonPressed,
        contentColor = if (isActive) {
            CalculatorColors.OperatorActiveContent
        } else {
            CalculatorColors.PrimaryText
        },
        size = size,
        fontSize = 40.sp,
        onClick = onClick,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosZeroButton(
    buttonSize: Dp,
    spacing: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val backgroundColor by animateColorAsState(
        targetValue = if (isPressed) {
            CalculatorColors.DigitButtonPressed
        } else {
            CalculatorColors.DigitButton
        },
        animationSpec = tween(durationMillis = if (isPressed) 40 else 220),
        label = "ios_zero_bg",
    )

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .width(buttonSize * 2 + spacing)
            .height(buttonSize)
            .clip(RoundedCornerShape(percent = 50))
            .background(backgroundColor)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        // Center the "0" inside the left circular half, matching iPhone Calculator
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(buttonSize),
        ) {
            Text(
                text = "0",
                color = CalculatorColors.PrimaryText,
                fontSize = 36.sp,
                fontFamily = SfProDisplay,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosCalcButton(
    label: String,
    containerColor: Color,
    pressedColor: Color,
    contentColor: Color,
    size: Dp,
    shape: Shape = CircleShape,
    fontSize: TextUnit = 36.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedBg by animateColorAsState(
        targetValue = if (isPressed) pressedColor else containerColor,
        animationSpec = tween(durationMillis = if (isPressed) 40 else 220),
        label = "ios_btn_bg",
    )
    val animatedContent by animateColorAsState(
        targetValue = contentColor,
        animationSpec = tween(durationMillis = 180),
        label = "ios_btn_fg",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(animatedBg)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Text(
            text = label,
            color = animatedContent,
            fontSize = fontSize,
            fontFamily = SfProDisplay,
            fontWeight = fontWeight,
            maxLines = 1,
        )
    }
}

private fun computeDisplayFontSize(text: String, isCustom: Boolean): TextUnit = when {
    isCustom && text.length > 24 -> 36.sp
    isCustom && text.length > 12 -> 50.sp
    text.length > 11 -> 44.sp
    text.length > 8 -> 58.sp
    text.length > 6 -> 72.sp
    else -> 88.sp
}
