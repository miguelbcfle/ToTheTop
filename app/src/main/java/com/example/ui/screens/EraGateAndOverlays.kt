package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.AudioPlaybackState
import com.example.data.BeatlesCatalogData
import com.example.domain.AudioSlotCatalog
import com.example.domain.BadgeCategory
import com.example.domain.BadgeEvent
import com.example.domain.BadgeId
import com.example.domain.BeatlesTriviaBank
import com.example.domain.RankingEngine
import com.example.domain.formatAudioWindow
import com.example.model.BeatlesEra
import com.example.ui.components.AntiqueBrassButton
import com.example.ui.components.AntiqueBrassSecondaryButton
import com.example.ui.components.BadgeEmblemArt
import com.example.ui.components.BrassOrnamentDivider
import com.example.ui.components.EngravedBrassTitle
import com.example.ui.components.EraBackdropCanvas
import com.example.ui.components.VintageAudioStatusBar
import com.example.ui.theme.AntiqueBrassDeep
import com.example.ui.theme.AntiqueBrassLight
import com.example.ui.theme.AntiqueBrassMid
import com.example.ui.theme.AntiqueBronzeRim
import com.example.ui.theme.AntiqueParchment
import com.example.ui.theme.AntiqueSmokedPlate
import com.example.ui.theme.NowhereAcidGreen
import com.example.ui.theme.NowhereCreamInk
import com.example.ui.theme.NowhereElectricLime
import com.example.ui.theme.NowhereSeaGreenDeep
import com.example.ui.theme.NowhereSeaGreenSurface
import com.example.ui.theme.NowhereSubYellow
import com.example.ui.theme.NowhereTangerinePop
import com.example.ui.theme.NowhereVoidBlack
import com.example.ui.theme.PlayfairDisplayFont
import com.example.ui.theme.PlusJakartaSansFont
import com.example.ui.theme.TopOfTheSlideTheme
import com.example.util.BadgeCardExporter
import com.example.viewmodel.GameOverlayEvent
import com.example.viewmodel.VaultPromptStage
import com.example.viewmodel.VaultRequestSource
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class BadgeVisualTheme {
    GOLD_SUNBURST,
    CRIMSON_SHATTER,
    MIDNIGHT_VAULT
}

private data class BadgeFramePalette(
    val theme: BadgeVisualTheme,
    val cardBg: Color,
    val innerBoxBg: Color,
    val pillBg: Color,
    val borderColors: List<Color>,
    val accentBright: Color,
    val accentMid: Color,
    val icon: ImageVector
)

private fun badgeFramePaletteFor(category: BadgeCategory): BadgeFramePalette = when (category) {
    BadgeCategory.STREAK_BREAKER_POOL -> BadgeFramePalette(
        theme = BadgeVisualTheme.CRIMSON_SHATTER,
        cardBg = Color(0xFF1F090E),
        innerBoxBg = Color(0xFF2E0F16),
        pillBg = Color(0xFF47121C),
        borderColors = listOf(Color(0xFFFF7A7A), Color(0xFFC93B47), AntiqueBrassMid, Color(0xFFFF7A7A)),
        accentBright = Color(0xFFFF8F8F),
        accentMid = Color(0xFFD64550),
        icon = Icons.Default.Bolt
    )
    BadgeCategory.NOWHERE_LAND_VAULT_POOL -> BadgeFramePalette(
        theme = BadgeVisualTheme.MIDNIGHT_VAULT,
        cardBg = Color(0xFF0B1426),
        innerBoxBg = Color(0xFF13223D),
        pillBg = Color(0xFF1B3054),
        borderColors = listOf(Color(0xFF9AC2FF), Color(0xFF4B74B2), AntiqueBrassLight, Color(0xFF9AC2FF)),
        accentBright = Color(0xFFAAD0FF),
        accentMid = Color(0xFF5D89C8),
        icon = Icons.Default.Lock
    )
    else -> BadgeFramePalette(
        theme = BadgeVisualTheme.GOLD_SUNBURST,
        cardBg = Color(0xFF1B130B),
        innerBoxBg = Color(0xFF291D11),
        pillBg = AntiqueBronzeRim,
        borderColors = listOf(AntiqueBrassLight, AntiqueBrassMid, AntiqueBrassDeep, AntiqueBrassLight),
        accentBright = AntiqueBrassLight,
        accentMid = AntiqueBrassMid,
        icon = Icons.Default.EmojiEvents
    )
}

