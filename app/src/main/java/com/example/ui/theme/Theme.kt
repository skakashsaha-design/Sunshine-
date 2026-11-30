package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.FontStylePreset
import com.example.domain.model.WeatherCondition

enum class ThemeAppearance(val label: String) {
    SYSTEM("System"),
    LIGHT("Daylight"),
    DARK("Midnight"),
    DYNAMIC_WEATHER("Dynamic Sky"),
    AURORA_MIDNIGHT("Aurora"),
    OCEAN_BREEZE("Ocean"),
    GLASS("Frosted Glass"),
    AMOLED_DARK("AMOLED"),
    MINIMAL("Minimal")
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0F295C),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF061530),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFEFF6FF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF042436),
    secondaryContainer = Color(0xFF0E4A6F),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF291800),
    background = Color(0xFF091324),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF102038),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1A2F4D),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val AmoledColors = DarkColors.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF0B1018),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF141C2B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF263042)
)

private val GlassColors = DarkColors.copy(
    background = Color(0xFF071426),
    surface = Color(0xE610233F),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xCC193357),
    onSurfaceVariant = Color(0xFFD6E2F0),
    outline = Color(0x887DD3FC)
)

private val AuroraMidnightColors = DarkColors.copy(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF032419),
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFF818CF8),
    secondaryContainer = Color(0xFF312E81),
    onSecondaryContainer = Color(0xFFE0E7FF),
    background = Color(0xFF070F1E),
    surface = Color(0xFF0E1B30),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF172844),
    onSurfaceVariant = Color(0xFFCBD5E1)
)

private val OceanBreezeColors = DarkColors.copy(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF38BDF8),
    background = Color(0xFF061A26),
    surface = Color(0xFF0C2636),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF14354A),
    onSurfaceVariant = Color(0xFFCBD5E1)
)

private val MinimalLightColors = LightColors.copy(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF8FAFC),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF334155),
    primary = Color(0xFF0F172A),
    secondary = Color(0xFF0284C7)
)

val SkyPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Generates an adaptive Material 3 ColorScheme tuned to the active weather condition,
 * daylight phase, and ambient temperature (warm golden-amber tones for sunny/hot conditions,
 * cool oceanic-cyan tones for rain/drizzle, deep electric indigo for thunderstorms,
 * frost-slate ice tones for snow/sleet/fog, and calm teal for wind).
 */
