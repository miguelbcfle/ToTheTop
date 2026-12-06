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
        @Query("regionCode") regionCode: String,
        @Query("maxResults") maxResults: Int = 15,
        @Query("q") query: String
    ): YouTubeSearchResponse

    @GET("youtube/v3/search")
    suspend fun searchVideoOnChannel(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("channelId") channelId: String,
        @Query("regionCode") regionCode: String,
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
}

class YouTubeExportRepository {
    companion object {
        const val YOUTUBE_SCOPE = "https://www.googleapis.com/auth/youtube"

        // Verified official YouTube channels for The Beatles & Quarrymen catalog
        const val OFFICIAL_BEATLES_CHANNEL_ID = "UCc4K7bAqpdBP8jh1j9XZAww"
        private val OFFICIAL_BEATLES_CHANNEL_IDS = setOf(
            OFFICIAL_BEATLES_CHANNEL_ID,        // The Beatles (Official Artist Channel)
            "UC4dqLAF7yT-_DTPYzuQUT0w",          // The Beatles - Topic (UMG auto-generated)
            "UC2XdaAVURebkxfcrNzxU8XQ"           // TheBeatlesVEVO
        )

        private val OFFICIAL_CHANNEL_TITLES = setOf(
            "the beatles",
            "the beatles - topic",
            "thebeatlesvevo",
            "the quarrymen",
            "the quarrymen - topic"
        )

        private val QUARRYMEN_TITLES = setOf(
            "in spite of all the danger",
            "thatll be the day",
            "cayenne",
            "hallelujah i love her so",
            "youll be mine"
        )

        // Tracks whose official Beatles release exists primarily on Anthology 1–3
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

        // Always block unofficial fan uploads, covers, DJ remixes, karaoke, tutorials, documentaries
        private val FAN_AND_UNOFFICIAL_BLOCKLIST = listOf(
            "club mix",
            "extended mix",
            "dj mix",
            "dj ",
            "bootleg",
            "unofficial",
            "cover",
            "karaoke",
            "lyric video",
            "lyrics",
            "tutorial",
            "guitar lesson",
            "piano lesson",
            "drum cover",
            "bass cover",
            "acoustic cover",
            "piano version",
            "orchestra",
            "symphony",
            "reaction",
            "tribute",
            "fan made",
            "fan-made",
            "fan video",
            "made famous",
            "instrumental version",
            "backing track",
            "8d audio",
            "8-bit",
            "8 bit",
            "lo-fi",
            "lofi",
            "sped up",
            "slowed",
            "nightcore",
            "reverb",
            "parody",
            "mashup",
            "ai cover",
            "review",
            "breakdown",
            "ranking",
            "behind the scenes",
            "making of",
            "trailer",
            "documentary",
            "interview"
        )

        // Official newer Giles Martin / anniversary remix years (allowed for LATEST_RELEASED, rejected for REMASTERED/MONO)
        private val OFFICIAL_REMIX_YEAR_REGEX = Regex("\\b(2017|2018|2019|2020|2021|2022|2023|2024|2025)\\s*(stereo\\s*)?(mix|remix)\\b")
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

    private class QuotaExceededSignal(message: String) : Exception(message)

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

            val created = api.createPlaylist(
                bearerToken = bearer,
                body = CreatePlaylistRequest(
                    snippet = YouTubePlaylistSnippet(
                        title = playlistTitle.ifBlank { "My Top ${entries.size} Beatles ($editionSummary)" },
                        description = "Official Beatles Catalog · Ranked in The Top of the Slide · $editionSummary"
                    ),
                    status = YouTubePlaylistStatus(privacyStatus = "private")
                )
            )

            var matched = 0
            val missed = mutableListOf<MissedExportTrack>()
            var quotaHit = false

            for (index in entries.indices) {
                val entry = entries[index]
                val targetVersion = perSongVersions[entry.song.id] ?: defaultVersion
                withContext(Dispatchers.Main) {
                    onTrackProgress(index + 1, entries.size, entry.song.title)
                }

                if (quotaHit) {
                    missed.add(
                        MissedExportTrack(
                            title = entry.song.title,
                            version = targetVersion,
                            reason = "YouTube API daily quota limit reached"
                        )
                    )
                    continue
                }

                val videoId = try {
                    resolveStrictOfficialVideoId(
                        bearer = bearer,
                        entry = entry,
                        version = targetVersion,
                        regionCode = regionCode
                    )
                } catch (_: QuotaExceededSignal) {
                    quotaHit = true
                    missed.add(
                        MissedExportTrack(
                            title = entry.song.title,
                            version = targetVersion,
                            reason = "YouTube API daily quota limit reached"
                        )
                    )
                    continue
                }

                if (!videoId.isNullOrBlank()) {
                    val inserted = insertPlaylistItemWithRetry(bearer, created.id, videoId)
                    if (inserted) {
                        matched++
                        // Gentle pacing prevents YouTube playlistItems 409 concurrent-write conflicts
                        delay(250L)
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
                    missed.add(
                        MissedExportTrack(
                            title = entry.song.title,
                            version = targetVersion,
                            reason = "No exact playable official ${targetVersion.shortLabel} track found"
                        )
                    )
                }
            }

            // Confirm the real stored item count on YouTube so UI never over-reports hidden/failed inserts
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
                    quotaLimited = quotaHit
                )
            )
        } catch (e: HttpException) {
            val code = e.code()
            val errorText = runCatching { e.response()?.errorBody()?.string().orEmpty() }.getOrDefault("")
            val message = when {
                code == 403 && errorText.contains("quotaExceeded", ignoreCase = true) ->
                    "YouTube Data API daily quota has been reached. Try again later or use Share List / direct track links."
                code == 401 || code == 403 ->
                    "YouTube authorization expired or missing permission (HTTP $code). Please re-authorize and try again."
                else -> "YouTube export failed (HTTP $code): ${e.localizedMessage ?: "Network error"}"
            }
            Result.failure(Exception(message, e))
        } catch (e: Exception) {
            Result.failure(e)
        }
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
                if (code == 409 || code == 500 || code == 503) {
                    delay(350L * (attempt + 1))
                } else {
                    return false
                }
            } catch (_: Exception) {
                return false
            }
        }
        return false
    }

    private suspend fun resolveStrictOfficialVideoId(
        bearer: String,
        entry: RankedSongEntry,
        version: ExportVersion,
        regionCode: String
    ): String? {
        val song = entry.song
        val cleanTitle = cleanSongTitle(song.title)
        val normTitle = normalize(cleanTitle)
        val isQuarrymen = song.catalogGroup == CatalogGroup.ANTHOLOGY &&
            QUARRYMEN_TITLES.any { normTitle.contains(it) }

        val primaryQuery = buildCatalogAwareSearchQuery(
            cleanTitle = cleanTitle,
            catalogGroup = song.catalogGroup,
            version = version,
            isQuarrymen = isQuarrymen
        )

        // Stage 1: Single targeted Music-category search (preserves BBC / Anthology / Love / Edition context)
        val stage1SearchItems = executeSearchOrThrowQuota {
            api.searchMusicVideos(
                bearerToken = bearer,
                regionCode = regionCode,
                maxResults = 15,
                query = primaryQuery
            ).items
        }
        val stage1Verified = verifyAndPickBestCandidate(
            bearer = bearer,
            searchItems = stage1SearchItems,
            cleanTitle = cleanTitle,
            catalogGroup = song.catalogGroup,
            version = version,
            regionCode = regionCode
        )
        if (stage1Verified != null) return stage1Verified

        // Stage 2: Official Beatles channel search (only if Stage 1 had zero strict playable hits)
        val channelQuery = when (song.catalogGroup) {
            CatalogGroup.LIVE_BBC -> "$cleanTitle BBC"
            CatalogGroup.ANTHOLOGY -> "$cleanTitle Anthology"
            CatalogGroup.LOVE -> "$cleanTitle Love"
            CatalogGroup.OFFICIAL_STUDIO -> when (version) {
                ExportVersion.MONO -> "$cleanTitle Mono"
                ExportVersion.REMASTERED -> "$cleanTitle Remastered"
                ExportVersion.LATEST_RELEASED -> cleanTitle
            }
        }
        val stage2SearchItems = executeSearchOrThrowQuota {
            api.searchVideoOnChannel(
                bearerToken = bearer,
                channelId = OFFICIAL_BEATLES_CHANNEL_ID,
                regionCode = regionCode,
                maxResults = 15,
                query = channelQuery
            ).items
        }
        return verifyAndPickBestCandidate(
            bearer = bearer,
            searchItems = stage2SearchItems,
            cleanTitle = cleanTitle,
            catalogGroup = song.catalogGroup,
            version = version,
            regionCode = regionCode
        )
    }

    private suspend fun executeSearchOrThrowQuota(
        block: suspend () -> List<YouTubeSearchItem>
    ): List<YouTubeSearchItem> {
        return try {
            block()
        } catch (e: HttpException) {
            val body = runCatching { e.response()?.errorBody()?.string().orEmpty() }.getOrDefault("")
            if ((e.code() == 403 || e.code() == 429) &&
                (body.contains("quotaExceeded", ignoreCase = true) ||
                    body.contains("rateLimitExceeded", ignoreCase = true) ||
                    body.contains("dailyLimitExceeded", ignoreCase = true))
            ) {
                throw QuotaExceededSignal("YouTube API quota exceeded")
            }
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun verifyAndPickBestCandidate(
        bearer: String,
        searchItems: List<YouTubeSearchItem>,
        cleanTitle: String,
        catalogGroup: CatalogGroup,
        version: ExportVersion,
        regionCode: String
    ): String? {
        val candidateIds = searchItems
            .mapNotNull { it.id?.videoId?.takeIf { id -> id.isNotBlank() } }
            .distinct()
            .take(15)
        if (candidateIds.isEmpty()) return null

        // Single 1-unit videos.list call gives full untruncated descriptions, categoryId, and region restrictions!
        val detailedVideos = try {
            api.getVideoDetails(
                bearerToken = bearer,
                ids = candidateIds.joinToString(",")
            ).items
        } catch (_: Exception) {
            // Fall back to search snippets if videos.list momentarily fails
            return pickBestOfficialCandidate(
                items = searchItems,
                cleanTitle = cleanTitle,
                version = version,
                catalogGroup = catalogGroup
            )
        }

        return pickBestVerifiedVideoDetail(
            videos = detailedVideos,
            cleanTitle = cleanTitle,
            version = version,
            catalogGroup = catalogGroup,
            regionCode = regionCode
        )
    }

    internal fun buildCatalogAwareSearchQuery(
        cleanTitle: String,
        catalogGroup: CatalogGroup,
        version: ExportVersion,
        isQuarrymen: Boolean = false
    ): String = when (catalogGroup) {
        CatalogGroup.LIVE_BBC -> {
            val suffix = if (version == ExportVersion.MONO) "Mono" else ""
            "The Beatles $cleanTitle Live at the BBC $suffix".trim()
        }
        CatalogGroup.ANTHOLOGY -> {
            val artist = if (isQuarrymen) "The Quarrymen" else "The Beatles"
            "$artist $cleanTitle Anthology"
        }
        CatalogGroup.LOVE -> "The Beatles $cleanTitle Love"
        CatalogGroup.OFFICIAL_STUDIO -> when (version) {
            ExportVersion.LATEST_RELEASED -> "The Beatles $cleanTitle"
            ExportVersion.REMASTERED -> "The Beatles $cleanTitle Remastered 2009"
            ExportVersion.MONO -> "The Beatles $cleanTitle Mono"
        }
    }

    internal fun pickBestVerifiedVideoDetail(
        videos: List<YouTubeVideoDetail>,
        cleanTitle: String,
        version: ExportVersion,
        catalogGroup: CatalogGroup = CatalogGroup.OFFICIAL_STUDIO,
        regionCode: String = "US"
    ): String? {
        val normTarget = normalize(cleanTitle)
        return videos
            .mapNotNull { video ->
                val videoId = video.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val snippet = video.snippet ?: return@mapNotNull null

                // Verify public & processed so YouTube Music will actually display it
                val privacy = video.status?.privacyStatus?.lowercase(Locale.US)
                if (privacy != null && privacy != "public") return@mapNotNull null
                val uploadStatus = video.status?.uploadStatus?.lowercase(Locale.US)
                if (uploadStatus != null && uploadStatus != "processed") return@mapNotNull null

                // Verify Music category (categoryId == "10") so YouTube Music never hides it
                val catId = snippet.categoryId
                if (catId != null && catId != "10") return@mapNotNull null

                // Verify playable in the user's region (prevents "4 added" -> 0 visible in YouTube Music!)
                val restriction = video.contentDetails?.regionRestriction
                if (restriction != null) {
                    val blocked = restriction.blocked?.map { it.uppercase(Locale.US) }.orEmpty()
                    if (regionCode.uppercase(Locale.US) in blocked) return@mapNotNull null
                    val allowed = restriction.allowed?.map { it.uppercase(Locale.US) }.orEmpty()
                    if (allowed.isNotEmpty() && regionCode.uppercase(Locale.US) !in allowed) return@mapNotNull null
                }

                val score = scoreOfficialCandidate(
                    snippet = snippet,
                    normTarget = normTarget,
                    version = version,
                    catalogGroup = catalogGroup
                ) ?: return@mapNotNull null

                videoId to score
            }
            .maxByOrNull { it.second }
            ?.first
    }

    internal fun pickBestOfficialCandidate(
        items: List<YouTubeSearchItem>,
        cleanTitle: String,
        version: ExportVersion,
        catalogGroup: CatalogGroup = CatalogGroup.OFFICIAL_STUDIO
    ): String? {
        val normTarget = normalize(cleanTitle)
        return items
            .mapNotNull { item ->
                val videoId = item.id?.videoId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val snippet = item.snippet ?: return@mapNotNull null
                val score = scoreOfficialCandidate(
                    snippet = snippet,
                    normTarget = normTarget,
                    version = version,
                    catalogGroup = catalogGroup
                ) ?: return@mapNotNull null
                videoId to score
            }
            .maxByOrNull { it.second }
            ?.first
    }

    private fun scoreOfficialCandidate(
        snippet: YouTubeSearchSnippet,
        normTarget: String,
        version: ExportVersion,
        catalogGroup: CatalogGroup
    ): Int? {
        if (!isVerifiedOfficialBeatlesUpload(snippet)) return null

        val titleRaw = decodeHtmlEntities(snippet.title.orEmpty())
        val descRaw = decodeHtmlEntities(snippet.description.orEmpty())
        val titleLower = titleRaw.lowercase(Locale.US)
        val descLower = descRaw.lowercase(Locale.US)
        val combinedLower = "$titleLower $descLower"

        // Hard block fan uploads, covers, DJ remixes, karaoke, tutorials, lyrics, documentaries
        if (FAN_AND_UNOFFICIAL_BLOCKLIST.any { titleLower.contains(it) }) return null

        // Block unofficial "remix" unless it's an officially dated Beatles/Giles Martin mix for LATEST_RELEASED
        val hasOfficialDatedMix = OFFICIAL_REMIX_YEAR_REGEX.containsMatchIn(titleLower) ||
            OFFICIAL_REMIX_YEAR_REGEX.containsMatchIn(descLower) ||
            titleLower.contains("giles martin")
        if (titleLower.contains("remix") && !hasOfficialDatedMix) return null

        // Strong song title match
        val normTitle = normalize(titleRaw)
        val titleScore = when {
            normTitle.startsWith(normTarget) -> 100
            normTitle.contains(normTarget) -> 85
            wordOverlapScore(normTarget, normTitle) >= 0.80 -> 65
            else -> return null
        }

        // Strict catalog-group checks so BBC-only and Anthology-only exports NEVER pull wrong studio albums!
        val isBbcEvidence = combinedLower.contains("live at the bbc") ||
            combinedLower.contains("on air") ||
            titleLower.contains("bbc") ||
            descLower.contains("bbc")
        val isAnthologyEvidence = combinedLower.contains("anthology") ||
            ANTHOLOGY_EXCLUSIVE_TITLES.any { normTarget.contains(it) }
        val isLoveEvidence = titleLower.contains("love") ||
            descLower.contains("love\n") ||
            descLower.contains("· love") ||
            descLower.contains("love version")

        val catalogScore = when (catalogGroup) {
            CatalogGroup.LIVE_BBC -> {
                if (!isBbcEvidence) return null // Strict BBC only!
                80
            }
            CatalogGroup.ANTHOLOGY -> {
                if (!isAnthologyEvidence) return null // Strict Anthology only!
                75
            }
            CatalogGroup.LOVE -> {
                if (!isLoveEvidence) return null
                75
            }
            CatalogGroup.OFFICIAL_STUDIO -> {
                if (isBbcEvidence || combinedLower.contains("anthology")) -35 else 20
            }
        }

        // Strict edition scoring for Latest released version, Remastered, and Mono
        val editionScore = when (version) {
            ExportVersion.MONO -> {
                // Strictly require official Mono master
                if (!titleLower.contains("mono") && !descLower.contains("mono")) return null
                if (hasOfficialDatedMix) return null
                60
            }
            ExportVersion.REMASTERED -> {
                // Strictly require official Remastered edition (exclude Giles Martin anniversary remixes)
                if (hasOfficialDatedMix) return null
                val hasRemaster = titleLower.contains("remaster") || descLower.contains("remaster")
                // BBC Vol. 1 (2013 remaster) & Anthology tracks are official remastered catalog releases
                if (!hasRemaster && catalogGroup == CatalogGroup.OFFICIAL_STUDIO) return null
                when {
                    titleLower.contains("remastered 2009") -> 60
                    titleLower.contains("remastered") -> 50
                    descLower.contains("remastered") -> 40
                    else -> 25
                }
            }
            ExportVersion.LATEST_RELEASED -> {
                // Prefer the newest official Beatles release/mix (2025..2017 -> 2013 -> 2009 -> official)
                when {
                    titleLower.contains("2025") -> 75
                    titleLower.contains("2024") -> 72
                    titleLower.contains("2023") -> 70
                    titleLower.contains("2022") -> 66
                    titleLower.contains("2021") -> 62
                    titleLower.contains("2019") -> 58
                    titleLower.contains("2018") -> 54
                    titleLower.contains("2017") -> 50
                    titleLower.contains("2013") -> 46
                    titleLower.contains("remastered 2009") -> 40
                    titleLower.contains("remastered") -> 35
                    else -> 20
                }
            }
        }

        val isOfficialAudio = descLower.contains("provided to youtube") ||
            descLower.contains("auto-generated by youtube") ||
            snippet.channelTitle.equals("The Beatles - Topic", ignoreCase = true) ||
            snippet.channelTitle.equals("The Quarrymen - Topic", ignoreCase = true)
        val audioScore = if (isOfficialAudio) 50 else 0
        val videoPenalty = if (titleLower.contains("music video") || titleLower.contains("promotional film")) -25 else 0

        return titleScore + catalogScore + editionScore + audioScore + videoPenalty
    }

    internal fun isVerifiedOfficialBeatlesUpload(snippet: YouTubeSearchSnippet): Boolean {
        val channelId = snippet.channelId?.trim().orEmpty()
        val channelTitle = snippet.channelTitle?.trim()?.lowercase(Locale.US).orEmpty()
        val descLower = snippet.description?.lowercase(Locale.US).orEmpty()
        if (channelId in OFFICIAL_BEATLES_CHANNEL_IDS) return true
        if (channelTitle in OFFICIAL_CHANNEL_TITLES) return true
        if (descLower.contains("provided to youtube by universal music group") &&
            (descLower.contains("the beatles") || descLower.contains("quarrymen") || descLower.contains("calderstone"))
        ) {
            return true
        }
        return false
    }

    fun buildTrackQuery(entry: RankedSongEntry, version: ExportVersion): String {
        val cleanTitle = cleanSongTitle(entry.song.title)
        val normTitle = normalize(cleanTitle)
        val isQuarrymen = entry.song.catalogGroup == CatalogGroup.ANTHOLOGY &&
            QUARRYMEN_TITLES.any { normTitle.contains(it) }
        return buildCatalogAwareSearchQuery(
            cleanTitle = cleanTitle,
            catalogGroup = entry.song.catalogGroup,
            version = version,
            isQuarrymen = isQuarrymen
        )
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
        title.replace(Regex("\\s*\\(.*?\\)"), "")
            .replace(Regex("\\s*\\[.*?]"), "")
            .trim()

    private fun decodeHtmlEntities(input: String): String =
        input.replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&quot;", "\"")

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

    private fun wordOverlapScore(target: String, candidate: String): Double {
        val wt = target.split(" ").filter { it.length > 1 }.toSet()
        val wc = candidate.split(" ").filter { it.length > 1 }.toSet()
        if (wt.isEmpty()) return 0.0
        val overlap = wt.intersect(wc).size.toDouble()
        return overlap / wt.size.toDouble()
    }
}
