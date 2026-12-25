package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class ThemePreset(
    val displayName: String,
    val subtitle: String,
    val swatch: Color
) {
    TEAL("Ocean Teal", "Vibrant & calming aqua", Color(0xFF0E8A8F)),
    CORAL("Warm Coral", "Energetic peach & slate", Color(0xFFDF684C)),
    LAVENDER("Calm Lavender", "Serene iris & indigo", Color(0xFF6A5CC4)),
    SAGE("Fresh Sage", "Restful botanical green", Color(0xFF3E7D5E))
}

// Ocean Teal (Default — vibrant, calming, welcoming)
private val TealLight = lightColorScheme(
    primary = Color(0xFF0E8A8F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC3F2F0),
    onPrimaryContainer = Color(0xFF044447),
    secondary = Color(0xFF1F6E8C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD2ECF7),
    onSecondaryContainer = Color(0xFF093C52),
    tertiary = Color(0xFFE07A5F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE5DC),
    onTertiaryContainer = Color(0xFF6B2A1A),
    background = Color(0xFFF6FAFA),
    onBackground = Color(0xFF102124),
    surface = Color(0xFFF6FAFA),
    onSurface = Color(0xFF102124),
    surfaceVariant = Color(0xFFDAE9EA),
    onSurfaceVariant = Color(0xFF3F585B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF5F5),
    surfaceContainer = Color(0xFFE6EFF0),
    surfaceContainerHigh = Color(0xFFDCE8E9),
    surfaceContainerHighest = Color(0xFFD1DFE1),
    outline = Color(0xFF6B8588),
    outlineVariant = Color(0xFFB9CED0)
)

private val TealDark = darkColorScheme(
    primary = Color(0xFF66D9DC),
    onPrimary = Color(0xFF003639),
    primaryContainer = Color(0xFF0D5256),
    onPrimaryContainer = Color(0xFFBCF8F9),
    secondary = Color(0xFF83CCE4),
    onSecondary = Color(0xFF003546),
    secondaryContainer = Color(0xFF164D62),
    onSecondaryContainer = Color(0xFFC4EDFA),
    tertiary = Color(0xFFF5A992),
    onTertiary = Color(0xFF4F1A0C),
    tertiaryContainer = Color(0xFF6E2D1C),
    onTertiaryContainer = Color(0xFFFFDCD2),
    background = Color(0xFF0B181A),
    onBackground = Color(0xFFDEEFF0),
    surface = Color(0xFF0B181A),
    onSurface = Color(0xFFDEEFF0),
    surfaceVariant = Color(0xFF1A3135),
    onSurfaceVariant = Color(0xFFA2BEC2),
    surfaceContainerLowest = Color(0xFF071113),
    surfaceContainerLow = Color(0xFF112225),
    surfaceContainer = Color(0xFF162B2E),
    surfaceContainerHigh = Color(0xFF1D3539),
    surfaceContainerHighest = Color(0xFF254045),
    outline = Color(0xFF6A8A8F),
    outlineVariant = Color(0xFF2C484C)
)

// Warm Coral
private val CoralLight = lightColorScheme(
    primary = Color(0xFFDF684C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE1D8),
    onPrimaryContainer = Color(0xFF5D2111),
    secondary = Color(0xFF3E6B89),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5E9F7),
    onSecondaryContainer = Color(0xFF10354E),
    tertiary = Color(0xFFE09F3E),
    onTertiary = Color(0xFF3E2400),
    tertiaryContainer = Color(0xFFFFECC9),
    onTertiaryContainer = Color(0xFF573600),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF261815),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF261815),
    surfaceVariant = Color(0xFFF4E1DB),
    onSurfaceVariant = Color(0xFF634840),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF0EC),
    surfaceContainer = Color(0xFFF7E7E1),
    surfaceContainerHigh = Color(0xFFF1DDD6),
    surfaceContainerHighest = Color(0xFFEAD3CB),
    outline = Color(0xFF8F6E65),
    outlineVariant = Color(0xFFDFC4BC)
)

private val CoralDark = darkColorScheme(
    primary = Color(0xFFFFB4A0),
    onPrimary = Color(0xFF561F0E),
    primaryContainer = Color(0xFF7B331F),
    onPrimaryContainer = Color(0xFFFFDBD1),
    secondary = Color(0xFF9AC9EA),
    onSecondary = Color(0xFF0A324B),
    secondaryContainer = Color(0xFF1F4C69),
    onSecondaryContainer = Color(0xFFD1E9FA),
    tertiary = Color(0xFFF7CA7B),
    onTertiary = Color(0xFF422800),
    tertiaryContainer = Color(0xFF613E00),
    onTertiaryContainer = Color(0xFFFFE5B4),
    background = Color(0xFF1B1211),
    onBackground = Color(0xFFF5E1DC),
    surface = Color(0xFF1B1211),
    onSurface = Color(0xFFF5E1DC),
    surfaceVariant = Color(0xFF382623),
    onSurfaceVariant = Color(0xFFCBB2AC),
    surfaceContainerLowest = Color(0xFF120B0A),
    surfaceContainerLow = Color(0xFF241817),
    surfaceContainer = Color(0xFF2C1F1D),
    surfaceContainerHigh = Color(0xFF362725),
    surfaceContainerHighest = Color(0xFF41302E),
    outline = Color(0xFF977972),
    outlineVariant = Color(0xFF4F3834)
)

