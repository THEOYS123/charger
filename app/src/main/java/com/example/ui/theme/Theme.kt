package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.AppThemeMode

@Immutable
data class AxThemeTokens(
    val mode: AppThemeMode,
    val isDark: Boolean,
    val isDualTone: Boolean,
    val headerBackground: Color,
    val headerContent: Color,
    val headerSubcontent: Color,
    val navBarBackground: Color,
    val navBarContent: Color,
    val navBarSelected: Color,
    val heroCardBackground: Color,
    val heroCardContent: Color,
    val heroCardSubcontent: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val accent: Color,
    val accentMuted: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color
)

val LocalAxThemeTokens = staticCompositionLocalOf {
    AxThemeTokens(
        mode = AppThemeMode.WHITE,
        isDark = false,
        isDualTone = false,
        headerBackground = WhiteSurface,
        headerContent = WhiteTextPrimary,
        headerSubcontent = WhiteTextSecondary,
        navBarBackground = WhiteSurface,
        navBarContent = WhiteTextSecondary,
        navBarSelected = TealDeep,
        heroCardBackground = WhiteSurface,
        heroCardContent = WhiteTextPrimary,
        heroCardSubcontent = WhiteTextSecondary,
        cardBackground = WhiteSurface,
        cardBorder = WhiteBorder,
        accent = TealDeep,
        accentMuted = TealSoft,
        positive = ChargeGreen,
        warning = DischargeAmber,
        danger = TempWarningRed
    )
}

val AxShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AxChargeTheme(
    themeMode: AppThemeMode,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val animDuration = if (animationsEnabled) 260 else 0

    val targetTokens = when (themeMode) {
        AppThemeMode.WHITE -> AxThemeTokens(
            mode = themeMode,
            isDark = false,
            isDualTone = false,
            headerBackground = WhiteSurface,
            headerContent = WhiteTextPrimary,
            headerSubcontent = WhiteTextSecondary,
            navBarBackground = WhiteSurface,
            navBarContent = WhiteTextSecondary,
            navBarSelected = TealDeep,
            heroCardBackground = WhiteSurface,
            heroCardContent = WhiteTextPrimary,
            heroCardSubcontent = WhiteTextSecondary,
            cardBackground = WhiteSurface,
            cardBorder = WhiteBorder,
            accent = TealDeep,
            accentMuted = TealSoft,
            positive = ChargeGreen,
            warning = DischargeAmber,
            danger = TempWarningRed
        )
        AppThemeMode.BLACK -> AxThemeTokens(
            mode = themeMode,
            isDark = true,
            isDualTone = false,
            headerBackground = BlackBg,
            headerContent = BlackTextPrimary,
            headerSubcontent = BlackTextSecondary,
            navBarBackground = BlackSurface,
            navBarContent = BlackTextSecondary,
            navBarSelected = CyanElectric,
            heroCardBackground = BlackSurface,
            heroCardContent = BlackTextPrimary,
            heroCardSubcontent = BlackTextSecondary,
            cardBackground = BlackSurface,
            cardBorder = BlackBorder,
            accent = CyanElectric,
            accentMuted = TealDarkContainer,
            positive = ChargeGreenDark,
            warning = DischargeAmber,
            danger = TempWarningRed
        )
        AppThemeMode.BLACK_AND_WHITE -> AxThemeTokens(
            mode = themeMode,
            isDark = false,
            isDualTone = true,
            headerBackground = BwDarkZoneBg,
            headerContent = BwDarkZoneText,
            headerSubcontent = BwDarkZoneSubtext,
            navBarBackground = BwDarkZoneBg,
            navBarContent = BwDarkZoneSubtext,
            navBarSelected = CyanElectric,
            heroCardBackground = BwDarkZoneCard,
            heroCardContent = BwDarkZoneText,
            heroCardSubcontent = BwDarkZoneSubtext,
            cardBackground = BwLightZoneCard,
            cardBorder = BwBorder,
            accent = TealDeep,
            accentMuted = TealSoft,
            positive = ChargeGreen,
            warning = DischargeAmber,
            danger = TempWarningRed
        )
    }

    @Composable
    fun animColor(c: Color) = animateColorAsState(
        targetValue = c,
        animationSpec = tween(durationMillis = animDuration),
        label = "themeColor"
    ).value

    val animatedTokens = AxThemeTokens(
        mode = targetTokens.mode,
        isDark = targetTokens.isDark,
        isDualTone = targetTokens.isDualTone,
        headerBackground = animColor(targetTokens.headerBackground),
        headerContent = animColor(targetTokens.headerContent),
        headerSubcontent = animColor(targetTokens.headerSubcontent),
        navBarBackground = animColor(targetTokens.navBarBackground),
        navBarContent = animColor(targetTokens.navBarContent),
        navBarSelected = animColor(targetTokens.navBarSelected),
        heroCardBackground = animColor(targetTokens.heroCardBackground),
        heroCardContent = animColor(targetTokens.heroCardContent),
        heroCardSubcontent = animColor(targetTokens.heroCardSubcontent),
        cardBackground = animColor(targetTokens.cardBackground),
        cardBorder = animColor(targetTokens.cardBorder),
        accent = animColor(targetTokens.accent),
        accentMuted = animColor(targetTokens.accentMuted),
        positive = targetTokens.positive,
        warning = targetTokens.warning,
        danger = targetTokens.danger
    )

    val colorScheme = when (themeMode) {
        AppThemeMode.WHITE -> lightColorScheme(
            primary = animColor(TealDeep),
            onPrimary = Color.White,
            primaryContainer = animColor(TealSoft),
            onPrimaryContainer = Color(0xFF00363D),
            secondary = animColor(CyanBright),
            onSecondary = Color.White,
            background = animColor(WhiteBg),
            onBackground = animColor(WhiteTextPrimary),
            surface = animColor(WhiteSurface),
            onSurface = animColor(WhiteTextPrimary),
            surfaceVariant = animColor(WhiteSurfaceVariant),
            onSurfaceVariant = animColor(WhiteTextSecondary),
            outline = animColor(WhiteBorder),
            error = TempWarningRed
        )
        AppThemeMode.BLACK -> darkColorScheme(
            primary = animColor(CyanElectric),
            onPrimary = Color(0xFF002026),
            primaryContainer = animColor(TealDarkContainer),
            onPrimaryContainer = CyanElectric,
            secondary = animColor(CyanBright),
            onSecondary = Color(0xFF001F24),
            background = animColor(BlackBg),
            onBackground = animColor(BlackTextPrimary),
            surface = animColor(BlackSurface),
            onSurface = animColor(BlackTextPrimary),
            surfaceVariant = animColor(BlackSurfaceVariant),
            onSurfaceVariant = animColor(BlackTextSecondary),
            outline = animColor(BlackBorder),
            error = TempWarningRed
        )
        AppThemeMode.BLACK_AND_WHITE -> lightColorScheme(
            primary = animColor(TealDeep),
            onPrimary = Color.White,
            primaryContainer = animColor(TealSoft),
            onPrimaryContainer = BwLightZoneText,
            secondary = animColor(CyanBright),
            onSecondary = Color.White,
            background = animColor(BwLightZoneBg),
            onBackground = animColor(BwLightZoneText),
            surface = animColor(BwLightZoneCard),
            onSurface = animColor(BwLightZoneText),
            surfaceVariant = animColor(Color(0xFFE8EDF3)),
            onSurfaceVariant = animColor(BwLightZoneSubtext),
            outline = animColor(BwBorder),
            error = TempWarningRed
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val useDarkStatusBarIcons = themeMode == AppThemeMode.WHITE
            val useDarkNavBarIcons = themeMode == AppThemeMode.WHITE
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = useDarkStatusBarIcons
                isAppearanceLightNavigationBars = useDarkNavBarIcons
            }
        }
    }

    CompositionLocalProvider(LocalAxThemeTokens provides animatedTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AxTypography,
            shapes = AxShapes,
            content = content
        )
    }
}
