package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BeatlesEra(
    val number: Int,
    val title: String,
    val subtitle: String,
    val years: String,
    val gateSongTitle: String,
    val gateSongSubtitle: String,
    val audioSlotKey: String,
    val fallbackSearchQuery: String,
    val progressThreshold: Float,
    val gateStartMs: Long = 0L,
    val gateDurationMs: Long = 10_000L,
    val preferredSearchQuery: String? = null
) {
    ERA_1_EARLY_YEARS(
        number = 1,
        title = "Early Years",
        subtitle = "Liverpool, Hamburg & The Cavern Club",
        years = "1958–1963",
        gateSongTitle = "In Spite of All the Danger",
        gateSongSubtitle = "0:00–0:10 · The Quarrymen roots",
        audioSlotKey = "era_1_in_spite_of_all_the_danger",
        fallbackSearchQuery = "The Beatles In Spite of All the Danger",
        progressThreshold = 0.0f,
        gateStartMs = 0L,
        gateDurationMs = 10_000L
    ),
    ERA_2_BEATLEMANIA(
        number = 2,
        title = "Beatlemania",
        subtitle = "Ed Sullivan, Stadiums & Screaming Crowds",
        years = "1964–1965",
        gateSongTitle = "All My Loving (Live On The Ed Sullivan Show - Remastered)",
        gateSongSubtitle = "0:00–0:10 · Live On The Ed Sullivan Show (Remastered)",
        audioSlotKey = "era_2_all_my_loving_ed_sullivan",
        fallbackSearchQuery = "The Beatles All My Loving",
        progressThreshold = 0.20f,
        gateStartMs = 0L,
        gateDurationMs = 10_000L,
        preferredSearchQuery = "The Beatles All My Loving Live On The Ed Sullivan Show"
    ),
    ERA_3_PSYCHEDELIC(
        number = 3,
        title = "Psychedelic Revolution",
        subtitle = "Revolver, Sgt. Pepper & Tape Loops",
        years = "1966–1967",
        gateSongTitle = "Rain",
        gateSongSubtitle = "0:00–0:10 · Technicolor Studio Awakening",
        audioSlotKey = "era_3_rain",
        fallbackSearchQuery = "The Beatles Rain",
        progressThreshold = 0.40f,
        gateStartMs = 0L,
        gateDurationMs = 10_000L
    ),
    ERA_4_WHITE_ALBUM(
        number = 4,
        title = "The White Album",
        subtitle = "Minimalism, Acoustic Clarity & Raw Rock",
        years = "1968",
        gateSongTitle = "Blackbird",
        gateSongSubtitle = "0:00–0:10 · Pure Studio Simplicity",
        audioSlotKey = "era_4_blackbird",
        fallbackSearchQuery = "The Beatles Blackbird",
        progressThreshold = 0.60f,
        gateStartMs = 0L,
        gateDurationMs = 10_000L
    ),
    ERA_5_ABBEY_ROAD(
        number = 5,
        title = "Abbey Road & Twilight",
        subtitle = "The Golden Medley & Final Bow",
        years = "1969–1970",
        gateSongTitle = "The End",
        gateSongSubtitle = "1:30–1:50 (20s) · \"And in the end, the love you take...\"",
        audioSlotKey = "era_5_the_end_love_you_take",
        fallbackSearchQuery = "The Beatles The End Abbey Road",
        progressThreshold = 0.80f,
        gateStartMs = 90_000L,
        gateDurationMs = 20_000L
    );

    companion object {
        fun fromNumber(number: Int): BeatlesEra =
            entries.firstOrNull { it.number == number } ?: ERA_1_EARLY_YEARS

        fun forProgress(progress: Float): BeatlesEra = when {
            progress >= 0.80f -> ERA_5_ABBEY_ROAD
            progress >= 0.60f -> ERA_4_WHITE_ALBUM
            progress >= 0.40f -> ERA_3_PSYCHEDELIC
            progress >= 0.20f -> ERA_2_BEATLEMANIA
            else -> ERA_1_EARLY_YEARS
        }
    }
}

enum class CatalogGroup(val displayName: String, val subtitle: String) {
    OFFICIAL_STUDIO(
        displayName = "Official Catalog",
        subtitle = "Please Please Me to Abbey Road & Let It Be (+ Past Masters)"
    ),
    LIVE_BBC(
        displayName = "Live at the BBC",
        subtitle = "BBC Radio Sessions Vol. 1 & Vol. 2"
    ),
    ANTHOLOGY(
        displayName = "Anthology 1–3",
        subtitle = "Early recordings, demos, outtakes & Free as a Bird / Real Love"
    ),
    LOVE(
        displayName = "Love",
        subtitle = "George & Giles Martin's 2006 mashup & remix album"
    )
}

