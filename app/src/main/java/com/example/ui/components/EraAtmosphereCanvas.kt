package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.model.BeatlesEra
import com.example.ui.theme.AntiqueBrassLight
import com.example.ui.theme.AntiqueBrassMid
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@DrawableRes
fun BeatlesEra.paintedPosterRes(): Int = when (this) {
    BeatlesEra.ERA_1_EARLY_YEARS -> R.drawable.img_era_1_early_years_1796425117186
    BeatlesEra.ERA_2_BEATLEMANIA -> R.drawable.img_era_2_beatlemania_1796425118105
    BeatlesEra.ERA_3_PSYCHEDELIC -> R.drawable.img_era_3_psychedelic_1796425119696
    BeatlesEra.ERA_4_WHITE_ALBUM -> R.drawable.img_era_4_white_album_1796425121463
    BeatlesEra.ERA_5_ABBEY_ROAD -> R.drawable.img_era_5_abbey_road_1796425121897
}

/**
 * Animated nocturnal fairground Helter Skelter cover page artwork featuring:
 * - Moving nocturnal sky with gliding cloud banks and parallax drifting/twinkling stars
 * - Sweeping warm fairground searchlight beams crisscrossing in the background
 * - Slow cinematic Ken Burns breathing motion on the painted slide tower
 * - Warm chasing fairground marquee sparkles & drifting golden dust motes
 */
