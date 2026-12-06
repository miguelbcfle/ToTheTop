package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.BeatlesCatalogData
import com.example.domain.RankingEngine
import com.example.model.BeatlesEra
import com.example.model.CatalogSong
import com.example.model.RankingSession
import com.example.model.SongMediaInfo
import com.example.ui.components.AntiqueBrassButton
import com.example.ui.components.AntiqueBrassSecondaryButton
import com.example.ui.components.BrassPlaqueCard
import com.example.ui.components.NowhereLandVaultEmblem
import com.example.ui.theme.AntiqueBrassDeep
import com.example.ui.theme.AntiqueBrassLight
import com.example.ui.theme.AntiqueBrassMid
import com.example.ui.theme.AntiqueBronzeRim
import com.example.ui.theme.AntiqueParchment
import com.example.ui.theme.LocalEraStyle
import com.example.ui.theme.NowhereAcidGreen
import com.example.ui.theme.NowhereCreamInk
import com.example.ui.theme.NowhereElectricLime
import com.example.ui.theme.NowhereSeaGreenSurface
import com.example.ui.theme.NowhereSubYellow
import com.example.ui.theme.NowhereVoidBlack
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private enum class VoteTransitionMode {
    NONE,
    CHALLENGER_SLIDES_OVER_TOP,
    CHAMPION_RETAINS
}