internal fun buildBadgeContextHeader(badgeEvent: BadgeEvent): Pair<String, String> {
    val song = badgeEvent.songTitle
    val defeated = badgeEvent.defeatedSongTitle
    return when (badgeEvent.badge.category) {
        BadgeCategory.STREAK_BREAKER_POOL -> {
            val detail = if (!song.isNullOrBlank() && !defeated.isNullOrBlank()) {
                "\"$song\" just ended \"$defeated\"'s ${badgeEvent.streakCount}-win streak!"
            } else {
                "A winning streak just got knocked off the top!"
            }
            "STREAK BROKEN!" to detail
        }
        BadgeCategory.NOWHERE_LAND_VAULT_POOL -> {
            val detail = if (!song.isNullOrBlank()) {
                "\"$song\" is now locked safely in your Nowhere Land Vault!"
            } else {
                "Legend rescued into the Nowhere Land Vault!"
            }
            "NOWHERE LAND VAULT SAVED" to detail
        }
        BadgeCategory.TWENTY_WIN_PEAK -> {
            val detail = if (!song.isNullOrBlank()) {
                "\"$song\" just reached 20 straight wins — Top of the Slide!"
            } else {
                "20 consecutive victories — absolute board dominance!"
            }
            "20-WIN PEAK ACHIEVED!" to detail
        }
        else -> {
            val streakNum = badgeEvent.streakCount.takeIf { it > 0 } ?: when (badgeEvent.badge.category) {
                BadgeCategory.FOUR_WIN_POOL -> 4
                BadgeCategory.TEN_WIN_POOL -> 10
                BadgeCategory.FIFTEEN_WIN_POOL -> 15
                else -> 4
            }
            val detail = if (!song.isNullOrBlank()) {
                "\"$song\" just hit $streakNum wins in a row!"
            } else {
                "$streakNum consecutive wins and counting!"
            }
            "$streakNum-WIN STREAK!" to detail
        }
    }
}

/**
 * Full-screen moving-card Era transition stage supporting:
 * 1. Era Complete Card (announcing the finished Era + option to Open the Vault into the next Era)
 * 2. New Era Entrance Card (sweeping UP in front as the completed card slides DOWN behind)
 * 3. Surprise Hidden Era 6: Nowhere Land (surreal Yellow Submarine entrance card!)
 */
