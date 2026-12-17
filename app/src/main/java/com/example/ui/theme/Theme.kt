package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class GummyArcadePalette(
    val gummyLime: Color = GummyLime,
    val gummyLimeBright: Color = GummyLimeBright,
    val gummyLimeHighlight: Color = GummyLimeHighlight,
    val gummyLimeSnout: Color = GummyLimeSnout,
    val gummyLimeDeep: Color = GummyLimeDeep,
    val greenBtnTop: Color = GummyGreenButtonTop,
    val greenBtnBottom: Color = GummyGreenButtonBottom,
    val greenBtnShadow: Color = GummyGreenShadow,
    val pinkBtnTop: Color = CandyPink,
    val pinkBtnBottom: Color = CandyPinkDeep,
    val pinkBtnShadow: Color = CandyPinkShadow,
    val underwearPink: Color = CandyPinkHot,
    val heartRed: Color = RubyHeart,
    val heartGlow: Color = RubyHeartGlow,
    val heartDark: Color = RubyHeartDark,
    val sunnyYellow: Color = SunnyYellow,
    val sunnyAmber: Color = SunnyAmber,
    val villainPurple: Color = VillainPurple,
    val villainPurpleLight: Color = VillainPurpleLight,
    val villainPurpleDark: Color = VillainPurpleDark,
    val luckySkyTop: Color = LuckySkyTop,
    val luckySkyBottom: Color = LuckySkyBottom,
    val meadowTop: Color = MeadowGrassTop,
    val meadowBottom: Color = MeadowGrassBottom,
    val heelsSkyTop: Color = HeelsSkyTop,
    val heelsSkyBottom: Color = HeelsSkyBottom,
    val flightSkyTop: Color = FlightSkyTop,
    val flightSkyBottom: Color = FlightSkyBottom,
    val menuGradientTop: Color = CandyRoseSkyTop,
    val menuGradientMid: Color = CandyRoseSkyMid,
    val menuGradientBottom: Color = CandySkyBlueSoft,
    val scrimPink: Color = ScrimPink,
    val scrimDark: Color = ScrimBerryDark,
    val cloudWhite: Color = CloudTint
)

val LocalGummyPalette = staticCompositionLocalOf { GummyArcadePalette() }

private val GummyLightColorScheme = lightColorScheme(
    primary = CandyPink,
    onPrimary = MarshmallowWhite,
    primaryContainer = CandyRoseSoft,
    onPrimaryContainer = BerryInk,
    secondary = GummyLime,
    onSecondary = GummyLimeDeep,
    secondaryContainer = GummyLimeHighlight,
    onSecondaryContainer = GummyLimeDeep,
    tertiary = SunnyYellow,
    onTertiary = RubyHeartDark,
    background = CreamSurface,
    onBackground = BerryInk,
    surface = MarshmallowWhite,
    onSurface = BerryInk,
    surfaceVariant = CandyRoseSoft,
    onSurfaceVariant = BerrySubtleInk,
    error = RubyHeart,
    onError = MarshmallowWhite
)

private val GummyShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun GummyLoveTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalGummyPalette provides GummyArcadePalette()) {
        MaterialTheme(
            colorScheme = GummyLightColorScheme,
            typography = GummyTypography,
            shapes = GummyShapes,
            content = content
        )
    }
}
