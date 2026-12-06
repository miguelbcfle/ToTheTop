package com.example.data

import com.example.model.CatalogSong
import com.example.model.SongMediaInfo
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ITunesSearchResponse(
    @Json(name = "resultCount") val resultCount: Int = 0,
    @Json(name = "results") val results: List<ITunesTrackDto> = emptyList()
)

data class ITunesTrackDto(
    @Json(name = "artistId") val artistId: Long? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "collectionName") val collectionName: String? = null,
    @Json(name = "trackName") val trackName: String? = null,
    @Json(name = "previewUrl") val previewUrl: String? = null,
    @Json(name = "artworkUrl100") val artworkUrl100: String? = null
)

private interface ITunesApiService {
    @GET("search")
    suspend fun searchTracks(
        @Query("term") term: String,
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 25
    ): ITunesSearchResponse
}

class ITunesMediaRepository {
    companion object {
        // Official Apple Music / iTunes artistId for The Beatles
        private const val OFFICIAL_BEATLES_ARTIST_ID = 136975L

        private val ALLOWED_OFFICIAL_ARTISTS = setOf(
            "the beatles",
            "the beatles with billy preston",
            "the beatles & billy preston",
            "the beatles and billy preston",
            "tony sheridan & the beatles",
            "tony sheridan and the beatles",
            "the beatles with tony sheridan"
        )

        private val QUARRYMEN_ANTHOLOGY_TITLES = setOf(
            "in spite of all the danger",
            "thatll be the day",
            "cayenne",
            "hallelujah i love her so",
            "youll be mine"
        )

        private val DISALLOWED_KEYWORDS = listOf(
            "karaoke",
            "tribute",
            "made famous",
            "originally performed",
            "in the style of",
            "lullaby",
            "rockabye",
            "string quartet",
            "vitamin string",
            "piano version",
            "acoustic cover",
            "cover version",
            "instrumental version",
            "8-bit",
            "music box",
            "soundalike",
            "backing track",
            "sing-along"
        )
    }

    private val cache = ConcurrentHashMap<String, SongMediaInfo>()
    private val officialPreviewCache = ConcurrentHashMap<String, String>()

