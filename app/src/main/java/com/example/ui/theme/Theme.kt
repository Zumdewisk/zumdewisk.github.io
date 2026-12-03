package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class ZevraColors(
    val isDark: Boolean,
    val brandPrimary: Color,
    val onBrandPrimary: Color,
    val brandDark: Color,
    val accentText: Color,
    val background: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val surfaceElevated: Color,
    val surfaceTint: Color,
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    val water: Color,
    val fiber: Color,
    val aiAccent: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val warningAccent: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val subtleOutline: Color
)

@Immutable
data class ZevraSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val screenHorizontal: Dp = 16.dp,
    val sectionGap: Dp = 16.dp,
    val cardPadding: Dp = 16.dp,
    val cardPaddingLarge: Dp = 20.dp
)

@Immutable
data class ZevraRadii(
    val pill: Dp = 12.dp,
    val button: Dp = 16.dp,
    val card: Dp = 16.dp,
    val cardHero: Dp = 20.dp,
    val sheet: Dp = 20.dp
)

private val LightZevraColors = ZevraColors(
    isDark = false,
    brandPrimary = EmeraldPrimary,
    onBrandPrimary = OnEmeraldPrimary,
    brandDark = EmeraldDark,
    accentText = EmeraldDark,
    background = BackgroundLight,
    surface = SurfaceLight,
    surfaceSubtle = SurfaceLightElevated,
    surfaceElevated = SurfaceLight,
    surfaceTint = SurfaceLightTinted,
    protein = MacroProtein,
    carbs = MacroCarbs,
    fat = MacroFat,
    water = MacroWater,
    fiber = MacroFiber,
    aiAccent = Color(0xFF7C3AED),
    warningContainer = WarningContainerLight,
    onWarningContainer = OnWarningContainerLight,
    warningAccent = WarningAccentLight,
    successContainer = SuccessContainerLight,
    onSuccessContainer = OnSuccessContainerLight,
    subtleOutline = BorderLight
)

private val DarkZevraColors = ZevraColors(
    isDark = true,
    brandPrimary = EmeraldPrimary,
    onBrandPrimary = OnEmeraldPrimary,
    brandDark = EmeraldDark,
    accentText = EmeraldPrimary,
    background = BackgroundDark,
    surface = SurfaceDark,
    surfaceSubtle = SurfaceDarkElevated,
    surfaceElevated = SurfaceDarkHigh,
    surfaceTint = SurfaceDarkTinted,
    protein = MacroProtein,
    carbs = MacroCarbs,
    fat = MacroFat,
    water = MacroWater,
    fiber = MacroFiber,
    aiAccent = Color(0xFFA78BFA),
    warningContainer = WarningContainerDark,
    onWarningContainer = OnWarningContainerDark,
    warningAccent = WarningAccentDark,
    successContainer = SuccessContainerDark,
    onSuccessContainer = OnSuccessContainerDark,
    subtleOutline = BorderDark
)

val LocalZevraColors = staticCompositionLocalOf { LightZevraColors }
val LocalZevraSpacing = staticCompositionLocalOf { ZevraSpacing() }
val LocalZevraRadii = staticCompositionLocalOf { ZevraRadii() }

object ZevraTheme {
    val colors: ZevraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalZevraColors.current

    val spacing: ZevraSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalZevraSpacing.current

    val radii: ZevraRadii
        @Composable
        @ReadOnlyComposable
        get() = LocalZevraRadii.current
}

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = MintAccent,
    onSecondary = OnEmeraldPrimary,
    secondaryContainer = SurfaceDarkElevated,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = MacroCarbs,
    onTertiary = OnEmeraldPrimary,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceDarkElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = BackgroundDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceDarkElevated,
    surfaceContainerHighest = SurfaceDarkHigh,
    error = ErrorDark,
    onError = Color(0xFF280509),
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    outline = BorderDark,
    outlineVariant = BorderDark.copy(alpha = 0.55f)
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F5E7),
    onPrimaryContainer = EmeraldDeep,
    secondary = EmeraldPrimary,
    onSecondary = OnEmeraldPrimary,
    secondaryContainer = SurfaceLightElevated,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = MacroCarbs,
    onTertiary = OnEmeraldPrimary,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceLightElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = SurfaceLight,
    surfaceContainer = SurfaceLightElevated,
    surfaceContainerHigh = SurfaceLightElevated,
    surfaceContainerHighest = BorderLight,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    outline = BorderLight,
    outlineVariant = BorderLight.copy(alpha = 0.7f)
)

val NaringShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun NaringAiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val zevraColors = if (darkTheme) DarkZevraColors else LightZevraColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalZevraColors provides zevraColors,
        LocalZevraSpacing provides ZevraSpacing(),
        LocalZevraRadii provides ZevraRadii()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = NaringShapes,
            content = content
        )
    }
}
