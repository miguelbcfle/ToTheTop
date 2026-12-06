package com.example.data

import android.net.Uri
import com.example.model.CatalogGroup
import com.example.model.ExportVersion
import com.example.model.RankedSongEntry
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.TimeUnit

data class YouTubePlaylistSnippet(
    @Json(name = "title") val title: String,
    @Json(name = "description") val description: String
)

data class YouTubePlaylistStatus(
    @Json(name = "privacyStatus") val privacyStatus: String = "private"
)

data class CreatePlaylistRequest(
    @Json(name = "snippet") val snippet: YouTubePlaylistSnippet,
    @Json(name = "status") val status: YouTubePlaylistStatus = YouTubePlaylistStatus("private")
)

data class CreatePlaylistResponse(
    @Json(name = "id") val id: String
)

data class YouTubeSearchResponse(
    @Json(name = "items") val items: List<YouTubeSearchItem> = emptyList()
)

data class YouTubeSearchItem(
    @Json(name = "id") val id: YouTubeVideoId? = null,
    @Json(name = "snippet") val snippet: YouTubeSearchSnippet? = null
)

data class YouTubeVideoId(
    @Json(name = "videoId") val videoId: String? = null
)

data class YouTubeSearchSnippet(
    @Json(name = "title") val title: String? = null,
    @Json(name = "channelId") val channelId: String? = null,
    @Json(name = "channelTitle") val channelTitle: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "categoryId") val categoryId: String? = null
)

data class YouTubeVideosResponse(
    @Json(name = "items") val items: List<YouTubeVideoDetail> = emptyList()
)

data class YouTubeVideoDetail(
    @Json(name = "id") val id: String? = null,
    @Json(name = "snippet") val snippet: YouTubeSearchSnippet? = null,
    @Json(name = "contentDetails") val contentDetails: YouTubeVideoContentDetails? = null,
    @Json(name = "status") val status: YouTubeVideoStatus? = null
)

data class YouTubeVideoContentDetails(
    @Json(name = "regionRestriction") val regionRestriction: YouTubeRegionRestriction? = null
)

data class YouTubeRegionRestriction(
    @Json(name = "allowed") val allowed: List<String>? = null,
    @Json(name = "blocked") val blocked: List<String>? = null
)

data class YouTubeVideoStatus(
    @Json(name = "uploadStatus") val uploadStatus: String? = null,
    @Json(name = "privacyStatus") val privacyStatus: String? = null,
    @Json(name = "embeddable") val embeddable: Boolean? = null
)

data class YouTubePlaylistItemsListResponse(
    @Json(name = "items") val items: List<YouTubePlaylistItemEntry> = emptyList()
)

data class YouTubePlaylistItemEntry(
    @Json(name = "id") val id: String? = null
)

data class PlaylistItemResourceId(
    @Json(name = "kind") val kind: String = "youtube#video",
    @Json(name = "videoId") val videoId: String
)

data class PlaylistItemSnippet(
    @Json(name = "playlistId") val playlistId: String,
    @Json(name = "resourceId") val resourceId: PlaylistItemResourceId
)

data class AddPlaylistItemRequest(
    @Json(name = "snippet") val snippet: PlaylistItemSnippet
)

private interface YouTubeDataApi {
    @POST("youtube/v3/playlists")
    suspend fun createPlaylist(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "snippet,status",
        @Body body: CreatePlaylistRequest
    ): CreatePlaylistResponse

    @GET("youtube/v3/search")
    suspend fun searchMusicVideos(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("videoCategoryId") categoryId: String = "10",
        @Query("maxResults") maxResults: Int = 15,
        @Query("q") query: String
    ): YouTubeSearchResponse

    @GET("youtube/v3/videos")
    suspend fun getVideoDetails(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "snippet,contentDetails,status",
        @Query("id") ids: String
    ): YouTubeVideosResponse

    @POST("youtube/v3/playlistItems")
    suspend fun addPlaylistItem(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "snippet",
        @Body body: AddPlaylistItemRequest
    )

    @GET("youtube/v3/playlistItems")
    suspend fun listPlaylistItems(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "id",
        @Query("playlistId") playlistId: String,
        @Query("maxResults") maxResults: Int = 50
    ): YouTubePlaylistItemsListResponse
}

data class MissedExportTrack(
    val title: String,
    val version: ExportVersion,
    val reason: String
)

data class YouTubeExportResult(
    val playlistId: String,
    val youtubeMusicUrl: String,
    val matchedCount: Int,
    val verifiedPlaylistItemCount: Int,
    val missedTracks: List<MissedExportTrack>,
    val quotaLimited: Boolean = false
) {
    val missedTitles: List<String>
        get() = missedTracks.map { it.title }

    val skippedTitles: List<String>
        get() = missedTitles
}

internal data class ScoredYouTubeCandidate(
    val videoId: String,
    val score: Int,
    val isOfficialArtTrack: Boolean,
    val matchesRequestedEdition: Boolean
)