@Composable
fun HelterSkelterSlideHeroPoster(
    isIntroPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "cover_fairground_motion")
    val kenBurns by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isIntroPlaying) 12_000 else 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cover_ken_burns"
    )
    val skyDrift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sky_drift"
    )
    val searchlightSweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isIntroPlaying) 6_200 else 9_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "searchlight_sweep"
    )
    val marqueePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isIntroPlaying) 3_400 else 5_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "marquee_phase"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_cover_fairground_slide_1796501125716),
            contentDescription = "The Top of the Slide nocturnal painted Helter Skelter fairground tower",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = 1.03f + (kenBurns * 0.05f)
                    scaleX = scale
                    scaleY = scale
                    translationY = (0.5f - kenBurns) * 22f
                    translationX = sin(kenBurns * PI.toFloat()) * 8f
                }
        )

        // Live animated moving sky, sweeping fairground searchlight cones, stars & marquee glows
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Moving nocturnal sky clouds gliding horizontally across the upper sky
            val cloudSpeed1 = ((skyDrift * 1.4f) % 1.4f) - 0.2f
            val cloudSpeed2 = (((skyDrift + 0.52f) * 1.4f) % 1.4f) - 0.2f
            val cloudSpeed3 = (((skyDrift + 0.25f) * 1.4f) % 1.4f) - 0.2f

            val clouds = listOf(
                Triple(w * cloudSpeed1, h * 0.14f, w * 0.44f),
                Triple(w * cloudSpeed2, h * 0.23f, w * 0.52f),
                Triple(w * cloudSpeed3, h * 0.09f, w * 0.36f)
            )
            clouds.forEachIndexed { idx, (cx, cy, rad) ->
                val tint = if (idx % 2 == 0) Color(0x302B3F6E) else Color(0x28405688)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tint, Color(0x14172442), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = rad
                    ),
                    radius = rad,
                    center = Offset(cx, cy)
                )
            }

            // 2. Sweeping fairground searchlight beams crisscrossing in the back behind the tower
            val leftAngleRad = (-74f + searchlightSweep * 48f) * PI.toFloat() / 180f
            val rightAngleRad = (-106f - searchlightSweep * 48f) * PI.toFloat() / 180f
            val centerBeamRad = (-90f + sin(searchlightSweep * PI.toFloat()) * 22f) * PI.toFloat() / 180f

            fun drawSearchlightCone(
                origin: Offset,
                angleRad: Float,
                length: Float,
                spreadRad: Float,
                coreAlpha: Float
            ) {
                val leftTip = Offset(
                    origin.x + cos(angleRad - spreadRad) * length,
                    origin.y + sin(angleRad - spreadRad) * length
                )
                val rightTip = Offset(
                    origin.x + cos(angleRad + spreadRad) * length,
                    origin.y + sin(angleRad + spreadRad) * length
                )
                val midTip = Offset(
                    origin.x + cos(angleRad) * length,
                    origin.y + sin(angleRad) * length
                )
                val beamPath = Path().apply {
                    moveTo(origin.x, origin.y)
                    lineTo(leftTip.x, leftTip.y)
                    lineTo(rightTip.x, rightTip.y)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFF2B8).copy(alpha = coreAlpha),
                            AntiqueBrassLight.copy(alpha = coreAlpha * 0.55f),
                            Color(0x00FFE49E)
                        ),
                        start = origin,
                        end = midTip
                    ),
                    blendMode = BlendMode.Screen
                )
            }

            val boost = if (isIntroPlaying) 1.25f else 1.0f
            drawSearchlightCone(
                origin = Offset(w * 0.14f, h * 0.86f),
                angleRad = leftAngleRad,
                length = h * 0.98f,
                spreadRad = 0.11f,
                coreAlpha = (0.30f * boost).coerceAtMost(0.42f)
            )
            drawSearchlightCone(
                origin = Offset(w * 0.86f, h * 0.86f),
                angleRad = rightAngleRad,
                length = h * 0.98f,
                spreadRad = 0.11f,
                coreAlpha = (0.30f * boost).coerceAtMost(0.42f)
            )
            drawSearchlightCone(
                origin = Offset(w * 0.50f, h * 0.90f),
                angleRad = centerBeamRad,
                length = h * 0.92f,
                spreadRad = 0.08f,
                coreAlpha = (0.20f * boost).coerceAtMost(0.30f)
            )

            // 3. Drifting & twinkling constellations across the moving night sky
            for (i in 0..23) {
                val baseX = ((i * 47) % 100) / 100f
                val starX = w * ((baseX + skyDrift * (0.18f + (i % 3) * 0.06f)) % 1.0f)
                val starY = h * (0.03f + ((i * 29) % 36) / 100f)
                val twinkle = 0.32f + 0.68f * ((sin(marqueePhase * 2f * PI.toFloat() + i * 1.15f) + 1f) * 0.5f)
                val r = (1.5f + (i % 3) * 1.0f) * (0.85f + 0.3f * twinkle)
                drawCircle(
                    color = Color(0xFFFFF4C8).copy(alpha = 0.62f * twinkle),
                    radius = r * 2.5f,
                    center = Offset(starX, starY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f * twinkle),
                    radius = r,
                    center = Offset(starX, starY)
                )
            }

            // 4. Warm chasing fairground marquee sparkles swirling around the spiral tower
            val bulbCount = 14
            for (i in 0 until bulbCount) {
                val t = (i.toFloat() / bulbCount)
                val wave = ((sin((marqueePhase * 2f * PI.toFloat()) - i * 0.7f) + 1f) * 0.5f)
                val spiralX = w * (0.50f + sin(t * 2.6f * PI.toFloat()) * (0.14f + t * 0.16f))
                val spiralY = h * (0.20f + t * 0.48f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF1B0).copy(alpha = (0.48f * wave * boost).coerceAtMost(0.75f)),
                            AntiqueBrassMid.copy(alpha = (0.18f * wave * boost).coerceAtMost(0.34f)),
                            Color.Transparent
                        ),
                        center = Offset(spiralX, spiralY),
                        radius = 28f * (0.7f + 0.5f * wave)
                    ),
                    radius = 28f * (0.7f + 0.5f * wave),
                    center = Offset(spiralX, spiralY)
                )
            }

            // 5. Moving warm carnival backlight horizon glow & floating spotlight dust motes
            val glowShift = (searchlightSweep - 0.5f) * w * 0.24f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x32FFE6A8), Color.Transparent),
                    center = Offset(w * 0.24f + glowShift, h * 0.66f),
                    radius = w * 0.42f
                ),
                radius = w * 0.42f,
                center = Offset(w * 0.24f + glowShift, h * 0.66f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2EFFD88C), Color.Transparent),
                    center = Offset(w * 0.76f - glowShift, h * 0.66f),
                    radius = w * 0.44f
                ),
                radius = w * 0.44f,
                center = Offset(w * 0.76f - glowShift, h * 0.66f)
            )

            for (i in 0..11) {
                val angle = (marqueePhase * 2f * PI + i * 0.92).toFloat()
                val mx = w * (0.10f + ((i * 41) % 80) / 100f) + cos(angle) * 20f
                val my = h * (0.28f + ((i * 23) % 58) / 100f) + sin(angle) * 16f
                val alpha = if (isIntroPlaying) 0.44f else 0.26f
                drawCircle(
                    color = AntiqueBrassLight.copy(alpha = alpha * (0.4f + 0.6f * sin(angle).coerceAtLeast(0f))),
                    radius = 2.6f + (i % 3) * 1.4f,
                    center = Offset(mx, my)
                )
            }
        }

        // Balanced nocturnal vignette so top engraved brass title and bottom riveted brass plate pop crisply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xC2090B14),
                            0.20f to Color(0x48090B14),
                            0.48f to Color(0x0E090B14),
                            0.74f to Color(0x660D0908),
                            0.90f to Color(0xC80C0806),
                            1.0f to Color(0xEA080504)
                        )
                    )
                )
        )
    }
}

