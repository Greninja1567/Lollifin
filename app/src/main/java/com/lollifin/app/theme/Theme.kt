package com.lollifin.app.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lollifin.app.data.preferences.LollifinThemeOption

@Immutable
data class LollifinExtendedColors(
    val brandLabel: String,
    val focusBorderColor: Color,
    val focusGlowColor: Color,
    val cardBackground: Color,
    val bannerOverlayGradientStart: Color,
    val bannerOverlayGradientEnd: Color,
    val cardCornerRadius: Dp = 10.dp,
    val buttonCornerRadius: Dp = 24.dp
)

val LocalLollifinColors = staticCompositionLocalOf {
    LollifinExtendedColors(
        brandLabel = "Netflix",
        focusBorderColor = Color(0xFFE50914),
        focusGlowColor = Color(0x99E50914),
        cardBackground = Color(0xFF181818),
        bannerOverlayGradientStart = Color.Transparent,
        bannerOverlayGradientEnd = Color(0xFF141414),
        cardCornerRadius = 6.dp,
        buttonCornerRadius = 6.dp
    )
}

// 1. TEMA NETFLIX (Rojo icónico #E50914, fondo #141414, esquinas sutiles)
val NetflixColors = darkColorScheme(
    primary = Color(0xFFE50914),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF8B0000),
    onPrimaryContainer = Color(0xFFFFD4D4),
    secondary = Color(0xFFFFFFFF),
    onSecondary = Color.Black,
    background = Color(0xFF141414),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2B2B2B),
    onSurfaceVariant = Color(0xFFAAAAAA)
)

val NetflixExtended = LollifinExtendedColors(
    brandLabel = "NETFLIX",
    focusBorderColor = Color(0xFFE50914),
    focusGlowColor = Color(0xBBE50914),
    cardBackground = Color(0xFF1C1C1C),
    bannerOverlayGradientStart = Color.Transparent,
    bannerOverlayGradientEnd = Color(0xFF141414),
    cardCornerRadius = 6.dp,
    buttonCornerRadius = 6.dp
)

// 2. TEMA PRIME VIDEO (Azul cian #00A8E1, fondo azul oscuro #0E1726, esquinas 8dp)
val PrimeVideoColors = darkColorScheme(
    primary = Color(0xFF00A8E1),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF004B6E),
    onPrimaryContainer = Color(0xFFBFEAFF),
    secondary = Color(0xFFFF9900),
    onSecondary = Color.Black,
    background = Color(0xFF0E1726),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF162338),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF22324C),
    onSurfaceVariant = Color(0xFF94A3B8)
)

val PrimeVideoExtended = LollifinExtendedColors(
    brandLabel = "PRIME VIDEO",
    focusBorderColor = Color(0xFF00A8E1),
    focusGlowColor = Color(0x9900A8E1),
    cardBackground = Color(0xFF18263D),
    bannerOverlayGradientStart = Color.Transparent,
    bannerOverlayGradientEnd = Color(0xFF0E1726),
    cardCornerRadius = 8.dp,
    buttonCornerRadius = 10.dp
)

// 3. TEMA HBO MAX / MAX (Violeta #7928CA & Azul Eléctrico #002BE7, fondo #08020F)
val HboMaxColors = darkColorScheme(
    primary = Color(0xFF7928CA),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF45108A),
    onPrimaryContainer = Color(0xFFE9D5FF),
    secondary = Color(0xFF002BE7),
    onSecondary = Color.White,
    background = Color(0xFF08020F),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF140826),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF22113D),
    onSurfaceVariant = Color(0xFFC084FC)
)

val HboMaxExtended = LollifinExtendedColors(
    brandLabel = "MAX",
    focusBorderColor = Color(0xFF7928CA),
    focusGlowColor = Color(0xBB7928CA),
    cardBackground = Color(0xFF170B2C),
    bannerOverlayGradientStart = Color.Transparent,
    bannerOverlayGradientEnd = Color(0xFF08020F),
    cardCornerRadius = 12.dp,
    buttonCornerRadius = 14.dp
)

// 4. TEMA APPLE TV+ (Minimalista blanco/negro puro, esquinas tvOS de 16dp)
val AppleTvColors = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF2C2C2E),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFE5E5EA),
    onSecondary = Color.Black,
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF8E8E93)
)

val AppleTvExtended = LollifinExtendedColors(
    brandLabel = " tv+",
    focusBorderColor = Color(0xFFFFFFFF),
    focusGlowColor = Color(0x77FFFFFF),
    cardBackground = Color(0xFF1A1A1C),
    bannerOverlayGradientStart = Color.Transparent,
    bannerOverlayGradientEnd = Color(0xFF000000),
    cardCornerRadius = 16.dp,
    buttonCornerRadius = 26.dp
)

