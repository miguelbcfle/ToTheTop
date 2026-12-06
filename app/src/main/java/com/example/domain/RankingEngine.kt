package com.example.domain

import com.example.data.BeatlesCatalogData
import com.example.model.BeatlesEra
import com.example.model.CatalogFilters
import com.example.model.CatalogSong
import com.example.model.RankedSongEntry
import com.example.model.RankingSession
import com.example.model.SongStanding
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

data class NowhereLandEra6Transition(
    val releasedVaultSongIds: List<String>,
    val totalTopContenders: Int
)

data class VoteOutcome(
    val updatedSession: RankingSession,
    val streakOrBreakerBadge: BadgeEvent? = null,
    val completedEra: BeatlesEra? = null,
    val nextEraGate: BeatlesEra? = null,
    val enteredNowhereLandEra6: NowhereLandEra6Transition? = null,
    val statusBanner: String? = null
)

data class VaultSaveOutcome(
    val updatedSession: RankingSession,
    val vaultBadge: BadgeEvent,
    val enteredNowhereLandEra6: NowhereLandEra6Transition? = null
)

object RankingEngine {

    const val MAX_VAULT_SLOTS = 4
    const val NOWHERE_LAND_MAX_MATCHES = 10
    const val NOWHERE_LAND_TOP_ROSTER_SIZE = 11 // 11 contenders = 10 matches to define/organize the Top 10

    fun createNewSession(
        userId: String,
        sessionId: String,
        sessionName: String,
        filters: CatalogFilters,
        random: Random = Random.Default
    ): RankingSession {
        val songs = BeatlesCatalogData.filterSongs(filters).shuffled(random)
        require(songs.size >= 2) { "Select at least one catalog with 2 or more songs." }

        val champion = songs[0]
        val challenger = songs[1]
        val queue = songs.drop(2).map { it.id }
        val initialScores = songs.associate { it.id to SongStanding() }

        return RankingSession(
            id = sessionId,
            userId = userId,
            sessionName = sessionName.trim().take(80).ifEmpty { "My Beatles Slide" },
            includeOfficial = filters.includeOfficial,
            includeBbc = filters.includeBbc,
            includeAnthology = filters.includeAnthology,
            includeLove = filters.includeLove,
            includeDuplicates = filters.includeDuplicates,
            totalSongs = songs.size,
            completedComparisons = 0,
            currentChampionId = champion.id,
            currentChallengerId = challenger.id,
            currentStreak = 0,
            championBadgeTier = 0,
            remainingQueueIds = queue,
            nowhereLandVaultSongIds = emptyList(),
            usedTriviaQuestionIds = emptyList(),
            unlockedBadgeIds = emptyList(),
            playerLevel = 0,
            highestEraGateShown = 0,
            phaseOverride = 0,
            inPlayoff = false,
            completed = false,
            songScores = initialScores
        )
    }

