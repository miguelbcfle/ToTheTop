package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.BeatlesEra

data class EraStyleTokens(
    val era: BeatlesEra,
    val cardCornerRadius: Dp,
    val cardBorderWidth: Dp,
    val accentHighlight: Color,
    val isDarkEra: Boolean,
    val isStrictlyMonochromeChrome: Boolean,
    val isNowhereLandEra6: Boolean = false
)

val LocalEraStyle = staticCompositionLocalOf {
    EraStyleTokens(
        era = BeatlesEra.ERA_1_EARLY_YEARS,
        cardCornerRadius = 4.dp,
        cardBorderWidth = 1.5.dp,
        accentHighlight = Era1Ink,
        isDarkEra = false,
        isStrictlyMonochromeChrome = true,
        isNowhereLandEra6 = false
    )
}

private val NowhereLandMatchAccents = listOf(
    Color(0xFFFFE600) to Color(0xFF76FF03), // Match 1: Submarine Yellow & Acid Lime
    Color(0xFF00E5FF) to Color(0xFFB2FF59), // Match 2: Lagoon Cyan & Electric Lime
    Color(0xFFFF9100) to Color(0xFFFF2E93), // Match 3: Tangerine Sun & Hot Magenta
    Color(0xFFFFEA00) to Color(0xFF00E5FF), // Match 4: Canary Pop & Aqua
    Color(0xFFFF2E93) to Color(0xFFFFD600), // Match 5: Vivid Magenta & Sunburst
    Color(0xFF00E676) to Color(0xFFFFD600), // Match 6: Emerald Pop & Citrus Gold
    Color(0xFFFF5252) to Color(0xFF69F0AE), // Match 7: Electric Coral & Mint
    Color(0xFFE040FB) to Color(0xFFEEFF41), // Match 8: Psych Violet & Neon Lemon
    Color(0xFF1DE9B6) to Color(0xFFFFAB40), // Match 9: Aquamarine & Apricot
    Color(0xFFFFD600) to Color(0xFF00E676)  // Match 10: Golden Submarine & Kelly Green
)

fun colorSchemeForNowhereLandEra6(matchIndex: Int = 0): ColorScheme {
    val (accentA, accentB) = NowhereLandMatchAccents[matchIndex.coerceIn(0, NowhereLandMatchAccents.lastIndex)]
    return darkColorScheme(
        primary = accentA,
        onPrimary = NowhereVoidBlack,
        primaryContainer = Color(0xFF242D16),
        onPrimaryContainer = accentA,
        secondary = accentB,
        onSecondary = NowhereVoidBlack,
        secondaryContainer = Color(0xFF182C26),
        onSecondaryContainer = NowhereCreamInk,
        tertiary = NowhereTangerinePop,
        onTertiary = NowhereVoidBlack,
        background = NowhereSeaGreenDeep,
        onBackground = NowhereCreamInk,
        surface = NowhereSeaGreenSurface,
        onSurface = NowhereCreamInk,
        surfaceVariant = NowhereSeaGreenVariant,
        onSurfaceVariant = Color(0xFFE6F4D7),
        outline = accentA
    )
}

fun styleTokensForNowhereLandEra6(matchIndex: Int = 0): EraStyleTokens {
    val (accentA, _) = NowhereLandMatchAccents[matchIndex.coerceIn(0, NowhereLandMatchAccents.lastIndex)]
    return EraStyleTokens(
        era = BeatlesEra.ERA_3_PSYCHEDELIC,
        cardCornerRadius = 24.dp,
        cardBorderWidth = 2.5.dp,
        accentHighlight = accentA,
        isDarkEra = true,
        isStrictlyMonochromeChrome = false,
        isNowhereLandEra6 = true
    )
}