@Composable
fun EraTransitionStageScreen(
    event: GameOverlayEvent,
    currentVaultSongIds: List<String>,
    audioState: AudioPlaybackState,
    onOpenVaultForNextEra: () -> Unit,
    onAdvanceToNextEra: () -> Unit,
    onReplayEraAudio: (BeatlesEra) -> Unit,
    onEnterEra: (BeatlesEra) -> Unit,
    onReplayNowhereLandAudio: () -> Unit,
    onEnterNowhereLandEra6: () -> Unit
) {
    val isNowhereLandEra6 = event is GameOverlayEvent.NowhereLandSurpriseEraGate
    val activeEra = when (event) {
        is GameOverlayEvent.EraComplete -> event.completedEra
        is GameOverlayEvent.EraGate -> event.era
        else -> BeatlesEra.ERA_3_PSYCHEDELIC
    }

    TopOfTheSlideTheme(era = activeEra, isNowhereLandEra6 = isNowhereLandEra6) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                EraBackdropCanvas(
                    era = activeEra,
                    fullGateHero = true,
                    isNowhereLandEra6 = isNowhereLandEra6
                )

                AnimatedContent(
                    targetState = event,
                    transitionSpec = {
                        val enter = slideInVertically(
                            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                            initialOffsetY = { fullHeight -> (fullHeight * 0.72f).toInt() }
                        ) + scaleIn(
                            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                            initialScale = 1.04f
                        ) + fadeIn(tween(280))

                        val exit = slideOutVertically(
                            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                            targetOffsetY = { fullHeight -> (fullHeight * 0.38f).toInt() }
                        ) + scaleOut(
                            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                            targetScale = 0.90f
                        ) + fadeOut(tween(340))

                        (enter togetherWith exit).apply {
                            targetContentZIndex = 2f
                        }
                    },
                    contentKey = { item ->
                        when (item) {
                            is GameOverlayEvent.EraComplete -> "era_complete_${item.completedEra.number}"
                            is GameOverlayEvent.EraGate -> "era_gate_${item.era.number}"
                            is GameOverlayEvent.NowhereLandSurpriseEraGate -> "era_6_nowhere_land"
                            else -> "other"
                        }
                    },
                    label = "era_moving_card_stage",
                    modifier = Modifier.fillMaxSize()
                ) { target ->
                    when (target) {
                        is GameOverlayEvent.EraComplete -> EraCompleteCardView(
                            event = target,
                            currentVaultSongIds = currentVaultSongIds,
                            onOpenVaultForNextEra = onOpenVaultForNextEra,
                            onAdvanceToNextEra = onAdvanceToNextEra
                        )
                        is GameOverlayEvent.EraGate -> EraGateCardView(
                            era = target.era,
                            audioState = audioState,
                            onReplayAudio = { onReplayEraAudio(target.era) },
                            onEnterEra = { onEnterEra(target.era) }
                        )
                        is GameOverlayEvent.NowhereLandSurpriseEraGate -> NowhereLandSurpriseEraCardView(
                            event = target,
                            audioState = audioState,
                            onReplayAudio = onReplayNowhereLandAudio,
                            onEnterNowhereLand = onEnterNowhereLandEra6
                        )
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun EraCompleteCardView(
    event: GameOverlayEvent.EraComplete,
    currentVaultSongIds: List<String>,
    onOpenVaultForNextEra: () -> Unit,
    onAdvanceToNextEra: () -> Unit
) {
    val vaultedSongs = remember(currentVaultSongIds) {
        currentVaultSongIds.mapNotNull { BeatlesCatalogData.findById(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF218110B),
            border = BorderStroke(
                2.5.dp,
                Brush.linearGradient(listOf(AntiqueBrassLight, AntiqueBrassMid, AntiqueBrassDeep, AntiqueBrassLight))
            ),
            shadowElevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 490.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AntiqueBronzeRim,
                    border = BorderStroke(1.2.dp, AntiqueBrassLight)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AntiqueBrassLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PHASE ${event.completedEra.number} COMPLETE · ${event.completedEra.years}",
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 1.0.sp,
                            color = AntiqueBrassLight
                        )
                    }
                }

                val isEra5Finale = event.isLeadingToNowhereLand || event.nextEra == null

                EngravedBrassTitle(
                    text = "${event.completedEra.title.uppercase()}\nCOMPLETE!",
                    fontSize = 28.sp,
                    lineHeight = 33.sp
                )

                Text(
                    text = if (isEra5Finale) {
                        "You are leaving Phase 5 — ${event.completedEra.title} (${event.completedComparisons} battles completed across all 5 Beatles eras)."
                    } else {
                        "You wrapped up Phase ${event.completedEra.number} (${event.completedComparisons} battles completed so far). Ready to flip the card and step into ${event.nextEra!!.title}?"
                    },
                    fontFamily = PlusJakartaSansFont,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = AntiqueParchment.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center
                )

                // End-of-Era Vault Release Panel (Eras 1–4 only; Era 5 keeps Vault intact for the surprise reveal)
                if (!isEra5Finale && event.nextEra != null && (vaultedSongs.isNotEmpty() || event.vaultOpenedForNextEra)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF0E1B33),
                        border = BorderStroke(1.5.dp, Color(0xFF7FAEEB)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (event.vaultOpenedForNextEra) Icons.Default.LockOpen else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFFAAD0FF),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (event.vaultOpenedForNextEra) {
                                        "VAULT OPENED FOR ERA ${event.nextEra.number}!"
                                    } else {
                                        "NOWHERE LAND VAULT · ${vaultedSongs.size}/${RankingEngine.MAX_VAULT_SLOTS} SAVED"
                                    },
                                    fontFamily = PlusJakartaSansFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.8.sp,
                                    color = Color(0xFFAAD0FF)
                                )
                            }

                            if (event.vaultOpenedForNextEra) {
                                Text(
                                    text = "${event.releasedSongCount} vaulted song${if (event.releasedSongCount == 1) "" else "s"} randomly placed into Era ${event.nextEra.number}. All 4 Vault slots are now free again!",
                                    fontFamily = PlusJakartaSansFont,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = AntiqueParchment.copy(alpha = 0.92f),
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                Text(
                                    text = vaultedSongs.joinToString(" · ") { it.title },
                                    fontFamily = PlayfairDisplayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = AntiqueParchment,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Open the Vault now to randomly shuffle these songs into Era ${event.nextEra.number} and free all 4 Vault slots.",
                                    fontFamily = PlusJakartaSansFont,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = Color(0xFFD2E5FF),
                                    textAlign = TextAlign.Center
                                )
                                AntiqueBrassSecondaryButton(
                                    text = "OPEN VAULT INTO ERA ${event.nextEra.number}",
                                    icon = Icons.Default.LockOpen,
                                    onClick = onOpenVaultForNextEra,
                                    height = 48.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("era_complete_open_vault_button")
                                )
                            }
                        }
                    }
                }

                BrassOrnamentDivider()

                if (!isEra5Finale && event.nextEra != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF241A11),
                        border = BorderStroke(1.dp, AntiqueBrassMid.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "UP NEXT · PHASE ${event.nextEra.number} OF 5",
                                fontFamily = PlusJakartaSansFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.9.sp,
                                color = AntiqueBrassMid
                            )
                            Text(
                                text = event.nextEra.title,
                                fontFamily = PlayfairDisplayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = AntiqueBrassLight,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${event.nextEra.years} · ${event.nextEra.subtitle}",
                                fontFamily = PlusJakartaSansFont,
                                fontSize = 12.sp,
                                color = AntiqueParchment.copy(alpha = 0.80f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                AntiqueBrassButton(
                    text = if (isEra5Finale) "THE END?..." else "GO TO ERA ${event.nextEra!!.number}",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = onAdvanceToNextEra,
                    height = 56.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("era_complete_next_button")
                )
            }
        }
    }
}

/**
 * Weird & psychedelic Yellow Submarine Surprise Entrance Card for Hidden Era 6: Nowhere Land.
 * Always triggers after Era 5 ends — releases any remaining vaulted songs alongside the
 * highest-scoring contenders to settle the final Top 25 order (with no badges, streaks, or Vault).
 */