    fun recordVote(
        session: RankingSession,
        winnerId: String,
        random: Random = Random.Default
    ): VoteOutcome {
        val champId = session.currentChampionId
        val chalId = session.currentChallengerId
        if (champId.isBlank() || chalId.isBlank() || session.completed) {
            return VoteOutcome(updatedSession = session)
        }
        require(winnerId == champId || winnerId == chalId) { "Winner must be active champion or challenger." }

        // Hidden Era 6: Nowhere Land — pure Top 25 showdown (NO badges, NO streaks, NO streak breakers, NO Vault!)
        if (session.inPlayoff) {
            return recordNowhereLandEra6Vote(session, winnerId)
        }

        val champSong = BeatlesCatalogData.findById(champId)
        val chalSong = BeatlesCatalogData.findById(chalId)
        val scores = session.songScores.toMutableMap()
        val champStanding = scores[champId] ?: SongStanding()
        val chalStanding = scores[chalId] ?: SongStanding()

        val unlockedBadges = session.unlockedBadgeIds.toMutableList()
        val vaultSet = session.nowhereLandVaultSongIds.toSet()

        val expectedChamp = 1.0 / (1.0 + 10.0.pow((chalStanding.rating - champStanding.rating) / 400.0))
        val expectedChal = 1.0 - expectedChamp
        val kFactor = 32.0

        var streakOrBreakerBadge: BadgeEvent? = null
        var statusBanner: String? = null

        val nextChampionId: String
        val nextStreak: Int
        val nextBadgeTier: Int

        if (winnerId == champId) {
            // Reigning champion stays on top
            val newStreak = session.currentStreak + 1
            val newChampRating = (champStanding.rating + kFactor * (1.0 - expectedChamp)).roundToInt()
            val newChalRating = (chalStanding.rating + kFactor * (0.0 - expectedChal)).roundToInt().coerceAtLeast(600)

            val milestoneBadge = BadgeManager.evaluateStreakMilestone(
                newStreak = newStreak,
                championSongTitle = champSong?.title ?: "Champion",
                random = random
            )
            streakOrBreakerBadge = milestoneBadge

            val updatedChampBadges = champStanding.earnedBadgeIds.toMutableList()
            if (milestoneBadge != null) {
                if (milestoneBadge.badge.id !in updatedChampBadges) {
                    updatedChampBadges.add(milestoneBadge.badge.id)
                }
                if (milestoneBadge.badge.id !in unlockedBadges) {
                    unlockedBadges.add(milestoneBadge.badge.id)
                }
            }

            nextBadgeTier = when {
                newStreak >= 20 -> 20
                newStreak >= 15 -> 15
                newStreak >= 10 -> 10
                newStreak >= 4 -> 4
                else -> session.championBadgeTier
            }

            scores[champId] = champStanding.copy(
                rating = newChampRating,
                wins = champStanding.wins + 1,
                bestStreak = maxOf(champStanding.bestStreak, newStreak),
                hallOfChampions = champStanding.hallOfChampions || newStreak >= 5,
                earnedBadgeIds = updatedChampBadges
            )
            scores[chalId] = chalStanding.copy(
                rating = newChalRating,
                losses = chalStanding.losses + 1
            )

            nextChampionId = champId
            nextStreak = newStreak
            statusBanner = if (newStreak >= 5) {
                "${champSong?.title ?: "Champion"} extends streak to $newStreak wins!"
            } else {
                null
            }
        } else {
            // Challenger defeats reigning champion
            val prevStreak = session.currentStreak
            val prevBadgeTier = session.championBadgeTier

            val baseWinnerRating = (chalStanding.rating + kFactor * (1.0 - expectedChal)).roundToInt()
            val baseLoserRating = (champStanding.rating + kFactor * (0.0 - expectedChamp)).roundToInt().coerceAtLeast(600)

            val breakerBadge = BadgeManager.evaluateStreakBreaker(
                previousStreak = prevStreak,
                previousChampionBadgeTier = prevBadgeTier,
                defeatedChampionTitle = champSong?.title ?: "Previous Champion",
                newWinnerTitle = chalSong?.title ?: "New Champion",
                defeatedChampionId = champId,
                random = random
            )
            streakOrBreakerBadge = breakerBadge

            val updatedWinnerBadges = chalStanding.earnedBadgeIds.toMutableList()
            if (breakerBadge != null) {
                if (breakerBadge.badge.id !in updatedWinnerBadges) {
                    updatedWinnerBadges.add(breakerBadge.badge.id)
                }
                if (breakerBadge.badge.id !in unlockedBadges) {
                    unlockedBadges.add(breakerBadge.badge.id)
                }
            }

            val streakMasteryBonus = when {
                prevStreak >= 20 -> 175 + (prevStreak - 20) * 12
                prevStreak >= 15 -> 125 + (prevStreak - 15) * 10
                prevStreak >= 10 -> 75 + (prevStreak - 10) * 8
                prevStreak >= 5 -> 40 + (prevStreak - 5) * 8
                prevStreak == 4 -> 18
                else -> 0
            }
            val giantSlayerBonus = if (prevStreak >= 4) {
                (prevStreak * 12).coerceIn(30, 220)
            } else {
                0
            }

            val finalOutgoingRating = if (prevStreak >= 5) {
                maxOf(champStanding.rating, baseLoserRating) + streakMasteryBonus
            } else {
                baseLoserRating + streakMasteryBonus
            }

            scores[champId] = champStanding.copy(
                rating = finalOutgoingRating,
                losses = champStanding.losses + 1,
                championBonus = champStanding.championBonus + streakMasteryBonus,
                hallOfChampions = champStanding.hallOfChampions || prevStreak >= 5
            )
            scores[chalId] = chalStanding.copy(
                rating = baseWinnerRating + giantSlayerBonus,
                wins = chalStanding.wins + 1,
                bestStreak = maxOf(chalStanding.bestStreak, 1),
                giantSlayerWins = chalStanding.giantSlayerWins + if (prevStreak >= 4) 1 else 0,
                earnedBadgeIds = updatedWinnerBadges
            )

            if (prevStreak >= 5) {
                statusBanner = "${champSong?.title} retired to Hall of Champions (+$streakMasteryBonus pts) · ${chalSong?.title} Giant-Slayer (+$giantSlayerBonus pts)!"
            }

            nextChampionId = chalId
            nextStreak = 1
            nextBadgeTier = 0
        }

        // Advance queue, strictly skipping any song sheltered in Nowhere Land Vault
        val filteredQueue = session.remainingQueueIds.filterNot { it in vaultSet }
        val nextChallengerId = filteredQueue.firstOrNull().orEmpty()
        val updatedQueue = if (filteredQueue.isNotEmpty()) filteredQueue.drop(1) else emptyList()
        val newComparisons = session.completedComparisons + 1
        val reachedEndOfEra5 = nextChallengerId.isBlank()

        if (reachedEndOfEra5) {
            if (nextStreak >= 5) {
                val finalChamp = scores[nextChampionId] ?: SongStanding()
                val finalBonus = 40 + (nextStreak - 5) * 8
                scores[nextChampionId] = finalChamp.copy(
                    rating = finalChamp.rating + finalBonus,
                    championBonus = finalChamp.championBonus + finalBonus,
                    hallOfChampions = true
                )
            }

            val baseAfterEra5 = session.copy(
                completedComparisons = newComparisons,
                unlockedBadgeIds = unlockedBadges.take(30),
                songScores = scores
            )
            val (era6Session, era6Transition) = buildNowhereLandEra6Session(baseAfterEra5, random)

            return VoteOutcome(
                updatedSession = era6Session,
                streakOrBreakerBadge = streakOrBreakerBadge,
                enteredNowhereLandEra6 = era6Transition,
                statusBanner = statusBanner
            )
        }

        val provisionalSession = session.copy(
            completedComparisons = newComparisons,
            currentChampionId = nextChampionId,
            currentChallengerId = nextChallengerId,
            currentStreak = nextStreak,
            championBadgeTier = nextBadgeTier,
            remainingQueueIds = updatedQueue,
            unlockedBadgeIds = unlockedBadges.take(30),
            playerLevel = 0,
            completed = false,
            songScores = scores
        )

        val naturalEra = provisionalSession.naturalEra
        val nextEraGate = if (naturalEra.number > provisionalSession.highestEraGateShown) {
            naturalEra
        } else {
            null
        }
        val completedEra = if (nextEraGate != null && nextEraGate.number > 1 && provisionalSession.highestEraGateShown >= 1) {
            BeatlesEra.fromNumber((nextEraGate.number - 1).coerceAtLeast(1))
        } else {
            null
        }

        return VoteOutcome(
            updatedSession = provisionalSession,
            streakOrBreakerBadge = streakOrBreakerBadge,
            completedEra = completedEra,
            nextEraGate = nextEraGate,
            statusBanner = statusBanner
        )
    }