// Calm Lavender
private val LavenderLight = lightColorScheme(
    primary = Color(0xFF6A5CC4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6E1FF),
    onPrimaryContainer = Color(0xFF261A6D),
    secondary = Color(0xFF3D7A80),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFF0F3),
    onSecondaryContainer = Color(0xFF083E43),
    tertiary = Color(0xFFAD4E7E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCEB),
    onTertiaryContainer = Color(0xFF521335),
    background = Color(0xFFF8F7FD),
    onBackground = Color(0xFF1B182A),
    surface = Color(0xFFF8F7FD),
    onSurface = Color(0xFF1B182A),
    surfaceVariant = Color(0xFFE5E1F2),
    onSurfaceVariant = Color(0xFF4E4962),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F0FA),
    surfaceContainer = Color(0xFFECE9F6),
    surfaceContainerHigh = Color(0xFFE5E1F0),
    surfaceContainerHighest = Color(0xFFDDD8EA),
    outline = Color(0xFF7B7591),
    outlineVariant = Color(0xFFC9C3DC)
)

private val LavenderDark = darkColorScheme(
    primary = Color(0xFFC7BEFF),
    onPrimary = Color(0xFF2E2278),
    primaryContainer = Color(0xFF483B98),
    onPrimaryContainer = Color(0xFFE5E0FF),
    secondary = Color(0xFF83D4DB),
    onSecondary = Color(0xFF00373C),
    secondaryContainer = Color(0xFF174E54),
    onSecondaryContainer = Color(0xFFC3F1F5),
    tertiary = Color(0xFFF5A9CE),
    onTertiary = Color(0xFF531336),
    tertiaryContainer = Color(0xFF722950),
    onTertiaryContainer = Color(0xFFFFD8EA),
    background = Color(0xFF12101C),
    onBackground = Color(0xFFE7E2F4),
    surface = Color(0xFF12101C),
    onSurface = Color(0xFFE7E2F4),
    surfaceVariant = Color(0xFF28243A),
    onSurfaceVariant = Color(0xFFBDB7D1),
    surfaceContainerLowest = Color(0xFF0C0A14),
    surfaceContainerLow = Color(0xFF191626),
    surfaceContainer = Color(0xFF211D30),
    surfaceContainerHigh = Color(0xFF2A263C),
    surfaceContainerHighest = Color(0xFF342F48),
    outline = Color(0xFF86809C),
    outlineVariant = Color(0xFF3E3852)
)

// Fresh Sage
private val SageLight = lightColorScheme(
    primary = Color(0xFF3E7D5E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCAF0DB),
    onPrimaryContainer = Color(0xFF0B3D25),
    secondary = Color(0xFF3A6F7D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0EDF4),
    onSecondaryContainer = Color(0xFF0C3C48),
    tertiary = Color(0xFFD97D54),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE4D7),
    onTertiaryContainer = Color(0xFF5E260E),
    background = Color(0xFFF5FAF6),
    onBackground = Color(0xFF132219),
    surface = Color(0xFFF5FAF6),
    onSurface = Color(0xFF132219),
    surfaceVariant = Color(0xFFDCEAE0),
    onSurfaceVariant = Color(0xFF42594B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFECF4EE),
    surfaceContainer = Color(0xFFE4EEE7),
    surfaceContainerHigh = Color(0xFFDBE7DE),
    surfaceContainerHighest = Color(0xFFD0DFD4),
    outline = Color(0xFF6E8677),
    outlineVariant = Color(0xFFBDD0C3)
)

private val SageDark = darkColorScheme(
    primary = Color(0xFF93D8B4),
    onPrimary = Color(0xFF063B22),
    primaryContainer = Color(0xFF1D5A3D),
    onPrimaryContainer = Color(0xFFC5F2D9),
    secondary = Color(0xFF8FD0DF),
    onSecondary = Color(0xFF063641),
    secondaryContainer = Color(0xFF194E5A),
    onSecondaryContainer = Color(0xFFC8EDF6),
    tertiary = Color(0xFFF5B293),
    onTertiary = Color(0xFF4F1D08),
    tertiaryContainer = Color(0xFF6F3116),
    onTertiaryContainer = Color(0xFFFFDCD0),
    background = Color(0xFF0D1711),
    onBackground = Color(0xFFDCEBE1),
    surface = Color(0xFF0D1711),
    onSurface = Color(0xFFDCEBE1),
    surfaceVariant = Color(0xFF203227),
    onSurfaceVariant = Color(0xFFA7C1B1),
    surfaceContainerLowest = Color(0xFF08100B),
    surfaceContainerLow = Color(0xFF132018),
    surfaceContainer = Color(0xFF19281F),
    surfaceContainerHigh = Color(0xFF213228),
    surfaceContainerHighest = Color(0xFF2A3D32),
    outline = Color(0xFF6F8A79),
    outlineVariant = Color(0xFF32473A)
)

fun colorSchemeFor(preset: ThemePreset, darkTheme: Boolean): ColorScheme = when (preset) {
    ThemePreset.TEAL -> if (darkTheme) TealDark else TealLight
    ThemePreset.CORAL -> if (darkTheme) CoralDark else CoralLight
    ThemePreset.LAVENDER -> if (darkTheme) LavenderDark else LavenderLight
    ThemePreset.SAGE -> if (darkTheme) SageDark else SageLight
}

val AvatarPalette = listOf(
    Color(0xFF0E8A8F),
    Color(0xFFDF684C),
    Color(0xFF6A5CC4),
    Color(0xFF3E7D5E),
    Color(0xFFE09F3E),
    Color(0xFF1F6E8C),
    Color(0xFFAD4E7E),
    Color(0xFF3D7A80)
)
