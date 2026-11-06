package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

object ThemeState {
    var currentMode by mutableStateOf(ThemeMode.DARK)
}

val LocalThemeMode = compositionLocalOf { ThemeMode.SYSTEM }

/**
 * Mobile Banking Design System semantic and structural colors.
 * Accessible in Compose via AppTheme.colors or MaterialTheme.appColors.
 */
@Immutable
data class AppColors(
    val isDark: Boolean,
    // Brand
    val primary: Color,
    val onPrimary: Color,
    val primary900: Color,
    val primary700: Color,
    val primary600: Color,
    val primary500: Color,
    val primary100: Color,
    val primary50: Color,
    // Neutrals
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    // Semantics (Financial & Status)
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningText: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    // Header gradient
    val headerGradient: Brush,
    // Chart
    val chartPalette: List<Color>
) {
    fun getCategoryChartColor(index: Int): Color {
        val baseCount = chartPalette.size
        val baseColor = chartPalette[index % baseCount]
        val cycle = index / baseCount
        if (cycle == 0) return baseColor
        val alphaModifier = (1.0f - (cycle * 0.20f)).coerceIn(0.40f, 0.95f)
        return baseColor.copy(alpha = alphaModifier)
    }
}

val LightAppColors = AppColors(
    isDark = false,
    primary = Primary600,
    onPrimary = Color.White,
    primary900 = Primary900,
    primary700 = Primary700,
    primary600 = Primary600,
    primary500 = Primary500,
    primary100 = Primary100,
    primary50 = Primary50,
    background = NeutralLightBackground,
    surface = NeutralLightSurface,
    surfaceVariant = NeutralLightSurfaceVariant,
    outline = NeutralLightOutline,
    textPrimary = NeutralLightTextPrimary,
    textSecondary = NeutralLightTextSecondary,
    textTertiary = NeutralLightTextTertiary,
    income = IncomeLight,
    incomeContainer = IncomeLight.copy(alpha = 0.12f),
    expense = ExpenseLight,
    expenseContainer = ExpenseLight.copy(alpha = 0.12f),
    warning = WarningFill,
    warningText = WarningTextLight,
    warningContainer = WarningFill.copy(alpha = 0.12f),
    info = InfoBlueLight,
    infoContainer = InfoBlueLight.copy(alpha = 0.12f),
    headerGradient = HeaderGradientLight,
    chartPalette = BankingChartPalette
)

val DarkAppColors = AppColors(
    isDark = true,
    primary = PrimaryDark,
    onPrimary = NeutralDarkBackground, // High contrast on bright blue
    primary900 = Primary900,
    primary700 = Primary700,
    primary600 = Primary600,
    primary500 = Primary500,
    primary100 = Primary100,
    primary50 = Primary50,
    background = NeutralDarkBackground,
    surface = NeutralDarkSurface,
    surfaceVariant = NeutralDarkSurfaceVariant,
    outline = NeutralDarkOutline,
    textPrimary = NeutralDarkTextPrimary,
    textSecondary = NeutralDarkTextSecondary,
    textTertiary = NeutralDarkTextTertiary,
    income = IncomeDark,
    incomeContainer = IncomeDark.copy(alpha = 0.12f),
    expense = ExpenseDark,
    expenseContainer = ExpenseDark.copy(alpha = 0.12f),
    warning = WarningFill,
    warningText = WarningTextDark,
    warningContainer = WarningFill.copy(alpha = 0.12f),
    info = InfoBlueDark,
    infoContainer = InfoBlueDark.copy(alpha = 0.12f),
    headerGradient = HeaderGradientDark,
    chartPalette = BankingChartPalette
)

val LocalAppColors = staticCompositionLocalOf<AppColors> {
    LightAppColors
}

/**
 * Global design token accessor for Compose.
 * Example: AppTheme.colors.income, AppTheme.colors.surface
 */
object AppTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

val MaterialTheme.appColors: AppColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAppColors.current