@Composable
fun ArenaScreen(
    session: RankingSession,
    songMedia: Map<String, SongMediaInfo>,
    audioState: AudioPlaybackState,
    lastStatusBanner: String?,
    canUndo: Boolean,
    vaultLockedSongIdsForMatchup: Set<String>,
    onVote: (String) -> Unit,
    onRequestVaultSong: (String) -> Unit,
    onTogglePreview: (CatalogSong) -> Unit,
    onUndo: () -> Unit,
    onSetPhaseOverride: (Int) -> Unit,
    onDeleteVaultSong: (String) -> Unit,
    onOpenVaultTab: () -> Unit,
    onOpenRankingsTab: () -> Unit,
    onBackToSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val eraStyle = LocalEraStyle.current
    val isNowhereLandEra6 = session.inPlayoff && !session.completed
    val activeEra = session.activeEra
    val champion = BeatlesCatalogData.findById(session.currentChampionId)
    val challenger = BeatlesCatalogData.findById(session.currentChallengerId)
    var vaultExpanded by rememberSaveable(session.id) { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val voteAnimProgress = remember { Animatable(0f) }
    val challengerEnterAlpha = remember { Animatable(1f) }
    val challengerEnterOffsetY = remember { Animatable(0f) }
    var transitionMode by remember { mutableStateOf(VoteTransitionMode.NONE) }
    var isAnimatingVote by remember { mutableStateOf(false) }
    var lastRenderedChallengerId by remember(session.id) { mutableStateOf(session.currentChallengerId) }

    // Smoothly fade/lift in a newly drawn challenger (e.g. after Undo or Vault) without 1-frame flicker
    LaunchedEffect(session.currentChallengerId) {
        if (session.currentChallengerId != lastRenderedChallengerId) {
            lastRenderedChallengerId = session.currentChallengerId
            if (!isAnimatingVote) {
                voteAnimProgress.snapTo(0f)
                transitionMode = VoteTransitionMode.NONE
                challengerEnterAlpha.snapTo(0f)
                challengerEnterOffsetY.snapTo(18f)
                launch {
                    challengerEnterAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    challengerEnterOffsetY.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    fun triggerAnimatedVote(winnerId: String, isChallengerWinner: Boolean) {
        if (isAnimatingVote) return
        isAnimatingVote = true
        transitionMode = if (isChallengerWinner) {
            VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP
        } else {
            VoteTransitionMode.CHAMPION_RETAINS
        }
        coroutineScope.launch {
            voteAnimProgress.snapTo(0f)
            voteAnimProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (isChallengerWinner) 280 else 190,
                    easing = FastOutSlowInEasing
                )
            )
            // Hide bottom slot BEFORE swapping song IDs so the incoming card never flickers for 1 frame
            challengerEnterAlpha.snapTo(0f)
            challengerEnterOffsetY.snapTo(18f)
            onVote(winnerId)
            voteAnimProgress.snapTo(0f)
            transitionMode = VoteTransitionMode.NONE
            isAnimatingVote = false
            launch {
                challengerEnterAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            }
            launch {
                challengerEnterOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val era6TotalMatches = (minOf(RankingEngine.NOWHERE_LAND_TOP_ROSTER_SIZE, session.totalSongs) - 1).coerceAtLeast(1)
        val era6RemainingMatches = (session.remainingQueueIds.size + 1).coerceIn(1, era6TotalMatches)
        val era6CurrentMatch = (era6TotalMatches - era6RemainingMatches + 1).coerceIn(1, era6TotalMatches)

        // Top Era Header + Quick Actions (crisp dark header plate in Era 6 over vivid bright backdrops)
        Surface(
            shape = RoundedCornerShape(if (isNowhereLandEra6) 16.dp else 0.dp),
            color = if (isNowhereLandEra6) NowhereSeaGreenSurface.copy(alpha = 0.94f) else Color.Transparent,
            border = if (isNowhereLandEra6) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isNowhereLandEra6) 14.dp else 0.dp, vertical = if (isNowhereLandEra6) 8.dp else 0.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isNowhereLandEra6) {
                                "ERA 6 · NOWHERE LAND"
                            } else {
                                "PHASE ${activeEra.number} · ${activeEra.title.uppercase()}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isNowhereLandEra6 && activeEra == BeatlesEra.ERA_4_WHITE_ALBUM) {
                            val serial = (session.completedComparisons + 1).toString().padStart(7, '0')
                            Text(
                                text = "No. $serial",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = if (isNowhereLandEra6) {
                            "Match $era6CurrentMatch of $era6TotalMatches · Top 10 Finale"
                        } else {
                            "${session.completedComparisons} votes · ${session.remainingQueueIds.size} left in pool"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isNowhereLandEra6) NowhereCreamInk else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo && !isAnimatingVote,
                        modifier = Modifier.testTag("undo_vote_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo last vote",
                            tint = if (isNowhereLandEra6) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = onBackToSetup,
                        modifier = Modifier.testTag("back_to_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Catalog setup and sessions",
                            tint = if (isNowhereLandEra6) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Progress Bar + Compact Era Switcher Strip (hidden in Surprise Era 6: Nowhere Land)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val era6Progress = if (isNowhereLandEra6) {
                ((era6CurrentMatch - 1).toFloat() / era6TotalMatches.toFloat()).coerceIn(0f, 1f)
            } else {
                session.progressFraction
            }
            LinearProgressIndicator(
                progress = { era6Progress },
                color = MaterialTheme.colorScheme.primary,
                trackColor = if (isNowhereLandEra6) NowhereVoidBlack.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            if (!isNowhereLandEra6) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = session.phaseOverride == 0,
                        onClick = { onSetPhaseOverride(0) },
                        label = { Text("Auto Era", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("era_chip_auto")
                    )
                    BeatlesEra.entries.forEach { era ->
                        FilterChip(
                            selected = session.phaseOverride == era.number,
                            onClick = { onSetPhaseOverride(era.number) },
                            label = { Text("Era ${era.number}", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("era_chip_${era.number}")
                        )
                    }
                }
            }
        }

        if (isNowhereLandEra6) {
            // Crisp Dark Pill over Vivid Yellow Submarine Backdrop — explicit NO Vault / NO badges / NO streaks
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NowhereSeaGreenSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
            ) {
                Text(
                    text = "NOWHERE LAND TOP 10 FINALE · 10 pure matches — NO Vault, NO badges, NO streaks.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        } else {
            // NOWHERE LAND VAULT LIVE DOCK (Eras 1–5 only; completely hidden in Era 6)
            InlineNowhereLandVaultDock(
                session = session,
                songMedia = songMedia,
                expanded = vaultExpanded,
                onToggleExpand = { vaultExpanded = !vaultExpanded },
                onDeleteVaultSong = onDeleteVaultSong,
                onOpenFullVaultTab = onOpenVaultTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
            )

            // Status / Hall of Champions celebration strip (Eras 1–5 only)
            AnimatedVisibility(visible = !lastStatusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(eraStyle.cardCornerRadius),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                ) {
                    Text(
                        text = lastStatusBanner.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Completed Session State vs Active Tactile Collector Card Duel
        if (session.completed || champion == null || challenger == null) {
            CompletedSessionHeroCard(
                session = session,
                onOpenRankings = onOpenRankingsTab,
                onStartNew = onBackToSetup
            )
        } else {
            val density = LocalDensity.current
            val progress = voteAnimProgress.value
            val midArc = sin(progress * PI).toFloat()

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 880.dp)
            ) {
                val isWide = maxWidth >= 620.dp
                if (isWide) {
                    var cardWidthPx by remember { mutableFloatStateOf(0f) }
                    val gapPx = with(density) { 16.dp.toPx() }
                    val horizSwapPx = (cardWidthPx + gapPx).coerceAtLeast(240f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        val champZ = if (transitionMode == VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP) 1f else 2f
                        val chalZ = if (transitionMode == VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP) 3f else 1f

                        SongDuelCard(
                            song = champion,
                            media = songMedia[champion.id],
                            isChampion = true,
                            currentStreak = if (isNowhereLandEra6) 0 else session.currentStreak,
                            isNowhereLandEra6 = isNowhereLandEra6,
                            vaultSlotCount = session.nowhereLandVaultSongIds.size,
                            isVaultLockedForMatch = champion.id in vaultLockedSongIdsForMatchup,
                            audioState = audioState,
                            isElevatedHero = transitionMode == VoteTransitionMode.CHAMPION_RETAINS,
                            onTogglePreview = { onTogglePreview(champion) },
                            onSelectSong = { triggerAnimatedVote(champion.id, isChallengerWinner = false) },
                            onSaveToVault = { onRequestVaultSong(champion.id) },
                            voteButtonTag = "vote_champion_button",
                            playButtonTag = "play_preview_champion",
                            vaultButtonTag = "vault_champion_button",
                            modifier = Modifier
                                .weight(1f)
                                .zIndex(champZ)
                                .onSizeChanged { cardWidthPx = it.width.toFloat() }
                                .graphicsLayer {
                                    when (transitionMode) {
                                        VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP -> {
                                            // Keep previous card steady in place while the new card glides cleanly on top
                                            alpha = (1f - ((progress - 0.55f).coerceAtLeast(0f) / 0.45f) * 0.55f).coerceIn(0.45f, 1f)
                                        }
                                        VoteTransitionMode.CHAMPION_RETAINS -> {
                                            val pulse = 1f + 0.022f * midArc
                                            scaleX = pulse
                                            scaleY = pulse
                                        }
                                        VoteTransitionMode.NONE -> Unit
                                    }
                                }
                        )

                        SongDuelCard(
                            song = challenger,
                            media = songMedia[challenger.id],
                            isChampion = false,
                            currentStreak = 0,
                            isNowhereLandEra6 = isNowhereLandEra6,
                            vaultSlotCount = session.nowhereLandVaultSongIds.size,
                            isVaultLockedForMatch = challenger.id in vaultLockedSongIdsForMatchup,
                            audioState = audioState,
                            isElevatedHero = transitionMode == VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP,
                            onTogglePreview = { onTogglePreview(challenger) },
                            onSelectSong = { triggerAnimatedVote(challenger.id, isChallengerWinner = true) },
                            onSaveToVault = { onRequestVaultSong(challenger.id) },
                            voteButtonTag = "vote_challenger_button",
                            playButtonTag = "play_preview_challenger",
                            vaultButtonTag = "vault_challenger_button",
                            modifier = Modifier
                                .weight(1f)
                                .zIndex(chalZ)
                                .graphicsLayer {
                                    when (transitionMode) {
                                        VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP -> {
                                            translationX = -horizSwapPx * progress
                                            shadowElevation = 20f * progress
                                        }
                                        VoteTransitionMode.CHAMPION_RETAINS -> {
                                            alpha = (1f - progress).coerceIn(0f, 1f)
                                        }
                                        VoteTransitionMode.NONE -> {
                                            alpha = challengerEnterAlpha.value
                                            translationY = challengerEnterOffsetY.value
                                        }
                                    }
                                }
                        )
                    }
                } else {
                    var topCardHeightPx by remember { mutableFloatStateOf(0f) }
                    var vsBlockHeightPx by remember { mutableFloatStateOf(0f) }
                    val spacingPx = with(density) { 12.dp.toPx() }
                    val verticalSwapPx = (topCardHeightPx + vsBlockHeightPx + spacingPx * 2f).coerceAtLeast(320f)

                    val topZ = if (transitionMode == VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP) 1f else 2f
                    val bottomZ = if (transitionMode == VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP) 3f else 1f

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // TOP CARD — stays cleanly anchored in place while a winning bottom card glides smoothly on top of it
                        SongDuelCard(
                            song = champion,
                            media = songMedia[champion.id],
                            isChampion = true,
                            currentStreak = if (isNowhereLandEra6) 0 else session.currentStreak,
                            isNowhereLandEra6 = isNowhereLandEra6,
                            vaultSlotCount = session.nowhereLandVaultSongIds.size,
                            isVaultLockedForMatch = champion.id in vaultLockedSongIdsForMatchup,
                            audioState = audioState,
                            isElevatedHero = transitionMode == VoteTransitionMode.CHAMPION_RETAINS,
                            onTogglePreview = { onTogglePreview(champion) },
                            onSelectSong = { triggerAnimatedVote(champion.id, isChallengerWinner = false) },
                            onSaveToVault = { onRequestVaultSong(champion.id) },
                            voteButtonTag = "vote_champion_button",
                            playButtonTag = "play_preview_champion",
                            vaultButtonTag = "vault_champion_button",
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(topZ)
                                .onSizeChanged { topCardHeightPx = it.height.toFloat() }
                                .graphicsLayer {
                                    when (transitionMode) {
                                        VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP -> {
                                            // Stays steady in place with subtle fade only as the new card covers it
                                            alpha = (1f - ((progress - 0.55f).coerceAtLeast(0f) / 0.45f) * 0.55f).coerceIn(0.45f, 1f)
                                        }
                                        VoteTransitionMode.CHAMPION_RETAINS -> {
                                            val pulse = 1f + 0.022f * midArc
                                            scaleX = pulse
                                            scaleY = pulse
                                        }
                                        VoteTransitionMode.NONE -> Unit
                                    }
                                }
                        )

                        // VS medallion divider (crisp dark plate with match accent in Era 6, antique brass in Eras 1–5)
                        Surface(
                            shape = CircleShape,
                            color = if (isNowhereLandEra6) NowhereSeaGreenSurface else AntiqueBronzeRim,
                            border = BorderStroke(
                                2.dp,
                                if (isNowhereLandEra6) {
                                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, NowhereSubYellow, NowhereAcidGreen))
                                } else {
                                    Brush.linearGradient(listOf(AntiqueBrassLight, AntiqueBrassMid, AntiqueBrassDeep))
                                }
                            ),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .zIndex(0.5f)
                                .onSizeChanged { vsBlockHeightPx = it.height.toFloat() }
                                .graphicsLayer {
                                    if (transitionMode == VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP) {
                                        alpha = (1f - progress * 1.6f).coerceIn(0f, 1f)
                                    }
                                }
                        ) {
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = if (isNowhereLandEra6) MaterialTheme.colorScheme.primary else AntiqueBrassLight,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                            )
                        }

                        // BOTTOM CARD — glides straight UP cleanly ON TOP OF the previous top card and fades in without flicker
                        SongDuelCard(
                            song = challenger,
                            media = songMedia[challenger.id],
                            isChampion = false,
                            currentStreak = 0,
                            isNowhereLandEra6 = isNowhereLandEra6,
                            vaultSlotCount = session.nowhereLandVaultSongIds.size,
                            isVaultLockedForMatch = challenger.id in vaultLockedSongIdsForMatchup,
                            audioState = audioState,
                            isElevatedHero = transitionMode == VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP,
                            onTogglePreview = { onTogglePreview(challenger) },
                            onSelectSong = { triggerAnimatedVote(challenger.id, isChallengerWinner = true) },
                            onSaveToVault = { onRequestVaultSong(challenger.id) },
                            voteButtonTag = "vote_challenger_button",
                            playButtonTag = "play_preview_challenger",
                            vaultButtonTag = "vault_challenger_button",
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(bottomZ)
                                .graphicsLayer {
                                    when (transitionMode) {
                                        VoteTransitionMode.CHALLENGER_SLIDES_OVER_TOP -> {
                                            translationY = -verticalSwapPx * progress
                                            shadowElevation = 22f * progress
                                        }
                                        VoteTransitionMode.CHAMPION_RETAINS -> {
                                            alpha = (1f - progress).coerceIn(0f, 1f)
                                        }
                                        VoteTransitionMode.NONE -> {
                                            alpha = challengerEnterAlpha.value
                                            translationY = challengerEnterOffsetY.value
                                        }
                                    }
                                }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Prominent always-visible Nowhere Land Vault dock right inside the Arena.
 * Players can toggle it open at any time to see the 4 slots with real miniature album art
 * or the user's engraved brass safe medallion for empty slots.
 */
@Composable
private fun InlineNowhereLandVaultDock(
    session: RankingSession,
    songMedia: Map<String, SongMediaInfo>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onDeleteVaultSong: (String) -> Unit,
    onOpenFullVaultTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val savedCount = session.nowhereLandVaultSongIds.size

    BrassPlaqueCard(
        emphasized = expanded || savedCount > 0,
        containerColor = Color(0xEE1A130D),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Always-visible toggleable Vault Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("arena_vault_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    NowhereLandVaultEmblem(size = 40.dp)
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "NOWHERE LAND VAULT",
                                style = MaterialTheme.typography.labelLarge,
                                color = AntiqueBrassLight
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AntiqueBronzeRim,
                                border = BorderStroke(1.dp, AntiqueBrassMid)
                            ) {
                                Text(
                                    text = "$savedCount/${RankingEngine.MAX_VAULT_SLOTS}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueBrassLight,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (expanded) "Tap to close vault drawer" else "Tap to open vault & view saved albums",
                            style = MaterialTheme.typography.labelSmall,
                            color = AntiqueParchment.copy(alpha = 0.78f)
                        )
                    }
                }

                // Mini preview row of all 4 slots right inside the collapsed header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!expanded) {
                        for (slotIdx in 0 until RankingEngine.MAX_VAULT_SLOTS) {
                            val sid = session.nowhereLandVaultSongIds.getOrNull(slotIdx)
                            val song = sid?.let { BeatlesCatalogData.findById(it) }
                            val art = sid?.let { songMedia[it]?.artworkUrl }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                if (song != null) {
                                    if (!art.isNullOrBlank()) {
                                        SubcomposeAsyncImage(
                                            model = art,
                                            contentDescription = song.album,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                            loading = { AlbumCoverFallback(song = song) },
                                            error = { AlbumCoverFallback(song = song) }
                                        )
                                    } else {
                                        AlbumCoverFallback(song = song)
                                    }
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_badge_hide_your_love_away),
                                        contentDescription = "Empty vault slot ${slotIdx + 1}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .alpha(0.38f)
                                    )
                                }
                            }
                        }
                    }

                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Close Nowhere Land Vault" else "Open Nowhere Land Vault",
                        tint = AntiqueBrassLight,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Expandable 4-Slot Album Cover Shelf
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (slotIdx in 0 until RankingEngine.MAX_VAULT_SLOTS) {
                            val sid = session.nowhereLandVaultSongIds.getOrNull(slotIdx)
                            val song = sid?.let { BeatlesCatalogData.findById(it) }
                            val art = sid?.let { songMedia[it]?.artworkUrl }
                            VaultSlotMiniCard(
                                slotIndex = slotIdx,
                                song = song,
                                artworkUrl = art,
                                canDelete = song != null && !session.completed,
                                onDelete = { if (song != null) onDeleteVaultSong(song.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap Vault on any song card or Streak Breaker to save favorites for later",
                            style = MaterialTheme.typography.labelSmall,
                            color = AntiqueParchment.copy(alpha = 0.78f),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onOpenFullVaultTab,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("All Badges", style = MaterialTheme.typography.labelSmall, color = AntiqueBrassLight)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultSlotMiniCard(
    slotIndex: Int,
    song: CatalogSong?,
    artworkUrl: String?,
    canDelete: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF261D14),
        border = BorderStroke(
            width = 1.2.dp,
            color = if (song != null) AntiqueBrassLight else AntiqueBrassDeep.copy(alpha = 0.7f)
        ),
        modifier = modifier.testTag("inline_vault_slot_$slotIndex")
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(7.dp))
            ) {
                if (song != null) {
                    if (!artworkUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = artworkUrl,
                            contentDescription = "${song.album} album cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            loading = { AlbumCoverFallback(song = song) },
                            error = { AlbumCoverFallback(song = song) }
                        )
                    } else {
                        AlbumCoverFallback(song = song)
                    }

                    if (canDelete) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(22.dp)
                                .clickable(onClick = onDelete)
                                .testTag("inline_vault_delete_$slotIndex")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Release ${song.title} from vault",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_badge_hide_your_love_away),
                        contentDescription = "Empty vault slot ${slotIndex + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.38f)
                    )
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = AntiqueBrassLight.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = song?.title ?: "Slot ${slotIndex + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = if (song != null) AntiqueParchment else AntiqueParchment.copy(alpha = 0.65f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                minLines = 2
            )
        }
    }
}

/**
 * Tactile collector playing-card representation of a Beatles song contender:
 * layered deck shadow, rounded antique brass card trim, inner hairline fillet frame,
 * crisp album sleeve artwork, and interactive tap-to-choose card affordance.
 */
@Composable
private fun SongDuelCard(
    song: CatalogSong,
    media: SongMediaInfo?,
    isChampion: Boolean,
    currentStreak: Int,
    isNowhereLandEra6: Boolean,
    vaultSlotCount: Int,
    isVaultLockedForMatch: Boolean,
    audioState: AudioPlaybackState,
    isElevatedHero: Boolean,
    onTogglePreview: () -> Unit,
    onSelectSong: () -> Unit,
    onSaveToVault: () -> Unit,
    voteButtonTag: String,
    playButtonTag: String,
    vaultButtonTag: String,
    modifier: Modifier = Modifier
) {
    val isThisPlaying = audioState.activeSongId == song.id && audioState.isPlaying
    val isThisLoading = audioState.activeSongId == song.id && audioState.isLoading
    val cardShape = RoundedCornerShape(if (isNowhereLandEra6) 24.dp else 20.dp)
    val innerShape = RoundedCornerShape(if (isNowhereLandEra6) 19.dp else 15.dp)

    val matchAccent = MaterialTheme.colorScheme.primary
    val borderBrush = when {
        isNowhereLandEra6 -> Brush.linearGradient(
            listOf(matchAccent, NowhereSubYellow, NowhereAcidGreen, matchAccent)
        )
        isElevatedHero || (isChampion && currentStreak >= 4) -> Brush.linearGradient(
            listOf(AntiqueBrassLight, AntiqueBrassMid, AntiqueBrassDeep, AntiqueBrassLight)
        )
        else -> Brush.linearGradient(
            listOf(AntiqueBrassLight.copy(alpha = 0.85f), AntiqueBrassDeep.copy(alpha = 0.85f), AntiqueBrassMid)
        )
    }

    // Subtle stacked-card deck lip underneath for tactile playing-card depth
    Box(modifier = modifier) {
        Surface(
            shape = cardShape,
            color = if (isNowhereLandEra6) NowhereVoidBlack.copy(alpha = 0.78f) else AntiqueBronzeRim.copy(alpha = 0.55f),
            modifier = Modifier
                .matchParentSize()
                .padding(top = 5.dp, start = 4.dp, end = 4.dp)
        ) {}

        Surface(
            shape = cardShape,
            color = if (isNowhereLandEra6) NowhereSeaGreenSurface.copy(alpha = 0.97f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            border = BorderStroke(
                width = if (isNowhereLandEra6 || isElevatedHero || (isChampion && currentStreak >= 4)) 2.5.dp else 1.8.dp,
                brush = borderBrush
            ),
            shadowElevation = if (isElevatedHero) 18.dp else 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .clickable(onClick = onSelectSong)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
                    .border(
                        width = 0.9.dp,
                        color = if (isNowhereLandEra6) matchAccent.copy(alpha = 0.65f) else AntiqueBrassMid.copy(alpha = 0.45f),
                        shape = innerShape
                    )
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isChampion) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                0.8.dp,
                                if (isNowhereLandEra6) NowhereSubYellow.copy(alpha = 0.7f) else AntiqueBrassMid.copy(alpha = 0.55f)
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                // Never show streak flames or streak counts in Era 6: Nowhere Land!
                                if (!isNowhereLandEra6 && isChampion && currentStreak > 0) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                val badgeLabel = if (isNowhereLandEra6) {
                                    if (isChampion) "TOP 10 LEADER" else "TOP 10 FINALIST"
                                } else {
                                    when {
                                        !isChampion -> "CHALLENGER CARD"
                                        currentStreak >= 20 -> "TOP OF THE SLIDE · $currentStreak WINS"
                                        currentStreak >= 15 -> "LONG STREAK · $currentStreak WINS"
                                        currentStreak >= 10 -> "GETTING BETTER · $currentStreak WINS"
                                        currentStreak >= 4 -> "ON FIRE · $currentStreak-WIN STREAK"
                                        currentStreak > 0 -> "CHAMPION CARD · $currentStreak WIN${if (currentStreak > 1) "S" else ""}"
                                        else -> "TOP CARD"
                                    }
                                }
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isChampion) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = song.year.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // ALWAYS full-color album cover framed like a collector vinyl card sleeve
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.4.dp,
                                if (isNowhereLandEra6) NowhereSubYellow else AntiqueBrassMid.copy(alpha = 0.8f)
                            ),
                            shadowElevation = 5.dp,
                            modifier = Modifier.size(106.dp)
                        ) {
                            if (!media?.artworkUrl.isNullOrBlank()) {
                                SubcomposeAsyncImage(
                                    model = media?.artworkUrl,
                                    contentDescription = "${song.album} album cover",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    loading = { AlbumCoverFallback(song = song) },
                                    error = { AlbumCoverFallback(song = song) }
                                )
                            } else {
                                AlbumCoverFallback(song = song)
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.album,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onTogglePreview,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag(playButtonTag)
                                ) {
                                    when {
                                        isThisLoading -> {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Loading...", style = MaterialTheme.typography.labelMedium)
                                        }
                                        isThisPlaying -> {
                                            Icon(Icons.Default.Pause, contentDescription = "Pause sample", modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Pause", style = MaterialTheme.typography.labelMedium)
                                        }
                                        else -> {
                                            Icon(Icons.Default.PlayArrow, contentDescription = "Play song sample", modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Sample", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }

                                // Consider-Later Vault Action Button (Eras 1–5 ONLY; strictly absent in Era 6!)
                                if (!isNowhereLandEra6) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isVaultLockedForMatch) {
                                            Color(0xFF2B1C20).copy(alpha = 0.72f)
                                        } else {
                                            Color(0xFF10203C)
                                        },
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (isVaultLockedForMatch) {
                                                Color(0xFF945A62)
                                            } else {
                                                Color(0xFF7FAEEB)
                                            }
                                        ),
                                        modifier = Modifier
                                            .height(40.dp)
                                            .clickable(enabled = !isVaultLockedForMatch, onClick = onSaveToVault)
                                            .testTag(vaultButtonTag)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = if (isVaultLockedForMatch) "Vault sealed for this match" else "Save ${song.title} to Vault",
                                                tint = if (isVaultLockedForMatch) Color(0xFFD69BA3) else Color(0xFFAAD0FF),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = if (isVaultLockedForMatch) "Sealed" else "Vault $vaultSlotCount/4",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isVaultLockedForMatch) Color(0xFFD69BA3) else Color(0xFFDCEBFF),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Permanently reserved 3dp progress rail so playing/stopping never shifts card height!
                    LinearProgressIndicator(
                        progress = { if (isThisPlaying) audioState.progress.coerceIn(0f, 1f) else 0f },
                        color = if (isNowhereLandEra6) matchAccent else AntiqueBrassMid,
                        trackColor = if (isThisPlaying) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )

                    AntiqueBrassButton(
                        text = "I PREFER THIS SONG",
                        icon = Icons.Default.Check,
                        onClick = onSelectSong,
                        shimmerEnabled = !isNowhereLandEra6 && isChampion && currentStreak >= 4,
                        height = 50.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(voteButtonTag)
                    )
                }
            }
        }
    }
}

@Composable
fun AlbumCoverFallback(
    song: CatalogSong,
    modifier: Modifier = Modifier
) {
    val base = Color(song.albumAccentColor)
    val dark = Color(
        red = (base.red * 0.55f).coerceIn(0f, 1f),
        green = (base.green * 0.55f).coerceIn(0f, 1f),
        blue = (base.blue * 0.55f).coerceIn(0f, 1f),
        alpha = 1f
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .aspectRatio(1f)
            .background(Brush.linearGradient(listOf(base, dark)))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Album,
                contentDescription = "${song.album} cover",
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = song.album,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CompletedSessionHeroCard(
    session: RankingSession,
    onOpenRankings: () -> Unit,
    onStartNew: () -> Unit
) {
    BrassPlaqueCard(
        emphasized = true,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        contentPadding = PaddingValues(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = "Catalog ranking complete",
                tint = AntiqueBrassMid,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = "You Reached the Top of the Slide!",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "All ${session.totalSongs} songs have been ranked across ${session.completedComparisons} head-to-head battles — including your final Nowhere Land 10-match Top 10 showdown!",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AntiqueBrassButton(
                text = "VIEW TOP 10 / 25 / 50 & EXPORT",
                onClick = onOpenRankings,
                height = 54.dp,
                modifier = Modifier.fillMaxWidth()
            )
            AntiqueBrassSecondaryButton(
                text = "Go Back to the Top of the Slide",
                onClick = onStartNew,
                darkPlate = false,
                height = 48.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
