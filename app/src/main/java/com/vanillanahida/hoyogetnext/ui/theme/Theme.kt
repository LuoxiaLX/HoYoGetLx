package com.vanillanahida.hoyogetnext.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/** 原版 16 个命名强调色（dp2.java:861）。 */
enum class AccentColor(val label: String, val argb: Long) {
    Purple("经典紫", 0xFF6650A4),
    MiyousheBlue("米游社蓝", 0xFF51A7E0),
    Lemon("柠檬黄", 0xFFFCB333),
    Grass("草绿", 0xFF63BA47),
    Forest("森绿", 0xFF228B22),
    Olive("橄榄绿", 0xFF7F8000),
    Teal("青绿", 0xFF15B29F),
    Azure("蔚蓝", 0xFF1289F9),
    Indigo("靛青", 0xFF6064EA),
    HoneyOrange("蜜橙", 0xFFF7811D),
    Coral("珊瑚橙", 0xFFFF7F50),
    Chocolate("巧克力", 0xFFD3691F),
    Pink("粉红", 0xFFF7509E),
    Chestnut("赤褐", 0xFFA42B2A),
    Vermilion("朱红", 0xFFE1383F),
    Graphite("石墨灰", 0xFF989898),
    KleinBlue("克莱因蓝", 0xFF002FA7);

    val color: Color get() = Color(argb)

    companion object {
        fun of(argb: Long): AccentColor {
            entries.firstOrNull { it.argb == argb }?.let { return it }
            // 旧版「宝蓝」已由「蔚蓝」取代，保留旧值的兼容映射。
            if (argb == 0xFF057AFEL) return Azure
            return KleinBlue
        }
    }
}

/** 主题模式：0 极夜 / 1 白昼 / 2 跟随系统 / 3 跟随背景图片。 */
enum class ThemeMode(val label: String) {
    Night("极夜"), Day("白昼"), System("跟随系统"), Background("跟随背景图片");

    companion object {
        fun of(v: Int): ThemeMode = entries.getOrElse(v) { System }
    }
}

enum class InterfaceStyle(val value: Int, val label: String) {
    Miuix(0, "Miuix"), Material3(1, "Material Design 3");

    companion object {
        fun of(value: Int): InterfaceStyle = entries.firstOrNull { it.value == value } ?: Miuix
    }
}

val LocalInterfaceStyle = staticCompositionLocalOf { InterfaceStyle.Miuix }

val LocalAccent = staticCompositionLocalOf { AccentColor.KleinBlue }
val LocalCardAlpha = staticCompositionLocalOf { 0.2f }

private fun Color.forDarkSurface(): Color = if (luminance() < 0.35f) {
    Color(
        red = (red + (1f - red) * 0.42f).coerceIn(0f, 1f),
        green = (green + (1f - green) * 0.42f).coerceIn(0f, 1f),
        blue = (blue + (1f - blue) * 0.42f).coerceIn(0f, 1f),
        alpha = alpha,
    )
} else this