fun dynamicWeatherColorScheme(
    condition: WeatherCondition,
    isNight: Boolean,
    temperatureC: Double? = null
): ColorScheme {
    val isHotSunny = (condition == WeatherCondition.CLEAR || condition == WeatherCondition.PARTLY_CLOUDY) &&
        ((temperatureC ?: 24.0) >= 31.0 || (!isNight && condition == WeatherCondition.CLEAR))

    return when (condition) {
        WeatherCondition.CLEAR -> if (!isNight) {
            // Warm Sunlit Golden/Amber palette
            DarkColors.copy(
                primary = if ((temperatureC ?: 26.0) >= 32.0) Color(0xFFFB923C) else Color(0xFFFBBF24),
                onPrimary = Color(0xFF2C1600),
                primaryContainer = if ((temperatureC ?: 26.0) >= 32.0) Color(0xFF7C2D12) else Color(0xFF78350F),
                onPrimaryContainer = Color(0xFFFEF3C7),
                secondary = Color(0xFF38BDF8),
                tertiary = Color(0xFFF59E0B),
                background = Color(0xFF121824),
                surface = Color(0xFF1B2332),
                surfaceVariant = Color(0xFF293246),
                outline = Color(0xFF475569)
            )
        } else {
            // Starry Clear Midnight palette
            DarkColors.copy(
                primary = if (isHotSunny) Color(0xFFFBBF24) else Color(0xFF818CF8),
                onPrimary = Color(0xFF0B1033),
                primaryContainer = Color(0xFF1E1B4B),
                onPrimaryContainer = Color(0xFFE0E7FF),
                secondary = Color(0xFF38BDF8),
                background = Color(0xFF050A18),
                surface = Color(0xFF0C152B),
                surfaceVariant = Color(0xFF172544)
            )
        }
        WeatherCondition.PARTLY_CLOUDY -> if (!isNight && (temperatureC ?: 24.0) >= 30.0) {
            DarkColors.copy(
                primary = Color(0xFFF59E0B),
                onPrimary = Color(0xFF291800),
                primaryContainer = Color(0xFF78350F),
                onPrimaryContainer = Color(0xFFFEF3C7),
                secondary = Color(0xFF38BDF8),
                background = Color(0xFF0E1B2B),
                surface = Color(0xFF16273C),
                surfaceVariant = Color(0xFF213854)
            )
        } else {
            DarkColors.copy(
                primary = Color(0xFF38BDF8),
                onPrimary = Color(0xFF042235),
                primaryContainer = Color(0xFF0C4A6E),
                onPrimaryContainer = Color(0xFFE0F2FE),
                secondary = Color(0xFFFBBF24),
                background = Color(0xFF091628),
                surface = Color(0xFF11233D),
                surfaceVariant = Color(0xFF1C3558)
            )
        }
        WeatherCondition.DRIZZLE, WeatherCondition.RAIN, WeatherCondition.HEAVY_RAIN -> DarkColors.copy(
            // Cool Rainy Cyan & Slate tones
            primary = Color(0xFF38BDF8),
            onPrimary = Color(0xFF022133),
            primaryContainer = Color(0xFF075985),
            onPrimaryContainer = Color(0xFFE0F2FE),
            secondary = Color(0xFF2DD4BF),
            secondaryContainer = Color(0xFF115E59),
            onSecondaryContainer = Color(0xFFCCFBF1),
            tertiary = Color(0xFF7DD3FC),
            background = Color(0xFF061523),
            surface = Color(0xFF0D2235),
            surfaceVariant = Color(0xFF16324B),
            outline = Color(0xFF2A4A68)
        )
        WeatherCondition.THUNDERSTORM -> DarkColors.copy(
            // Deep Storm Violet / Electric Indigo tones
            primary = Color(0xFFA78BFA),
            onPrimary = Color(0xFF1E1045),
            primaryContainer = Color(0xFF4C1D95),
            onPrimaryContainer = Color(0xFFEDE9FE),
            secondary = Color(0xFFFACC15),
            secondaryContainer = Color(0xFF713F12),
            onSecondaryContainer = Color(0xFFFEF9C3),
            background = Color(0xFF0B0B1E),
            surface = Color(0xFF141530),
            surfaceVariant = Color(0xFF202247),
            outline = Color(0xFF3F4270)
        )
        WeatherCondition.SNOW, WeatherCondition.SLEET -> DarkColors.copy(
            // Cool Glacial Ice & Frost tones
            primary = Color(0xFF7DD3FC),
            onPrimary = Color(0xFF082F49),
            primaryContainer = Color(0xFF1E3A5F),
            onPrimaryContainer = Color(0xFFF0F9FF),
            secondary = Color(0xFFBAE6FD),
            tertiary = Color(0xFFE2E8F0),
            background = Color(0xFF0E1726),
            surface = Color(0xFF172438),
            surfaceVariant = Color(0xFF23354F),
            outline = Color(0xFF475D7A)
        )
        WeatherCondition.FOG, WeatherCondition.CLOUDY -> DarkColors.copy(
            primary = Color(0xFF94A3B8),
            onPrimary = Color(0xFF0F172A),
            primaryContainer = Color(0xFF334155),
            onPrimaryContainer = Color(0xFFF1F5F9),
            secondary = Color(0xFF60A5FA),
            background = Color(0xFF0E1622),
            surface = Color(0xFF172233),
            surfaceVariant = Color(0xFF233248)
        )
        WeatherCondition.WINDY -> DarkColors.copy(
            primary = Color(0xFF2DD4BF),
            onPrimary = Color(0xFF042F2E),
            primaryContainer = Color(0xFF115E59),
            onPrimaryContainer = Color(0xFFCCFBF1),
            secondary = Color(0xFF38BDF8),
            background = Color(0xFF071B22),
            surface = Color(0xFF0F2933),
            surfaceVariant = Color(0xFF193C4A)
        )
    }
}