    /**
     * Pure finale vote inside Surprise Hidden Era 6: Nowhere Land.
     * No badges, no win streaks, no streak breakers, no Vault — only final Top 25 ordering!
     */
    private fun recordNowhereLandEra6Vote(
        session: RankingSession,
        winnerId: String
    ): VoteOutcome {
        val champId = session.currentChampionId
        val chalId = session.currentChallengerId
        val loserId = if (winnerId == champId) chalId else champId

        val scores = session.songScores.toMutableMap()
        val winnerStanding = scores[winnerId] ?: SongStanding()
        val loserStanding = scores[loserId] ?: SongStanding()

        val expectedWinner = 1.0 / (1.0 + 10.0.pow((loserStanding.rating - winnerStanding.rating) / 400.0))
        val expectedLoser = 1.0 - expectedWinner
        val finaleKFactor = 40.0

        val newWinnerRating = (winnerStanding.rating + finaleKFactor * (1.0 - expectedWinner)).roundToInt()
        val newLoserRating = (loserStanding.rating + finaleKFactor * (0.0 - expectedLoser)).roundToInt().coerceAtLeast(600)

        scores[winnerId] = winnerStanding.copy(
            rating = newWinnerRating,
            wins = winnerStanding.wins + 1
        )
        scores[loserId] = loserStanding.copy(
            rating = newLoserRating,
            losses = loserStanding.losses + 1
        )

        val nextChallengerId = session.remainingQueueIds.firstOrNull().orEmpty()
        val updatedQueue = if (session.remainingQueueIds.isNotEmpty()) session.remainingQueueIds.drop(1) else emptyList()
        val finishedEra6 = nextChallengerId.isBlank()

        val updatedSession = session.copy(
            completedComparisons = session.completedComparisons + 1,
            currentChampionId = if (finishedEra6) "" else winnerId,
            currentChallengerId = nextChallengerId,
            currentStreak = 0,
            championBadgeTier = 0,
            remainingQueueIds = updatedQueue,
            nowhereLandVaultSongIds = emptyList(),
            inPlayoff = true,
            completed = finishedEra6,
            songScores = scores
        )

        return VoteOutcome(
            updatedSession = updatedSession,
            streakOrBreakerBadge = null,
            completedEra = null,
            nextEraGate = null,
            enteredNowhereLandEra6 = null,
            statusBanner = null
        )
    }