/**
 * Painted vinyl poster backdrop for each of the 5 Beatles eras.
 * - When [fullGateHero] is true (Era Gate screen), showcases the full painting vividly with gentle zoom
 *   and warm golden fairground motes.
 * - When [fullGateHero] is false (Duel Arena / Rankings / Vault), blends the painting atmospherically
 *   behind the era's theme color so song cards, medallions, and album covers stay razor-sharp.
 */
@Composable
fun EraBackdropCanvas(
    era: BeatlesEra,
    modifier: Modifier = Modifier,
    fullGateHero: Boolean = false,
    isNowhereLandEra6: Boolean = false,
    nowhereLandMatchIndex: Int = 0
) {
    if (isNowhereLandEra6) {
        NowhereLandYellowSubmarineBackdrop(
            fullGateHero = fullGateHero,
            matchIndex = nowhereLandMatchIndex,
            modifier = modifier
        )
        return
    }

    val bgColor = MaterialTheme.colorScheme.background
    val transition = rememberInfiniteTransition(label = "era_bg_drift")
    val slowZoom by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "era_zoom"
    )
    val motePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "era_motes"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = era.paintedPosterRes()),
            contentDescription = "${era.title} painted Beatles era scene",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = if (fullGateHero) slowZoom else 1.02f
                    scaleY = if (fullGateHero) slowZoom else 1.02f
                }
        )

        if (fullGateHero) {
            if (era != BeatlesEra.ERA_4_WHITE_ALBUM) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (i in 0..10) {
                        val angle = (motePhase * 2f * PI + i * 1.05).toFloat()
                        val mx = size.width * (0.10f + ((i * 37) % 80) / 100f) + cos(angle) * 18f
                        val my = size.height * (0.15f + ((i * 29) % 70) / 100f) + sin(angle) * 14f
                        drawCircle(
                            color = AntiqueBrassLight.copy(alpha = 0.28f * ((sin(angle) + 1f) * 0.5f)),
                            radius = 3.2f + (i % 3) * 1.4f,
                            center = Offset(mx, my)
                        )
                    }
                }
            }

            val topScrim = when (era) {
                BeatlesEra.ERA_4_WHITE_ALBUM -> Color(0xCCF7F5F0)
                else -> Color(0xC80D0908)
            }
            val midScrim = when (era) {
                BeatlesEra.ERA_4_WHITE_ALBUM -> Color(0x55F7F5F0)
                else -> Color(0x380D0908)
            }
            val botScrim = when (era) {
                BeatlesEra.ERA_4_WHITE_ALBUM -> Color(0xECF7F5F0)
                else -> Color(0xEC0C0806)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to topScrim,
                                0.32f to midScrim,
                                0.65f to midScrim,
                                1.0f to botScrim
                            )
                        )
                    )
            )
        } else {
            val washAlphaTop = when (era) {
                BeatlesEra.ERA_4_WHITE_ALBUM -> 0.84f
                BeatlesEra.ERA_5_ABBEY_ROAD -> 0.44f // Showcase the painted Abbey Road golden crossing vividly!
                BeatlesEra.ERA_1_EARLY_YEARS -> 0.76f
                else -> 0.72f
            }
            val washAlphaBottom = when (era) {
                BeatlesEra.ERA_4_WHITE_ALBUM -> 0.93f
                BeatlesEra.ERA_5_ABBEY_ROAD -> 0.64f
                else -> 0.86f
            }
            val washTopColor = if (era == BeatlesEra.ERA_5_ABBEY_ROAD) Color(0xFF1A241B) else bgColor
            val washMidColor = if (era == BeatlesEra.ERA_5_ABBEY_ROAD) Color(0xFF2B2214) else bgColor
            val washBotColor = if (era == BeatlesEra.ERA_5_ABBEY_ROAD) Color(0xFF161C18) else bgColor
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                washTopColor.copy(alpha = washAlphaTop),
                                washMidColor.copy(alpha = (washAlphaTop + washAlphaBottom) / 2f),
                                washBotColor.copy(alpha = washAlphaBottom)
                            )
                        )
                    )
            )
        }
    }
}