class YouTubeExportRepository {
    companion object {
        const val YOUTUBE_SCOPE = "https://www.googleapis.com/auth/youtube"

        const val OFFICIAL_BEATLES_CHANNEL_ID = "UCc4K7bAqpdBP8jh1j9XZAww"
        private val OFFICIAL_BEATLES_CHANNEL_IDS = setOf(
            OFFICIAL_BEATLES_CHANNEL_ID,        // The Beatles (Official Artist Channel)
            "UC4dqLAF7yT-_DTPYzuQUT0w",          // The Beatles - Topic (UMG auto-generated)
            "UC2XdaAVURebkxfcrNzxU8XQ"           // TheBeatlesVEVO
        )

        private val OFFICIAL_MAIN_CHANNELS = setOf(
            "the beatles",
            "thebeatlesvevo",
            "the quarrymen"
        )

        private val QUARRYMEN_TITLES = setOf(
            "in spite of all the danger",
            "thatll be the day",
            "cayenne",
            "hallelujah i love her so",
            "youll be mine"
        )

        private val INSTRUMENTAL_TITLES = setOf(
            "cayenne",
            "cry for a shadow",
            "12 bar original",
            "flying",
            "revolution 9",
            "gnik nus"
        )

        private val ANTHOLOGY_EXCLUSIVE_TITLES = setOf(
            "free as a bird",
            "real love",
            "in spite of all the danger",
            "thatll be the day",
            "cayenne",
            "cry for a shadow",
            "my bonnie",
            "hello little girl",
            "like dreamers do",
            "three cool cats",
            "besame mucho",
            "how do you do it",
            "leave my kitten alone",
            "if youve got trouble",
            "that means a lot",
            "12 bar original",
            "whats the new mary jane",
            "not guilty",
            "junk",
            "step inside love",
            "teddy boy",
            "come and get it"
        )

        // Hard-reject ONLY obvious non-song junk (karaoke, covers, tutorials, tributes, reactions, etc.)
        private val HARD_REJECT_JUNK_PHRASES = listOf(
            "karaoke",
            "tribute",
            "backing track",
            "guitar lesson",
            "piano lesson",
            "piano tutorial",
            "guitar tutorial",
            "bass cover",
            "drum cover",
            "guitar cover",
            "acoustic cover",
            "vocal cover",
            "piano cover",
            "ukulele cover",
            "violin cover",
            "cover by",
            "reaction",
            "lullaby",
            "music box",
            "8-bit",
            "8 bit",
            "sped up",
            "slowed",
            "nightcore",
            "midi",
            "parody",
            "mashup",
            "ai cover",
            "8d audio"
        )

        private val STANDALONE_COVER_REGEX = Regex("\\bcover\\b", RegexOption.IGNORE_CASE)

        private val MUSIC_VIDEO_PHRASES = listOf(
            "official music video",
            "music video",
            "official video",
            "lyric video",
            "promo film",
            "promotional film"
        )

        private val LIVE_CONCERT_PHRASES = listOf(
            "live at",
            "live in",
            "live from",
            "live on",
            "ed sullivan",
            "shea stadium",
            "hollywood bowl",
            "budokan",
            "rooftop concert"
        )

        private val EDITION_KEYWORDS = setOf(
            "remastered", "remaster", "mix", "remix", "stereo", "mono", "audio",
            "official", "version", "single", "deluxe", "edition", "original",
            "anniversary", "super", "take", "demo", "outtake", "session",
            "bbc", "live", "at", "the", "on", "air", "vol", "volume", "2", "1",
            "anthology", "love", "beatles", "quarrymen", "from", "for", "with",
            "naked", "edit", "radio", "studio", "master", "reissue", "bonus",
            "track", "soundtrack", "hd", "hq"
        )

        private val YEAR_TOKEN_REGEX = Regex("^(19[5-9]\\d|20[0-2]\\d)$")
        private val OFFICIAL_REMIX_YEAR_REGEX = Regex("\\b(201[7-9]|202[0-6])\\s*(stereo\\s*)?(mix|remix)\\b")
        private val LEADING_ARTIST_PREFIX_REGEX = Regex(
            "^\\s*(?:the\\s+beatles|beatles|the\\s+quarrymen|quarrymen)\\s*[-–—:|]\\s*",
            RegexOption.IGNORE_CASE
        )
        private val TRAILING_DASH_EDITION_REGEX = Regex(
            "\\s*[-–—]\\s*(?:remaster(?:ed)?|20\\d\\d\\s*(?:stereo\\s*)?(?:mix|remix)|mono|stereo|official\\s*audio|audio|live|take\\s*\\d+|anthology|single|deluxe|love\\s*version|bbc).*$",
            RegexOption.IGNORE_CASE
        )
        private val EDITION_PARENS_REGEX = Regex(
            "\\s*[(\\[]([^)\\]]*(?:remaster|mix|mono|stereo|official|audio|deluxe|version|single|live|bbc|on air|anthology|take\\s*\\d+|demo|naked|anniversary|edition|from\\s+|20\\d\\d|19\\d\\d)[^)\\]]*)[)\\]]",
            RegexOption.IGNORE_CASE
        )
        private val ANY_PARENS_REGEX = Regex("\\s*[(\\[][^)\\]]*[)\\]]")
    }

