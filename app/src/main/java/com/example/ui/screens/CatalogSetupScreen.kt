package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BeatlesCatalogData
import com.example.domain.BadgeId
import com.example.model.BeatlesEra
import com.example.model.CatalogFilters
import com.example.model.CatalogGroup
import com.example.model.RankingSession
import com.example.ui.components.AntiqueBrassButton
import com.example.ui.components.AntiqueBrassSecondaryButton
import com.example.ui.components.BrassPlaqueCard
import com.example.ui.components.EraBackdropCanvas
import com.example.ui.theme.LocalEraStyle
import com.example.viewmodel.SessionsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogSetupScreen(
    userDisplayName: String,
    sessionsState: SessionsUiState,
    filters: CatalogFilters,
    onUpdateFilters: ((CatalogFilters) -> CatalogFilters) -> Unit,
    onStartNewSession: (String) -> Unit,
    onResumeSession: (RankingSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val eraStyle = LocalEraStyle.current
    var sessionName by remember { mutableStateOf("My Beatles Catalog Run") }

    val matchingSongCount by remember(filters) {
        derivedStateOf { BeatlesCatalogData.filterSongs(filters).size }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "The Top of the Slide",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Signed in as $userDisplayName",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Sign out"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            EraBackdropCanvas(era = BeatlesEra.ERA_1_EARLY_YEARS)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Saved Cloud Sessions (Resume)
                when (sessionsState) {
                    is SessionsUiState.Loading -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(eraStyle.cardCornerRadius),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(eraStyle.cardBorderWidth, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text("Loading your saved cloud sessions...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    is SessionsUiState.Error -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(eraStyle.cardCornerRadius),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "Cloud sync note: ${sessionsState.message}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    is SessionsUiState.Success -> {
                        if (sessionsState.sessions.isNotEmpty()) {
                            item {
                                Text(
                                    text = "RESUME SAVED RUNS",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            items(sessionsState.sessions, key = { it.id }) { session ->
                                SavedSessionCard(
                                    session = session,
                                    onResume = { onResumeSession(session) },
                                    onDelete = { onDeleteSession(session.id) }
                                )
                            }
                        }
                    }
                }

                // New Ranking Session Configuration
                item {
                    Text(
                        text = "CONFIGURE NEW BEATLES RANKING",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                item {
                    BrassPlaqueCard(
                        emphasized = true,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = sessionName,
                                onValueChange = { if (it.length <= 80) sessionName = it },
                                label = { Text("Ranking Run Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("session_name_input")
                            )

                            HorizontalDivider()

                            CatalogToggleRow(
                                icon = Icons.Default.Album,
                                title = CatalogGroup.OFFICIAL_STUDIO.displayName,
                                subtitle = CatalogGroup.OFFICIAL_STUDIO.subtitle,
                                checked = filters.includeOfficial,
                                testTag = "toggle_official_catalog",
                                onCheckedChange = { checked ->
                                    onUpdateFilters { it.copy(includeOfficial = checked) }
                                }
                            )

                            CatalogToggleRow(
                                icon = Icons.Default.Radio,
                                title = CatalogGroup.LIVE_BBC.displayName,
                                subtitle = CatalogGroup.LIVE_BBC.subtitle,
                                checked = filters.includeBbc,
                                testTag = "toggle_bbc_catalog",
                                onCheckedChange = { checked ->
                                    onUpdateFilters { it.copy(includeBbc = checked) }
                                }
                            )

                            CatalogToggleRow(
                                icon = Icons.Default.LibraryMusic,
                                title = CatalogGroup.ANTHOLOGY.displayName,
                                subtitle = CatalogGroup.ANTHOLOGY.subtitle,
                                checked = filters.includeAnthology,
                                testTag = "toggle_anthology_catalog",
                                onCheckedChange = { checked ->
                                    onUpdateFilters { it.copy(includeAnthology = checked) }
                                }
                            )

                            CatalogToggleRow(
                                icon = Icons.Default.EmojiEvents,
                                title = CatalogGroup.LOVE.displayName,
                                subtitle = CatalogGroup.LOVE.subtitle,
                                checked = filters.includeLove,
                                testTag = "toggle_love_catalog",
                                onCheckedChange = { checked ->
                                    onUpdateFilters { it.copy(includeLove = checked) }
                                }
                            )

                            HorizontalDivider()

                            CatalogToggleRow(
                                icon = Icons.Default.Refresh,
                                title = "Include Duplicate Titles & Alternate Takes",
                                subtitle = "Keep same-title alternate takes from Anthology, Live at the BBC & deluxe re-releases",
                                checked = filters.includeDuplicates,
                                testTag = "toggle_duplicates",
                                onCheckedChange = { checked ->
                                    onUpdateFilters { it.copy(includeDuplicates = checked) }
                                }
                            )

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(eraStyle.cardCornerRadius)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Selected Song Pool",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "$matchingSongCount songs",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            AntiqueBrassButton(
                                text = "ENTER ERA I · START RANKING",
                                icon = Icons.Default.PlayArrow,
                                onClick = { onStartNewSession(sessionName) },
                                enabled = matchingSongCount >= 2,
                                height = 58.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("start_ranking_button")
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun CatalogToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SavedSessionCard(
    session: RankingSession,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    val pct = (session.progressFraction * 100).toInt()
    BrassPlaqueCard(
        emphasized = session.completed,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.sessionName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Era ${session.activeEra.number}: ${session.activeEra.title} · ${session.completedComparisons} votes · ${session.nowhereLandVaultSongIds.size}/4 Vault · ${session.unlockedBadgeIds.size}/${BadgeId.entries.size} Badges",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete session"
                    )
                }
            }
            LinearProgressIndicator(
                progress = { session.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (session.completed) "Completed · Top 10 / 25 / 50 Ready" else "$pct% of ${session.totalSongs} songs",
                    style = MaterialTheme.typography.labelMedium
                )
                AntiqueBrassSecondaryButton(
                    text = if (session.completed) "View Rankings" else "Resume",
                    onClick = onResume,
                    darkPlate = false,
                    height = 44.dp,
                    modifier = Modifier.testTag("resume_session_${session.id}")
                )
            }
        }
    }
}
