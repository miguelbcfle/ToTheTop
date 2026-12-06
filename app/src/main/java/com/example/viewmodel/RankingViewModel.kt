package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioCoordinator
import com.example.audio.AudioPlaybackState
import com.example.data.BeatlesCatalogData
import com.example.data.FirestoreSessionRepository
import com.example.data.ITunesMediaRepository
import com.example.data.YouTubeExportRepository
import com.example.data.YouTubeExportResult
import com.example.domain.AudioSlotCatalog
import com.example.domain.BadgeEvent
import com.example.domain.BadgeId
import com.example.domain.BadgeManager
import com.example.domain.BeatlesTriviaBank
import com.example.domain.BeatlesTriviaQuestion
import com.example.domain.NowhereLandVaultVariant
import com.example.domain.RankingEngine
import com.example.model.BeatlesEra
import com.example.model.CatalogFilters
import com.example.model.CatalogSong
import com.example.model.ExportVersion
import com.example.model.RankedSongEntry
import com.example.model.RankingSession
import com.example.model.SongMediaInfo
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface SessionsUiState {
    data object Loading : SessionsUiState
    data class Success(val sessions: List<RankingSession>) : SessionsUiState
    data class Error(val message: String) : SessionsUiState
}

enum class VaultRequestSource {
    ACTIVE_MATCHUP,
    STREAK_BREAKER
}

/**
 * Strictly ordered presentation queue items so multiple badges, the Nowhere Land Vault,
 * Era Gates, and the Surprise Hidden Era 6: Nowhere Land NEVER display or play audio simultaneously.
 */
sealed interface GameOverlayEvent {
    data class BadgeReveal(
        val badgeEvent: BadgeEvent,
        val extraNote: String? = null
    ) : GameOverlayEvent

    data class NowhereLandVaultPrompt(
        val variant: NowhereLandVaultVariant,
        val candidateSong: CatalogSong,
        val source: VaultRequestSource,
        val streakCount: Int = 0,
        val stage: VaultPromptStage = VaultPromptStage.TRIVIA_QUESTION,
        val activeQuestion: BeatlesTriviaQuestion? = null,
        val selectedOptionIndex: Int? = null,
        val answeredCorrectly: Boolean? = null,
        val allQuestionsExhausted: Boolean = false
    ) : GameOverlayEvent

    data class EraComplete(
        val completedEra: BeatlesEra,
        val nextEra: BeatlesEra? = null,
        val completedComparisons: Int,
        val vaultOpenedForNextEra: Boolean = false,
        val releasedSongCount: Int = 0,
        val isLeadingToNowhereLand: Boolean = false
    ) : GameOverlayEvent

    data class EraGate(val era: BeatlesEra) : GameOverlayEvent

    data class NowhereLandSurpriseEraGate(
        val releasedVaultSongTitles: List<String>,
        val totalTopContenders: Int
    ) : GameOverlayEvent
}

enum class VaultPromptStage {
    FULL_VAULT_PRECHECK,
    TRIVIA_QUESTION,
    TRIVIA_WRONG,
    CHOOSE_SLOT_REPLACEMENT
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val current: Int, val total: Int, val trackTitle: String) : ExportUiState
    data class Success(val result: YouTubeExportResult) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