// 5. TEMA WHOLPHIN CLÁSICO
val WholphinColors = darkColorScheme(
    primary = Color(0xFF00A4DC),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF004D68),
    onPrimaryContainer = Color(0xFFBCE9FF),
    secondary = Color(0xFFA855F7),
    onSecondary = Color.White,
    background = Color(0xFF0B1320),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131D2D),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8)
)

val WholphinExtended = LollifinExtendedColors(
    brandLabel = "WHOLPHIN",
    focusBorderColor = Color(0xFF00A4DC),
    focusGlowColor = Color(0x8800A4DC),
    cardBackground = Color(0xFF162338),
    bannerOverlayGradientStart = Color.Transparent,
    bannerOverlayGradientEnd = Color(0xFF0B1320),
    cardCornerRadius = 10.dp,
    buttonCornerRadius = 24.dp
)

// 6. TEMA MOONFINE AMOLED
val MoonfineColors = darkColorScheme(
    primary = Color(0xFF10B981),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF8B5CF6),
    onSecondary = Color.White,
    background = Color(0xFF000000),
    onBackground = Color(0xFFEEEEEE),
    surface = Color(0xFF0A0A0A),
    onSurface = Color(0xFFEEEEEE),
    surfaceVariant = Color(0xFF141414),
    onSurfaceVariant = Color(0xFFA1A1AA)
)

val MoonfineExtended = LollifinExtendedColors(
    brandLabel = "MOONFINE",
    focusBorderColor = Color(0xFF10B981),
    focusGlowColor = Color(0x9910B981),
    cardBackground = Color(0xFF0D0D0D),
    bannerOverlayGradientStart = Color.Transparent,
    bannerOverlayGradientEnd = Color(0xFF000000),
    cardCornerRadius = 10.dp,
    buttonCornerRadius = 24.dp
)

// 7. TEMA SUNSET VIBE
val SunsetColors = darkColorScheme(
    primary = Color(0xFFFF5C8D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF70002A),
    onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = Color(0xFF9B51E0),
    onSecondary = Color.White,
    background = Color(0xFF100918),
    onBackground = Color(0xFFFDE8EF),
    surface = Color(0xFF1A1126),
    onSurface = Color(0xFFFDE8EF),
    surfaceVariant = Color(0xFF281C38),
    onSurfaceVariant = Color(0xFFD4B9CE)
)

val SunsetExtended = LollifinExtendedColors(
    brandLabel = "SUNSET",
    focusBorderColor = Color(0xFFFF5C8D),
    focusGlowColor = Color(0x88FF5C8D),
    cardBackground = Color(0xFF221633),
    bannerOverlayGradientStart = Color.Transparent,
    bannerOverlayGradientEnd = Color(0xFF100918),
    cardCornerRadius = 12.dp,
    buttonCornerRadius = 24.dp
)

@Composable
fun LollifinTheme(
    themeOption: LollifinThemeOption = LollifinThemeOption.NETFLIX,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val (colorScheme: ColorScheme, extendedColors: LollifinExtendedColors) = when (themeOption) {
        LollifinThemeOption.NETFLIX -> NetflixColors to NetflixExtended
        LollifinThemeOption.PRIME_VIDEO -> PrimeVideoColors to PrimeVideoExtended
        LollifinThemeOption.HBO_MAX -> HboMaxColors to HboMaxExtended
        LollifinThemeOption.APPLE_TV -> AppleTvColors to AppleTvExtended
        LollifinThemeOption.WHOLPHIN_DARK -> WholphinColors to WholphinExtended
        LollifinThemeOption.MOONFINE_AMOLED -> MoonfineColors to MoonfineExtended
        LollifinThemeOption.MATERIAL_YOU -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dynamic = dynamicDarkColorScheme(context)
                dynamic to LollifinExtendedColors(
                    brandLabel = "MATERIAL YOU",
                    focusBorderColor = dynamic.primary,
                    focusGlowColor = dynamic.primary.copy(alpha = 0.5f),
                    cardBackground = dynamic.surfaceVariant.copy(alpha = 0.6f),
                    bannerOverlayGradientStart = Color.Transparent,
                    bannerOverlayGradientEnd = dynamic.background
                )
            } else {
                NetflixColors to NetflixExtended
            }
        }
        LollifinThemeOption.SUNSET_VIBE -> SunsetColors to SunsetExtended
    }

    CompositionLocalProvider(LocalLollifinColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