/**
 * DynamicTheme wrapper adapting Material 3 colors to live weather telemetry
 * (cooler ocean/glacial tones for rain/snow/storms, warmer amber/orange tones for sunny/heat),
 * while respecting user theme overrides and Battery Saver animation reduction.
 */
@Composable
fun DynamicTheme(
    condition: WeatherCondition,
    isNight: Boolean,
    temperatureC: Double? = null,
    appearance: ThemeAppearance = ThemeAppearance.DYNAMIC_WEATHER,
    fontStyle: FontStylePreset = FontStylePreset.MODERN_GEOMETRIC,
    batterySaverEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val targetScheme = when (appearance) {
        ThemeAppearance.SYSTEM -> if (systemDark) DarkColors else LightColors
        ThemeAppearance.LIGHT -> LightColors
        ThemeAppearance.DARK -> DarkColors
        ThemeAppearance.DYNAMIC_WEATHER -> dynamicWeatherColorScheme(condition, isNight, temperatureC)
        ThemeAppearance.AURORA_MIDNIGHT -> AuroraMidnightColors
        ThemeAppearance.OCEAN_BREEZE -> OceanBreezeColors
        ThemeAppearance.MINIMAL -> if (systemDark) DarkColors else MinimalLightColors
        ThemeAppearance.GLASS -> GlassColors
        ThemeAppearance.AMOLED_DARK -> AmoledColors
    }

    val animatedScheme = if (batterySaverEnabled || appearance != ThemeAppearance.DYNAMIC_WEATHER) {
        targetScheme
    } else {
        val animDuration = 650
        val primary by animateColorAsState(targetScheme.primary, tween(animDuration), label = "dt_primary")
        val primaryContainer by animateColorAsState(targetScheme.primaryContainer, tween(animDuration), label = "dt_prim_c")
        val secondary by animateColorAsState(targetScheme.secondary, tween(animDuration), label = "dt_sec")
        val background by animateColorAsState(targetScheme.background, tween(animDuration), label = "dt_bg")
        val surface by animateColorAsState(targetScheme.surface, tween(animDuration), label = "dt_surf")
        val surfaceVariant by animateColorAsState(targetScheme.surfaceVariant, tween(animDuration), label = "dt_surf_v")
        targetScheme.copy(
            primary = primary,
            primaryContainer = primaryContainer,
            secondary = secondary,
            background = background,
            surface = surface,
            surfaceVariant = surfaceVariant
        )
    }

    MaterialTheme(
        colorScheme = animatedScheme,
        typography = skyPulseTypographyFor(fontStyle),
        shapes = SkyPulseShapes
    ) {
        CompositionLocalProvider(LocalContentColor provides animatedScheme.onBackground) {
            content()
        }
    }
}

@Composable
fun SkyPulseTheme(
    appearance: ThemeAppearance = ThemeAppearance.DYNAMIC_WEATHER,
    fontStyle: FontStylePreset = FontStylePreset.MODERN_GEOMETRIC,
    isNight: Boolean = false,
    weatherCondition: WeatherCondition = WeatherCondition.PARTLY_CLOUDY,
    temperatureC: Double? = null,
    batterySaverEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    DynamicTheme(
        condition = weatherCondition,
        isNight = isNight,
        temperatureC = temperatureC,
        appearance = appearance,
        fontStyle = fontStyle,
        batterySaverEnabled = batterySaverEnabled,
        content = content
    )
}