@Composable
fun HoYoGetTheme(
    mode: ThemeMode,
    interfaceStyle: InterfaceStyle = InterfaceStyle.Miuix,
    accent: AccentColor,
    cardAlpha: Float,
    darkOverride: Boolean? = null,
    accentOverride: Color? = null,
    backgroundImage: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = darkOverride ?: when (mode) {
        ThemeMode.Night -> true
        ThemeMode.Day -> false
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Background -> isSystemInDarkTheme()
    }
    val base = accentOverride ?: accent.color
    val card = cardAlpha.coerceIn(0.05f, 1f)

    // 安全版使用纯白 + 中性灰，不使用 Material / miuix 默认的紫色调表面色。
    val primary = if (dark) base.forDarkSurface() else base
    val onPrimary = if (primary.luminance() > 0.179f) Color.Black else Color.White
    val primaryContainer = androidx.compose.ui.graphics.lerp(
        if (dark) Color.Black else Color.White, primary, 0.25f,
    )
    val onPrimaryContainer = if (dark) Color.White else Color.Black
    val neutralBackground = if (dark) Color(0xFF121212) else Color.White
    val neutralSurface = if (dark) Color(0xFF121212) else Color.White
    val neutralContainer = if (dark) Color(0xFF1C1C1C) else Color.White
    val neutralSurfaceVariant = if (dark) Color(0xFF1E1E1E) else Color(0xFFF5F5F5)
    val neutralSurfaceHigh = if (dark) Color(0xFF242424) else Color(0xFFF5F5F5)
    val neutralSurfaceHighest = if (dark) Color(0xFF2E2E2E) else Color(0xFFEDEDED)
    val neutralText = if (dark) Color(0xFFF2F2F2) else Color(0xFF1A1A1A)
    val neutralTextSecondary = if (dark) Color(0xFFBDBDBD) else Color(0xFF5F5F5F)
    val neutralOutline = if (dark) Color(0xFF3A3A3A) else Color(0xFFDADADA)
    val neutralDivider = if (dark) Color(0xFF333333) else Color(0xFFE8E8E8)
    val neutralSecondary = if (dark) Color(0xFFC4C4C4) else Color(0xFF5F6368)
    val onNeutralSecondary = if (dark) Color(0xFF1A1A1A) else Color.White
    val neutralContainerAlt = if (dark) Color(0xFF2A2A2A) else Color(0xFFF0F0F0)
    val neutralContainerAltVariant = if (dark) Color(0xFF333333) else Color(0xFFE6E6E6)
    val inverseSurface = if (dark) Color(0xFFE8E8E8) else Color(0xFF303030)
    val inverseOnSurface = if (dark) Color(0xFF1A1A1A) else Color.White
    val inversePrimary = if (dark) base else primary
    val error = if (dark) Color(0xFFF2B8B5) else Color(0xFFB3261E)
    val onError = if (dark) Color(0xFF601410) else Color.White
    val errorContainer = if (dark) Color(0xFF8C1D18) else Color(0xFFF9DEDC)
    val onErrorContainer = if (dark) Color(0xFFF9DEDC) else Color(0xFF410E0B)

    val colors: Colors = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryVariant = primary,
        onPrimaryVariant = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = neutralSecondary,
        onSecondary = onNeutralSecondary,
        secondaryVariant = neutralContainerAltVariant,
        onSecondaryVariant = neutralTextSecondary,
        secondaryContainer = neutralContainerAlt,
        onSecondaryContainer = neutralText,
        secondaryContainerVariant = neutralContainerAltVariant,
        onSecondaryContainerVariant = neutralTextSecondary,
        tertiaryContainer = neutralContainerAlt,
        onTertiaryContainer = neutralText,
        tertiaryContainerVariant = neutralContainerAltVariant,
        background = neutralBackground,
        onBackground = neutralText,
        onBackgroundVariant = neutralTextSecondary,
        surface = neutralSurface,
        onSurface = neutralText,
        surfaceVariant = neutralSurfaceVariant,
        onSurfaceSecondary = neutralTextSecondary,
        onSurfaceVariantSummary = neutralTextSecondary,
        onSurfaceVariantActions = if (dark) Color(0xFFD0D0D0) else Color(0xFF3D3D3D),
        surfaceContainer = neutralContainer,
        onSurfaceContainer = neutralText,
        onSurfaceContainerVariant = neutralTextSecondary,
        surfaceContainerHigh = neutralSurfaceHigh,
        onSurfaceContainerHigh = neutralText,
        surfaceContainerHighest = neutralSurfaceHighest,
        onSurfaceContainerHighest = neutralText,
        outline = neutralOutline,
        dividerLine = neutralDivider,
        disabledPrimary = primary.copy(alpha = 0.38f),
        disabledOnPrimary = onPrimary.copy(alpha = 0.38f),
        disabledPrimaryButton = primary.copy(alpha = 0.38f),
        disabledOnPrimaryButton = onPrimary.copy(alpha = 0.38f),
        disabledPrimarySlider = primary.copy(alpha = 0.38f),
        disabledSecondary = neutralSecondary.copy(alpha = 0.38f),
        disabledOnSecondary = onNeutralSecondary.copy(alpha = 0.38f),
        disabledSecondaryVariant = neutralContainerAltVariant.copy(alpha = 0.38f),
        disabledOnSecondaryVariant = neutralTextSecondary.copy(alpha = 0.38f),
        disabledOnSurface = neutralText.copy(alpha = 0.38f),
        sliderKeyPoint = primary,
        sliderKeyPointForeground = onPrimary,
        windowDimming = Color(0x66000000),
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
    )

    val materialColors = (if (dark) androidx.compose.material3.darkColorScheme()
        else androidx.compose.material3.lightColorScheme()).copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = neutralSecondary,
        onSecondary = onNeutralSecondary,
        secondaryContainer = neutralContainerAlt,
        onSecondaryContainer = neutralText,
        tertiary = neutralSecondary,
        onTertiary = onNeutralSecondary,
        tertiaryContainer = neutralContainerAlt,
        onTertiaryContainer = neutralText,
        background = neutralBackground,
        onBackground = neutralText,
        surface = neutralSurface,
        onSurface = neutralText,
        surfaceVariant = neutralSurfaceVariant,
        onSurfaceVariant = neutralTextSecondary,
        surfaceTint = Color.Transparent,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        inversePrimary = inversePrimary,
        outline = neutralOutline,
        outlineVariant = neutralDivider,
        surfaceBright = neutralSurface,
        surfaceDim = neutralBackground,
        surfaceContainerLowest = neutralSurface,
        surfaceContainerLow = neutralContainer,
        surfaceContainer = neutralContainer,
        surfaceContainerHigh = neutralSurfaceHigh,
        surfaceContainerHighest = neutralSurfaceHighest,
        scrim = Color.Black,
        primaryFixed = primaryContainer,
        primaryFixedDim = primaryContainer,
        onPrimaryFixed = onPrimaryContainer,
        onPrimaryFixedVariant = onPrimaryContainer,
        secondaryFixed = neutralContainerAlt,
        secondaryFixedDim = neutralContainerAltVariant,
        onSecondaryFixed = neutralText,
        onSecondaryFixedVariant = neutralTextSecondary,
        tertiaryFixed = neutralContainerAlt,
        tertiaryFixedDim = neutralContainerAltVariant,
        onTertiaryFixed = neutralText,
        onTertiaryFixedVariant = neutralTextSecondary,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
    )
    // Existing custom layouts also read Miuix semantic colors.
    val compatibleColors = if (interfaceStyle == InterfaceStyle.Material3) colors.copy(
        primary = materialColors.primary,
        onPrimary = materialColors.onPrimary,
        background = materialColors.background,
        onBackground = materialColors.onBackground,
        surface = materialColors.surface,
        onSurface = materialColors.onSurface,
        surfaceContainer = materialColors.surfaceContainer,
        surfaceContainerHigh = materialColors.surfaceContainerHigh,
        surfaceContainerHighest = materialColors.surfaceContainerHighest,
        onSurfaceVariantSummary = materialColors.onSurfaceVariant,
        error = materialColors.error,
    ) else colors
    CompositionLocalProvider(
        LocalAccent provides accent,
        LocalCardAlpha provides card,
        LocalInterfaceStyle provides interfaceStyle,
    ) {
        androidx.compose.material3.MaterialTheme(colorScheme = materialColors) {
            MiuixTheme(colors = compatibleColors, content = content)
        }
    }
}
