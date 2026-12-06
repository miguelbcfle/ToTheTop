package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.data.YouTubeExportRepository
import com.example.domain.RankingEngine
import com.example.model.ExportVersion
import com.example.model.RankedSongEntry
import com.example.model.RankingSession
import com.example.model.SongMediaInfo
import com.example.ui.components.AntiqueBrassButton
import com.example.ui.components.AntiqueBrassSecondaryButton
import com.example.ui.components.BrassPlaqueCard
import com.example.ui.theme.AntiqueBrassDeep
import com.example.ui.theme.AntiqueBrassLight
import com.example.ui.theme.AntiqueBrassMid
import com.example.ui.theme.LocalEraStyle
import com.example.viewmodel.ExportUiState
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope

@Composable
fun RankingsAndExportScreen(
    session: RankingSession,
    songMedia: Map<String, SongMediaInfo>,
    exportState: ExportUiState,
    youtubeExportRepository: YouTubeExportRepository,
    onExportWithToken: (
        accessToken: String,
        playlistTitle: String,
        defaultVersion: ExportVersion,
        perSongVersions: Map<String, ExportVersion>,
        entries: List<RankedSongEntry>
    ) -> Unit,
    onResetExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val eraStyle = LocalEraStyle.current

    val tierOptions = listOf(10, 25, 50)
    var selectedTier by remember { mutableIntStateOf(10) }
    var globalVersion by remember { mutableStateOf(ExportVersion.LATEST_RELEASED) }
    var perSongVersions by remember(session.id) { mutableStateOf<Map<String, ExportVersion>>(emptyMap()) }
    var playlistTitle by remember(selectedTier, globalVersion) {
        mutableStateOf("My Top $selectedTier Beatles (${globalVersion.shortLabel})")
    }
    var authHintError by remember { mutableStateOf<String?>(null) }

    val fullRankedList = remember(session.songScores, session.nowhereLandVaultSongIds) {
        RankingEngine.buildRankedList(session)
    }
    val displayedSongs = remember(fullRankedList, selectedTier) {
        fullRankedList.take(selectedTier)
    }

    val customCount = remember(displayedSongs, perSongVersions, globalVersion) {
        displayedSongs.count { entry ->
            val v = perSongVersions[entry.song.id]
            v != null && v != globalVersion
        }
    }

    // Google Play Services AuthorizationClient launcher for YouTube playlist write scope
    val ytAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            try {
                val authResult = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    authHintError = null
                    onExportWithToken(token, playlistTitle, globalVersion, perSongVersions, displayedSongs)
                } else {
                    authHintError = "YouTube access token wasn't returned. You can still share or open tracks directly in YouTube Music below."
                }
            } catch (e: Exception) {
                authHintError = e.localizedMessage ?: "YouTube authorization was cancelled."
            }
        } else {
            authHintError = "YouTube authorization was dismissed. Use the instant YouTube Music links below anytime."
        }
    }

    fun requestYouTubeExport() {
        authHintError = null
        val authRequest = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(YouTubeExportRepository.YOUTUBE_SCOPE)))
            .build()
        Identity.getAuthorizationClient(context)
            .authorize(authRequest)
            .addOnSuccessListener { authorizationResult ->
                if (authorizationResult.hasResolution()) {
                    val pendingIntent = authorizationResult.pendingIntent
                    if (pendingIntent != null) {
                        ytAuthLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    } else {
                        authHintError = "Unable to open Google YouTube consent prompt."
                    }
                } else {
                    val token = authorizationResult.accessToken
                    if (!token.isNullOrBlank()) {
                        onExportWithToken(token, playlistTitle, globalVersion, perSongVersions, displayedSongs)
                    } else {
                        authHintError = "Could not retrieve YouTube token."
                    }
                }
            }
            .addOnFailureListener { e ->
                authHintError = "Direct YouTube OAuth unavailable (${e.localizedMessage ?: "check API enablement"}). Use Share List or Open in YouTube Music below!"
            }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top 10 / Top 25 / Top 50 Segmented Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "YOUR BEATLES RANKINGS",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        tierOptions.forEachIndexed { idx, tier ->
                            SegmentedButton(
                                selected = selectedTier == tier,
                                onClick = { selectedTier = tier },
                                shape = SegmentedButtonDefaults.itemShape(idx, tierOptions.size),
                                modifier = Modifier.testTag("tier_top_$tier")
                            ) {
                                Text("Top $tier")
                            }
                        }
                    }
                }
            }

            // YouTube Music Export Studio Card
            item {
                BrassPlaqueCard(
                    emphasized = true,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "EXPORT TO YOUTUBE MUSIC",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Apply an edition to all songs below, or customize individual songs on each row. Strictly matches playable official Beatles catalog tracks:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Top Master Buttons: Latest released version | Remastered | Mono (sets all songs!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ExportVersion.entries.forEach { version ->
                                FilterChip(
                                    selected = globalVersion == version && customCount == 0,
                                    onClick = {
                                        globalVersion = version
                                        perSongVersions = emptyMap()
                                    },
                                    label = {
                                        Text(
                                            text = when (version) {
                                                ExportVersion.LATEST_RELEASED -> "Latest"
                                                ExportVersion.REMASTERED -> "Remastered"
                                                ExportVersion.MONO -> "Mono"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_version_${version.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = if (customCount > 0) {
                                "Default: ${globalVersion.displayName} · $customCount song${if (customCount == 1) "" else "s"} customized individually below"
                            } else {
                                "All songs: ${globalVersion.displayName} — ${globalVersion.description}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = playlistTitle,
                            onValueChange = { playlistTitle = it },
                            label = { Text("Playlist Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        when (exportState) {
                            is ExportUiState.Exporting -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Verifying & adding ${exportState.current}/${exportState.total}: ${exportState.trackTitle}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    LinearProgressIndicator(
                                        progress = {
                                            if (exportState.total > 0) exportState.current.toFloat() / exportState.total.toFloat() else 0f
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            is ExportUiState.Success -> {
                                val res = exportState.result
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(eraStyle.cardCornerRadius),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (res.verifiedPlaylistItemCount > 0) Icons.Default.CheckCircle else Icons.Default.Warning,
                                                contentDescription = null
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (res.verifiedPlaylistItemCount > 0) {
                                                    "Playlist ready! ${res.verifiedPlaylistItemCount} official playable track${if (res.verifiedPlaylistItemCount == 1) "" else "s"} confirmed in YouTube Music."
                                                } else {
                                                    "Playlist created, but 0 strict official matches were available in your region."
                                                },
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }

                                        if (res.quotaLimited) {
                                            Text(
                                                text = "YouTube API daily quota was reached mid-export — remaining tracks were skipped.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }

                                        if (res.missedTracks.isNotEmpty()) {
                                            Text(
                                                text = "Skipped (${res.missedTracks.size}): " +
                                                    res.missedTracks.joinToString("; ") { "${it.title} [${it.version.shortLabel}]" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }

                                        Button(
                                            onClick = {
                                                val intent = Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse(res.youtubeMusicUrl)
                                                )
                                                context.startActivity(intent)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Open Playlist in YouTube Music")
                                        }
                                    }
                                }
                            }

                            is ExportUiState.Error -> {
                                Text(
                                    text = exportState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            ExportUiState.Idle -> Unit
                        }

                        if (authHintError != null) {
                            Text(
                                text = authHintError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AntiqueBrassButton(
                                text = "Build in YT Music",
                                icon = Icons.Default.PlaylistAdd,
                                onClick = {
                                    onResetExport()
                                    requestYouTubeExport()
                                },
                                enabled = exportState !is ExportUiState.Exporting && displayedSongs.isNotEmpty(),
                                height = 52.dp,
                                modifier = Modifier
                                    .weight(1.35f)
                                    .testTag("export_youtube_music_button")
                            )

                            AntiqueBrassSecondaryButton(
                                text = "Share List",
                                icon = Icons.Default.Share,
                                onClick = {
                                    val shareText = youtubeExportRepository.buildShareableTracklist(
                                        title = playlistTitle,
                                        defaultVersion = globalVersion,
                                        perSongVersions = perSongVersions,
                                        entries = displayedSongs
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, playlistTitle)
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Beatles Playlist"))
                                },
                                darkPlate = false,
                                height = 52.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_tracklist_button")
                            )
                        }
                    }
                }
            }

            // Ranked Song Rows with individual per-song 3-way export version pills
            items(displayedSongs, key = { it.song.id }) { entry ->
                val songVersion = perSongVersions[entry.song.id] ?: globalVersion
                RankedSongRow(
                    entry = entry,
                    media = songMedia[entry.song.id],
                    selectedVersion = songVersion,
                    onSelectVersion = { chosen ->
                        perSongVersions = perSongVersions + (entry.song.id to chosen)
                    },
                    onOpenInYouTubeMusic = {
                        val url = youtubeExportRepository.buildYouTubeMusicSearchUrl(entry, songVersion)
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun RankedSongRow(
    entry: RankedSongEntry,
    media: SongMediaInfo?,
    selectedVersion: ExportVersion,
    onSelectVersion: (ExportVersion) -> Unit,
    onOpenInYouTubeMusic: () -> Unit
) {
    BrassPlaqueCard(
        emphasized = entry.savedInNowhereLandVault || entry.rank <= 3,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "#${entry.rank}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = if (entry.rank <= 3) AntiqueBrassDeep else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(42.dp)
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                ) {
                    if (!media?.artworkUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = media?.artworkUrl,
                            contentDescription = "${entry.song.album} cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            loading = { AlbumCoverFallback(song = entry.song) },
                            error = { AlbumCoverFallback(song = entry.song) }
                        )
                    } else {
                        AlbumCoverFallback(song = entry.song)
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.song.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${entry.song.album} (${entry.song.year}) · ${entry.standing.rating} pts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (entry.savedInNowhereLandVault) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Nowhere Land Vault",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Nowhere Land Vault",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (entry.standing.hallOfChampions) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = "Hall of Champions",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Best Streak: ${entry.standing.bestStreak}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (entry.standing.wins > 0 || entry.standing.losses > 0) {
                            Text(
                                text = "${entry.standing.wins}W–${entry.standing.losses}L",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                IconButton(onClick = onOpenInYouTubeMusic) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open ${entry.song.title} in YouTube Music"
                    )
                }
            }

            // Compact per-song 3-way edition selector: Latest | Remastered | Mono
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExportVersion.entries.forEach { version ->
                    val active = selectedVersion == version
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(
                            1.dp,
                            if (active) AntiqueBrassLight else AntiqueBrassMid.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clickable { onSelectVersion(version) }
                            .testTag("song_version_${entry.song.id}_${version.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = version.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