    private val api: ITunesApiService by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
        Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ITunesApiService::class.java)
    }

    fun getCached(songId: String): SongMediaInfo? = cache[songId]

    suspend fun fetchMediaForSong(song: CatalogSong, forceRefresh: Boolean = false): SongMediaInfo {
        if (!forceRefresh) {
            cache[song.id]?.let { existing ->
                if (existing.previewUrl != null) return existing
            }
        }
        return withContext(Dispatchers.IO) {
            try {
                val cleanTitle = stripParens(song.title)
                val normClean = normalize(cleanTitle)
                val allowQuarrymen = song.catalogGroup == com.example.model.CatalogGroup.ANTHOLOGY ||
                    QUARRYMEN_ANTHOLOGY_TITLES.any { normClean.contains(it) }

                val normalizedAlbum = when (song.catalogGroup) {
                    com.example.model.CatalogGroup.LIVE_BBC -> if (song.album.contains("Volume 2", ignoreCase = true) || song.album.contains("On Air", ignoreCase = true)) {
                        "On Air Live at the BBC"
                    } else {
                        "Live at the BBC"
                    }
                    com.example.model.CatalogGroup.ANTHOLOGY -> "Anthology"
                    com.example.model.CatalogGroup.LOVE -> "Love"
                    com.example.model.CatalogGroup.OFFICIAL_STUDIO -> stripParens(song.album)
                }

                // Always query the specific catalog album FIRST so BBC / Anthology / Love tracks
                // get authentic album artwork & audio instead of standard studio albums!
                val candidateQueries = buildList {
                    when (song.catalogGroup) {
                        com.example.model.CatalogGroup.LIVE_BBC -> {
                            add("The Beatles $cleanTitle Live at the BBC")
                            add("The Beatles $cleanTitle On Air BBC")
                            add("The Beatles $cleanTitle BBC")
                        }
                        com.example.model.CatalogGroup.ANTHOLOGY -> {
                            add("The Beatles $cleanTitle Anthology")
                            if (allowQuarrymen) {
                                add("The Quarrymen $cleanTitle")
                                add("The Beatles $cleanTitle Anthology 1")
                                add("$cleanTitle Anthology 1")
                            }
                            add("The Beatles $cleanTitle")
                        }
                        com.example.model.CatalogGroup.LOVE -> {
                            add("The Beatles $cleanTitle Love")
                            add("The Beatles $cleanTitle")
                        }
                        com.example.model.CatalogGroup.OFFICIAL_STUDIO -> {
                            if (normalizedAlbum.isNotBlank()) {
                                add("The Beatles $cleanTitle $normalizedAlbum")
                            }
                            add("The Beatles $cleanTitle")
                        }
                    }
                }.distinct()

                var bestOverall: ITunesTrackDto? = null
                for (query in candidateQueries) {
                    val results = runCatching {
                        api.searchTracks(term = query, limit = 25).results
                    }.getOrDefault(emptyList())

                    val match = pickStrictBeatlesMatch(
                        results = results,
                        cleanTitle = cleanTitle,
                        album = normalizedAlbum,
                        allowQuarrymen = allowQuarrymen,
                        requiredCatalogGroup = song.catalogGroup
                    )
                    if (match != null) {
                        if (!match.previewUrl.isNullOrBlank()) {
                            bestOverall = match
                            break
                        } else if (bestOverall == null) {
                            bestOverall = match
                        }
                    }
                }

                val hiResArt = bestOverall?.artworkUrl100
                    ?.replace("100x100bb", "600x600bb")
                    ?.replace("100x100", "600x600")
                val info = SongMediaInfo(
                    songId = song.id,
                    artworkUrl = hiResArt,
                    previewUrl = bestOverall?.previewUrl,
                    fetched = true
                )
                cache[song.id] = info
                info
            } catch (_: Exception) {
                val fallback = SongMediaInfo(songId = song.id, artworkUrl = null, previewUrl = null, fetched = true)
                cache[song.id] = fallback
                fallback
            }
        }
    }

    /**
     * Fetches a strictly verified official The Beatles audio preview URL for a song title
     * (used for the landing Helter Skelter intro, all 5 Era Gates, Era 6 Nowhere Land, and all 22 Badge clips).
     * Supports an optional [preferredSearchQuery] (e.g. Live On The Ed Sullivan Show) before
     * falling back cleanly to the official Beatles catalog track.
     * NEVER returns a cover, tribute band, karaoke track, or non-Beatles artist!
     */
    suspend fun fetchOfficialBeatlesPreview(
        songTitle: String,
        preferredSearchQuery: String? = null,
        allowQuarrymen: Boolean = false
    ): String? {
        val cleanTitle = stripParens(songTitle)
        val effectiveQuarrymen = allowQuarrymen || QUARRYMEN_ANTHOLOGY_TITLES.any { normalize(cleanTitle).contains(it) }
        val cacheKey = "${songTitle.lowercase(Locale.US)}|${preferredSearchQuery.orEmpty().lowercase(Locale.US)}|$effectiveQuarrymen"
        officialPreviewCache[cacheKey]?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                var match: ITunesTrackDto? = null

                // Try preferred version query first (e.g. All My Loving Live On The Ed Sullivan Show)
                if (!preferredSearchQuery.isNullOrBlank()) {
                    val prefResp = api.searchTracks(
                        term = preferredSearchQuery,
                        limit = 25
                    )
                    match = pickStrictBeatlesMatch(
                        results = prefResp.results.filter { !it.previewUrl.isNullOrBlank() },
                        cleanTitle = cleanTitle,
                        album = preferredSearchQuery,
                        allowQuarrymen = effectiveQuarrymen
                    )
                }

                if (match == null) {
                    val response = api.searchTracks(
                        term = "The Beatles $cleanTitle",
                        limit = 25
                    )
                    match = pickStrictBeatlesMatch(
                        results = response.results.filter { !it.previewUrl.isNullOrBlank() },
                        cleanTitle = cleanTitle,
                        album = "",
                        allowQuarrymen = effectiveQuarrymen
                    )
                }

                if (match == null) {
                    val anthologyResp = api.searchTracks(
                        term = "The Beatles $cleanTitle Anthology",
                        limit = 25
                    )
                    match = pickStrictBeatlesMatch(
                        results = anthologyResp.results.filter { !it.previewUrl.isNullOrBlank() },
                        cleanTitle = cleanTitle,
                        album = "Anthology",
                        allowQuarrymen = effectiveQuarrymen
                    )
                }

                if (match == null && effectiveQuarrymen) {
                    val quarryResp = api.searchTracks(
                        term = "The Quarrymen $cleanTitle",
                        limit = 25
                    )
                    match = pickStrictBeatlesMatch(
                        results = quarryResp.results.filter { !it.previewUrl.isNullOrBlank() },
                        cleanTitle = cleanTitle,
                        album = "Anthology",
                        allowQuarrymen = true
                    )
                }

                val url = match?.previewUrl
                if (!url.isNullOrBlank()) {
                    officialPreviewCache[cacheKey] = url
                }
                url
            } catch (_: Exception) {
                null
            }
        }
    }

    internal fun pickStrictBeatlesMatch(
        results: List<ITunesTrackDto>,
        cleanTitle: String,
        album: String,
        allowQuarrymen: Boolean = false,
        requiredCatalogGroup: com.example.model.CatalogGroup? = null
    ): ITunesTrackDto? {
        val normTarget = normalize(cleanTitle)
        val effectiveAllowQuarrymen = allowQuarrymen ||
            QUARRYMEN_ANTHOLOGY_TITLES.any { normTarget.contains(it) }
        val officialOnly = results.filter { dto ->
            isStrictOfficialBeatlesTrack(dto, effectiveAllowQuarrymen)
        }
        if (officialOnly.isEmpty()) return null

        val normAlbum = normalize(stripParens(album)).take(14)

        return officialOnly
            .mapNotNull { dto ->
                val trackRaw = dto.trackName.orEmpty()
                val trackBase = normalize(stripParens(trackRaw))
                val trackFull = normalize(trackRaw)
                val titleScore = when {
                    trackBase == normTarget -> 100
                    trackBase.startsWith(normTarget) || normTarget.startsWith(trackBase) -> 80
                    trackFull.contains(normTarget) -> 65
                    wordOverlapScore(normTarget, trackBase) >= 0.75 -> 50
                    else -> return@mapNotNull null // Never play the wrong Beatles song either!
                }

                val colNorm = normalize(dto.collectionName.orEmpty())
                val isBbcMatch = colNorm.contains("bbc") || colNorm.contains("on air") || trackFull.contains("bbc")
                val isAnthologyMatch = colNorm.contains("anthology") || trackFull.contains("anthology")
                val isLoveMatch = colNorm == "love" || colNorm.startsWith("love ") || trackFull.contains("love version")

                // Strictly reject studio albums when fetching for Live at the BBC so BBC sessions
                // NEVER show other Beatles studio album artwork or studio audio!
                if (requiredCatalogGroup == com.example.model.CatalogGroup.LIVE_BBC && !isBbcMatch) {
                    return@mapNotNull null
                }

                val catalogBonus = when (requiredCatalogGroup) {
                    com.example.model.CatalogGroup.LIVE_BBC -> if (isBbcMatch) 120 else 0
                    com.example.model.CatalogGroup.ANTHOLOGY -> if (isAnthologyMatch) 90 else 0
                    com.example.model.CatalogGroup.LOVE -> if (isLoveMatch) 90 else -20
                    com.example.model.CatalogGroup.OFFICIAL_STUDIO -> if (isBbcMatch || isAnthologyMatch || isLoveMatch) -30 else 15
                    null -> 0
                }
                val albumBonus = if (normAlbum.length >= 4 && colNorm.contains(normAlbum)) 25 else 0
                val previewBonus = if (!dto.previewUrl.isNullOrBlank()) 45 else 0
                val exactArtistBonus = if (dto.artistId == OFFICIAL_BEATLES_ARTIST_ID ||
                    dto.artistName.equals("The Beatles", ignoreCase = true)
                ) 15 else 0

                dto to (titleScore + catalogBonus + albumBonus + previewBonus + exactArtistBonus)
            }
            .maxByOrNull { it.second }
            ?.first
    }

    internal fun isStrictOfficialBeatlesTrack(
        dto: ITunesTrackDto,
        allowQuarrymen: Boolean = false
    ): Boolean {
        val artist = dto.artistName?.trim()?.lowercase(Locale.US).orEmpty()
        val isAllowedArtist = dto.artistId == OFFICIAL_BEATLES_ARTIST_ID ||
            artist in ALLOWED_OFFICIAL_ARTISTS ||
            (allowQuarrymen && (artist == "the quarrymen" || artist.contains("quarrymen")))

        if (!isAllowedArtist) return false

        val combinedMeta = "${dto.trackName.orEmpty()} ${dto.collectionName.orEmpty()}".lowercase(Locale.US)
        if (DISALLOWED_KEYWORDS.any { combinedMeta.contains(it) }) return false

        return true
    }

    private fun stripParens(input: String): String =
        input.replace(Regex("\\s*\\(.*?\\)"), "")
            .replace(Regex("\\s*\\[.*?]"), "")
            .replace(Regex("\\s*-\\s*(Remastered|Mono|Stereo|Mix|Take|Anthology|Live|BBC).*$", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun normalize(input: String): String {
        val noAccents = Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return noAccents.lowercase(Locale.US)
            .replace("'", "")
            .replace("’", "")
            .replace("&", "and")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun wordOverlapScore(a: String, b: String): Double {
        val wa = a.split(" ").filter { it.length > 1 }.toSet()
        val wb = b.split(" ").filter { it.length > 1 }.toSet()
        if (wa.isEmpty() || wb.isEmpty()) return 0.0
        val overlap = wa.intersect(wb).size.toDouble()
        return overlap / maxOf(wa.size, wb.size).toDouble()
    }
}