class RankingViewModel(
    private val userId: String,
    private val repository: FirestoreSessionRepository,
    private val mediaRepository: ITunesMediaRepository,
    val audioCoordinator: AudioCoordinator,
    val youtubeExportRepository: YouTubeExportRepository
) : ViewModel() {

    val sessionsState: StateFlow<SessionsUiState> = repository.observeSessions(userId)
        .map<List<RankingSession>, SessionsUiState> { SessionsUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(SessionsUiState.Error(rootError.message ?: "Unable to sync your ranking sessions."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SessionsUiState.Loading
        )

    private val _activeSession = MutableStateFlow<RankingSession?>(null)
    val activeSession: StateFlow<RankingSession?> = _activeSession.asStateFlow()

    private val _filters = MutableStateFlow(CatalogFilters())
    val filters: StateFlow<CatalogFilters> = _filters.asStateFlow()

    private val _songMedia = MutableStateFlow<Map<String, SongMediaInfo>>(emptyMap())
    val songMedia: StateFlow<Map<String, SongMediaInfo>> = _songMedia.asStateFlow()

    private val _overlayQueue = MutableStateFlow<List<GameOverlayEvent>>(emptyList())
    val activeOverlay: StateFlow<GameOverlayEvent?> = _overlayQueue
        .map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    private val _lastStatusBanner = MutableStateFlow<String?>(null)
    val lastStatusBanner: StateFlow<String?> = _lastStatusBanner.asStateFlow()

    private val _undoSnapshot = MutableStateFlow<RankingSession?>(null)
    val canUndo: StateFlow<Boolean> = _undoSnapshot
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), false)

    /**
     * Tracks song IDs whose Vault trivia attempt failed during the CURRENT head-to-head matchup,
     * ensuring a missed trivia attempt keeps the Vault locked for that duel until voted on.
     */
    private val _vaultLockedSongIdsForMatchup = MutableStateFlow<Set<String>>(emptySet())
    val vaultLockedSongIdsForMatchup: StateFlow<Set<String>> = _vaultLockedSongIdsForMatchup.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    val audioState: StateFlow<AudioPlaybackState> = audioCoordinator.state

    fun updateFilters(transform: (CatalogFilters) -> CatalogFilters) {
        _filters.update(transform)
    }

    fun startNewSession(sessionName: String) {
        val currentFilters = _filters.value
        if (!currentFilters.hasAnyCatalogSelected) {
            _errorBanner.value = "Please enable at least one Beatles catalog to begin."
            return
        }
        val sessionId = "run_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val newSession = RankingEngine.createNewSession(
            userId = userId,
            sessionId = sessionId,
            sessionName = sessionName,
            filters = currentFilters
        )
        _activeSession.value = newSession
        _undoSnapshot.value = null
        _lastStatusBanner.value = null
        _vaultLockedSongIdsForMatchup.value = emptySet()
        _overlayQueue.value = emptyList()

        // Present Era 1 Gate right at the start of the run
        enqueueEvents(listOf(GameOverlayEvent.EraGate(BeatlesEra.ERA_1_EARLY_YEARS)))
        prefetchUpcomingMedia(newSession)

        viewModelScope.launch {
            val result = repository.createSession(sessionId, newSession)
            if (result.isFailure) {
                _errorBanner.value = "Saved locally — cloud sync hit an error: ${result.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun resumeSession(session: RankingSession) {
        audioCoordinator.stopAll()
        _activeSession.value = session
        _undoSnapshot.value = null
        _lastStatusBanner.value = null
        _vaultLockedSongIdsForMatchup.value = emptySet()
        _overlayQueue.value = emptyList()
        if (!session.completed && !session.inPlayoff && session.highestEraGateShown < session.naturalEra.number) {
            enqueueEvents(listOf(GameOverlayEvent.EraGate(session.naturalEra)))
        }
        prefetchUpcomingMedia(session)
    }

    fun leaveActiveSession() {
        audioCoordinator.stopAll()
        _overlayQueue.value = emptyList()
        _vaultLockedSongIdsForMatchup.value = emptySet()
        _activeSession.value = null
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            val result = repository.deleteSession(sessionId)
            if (result.isFailure) {
                _errorBanner.value = "Could not delete session: ${result.exceptionOrNull()?.localizedMessage}"
            } else if (_activeSession.value?.id == sessionId) {
                _activeSession.value = null
            }
        }
    }

    fun recordVote(winnerId: String) {
        val current = _activeSession.value ?: return
        if (current.completed || _overlayQueue.value.isNotEmpty()) return

        audioCoordinator.stopAll()
        _undoSnapshot.value = current
        _vaultLockedSongIdsForMatchup.value = emptySet()

        val outcome = RankingEngine.recordVote(current, winnerId)
        _activeSession.value = outcome.updatedSession
        _lastStatusBanner.value = outcome.statusBanner

        // Strictly prioritized sequential queue so audios NEVER overlap:
        // 1. Streak / Streak Breaker Badge (Eras 1–5 only; zero badges in Era 6!)
        // 2. Era 1–4 Complete Card -> Next Era Gate Transition Screen
        // 3. Surprise Hidden Era 6: Nowhere Land Entrance Card (always triggered when Era 5 ends!)
        val eventsToQueue = buildList {
            outcome.streakOrBreakerBadge?.let { add(GameOverlayEvent.BadgeReveal(it)) }
            if (outcome.completedEra != null && outcome.nextEraGate != null) {
                add(
                    GameOverlayEvent.EraComplete(
                        completedEra = outcome.completedEra,
                        nextEra = outcome.nextEraGate,
                        completedComparisons = outcome.updatedSession.completedComparisons
                    )
                )
            }
            outcome.nextEraGate?.let { add(GameOverlayEvent.EraGate(it)) }
            outcome.enteredNowhereLandEra6?.let { transition ->
                // Leaving Era 5 first shows Era 5 Complete with "The End?..." button -> clicking leads into Era 6!
                add(
                    GameOverlayEvent.EraComplete(
                        completedEra = BeatlesEra.ERA_5_ABBEY_ROAD,
                        nextEra = null,
                        completedComparisons = outcome.updatedSession.completedComparisons,
                        isLeadingToNowhereLand = true
                    )
                )
                val releasedTitles = transition.releasedVaultSongIds.mapNotNull { id ->
                    BeatlesCatalogData.findById(id)?.title
                }
                add(
                    GameOverlayEvent.NowhereLandSurpriseEraGate(
                        releasedVaultSongTitles = releasedTitles,
                        totalTopContenders = transition.totalTopContenders
                    )
                )
            }
        }
        if (eventsToQueue.isNotEmpty()) {
            enqueueEvents(eventsToQueue)
        }

        prefetchUpcomingMedia(outcome.updatedSession)
        persistActiveSession(outcome.updatedSession)
    }

    fun undoLastVote() {
        val prev = _undoSnapshot.value ?: return
        audioCoordinator.stopAll()
        _overlayQueue.value = emptyList()
        _vaultLockedSongIdsForMatchup.value = emptySet()
        _activeSession.value = prev
        _undoSnapshot.value = null
        _lastStatusBanner.value = "Last vote undone."
        prefetchUpcomingMedia(prev)
        persistActiveSession(prev)
    }

    fun setPhaseOverride(phase: Int) {
        val current = _activeSession.value ?: return
        if (current.inPlayoff && !current.completed) return
        val updated = current.copy(phaseOverride = phase.coerceIn(0, 5))
        _activeSession.value = updated
        viewModelScope.launch {
            if (current.completed) {
                repository.updateCosmeticPhase(current.id, updated.phaseOverride)
            } else {
                repository.updateActiveSession(updated)
            }
        }
    }

    /**
     * Opens the Nowhere Land Vault on the Era Complete card (end of Eras 1–4),
     * randomly scattering all vaulted songs into the upcoming Era's slice and freeing all 4 slots.
     */
    fun openVaultOnEraComplete() {
        val current = _activeSession.value ?: return
        val head = _overlayQueue.value.firstOrNull() as? GameOverlayEvent.EraComplete ?: return
        val nextEra = head.nextEra ?: return
        if (current.nowhereLandVaultSongIds.isEmpty() || current.inPlayoff) return

        val releasedCount = current.nowhereLandVaultSongIds.size
        val updated = RankingEngine.openVaultIntoNextEra(current)
        _activeSession.value = updated
        _undoSnapshot.value = null
        _lastStatusBanner.value = "Opened the Vault! $releasedCount song${if (releasedCount == 1) "" else "s"} shuffled into Era ${nextEra.number}."
        replaceHeadOverlay(
            head.copy(
                vaultOpenedForNextEra = true,
                releasedSongCount = releasedCount
            )
        )
        prefetchUpcomingMedia(updated)
        persistActiveSession(updated)
    }

    fun advanceFromEraComplete() {
        popCurrentOverlay(stopAudio = true)
    }

    fun enterEraFromGate(era: BeatlesEra) {
        val current = _activeSession.value
        if (current != null && era.number > current.highestEraGateShown) {
            val updated = current.copy(highestEraGateShown = era.number)
            _activeSession.value = updated
            persistActiveSession(updated)
        }
        popCurrentOverlay(stopAudio = true)
    }

    fun enterNowhereLandEra6() {
        popCurrentOverlay(stopAudio = true)
    }

    fun replayEraGateAudio(era: BeatlesEra) {
        audioCoordinator.playSlotClip(
            slotKey = era.audioSlotKey,
            officialSongTitle = era.gateSongTitle,
            label = "Era ${era.number} · ${era.gateSongTitle}",
            startMs = era.gateStartMs,
            maxDurationMs = era.gateDurationMs,
            fadeOutMs = 1_800L,
            allowQuarrymen = era == BeatlesEra.ERA_1_EARLY_YEARS,
            preferredSearchQuery = era.preferredSearchQuery
        )
    }

    fun replayNowhereLandEra6Audio() {
        audioCoordinator.playSlotClip(
            slotKey = AudioSlotCatalog.ERA_6_NOWHERE_LAND_KEY,
            officialSongTitle = "Nowhere Man",
            label = "Era 6 · Nowhere Man",
            startMs = 0L,
            maxDurationMs = 10_000L,
            fadeOutMs = 1_800L
        )
    }

    fun dismissCurrentBadgeOverlay() {
        popCurrentOverlay(stopAudio = true)
    }

    // === REDESIGNED NOWHERE LAND VAULT (MATCHUP SAVE & STREAK BREAKER RESCUE) ===

    fun requestVaultFromMatchup(songId: String) {
        val current = _activeSession.value ?: return
        if (current.completed || current.inPlayoff || _overlayQueue.value.isNotEmpty()) return
        if (songId != current.currentChampionId && songId != current.currentChallengerId) return
        if (songId in current.nowhereLandVaultSongIds) return
        if (songId in _vaultLockedSongIdsForMatchup.value) {
            _errorBanner.value = "Vault is sealed for this song in the current matchup."
            return
        }
        val candidate = BeatlesCatalogData.findById(songId) ?: return
        audioCoordinator.stopAll()
        val streakCount = if (songId == current.currentChampionId) current.currentStreak else 0
        if (current.nowhereLandVaultSongIds.size >= RankingEngine.MAX_VAULT_SLOTS) {
            openFullVaultPrecheck(
                candidate = candidate,
                source = VaultRequestSource.ACTIVE_MATCHUP,
                streakCount = streakCount,
                replaceHead = false
            )
        } else {
            launchVaultTriviaPrompt(
                current = current,
                candidate = candidate,
                source = VaultRequestSource.ACTIVE_MATCHUP,
                streakCount = streakCount,
                replaceHead = false
            )
        }
    }

    fun requestVaultFromStreakBreaker(defeatedSongId: String, streakCount: Int) {
        val current = _activeSession.value ?: return
        if (current.completed || current.inPlayoff) return
        if (defeatedSongId in current.nowhereLandVaultSongIds) return
        val candidate = BeatlesCatalogData.findById(defeatedSongId) ?: return
        audioCoordinator.stopAll()
        if (current.nowhereLandVaultSongIds.size >= RankingEngine.MAX_VAULT_SLOTS) {
            openFullVaultPrecheck(
                candidate = candidate,
                source = VaultRequestSource.STREAK_BREAKER,
                streakCount = streakCount,
                replaceHead = true
            )
        } else {
            launchVaultTriviaPrompt(
                current = current,
                candidate = candidate,
                source = VaultRequestSource.STREAK_BREAKER,
                streakCount = streakCount,
                replaceHead = true
            )
        }
    }

    private fun openFullVaultPrecheck(
        candidate: CatalogSong,
        source: VaultRequestSource,
        streakCount: Int,
        replaceHead: Boolean
    ) {
        val variant = BadgeManager.pickNowhereLandVaultVariant()
        val prompt = GameOverlayEvent.NowhereLandVaultPrompt(
            variant = variant,
            candidateSong = candidate,
            source = source,
            streakCount = streakCount,
            stage = VaultPromptStage.FULL_VAULT_PRECHECK
        )
        if (replaceHead) {
            replaceHeadOverlay(prompt)
            audioCoordinator.stopAll()
        } else {
            enqueueEvents(listOf(prompt))
        }
    }

    /**
     * When the Vault is full (4/4), deleting a vaulted song immediately frees a slot
     * (returning that song to the match pool) and launches the Beatles trivia lock.
     */
    fun deleteVaultSlotAndStartTrivia(songIdToDelete: String) {
        val current = _activeSession.value ?: return
        val head = _overlayQueue.value.firstOrNull() as? GameOverlayEvent.NowhereLandVaultPrompt ?: return
        if (current.completed || current.inPlayoff) return

        val updated = RankingEngine.removeFromNowhereLandVault(current, songIdToDelete)
        _activeSession.value = updated
        val deletedTitle = BeatlesCatalogData.findById(songIdToDelete)?.title ?: "Song"
        _lastStatusBanner.value = "\"$deletedTitle\" removed from Nowhere Land Vault and returned to the match pool."
        persistActiveSession(updated)

        launchVaultTriviaPrompt(
            current = updated,
            candidate = head.candidateSong,
            source = head.source,
            streakCount = head.streakCount,
            replaceHead = true,
            preferredVariant = head.variant
        )
    }

    private fun launchVaultTriviaPrompt(
        current: RankingSession,
        candidate: CatalogSong,
        source: VaultRequestSource,
        streakCount: Int,
        replaceHead: Boolean,
        preferredVariant: NowhereLandVaultVariant? = null
    ) {
        val variant = preferredVariant ?: BadgeManager.pickNowhereLandVaultVariant()
        val usedSet = current.usedTriviaQuestionIds.toSet()
        val nextQuestion = BeatlesTriviaBank.pickNextUnusedQuestion(usedSet)

        if (nextQuestion == null) {
            // All trivia questions in bank already used in this session -> allow direct save or slot pick
            val prompt = GameOverlayEvent.NowhereLandVaultPrompt(
                variant = variant,
                candidateSong = candidate,
                source = source,
                streakCount = streakCount,
                stage = VaultPromptStage.CHOOSE_SLOT_REPLACEMENT,
                allQuestionsExhausted = true
            )
            if (current.nowhereLandVaultSongIds.size >= RankingEngine.MAX_VAULT_SLOTS) {
                if (replaceHead) {
                    replaceHeadOverlay(prompt)
                    triggerOverlayAudio(prompt)
                } else {
                    enqueueEvents(listOf(prompt))
                }
            } else {
                if (replaceHead) replaceHeadOverlay(prompt) else _overlayQueue.update { listOf(prompt) + it }
                completeVaultSaveAndShowBadge(
                    current = current,
                    head = prompt,
                    replaceSongId = null
                )
            }
            return
        }

        val updatedSession = RankingEngine.markTriviaQuestionUsed(current, nextQuestion.id)
        _activeSession.value = updatedSession
        persistActiveSession(updatedSession)

        val prompt = GameOverlayEvent.NowhereLandVaultPrompt(
            variant = variant,
            candidateSong = candidate,
            source = source,
            streakCount = streakCount,
            stage = VaultPromptStage.TRIVIA_QUESTION,
            activeQuestion = nextQuestion,
            selectedOptionIndex = null,
            answeredCorrectly = null
        )

        if (replaceHead) {
            replaceHeadOverlay(prompt)
            // Keep audio SILENT while answering Beatles trivia — only play after a correct answer!
            audioCoordinator.stopAll()
        } else {
            enqueueEvents(listOf(prompt))
        }
    }

    fun submitTriviaAnswer(optionIndex: Int) {
        val current = _activeSession.value ?: return
        val head = _overlayQueue.value.firstOrNull() as? GameOverlayEvent.NowhereLandVaultPrompt ?: return
        val question = head.activeQuestion ?: return

        val isCorrect = optionIndex == question.correctIndex
        if (isCorrect) {
            if (current.nowhereLandVaultSongIds.size >= RankingEngine.MAX_VAULT_SLOTS) {
                val updatedPrompt = head.copy(
                    stage = VaultPromptStage.CHOOSE_SLOT_REPLACEMENT,
                    selectedOptionIndex = optionIndex,
                    answeredCorrectly = true
                )
                replaceHeadOverlay(updatedPrompt)
                // User answered correctly -> now play the Vault song while choosing a slot!
                val paired = updatedPrompt.variant.pairedBadge
                audioCoordinator.playSlotClip(
                    slotKey = paired.audioSlotKey,
                    officialSongTitle = paired.previewSongTitle,
                    label = "${paired.previewSongTitle} · ${paired.sampleWindowLabel}",
                    startMs = paired.sampleStartMs,
                    maxDurationMs = paired.sampleDurationMs,
                    fadeOutMs = BadgeId.BADGE_SAMPLE_FADE_MS
                )
            } else {
                completeVaultSaveAndShowBadge(
                    current = current,
                    head = head,
                    replaceSongId = null
                )
            }
        } else {
            // Wrong answer -> Vault remains sealed! Lock this song for the active matchup if applicable.
            if (head.source == VaultRequestSource.ACTIVE_MATCHUP) {
                _vaultLockedSongIdsForMatchup.update { it + head.candidateSong.id }
            }
            replaceHeadOverlay(
                head.copy(
                    stage = VaultPromptStage.TRIVIA_WRONG,
                    selectedOptionIndex = optionIndex,
                    answeredCorrectly = false
                )
            )
        }
    }

    fun replaceVaultSlotAndSave(songIdToDelete: String) {
        val current = _activeSession.value ?: return
        val head = _overlayQueue.value.firstOrNull() as? GameOverlayEvent.NowhereLandVaultPrompt ?: return
        completeVaultSaveAndShowBadge(
            current = current,
            head = head,
            replaceSongId = songIdToDelete
        )
    }

    private fun completeVaultSaveAndShowBadge(
        current: RankingSession,
        head: GameOverlayEvent.NowhereLandVaultPrompt,
        replaceSongId: String?
    ) {
        val fromMatchup = head.source == VaultRequestSource.ACTIVE_MATCHUP
        val saveOutcome = RankingEngine.saveToNowhereLandVaultWithBadge(
            session = current,
            songIdToSave = head.candidateSong.id,
            streakCount = head.streakCount,
            fromActiveMatchup = fromMatchup,
            replaceSongId = replaceSongId,
            preferredBadge = head.variant.pairedBadge
        )
        _activeSession.value = saveOutcome.updatedSession
        if (fromMatchup) {
            _undoSnapshot.value = null
            _vaultLockedSongIdsForMatchup.value = emptySet()
        }
        _lastStatusBanner.value = "\"${head.candidateSong.title}\" saved to the Nowhere Land Vault for later!"
        prefetchUpcomingMedia(saveOutcome.updatedSession)
        persistActiveSession(saveOutcome.updatedSession)

        // Never pass detached trivia answer text above the player on Vault celebration cards
        val badgeReveal = GameOverlayEvent.BadgeReveal(
            badgeEvent = saveOutcome.vaultBadge,
            extraNote = null
        )
        audioCoordinator.stopAll()
        replaceHeadOverlay(badgeReveal)
        saveOutcome.enteredNowhereLandEra6?.let { transition ->
            val releasedTitles = transition.releasedVaultSongIds.mapNotNull { id ->
                BeatlesCatalogData.findById(id)?.title
            }
            _overlayQueue.update {
                it + GameOverlayEvent.EraComplete(
                    completedEra = BeatlesEra.ERA_5_ABBEY_ROAD,
                    nextEra = null,
                    completedComparisons = saveOutcome.updatedSession.completedComparisons,
                    isLeadingToNowhereLand = true
                ) + GameOverlayEvent.NowhereLandSurpriseEraGate(
                    releasedVaultSongTitles = releasedTitles,
                    totalTopContenders = transition.totalTopContenders
                )
            }
        }
        triggerOverlayAudio(badgeReveal)
    }

    fun declineOrCloseNowhereLandVault() {
        popCurrentOverlay(stopAudio = true)
    }

    fun deleteSongFromNowhereLandVault(songId: String) {
        val current = _activeSession.value ?: return
        if (current.completed || current.inPlayoff) return
        val updated = RankingEngine.removeFromNowhereLandVault(current, songId)
        _activeSession.value = updated
        val songTitle = BeatlesCatalogData.findById(songId)?.title ?: "Song"
        _lastStatusBanner.value = "$songTitle released from Nowhere Land Vault and returned to the match pool."
        persistActiveSession(updated)
    }

    // === AUDIO PLAYBACK & PREFETCH ===

    fun toggleSongPreview(song: CatalogSong) {
        val media = _songMedia.value[song.id]
        if (media?.previewUrl != null) {
            audioCoordinator.toggleSongPreview(song.id, media.previewUrl, song.title)
        } else {
            viewModelScope.launch {
                val fetched = mediaRepository.fetchMediaForSong(song, forceRefresh = true)
                _songMedia.update { it + (song.id to fetched) }
                if (fetched.previewUrl != null) {
                    audioCoordinator.toggleSongPreview(song.id, fetched.previewUrl, song.title)
                } else {
                    _errorBanner.value = "Official preview unavailable in this region for ${song.title}."
                }
            }
        }
    }

    fun testPlayAudioSlot(slotKey: String) {
        val spec = AudioSlotCatalog.allSlots.firstOrNull { it.slotKey == slotKey } ?: return
        audioCoordinator.playSlotClip(
            slotKey = spec.slotKey,
            officialSongTitle = spec.songTitle,
            label = spec.label,
            startMs = spec.startMs,
            maxDurationMs = spec.durationMs,
            fadeOutMs = BadgeId.BADGE_SAMPLE_FADE_MS,
            allowQuarrymen = spec.allowQuarrymen,
            preferredSearchQuery = spec.preferredSearchQuery
        )
    }

    // === YOUTUBE MUSIC EXPORT ===

    fun exportToYouTubeMusic(
        accessToken: String,
        playlistTitle: String,
        defaultVersion: ExportVersion,
        perSongVersions: Map<String, ExportVersion>,
        entries: List<RankedSongEntry>
    ) {
        if (entries.isEmpty()) {
            _exportState.value = ExportUiState.Error("Rank some songs first before exporting.")
            return
        }
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0, entries.size, "Creating official playlist...")
            val result = youtubeExportRepository.createYouTubeMusicPlaylist(
                accessToken = accessToken,
                playlistTitle = playlistTitle,
                defaultVersion = defaultVersion,
                perSongVersions = perSongVersions,
                entries = entries,
                onTrackProgress = { current, total, title ->
                    _exportState.value = ExportUiState.Exporting(current, total, title)
                }
            )
            _exportState.value = result.fold(
                onSuccess = { ExportUiState.Success(it) },
                onFailure = { ExportUiState.Error(it.localizedMessage ?: "YouTube playlist creation failed.") }
            )
        }
    }

    fun resetExportState() {
        _exportState.value = ExportUiState.Idle
    }

    fun dismissErrorBanner() {
        _errorBanner.value = null
    }

    private fun enqueueEvents(events: List<GameOverlayEvent>) {
        val wasEmpty = _overlayQueue.value.isEmpty()
        _overlayQueue.update { it + events }
        if (wasEmpty && events.isNotEmpty()) {
            triggerOverlayAudio(events.first())
        }
    }

    private fun replaceHeadOverlay(newHead: GameOverlayEvent) {
        _overlayQueue.update { list ->
            if (list.isEmpty()) listOf(newHead) else listOf(newHead) + list.drop(1)
        }
    }

    private fun popCurrentOverlay(stopAudio: Boolean) {
        if (stopAudio) {
            audioCoordinator.stopAll()
        }
        val nextQueue = _overlayQueue.value.drop(1)
        _overlayQueue.value = nextQueue
        val nextHead = nextQueue.firstOrNull()
        if (nextHead != null) {
            triggerOverlayAudio(nextHead)
        }
    }

    private fun triggerOverlayAudio(event: GameOverlayEvent) {
        when (event) {
            is GameOverlayEvent.BadgeReveal -> {
                val badge = event.badgeEvent.badge
                audioCoordinator.playSlotClip(
                    slotKey = badge.audioSlotKey,
                    officialSongTitle = badge.previewSongTitle,
                    label = "${badge.previewSongTitle} · ${badge.sampleWindowLabel}",
                    startMs = badge.sampleStartMs,
                    maxDurationMs = badge.sampleDurationMs,
                    fadeOutMs = BadgeId.BADGE_SAMPLE_FADE_MS
                )
            }
            is GameOverlayEvent.NowhereLandVaultPrompt -> {
                // Keep silent during Beatles trivia; only play once answered correctly!
                if (event.stage == VaultPromptStage.CHOOSE_SLOT_REPLACEMENT && event.answeredCorrectly == true) {
                    val paired = event.variant.pairedBadge
                    audioCoordinator.playSlotClip(
                        slotKey = paired.audioSlotKey,
                        officialSongTitle = paired.previewSongTitle,
                        label = "${paired.previewSongTitle} · ${paired.sampleWindowLabel}",
                        startMs = paired.sampleStartMs,
                        maxDurationMs = paired.sampleDurationMs,
                        fadeOutMs = BadgeId.BADGE_SAMPLE_FADE_MS
                    )
                } else {
                    audioCoordinator.stopAll()
                }
            }
            is GameOverlayEvent.EraComplete -> {
                audioCoordinator.stopAll()
            }
            is GameOverlayEvent.EraGate -> {
                audioCoordinator.playSlotClip(
                    slotKey = event.era.audioSlotKey,
                    officialSongTitle = event.era.gateSongTitle,
                    label = "Era ${event.era.number} · ${event.era.gateSongTitle}",
                    startMs = event.era.gateStartMs,
                    maxDurationMs = event.era.gateDurationMs,
                    fadeOutMs = 1_800L,
                    allowQuarrymen = event.era == BeatlesEra.ERA_1_EARLY_YEARS,
                    preferredSearchQuery = event.era.preferredSearchQuery
                )
            }
            is GameOverlayEvent.NowhereLandSurpriseEraGate -> {
                replayNowhereLandEra6Audio()
            }
        }
    }

    private fun prefetchUpcomingMedia(session: RankingSession) {
        val songIdsToFetch = buildList {
            if (session.currentChampionId.isNotBlank()) add(session.currentChampionId)
            if (session.currentChallengerId.isNotBlank()) add(session.currentChallengerId)
            addAll(session.nowhereLandVaultSongIds)
            addAll(session.remainingQueueIds.take(3))
        }.distinct()

        songIdsToFetch.forEach { songId ->
            if (_songMedia.value[songId]?.fetched == true) return@forEach
            val song = BeatlesCatalogData.findById(songId) ?: return@forEach
            viewModelScope.launch {
                val info = mediaRepository.fetchMediaForSong(song)
                _songMedia.update { it + (songId to info) }
            }
        }
    }

    private fun persistActiveSession(session: RankingSession) {
        viewModelScope.launch {
            val result = repository.updateActiveSession(session)
            if (result.isFailure) {
                _errorBanner.value = "Sync warning: ${result.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    override fun onCleared() {
        audioCoordinator.release()
        super.onCleared()
    }
}