private val LightColorScheme = lightColorScheme(
    primary = Primary600,
    onPrimary = Color.White,
    primaryContainer = Primary100,
    onPrimaryContainer = Primary900,
    secondary = Primary500,
    onSecondary = Color.White,
    secondaryContainer = Primary50,
    onSecondaryContainer = Primary700,
    tertiary = ChartTeal,
    onTertiary = Color.White,
    tertiaryContainer = Primary100,
    onTertiaryContainer = Primary900,
    background = NeutralLightBackground,
    onBackground = NeutralLightTextPrimary,
    surface = NeutralLightSurface,
    onSurface = NeutralLightTextPrimary,
    surfaceVariant = NeutralLightSurfaceVariant,
    onSurfaceVariant = NeutralLightTextSecondary,
    outline = NeutralLightOutline,
    outlineVariant = NeutralLightOutline,
    error = ExpenseLight,
    onError = Color.White,
    errorContainer = ExpenseLight.copy(alpha = 0.12f),
    onErrorContainer = ExpenseLight
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = NeutralDarkBackground,
    primaryContainer = Primary900,
    onPrimaryContainer = Primary100,
    secondary = Primary500,
    onSecondary = NeutralDarkBackground,
    secondaryContainer = Primary700,
    onSecondaryContainer = Primary50,
    tertiary = ChartTeal,
    onTertiary = NeutralDarkBackground,
    tertiaryContainer = Primary900,
    onTertiaryContainer = Primary100,
    background = NeutralDarkBackground,
    onBackground = NeutralDarkTextPrimary,
    surface = NeutralDarkSurface,
    onSurface = NeutralDarkTextPrimary,
    surfaceVariant = NeutralDarkSurfaceVariant,
    onSurfaceVariant = NeutralDarkTextSecondary,
    outline = NeutralDarkOutline,
    outlineVariant = NeutralDarkOutline,
    error = ExpenseDark,
    onError = NeutralDarkBackground,
    errorContainer = ExpenseDark.copy(alpha = 0.12f),
    onErrorContainer = ExpenseDark
)

@Composable
fun KasPintarTheme(
    themeMode: ThemeMode = ThemeState.currentMode,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemInDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val appColors = if (isDark) DarkAppColors else LightAppColors
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !isDark
                insetsController.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalAppColors provides appColors,
        LocalThemeMode provides themeMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GlassTypography,
            content = content
        )
    }
}

/**
 * Validates accessibility contrast of the banking design system tokens.
 */
fun validateBankingContrast(): List<ContrastResult> {
    return listOf(
        // Light Mode
        ColorAccessibility.checkContrast("Light: textPrimary on background", NeutralLightTextPrimary, NeutralLightBackground),
        ColorAccessibility.checkContrast("Light: textPrimary on surface", NeutralLightTextPrimary, NeutralLightSurface),
        ColorAccessibility.checkContrast("Light: textSecondary on surface", NeutralLightTextSecondary, NeutralLightSurface),
        ColorAccessibility.checkContrast("Light: textSecondary on surfaceVariant", NeutralLightTextSecondary, NeutralLightSurfaceVariant),
        ColorAccessibility.checkContrast("Light: onPrimary (White) on Primary600", Color.White, Primary600),
        ColorAccessibility.checkContrast("Light: income on surface", IncomeLight, NeutralLightSurface),
        ColorAccessibility.checkContrast("Light: expense on surface", ExpenseLight, NeutralLightSurface),
        ColorAccessibility.checkContrast("Light: warningText on surface", WarningTextLight, NeutralLightSurface),
        ColorAccessibility.checkContrast("Light: header on Primary700", Color.White, Primary700),

        // Dark Mode
        ColorAccessibility.checkContrast("Dark: textPrimary on background", NeutralDarkTextPrimary, NeutralDarkBackground),
        ColorAccessibility.checkContrast("Dark: textPrimary on surface", NeutralDarkTextPrimary, NeutralDarkSurface),
        ColorAccessibility.checkContrast("Dark: textSecondary on surface", NeutralDarkTextSecondary, NeutralDarkSurface),
        ColorAccessibility.checkContrast("Dark: onPrimary on PrimaryDark", NeutralDarkBackground, PrimaryDark),
        ColorAccessibility.checkContrast("Dark: income on surface", IncomeDark, NeutralDarkSurface),
        ColorAccessibility.checkContrast("Dark: expense on surface", ExpenseDark, NeutralDarkSurface),
        ColorAccessibility.checkContrast("Dark: warningText on surface", WarningTextDark, NeutralDarkSurface),
        ColorAccessibility.checkContrast("Dark: header on Primary900", NeutralDarkTextPrimary, Primary900)
    )
}
