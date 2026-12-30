package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LedgerExtendedColors(
    val sheetBackground: Color,
    val zebraRow: Color,
    val footerRow: Color,
    val gridLine: Color,
    val headerBackground: Color,
    val onHeader: Color,
    val singleRateContainer: Color,
    val onSingleRateContainer: Color,
    val bothRateContainer: Color,
    val onBothRateContainer: Color,
)

private val LightExtendedColors = LedgerExtendedColors(
    sheetBackground = SheetWhite,
    zebraRow = SheetZebra,
    footerRow = SheetFooter,
    gridLine = GridLineLight,
    headerBackground = LedgerGreen,
    onHeader = Color.White,
    singleRateContainer = AmberContainer,
    onSingleRateContainer = OnAmberContainer,
    bothRateContainer = LedgerGreenContainer,
    onBothRateContainer = OnLedgerGreenContainer,
)

private val DarkExtendedColors = LedgerExtendedColors(
    sheetBackground = CharcoalSheet,
    zebraRow = CharcoalZebra,
    footerRow = CharcoalFooter,
    gridLine = GridLineDark,
    headerBackground = LedgerGreenDark,
    onHeader = Color.White,
    singleRateContainer = AmberDarkContainer,
    onSingleRateContainer = AmberLight,
    bothRateContainer = Color(0xFF133A26),
    onBothRateContainer = LedgerGreenLight,
)

val LocalLedgerColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = LedgerGreen,
    onPrimary = Color.White,
    primaryContainer = LedgerGreenContainer,
    onPrimaryContainer = OnLedgerGreenContainer,
    secondary = SlateInk,
    onSecondary = Color.White,
    secondaryContainer = SlateInkContainer,
    onSecondaryContainer = OnSlateInkContainer,
    tertiary = AmberBadge,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    error = DeleteCrimson,
    onError = Color.White,
    errorContainer = DeleteCrimsonContainer,
    onErrorContainer = OnDeleteCrimsonContainer,
    background = PaperBackground,
    onBackground = TextPrimaryLight,
    surface = SheetWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFE7EDE9),
    onSurfaceVariant = TextSecondaryLight,
    outline = GridLineLight,
    outlineVariant = Color(0xFFD6DFD9),
)

private val DarkColorScheme = darkColorScheme(
    primary = LedgerGreenLight,
    onPrimary = Color(0xFF042D18),
    primaryContainer = Color(0xFF124229),
    onPrimaryContainer = Color(0xFFBDF7D4),
    secondary = SlateInkLight,
    onSecondary = Color(0xFF0B2542),
    secondaryContainer = Color(0xFF1A385C),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = AmberLight,
    onTertiary = Color(0xFF3E1C03),
    tertiaryContainer = AmberDarkContainer,
    onTertiaryContainer = Color(0xFFFDE68A),
    error = DeleteCrimsonDark,
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFECACA),
    background = CharcoalBackground,
    onBackground = TextPrimaryDark,
    surface = CharcoalSheet,
    onSurface = TextPrimaryDark,
    surfaceVariant = Color(0xFF212C26),
    onSurfaceVariant = TextSecondaryDark,
    outline = GridLineDark,
    outlineVariant = Color(0xFF25322A),
)

private val LedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun LoadWageTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalLedgerColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LedgerTypography,
            shapes = LedgerShapes,
            content = content,
        )
    }
}

object LedgerTheme {
    val colors: LedgerExtendedColors
        @Composable get() = LocalLedgerColors.current
}