private data class NowhereLandBrightPalette(
    val bgTop: Color,
    val bgMid: Color,
    val bgBot: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentPop: Color
)

private val NowhereLandMatchPalettes = listOf(
    // Match 1: Electric Submarine Yellow & Acid Lime
    NowhereLandBrightPalette(
        bgTop = Color(0xFFFFE600), bgMid = Color(0xFF76FF03), bgBot = Color(0xFF00C853),
        accentPrimary = Color(0xFFFF1744), accentSecondary = Color(0xFF00E5FF), accentPop = Color(0xFFFFFF8D)
    ),
    // Match 2: Vivid Lagoon Cyan & Neon Chartreuse
    NowhereLandBrightPalette(
        bgTop = Color(0xFF00E5FF), bgMid = Color(0xFF1DE9B6), bgBot = Color(0xFF76FF03),
        accentPrimary = Color(0xFFFFEA00), accentSecondary = Color(0xFFFF2E93), accentPop = Color(0xFFFFFFFF)
    ),
    // Match 3: Tangerine Sunburst & Pop Magenta
    NowhereLandBrightPalette(
        bgTop = Color(0xFFFF9100), bgMid = Color(0xFFFF4081), bgBot = Color(0xFFFFD600),
        accentPrimary = Color(0xFF00E5FF), accentSecondary = Color(0xFF76FF03), accentPop = Color(0xFFFFF59D)
    ),
    // Match 4: Bright Turquoise Sea & Canary Yellow
    NowhereLandBrightPalette(
        bgTop = Color(0xFF18FFFF), bgMid = Color(0xFFFFEA00), bgBot = Color(0xFF00E676),
        accentPrimary = Color(0xFFFF1744), accentSecondary = Color(0xFFD500F9), accentPop = Color(0xFFFFFFFF)
    ),
    // Match 5: Psychedelic Hot Pink & Lemon Pop
    NowhereLandBrightPalette(
        bgTop = Color(0xFFFF2E93), bgMid = Color(0xFFFFAB00), bgBot = Color(0xFFEEFF41),
        accentPrimary = Color(0xFF00E5FF), accentSecondary = Color(0xFF69F0AE), accentPop = Color(0xFFFFFFFF)
    ),
    // Match 6: Vivid Emerald Pop & Citrus Gold
    NowhereLandBrightPalette(
        bgTop = Color(0xFF00E676), bgMid = Color(0xFFC6FF00), bgBot = Color(0xFF00B0FF),
        accentPrimary = Color(0xFFFFD600), accentSecondary = Color(0xFFFF4081), accentPop = Color(0xFFFFFF8D)
    ),
    // Match 7: Electric Coral & Bright Mint
    NowhereLandBrightPalette(
        bgTop = Color(0xFFFF5252), bgMid = Color(0xFFFFD740), bgBot = Color(0xFF69F0AE),
        accentPrimary = Color(0xFF40C4FF), accentSecondary = Color(0xFFFFFF00), accentPop = Color(0xFFFFFFFF)
    ),
    // Match 8: Vivid Orchid Violet & Acid Yellow
    NowhereLandBrightPalette(
        bgTop = Color(0xFFD500F9), bgMid = Color(0xFF00E5FF), bgBot = Color(0xFFEEFF41),
        accentPrimary = Color(0xFFFF9100), accentSecondary = Color(0xFFFFEA00), accentPop = Color(0xFFFFFFFF)
    ),
    // Match 9: Seafoam Neon & Apricot Sun
    NowhereLandBrightPalette(
        bgTop = Color(0xFF1DE9B6), bgMid = Color(0xFFFFAB40), bgBot = Color(0xFFFF2E93),
        accentPrimary = Color(0xFFFFFF00), accentSecondary = Color(0xFF00E5FF), accentPop = Color(0xFFFFFFFF)
    ),
    // Match 10: Golden Submarine Finale & Kelly Green
    NowhereLandBrightPalette(
        bgTop = Color(0xFFFFD600), bgMid = Color(0xFF00E676), bgBot = Color(0xFF00E5FF),
        accentPrimary = Color(0xFFFF3D00), accentSecondary = Color(0xFFFFEA00), accentPop = Color(0xFFFFFFFF)
    )
)