@Composable
private fun NowhereLandSurpriseEraCardView(
    event: GameOverlayEvent.NowhereLandSurpriseEraGate,
    audioState: AudioPlaybackState,
    onReplayAudio: () -> Unit,
    onEnterNowhereLand: () -> Unit
) {
    val isPlayingAnthem = audioState.activeSlotKey == AudioSlotCatalog.ERA_6_NOWHERE_LAND_KEY && audioState.isPlaying
    val isLoadingAnthem = audioState.activeSlotKey == AudioSlotCatalog.ERA_6_NOWHERE_LAND_KEY && audioState.isLoading
    val hasVaultedSongs = event.releasedVaultSongTitles.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = NowhereSeaGreenDeep.copy(alpha = 0.92f),
            border = BorderStroke(
                3.dp,
                Brush.linearGradient(
                    listOf(NowhereSubYellow, NowhereAcidGreen, NowhereElectricLime, NowhereTangerinePop, NowhereSubYellow)
                )
            ),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = NowhereSubYellow,
                    border = BorderStroke(2.dp, NowhereVoidBlack)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = NowhereVoidBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SURPRISE! HIDDEN ERA 6 UNLOCKED",
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            letterSpacing = 1.1.sp,
                            color = NowhereVoidBlack
                        )
                    }
                }

                Text(
                    text = "NOWHERE LAND",
                    fontFamily = PlayfairDisplayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    color = NowhereSubYellow,
                    textAlign = TextAlign.Center
                )

                val matchCount = (event.totalTopContenders - 1).coerceAtLeast(1)

                Text(
                    text = if (hasVaultedSongs) {
                        "Surprise! You've entered Nowhere Land! Your vaulted songs and top contenders are stepping into $matchCount final matches to organize your Top 10."
                    } else {
                        "Surprise! Welcome to Nowhere Land — $matchCount final matches with your highest-scoring songs to define your definitive Top 10!"
                    },
                    fontFamily = PlusJakartaSansFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = NowhereCreamInk,
                    textAlign = TextAlign.Center
                )

                if (hasVaultedSongs) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = NowhereSeaGreenSurface,
                        border = BorderStroke(1.5.dp, NowhereAcidGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "RELEASED FROM THE VAULT INTO ERA 6",
                                fontFamily = PlusJakartaSansFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                letterSpacing = 0.9.sp,
                                color = NowhereElectricLime
                            )
                            Text(
                                text = event.releasedVaultSongTitles.joinToString("  •  "),
                                fontFamily = PlayfairDisplayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = NowhereSubYellow,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Pure Finale Rules Banner — Explicitly announces NO VAULT + NO BADGES + 10 MATCHES FOR TOP 10
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1A252E),
                    border = BorderStroke(1.5.dp, NowhereSubYellow.copy(alpha = 0.90f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "NO VAULT IN NOWHERE LAND · $matchCount MATCHES FOR TOP 10",
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.9.sp,
                            color = NowhereSubYellow,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "There is no Vault here — no badges, no win streaks, no streak breakers. Just $matchCount pure head-to-head matchups to lock in your Top 10.",
                            fontFamily = PlusJakartaSansFont,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = NowhereCreamInk.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                VintageAudioStatusBar(
                    label = if (isPlayingAnthem) "Now Playing · Nowhere Man" else "Nowhere Man (10s)",
                    isPlaying = isPlayingAnthem,
                    isLoading = isLoadingAnthem,
                    progress = audioState.progress,
                    onSkip = onEnterNowhereLand,
                    skipText = "Skip",
                    onReplay = onReplayAudio,
                    modifier = Modifier.testTag("nowhere_land_skip_audio_button")
                )

                Button(
                    onClick = onEnterNowhereLand,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NowhereSubYellow,
                        contentColor = NowhereVoidBlack
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("nowhere_land_enter_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ENTER NOWHERE LAND",
                        fontFamily = PlusJakartaSansFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 1.0.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun EraGateCardView(
    era: BeatlesEra,
    audioState: AudioPlaybackState,
    onReplayAudio: () -> Unit,
    onEnterEra: () -> Unit
) {
    val isLightPoster = era == BeatlesEra.ERA_4_WHITE_ALBUM
    val subtitleColor = if (isLightPoster) Color(0xFF3A3530) else AntiqueParchment.copy(alpha = 0.92f)
    val isPlayingEraTrack = audioState.activeSlotKey == era.audioSlotKey && audioState.isPlaying
    val isLoadingEraTrack = audioState.activeSlotKey == era.audioSlotKey && audioState.isLoading
    val durationLabel = "${(era.gateDurationMs / 1000L)}s"
    val windowLabel = formatAudioWindow(era.gateStartMs, era.gateDurationMs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isLightPoster) Color(0xEAF5F3ED) else Color(0xDF16100A),
            border = BorderStroke(
                2.5.dp,
                Brush.linearGradient(listOf(AntiqueBrassLight, AntiqueBrassMid, AntiqueBrassDeep, AntiqueBrassLight))
            ),
            shadowElevation = 22.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AntiqueSmokedPlate,
                    border = BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(AntiqueBrassLight, AntiqueBrassDeep, AntiqueBrassMid))
                    )
                ) {
                    Text(
                        text = "PHASE ${era.number} OF 5  ·  ${era.years}",
                        fontFamily = PlusJakartaSansFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.1.sp,
                        color = AntiqueBrassLight,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                if (era == BeatlesEra.ERA_4_WHITE_ALBUM) {
                    Text(
                        text = "No. 0000004",
                        style = MaterialTheme.typography.labelMedium,
                        color = subtitleColor
                    )
                }

                if (isLightPoster) {
                    Text(
                        text = era.title,
                        style = MaterialTheme.typography.displayLarge,
                        textAlign = TextAlign.Center,
                        color = Color(0xFF141414)
                    )
                } else {
                    EngravedBrassTitle(
                        text = era.title.uppercase(),
                        fontSize = 32.sp,
                        lineHeight = 36.sp
                    )
                }

                Text(
                    text = era.subtitle,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    color = subtitleColor
                )

                // Single sleek fixed-height Era track player (no redundant static track card above it!)
                VintageAudioStatusBar(
                    label = "${era.gateSongTitle} ($windowLabel)",
                    isPlaying = isPlayingEraTrack,
                    isLoading = isLoadingEraTrack,
                    progress = audioState.progress,
                    onSkip = onEnterEra,
                    skipText = "Skip",
                    onReplay = onReplayAudio,
                    modifier = Modifier.testTag("era_gate_skip_button")
                )

                AntiqueBrassButton(
                    text = "START ERA ${era.number}",
                    icon = Icons.Default.PlayArrow,
                    onClick = onEnterEra,
                    height = 58.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("era_gate_start_button")
                )
            }
        }
    }
}

