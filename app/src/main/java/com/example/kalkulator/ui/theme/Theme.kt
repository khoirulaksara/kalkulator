package com.example.kalkulator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.kalkulator.R

val SfProDisplay = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.Normal),
    Font(R.font.sf_pro_display_medium, FontWeight.Medium),
    Font(R.font.sf_pro_display_semibold, FontWeight.SemiBold),
    Font(R.font.sf_pro_display_bold, FontWeight.Bold),
)

/**
 * Authentic iOS Calculator color tokens.
 */
object CalculatorColors {
    val Background = Color(0xFF000000)
    val CardSurface = Color(0xFF1C1C1E)
    val DigitButton = Color(0xFF333333)
    val DigitButtonPressed = Color(0xFF737373)
    val FunctionButton = Color(0xFFA5A5A5)
    val FunctionButtonPressed = Color(0xFFD9D9D9)
    val OperatorButton = Color(0xFFFF9F0A)
    val OperatorButtonPressed = Color(0xFFFBC78D)
    val OperatorActiveBackground = Color(0xFFFFFFFF)
    val OperatorActiveContent = Color(0xFFFF9F0A)
    val PrimaryText = Color(0xFFFFFFFF)
    val DarkText = Color(0xFF000000)
    val SecondaryText = Color(0xFF8E8E93)
}

private val MagicDarkColorScheme = darkColorScheme(
    primary = CalculatorColors.OperatorButton,
    onPrimary = CalculatorColors.PrimaryText,
    background = CalculatorColors.Background,
    onBackground = CalculatorColors.PrimaryText,
    surface = CalculatorColors.CardSurface,
    onSurface = CalculatorColors.PrimaryText,
)

private val MagicTypography = Typography(
    displayLarge = TextStyle(fontFamily = SfProDisplay, fontWeight = FontWeight.Normal),
    headlineMedium = TextStyle(fontFamily = SfProDisplay, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = SfProDisplay, fontWeight = FontWeight.Normal),
)

@Composable
fun MagicKalkulatorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MagicDarkColorScheme,
        typography = MagicTypography,
        content = content,
    )
}