/**
 * Weird, surreal 1968 Yellow Submarine bright psychedelic backdrop for Surprise Hidden Era 6: Nowhere Land.
 * Shifts smoothly to a brand-new bright psychedelic palette on every single one of the 10 matches,
 * with undulating op-art ribbons, spinning starbursts, floating "Sea of Holes" portals, and rising bubbles.
 */
@Composable
fun NowhereLandYellowSubmarineBackdrop(
    fullGateHero: Boolean,
    matchIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val palette = NowhereLandMatchPalettes[matchIndex.coerceIn(0, NowhereLandMatchPalettes.lastIndex)]
    val colorAnimSpec = tween<Color>(durationMillis = 520)
    val bgTop by animateColorAsState(palette.bgTop, colorAnimSpec, label = "nl_bg_top")
    val bgMid by animateColorAsState(palette.bgMid, colorAnimSpec, label = "nl_bg_mid")
    val bgBot by animateColorAsState(palette.bgBot, colorAnimSpec, label = "nl_bg_bot")
    val accentA by animateColorAsState(palette.accentPrimary, colorAnimSpec, label = "nl_accent_a")
    val accentB by animateColorAsState(palette.accentSecondary, colorAnimSpec, label = "nl_accent_b")
    val accentPop by animateColorAsState(palette.accentPop, colorAnimSpec, label = "nl_accent_pop")

    val transition = rememberInfiniteTransition(label = "nowhere_land_yellow_sub")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ys_wave"
    )
    val driftPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ys_drift"
    )
    val wobblePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ys_wobble"
    )

    val vivid = if (fullGateHero) 1.0f else 0.90f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val twoPi = (2.0 * PI).toFloat()

        // 1. Vivid bright Yellow Submarine psychedelic gradient that changes color every match!
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to bgTop,
                    0.50f to bgMid,
                    1.0f to bgBot
                )
            )
        )

        // 2. Pulsing psychedelic pop-art radial aura blobs
        val blobShiftX = sin(wavePhase * twoPi) * w * 0.14f
        val blobShiftY = cos(wavePhase * twoPi) * h * 0.08f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentA.copy(alpha = 0.42f * vivid), Color.Transparent),
                center = Offset(w * 0.20f + blobShiftX, h * 0.22f + blobShiftY),
                radius = w * 0.60f
            ),
            radius = w * 0.60f,
            center = Offset(w * 0.20f + blobShiftX, h * 0.22f + blobShiftY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentB.copy(alpha = 0.40f * vivid), Color.Transparent),
                center = Offset(w * 0.82f - blobShiftX, h * 0.74f - blobShiftY),
                radius = w * 0.64f
            ),
            radius = w * 0.64f,
            center = Offset(w * 0.82f - blobShiftX, h * 0.74f - blobShiftY)
        )

        // 3. Undulating weird 1968 op-art psychedelic wave ribbons
        val ribbonCount = 5
        for (r in 0 until ribbonCount) {
            val baseY = h * (0.14f + r * 0.19f)
            val amp = 24f + (r % 3) * 14f
            val freq = 2.0f + (r % 2) * 1.1f
            val ribbonColor = when (r % 3) {
                0 -> accentPop.copy(alpha = 0.34f * vivid)
                1 -> accentA.copy(alpha = 0.30f * vivid)
                else -> accentB.copy(alpha = 0.30f * vivid)
            }
            val wavePath = Path()
            val steps = 28
            for (s in 0..steps) {
                val x = w * (s.toFloat() / steps.toFloat())
                val y = baseY + sin((s.toFloat() / steps.toFloat()) * freq * twoPi + wavePhase * twoPi + r * 1.1f) * amp
                if (s == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
            }
            drawPath(
                path = wavePath,
                color = ribbonColor,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = (8f + (r % 2) * 4f))
            )
        }

        // 4. Spinning weird pop-art sunburst wheels in upper-right & lower-left corners
        fun drawPopSunburst(center: Offset, radius: Float, spinOffset: Float, color: Color) {
            val rays = 14
            for (i in 0 until rays) {
                val a0 = (spinOffset + i * (twoPi / rays))
                val a1 = a0 + (twoPi / (rays * 2.4f))
                val p = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(center.x + cos(a0) * radius, center.y + sin(a0) * radius)
                    lineTo(center.x + cos(a1) * radius, center.y + sin(a1) * radius)
                    close()
                }
                drawPath(path = p, color = color)
            }
        }
        drawPopSunburst(
            center = Offset(w * 0.90f, h * 0.12f),
            radius = w * 0.36f,
            spinOffset = driftPhase * twoPi,
            color = accentPop.copy(alpha = 0.24f * vivid)
        )
        drawPopSunburst(
            center = Offset(w * 0.10f, h * 0.88f),
            radius = w * 0.38f,
            spinOffset = -driftPhase * twoPi,
            color = accentA.copy(alpha = 0.22f * vivid)
        )

        // 5. Floating "Sea of Holes" portals — dark surreal voids ringed with vivid brights!
        val holes = listOf(
            Triple(0.16f, 0.28f, 34f),
            Triple(0.84f, 0.34f, 44f),
            Triple(0.24f, 0.68f, 40f),
            Triple(0.78f, 0.80f, 30f),
            Triple(0.52f, 0.14f, 24f)
        )
        holes.forEachIndexed { idx, (fx, fy, baseRad) ->
            val hx = w * fx + cos(driftPhase * twoPi + idx * 1.4f) * 26f
            val hy = h * fy + sin(wavePhase * twoPi + idx * 1.2f) * 22f
            val rad = baseRad * (0.88f + 0.22f * wobblePhase)
            drawCircle(
                color = accentB.copy(alpha = 0.60f * vivid),
                radius = rad * 1.38f,
                center = Offset(hx, hy),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
            )
            drawCircle(
                color = accentPop.copy(alpha = 0.72f * vivid),
                radius = rad * 1.12f,
                center = Offset(hx, hy),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f)
            )
            drawCircle(
                color = Color(0xFF0A0F14).copy(alpha = 0.84f * vivid),
                radius = rad * 0.92f,
                center = Offset(hx, hy)
            )
            drawCircle(
                color = accentPop.copy(alpha = 0.75f * vivid),
                radius = rad * 0.22f,
                center = Offset(hx - rad * 0.32f, hy - rad * 0.30f)
            )
        }

        // 6. Rising translucent Yellow Submarine bubbles floating weirdly upward
        for (b in 0..13) {
            val bx = w * (0.06f + ((b * 43) % 88) / 100f) + sin(wavePhase * twoPi + b) * 14f
            val by = h * (1.05f - ((driftPhase + b * 0.085f) % 1.15f))
            val br = 7f + (b % 4) * 5.5f
            val bubbleTint = if (b % 2 == 0) accentPop else accentB
            drawCircle(
                color = bubbleTint.copy(alpha = 0.24f * vivid),
                radius = br,
                center = Offset(bx, by)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.65f * vivid),
                radius = br,
                center = Offset(bx, by),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
            )
        }
    }
}