/**
 * Distinct category-themed badge showcase for all 22 user-provided engraved brass medallions:
 * - Streak Badges: Gold Sunburst frame
 * - Streak Breaker Badges: Crimson Shatter frame
 * - Nowhere Land Vault Badges: Midnight Vault safe frame
 * Shows clear event context ABOVE the medallion, places the celebration phrase directly BELOW
 * the medallion (no redundant badge title, no JSON viewer), and offers Download + Share actions.
 */
@Composable
fun BadgeCelebrationDialog(
    badgeEvent: BadgeEvent,
    extraNote: String?,
    audioState: AudioPlaybackState,
    canSaveDefeatedToVault: Boolean = false,
    vaultSlotCount: Int = 0,
    onSaveDefeatedToVault: ((String, Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = remember(badgeEvent.badge.category) { badgeFramePaletteFor(badgeEvent.badge.category) }
    val (headerBadgeText, contextLine) = remember(badgeEvent) { buildBadgeContextHeader(badgeEvent) }

    val isPlayingSample = audioState.activeSlotKey == badgeEvent.badge.audioSlotKey && audioState.isPlaying
    val isLoadingSample = audioState.activeSlotKey == badgeEvent.badge.audioSlotKey && audioState.isLoading
    var exportFeedback by remember(badgeEvent.badge.id) { mutableStateOf<String?>(null) }
    var isExportingCard by remember(badgeEvent.badge.id) { mutableStateOf(false) }

    val scaleAnim = remember(badgeEvent.badge) { Animatable(0.68f) }
    LaunchedEffect(badgeEvent.badge) {
        scaleAnim.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.cardBg,
            border = BorderStroke(2.5.dp, Brush.linearGradient(palette.borderColors)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Context Pill & What-Just-Happened text ABOVE the medallion
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.pillBg,
                    border = BorderStroke(1.2.dp, palette.accentBright)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = palette.icon,
                            contentDescription = null,
                            tint = palette.accentBright,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = headerBadgeText,
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 1.0.sp,
                            color = palette.accentBright
                        )
                    }
                }

                Text(
                    text = contextLine,
                    fontFamily = PlusJakartaSansFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    color = AntiqueParchment.copy(alpha = 0.94f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                // Hero Medallion with Category-Distinct Animated Backdrop
                CategoryBadgeStage(
                    badge = badgeEvent.badge,
                    palette = palette,
                    scale = scaleAnim.value
                )

                // Celebration Phrase directly beneath the medallion (NO redundant badge name!)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.innerBoxBg,
                    border = BorderStroke(1.2.dp, palette.accentMid.copy(alpha = 0.85f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"${badgeEvent.phrase}\"",
                        fontFamily = PlayfairDisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 25.sp,
                        color = AntiqueParchment,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }

                if (!extraNote.isNullOrBlank() && badgeEvent.badge.category != BadgeCategory.NOWHERE_LAND_VAULT_POOL) {
                    Text(
                        text = extraNote,
                        fontFamily = PlusJakartaSansFont,
                        fontSize = 12.sp,
                        color = AntiqueParchment.copy(alpha = 0.80f),
                        textAlign = TextAlign.Center
                    )
                }

                VintageAudioStatusBar(
                    label = if (isPlayingSample) {
                        "Playing ${badgeEvent.badge.sampleWindowLabel} · ${badgeEvent.badge.previewSongTitle}"
                    } else {
                        "${badgeEvent.badge.sampleWindowLabel} · ${badgeEvent.badge.previewSongTitle}"
                    },
                    isPlaying = isPlayingSample,
                    isLoading = isLoadingSample,
                    progress = audioState.progress,
                    onSkip = onDismiss,
                    skipText = "Skip"
                )

                // Share & Download Vintage Collector Card Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AntiqueBrassSecondaryButton(
                        text = "Download",
                        icon = Icons.Default.Download,
                        enabled = !isExportingCard,
                        onClick = {
                            scope.launch {
                                isExportingCard = true
                                val res = BadgeCardExporter.downloadBadgeCard(
                                    context = context,
                                    badge = badgeEvent.badge,
                                    contextHeader = headerBadgeText,
                                    songLine = contextLine
                                )
                                exportFeedback = res.fold(
                                    onSuccess = { it },
                                    onFailure = { it.localizedMessage ?: "Could not save badge card." }
                                )
                                isExportingCard = false
                            }
                        },
                        height = 46.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("download_badge_button")
                    )
                    AntiqueBrassSecondaryButton(
                        text = "Share",
                        icon = Icons.Default.Share,
                        enabled = !isExportingCard,
                        onClick = {
                            scope.launch {
                                isExportingCard = true
                                val res = BadgeCardExporter.shareBadgeCard(
                                    context = context,
                                    badge = badgeEvent.badge,
                                    contextHeader = headerBadgeText,
                                    songLine = contextLine
                                )
                                res.onFailure {
                                    exportFeedback = it.localizedMessage ?: "Could not share badge card."
                                }
                                isExportingCard = false
                            }
                        },
                        height = 46.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_badge_button")
                    )
                }

                if (!exportFeedback.isNullOrBlank()) {
                    Text(
                        text = exportFeedback!!,
                        fontFamily = PlusJakartaSansFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = palette.accentBright,
                        textAlign = TextAlign.Center
                    )
                }

                // Redesigned Vault Access on ANY Streak Breaker Card (Eras 1–5)
                val defeatedId = badgeEvent.defeatedSongId
                if (badgeEvent.badge.category == BadgeCategory.STREAK_BREAKER_POOL &&
                    canSaveDefeatedToVault &&
                    !defeatedId.isNullOrBlank() &&
                    onSaveDefeatedToVault != null
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0E1D38),
                        border = BorderStroke(1.5.dp, Color(0xFF8AB8F2)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSaveDefeatedToVault(defeatedId, badgeEvent.streakCount) }
                            .testTag("streak_breaker_save_vault_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color(0xFFAAD0FF),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SAVE \"${badgeEvent.defeatedSongTitle ?: "SONG"}\" TO VAULT ($vaultSlotCount/${RankingEngine.MAX_VAULT_SLOTS})",
                                fontFamily = PlusJakartaSansFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                letterSpacing = 0.5.sp,
                                color = Color(0xFFD6E9FF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                AntiqueBrassButton(
                    text = "CONTINUE",
                    onClick = onDismiss,
                    height = 54.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dismiss_badge_button")
                )
            }
        }
    }
}

@Composable
private fun CategoryBadgeStage(
    badge: BadgeId,
    palette: BadgeFramePalette,
    scale: Float
) {
    val transition = rememberInfiniteTransition(label = "badge_backdrop_motion")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "backdrop_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "backdrop_pulse"
    )

    val isVaultMedallion = palette.theme == BadgeVisualTheme.MIDNIGHT_VAULT
    val containerSize = if (isVaultMedallion) 288.dp else 264.dp
    val medallionSize = if (isVaultMedallion) 268.dp else 244.dp

    Box(
        modifier = Modifier.size(containerSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.50f

            // Base radial glow tuned to category palette
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentBright.copy(alpha = 0.34f * pulse),
                        palette.accentMid.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            when (palette.theme) {
                BadgeVisualTheme.GOLD_SUNBURST -> {
                    val rayCount = 14
                    for (i in 0 until rayCount) {
                        val rad = ((angle + i * (360f / rayCount)) * PI / 180.0).toFloat()
                        val end = Offset(
                            x = center.x + cos(rad) * maxR * 0.98f,
                            y = center.y + sin(rad) * maxR * 0.98f
                        )
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(AntiqueBrassLight.copy(alpha = 0.32f), Color.Transparent),
                                start = center,
                                end = end
                            ),
                            start = center,
                            end = end,
                            strokeWidth = 4.dp.toPx()
                        )
                    }
                }
                BadgeVisualTheme.CRIMSON_SHATTER -> {
                    // Dramatic angular shatter burst spikes behind Streak Breaker medallions
                    val spikes = 16
                    for (i in 0 until spikes) {
                        val baseRad = ((i * (360f / spikes)) * PI / 180.0).toFloat()
                        val outerR = if (i % 2 == 0) maxR * 0.98f * pulse else maxR * 0.78f
                        val spread = 0.09f
                        val p = Path().apply {
                            moveTo(center.x + cos(baseRad) * maxR * 0.30f, center.y + sin(baseRad) * maxR * 0.30f)
                            lineTo(center.x + cos(baseRad - spread) * outerR, center.y + sin(baseRad - spread) * outerR)
                            lineTo(center.x + cos(baseRad + spread) * (outerR * 0.92f), center.y + sin(baseRad + spread) * (outerR * 0.92f))
                            close()
                        }
                        drawPath(
                            path = p,
                            color = palette.accentMid.copy(alpha = if (i % 2 == 0) 0.42f else 0.25f)
                        )
                    }
                }
                BadgeVisualTheme.MIDNIGHT_VAULT -> {
                    // Rotating steel & brass safe-dial lock rings behind Vault medallions
                    drawCircle(
                        color = palette.accentBright.copy(alpha = 0.32f),
                        radius = maxR * 0.86f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = AntiqueBrassLight.copy(alpha = 0.26f),
                        radius = maxR * 0.94f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    val ticks = 24
                    for (i in 0 until ticks) {
                        val rad = ((angle * 0.4f + i * (360f / ticks)) * PI / 180.0).toFloat()
                        val r0 = maxR * 0.86f
                        val r1 = if (i % 3 == 0) maxR * 0.95f else maxR * 0.90f
                        drawLine(
                            color = if (i % 3 == 0) AntiqueBrassLight.copy(alpha = 0.55f) else palette.accentBright.copy(alpha = 0.38f),
                            start = Offset(center.x + cos(rad) * r0, center.y + sin(rad) * r0),
                            end = Offset(center.x + cos(rad) * r1, center.y + sin(rad) * r1),
                            strokeWidth = if (i % 3 == 0) 2.5.dp.toPx() else 1.5.dp.toPx()
                        )
                    }
                }
            }
        }

        BadgeEmblemArt(
            badge = badge,
            size = medallionSize,
            showAura = false,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        )
    }
}

