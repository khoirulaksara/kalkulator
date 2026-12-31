package com.example.kalkulator.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun CalculatorScreen(
    state: CalculatorState,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val buttonSpacing = 14.dp

    // Magic reveal text & subtle scale:
    // - Hidden modes (Proximity / Flip): instant seamless swap while covered by hand/table.
    // - Visible Shake mode: smooth digit-to-text magic morph reveal.
    var renderedText by remember { mutableStateOf(state.visibleDisplay) }
    val scaleAnim = remember { Animatable(1f) }

    LaunchedEffect(state.showCustomText, state.visibleDisplay, state.revealedWordCount, state.triggerMode) {
        if (state.showCustomText && !state.triggerMode.isHiddenReveal) {
            val target = state.visibleDisplay
            val stablePrefixLength = if (target.startsWith(renderedText) && renderedText.isNotEmpty()) {
                renderedText.length
            } else {
                0
            }
            val morphCharset = "0123456789"
            val steps = 8
            scaleAnim.snapTo(0.96f)
            for (step in 1 until steps) {
                val revealEnd = stablePrefixLength +
                    ((target.length - stablePrefixLength) * step) / steps
                renderedText = buildString(target.length) {
                    for (i in target.indices) {
                        val ch = target[i]
                        if (i < revealEnd || ch.isWhitespace()) {
                            append(ch)
                        } else {
                            append(morphCharset[Random.nextInt(morphCharset.length)])
                        }
                    }
                }
                delay(38L)
            }
            renderedText = target
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        } else {
            scaleAnim.snapTo(1f)
            renderedText = state.visibleDisplay
        }
    }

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
            if (state.history.isNotEmpty() && !state.showCustomText) {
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

            val isCustom = state.showCustomText
            val displaySize = computeDisplayFontSize(renderedText, isCustom)
            Text(
                text = renderedText,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                    },
            )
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

@Composable
private fun IosZeroButton(
    buttonSize: Dp,
    spacing: Dp,
    onClick: () -> Unit,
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
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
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