fun colorSchemeForEra(era: BeatlesEra): ColorScheme = when (era) {
    BeatlesEra.ERA_1_EARLY_YEARS -> lightColorScheme(
        primary = Era1Ink,
        onPrimary = Era1Paper,
        primaryContainer = Era1Surface,
        onPrimaryContainer = Era1Ink,
        secondary = Era1MidGray,
        onSecondary = Era1Paper,
        secondaryContainer = Color(0xFFDFDBD0),
        onSecondaryContainer = Era1Ink,
        tertiary = Color(0xFF333333),
        onTertiary = Era1Paper,
        background = Era1Paper,
        onBackground = Era1Ink,
        surface = Era1Card,
        onSurface = Era1Ink,
        surfaceVariant = Era1Surface,
        onSurfaceVariant = Era1MidGray,
        outline = Era1Border
    )

    BeatlesEra.ERA_2_BEATLEMANIA -> lightColorScheme(
        primary = Era2Navy,
        onPrimary = Era2Cream,
        primaryContainer = Color(0xFFDAE3F5),
        onPrimaryContainer = Era2Navy,
        secondary = Era2Crimson,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFDAD8),
        onSecondaryContainer = Color(0xFF5D0F0F),
        tertiary = Era2Amber,
        onTertiary = Era2Navy,
        background = Era2Cream,
        onBackground = Era2Navy,
        surface = Era2Card,
        onSurface = Era2Navy,
        surfaceVariant = Era2SoftSurface,
        onSurfaceVariant = Color(0xFF475066),
        outline = Color(0xFFBFA888)
    )

    BeatlesEra.ERA_3_PSYCHEDELIC -> darkColorScheme(
        primary = Era3Marigold,
        onPrimary = Era3Cosmos,
        primaryContainer = Color(0xFF4B1D6E),
        onPrimaryContainer = Era3Starlight,
        secondary = Era3Magenta,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFF5B1248),
        onSecondaryContainer = Color(0xFFFFD8EC),
        tertiary = Era3Turquoise,
        onTertiary = Era3Cosmos,
        background = Era3Cosmos,
        onBackground = Era3Starlight,
        surface = Era3PlumSurface,
        onSurface = Era3Starlight,
        surfaceVariant = Color(0xFF3A1A61),
        onSurfaceVariant = Color(0xFFE7D0FF),
        outline = Era3Turquoise
    )

    BeatlesEra.ERA_4_WHITE_ALBUM -> lightColorScheme(
        primary = Era4Charcoal,
        onPrimary = Era4PureWhite,
        primaryContainer = Era4Alabaster,
        onPrimaryContainer = Era4Charcoal,
        secondary = Era4SubtleGray,
        onSecondary = Era4PureWhite,
        secondaryContainer = Color(0xFFEDEDED),
        onSecondaryContainer = Era4Charcoal,
        tertiary = Era4Charcoal,
        onTertiary = Era4PureWhite,
        background = Era4PureWhite,
        onBackground = Era4Charcoal,
        surface = Era4PureWhite,
        onSurface = Era4Charcoal,
        surfaceVariant = Era4Alabaster,
        onSurfaceVariant = Era4SubtleGray,
        outline = Era4Hairline
    )

    BeatlesEra.ERA_5_ABBEY_ROAD -> darkColorScheme(
        primary = Era5GoldenOchre,
        onPrimary = Color(0xFF1A1207),
        primaryContainer = Color(0xFF3B2E1A),
        onPrimaryContainer = Color(0xFFFFE5B4),
        secondary = Era5PlaneTreeOlive,
        onSecondary = Color(0xFF0E1D11),
        secondaryContainer = Color(0xFF233824),
        onSecondaryContainer = Color(0xFFD8F0D2),
        tertiary = Era5TwilightSky,
        onTertiary = Color(0xFF0D1D2A),
        background = Era5SunlitStone,
        onBackground = Era5CrossingSlate,
        surface = Era5WarmCard,
        onSurface = Era5CrossingSlate,
        surfaceVariant = Color(0xFF332D24),
        onSurfaceVariant = Color(0xFFD7CBB8),
        outline = Color(0xFFB38A4B)
    )
}