/**
 * Midnight Vault Trivia Gate dialog accessible from any matchup card or Streak Breaker card.
 * To open the Vault and save a song for later, the player MUST answer a Beatles trivia question
 * correctly; otherwise the Vault stays sealed and the song stays in the match or loses its place.
 */
@Composable
fun NowhereLandVaultDialog(
    prompt: GameOverlayEvent.NowhereLandVaultPrompt,
    currentVaultSongIds: List<String>,
    audioState: AudioPlaybackState,
    onDeleteVaultSlotBeforeTrivia: (String) -> Unit,
    onSubmitAnswer: (Int) -> Unit,
    onReplaceVaultSlot: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = remember { badgeFramePaletteFor(BadgeCategory.NOWHERE_LAND_VAULT_POOL) }
    val isPlayingClip = audioState.activeSlotKey == prompt.variant.audioSlotKey && audioState.isPlaying
    val isLoadingClip = audioState.activeSlotKey == prompt.variant.audioSlotKey && audioState.isLoading

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.cardBg,
            border = BorderStroke(2.5.dp, Brush.linearGradient(palette.borderColors)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 480.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.pillBg,
                    border = BorderStroke(1.2.dp, palette.accentBright)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = palette.accentBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "NOWHERE LAND VAULT · ${currentVaultSongIds.size}/${RankingEngine.MAX_VAULT_SLOTS} SLOTS",
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            color = palette.accentBright
                        )
                    }
                }

                val declineActionText = if (prompt.source == VaultRequestSource.ACTIVE_MATCHUP) {
                    "Keep in Match Instead"
                } else {
                    "Let Streak Breaker Stand"
                }

                when (prompt.stage) {
                    VaultPromptStage.FULL_VAULT_PRECHECK -> {
                        EngravedBrassTitle(
                            text = "THE VAULT IS FULL",
                            fontSize = 24.sp,
                            lineHeight = 28.sp
                        )
                        Text(
                            text = if (prompt.source == VaultRequestSource.ACTIVE_MATCHUP) {
                                "All 4 Vault slots are full. Delete a song below to open a slot before entering the Vault for \"${prompt.candidateSong.title}\", or keep it in this match."
                            } else {
                                "All 4 Vault slots are full. Delete a song below to open a slot before trying to rescue \"${prompt.candidateSong.title}\", or let the Streak Breaker stand."
                            },
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = AntiqueParchment.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center
                        )

                        currentVaultSongIds.forEachIndexed { slotIdx, savedId ->
                            val savedSong = BeatlesCatalogData.findById(savedId)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.innerBoxBg,
                                border = BorderStroke(1.2.dp, palette.accentMid.copy(alpha = 0.75f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = savedSong?.title ?: savedId,
                                            fontFamily = PlusJakartaSansFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = AntiqueParchment
                                        )
                                        Text(
                                            text = savedSong?.album ?: "",
                                            fontFamily = PlusJakartaSansFont,
                                            fontSize = 12.sp,
                                            color = palette.accentBright.copy(alpha = 0.80f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AntiqueBrassSecondaryButton(
                                        text = "Delete",
                                        icon = Icons.Default.Delete,
                                        onClick = { onDeleteVaultSlotBeforeTrivia(savedId) },
                                        height = 48.dp,
                                        modifier = Modifier.testTag("full_vault_delete_slot_$slotIdx")
                                    )
                                }
                            }
                        }

                        AntiqueBrassButton(
                            text = declineActionText.uppercase(),
                            onClick = onClose,
                            height = 50.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_full_decline_button")
                        )
                    }

                    VaultPromptStage.TRIVIA_QUESTION -> {
                        val question = prompt.activeQuestion
                        Text(
                            text = if (prompt.source == VaultRequestSource.ACTIVE_MATCHUP) {
                                "Answer correctly to open the Vault & save \"${prompt.candidateSong.title}\" for later!"
                            } else {
                                "Answer correctly to open the Vault & rescue \"${prompt.candidateSong.title}\"!"
                            },
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            color = AntiqueParchment.copy(alpha = 0.94f),
                            textAlign = TextAlign.Center
                        )

                        // Bigger Vault medallion during trivia; NO audio plays until answered correctly!
                        BadgeEmblemArt(
                            badge = prompt.variant.pairedBadge,
                            size = 186.dp,
                            showAura = false
                        )

                        if (question != null) {
                            Text(
                                text = "BEATLES TRIVIA LOCK",
                                fontFamily = PlusJakartaSansFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                letterSpacing = 1.0.sp,
                                color = palette.accentBright
                            )
                            Text(
                                text = question.question,
                                fontFamily = PlayfairDisplayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                lineHeight = 24.sp,
                                color = AntiqueParchment,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            question.options.forEachIndexed { idx, option ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.innerBoxBg,
                                    border = BorderStroke(1.2.dp, palette.accentMid.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSubmitAnswer(idx) }
                                        .testTag("trivia_option_$idx")
                                ) {
                                    Text(
                                        text = "${('A' + idx)}. $option",
                                        fontFamily = PlusJakartaSansFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = AntiqueParchment,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                    )
                                }
                            }
                        }

                        TextButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("vault_decline_button")
                        ) {
                            Text(declineActionText, color = palette.accentBright)
                        }
                    }

                    VaultPromptStage.TRIVIA_WRONG -> {
                        val question = prompt.activeQuestion
                        EngravedBrassTitle(
                            text = "VAULT STAYS SEALED",
                            fontSize = 24.sp,
                            lineHeight = 28.sp
                        )
                        if (question != null) {
                            Text(
                                text = "Correct answer: ${question.options[question.correctIndex]}",
                                fontFamily = PlusJakartaSansFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.accentBright,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = question.funFact,
                                fontFamily = PlusJakartaSansFont,
                                fontSize = 13.sp,
                                color = AntiqueParchment.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF2B1319),
                            border = BorderStroke(1.dp, Color(0xFFD65A64)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (prompt.source == VaultRequestSource.ACTIVE_MATCHUP) {
                                    "The Vault did not open — \"${prompt.candidateSong.title}\" must remain in this match."
                                } else {
                                    "The Vault did not open — \"${prompt.candidateSong.title}\" loses its chance to enter the Vault."
                                },
                                fontFamily = PlusJakartaSansFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = Color(0xFFFFD6D9),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        AntiqueBrassButton(
                            text = if (prompt.source == VaultRequestSource.ACTIVE_MATCHUP) "Return to Match" else "Continue",
                            onClick = onClose,
                            height = 52.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_wrong_continue_button")
                        )
                    }

                    VaultPromptStage.CHOOSE_SLOT_REPLACEMENT -> {
                        if (prompt.allQuestionsExhausted) {
                            Surface(
                                color = palette.pillBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.accentBright),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = BeatlesTriviaBank.ALL_USED_MESSAGE,
                                    fontFamily = PlusJakartaSansFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = palette.accentBright,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        EngravedBrassTitle(
                            text = "VAULT OPEN! CHOOSE A SLOT",
                            fontSize = 22.sp,
                            lineHeight = 26.sp
                        )
                        VintageAudioStatusBar(
                            label = if (isPlayingClip) "Now Playing · ${prompt.variant.songTitle}" else "${prompt.variant.songTitle} (10s)",
                            isPlaying = isPlayingClip,
                            isLoading = isLoadingClip,
                            progress = audioState.progress,
                            onSkip = onClose,
                            skipText = "Cancel"
                        )
                        Text(
                            text = "All 4 Vault slots are full — choose which song to release back into the match pool so \"${prompt.candidateSong.title}\" can take its slot.",
                            fontFamily = PlusJakartaSansFont,
                            fontSize = 13.sp,
                            color = AntiqueParchment.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                        currentVaultSongIds.forEach { savedId ->
                            val savedSong = BeatlesCatalogData.findById(savedId)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.innerBoxBg,
                                border = BorderStroke(1.dp, palette.accentMid.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = savedSong?.title ?: savedId,
                                            fontFamily = PlusJakartaSansFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = AntiqueParchment
                                        )
                                        Text(
                                            text = savedSong?.album ?: "",
                                            fontFamily = PlusJakartaSansFont,
                                            fontSize = 12.sp,
                                            color = palette.accentBright.copy(alpha = 0.80f)
                                        )
                                    }
                                    AntiqueBrassSecondaryButton(
                                        text = "Replace",
                                        icon = Icons.Default.Delete,
                                        onClick = { onReplaceVaultSlot(savedId) },
                                        height = 42.dp
                                    )
                                }
                            }
                        }
                        TextButton(onClick = onClose) {
                            Text("Keep Current 4 Slots", color = palette.accentBright)
                        }
                    }
                }
            }
        }
    }
}