    private val api: YouTubeDataApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(YouTubeDataApi::class.java)
    }

    private class FatalAuthOrQuotaException(message: String, cause: Throwable? = null) : Exception(message, cause)

    suspend fun createYouTubeMusicPlaylist(
        accessToken: String,
        playlistTitle: String,
        defaultVersion: ExportVersion,
        perSongVersions: Map<String, ExportVersion> = emptyMap(),
        entries: List<RankedSongEntry>,
        onTrackProgress: (current: Int, total: Int, trackTitle: String) -> Unit
    ): Result<YouTubeExportResult> = withContext(Dispatchers.IO) {
        try {
            val bearer = "Bearer $accessToken"
            val regionCode = Locale.getDefault().country
                .uppercase(Locale.US)
                .takeIf { it.length == 2 }
                ?: "US"

            val hasCustomMix = entries.any { entry ->
                val v = perSongVersions[entry.song.id]
                v != null && v != defaultVersion
            }
            val editionSummary = if (hasCustomMix) "Custom per-track editions" else defaultVersion.displayName

            val created = try {
                api.createPlaylist(
                    bearerToken = bearer,
                    body = CreatePlaylistRequest(
                        snippet = YouTubePlaylistSnippet(
                            title = playlistTitle.ifBlank { "My Top ${entries.size} Beatles ($editionSummary)" },
                            description = "Official Beatles Audio · Ranked in The Top of the Slide · $editionSummary"
                        ),
                        status = YouTubePlaylistStatus(privacyStatus = "private")
                    )
                )
            } catch (e: HttpException) {
                throw mapFatalHttpException(e)
            }

            var matched = 0
            val missed = mutableListOf<MissedExportTrack>()

            for (index in entries.indices) {
                val entry = entries[index]
                val targetVersion = perSongVersions[entry.song.id] ?: defaultVersion
                withContext(Dispatchers.Main) {
                    onTrackProgress(index + 1, entries.size, entry.song.title)
                }

                // Multi-pass Audio Art Track search — aborts immediately on HTTP 401/403, otherwise continues!
                val videoId = resolveBestOfficialAudioVideoId(
                    bearer = bearer,
                    entry = entry,
                    version = targetVersion,
                    regionCode = regionCode
                )

                if (!videoId.isNullOrBlank()) {
                    val inserted = insertPlaylistItemWithRetry(bearer, created.id, videoId)
                    if (inserted) {
                        matched++
                        // Gentle pacing avoids YouTube playlistItems 409 concurrent-write conflicts
                        delay(220L)
                    } else {
                        missed.add(
                            MissedExportTrack(
                                title = entry.song.title,
                                version = targetVersion,
                                reason = "YouTube rejected playlist insert for this track"
                            )
                        )
                    }
                } else {
                    val catalogReason = when (entry.song.catalogGroup) {
                        CatalogGroup.LIVE_BBC -> "No official Live at the BBC audio Art Track found"
                        CatalogGroup.ANTHOLOGY -> "No official Anthology audio Art Track found"
                        CatalogGroup.LOVE -> "No official Love album audio Art Track found"
                        CatalogGroup.OFFICIAL_STUDIO -> "No official Beatles audio Art Track found"
                    }
                    missed.add(
                        MissedExportTrack(
                            title = entry.song.title,
                            version = targetVersion,
                            reason = catalogReason
                        )
                    )
                }
            }

            val verifiedCount = try {
                api.listPlaylistItems(
                    bearerToken = bearer,
                    playlistId = created.id,
                    maxResults = 50
                ).items.size
            } catch (_: Exception) {
                matched
            }

            Result.success(
                YouTubeExportResult(
                    playlistId = created.id,
                    youtubeMusicUrl = "https://music.youtube.com/playlist?list=${created.id}",
                    matchedCount = matched,
                    verifiedPlaylistItemCount = verifiedCount,
                    missedTracks = missed,
                    quotaLimited = false
                )
            )
        } catch (e: FatalAuthOrQuotaException) {
            Result.failure(e)
        } catch (e: HttpException) {
            Result.failure(mapFatalHttpException(e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapFatalHttpException(e: HttpException): Exception {
        val code = e.code()
        val errorText = runCatching { e.response()?.errorBody()?.string().orEmpty() }.getOrDefault("")
        val message = when {
            code == 403 && errorText.contains("quotaExceeded", ignoreCase = true) ->
                "YouTube Data API v3 daily quota was exceeded (HTTP 403). Please try again tomorrow or use Share List."
            code == 403 && (errorText.contains("accessNotConfigured", ignoreCase = true) ||
                errorText.contains("disabled", ignoreCase = true)) ->
                "YouTube Data API v3 is disabled for this project (HTTP 403). Enable YouTube Data API v3 in Google Cloud Console and retry."
            code == 403 ->
                "YouTube Data API v3 is disabled, daily quota was exceeded, or YouTube access was denied (HTTP 403)."
            code == 401 ->
                "YouTube authorization expired (HTTP 401). Please sign in and re-authorize YouTube access."
            else -> "YouTube export failed (HTTP $code): ${e.localizedMessage ?: "Network error"}"
        }
        return FatalAuthOrQuotaException(message, e)
    }

    private suspend fun insertPlaylistItemWithRetry(
        bearer: String,
        playlistId: String,
        videoId: String
    ): Boolean {
        repeat(3) { attempt ->
            try {
                api.addPlaylistItem(
                    bearerToken = bearer,
                    body = AddPlaylistItemRequest(
                        snippet = PlaylistItemSnippet(
                            playlistId = playlistId,
                            resourceId = PlaylistItemResourceId(videoId = videoId)
                        )
                    )
                )
                return true
            } catch (e: HttpException) {
                val code = e.code()
                if (code == 401 || code == 403) {
                    throw mapFatalHttpException(e)
                }
                if (code == 409 || code == 500 || code == 503) {
                    delay(320L * (attempt + 1))
                } else {
                    return false
                }
            } catch (_: Exception) {
                return false
            }
        }
        return false
    }

    /**
     * Quota-conscious 3-Pass Multi-Pass Search Strategy:
     * - Pass 1 (maxResults=15): `<Artist> <Title> [Edition/Catalog] "Provided to YouTube"`
     * - Pass 2 (maxResults=12): `<Artist> <Title> [Catalog] "Provided to YouTube"` (only if Pass 1 missed or didn't match official Audio Art Track / requested edition)
     * - Pass 3 (maxResults=10): `<Artist> <Title> [Catalog] audio` (no quotes; only if Pass 1 + Pass 2 still returned null)
     */
    private suspend fun resolveBestOfficialAudioVideoId(
        bearer: String,
        entry: RankedSongEntry,
        version: ExportVersion,
        regionCode: String
    ): String? {
        val song = entry.song
        val cleanTitle = cleanSongTitle(song.title)
        val normTitle = normalizeTitle(cleanTitle)
        val isQuarrymen = song.catalogGroup == CatalogGroup.ANTHOLOGY &&
            QUARRYMEN_TITLES.any { normTitle.contains(it) }
        val artist = if (isQuarrymen) "The Quarrymen" else "The Beatles"

        var bestSoFar: ScoredYouTubeCandidate? = null

        // === PASS 1 (Primary, maxResults=15) ===
        val pass1Query = buildPass1Query(artist, cleanTitle, song.catalogGroup, version)
        val pass1Items = executeSearchPass(bearer, pass1Query, maxResults = 15)
        val pass1Best = evaluateSearchCandidates(
            bearer = bearer,
            searchItems = pass1Items,
            expectedTitle = cleanTitle,
            expectedArtist = artist,
            catalogGroup = song.catalogGroup,
            version = version,
            regionCode = regionCode
        )
        if (pass1Best != null) {
            bestSoFar = pass1Best
            // Early exit to preserve quota whenever Pass 1 found a clean Audio Art Track matching our goal!
            val satisfiedEdition = version == ExportVersion.LATEST_RELEASED || pass1Best.matchesRequestedEdition
            if (pass1Best.isOfficialArtTrack && satisfiedEdition) {
                return pass1Best.videoId
            }
        }

        // === PASS 2 (Broad Official Audio Fallback, maxResults=12) ===
        val pass2Query = buildPass2Query(artist, cleanTitle, song.catalogGroup)
        if (!pass2Query.equals(pass1Query, ignoreCase = true)) {
            val pass2Items = executeSearchPass(bearer, pass2Query, maxResults = 12)
            val pass2Best = evaluateSearchCandidates(
                bearer = bearer,
                searchItems = pass2Items,
                expectedTitle = cleanTitle,
                expectedArtist = artist,
                catalogGroup = song.catalogGroup,
                version = version,
                regionCode = regionCode
            )
            if (pass2Best != null && (bestSoFar == null || pass2Best.score > bestSoFar.score)) {
                bestSoFar = pass2Best
            }
            if (bestSoFar != null && bestSoFar.isOfficialArtTrack) {
                return bestSoFar.videoId
            }
        }

        // If Pass 1 or Pass 2 already found a verified official match (even non-Topic), return it without spending Pass 3 quota
        if (bestSoFar != null) {
            return bestSoFar.videoId
        }

        // === PASS 3 (Final Fallback — no quotes, maxResults=10) ===
        val pass3Query = buildPass3Query(artist, cleanTitle, song.catalogGroup)
        val pass3Items = executeSearchPass(bearer, pass3Query, maxResults = 10)
        val pass3Best = evaluateSearchCandidates(
            bearer = bearer,
            searchItems = pass3Items,
            expectedTitle = cleanTitle,
            expectedArtist = artist,
            catalogGroup = song.catalogGroup,
            version = version,
            regionCode = regionCode
        )
        return pass3Best?.videoId
    }

    private suspend fun executeSearchPass(
        bearer: String,
        query: String,
        maxResults: Int
    ): List<YouTubeSearchItem> {
        return try {
            api.searchMusicVideos(
                bearerToken = bearer,
                maxResults = maxResults,
                query = query
            ).items
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) {
                throw mapFatalHttpException(e)
            }
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun evaluateSearchCandidates(
        bearer: String,
        searchItems: List<YouTubeSearchItem>,
        expectedTitle: String,
        expectedArtist: String,
        catalogGroup: CatalogGroup,
        version: ExportVersion,
        regionCode: String
    ): ScoredYouTubeCandidate? {
        if (searchItems.isEmpty()) return null

        val candidateIds = searchItems.mapNotNull { it.id?.videoId?.takeIf { id -> id.isNotBlank() } }.distinct()
        if (candidateIds.isEmpty()) return null

        // Single 1-unit videos.list call gives full untruncated descriptions ("Provided to YouTube by...",
        // BBC/Anthology album credits) and region playability without risking 100-unit searches.
        val detailedVideos = try {
            api.getVideoDetails(
                bearerToken = bearer,
                ids = candidateIds.joinToString(",")
            ).items
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) throw mapFatalHttpException(e)
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        if (detailedVideos.isNotEmpty()) {
            val detailPick = pickBestScoredVideoDetail(
                videos = detailedVideos,
                expectedTitle = expectedTitle,
                expectedArtist = expectedArtist,
                version = version,
                catalogGroup = catalogGroup,
                regionCode = regionCode
            )
            if (detailPick != null) return detailPick
        }

        return pickBestScoredSearchItem(
            items = searchItems,
            expectedTitle = expectedTitle,
            expectedArtist = expectedArtist,
            version = version,
            catalogGroup = catalogGroup
        )
    }

    internal fun buildPass1Query(
        artist: String,
        cleanTitle: String,
        catalogGroup: CatalogGroup,
        version: ExportVersion
    ): String {
        val catalogToken = when (catalogGroup) {
            CatalogGroup.LIVE_BBC -> "BBC"
            CatalogGroup.ANTHOLOGY -> "Anthology"
            CatalogGroup.LOVE -> "Love"
            CatalogGroup.OFFICIAL_STUDIO -> ""
        }
        val editionToken = when {
            catalogGroup != CatalogGroup.OFFICIAL_STUDIO -> ""
            version == ExportVersion.REMASTERED -> "Remastered"
            version == ExportVersion.MONO -> "Mono"
            else -> ""
        }
        return listOf(artist, cleanTitle, catalogToken, editionToken, "\"Provided to YouTube\"")
            .filter { it.isNotBlank() }
            .joinToString(" ")
    }

    internal fun buildPass2Query(
        artist: String,
        cleanTitle: String,
        catalogGroup: CatalogGroup
    ): String {
        val catalogToken = when (catalogGroup) {
            CatalogGroup.LIVE_BBC -> "Live at the BBC"
            CatalogGroup.ANTHOLOGY -> "Anthology"
            CatalogGroup.LOVE -> "Love"
            CatalogGroup.OFFICIAL_STUDIO -> ""
        }
        return listOf(artist, cleanTitle, catalogToken, "\"Provided to YouTube\"")
            .filter { it.isNotBlank() }
            .joinToString(" ")
    }

    internal fun buildPass3Query(
        artist: String,
        cleanTitle: String,
        catalogGroup: CatalogGroup
    ): String {
        val catalogToken = when (catalogGroup) {
            CatalogGroup.LIVE_BBC -> "BBC"
            CatalogGroup.ANTHOLOGY -> "Anthology"
            CatalogGroup.LOVE -> "Love"
            CatalogGroup.OFFICIAL_STUDIO -> ""
        }
        return listOf(artist, cleanTitle, catalogToken, "audio")
            .filter { it.isNotBlank() }
            .joinToString(" ")
    }

    internal fun pickBestVerifiedVideoDetail(
        videos: List<YouTubeVideoDetail>,
        cleanTitle: String,
        version: ExportVersion,
        catalogGroup: CatalogGroup = CatalogGroup.OFFICIAL_STUDIO,
        regionCode: String = "US",
        expectedArtist: String = "The Beatles"
    ): String? = pickBestScoredVideoDetail(
        videos = videos,
        expectedTitle = cleanTitle,
        expectedArtist = expectedArtist,
        version = version,
        catalogGroup = catalogGroup,
        regionCode = regionCode
    )?.videoId

    internal fun pickBestOfficialCandidate(
        items: List<YouTubeSearchItem>,
        cleanTitle: String,
        version: ExportVersion,
        catalogGroup: CatalogGroup = CatalogGroup.OFFICIAL_STUDIO,
        expectedArtist: String = "The Beatles"
    ): String? = pickBestScoredSearchItem(
        items = items,
        expectedTitle = cleanTitle,
        expectedArtist = expectedArtist,
        version = version,
        catalogGroup = catalogGroup
    )?.videoId

    internal fun pickBestScoredVideoDetail(
        videos: List<YouTubeVideoDetail>,
        expectedTitle: String,
        expectedArtist: String = "The Beatles",
        version: ExportVersion,
        catalogGroup: CatalogGroup = CatalogGroup.OFFICIAL_STUDIO,
        regionCode: String = "US"
    ): ScoredYouTubeCandidate? {
        return videos
            .mapNotNull { video ->
                val videoId = video.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val snippet = video.snippet ?: return@mapNotNull null

                val privacy = video.status?.privacyStatus?.lowercase(Locale.US)
                if (privacy != null && privacy != "public") return@mapNotNull null
                val uploadStatus = video.status?.uploadStatus?.lowercase(Locale.US)
                if (uploadStatus != null && uploadStatus != "processed") return@mapNotNull null

                val catId = snippet.categoryId
                if (catId != null && catId != "10") return@mapNotNull null

                val restriction = video.contentDetails?.regionRestriction
                if (restriction != null) {
                    val userRegion = regionCode.uppercase(Locale.US)
                    val blocked = restriction.blocked?.map { it.uppercase(Locale.US) }.orEmpty()
                    if (userRegion in blocked) return@mapNotNull null
                    val allowed = restriction.allowed?.map { it.uppercase(Locale.US) }.orEmpty()
                    if (allowed.isNotEmpty() && userRegion !in allowed) return@mapNotNull null
                }

                scoreCandidate(
                    videoId = videoId,
                    snippet = snippet,
                    expectedTitle = expectedTitle,
                    expectedArtist = expectedArtist,
                    version = version,
                    catalogGroup = catalogGroup
                )
            }
            .maxByOrNull { it.score }
    }

    internal fun pickBestScoredSearchItem(
        items: List<YouTubeSearchItem>,
        expectedTitle: String,
        expectedArtist: String = "The Beatles",
        version: ExportVersion,
        catalogGroup: CatalogGroup = CatalogGroup.OFFICIAL_STUDIO
    ): ScoredYouTubeCandidate? {
        return items
            .mapNotNull { item ->
                val videoId = item.id?.videoId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val snippet = item.snippet ?: return@mapNotNull null
                scoreCandidate(
                    videoId = videoId,
                    snippet = snippet,
                    expectedTitle = expectedTitle,
                    expectedArtist = expectedArtist,
                    version = version,
                    catalogGroup = catalogGroup
                )
            }
            .maxByOrNull { it.score }
    }

    internal fun scoreCandidate(
        videoId: String,
        snippet: YouTubeSearchSnippet,
        expectedTitle: String,
        expectedArtist: String = "The Beatles",
        version: ExportVersion,
        catalogGroup: CatalogGroup = CatalogGroup.OFFICIAL_STUDIO
    ): ScoredYouTubeCandidate? {
        // 1. Decode HTML entities FIRST on title, description, and channelTitle!
        val titleDecoded = decodeHtmlEntities(snippet.title.orEmpty()).trim()
        val descDecoded = decodeHtmlEntities(snippet.description.orEmpty()).trim()
        val channelDecoded = decodeHtmlEntities(snippet.channelTitle.orEmpty()).trim()
        val channelId = snippet.channelId?.trim().orEmpty()

        val titleLower = titleDecoded.lowercase(Locale.US)
        val descLower = descDecoded.lowercase(Locale.US)
        val channelLower = channelDecoded.lowercase(Locale.US)
        val combinedLower = "$titleLower $descLower"

        // 2. Hard-reject obvious non-song junk (karaoke, covers, tutorials, tributes, reactions, etc.)
        if (HARD_REJECT_JUNK_PHRASES.any { titleLower.contains(it) || channelLower.contains(it) }) {
            return null
        }
        if (STANDALONE_COVER_REGEX.containsMatchIn(titleLower)) {
            return null
        }

        val normExpected = normalizeTitle(expectedTitle)
        val expectedIsInstrumental = INSTRUMENTAL_TITLES.any { normExpected == it || normExpected.contains(it) } ||
            normExpected.contains("instrumental")
        if (!expectedIsInstrumental && titleLower.contains("instrumental")) {
            return null
        }

        // 3. Official Audio Art Track & Channel verification (accepts Topic, Various Artists - Topic, distributor & official channels)
        val hasProvidedByOrAutoGen = descLower.contains("provided to youtube by") ||
            descLower.contains("auto-generated by youtube")
        val isTopicChannel = channelLower.endsWith("- topic") || channelLower.endsWith("– topic")
        val isOfficialArtTrack = hasProvidedByOrAutoGen || isTopicChannel

        val isOfficialMainOrKnownChannel = channelId in OFFICIAL_BEATLES_CHANNEL_IDS ||
            channelLower in OFFICIAL_MAIN_CHANNELS ||
            channelLower.contains("beatles") ||
            channelLower.contains("quarrymen")

        val expectedArtistLower = expectedArtist.lowercase(Locale.US)
        val mentionsArtist = channelLower.contains("beatles") ||
            channelLower.contains("quarrymen") ||
            titleLower.contains("beatles") ||
            titleLower.contains("quarrymen") ||
            descLower.contains("the beatles") ||
            descLower.contains("beatles") ||
            descLower.contains("quarrymen") ||
            descLower.contains("calderstone") ||
            (expectedArtistLower.isNotBlank() && (titleLower.contains(expectedArtistLower) || descLower.contains(expectedArtistLower)))

        // Accept official channel, <Artist> - Topic, OR Various Artists / collaborator Topic Art Tracks mentioning artist
        val isVerifiedOfficial = when {
            isOfficialMainOrKnownChannel -> true
            isOfficialArtTrack && mentionsArtist -> true
            else -> false
        }
        if (!isVerifiedOfficial) return null

        // 4. Title matching after stripping artist prefixes & edition suffixes
        val titleMatchBonus = computeTitleMatchBonus(
            expectedTitle = expectedTitle,
            candidateTitleDecoded = titleDecoded
        ) ?: return null

        // 5. Strict catalog-group gating for Live at the BBC, Anthology, and Love (never leak studio tracks!)
        val isBbcEvidence = combinedLower.contains("live at the bbc") ||
            combinedLower.contains("on air") ||
            titleLower.contains("bbc") ||
            descLower.contains("bbc") ||
            descLower.contains("saturday club") ||
            descLower.contains("pop go the beatles") ||
            descLower.contains("from us to you")
        val isAnthologyEvidence = combinedLower.contains("anthology") ||
            titleLower.contains("take ") ||
            titleLower.contains("demo") ||
            channelLower.contains("quarrymen") ||
            ANTHOLOGY_EXCLUSIVE_TITLES.any { normExpected.contains(it) }
        val isLoveEvidence = titleLower.contains("love") ||
            descLower.contains("· love") ||
            descLower.contains("\nlove\n") ||
            descLower.endsWith("\nlove") ||
            descLower.contains("love version") ||
            expectedTitle.contains("/")

        val catalogBonus = when (catalogGroup) {
            CatalogGroup.LIVE_BBC -> {
                if (!isBbcEvidence) return null
                40
            }
            CatalogGroup.ANTHOLOGY -> {
                if (!isAnthologyEvidence) return null
                35
            }
            CatalogGroup.LOVE -> {
                if (!isLoveEvidence) return null
                35
            }
            CatalogGroup.OFFICIAL_STUDIO -> {
                if (isBbcEvidence || combinedLower.contains("anthology")) -45 else 15
            }
        }

        // 6. Audio-Only First Scoring
        var score = titleMatchBonus + catalogBonus

        if (hasProvidedByOrAutoGen) {
            score += 170
        }
        if (isTopicChannel) {
            score += 50
        }

        val isMusicVideo = MUSIC_VIDEO_PHRASES.any { titleLower.contains(it) || descLower.contains(it) } ||
            channelLower.contains("vevo")
        if (isMusicVideo) {
            score -= 180
        }

        // Main non-Topic artist channel upload without "Provided to YouTube by" is usually a video
        if (isOfficialMainOrKnownChannel && !isTopicChannel && !hasProvidedByOrAutoGen) {
            score -= 80
        }

        // Penalize live concert videos unless the catalog track itself is a live track
        val expectedIsLive = catalogGroup == CatalogGroup.LIVE_BBC ||
            titleLower.contains("bbc") && catalogGroup == CatalogGroup.LIVE_BBC ||
            expectedTitle.lowercase(Locale.US).contains("live")
        val candidateIsLiveConcert = LIVE_CONCERT_PHRASES.any { titleLower.contains(it) }
        if (!expectedIsLive && candidateIsLiveConcert) {
            score -= 110
        }

        // 7. Edition preference bonus (with graceful fallback to best official audio!)
        val hasDatedMix = OFFICIAL_REMIX_YEAR_REGEX.containsMatchIn(titleLower) ||
            OFFICIAL_REMIX_YEAR_REGEX.containsMatchIn(descLower)
        val hasRemaster = titleLower.contains("remaster") || descLower.contains("remaster")
        val hasMono = titleLower.contains("mono") || descLower.contains("mono")

        val matchesRequestedEdition: Boolean
        val editionBonus: Int
        when (version) {
            ExportVersion.LATEST_RELEASED -> {
                matchesRequestedEdition = true
                editionBonus = when {
                    titleLower.contains("2025") || titleLower.contains("2026") -> 48
                    titleLower.contains("2023") || titleLower.contains("2024") -> 45
                    titleLower.contains("2021") || titleLower.contains("2022") -> 40
                    titleLower.contains("2018") || titleLower.contains("2019") || titleLower.contains("2020") -> 35
                    titleLower.contains("2017") -> 32
                    titleLower.contains("remastered 2009") -> 20
                    hasRemaster -> 15
                    else -> 5
                }
            }
            ExportVersion.REMASTERED -> {
                matchesRequestedEdition = hasRemaster && !hasDatedMix
                editionBonus = when {
                    titleLower.contains("remastered 2009") -> 45
                    hasRemaster && !hasDatedMix -> 35
                    hasDatedMix -> -15
                    else -> 0
                }
            }
            ExportVersion.MONO -> {
                matchesRequestedEdition = hasMono
                editionBonus = if (hasMono) 55 else 0
            }
        }
        score += editionBonus

        return ScoredYouTubeCandidate(
            videoId = videoId,
            score = score,
            isOfficialArtTrack = isOfficialArtTrack && !isMusicVideo,
            matchesRequestedEdition = matchesRequestedEdition
        )
    }

    internal fun computeTitleMatchBonus(
        expectedTitle: String,
        candidateTitleDecoded: String
    ): Int? {
        val normExpected = normalizeTitle(expectedTitle)
        val normExpectedCore = normalizeTitle(ANY_PARENS_REGEX.replace(expectedTitle, ""))
        if (normExpected.isBlank()) return null

        val strippedCandidate = stripArtistAndEditionFromTitle(candidateTitleDecoded)
        val normStrippedCandidate = normalizeTitle(strippedCandidate)
        val normCoreCandidate = normalizeTitle(ANY_PARENS_REGEX.replace(strippedCandidate, ""))
        val normFullCandidate = normalizeTitle(LEADING_ARTIST_PREFIX_REGEX.replace(candidateTitleDecoded, ""))

        // 1. Exact stripped title match
        if (normStrippedCandidate == normExpected) return 100

        // 2. Exact core title match (ignoring parenthetical subtitles)
        if (normExpectedCore.isNotBlank() &&
            (normCoreCandidate == normExpectedCore || normStrippedCandidate == normExpectedCore)
        ) {
            return 92
        }

        // 3. Candidate starts with "<expectedTitle> " and remaining tokens are only edition/year keywords
        if (normFullCandidate.startsWith("$normExpected ")) {
            val remainder = normFullCandidate.removePrefix("$normExpected ").trim()
            val remainderTokens = remainder.split(" ").filter { it.isNotBlank() }
            if (remainderTokens.isNotEmpty() && remainderTokens.all { isEditionOrYearToken(it) }) {
                return 90
            }
        }
        if (normExpectedCore.isNotBlank() && normFullCandidate.startsWith("$normExpectedCore ")) {
            val remainder = normFullCandidate.removePrefix("$normExpectedCore ").trim()
            val remainderTokens = remainder.split(" ").filter { it.isNotBlank() }
            if (remainderTokens.isNotEmpty() && remainderTokens.all { isEditionOrYearToken(it) }) {
                return 86
            }
        }

        // 4. Multi-song medley / Love mashup overlap (e.g. "Drive My Car / The Word / What You're Doing")
        if (expectedTitle.contains("/") && wordOverlapScore(normExpected, normFullCandidate) >= 0.80) {
            return 80
        }

        // 5. Fallback substring match when stripped candidate clearly starts with expected title
        if (normExpected.length >= 5 && normStrippedCandidate.startsWith("$normExpected ")) {
            val remainderTokens = normStrippedCandidate.removePrefix("$normExpected ").split(" ").filter { it.isNotBlank() }
            if (remainderTokens.size <= 3 && remainderTokens.all { isEditionOrYearToken(it) }) {
                return 82
            }
        }

        return null
    }

    internal fun stripArtistAndEditionFromTitle(rawTitle: String): String {
        var result = rawTitle
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace('“', '"')
            .replace('”', '"')
            .trim()
        result = LEADING_ARTIST_PREFIX_REGEX.replace(result, "")
        result = EDITION_PARENS_REGEX.replace(result, "")
        result = TRAILING_DASH_EDITION_REGEX.replace(result, "")
        return result.trim()
    }

    private fun isEditionOrYearToken(token: String): Boolean {
        return token in EDITION_KEYWORDS || YEAR_TOKEN_REGEX.matches(token)
    }

    internal fun decodeHtmlEntities(input: String): String =
        input.replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&apos;", "'")
            .replace("&quot;", "\"")
            .replace("&#34;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")

    internal fun normalizeTitle(input: String): String {
        val unified = input
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace('`', '\'')
            .replace('“', '"')
            .replace('”', '"')
            .replace("&", " and ")
        val noAccents = Normalizer.normalize(unified, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return noAccents.lowercase(Locale.US)
            .replace("'", "")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun buildTrackQuery(entry: RankedSongEntry, version: ExportVersion): String {
        val cleanTitle = cleanSongTitle(entry.song.title)
        val normTitle = normalizeTitle(cleanTitle)
        val isQuarrymen = entry.song.catalogGroup == CatalogGroup.ANTHOLOGY &&
            QUARRYMEN_TITLES.any { normTitle.contains(it) }
        val artist = if (isQuarrymen) "The Quarrymen" else "The Beatles"
        val catalogToken = when (entry.song.catalogGroup) {
            CatalogGroup.LIVE_BBC -> "Live at the BBC"
            CatalogGroup.ANTHOLOGY -> "Anthology"
            CatalogGroup.LOVE -> "Love"
            CatalogGroup.OFFICIAL_STUDIO -> when (version) {
                ExportVersion.LATEST_RELEASED -> ""
                ExportVersion.REMASTERED -> "Remastered"
                ExportVersion.MONO -> "Mono"
            }
        }
        return listOf(artist, cleanTitle, catalogToken).filter { it.isNotBlank() }.joinToString(" ")
    }

    fun buildYouTubeMusicSearchUrl(entry: RankedSongEntry, version: ExportVersion): String {
        val encoded = Uri.encode(buildTrackQuery(entry, version))
        return "https://music.youtube.com/search?q=$encoded"
    }

    fun buildShareableTracklist(
        title: String,
        defaultVersion: ExportVersion,
        perSongVersions: Map<String, ExportVersion> = emptyMap(),
        entries: List<RankedSongEntry>
    ): String = buildString {
        appendLine(title)
        appendLine("Default Edition: ${defaultVersion.displayName} · Ranked with The Top of the Slide")
        appendLine()
        entries.forEach { entry ->
            val v = perSongVersions[entry.song.id] ?: defaultVersion
            val vaultTag = if (entry.savedInNowhereLandVault) " [Nowhere Land Vault]" else ""
            appendLine("${entry.rank}. ${entry.song.title} — ${entry.song.album} (${entry.song.year}) [${v.shortLabel}]$vaultTag")
            appendLine("   ${buildYouTubeMusicSearchUrl(entry, v)}")
        }
    }

    private fun cleanSongTitle(title: String): String =
        EDITION_PARENS_REGEX.replace(title, "")
            .replace(Regex("\\s*\\[.*?]"), "")
            .trim()

    private fun wordOverlapScore(target: String, candidate: String): Double {
        val wt = target.split(" ").filter { it.length > 1 }.toSet()
        val wc = candidate.split(" ").filter { it.length > 1 }.toSet()
        if (wt.isEmpty()) return 0.0
        val overlap = wt.intersect(wc).size.toDouble()
        return overlap / wt.size.toDouble()
    }
}