fun styleTokensForEra(era: BeatlesEra): EraStyleTokens = when (era) {
    BeatlesEra.ERA_1_EARLY_YEARS -> EraStyleTokens(
        era = era,
        cardCornerRadius = 4.dp,
        cardBorderWidth = 1.5.dp,
        accentHighlight = Era1Ink,
        isDarkEra = false,
        isStrictlyMonochromeChrome = true
    )
    BeatlesEra.ERA_2_BEATLEMANIA -> EraStyleTokens(
        era = era,
        cardCornerRadius = 12.dp,
        cardBorderWidth = 1.5.dp,
        accentHighlight = Era2Amber,
        isDarkEra = false,
        isStrictlyMonochromeChrome = false
    )
    BeatlesEra.ERA_3_PSYCHEDELIC -> EraStyleTokens(
        era = era,
        cardCornerRadius = 24.dp,
        cardBorderWidth = 2.dp,
        accentHighlight = Era3Magenta,
        isDarkEra = true,
        isStrictlyMonochromeChrome = false
    )
    BeatlesEra.ERA_4_WHITE_ALBUM -> EraStyleTokens(
        era = era,
        cardCornerRadius = 2.dp,
        cardBorderWidth = 1.dp,
        accentHighlight = Era4Charcoal,
        isDarkEra = false,
        isStrictlyMonochromeChrome = false
    )
    BeatlesEra.ERA_5_ABBEY_ROAD -> EraStyleTokens(
        era = era,
        cardCornerRadius = 16.dp,
        cardBorderWidth = 1.5.dp,
        accentHighlight = Era5GoldenOchre,
        isDarkEra = true,
        isStrictlyMonochromeChrome = false
    )
}

@Composable
fun TopOfTheSlideTheme(
    era: BeatlesEra = BeatlesEra.ERA_1_EARLY_YEARS,
    isNowhereLandEra6: Boolean = false,
    nowhereLandMatchIndex: Int = 0,
    content: @Composable () -> Unit
) {
    val targetScheme = if (isNowhereLandEra6) {
        colorSchemeForNowhereLandEra6(nowhereLandMatchIndex)
    } else {
        colorSchemeForEra(era)
    }
    val animSpec = tween<Color>(durationMillis = 450)

    val animatedScheme = targetScheme.copy(
        primary = animateColorAsState(targetScheme.primary, animSpec, label = "primary").value,
        onPrimary = animateColorAsState(targetScheme.onPrimary, animSpec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(targetScheme.primaryContainer, animSpec, label = "primaryContainer").value,
        onPrimaryContainer = animateColorAsState(targetScheme.onPrimaryContainer, animSpec, label = "onPrimaryContainer").value,
        secondary = animateColorAsState(targetScheme.secondary, animSpec, label = "secondary").value,
        onSecondary = animateColorAsState(targetScheme.onSecondary, animSpec, label = "onSecondary").value,
        tertiary = animateColorAsState(targetScheme.tertiary, animSpec, label = "tertiary").value,
        background = animateColorAsState(targetScheme.background, animSpec, label = "background").value,
        onBackground = animateColorAsState(targetScheme.onBackground, animSpec, label = "onBackground").value,
        surface = animateColorAsState(targetScheme.surface, animSpec, label = "surface").value,
        onSurface = animateColorAsState(targetScheme.onSurface, animSpec, label = "onSurface").value,
        surfaceVariant = animateColorAsState(targetScheme.surfaceVariant, animSpec, label = "surfaceVariant").value,
        onSurfaceVariant = animateColorAsState(targetScheme.onSurfaceVariant, animSpec, label = "onSurfaceVariant").value,
        outline = animateColorAsState(targetScheme.outline, animSpec, label = "outline").value
    )

    val tokens = if (isNowhereLandEra6) {
        styleTokensForNowhereLandEra6(nowhereLandMatchIndex)
    } else {
        styleTokensForEra(era)
    }
    val shapes = Shapes(
        small = RoundedCornerShape(tokens.cardCornerRadius / 2),
        medium = RoundedCornerShape(tokens.cardCornerRadius),
        large = RoundedCornerShape(tokens.cardCornerRadius + 4.dp)
    )

    CompositionLocalProvider(LocalEraStyle provides tokens) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = typographyForEra(if (isNowhereLandEra6) BeatlesEra.ERA_3_PSYCHEDELIC else era),
            shapes = shapes,
            content = content
        )
    }
}
