package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AntiqueBrassDeep
import com.example.ui.theme.AntiqueBrassLight
import com.example.ui.theme.AntiqueBrassMid
import com.example.ui.theme.AntiqueBronzeInk
import com.example.ui.theme.AntiqueBronzeRim
import com.example.ui.theme.AntiqueParchment
import com.example.ui.theme.AntiqueSmokedPlate
import com.example.ui.theme.LocalEraStyle
import com.example.ui.theme.PlayfairDisplayFont
import com.example.ui.theme.PlusJakartaSansFont

/**
 * Tactile riveted antique brass nameplate button matching the user's custom
 * brass medallions and nocturnal fairground cover artwork.
 */
@Composable
fun AntiqueBrassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    shimmerEnabled: Boolean = true,
    height: Dp = 56.dp
) {
    val shape = RoundedCornerShape(10.dp)
    val transition = rememberInfiniteTransition(label = "brass_button_sheen")
    val sheenPos by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_sweep"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .height(height)
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.48f)
            .shadow(elevation = if (enabled) 8.dp else 1.dp, shape = shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF4C3315),
                        Color(0xFF2B1A09)
                    )
                )
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = AntiqueParchment),
                onClick = onClick
            )
            .padding(2.5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFFF6DF9C),
                            0.28f to Color(0xFFDFB864),
                            0.62f to Color(0xFFC5933A),
                            0.88f to Color(0xFF9C6D22),
                            1.0f to Color(0xFFC79B44)
                        )
                    )
                )
                .drawWithContent {
                    drawContent()
                    // Subtle animated metallic light glint sweep
                    if (enabled && shimmerEnabled) {
                        val cx = size.width * sheenPos
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0x45FFF9DE),
                                    Color.Transparent
                                ),
                                start = Offset(cx - size.width * 0.22f, 0f),
                                end = Offset(cx + size.width * 0.22f, size.height)
                            )
                        )
                    }
                    // Engraved inner brass pinstripe border
                    val inset = 4.dp.toPx()
                    drawRoundRect(
                        color = AntiqueBronzeRim.copy(alpha = 0.65f),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    // Four corner brass rivets
                    val rOffset = 9.5.dp.toPx()
                    val rRadius = 2.6.dp.toPx()
                    val corners = listOf(
                        Offset(rOffset, rOffset),
                        Offset(size.width - rOffset, rOffset),
                        Offset(rOffset, size.height - rOffset),
                        Offset(size.width - rOffset, size.height - rOffset)
                    )
                    corners.forEach { center ->
                        drawCircle(
                            color = AntiqueBronzeRim.copy(alpha = 0.85f),
                            radius = rRadius + 0.8f,
                            center = center
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(AntiqueBrassLight, AntiqueBrassDeep),
                                center = Offset(center.x - 0.7f, center.y - 0.7f),
                                radius = rRadius
                            ),
                            radius = rRadius,
                            center = center
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AntiqueBronzeInk,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    fontFamily = PlusJakartaSansFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    letterSpacing = 0.6.sp,
                    color = AntiqueBronzeInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Smoked dark-bronze antique pill button with engraved gold rim for secondary actions (Skip, Pass, Share).
 */
@Composable
fun AntiqueBrassSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    darkPlate: Boolean = true
) {
    val shape = RoundedCornerShape(10.dp)
    val bgColor = if (darkPlate) AntiqueSmokedPlate else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
    val fgColor = if (darkPlate) AntiqueParchment else MaterialTheme.colorScheme.onSurface
    val borderBrush = Brush.linearGradient(listOf(AntiqueBrassLight, AntiqueBrassDeep, AntiqueBrassMid))

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.5.dp, borderBrush),
        shadowElevation = 3.dp,
        modifier = modifier
            .height(height)
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (darkPlate) AntiqueBrassLight else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                fontFamily = PlusJakartaSansFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 0.4.sp,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Engraved antique metallic gold serif title matching the cover mockup ("THE TOP OF THE SLIDE").
 */
@Composable
fun EngravedBrassTitle(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 36.sp,
    lineHeight: TextUnit = 40.sp,
    textAlign: TextAlign = TextAlign.Center
) {
    val goldBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFFFFF0BD),
            0.42f to Color(0xFFE3B95D),
            0.78f to Color(0xFFA97728),
            1.0f to Color(0xFFD9AE58)
        )
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Warm deep-bronze embossed backing shadow
        Text(
            text = text,
            textAlign = textAlign,
            style = TextStyle(
                fontFamily = PlayfairDisplayFont,
                fontWeight = FontWeight.Black,
                fontSize = fontSize,
                lineHeight = lineHeight,
                letterSpacing = 1.6.sp,
                color = Color(0xFF211306),
                shadow = Shadow(
                    color = Color(0xE6080402),
                    offset = Offset(0f, 5f),
                    blurRadius = 12f
                )
            )
        )
        // Brushed antique gold metallic face
        Text(
            text = text,
            textAlign = textAlign,
            style = TextStyle(
                fontFamily = PlayfairDisplayFont,
                fontWeight = FontWeight.Black,
                fontSize = fontSize,
                lineHeight = lineHeight,
                letterSpacing = 1.6.sp,
                brush = goldBrush
            )
        )
    }
}