    /**
     * Always unlocks Surprise Hidden Era 6: Nowhere Land at the end of Era 5.
     * Combines all remaining Vault songs (if any) + the highest-scoring tracks from Eras 1–5
     * up to [NOWHERE_LAND_TOP_ROSTER_SIZE] (25) contenders to settle the final Top 25 order.
     */
    fun buildNowhereLandEra6Session(
        session: RankingSession,
        random: Random = Random.Default
    ): Pair<RankingSession, NowhereLandEra6Transition> {
        val releasedVault = session.nowhereLandVaultSongIds.distinct().filter { it in session.songScores }
        val releasedSet = releasedVault.toSet()

        val rankedNonVaultIds = session.songScores.entries
            .filter { (id, _) -> id !in releasedSet }
            .sortedWith(
                compareByDescending<Map.Entry<String, SongStanding>> { it.value.rating }
                    .thenByDescending { it.value.hallOfChampions }
                    .thenByDescending { it.value.bestStreak }
                    .thenByDescending { it.value.wins }
                    .thenBy { BeatlesCatalogData.findById(it.key)?.title ?: it.key }
            )
            .map { it.key }

        val targetRosterSize = minOf(NOWHERE_LAND_TOP_ROSTER_SIZE, session.songScores.size).coerceAtLeast(2)
        val topNeeded = (targetRosterSize - releasedVault.size).coerceAtLeast(0)
        val finaleRoster = (releasedVault + rankedNonVaultIds.take(topNeeded)).distinct().shuffled(random)

        val firstChamp = finaleRoster.getOrNull(0).orEmpty()
        val firstChal = finaleRoster.getOrNull(1).orEmpty()
        val restQueue = if (finaleRoster.size > 2) finaleRoster.drop(2) else emptyList()

        val era6Session = session.copy(
            currentChampionId = firstChamp,
            currentChallengerId = firstChal,
            currentStreak = 0,
            championBadgeTier = 0,
            remainingQueueIds = restQueue,
            nowhereLandVaultSongIds = emptyList(),
            phaseOverride = 0,
            inPlayoff = true,
            completed = firstChamp.isBlank() || firstChal.isBlank()
        )

        val transition = NowhereLandEra6Transition(
            releasedVaultSongIds = releasedVault,
            totalTopContenders = finaleRoster.size
        )
        return era6Session to transition
    }

