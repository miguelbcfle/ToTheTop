package com.example

import com.example.data.BeatlesCatalogData
import com.example.data.ITunesMediaRepository
import com.example.data.ITunesTrackDto
import com.example.data.YouTubeExportRepository
import com.example.data.YouTubeRegionRestriction
import com.example.data.YouTubeSearchItem
import com.example.data.YouTubeSearchSnippet
import com.example.data.YouTubeVideoContentDetails
import com.example.data.YouTubeVideoDetail
import com.example.data.YouTubeVideoId
import com.example.data.YouTubeVideoStatus
import com.example.domain.AudioSlotCatalog
import com.example.domain.BadgeCategory
import com.example.domain.BadgeId
import com.example.domain.BeatlesTriviaBank
import com.example.domain.RankingEngine
import com.example.model.BeatlesEra
import com.example.model.CatalogFilters
import com.example.model.CatalogGroup
import com.example.model.ExportVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RankingEngineTest {

    @Test
    fun `streak badges trigger at 4, 10, 15, 20 wins and Streak Breaker exposes defeatedSongId for Vault rescue`() {
        val random = Random(42)
        var session = RankingEngine.createNewSession(
            userId = "user-1",
            sessionId = "session-1",
            sessionName = "Official Run",
            filters = CatalogFilters(includeOfficial = true),
            random = random
        )
        val initialChampionId = session.currentChampionId

        // Push initial champion to 20 consecutive wins
        for (win in 1..20) {
            val outcome = RankingEngine.recordVote(session, initialChampionId, random)
            session = outcome.updatedSession
            when (win) {
                4 -> assertEquals(BadgeCategory.FOUR_WIN_POOL, outcome.streakOrBreakerBadge?.badge?.category)
                10 -> assertEquals(BadgeCategory.TEN_WIN_POOL, outcome.streakOrBreakerBadge?.badge?.category)
                15 -> assertEquals(BadgeCategory.FIFTEEN_WIN_POOL, outcome.streakOrBreakerBadge?.badge?.category)
                20 -> assertEquals(BadgeId.HELTER_SKELTER, outcome.streakOrBreakerBadge?.badge)
                else -> assertNull("Unexpected streak badge on win $win", outcome.streakOrBreakerBadge)
            }
        }
        assertEquals(20, session.championBadgeTier)

        // Challenger defeats the champion -> triggers Streak Breaker exposing defeatedSongId for Vault rescue
        val giantSlayerId = session.currentChallengerId
        val breakOutcome = RankingEngine.recordVote(session, giantSlayerId, random)

        assertNotNull("Expected Streak Breaker badge", breakOutcome.streakOrBreakerBadge)
        assertEquals(BadgeCategory.STREAK_BREAKER_POOL, breakOutcome.streakOrBreakerBadge?.badge?.category)
        assertEquals(initialChampionId, breakOutcome.streakOrBreakerBadge?.defeatedSongId)
        assertEquals(20, breakOutcome.streakOrBreakerBadge?.streakCount)

        // Saving the knocked-out song into Nowhere Land Vault awards a Vault medallion
        val saveOutcome = RankingEngine.saveToNowhereLandVaultWithBadge(
            session = breakOutcome.updatedSession,
            songIdToSave = initialChampionId,
            streakCount = 20,
            fromActiveMatchup = false,
            random = random
        )
        assertEquals(BadgeCategory.NOWHERE_LAND_VAULT_POOL, saveOutcome.vaultBadge.badge.category)
        assertEquals("vault_save", saveOutcome.vaultBadge.eventType)
        assertTrue(initialChampionId in saveOutcome.updatedSession.nowhereLandVaultSongIds)
        assertFalse(initialChampionId in saveOutcome.updatedSession.remainingQueueIds)
    }

    @Test
    fun `vaulting a song directly from an active matchup removes it cleanly and draws the next challenger`() {
        val random = Random(17)
        val session = RankingEngine.createNewSession(
            userId = "user-1",
            sessionId = "session-matchup-vault",
            sessionName = "Matchup Vault Test",
            filters = CatalogFilters(includeOfficial = true),
            random = random
        )
        val championId = session.currentChampionId
        val challengerId = session.currentChallengerId
        val initialComparisons = session.completedComparisons

        // Save the bottom challenger straight from the matchup without forcing a loss
        val saveChallenger = RankingEngine.saveToNowhereLandVaultWithBadge(
            session = session,
            songIdToSave = challengerId,
            streakCount = 0,
            fromActiveMatchup = true,
            random = random
        )
        val afterChallengerVault = saveChallenger.updatedSession
        assertTrue(challengerId in afterChallengerVault.nowhereLandVaultSongIds)
        assertEquals(championId, afterChallengerVault.currentChampionId)
        assertNotEquals(challengerId, afterChallengerVault.currentChallengerId)
        assertEquals(initialComparisons, afterChallengerVault.completedComparisons)

        // Now save the top champion straight from the matchup -> challenger promotes cleanly
        val promotedChallengerId = afterChallengerVault.currentChallengerId
        val saveChampion = RankingEngine.saveToNowhereLandVaultWithBadge(
            session = afterChallengerVault,
            songIdToSave = championId,
            streakCount = 0,
            fromActiveMatchup = true,
            random = random
        )
        val afterChampionVault = saveChampion.updatedSession
        assertTrue(championId in afterChampionVault.nowhereLandVaultSongIds)
        assertEquals(promotedChallengerId, afterChampionVault.currentChampionId)
        assertNotEquals(championId, afterChampionVault.currentChallengerId)
        assertEquals(0, afterChampionVault.currentStreak)
    }

    @Test
    fun `Nowhere Land Vault holds max 4 songs, supports slot replacement, and opens into the next Era`() {
        val random = Random(99)
        var session = RankingEngine.createNewSession(
            userId = "user-1",
            sessionId = "session-2",
            sessionName = "Vault Test",
            filters = CatalogFilters(includeOfficial = true),
            random = random
        )

        val candidates = session.remainingQueueIds.take(5)
        for (i in 0 until 4) {
            session = RankingEngine.saveToNowhereLandVaultWithBadge(
                session = session,
                songIdToSave = candidates[i],
                streakCount = 0,
                random = random
            ).updatedSession
        }
        assertEquals(4, session.nowhereLandVaultSongIds.size)
        for (i in 0 until 4) {
            assertFalse(candidates[i] in session.remainingQueueIds)
        }

        // Replace slot 0 when full -> replaced song returns to remainingQueueIds
        val replacedId = candidates[0]
        val newSavedId = candidates[4]
        session = RankingEngine.saveToNowhereLandVaultWithBadge(
            session = session,
            songIdToSave = newSavedId,
            streakCount = 0,
            replaceSongId = replacedId,
            random = random
        ).updatedSession
        assertEquals(4, session.nowhereLandVaultSongIds.size)
        assertTrue(newSavedId in session.nowhereLandVaultSongIds)
        assertFalse(replacedId in session.nowhereLandVaultSongIds)
        assertTrue(replacedId in session.remainingQueueIds)

        // Open Vault at the end of an Era -> all vaulted songs scatter into upcoming Era slice and free all 4 slots
        val vaultedBeforeOpen = session.nowhereLandVaultSongIds.toList()
        val opened = RankingEngine.openVaultIntoNextEra(session, random)
        assertTrue(opened.nowhereLandVaultSongIds.isEmpty())
        vaultedBeforeOpen.forEach { id ->
            assertTrue("Expected $id back in remainingQueueIds", id in opened.remainingQueueIds)
        }
    }

    @Test
    fun `surprise hidden Era 6 Nowhere Land always unlocks after Era 5 for 10 matches organizing Top 10 with no badges, streaks, or Vault`() {
        val random = Random(123)
        val baseSession = RankingEngine.createNewSession(
            userId = "user-1",
            sessionId = "session-era6",
            sessionName = "Nowhere Land Test",
            filters = CatalogFilters(includeOfficial = true),
            random = random
        )

        // Put 2 songs in the Vault and simulate being on the very last Era 5 matchup
        val vaultedA = baseSession.remainingQueueIds[0]
        val vaultedB = baseSession.remainingQueueIds[1]
        val nearEndSession = baseSession.copy(
            remainingQueueIds = emptyList(),
            nowhereLandVaultSongIds = listOf(vaultedA, vaultedB),
            highestEraGateShown = 5
        )

        val era5FinalVote = RankingEngine.recordVote(nearEndSession, nearEndSession.currentChampionId, random)
        assertFalse("Session must not finish before Surprise Hidden Era 6", era5FinalVote.updatedSession.completed)
        val transition = era5FinalVote.enteredNowhereLandEra6
        assertNotNull("Expected Surprise Hidden Era 6 Nowhere Land trigger", transition)
        assertEquals(listOf(vaultedA, vaultedB), transition?.releasedVaultSongIds)

        // Era 6 Nowhere Land prepares 11 contenders = exactly 10 head-to-head matches for the final Top 10
        var era6 = era5FinalVote.updatedSession
        val era6Roster = listOf(era6.currentChampionId, era6.currentChallengerId) + era6.remainingQueueIds
        assertTrue(era6.inPlayoff)
        assertTrue("Vault must be emptied when entering Era 6", era6.nowhereLandVaultSongIds.isEmpty())
        assertEquals(11, transition?.totalTopContenders)
        assertEquals(11, era6Roster.size)
        assertTrue(vaultedA in era6Roster)
        assertTrue(vaultedB in era6Roster)

        // Vault saving is a no-op inside Era 6
        val blockedVault = RankingEngine.saveToNowhereLandVaultWithBadge(
            session = era6,
            songIdToSave = era6.currentChampionId,
            fromActiveMatchup = true,
            random = random
        ).updatedSession
        assertTrue("Vault must remain disabled in Era 6", blockedVault.nowhereLandVaultSongIds.isEmpty())

        // Vote through all 10 matches of Era 6 and verify ZERO badges, ZERO win streaks, ZERO streak breakers
        var votesInEra6 = 0
        while (!era6.completed && votesInEra6 < 20) {
            val pickId = if (votesInEra6 % 3 == 2) era6.currentChallengerId else era6.currentChampionId
            val outcome = RankingEngine.recordVote(era6, pickId, random)
            assertNull("No badges may ever trigger in Era 6 Nowhere Land", outcome.streakOrBreakerBadge)
            assertNull("No Era gates may trigger in Era 6", outcome.nextEraGate)
            assertEquals("No win streaks in Era 6", 0, outcome.updatedSession.currentStreak)
            assertEquals("No streak badge tier in Era 6", 0, outcome.updatedSession.championBadgeTier)
            era6 = outcome.updatedSession
            votesInEra6++
        }
        assertTrue("Era 6 Nowhere Land should complete cleanly", era6.completed)
        assertEquals("Era 6 Nowhere Land must run exactly 10 matches", 10, votesInEra6)

        // Also verify Era 6 triggers even when the Vault is completely empty at the end of Era 5
        val emptyVaultEnd = baseSession.copy(
            remainingQueueIds = emptyList(),
            nowhereLandVaultSongIds = emptyList(),
            highestEraGateShown = 5
        )
        val emptyVaultOutcome = RankingEngine.recordVote(emptyVaultEnd, emptyVaultEnd.currentChampionId, random)
        assertNotNull(
            "Era 6 Nowhere Land must ALWAYS unlock after Era 5 even with empty Vault",
            emptyVaultOutcome.enteredNowhereLandEra6
        )
        assertTrue(emptyVaultOutcome.enteredNowhereLandEra6?.releasedVaultSongIds?.isEmpty() == true)
        assertEquals(11, emptyVaultOutcome.enteredNowhereLandEra6?.totalTopContenders)
    }

    @Test
    fun `strict Beatles iTunes filter rejects covers and matches official Beatles and Quarrymen Anthology tracks`() {
        val repo = ITunesMediaRepository()
        val cover = ITunesTrackDto(
            artistId = 999999L,
            artistName = "The Beatles Tribute Band",
            trackName = "Help!",
            collectionName = "Best Beatles Covers",
            previewUrl = "https://example.com/cover.m4a"
        )
        val karaoke = ITunesTrackDto(
            artistId = 888888L,
            artistName = "Karaoke Stars",
            trackName = "Help! (In the Style of The Beatles)",
            collectionName = "Karaoke Hits",
            previewUrl = "https://example.com/karaoke.m4a"
        )
        val official = ITunesTrackDto(
            artistId = 136975L,
            artistName = "The Beatles",
            trackName = "Help!",
            collectionName = "Help!",
            previewUrl = "https://example.com/official.m4a"
        )

        assertNull(repo.pickStrictBeatlesMatch(listOf(cover, karaoke), "Help!", "Help!"))
        val matched = repo.pickStrictBeatlesMatch(listOf(cover, karaoke, official), "Help!", "Help!")
        assertEquals("https://example.com/official.m4a", matched?.previewUrl)

        // Verify "That'll Be the Day" matches official The Quarrymen recording on Anthology 1, not Buddy Holly
        val buddyHolly = ITunesTrackDto(
            artistId = 555555L,
            artistName = "Buddy Holly & The Crickets",
            trackName = "That'll Be the Day",
            collectionName = "The Chirping Crickets",
            previewUrl = "https://example.com/buddy.m4a"
        )
        val quarrymen = ITunesTrackDto(
            artistId = 444444L,
            artistName = "The Quarrymen",
            trackName = "That'll Be the Day (Anthology 1 Version)",
            collectionName = "Anthology 1",
            previewUrl = "https://example.com/quarrymen.m4a"
        )
        assertNull(repo.pickStrictBeatlesMatch(listOf(buddyHolly), "That'll Be the Day", "Anthology 1–3"))
        val quarrymenMatch = repo.pickStrictBeatlesMatch(
            listOf(buddyHolly, quarrymen),
            "That'll Be the Day",
            "Anthology 1–3"
        )
        assertEquals("https://example.com/quarrymen.m4a", quarrymenMatch?.previewUrl)
    }

    @Test
    fun `YouTube Audio Art Track matcher decodes HTML entities, prefers Topic and Provided-to-YouTube over music videos, rejects covers, and handles editions gracefully`() {
        val repo = YouTubeExportRepository()

        // 1. HTML-escaped apostrophe & ampersand titles match cleanly ("Don&#39;t Let Me Down", "Twist &amp; Shout")
        val htmlEscapedTopic = YouTubeSearchItem(
            id = YouTubeVideoId("dont_art_track"),
            snippet = YouTubeSearchSnippet(
                title = "Don&#39;t Let Me Down (Remastered 2009)",
                channelId = "UC4dqLAF7yT-_DTPYzuQUT0w",
                channelTitle = "The Beatles - Topic",
                description = "Provided to YouTube by Universal Music Group · Don&#39;t Let Me Down · The Beatles"
            )
        )
        val officialMusicVideo = YouTubeSearchItem(
            id = YouTubeVideoId("dont_music_video"),
            snippet = YouTubeSearchSnippet(
                title = "The Beatles - Don&#39;t Let Me Down (Official Music Video)",
                channelId = YouTubeExportRepository.OFFICIAL_BEATLES_CHANNEL_ID,
                channelTitle = "TheBeatlesVEVO",
                description = "Official Music Video for Don't Let Me Down by The Beatles"
            )
        )
        val karaoke = YouTubeSearchItem(
            id = YouTubeVideoId("dont_karaoke"),
            snippet = YouTubeSearchSnippet(
                title = "Don&#39;t Let Me Down (Karaoke Version)",
                channelId = "UC_KARAOKE",
                channelTitle = "Sing Along Karaoke - Topic",
                description = "Provided to YouTube by Karaoke · The Beatles tribute"
            )
        )
        val acousticCover = YouTubeSearchItem(
            id = YouTubeVideoId("dont_cover"),
            snippet = YouTubeSearchSnippet(
                title = "The Beatles - Don&#39;t Let Me Down (Acoustic Cover)",
                channelId = "UC_COVER",
                channelTitle = "GuitarFan - Topic",
                description = "Provided to YouTube by Indie · Acoustic cover of The Beatles"
            )
        )

        // Junk is always hard-rejected
        assertNull(
            repo.pickBestOfficialCandidate(
                listOf(karaoke, acousticCover),
                "Don't Let Me Down",
                ExportVersion.LATEST_RELEASED
            )
        )
        // Official Audio Art Track ("The Beatles - Topic" + "Provided to YouTube by") beats Vevo Official Music Video
        assertEquals(
            "dont_art_track",
            repo.pickBestOfficialCandidate(
                listOf(karaoke, acousticCover, officialMusicVideo, htmlEscapedTopic),
                "Don't Let Me Down",
                ExportVersion.LATEST_RELEASED
            )
        )

        // HTML ampersand (&amp;) + "Various Artists - Topic" Art Track mentioning The Beatles in description
        val variousArtistsTwist = YouTubeSearchItem(
            id = YouTubeVideoId("twist_va_topic"),
            snippet = YouTubeSearchSnippet(
                title = "Twist &amp; Shout (Remastered 2009)",
                channelId = "UC_VA_TOPIC",
                channelTitle = "Various Artists - Topic",
                description = "Provided to YouTube by Universal Music Group · Twist &amp; Shout · The Beatles"
            )
        )
        val liveConcertTwist = YouTubeSearchItem(
            id = YouTubeVideoId("twist_live_shea"),
            snippet = YouTubeSearchSnippet(
                title = "The Beatles - Twist &amp; Shout (Live At Shea Stadium)",
                channelId = YouTubeExportRepository.OFFICIAL_BEATLES_CHANNEL_ID,
                channelTitle = "The Beatles",
                description = "Live concert video"
            )
        )
        assertEquals(
            "twist_va_topic",
            repo.pickBestOfficialCandidate(
                listOf(liveConcertTwist, variousArtistsTwist),
                "Twist and Shout",
                ExportVersion.REMASTERED
            )
        )

        // 2. Edition preference + graceful fallback on studio tracks (never skips when official audio exists!)
        val official2018Mix = YouTubeSearchItem(
            id = YouTubeVideoId("remix555"),
            snippet = YouTubeSearchSnippet(
                title = "Blackbird (2018 Mix)",
                channelId = "UC4dqLAF7yT-_DTPYzuQUT0w",
                channelTitle = "The Beatles - Topic",
                description = "Provided to YouTube by Universal Music Group · Blackbird (2018 Mix) · The Beatles"
            )
        )
        val officialRemaster = YouTubeSearchItem(
            id = YouTubeVideoId("official789"),
            snippet = YouTubeSearchSnippet(
                title = "Blackbird (Remastered 2009)",
                channelId = "UC4dqLAF7yT-_DTPYzuQUT0w",
                channelTitle = "The Beatles - Topic",
                description = "Provided to YouTube by Universal Music Group · Blackbird · The Beatles"
            )
        )
        val officialMono = YouTubeSearchItem(
            id = YouTubeVideoId("mono900"),
            snippet = YouTubeSearchSnippet(
                title = "Blackbird (Mono)",
                channelId = "UC4dqLAF7yT-_DTPYzuQUT0w",
                channelTitle = "The Beatles - Topic",
                description = "Provided to YouTube by Universal Music Group · Blackbird (Mono) · The Beatles"
            )
        )

        // REMASTERED prefers Remastered 2009 over 2018 Mix, and gracefully falls back to 2018 Mix if no remaster exists
        assertEquals(
            "official789",
            repo.pickBestOfficialCandidate(listOf(official2018Mix, officialRemaster), "Blackbird", ExportVersion.REMASTERED)
        )
        assertEquals(
            "remix555",
            repo.pickBestOfficialCandidate(listOf(official2018Mix), "Blackbird", ExportVersion.REMASTERED)
        )

        // LATEST_RELEASED prefers official 2018 Mix over 2009 Remaster
        assertEquals(
            "remix555",
            repo.pickBestOfficialCandidate(listOf(officialRemaster, official2018Mix), "Blackbird", ExportVersion.LATEST_RELEASED)
        )

        // MONO prefers Mono over Remastered, and gracefully falls back to official stereo audio when no Mono exists
        assertEquals(
            "mono900",
            repo.pickBestOfficialCandidate(listOf(officialRemaster, officialMono), "Blackbird", ExportVersion.MONO)
        )
        assertEquals(
            "official789",
            repo.pickBestOfficialCandidate(listOf(officialRemaster), "Blackbird", ExportVersion.MONO)
        )

        // 3. Multi-pass queries never quote the song title or include full album names
        assertEquals(
            "The Beatles Let It Be \"Provided to YouTube\"",
            repo.buildPass1Query("The Beatles", "Let It Be", CatalogGroup.OFFICIAL_STUDIO, ExportVersion.LATEST_RELEASED)
        )
        assertEquals(
            "The Beatles Let It Be Remastered \"Provided to YouTube\"",
            repo.buildPass1Query("The Beatles", "Let It Be", CatalogGroup.OFFICIAL_STUDIO, ExportVersion.REMASTERED)
        )
        assertEquals(
            "The Beatles Let It Be \"Provided to YouTube\"",
            repo.buildPass2Query("The Beatles", "Let It Be", CatalogGroup.OFFICIAL_STUDIO)
        )
        assertEquals(
            "The Beatles Let It Be audio",
            repo.buildPass3Query("The Beatles", "Let It Be", CatalogGroup.OFFICIAL_STUDIO)
        )

        // 4. Strict BBC catalog check rejects studio album upload & region-blocked track, selects playable official BBC Art Track
        val studioTicket = YouTubeVideoDetail(
            id = "studio_bbc_wrong",
            snippet = YouTubeSearchSnippet(
                title = "I Saw Her Standing There (Remastered 2009)",
                channelId = YouTubeExportRepository.OFFICIAL_BEATLES_CHANNEL_ID,
                channelTitle = "The Beatles - Topic",
                description = "Provided to YouTube by Universal Music Group · Please Please Me",
                categoryId = "10"
            ),
            status = YouTubeVideoStatus(privacyStatus = "public", uploadStatus = "processed")
        )
        val blockedBbc = YouTubeVideoDetail(
            id = "bbc_blocked_us",
            snippet = YouTubeSearchSnippet(
                title = "I Saw Her Standing There (Live At The BBC For \"Saturday Club\" / 1963)",
                channelId = YouTubeExportRepository.OFFICIAL_BEATLES_CHANNEL_ID,
                channelTitle = "The Beatles - Topic",
                description = "Provided to YouTube by Universal Music Group · On Air - Live at the BBC Volume 2",
                categoryId = "10"
            ),
            contentDetails = YouTubeVideoContentDetails(
                regionRestriction = YouTubeRegionRestriction(blocked = listOf("US"))
            ),
            status = YouTubeVideoStatus(privacyStatus = "public", uploadStatus = "processed")
        )
        val playableBbc = YouTubeVideoDetail(
            id = "bbc_playable_us",
            snippet = YouTubeSearchSnippet(
                title = "I Saw Her Standing There (Live At The BBC For \"Saturday Club\" / 1963)",
                channelId = YouTubeExportRepository.OFFICIAL_BEATLES_CHANNEL_ID,
                channelTitle = "The Beatles - Topic",
                description = "Provided to YouTube by Universal Music Group · On Air - Live at the BBC Volume 2",
                categoryId = "10"
            ),
            status = YouTubeVideoStatus(privacyStatus = "public", uploadStatus = "processed")
        )

        assertNull(
            repo.pickBestVerifiedVideoDetail(
                videos = listOf(studioTicket, blockedBbc),
                cleanTitle = "I Saw Her Standing There",
                version = ExportVersion.LATEST_RELEASED,
                catalogGroup = CatalogGroup.LIVE_BBC,
                regionCode = "US"
            )
        )
        assertEquals(
            "bbc_playable_us",
            repo.pickBestVerifiedVideoDetail(
                videos = listOf(studioTicket, blockedBbc, playableBbc),
                cleanTitle = "I Saw Her Standing There",
                version = ExportVersion.LATEST_RELEASED,
                catalogGroup = CatalogGroup.LIVE_BBC,
                regionCode = "US"
            )
        )
    }

    @Test
    fun `Live at the BBC catalog contains full Vol 1 and Vol 2 tracklists and strict iTunes filter rejects non-BBC studio albums`() {
        val bbcOnlySongs = BeatlesCatalogData.filterSongs(
            CatalogFilters(
                includeOfficial = false,
                includeAnthology = false,
                includeLove = false,
                includeBbc = true
            )
        )
        val bbcAllWithAlternates = BeatlesCatalogData.filterSongs(
            CatalogFilters(
                includeOfficial = false,
                includeAnthology = false,
                includeLove = false,
                includeBbc = true,
                includeDuplicates = true
            )
        )
        assertTrue("Expected unique BBC Vol 1 & Vol 2 songs (>= 75 tracks), got ${bbcOnlySongs.size}", bbcOnlySongs.size >= 75)
        assertTrue("Expected full BBC Vol 1 & Vol 2 tracklists with alternates (>= 90 tracks), got ${bbcAllWithAlternates.size}", bbcAllWithAlternates.size >= 90)
        assertTrue("Every track in BBC-only filter must belong to LIVE_BBC", bbcOnlySongs.all { it.catalogGroup == CatalogGroup.LIVE_BBC })
        assertTrue(bbcOnlySongs.any { it.album == "Live at the BBC" && it.title.contains("Soldier of Love") })
        assertTrue(bbcOnlySongs.any { it.album == "On Air – Live at the BBC Volume 2" && it.title.contains("I'm Talking About You") })

        // Verify strict iTunes BBC album filter never pulls studio album cover/audio for a BBC song
        val repo = ITunesMediaRepository()
        val studioVersion = ITunesTrackDto(
            artistId = 136975L,
            artistName = "The Beatles",
            trackName = "Roll Over Beethoven",
            collectionName = "With The Beatles",
            previewUrl = "https://example.com/studio.m4a"
        )
        val bbcVersion = ITunesTrackDto(
            artistId = 136975L,
            artistName = "The Beatles",
            trackName = "Roll Over Beethoven (Live at the BBC)",
            collectionName = "Live at the BBC",
            previewUrl = "https://example.com/bbc.m4a"
        )
        assertNull(
            repo.pickStrictBeatlesMatch(
                results = listOf(studioVersion),
                cleanTitle = "Roll Over Beethoven (Live at the BBC)",
                album = "Live at the BBC",
                requiredCatalogGroup = CatalogGroup.LIVE_BBC
            )
        )
        assertEquals(
            "https://example.com/bbc.m4a",
            repo.pickStrictBeatlesMatch(
                results = listOf(studioVersion, bbcVersion),
                cleanTitle = "Roll Over Beethoven (Live at the BBC)",
                album = "Live at the BBC",
                requiredCatalogGroup = CatalogGroup.LIVE_BBC
            )?.previewUrl
        )
    }

    @Test
    fun `22 badges, 28 exact audio windows, Come Together, 20s The End, and Era Complete transitions are configured`() {
        assertEquals(22, BadgeId.entries.size)
        assertTrue(BadgeId.entries.all { it.previewSongTitle.isNotBlank() })
        assertEquals(28, AudioSlotCatalog.allSlots.size)
        assertEquals(28, AudioSlotCatalog.allSlots.map { it.slotKey }.toSet().size)
        assertTrue(BeatlesTriviaBank.questions.size >= 20)

        // Exact user-specified songs and timestamp windows
        assertEquals("I Saw Her Standing There", BadgeId.THREE_FAW.previewSongTitle)
        assertEquals(0L, BadgeId.THREE_FAW.sampleStartMs)
        assertEquals(10_000L, BadgeId.THREE_FAW.sampleDurationMs)

        assertEquals("Come Together", BadgeId.FAB_FOUR.previewSongTitle)
        assertEquals(0L, BadgeId.FAB_FOUR.sampleStartMs)
        assertEquals(10_000L, BadgeId.FAB_FOUR.sampleDurationMs)

        assertEquals("Happiness Is a Warm Gun", BadgeId.WARM_GUN.previewSongTitle)
        assertEquals(121_000L, BadgeId.WARM_GUN.sampleStartMs) // 2:01
        assertEquals(10_000L, BadgeId.WARM_GUN.sampleDurationMs) // -> 2:11

        assertEquals("Get Back", BadgeId.GET_BACK.previewSongTitle)
        assertEquals(131_000L, BadgeId.GET_BACK.sampleStartMs) // 2:11
        assertEquals(10_000L, BadgeId.GET_BACK.sampleDurationMs) // -> 2:21

        assertEquals("Bésame Mucho", BadgeId.BESAME_MUCHO.previewSongTitle)
        assertEquals(0L, BadgeId.BESAME_MUCHO.sampleStartMs)
        assertEquals(10_000L, BadgeId.BESAME_MUCHO.sampleDurationMs)

        assertEquals("Helter Skelter", BadgeId.HELTER_SKELTER.previewSongTitle)
        assertEquals(262_000L, BadgeId.HELTER_SKELTER.sampleStartMs) // 4:22
        assertEquals(8_000L, BadgeId.HELTER_SKELTER.sampleDurationMs) // -> 4:30

        assertEquals("All My Loving (Live On The Ed Sullivan Show - Remastered)", BeatlesEra.ERA_2_BEATLEMANIA.gateSongTitle)
        assertEquals(0L, BeatlesEra.ERA_2_BEATLEMANIA.gateStartMs)
        assertEquals(10_000L, BeatlesEra.ERA_2_BEATLEMANIA.gateDurationMs)

        assertEquals("The End", BeatlesEra.ERA_5_ABBEY_ROAD.gateSongTitle)
        assertEquals(90_000L, BeatlesEra.ERA_5_ABBEY_ROAD.gateStartMs) // 1:30
        assertEquals(20_000L, BeatlesEra.ERA_5_ABBEY_ROAD.gateDurationMs) // -> 1:50 (20s)

        // Verify paired Vault save badge honors the exact invited medallion (e.g., Honey Pie or Help!)
        val random = Random(7)
        val session = RankingEngine.createNewSession(
            userId = "user-1",
            sessionId = "session-vault-pair",
            sessionName = "Paired Vault Test",
            filters = CatalogFilters(includeOfficial = true),
            random = random
        )
        val honeySave = RankingEngine.saveToNowhereLandVaultWithBadge(
            session = session,
            songIdToSave = session.remainingQueueIds.first(),
            streakCount = 0,
            preferredBadge = BadgeId.HONEY_PIE,
            random = random
        )
        assertEquals(BadgeId.HONEY_PIE, honeySave.vaultBadge.badge)

        // Verify EraComplete is emitted when crossing from Era 1 -> Era 2
        var eraSession = session.copy(highestEraGateShown = 1)
        var sawEraComplete = false
        while (!eraSession.completed && !sawEraComplete) {
            val outcome = RankingEngine.recordVote(eraSession, eraSession.currentChampionId, random)
            eraSession = outcome.updatedSession
            if (outcome.nextEraGate == BeatlesEra.ERA_2_BEATLEMANIA) {
                assertEquals(BeatlesEra.ERA_1_EARLY_YEARS, outcome.completedEra)
                sawEraComplete = true
            }
        }
        assertTrue("Expected EraComplete when transitioning from Era 1 to Era 2", sawEraComplete)

        // Verify accented Bésame Mucho matches official Beatles track
        val repo = ITunesMediaRepository()
        val besame = ITunesTrackDto(
            artistId = 136975L,
            artistName = "The Beatles",
            trackName = "Bésame Mucho (Anthology 1 Version)",
            collectionName = "Anthology 1",
            previewUrl = "https://example.com/besame.m4a"
        )
        assertEquals(
            "https://example.com/besame.m4a",
            repo.pickStrictBeatlesMatch(listOf(besame), "Bésame Mucho", "")?.previewUrl
        )
    }
}