/**
 * Cohesive antique brass-trimmed collector card used across Setup, Arena, Rankings, and Vault/Badges.
 * Adapts to each Era's surface color while unifying the entire app with the custom brass medallion feel.
 */
@Composable
fun BrassPlaqueCard(
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val eraStyle = LocalEraStyle.current
    val shape = RoundedCornerShape((eraStyle.cardCornerRadius + 4.dp).coerceAtLeast(10.dp))
    val borderBrush = if (emphasized) {
        Brush.linearGradient(
            listOf(AntiqueBrassLight, AntiqueBrassMid, AntiqueBrassDeep, AntiqueBrassLight)
        )
    } else {
        Brush.linearGradient(
            listOf(
                AntiqueBrassMid.copy(alpha = 0.72f),
                AntiqueBrassDeep.copy(alpha = 0.55f),
                AntiqueBrassLight.copy(alpha = 0.65f)
            )
        )
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(if (emphasized) 2.dp else 1.3.dp, borderBrush),
        shadowElevation = if (emphasized) 6.dp else 3.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Compact, fixed-height vintage brass audio player with Skip / Replay controls.
 * Height stays strictly constant (54.dp) whether playing, loading, or stopped so
 * surrounding UI elements never shift vertically when audio starts or finishes.
 */
@Composable
fun VintageAudioStatusBar(
    label: String,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: Float,
    onSkip: (() -> Unit)? = null,
    skipText: String = "Skip",
    onReplay: (() -> Unit)? = null,
    skipButtonTag: String? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val borderBrush = Brush.linearGradient(listOf(AntiqueBrassLight, AntiqueBrassDeep, AntiqueBrassMid))

    Surface(
        shape = shape,
        color = AntiqueSmokedPlate,
        border = BorderStroke(1.2.dp, borderBrush),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Audio playback",
                        tint = if (isPlaying || isLoading) AntiqueBrassLight else AntiqueBrassMid,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isLoading) "Loading clip..." else label,
                        fontFamily = PlusJakartaSansFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = AntiqueParchment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                when {
                    (isPlaying || isLoading) && onSkip != null -> {
                        Surface(
                            onClick = onSkip,
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF2E2012),
                            border = BorderStroke(1.dp, AntiqueBrassMid),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = skipText,
                                    fontFamily = PlusJakartaSansFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = AntiqueBrassLight
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = skipText,
                                    tint = AntiqueBrassLight,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    !isPlaying && !isLoading && onReplay != null -> {
                        Surface(
                            onClick = onReplay,
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF2E2012),
                            border = BorderStroke(1.dp, AntiqueBrassMid),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Replay,
                                    contentDescription = "Replay clip",
                                    tint = AntiqueBrassLight,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Replay",
                                    fontFamily = PlusJakartaSansFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = AntiqueBrassLight
                                )
                            }
                        }
                    }
                }
            }

            // Always reserve the 3.dp bottom rail so height NEVER shifts between playing and idle
            LinearProgressIndicator(
                progress = {
                    when {
                        isLoading -> 0.12f
                        isPlaying -> progress.coerceIn(0f, 1f)
                        else -> 0f
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = AntiqueBrassLight,
                trackColor = if (isPlaying || isLoading) {
                    AntiqueBrassDeep.copy(alpha = 0.40f)
                } else {
                    AntiqueBrassDeep.copy(alpha = 0.16f)
                }
            )
        }
    }
}

/**
 * Ornamental antique brass divider hairline with a central diamond stud.
 */
@Composable
fun BrassOrnamentDivider(
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, AntiqueBrassMid, Color.Transparent)
            ),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.2.dp.toPx()
        )
        drawCircle(
            color = AntiqueBrassLight,
            radius = 3.dp.toPx(),
            center = Offset(midX, midY)
        )
    }
}
