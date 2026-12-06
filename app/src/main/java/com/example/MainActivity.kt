package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.AudioCoordinator
import com.example.auth.GoogleAuthHelper
import com.example.data.FirestoreSessionRepository
import com.example.data.ITunesMediaRepository
import com.example.data.YouTubeExportRepository
import com.example.domain.AudioSlotCatalog
import com.example.model.BeatlesEra
import com.example.ui.components.EraBackdropCanvas
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.BadgeCelebrationDialog
import com.example.ui.screens.CatalogSetupScreen
import com.example.ui.screens.EraTransitionStageScreen
import com.example.ui.screens.LandingAuthScreen
import com.example.ui.screens.NowhereLandVaultDialog
import com.example.ui.screens.RankingsAndExportScreen
import com.example.ui.screens.VaultAndBadgesScreen
import com.example.ui.theme.TopOfTheSlideTheme
import com.example.viewmodel.GameOverlayEvent
import com.example.viewmodel.RankingViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TopOfTheSlideApp()
        }
    }
}

@Composable
fun TopOfTheSlideApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mediaRepository = remember { ITunesMediaRepository() }
    val sharedAudioCoordinator = remember { AudioCoordinator(appContext, mediaRepository) }
    val landingAudioState by sharedAudioCoordinator.state.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose {
            sharedAudioCoordinator.release()
        }
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var passedLandingScreen by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                passedLandingScreen = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null || !passedLandingScreen) {
        LandingAuthScreen(
            isSignedIn = currentUser != null,
            audioState = landingAudioState,
            onPlayStartIntro = { onFinished ->
                sharedAudioCoordinator.playSlotClip(
                    slotKey = AudioSlotCatalog.LANDING_INTRO_KEY,
                    officialSongTitle = "Helter Skelter",
                    label = "Intro",
                    maxDurationMs = 10_000L,
                    fadeOutMs = 1_800L,
                    onFinished = onFinished
                )
            },
            onStopAudio = { sharedAudioCoordinator.stopAll() },
            onProceedSignedIn = { passedLandingScreen = true },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = currentUser!!.uid
        val displayName = currentUser?.displayName ?: currentUser?.email ?: "Beatles Fan"
        key(uid) {
            AuthenticatedBeatlesShell(
                userId = uid,
                userDisplayName = displayName,
                mediaRepository = mediaRepository,
                audioCoordinator = sharedAudioCoordinator,
                onSignOut = {
                    sharedAudioCoordinator.stopAll()
                    GoogleAuthHelper.signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = {
                            passedLandingScreen = false
                            currentUser = null
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedBeatlesShell(
    userId: String,
    userDisplayName: String,
    mediaRepository: ITunesMediaRepository,
    audioCoordinator: AudioCoordinator,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: RankingViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                RankingViewModel(
                    userId = userId,
                    repository = FirestoreSessionRepository(context.applicationContext),
                    mediaRepository = mediaRepository,
                    audioCoordinator = audioCoordinator,
                    youtubeExportRepository = YouTubeExportRepository()
                )
            }
        }
    )

    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val songMedia by viewModel.songMedia.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val lastStatusBanner by viewModel.lastStatusBanner.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val vaultLockedSongIds by viewModel.vaultLockedSongIdsForMatchup.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(errorBanner) {
        if (!errorBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(errorBanner!!)
            viewModel.dismissErrorBanner()
        }
    }

    val currentSession = activeSession
    if (currentSession == null) {
        TopOfTheSlideTheme(era = BeatlesEra.ERA_1_EARLY_YEARS) {
            CatalogSetupScreen(
                userDisplayName = userDisplayName,
                sessionsState = sessionsState,
                filters = filters,
                onUpdateFilters = viewModel::updateFilters,
                onStartNewSession = viewModel::startNewSession,
                onResumeSession = viewModel::resumeSession,
                onDeleteSession = viewModel::deleteSession,
                onSignOut = onSignOut
            )
        }
        return
    }

    // Full-screen moving-card Era transition stage (Era Complete + Vault Opening -> New Era Gate -> Surprise Hidden Era 6: Nowhere Land)
    val headOverlay = activeOverlay
    if (headOverlay is GameOverlayEvent.EraComplete ||
        headOverlay is GameOverlayEvent.EraGate ||
        headOverlay is GameOverlayEvent.NowhereLandSurpriseEraGate
    ) {
        EraTransitionStageScreen(
            event = headOverlay,
            currentVaultSongIds = currentSession.nowhereLandVaultSongIds,
            audioState = audioState,
            onOpenVaultForNextEra = viewModel::openVaultOnEraComplete,
            onAdvanceToNextEra = viewModel::advanceFromEraComplete,
            onReplayEraAudio = viewModel::replayEraGateAudio,
            onEnterEra = viewModel::enterEraFromGate,
            onReplayNowhereLandAudio = viewModel::replayNowhereLandEra6Audio,
            onEnterNowhereLandEra6 = viewModel::enterNowhereLandEra6
        )
        return
    }

    var selectedTab by remember(currentSession.id) {
        mutableIntStateOf(if (currentSession.completed) 1 else 0)
    }

    BackHandler(enabled = true) {
        if (selectedTab != 0) {
            selectedTab = 0
        } else {
            viewModel.leaveActiveSession()
        }
    }

    val isNowhereLandEra6 = currentSession.inPlayoff && !currentSession.completed
    val era6TotalMatches = (minOf(com.example.domain.RankingEngine.NOWHERE_LAND_TOP_ROSTER_SIZE, currentSession.totalSongs) - 1)
        .coerceAtLeast(1)
    val era6RemainingMatches = (currentSession.remainingQueueIds.size + 1).coerceIn(1, era6TotalMatches)
    val nowhereLandMatchIndex = if (isNowhereLandEra6) {
        (era6TotalMatches - era6RemainingMatches).coerceIn(0, 9)
    } else {
        0
    }

    TopOfTheSlideTheme(
        era = currentSession.activeEra,
        isNowhereLandEra6 = isNowhereLandEra6,
        nowhereLandMatchIndex = nowhereLandMatchIndex
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.MusicNote, contentDescription = "Arena") },
                        label = { Text("Duel") },
                        modifier = Modifier.testTag("nav_arena")
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.FormatListNumbered, contentDescription = "Top Rankings") },
                        label = { Text("Top 10/25/50") },
                        modifier = Modifier.testTag("nav_rankings")
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.EmojiEvents, contentDescription = "Vault and Badges") },
                        label = { Text("Vault & Badges") },
                        modifier = Modifier.testTag("nav_vault_badges")
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                EraBackdropCanvas(
                    era = currentSession.activeEra,
                    fullGateHero = false,
                    isNowhereLandEra6 = isNowhereLandEra6,
                    nowhereLandMatchIndex = nowhereLandMatchIndex
                )

                when (selectedTab) {
                    0 -> ArenaScreen(
                        session = currentSession,
                        songMedia = songMedia,
                        audioState = audioState,
                        lastStatusBanner = lastStatusBanner,
                        canUndo = canUndo,
                        vaultLockedSongIdsForMatchup = vaultLockedSongIds,
                        onVote = viewModel::recordVote,
                        onRequestVaultSong = viewModel::requestVaultFromMatchup,
                        onTogglePreview = viewModel::toggleSongPreview,
                        onUndo = viewModel::undoLastVote,
                        onSetPhaseOverride = viewModel::setPhaseOverride,
                        onDeleteVaultSong = viewModel::deleteSongFromNowhereLandVault,
                        onOpenVaultTab = { selectedTab = 2 },
                        onOpenRankingsTab = { selectedTab = 1 },
                        onBackToSetup = viewModel::leaveActiveSession
                    )
                    1 -> RankingsAndExportScreen(
                        session = currentSession,
                        songMedia = songMedia,
                        exportState = exportState,
                        youtubeExportRepository = viewModel.youtubeExportRepository,
                        onExportWithToken = viewModel::exportToYouTubeMusic,
                        onResetExport = viewModel::resetExportState
                    )
                    2 -> VaultAndBadgesScreen(
                        session = currentSession,
                        songMedia = songMedia,
                        audioCoordinator = audioCoordinator,
                        audioState = audioState,
                        onDeleteVaultSong = viewModel::deleteSongFromNowhereLandVault,
                        onTestPlaySlot = viewModel::testPlayAudioSlot,
                        onStopAudio = { audioCoordinator.stopAll() }
                    )
                }
            }
        }

        // Sequential non-overlapping overlays (Streak/Breaker Badge -> Optional Streak-Breaker Vault Rescue -> Vault Trivia Gate)
        when (headOverlay) {
            is GameOverlayEvent.BadgeReveal -> {
                val defeatedId = headOverlay.badgeEvent.defeatedSongId
                val canSaveDefeated = !currentSession.inPlayoff &&
                    !currentSession.completed &&
                    !defeatedId.isNullOrBlank() &&
                    defeatedId !in currentSession.nowhereLandVaultSongIds
                BadgeCelebrationDialog(
                    badgeEvent = headOverlay.badgeEvent,
                    extraNote = headOverlay.extraNote,
                    audioState = audioState,
                    canSaveDefeatedToVault = canSaveDefeated,
                    vaultSlotCount = currentSession.nowhereLandVaultSongIds.size,
                    onSaveDefeatedToVault = viewModel::requestVaultFromStreakBreaker,
                    onDismiss = viewModel::dismissCurrentBadgeOverlay
                )
            }
            is GameOverlayEvent.NowhereLandVaultPrompt -> {
                NowhereLandVaultDialog(
                    prompt = headOverlay,
                    currentVaultSongIds = currentSession.nowhereLandVaultSongIds,
                    audioState = audioState,
                    onDeleteVaultSlotBeforeTrivia = viewModel::deleteVaultSlotAndStartTrivia,
                    onSubmitAnswer = viewModel::submitTriviaAnswer,
                    onReplaceVaultSlot = viewModel::replaceVaultSlotAndSave,
                    onClose = viewModel::declineOrCloseNowhereLandVault
                )
            }
            is GameOverlayEvent.EraComplete,
            is GameOverlayEvent.EraGate,
            is GameOverlayEvent.NowhereLandSurpriseEraGate,
            null -> Unit
        }
    }
}
