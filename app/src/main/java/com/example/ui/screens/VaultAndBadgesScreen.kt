package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.audio.AudioCoordinator
import com.example.audio.AudioPlaybackState
import com.example.data.BeatlesCatalogData
import com.example.domain.AudioSlotCatalog
import com.example.domain.BadgeCategory
import com.example.domain.BadgeId
import com.example.domain.BeatlesTriviaBank
import com.example.domain.RankingEngine
import com.example.model.RankingSession
import com.example.model.SongMediaInfo
import com.example.ui.components.AntiqueBrassButton
import com.example.ui.components.AntiqueBrassSecondaryButton
import com.example.ui.components.BadgeEmblemArt
import com.example.ui.components.BrassOrnamentDivider
import com.example.ui.components.BrassPlaqueCard
import com.example.ui.components.NowhereLandVaultEmblem
import com.example.ui.components.VintageAudioStatusBar
import com.example.ui.theme.AntiqueBrassDeep
import com.example.ui.theme.AntiqueBrassLight
import com.example.ui.theme.AntiqueBrassMid
import com.example.ui.theme.AntiqueBronzeInk
import com.example.ui.theme.AntiqueBronzeRim
import com.example.ui.theme.AntiqueParchment
import com.example.ui.theme.PlayfairDisplayFont
import com.example.ui.theme.PlusJakartaSansFont
import com.example.util.BadgeCardExporter
import kotlinx.coroutines.launch