    /**
     * Saves a song into one of the 4 Nowhere Land Vault slots (after passing Beatles trivia)
     * and awards the paired Vault medallion.
     * - When [fromActiveMatchup] is true (user sheltered Song A or Song B during a live duel),
     *   the saved song is pulled safely out of the matchup with NO loss recorded, and the next
     *   challenger from the pool steps in immediately.
     * - When [fromActiveMatchup] is false (saved from a Streak Breaker card), the dethroned song
     *   is sheltered in the Vault to reconsider in a later Era or Era 6.
     * - Disabled in Era 6 (`session.inPlayoff == true`).
     */
    fun saveToNowhereLandVaultWithBadge(
        session: RankingSession,
        songIdToSave: String,
        streakCount: Int = 0,
        fromActiveMatchup: Boolean = false,
        replaceSongId: String? = null,
        preferredBadge: BadgeId? = null,
        random: Random = Random.Default
    ): VaultSaveOutcome {
        val songTitle = BeatlesCatalogData.findById(songIdToSave)?.title ?: "Saved Track"
        val vaultBadge = BadgeManager.evaluateVaultSaveBadge(
            savedSongTitle = songTitle,
            streakCount = streakCount,
            preferredBadge = preferredBadge,
            random = random
        )
        if (session.inPlayoff || session.completed) {
            return VaultSaveOutcome(updatedSession = session, vaultBadge = vaultBadge)
        }

        val currentVault = session.nowhereLandVaultSongIds.toMutableList()
        val updatedQueue = session.remainingQueueIds.toMutableList()

        if (replaceSongId != null && replaceSongId in currentVault) {
            currentVault.remove(replaceSongId)
            if (replaceSongId != session.currentChampionId &&
                replaceSongId != session.currentChallengerId &&
                replaceSongId !in updatedQueue
            ) {
                val insertIdx = if (updatedQueue.isEmpty()) 0 else random.nextInt(updatedQueue.size + 1)
                updatedQueue.add(insertIdx, replaceSongId)
            }
        }

        if (songIdToSave !in currentVault && currentVault.size < MAX_VAULT_SLOTS) {
            currentVault.add(songIdToSave)
        }

        updatedQueue.removeAll { it in currentVault }

        val unlocked = session.unlockedBadgeIds.toMutableList()
        if (vaultBadge.badge.id !in unlocked) {
            unlocked.add(vaultBadge.badge.id)
        }

        val updatedScores = session.songScores.toMutableMap()
        val existingStanding = updatedScores[songIdToSave] ?: SongStanding()
        val songBadges = existingStanding.earnedBadgeIds.toMutableList()
        if (vaultBadge.badge.id !in songBadges) {
            songBadges.add(vaultBadge.badge.id)
        }
        updatedScores[songIdToSave] = existingStanding.copy(earnedBadgeIds = songBadges)

        var nextChampId = session.currentChampionId
        var nextChalId = session.currentChallengerId
        var nextStreak = session.currentStreak
        var nextBadgeTier = session.championBadgeTier
        var finalQueue = updatedQueue.toList()
        var era6Transition: NowhereLandEra6Transition? = null

        val isActivePairSong = fromActiveMatchup &&
            (songIdToSave == session.currentChampionId || songIdToSave == session.currentChallengerId)

        if (isActivePairSong) {
            val savedWasChampion = songIdToSave == session.currentChampionId
            val survivingSongId = if (savedWasChampion) session.currentChallengerId else session.currentChampionId
            val nextOpponent = finalQueue.firstOrNull()

            if (nextOpponent != null) {
                finalQueue = finalQueue.drop(1)
                if (savedWasChampion) {
                    nextChampId = survivingSongId
                    nextChalId = nextOpponent
                    nextStreak = 0
                    nextBadgeTier = 0
                } else {
                    nextChampId = survivingSongId
                    nextChalId = nextOpponent
                }
            } else {
                // Vaulting one of the final two Era 5 songs finishes Era 5 -> transition into Surprise Era 6!
                val preEra6 = session.copy(
                    nowhereLandVaultSongIds = currentVault.take(MAX_VAULT_SLOTS),
                    remainingQueueIds = emptyList(),
                    unlockedBadgeIds = unlocked.take(30),
                    songScores = updatedScores
                )
                val (era6Session, transition) = buildNowhereLandEra6Session(preEra6, random)
                return VaultSaveOutcome(
                    updatedSession = era6Session,
                    vaultBadge = vaultBadge,
                    enteredNowhereLandEra6 = transition
                )
            }
        }

        val updatedSession = session.copy(
            currentChampionId = nextChampId,
            currentChallengerId = nextChalId,
            currentStreak = nextStreak,
            championBadgeTier = nextBadgeTier,
            nowhereLandVaultSongIds = currentVault.take(MAX_VAULT_SLOTS),
            remainingQueueIds = finalQueue,
            unlockedBadgeIds = unlocked.take(30),
            songScores = updatedScores
        )

        return VaultSaveOutcome(
            updatedSession = updatedSession,
            vaultBadge = vaultBadge,
            enteredNowhereLandEra6 = era6Transition
        )
    }