enum class ExportVersion(
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val youtubeQuerySuffix: String
) {
    LATEST_RELEASED(
        displayName = "Latest released version",
        shortLabel = "Latest",
        description = "Newest official Beatles release or Giles Martin stereo mix · Never fan remixes",
        youtubeQuerySuffix = "Mix"
    ),
    REMASTERED(
        displayName = "Remastered",
        shortLabel = "Remastered",
        description = "Official Beatles Remastered edition (e.g. 2009 Remastered) · Never fan uploads",
        youtubeQuerySuffix = "Remastered 2009"
    ),
    MONO(
        displayName = "Mono",
        shortLabel = "Mono",
        description = "Official Beatles Mono master · Never fan uploads",
        youtubeQuerySuffix = "Mono"
    )
}

data class CatalogSong(
    val id: String,
    val title: String,
    val canonicalTitle: String,
    val album: String,
    val year: Int,
    val catalogGroup: CatalogGroup,
    val alternateTake: Boolean = false,
    val eraHint: Int = 1,
    val albumAccentColor: Long = 0xFF3A4B5C,
    val searchQueryOverride: String? = null
) {
    val searchQuery: String
        get() = searchQueryOverride ?: "The Beatles $title $album"
}

data class CatalogFilters(
    val includeOfficial: Boolean = true,
    val includeBbc: Boolean = false,
    val includeAnthology: Boolean = false,
    val includeLove: Boolean = false,
    val includeDuplicates: Boolean = false
) {
    val hasAnyCatalogSelected: Boolean
        get() = includeOfficial || includeBbc || includeAnthology || includeLove
}

data class SongMediaInfo(
    val songId: String,
    val artworkUrl: String? = null,
    val previewUrl: String? = null,
    val fetched: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class SongStanding(
    val rating: Int = 1200,
    val wins: Int = 0,
    val losses: Int = 0,
    val bestStreak: Int = 0,
    val championBonus: Int = 0,
    val hallOfChampions: Boolean = false,
    val giantSlayerWins: Int = 0,
    val earnedBadgeIds: List<String> = emptyList()
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "rating" to rating,
        "wins" to wins,
        "losses" to losses,
        "bestStreak" to bestStreak,
        "championBonus" to championBonus,
        "hallOfChampions" to hallOfChampions,
        "giantSlayerWins" to giantSlayerWins,
        "earnedBadgeIds" to earnedBadgeIds
    )

    companion object {
        fun fromMap(map: Map<String, Any?>?): SongStanding {
            if (map == null) return SongStanding()
            @Suppress("UNCHECKED_CAST")
            val badges = (map["earnedBadgeIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            return SongStanding(
                rating = (map["rating"] as? Number)?.toInt() ?: 1200,
                wins = (map["wins"] as? Number)?.toInt() ?: 0,
                losses = (map["losses"] as? Number)?.toInt() ?: 0,
                bestStreak = (map["bestStreak"] as? Number)?.toInt() ?: 0,
                championBonus = (map["championBonus"] as? Number)?.toInt() ?: 0,
                hallOfChampions = map["hallOfChampions"] as? Boolean ?: false,
                giantSlayerWins = (map["giantSlayerWins"] as? Number)?.toInt() ?: 0,
                earnedBadgeIds = badges
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class RankingSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionName: String = "Beatles Ranking",
    val includeOfficial: Boolean = true,
    val includeBbc: Boolean = false,
    val includeAnthology: Boolean = false,
    val includeLove: Boolean = false,
    val includeDuplicates: Boolean = false,
    val totalSongs: Int = 0,
    val completedComparisons: Int = 0,
    val currentChampionId: String = "",
    val currentChallengerId: String = "",
    val currentStreak: Int = 0,
    val championBadgeTier: Int = 0,
    val remainingQueueIds: List<String> = emptyList(),
    val nowhereLandVaultSongIds: List<String> = emptyList(),
    val usedTriviaQuestionIds: List<String> = emptyList(),
    val unlockedBadgeIds: List<String> = emptyList(),
    val playerLevel: Int = 0,
    val highestEraGateShown: Int = 0,
    val phaseOverride: Int = 0,
    val inPlayoff: Boolean = false,
    val completed: Boolean = false,
    val songScores: Map<String, SongStanding> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val progressFraction: Float
        get() {
            if (totalSongs <= 1) return 0f
            if (completed) return 1f
            val processed = (totalSongs - remainingQueueIds.size - if (currentChallengerId.isNotEmpty()) 1 else 0)
                .coerceIn(0, totalSongs)
            return (processed.toFloat() / totalSongs.toFloat()).coerceIn(0f, 1f)
        }

    val naturalEra: BeatlesEra
        get() = BeatlesEra.forProgress(progressFraction)

    val activeEra: BeatlesEra
        get() = if (phaseOverride in 1..5) BeatlesEra.fromNumber(phaseOverride) else naturalEra
}

data class RankedSongEntry(
    val rank: Int,
    val song: CatalogSong,
    val standing: SongStanding,
    val savedInNowhereLandVault: Boolean
)