@Composable
fun VaultAndBadgesScreen(
    session: RankingSession,
    songMedia: Map<String, SongMediaInfo>,
    audioCoordinator: AudioCoordinator,
    audioState: AudioPlaybackState,
    onDeleteVaultSong: (String) -> Unit,
    onTestPlaySlot: (String) -> Unit,
    onStopAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(1) } // Default to showcasing the 22 big medallions!
    var inspectedBadge by remember { mutableStateOf<BadgeId?>(null) }

    val tabs = listOf(
        "Vault (${session.nowhereLandVaultSongIds.size}/4)",
        "Badges (${session.unlockedBadgeIds.size}/${BadgeId.entries.size})",
        "Audio (${AudioSlotCatalog.allSlots.size})"
    )
    val unlockedSet = remember(session.unlockedBadgeIds) { session.unlockedBadgeIds.toSet() }
    val groupedBadges = remember {
        BadgeCategory.entries.map { category ->
            category to BadgeId.entries.filter { it.category == category }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                            modifier = Modifier.testTag("vault_badges_subtab_$idx")
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    // NOWHERE LAND VAULT (4 PROTECTED SLOTS WITH ALBUM COVERS)
                    item {
                        BrassPlaqueCard(emphasized = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                NowhereLandVaultEmblem(size = 82.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Nowhere Land Vault",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "Tough matchup or broken streak? Pass a Beatles trivia check to shelter up to 4 songs here to consider later. Open the Vault between eras to shuffle them into the next era and free your slots. (${session.usedTriviaQuestionIds.size}/${BeatlesTriviaBank.questions.size} trivia used)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(RankingEngine.MAX_VAULT_SLOTS) { slotIndex ->
                        val songId = session.nowhereLandVaultSongIds.getOrNull(slotIndex)
                        val song = songId?.let { BeatlesCatalogData.findById(it) }
                        val artUrl = songId?.let { songMedia[it]?.artworkUrl }
                        BrassPlaqueCard(
                            emphasized = song != null,
                            containerColor = if (song != null) {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.90f)
                            },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    ) {
                                        if (song != null) {
                                            if (!artUrl.isNullOrBlank()) {
                                                SubcomposeAsyncImage(
                                                    model = artUrl,
                                                    contentDescription = "${song.album} album cover",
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
                                                contentDescription = "Empty vault slot ${slotIndex + 1}",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .alpha(0.45f)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = song?.title ?: "Vault Slot ${slotIndex + 1} · Open",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = if (song != null) {
                                                "${song.album} (${song.year}) · Sheltered safely in Nowhere Land Vault"
                                            } else {
                                                "Tap Vault on any matchup or Streak Breaker card to save a song here"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (song != null && !session.completed) {
                                    IconButton(
                                        onClick = { onDeleteVaultSong(song.id) },
                                        modifier = Modifier.testTag("delete_vault_slot_$slotIndex")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove ${song.title} from Nowhere Land Vault and return it to game"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // LARGE 2-COLUMN ENGRAVED BRASS MEDALLION COLLECTOR GALLERY (ALL 22 BADGES!)
                    item {
                        BrassPlaqueCard(
                            emphasized = true,
                            containerColor = Color(0xFF19130D),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                text = "COLLECTOR BRASS MEDALLIONS (${session.unlockedBadgeIds.size}/${BadgeId.entries.size})",
                                fontFamily = PlusJakartaSansFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                letterSpacing = 1.0.sp,
                                color = AntiqueBrassLight
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap any unlocked medallion to inspect it full-size and hear its Beatles sample.",
                                fontFamily = PlusJakartaSansFont,
                                fontSize = 13.sp,
                                color = AntiqueParchment.copy(alpha = 0.88f)
                            )
                            if (session.unlockedBadgeIds.size < BadgeId.entries.size) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Locked medallions cannot be opened — to view you must unlock it, go back to the top of the slide and try again!",
                                    fontFamily = PlusJakartaSansFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = AntiqueBrassLight.copy(alpha = 0.90f)
                                )
                            }
                        }
                    }

                    groupedBadges.forEach { (category, badges) ->
                        item(key = "header_${category.name}") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${category.sectionTitle.uppercase()} (${badges.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                BrassOrnamentDivider()
                            }
                        }

                        val rows = badges.chunked(2)
                        items(rows, key = { chunk -> "row_${chunk.joinToString("_") { it.id }}" }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { badge ->
                                    val isUnlocked = badge.id in unlockedSet
                                    val isPlayingThis = audioState.activeSlotKey == badge.audioSlotKey &&
                                        (audioState.isPlaying || audioState.isLoading)
                                    MedallionGalleryTile(
                                        badge = badge,
                                        isUnlocked = isUnlocked,
                                        isPlaying = isPlayingThis,
                                        onInspect = {
                                            if (isUnlocked) {
                                                inspectedBadge = badge
                                            }
                                        },
                                        onTogglePlay = {
                                            if (isUnlocked) {
                                                if (isPlayingThis) onStopAudio() else onTestPlaySlot(badge.audioSlotKey)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // COMPLETE 28-SLOT SYNCHRONIZED AUDIO REGISTRY MAP
                    item {
                        BrassPlaqueCard(emphasized = true) {
                            Text(
                                text = "${AudioSlotCatalog.allSlots.size} Official Beatles Audio Slots",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Local clips in res/raw seek to exact timestamps (including 2:01, 2:11, 4:22, and 20s 1:30–1:50 for The End); streaming automatically falls back to official Beatles previews.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(AudioSlotCatalog.allSlots, key = { it.slotKey }) { slot ->
                        val hasRaw = audioCoordinator.hasBundledRawAudio(slot.slotKey)
                        val isPlayingThis = audioState.activeSlotKey == slot.slotKey &&
                            (audioState.isPlaying || audioState.isLoading)
                        BrassPlaqueCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${slot.group} · ${slot.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = slot.songHint,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "res/raw/${slot.slotKey} · " + if (hasRaw) {
                                            "Local clip active (exact seek)"
                                        } else {
                                            "Official Beatles preview active"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                AntiqueBrassSecondaryButton(
                                    text = if (isPlayingThis) "Stop" else "Play",
                                    icon = if (isPlayingThis) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    onClick = {
                                        if (isPlayingThis) onStopAudio() else onTestPlaySlot(slot.slotKey)
                                    },
                                    height = 44.dp
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // Full-Size Medallion Collector Showcase Dialog (ONLY for unlocked medallions!)
    val badgeToInspect = inspectedBadge
    if (badgeToInspect != null && badgeToInspect.id in unlockedSet) {
        MedallionInspectDialog(
            badge = badgeToInspect,
            isUnlocked = true,
            audioState = audioState,
            onPlayAudio = { onTestPlaySlot(badgeToInspect.audioSlotKey) },
            onDismiss = {
                onStopAudio()
                inspectedBadge = null
            }
        )
    }
}

@Composable
private fun MedallionGalleryTile(
    badge: BadgeId,
    isUnlocked: Boolean,
    isPlaying: Boolean,
    onInspect: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1A130D),
        border = BorderStroke(
            width = if (isUnlocked || isPlaying) 2.dp else 1.2.dp,
            brush = Brush.linearGradient(
                if (isUnlocked || isPlaying) {
                    listOf(AntiqueBrassLight, AntiqueBrassMid, AntiqueBrassDeep, AntiqueBrassLight)
                } else {
                    listOf(AntiqueBrassDeep.copy(alpha = 0.65f), AntiqueBronzeRim)
                }
            )
        ),
        shadowElevation = if (isUnlocked) 6.dp else 2.dp,
        modifier = modifier
            .then(
                if (isUnlocked) Modifier.clickable(onClick = onInspect) else Modifier
            )
            .testTag("badge_tile_${badge.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // Big prominent medallion showcase right in the gallery!
                BadgeEmblemArt(
                    badge = badge,
                    size = 142.dp,
                    locked = !isUnlocked,
                    showAura = isUnlocked
                )

                if (isUnlocked) {
                    // Quick 10s audio trigger badge in top-right corner (unlocked badges only)
                    Surface(
                        onClick = onTogglePlay,
                        shape = CircleShape,
                        color = if (isPlaying) AntiqueBrassLight else AntiqueBronzeRim.copy(alpha = 0.92f),
                        border = BorderStroke(1.2.dp, AntiqueBrassMid),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(36.dp)
                            .testTag("play_badge_audio_${badge.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = "Play 10 second Beatles sample for ${badge.badgeName}",
                                tint = if (isPlaying) AntiqueBronzeInk else AntiqueBrassLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    // Non-interactive lock emblem for locked badges
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC120D09),
                        border = BorderStroke(1.dp, AntiqueBrassDeep.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "${badge.badgeName} locked",
                                tint = AntiqueParchment.copy(alpha = 0.62f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = badge.badgeName.removePrefix("The ").removeSuffix(" Badge"),
                fontFamily = PlayfairDisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                color = if (isUnlocked) AntiqueBrassLight else AntiqueParchment.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            if (isUnlocked) {
                Text(
                    text = badge.previewSongTitle,
                    fontFamily = PlusJakartaSansFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = AntiqueParchment.copy(alpha = 0.74f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "To view you must unlock it, go back to the top of the slide and try again!",
                    fontFamily = PlusJakartaSansFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    color = AntiqueParchment.copy(alpha = 0.62f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MedallionInspectDialog(
    badge: BadgeId,
    isUnlocked: Boolean,
    audioState: AudioPlaybackState,
    onPlayAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportFeedback by remember(badge.id) { mutableStateOf<String?>(null) }
    var isExporting by remember(badge.id) { mutableStateOf(false) }

    // Automatically start the badge's official Beatles audio when viewing its full medallion!
    LaunchedEffect(badge.id) {
        onPlayAudio()
    }

    val isPlaying = audioState.activeSlotKey == badge.audioSlotKey && audioState.isPlaying
    val isLoading = audioState.activeSlotKey == badge.audioSlotKey && audioState.isLoading

    val isBreaker = badge.category == BadgeCategory.STREAK_BREAKER_POOL
    val isVault = badge.category == BadgeCategory.NOWHERE_LAND_VAULT_POOL
    val cardBg = when {
        isBreaker -> Color(0xFF1F090E)
        isVault -> Color(0xFF0B1426)
        else -> Color(0xFF1B130B)
    }
    val innerBg = when {
        isBreaker -> Color(0xFF2E0F16)
        isVault -> Color(0xFF13223D)
        else -> Color(0xFF291D11)
    }
    val pillBg = when {
        isBreaker -> Color(0xFF47121C)
        isVault -> Color(0xFF1B3054)
        else -> AntiqueBronzeRim
    }
    val accentBright = when {
        isBreaker -> Color(0xFFFF8F8F)
        isVault -> Color(0xFFAAD0FF)
        else -> AntiqueBrassLight
    }
    val borderColors = when {
        isBreaker -> listOf(Color(0xFFFF7A7A), Color(0xFFC93B47), AntiqueBrassMid, Color(0xFFFF7A7A))
        isVault -> listOf(Color(0xFF9AC2FF), Color(0xFF4B74B2), AntiqueBrassLight, Color(0xFF9AC2FF))
        else -> listOf(AntiqueBrassLight, AntiqueBrassMid, AntiqueBrassDeep, AntiqueBrassLight)
    }
    val statusHeader = when {
        isBreaker -> "STREAK BREAKER MEDALLION"
        isVault -> "NOWHERE LAND VAULT MEDALLION"
        badge.category == BadgeCategory.TWENTY_WIN_PEAK -> "20-WIN PEAK MEDALLION"
        else -> "WINNING STREAK MEDALLION"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cardBg,
            border = BorderStroke(2.5.dp, Brush.linearGradient(borderColors)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillBg,
                        border = BorderStroke(1.2.dp, accentBright)
                    ) {
                        Text(
                            text = if (isUnlocked) "UNLOCKED · $statusHeader" else "LOCKED · $statusHeader",
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            color = accentBright,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close badge preview",
                            tint = accentBright
                        )
                    }
                }

                Text(
                    text = badge.triggerSummary,
                    fontFamily = PlusJakartaSansFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = AntiqueParchment.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )

                // Full-size 260dp medallion showcase!
                BadgeEmblemArt(
                    badge = badge,
                    size = 260.dp,
                    locked = false,
                    showAura = true
                )

                // Celebration phrase directly under medallion (NO redundant badge name!)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = innerBg,
                    border = BorderStroke(1.2.dp, accentBright.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"${badge.phrase}\"",
                        fontFamily = PlayfairDisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        color = AntiqueParchment,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                VintageAudioStatusBar(
                    label = if (isPlaying) "Playing ${badge.sampleWindowLabel} · ${badge.previewSongTitle}" else "${badge.sampleWindowLabel} · ${badge.previewSongTitle}",
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    progress = audioState.progress,
                    onSkip = onDismiss,
                    skipText = "Skip",
                    onReplay = onPlayAudio
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AntiqueBrassSecondaryButton(
                        text = "Download",
                        icon = Icons.Default.Download,
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val res = BadgeCardExporter.downloadBadgeCard(
                                    context = context,
                                    badge = badge,
                                    contextHeader = statusHeader,
                                    songLine = "Official Beatles Track · ${badge.previewSongTitle}"
                                )
                                exportFeedback = res.fold(
                                    onSuccess = { it },
                                    onFailure = { it.localizedMessage ?: "Could not save badge card." }
                                )
                                isExporting = false
                            }
                        },
                        height = 46.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gallery_download_badge_button")
                    )
                    AntiqueBrassSecondaryButton(
                        text = "Share",
                        icon = Icons.Default.Share,
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val res = BadgeCardExporter.shareBadgeCard(
                                    context = context,
                                    badge = badge,
                                    contextHeader = statusHeader,
                                    songLine = "Official Beatles Track · ${badge.previewSongTitle}"
                                )
                                res.onFailure {
                                    exportFeedback = it.localizedMessage ?: "Could not share badge card."
                                }
                                isExporting = false
                            }
                        },
                        height = 46.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gallery_share_badge_button")
                    )
                }

                if (!exportFeedback.isNullOrBlank()) {
                    Text(
                        text = exportFeedback!!,
                        fontFamily = PlusJakartaSansFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = accentBright,
                        textAlign = TextAlign.Center
                    )
                }

                AntiqueBrassButton(
                    text = "CLOSE",
                    onClick = onDismiss,
                    height = 52.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