    /**
     * Opens the Nowhere Land Vault at the end of Eras 1–4, randomly scattering all vaulted songs
     * into the upcoming Era's slice of [remainingQueueIds] and freeing all 4 Vault slots!
     */
    fun openVaultIntoNextEra(
        session: RankingSession,
        random: Random = Random.Default
    ): RankingSession {
        if (session.nowhereLandVaultSongIds.isEmpty() || session.completed || session.inPlayoff) {
            return session
        }
        val vaultedSongs = session.nowhereLandVaultSongIds.distinct()
        val updatedQueue = session.remainingQueueIds.toMutableList()
        val upcomingEraSlice = (session.totalSongs * 0.20f).roundToInt().coerceAtLeast(1)

        vaultedSongs.shuffled(random).forEach { songId ->
            if (songId != session.currentChampionId &&
                songId != session.currentChallengerId &&
                songId !in updatedQueue
            ) {
                val maxInsert = minOf(updatedQueue.size, upcomingEraSlice)
                val insertIdx = if (maxInsert <= 0) 0 else random.nextInt(maxInsert + 1)
                updatedQueue.add(insertIdx, songId)
            }
        }

        return session.copy(
            nowhereLandVaultSongIds = emptyList(),
            remainingQueueIds = updatedQueue
        )
    }

    /**
     * Deletes a song from the Nowhere Land Vault and returns it to remainingQueueIds
     * so it can appear again later in the game for a match.
     */
    fun removeFromNowhereLandVault(
        session: RankingSession,
        songIdToRemove: String,
        random: Random = Random.Default
    ): RankingSession {
        if (songIdToRemove !in session.nowhereLandVaultSongIds || session.inPlayoff) return session
        val currentVault = session.nowhereLandVaultSongIds.toMutableList().apply {
            remove(songIdToRemove)
        }
        val updatedQueue = session.remainingQueueIds.toMutableList()
        if (!session.completed &&
            songIdToRemove != session.currentChampionId &&
            songIdToRemove != session.currentChallengerId &&
            songIdToRemove !in updatedQueue
        ) {
            val insertIdx = if (updatedQueue.isEmpty()) 0 else random.nextInt(updatedQueue.size + 1)
            updatedQueue.add(insertIdx, songIdToRemove)
        }
        return session.copy(
            nowhereLandVaultSongIds = currentVault,
            remainingQueueIds = updatedQueue
        )
    }

    fun markTriviaQuestionUsed(session: RankingSession, questionId: String): RankingSession {
        if (questionId in session.usedTriviaQuestionIds) return session
        return session.copy(
            usedTriviaQuestionIds = (session.usedTriviaQuestionIds + questionId).take(50)
        )
    }

    fun buildRankedList(session: RankingSession): List<RankedSongEntry> {
        val vaultSet = session.nowhereLandVaultSongIds.toSet()
        val entries = session.songScores.mapNotNull { (songId, standing) ->
            val song = BeatlesCatalogData.findById(songId) ?: return@mapNotNull null
            Triple(song, standing, songId in vaultSet)
        }
        val sorted = entries.sortedWith(
            compareByDescending<Triple<CatalogSong, SongStanding, Boolean>> { it.second.rating }
                .thenByDescending { it.second.hallOfChampions }
                .thenByDescending { it.second.bestStreak }
                .thenByDescending { it.second.wins }
                .thenBy { it.first.title }
        )
        return sorted.mapIndexed { index, (song, standing, inVault) ->
            RankedSongEntry(
                rank = index + 1,
                song = song,
                standing = standing,
                savedInNowhereLandVault = inVault
            )
        }
    }
}
