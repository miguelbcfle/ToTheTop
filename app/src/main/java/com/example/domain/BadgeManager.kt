package com.example.domain

import org.json.JSONObject
import kotlin.random.Random

enum class BadgeCategory(val sectionTitle: String) {
    FOUR_WIN_POOL("4-Win Streak Pool"),
    TEN_WIN_POOL("10-Win Streak Pool"),
    FIFTEEN_WIN_POOL("15-Win Streak Pool"),
    TWENTY_WIN_PEAK("20-Win Peak"),
    STREAK_BREAKER_POOL("Streak Breaker Pool"),
    NOWHERE_LAND_VAULT_POOL("Nowhere Land Vault Pool")
}

enum class BadgeId(
    val id: String,
    val eventType: String,
    val badgeName: String,
    val visualDescription: String,
    val phrase: String,
    val category: BadgeCategory,
    val audioSlotKey: String,
    val previewSongTitle: String,
    val triggerSummary: String,
    val sampleStartMs: Long = 0L,
    val sampleDurationMs: Long = 10_000L
) {
    // 1. The 4-Win Pool (Randomly select 1 of 4 at 4 consecutive wins)
    THREE_FAW(
        id = "badge_three_faw",
        eventType = "4_win_streak",
        badgeName = "The \"Three, FAW!\" Badge",
        visualDescription = "Clean vector art of four classic black \"Beatle boots\" lined up side-by-side, angled slightly as if tapping the floor to count in a song.",
        phrase = "One, Two, Three, Faw! Four wins in a row, and this track is just getting started!",
        category = BadgeCategory.FOUR_WIN_POOL,
        audioSlotKey = "badge_three_faw",
        previewSongTitle = "I Saw Her Standing There",
        triggerSummary = "4-Win Streak (Rotating)"
    ),
    TICKET_TO_RIDE(
        id = "badge_ticket_to_ride",
        eventType = "4_win_streak",
        badgeName = "The Ticket to Ride Badge",
        visualDescription = "A vintage, rectangular railway ticket with a classic punch hole in the side and a retro typography layout.",
        phrase = "You've got a ticket to ride! The streak is officially leaving the station.",
        category = BadgeCategory.FOUR_WIN_POOL,
        audioSlotKey = "badge_ticket_to_ride",
        previewSongTitle = "Ticket to Ride",
        triggerSummary = "4-Win Streak (Rotating)"
    ),
    FAB_FOUR(
        id = "badge_fab_four",
        eventType = "4_win_streak",
        badgeName = "The Fab Four Badge",
        visualDescription = "The iconic Abbey Road crossing—four minimalist silhouettes walking in stride across a striped zebra crossing.",
        phrase = "Meet the Fab Four! Four straight victories and the crowd is going wild.",
        category = BadgeCategory.FOUR_WIN_POOL,
        audioSlotKey = "badge_fab_four",
        previewSongTitle = "Come Together",
        triggerSummary = "4-Win Streak (Rotating)",
        sampleStartMs = 0L,
        sampleDurationMs = 10_000L
    ),
    DONT_LET_ME_DOWN(
        id = "badge_dont_let_me_down",
        eventType = "4_win_streak",
        badgeName = "The Don't Let Me Down Badge",
        visualDescription = "A minimalist silhouette of a vintage microphone standing alone on the edge of a brick rooftop.",
        phrase = "Four wins! Don't let me down now!",
        category = BadgeCategory.FOUR_WIN_POOL,
        audioSlotKey = "badge_dont_let_me_down",
        previewSongTitle = "Don't Let Me Down",
        triggerSummary = "4-Win Streak (Rotating)"
    ),

    // 2. The 10-Win Pool (Randomly select 1 of 4 at 10 consecutive wins)
    GETTING_BETTER(
        id = "badge_getting_better",
        eventType = "10_win_streak",
        badgeName = "The Getting Better Badge",
        visualDescription = "Engraved antique brass medallion celebrating a Beatles History Test victory: I'm doing the best that I can!",
        phrase = "It's getting better all the time! 10 straight wins.",
        category = BadgeCategory.TEN_WIN_POOL,
        audioSlotKey = "badge_getting_better",
        previewSongTitle = "Getting Better",
        triggerSummary = "10-Win Streak (Rotating)"
    ),
    PAPERBACK_WRITER(
        id = "badge_paperback_writer",
        eventType = "10_win_streak",
        badgeName = "The Paperback Writer Badge",
        visualDescription = "Engraved antique brass medallion with a vintage typewriter and musical parchment scrolling past the rim.",
        phrase = "Dear Sir or Madam... this track is officially writing the history books with 10 straight wins!",
        category = BadgeCategory.TEN_WIN_POOL,
        audioSlotKey = "badge_paperback_writer",
        previewSongTitle = "Paperback Writer",
        triggerSummary = "10-Win Streak (Rotating)"
    ),
    WALRUS(
        id = "badge_walrus",
        eventType = "10_win_streak",
        badgeName = "The Walrus Badge",
        visualDescription = "Engraved antique brass medallion featuring a walrus in round spectacles wearing a Hello My Name Is Paul tag.",
        phrase = "Goo goo g'joob! 10 wins down, this track is the Walrus and nobody can stop it!",
        category = BadgeCategory.TEN_WIN_POOL,
        audioSlotKey = "badge_walrus",
        previewSongTitle = "I Am the Walrus",
        triggerSummary = "10-Win Streak (Rotating)"
    ),
    YES_IT_IS(
        id = "badge_yes_it_is",
        eventType = "10_win_streak",
        badgeName = "The Yes It Is Badge",
        visualDescription = "Engraved antique brass medallion with a golden sunburst thumbs-up reading Yes It Is, Yes It Is — Oh, Yes It Is, Yeah!",
        phrase = "Yes it is, yes it is — oh, yes it is, yeah! 10 straight wins and nobody can argue!",
        category = BadgeCategory.TEN_WIN_POOL,
        audioSlotKey = "badge_yes_it_is",
        previewSongTitle = "Yes It Is",
        triggerSummary = "10-Win Streak (Rotating)"
    ),

    // 3. The 15-Win Pool (Randomly select 1 of 2 at 15 consecutive wins)
    LONG_LONG_LONG(
        id = "badge_long_long_long",
        eventType = "15_win_streak",
        badgeName = "The Long, Long, Long Badge",
        visualDescription = "A minimalist vintage hourglass with the sand nearly run out, casting an exaggerated, elongated shadow across the floor.",
        phrase = "It's been a long, long, long time since anybody beat this track! 15 massive wins.",
        category = BadgeCategory.FIFTEEN_WIN_POOL,
        audioSlotKey = "badge_long_long_long",
        previewSongTitle = "Long, Long, Long",
        triggerSummary = "15-Win Streak (Rotating)"
    ),
    LONG_AND_WINDING_ROAD(
        id = "badge_long_and_winding_road",
        eventType = "15_win_streak",
        badgeName = "The Long and Winding Road Badge",
        visualDescription = "A minimalist, winding road stretching backward into a rolling horizon, framed by simple line-art hills.",
        phrase = "15 wins! This track has traveled a long and winding road to completely dominate the board.",
        category = BadgeCategory.FIFTEEN_WIN_POOL,
        audioSlotKey = "badge_long_and_winding_road",
        previewSongTitle = "The Long and Winding Road",
        triggerSummary = "15-Win Streak (Rotating)"
    ),

    // 4. The 20-Win Peak (Fixed - Does not rotate)
    HELTER_SKELTER(
        id = "badge_helter_skelter",
        eventType = "20_win_streak",
        badgeName = "The Helter Skelter Badge",
        visualDescription = "A tall, twisting, vintage carnival slide spiraling downward against a stark, simple background.",
        phrase = "20 Wins! You are officially at the top of the slide, Helter! Absolute board dominance.",
        category = BadgeCategory.TWENTY_WIN_PEAK,
        audioSlotKey = "badge_helter_skelter",
        previewSongTitle = "Helter Skelter",
        triggerSummary = "20-Win Peak (Fixed)",
        sampleStartMs = 262_000L, // 4:22 to 4:30 (8s)
        sampleDurationMs = 8_000L
    ),

    // 5. The Streak Breaker Pool (Randomly select 1 of 5 when beating a 4, 10, 15, or 20-win badge holder)
    MAXWELLS_SILVER_HAMMER(
        id = "badge_maxwells_silver_hammer",
        eventType = "streak_broken",
        badgeName = "The Maxwell’s Silver Hammer Badge",
        visualDescription = "A gleaming, stylized silver hammer caught in mid-swing, with a comic-book style impact burst behind it.",
        phrase = "You've been knocked out by Maxwell's Silver Hammer!",
        category = BadgeCategory.STREAK_BREAKER_POOL,
        audioSlotKey = "badge_maxwells_silver_hammer",
        previewSongTitle = "Maxwell's Silver Hammer",
        triggerSummary = "Streak Breaker (Rotating)"
    ),
    TAXMAN(
        id = "badge_taxman",
        eventType = "streak_broken",
        badgeName = "The Taxman Badge",
        visualDescription = "A vintage canvas bank bag with a pound sterling symbol (£), or a hand wearing a sharp 1960s suit cuff snatching a shiny gold coin.",
        phrase = "Let me tell you how it will be... the Taxman just claimed your winning streak!",
        category = BadgeCategory.STREAK_BREAKER_POOL,
        audioSlotKey = "badge_taxman",
        previewSongTitle = "Taxman",
        triggerSummary = "Streak Breaker (Rotating)"
    ),
    GET_BACK(
        id = "badge_get_back",
        eventType = "streak_broken",
        badgeName = "The Get Back Badge",
        visualDescription = "A bold, minimalist pop-art hand pointing firmly off-screen, or an unplugged guitar cable lying on a brick rooftop.",
        phrase = "Get back to where you once belonged! This streak is officially over.",
        category = BadgeCategory.STREAK_BREAKER_POOL,
        audioSlotKey = "badge_get_back",
        previewSongTitle = "Get Back",
        triggerSummary = "Streak Breaker (Rotating)",
        sampleStartMs = 131_000L, // 2:11 to 2:21 (10s)
        sampleDurationMs = 10_000L
    ),
    WARM_GUN(
        id = "badge_warm_gun",
        eventType = "streak_broken",
        badgeName = "The Warm Gun Badge",
        visualDescription = "A vintage 1960s pop-art toy ray gun, or a classic tin toy pistol with a comic-book \"BANG!\" flag popping out of the barrel.",
        phrase = "Bang bang, shoot shoot! Your winning streak just got shot down.",
        category = BadgeCategory.STREAK_BREAKER_POOL,
        audioSlotKey = "badge_warm_gun",
        previewSongTitle = "Happiness Is a Warm Gun",
        triggerSummary = "Streak Breaker (Rotating)",
        sampleStartMs = 121_000L, // 2:01 to 2:11 (10s)
        sampleDurationMs = 10_000L
    ),
    HELLO_GOODBYE(
        id = "badge_hello_goodbye",
        eventType = "streak_broken",
        badgeName = "The Hello, Goodbye Badge",
        visualDescription = "Engraved antique brass medallion of a British bobby blowing a whistle with hand raised: You say stop, but I says go, go, go!",
        phrase = "You say yes, the voters say no! It's time to say Hello to a new track, and Goodbye to that streak.",
        category = BadgeCategory.STREAK_BREAKER_POOL,
        audioSlotKey = "badge_hello_goodbye",
        previewSongTitle = "Hello, Goodbye",
        triggerSummary = "Streak Breaker (Rotating)"
    ),
    BESAME_MUCHO(
        id = "badge_besame_mucho",
        eventType = "streak_broken",
        badgeName = "The Bésame Mucho Badge",
        visualDescription = "Engraved antique brass medallion reading Cha-Cha Boom! with a 1960s figure blowing a kiss goodbye.",
        phrase = "Cha-cha boom! Kiss that winning streak goodbye!",
        category = BadgeCategory.STREAK_BREAKER_POOL,
        audioSlotKey = "badge_besame_mucho",
        previewSongTitle = "Bésame Mucho",
        triggerSummary = "Streak Breaker (Rotating)",
        sampleStartMs = 0L,
        sampleDurationMs = 10_000L
    ),

    // 6. The Nowhere Land Vault Pool (Randomly select 1 of 5 when a 20-win song is saved)
    HELP(
        id = "badge_help",
        eventType = "vault_save",
        badgeName = "The Help! Badge",
        visualDescription = "Engraved antique brass medallion shouting Won't You Help Me? Please Please.",
        phrase = "Won't you please, please help me! Track rescued to the Nowhere Land Vault.",
        category = BadgeCategory.NOWHERE_LAND_VAULT_POOL,
        audioSlotKey = "badge_help",
        previewSongTitle = "Help!",
        triggerSummary = "Nowhere Land Vault (Rotating)"
    ),
    HIDE_YOUR_LOVE_AWAY(
        id = "badge_hide_your_love_away",
        eventType = "vault_save",
        badgeName = "The Hide Your Love Away Badge",
        visualDescription = "Engraved antique brass medallion showing an iron safe guarding a locked heart and golden key.",
        phrase = "Hey! You've got to hide your love away. Safely locked in the Nowhere Land Vault.",
        category = BadgeCategory.NOWHERE_LAND_VAULT_POOL,
        audioSlotKey = "badge_hide_your_love_away",
        previewSongTitle = "You've Got to Hide Your Love Away",
        triggerSummary = "Nowhere Land Vault (Rotating)"
    ),
    GOT_TO_GET_YOU_INTO_MY_LIFE(
        id = "badge_got_to_get_you_into_my_life",
        eventType = "vault_save",
        badgeName = "The Got To Get You Into My Life Badge",
        visualDescription = "Engraved antique brass medallion of a cowboy swinging a lasso beyond the rim: Ooh, you were meant to be near me.",
        phrase = "Ooh, you were meant to be near me! Saved forever in the Nowhere Land Vault.",
        category = BadgeCategory.NOWHERE_LAND_VAULT_POOL,
        audioSlotKey = "badge_got_to_get_you_into_my_life",
        previewSongTitle = "Got to Get You Into My Life",
        triggerSummary = "Nowhere Land Vault (Rotating)"
    ),
    HOLD_ME_TIGHT(
        id = "badge_hold_me_tight",
        eventType = "vault_save",
        badgeName = "The Hold Me Tight Badge",
        visualDescription = "Engraved antique brass medallion of a vintage 1960s dance couple: Hold Me Tight, Let Me Go On Loving You.",
        phrase = "Hold me tight! You never let this track go. Safe inside the Nowhere Land Vault.",
        category = BadgeCategory.NOWHERE_LAND_VAULT_POOL,
        audioSlotKey = "badge_hold_me_tight",
        previewSongTitle = "Hold Me Tight",
        triggerSummary = "Nowhere Land Vault (Rotating)"
    ),
    HONEY_PIE(
        id = "badge_honey_pie",
        eventType = "vault_save",
        badgeName = "The Honey Pie Badge",
        visualDescription = "Engraved antique brass medallion featuring a warm golden berry pie and honeybees: Come Back To Me, Honey Pie, Ah, Ah, Ah.",
        phrase = "Come back to me, Honey Pie! Safely tucked away in the Nowhere Land Vault.",
        category = BadgeCategory.NOWHERE_LAND_VAULT_POOL,
        audioSlotKey = "badge_honey_pie",
        previewSongTitle = "Honey Pie",
        triggerSummary = "Nowhere Land Vault (Rotating)"
    );

    val sampleWindowLabel: String
        get() = formatAudioWindow(sampleStartMs, sampleDurationMs)

    companion object {
        const val BADGE_SAMPLE_DURATION_MS = 10_000L
        const val BADGE_SAMPLE_FADE_MS = 1_800L

        fun fromId(id: String): BadgeId? = entries.firstOrNull { it.id == id }
    }
}

fun formatAudioWindow(startMs: Long, durationMs: Long): String {
    val startSec = (startMs / 1000L).coerceAtLeast(0L)
    val endSec = ((startMs + durationMs) / 1000L).coerceAtLeast(startSec)
    val durSec = (durationMs / 1000L).coerceAtLeast(1L)
    val fmt: (Long) -> String = { s -> "${s / 60}:${(s % 60).toString().padStart(2, '0')}" }
    return "${fmt(startSec)}–${fmt(endSec)} (${durSec}s)"
}

enum class NowhereLandVaultVariant(
    val id: String,
    val promptTitle: String,
    val songTitle: String,
    val phrase: String,
    val pairedBadge: BadgeId
) {
    WONT_YOU_PLEASE_PLEASE_HELP_ME(
        id = "vault_help",
        promptTitle = "Won't You Please, Please Help Me",
        songTitle = "Help!",
        phrase = "Answer a Beatles trivia question correctly to open the Nowhere Land Vault and save this song to reconsider later.",
        pairedBadge = BadgeId.HELP
    ),
    HIDE_YOUR_LOVE_AWAY(
        id = "vault_hide_love",
        promptTitle = "Hey, You've Got to Hide Your Love Away",
        songTitle = "You've Got to Hide Your Love Away",
        phrase = "Too good to lose right now? Pass a Beatles trivia question to unlock the Vault and hide this favorite away for a later era.",
        pairedBadge = BadgeId.HIDE_YOUR_LOVE_AWAY
    ),
    YOU_WERE_MEANT_TO_BE_NEAR_ME(
        id = "vault_near_me",
        promptTitle = "You Were Meant to Be Near Me",
        songTitle = "Got to Get You Into My Life",
        phrase = "Want to keep this classic in contention? Answer one Beatles trivia question to unlock the Nowhere Land Vault.",
        pairedBadge = BadgeId.GOT_TO_GET_YOU_INTO_MY_LIFE
    ),
    HOLD_ME_TIGHT(
        id = "vault_hold_me_tight",
        promptTitle = "Hold Me Tight",
        songTitle = "Hold Me Tight",
        phrase = "Hold tight to this track! Nail a Beatles trivia question to open the Vault and bring it back in a future era.",
        pairedBadge = BadgeId.HOLD_ME_TIGHT
    ),
    HONEY_PIE(
        id = "vault_honey_pie",
        promptTitle = "Come Back to Me, Honey Pie",
        songTitle = "Honey Pie",
        phrase = "Sweet as Honey Pie! Answer a Beatles trivia question correctly to unlock the Vault and shelter this song for later.",
        pairedBadge = BadgeId.HONEY_PIE
    );

    val audioSlotKey: String get() = pairedBadge.audioSlotKey
}

data class AudioSlotSpec(
    val slotKey: String,
    val group: String,
    val label: String,
    val songTitle: String,
    val songHint: String,
    val allowQuarrymen: Boolean = false,
    val startMs: Long = 0L,
    val durationMs: Long = 10_000L,
    val preferredSearchQuery: String? = null
)

object AudioSlotCatalog {
    const val LANDING_INTRO_KEY = "intro_helter_skelter"
    // Hidden Era 6 (Nowhere Land) surprise anthem — intentionally NOT listed in allSlots so Era 6 stays a surprise!
    const val ERA_6_NOWHERE_LAND_KEY = "era_6_nowhere_land_nowhere_man"

    val allSlots: List<AudioSlotSpec> = buildList {
        // 1. Landing Intro (10 seconds + fade-out)
        add(
            AudioSlotSpec(
                slotKey = LANDING_INTRO_KEY,
                group = "Title Screen",
                label = "Title Screen Intro",
                songTitle = "Helter Skelter",
                songHint = "Helter Skelter · 0:00–0:10 (10s)",
                startMs = 0L,
                durationMs = 10_000L
            )
        )
        // 2. Five Era Gates (10s each, 20s for Abbey Road The End 1:30–1:50)
        com.example.model.BeatlesEra.entries.forEach { era ->
            add(
                AudioSlotSpec(
                    slotKey = era.audioSlotKey,
                    group = "Era Transition Gates",
                    label = "Era ${era.number} Gate · ${era.title}",
                    songTitle = era.gateSongTitle,
                    songHint = "${era.gateSongTitle} · ${formatAudioWindow(era.gateStartMs, era.gateDurationMs)}",
                    allowQuarrymen = era == com.example.model.BeatlesEra.ERA_1_EARLY_YEARS,
                    startMs = era.gateStartMs,
                    durationMs = era.gateDurationMs,
                    preferredSearchQuery = era.preferredSearchQuery
                )
            )
        }
        // 3. All 22 Badges (including the 5 Nowhere Land Vault badges) with exact cue windows
        BadgeId.entries.forEach { badge ->
            add(
                AudioSlotSpec(
                    slotKey = badge.audioSlotKey,
                    group = badge.category.sectionTitle,
                    label = badge.badgeName,
                    songTitle = badge.previewSongTitle,
                    songHint = "${badge.previewSongTitle} · ${badge.sampleWindowLabel} (${badge.triggerSummary})",
                    startMs = badge.sampleStartMs,
                    durationMs = badge.sampleDurationMs
                )
            )
        }
    }
}

data class BadgeEvent(
    val badge: BadgeId,
    val songTitle: String? = null,
    val defeatedSongTitle: String? = null,
    val defeatedSongId: String? = null,
    val streakCount: Int = 0
) {
    val eventType: String get() = badge.eventType
    val badgeName: String get() = badge.badgeName
    val visualDescription: String get() = badge.visualDescription
    val phrase: String get() = badge.phrase

    fun toJsonString(): String = JSONObject().apply {
        put("event_type", eventType)
        put("badge_name", badgeName)
        put("visual_description", visualDescription)
        put("phrase", phrase)
    }.toString(2)
}

object BadgeManager {
    private val fourWinPool = listOf(
        BadgeId.THREE_FAW,
        BadgeId.TICKET_TO_RIDE,
        BadgeId.FAB_FOUR,
        BadgeId.DONT_LET_ME_DOWN
    )

    private val tenWinPool = listOf(
        BadgeId.GETTING_BETTER,
        BadgeId.PAPERBACK_WRITER,
        BadgeId.WALRUS,
        BadgeId.YES_IT_IS
    )

    private val fifteenWinPool = listOf(
        BadgeId.LONG_LONG_LONG,
        BadgeId.LONG_AND_WINDING_ROAD
    )

    private val streakBreakerPool = listOf(
        BadgeId.MAXWELLS_SILVER_HAMMER,
        BadgeId.TAXMAN,
        BadgeId.GET_BACK,
        BadgeId.WARM_GUN,
        BadgeId.HELLO_GOODBYE,
        BadgeId.BESAME_MUCHO
    )

    private val vaultSavePool = listOf(
        BadgeId.HELP,
        BadgeId.HIDE_YOUR_LOVE_AWAY,
        BadgeId.GOT_TO_GET_YOU_INTO_MY_LIFE,
        BadgeId.HOLD_ME_TIGHT,
        BadgeId.HONEY_PIE
    )

    private var lastFourWinIndex = -1
    private var lastTenWinIndex = -1
    private var lastFifteenWinIndex = -1
    private var lastBreakerIndex = -1
    private var lastVaultVariantIndex = -1
    private var lastVaultBadgeIndex = -1

    fun evaluateStreakMilestone(
        newStreak: Int,
        championSongTitle: String,
        random: Random = Random.Default
    ): BadgeEvent? = when (newStreak) {
        4 -> {
            val badge = pickRotating(fourWinPool, lastFourWinIndex, random) { lastFourWinIndex = it }
            BadgeEvent(badge = badge, songTitle = championSongTitle, streakCount = 4)
        }
        10 -> {
            val badge = pickRotating(tenWinPool, lastTenWinIndex, random) { lastTenWinIndex = it }
            BadgeEvent(badge = badge, songTitle = championSongTitle, streakCount = 10)
        }
        15 -> {
            val badge = pickRotating(fifteenWinPool, lastFifteenWinIndex, random) { lastFifteenWinIndex = it }
            BadgeEvent(badge = badge, songTitle = championSongTitle, streakCount = 15)
        }
        20 -> BadgeEvent(badge = BadgeId.HELTER_SKELTER, songTitle = championSongTitle, streakCount = 20)
        else -> null
    }

    fun evaluateStreakBreaker(
        previousStreak: Int,
        previousChampionBadgeTier: Int,
        defeatedChampionTitle: String,
        newWinnerTitle: String,
        defeatedChampionId: String? = null,
        random: Random = Random.Default
    ): BadgeEvent? {
        if (previousChampionBadgeTier < 4 && previousStreak < 4) return null
        val badge = pickRotating(streakBreakerPool, lastBreakerIndex, random) { lastBreakerIndex = it }
        return BadgeEvent(
            badge = badge,
            songTitle = newWinnerTitle,
            defeatedSongTitle = defeatedChampionTitle,
            defeatedSongId = defeatedChampionId,
            streakCount = previousStreak
        )
    }

    fun pickNowhereLandVaultVariant(random: Random = Random.Default): NowhereLandVaultVariant {
        val all = NowhereLandVaultVariant.entries
        return pickRotating(all, lastVaultVariantIndex, random) { lastVaultVariantIndex = it }
    }

    fun evaluateVaultSaveBadge(
        savedSongTitle: String,
        streakCount: Int,
        preferredBadge: BadgeId? = null,
        random: Random = Random.Default
    ): BadgeEvent {
        val badge = if (preferredBadge != null && preferredBadge.category == BadgeCategory.NOWHERE_LAND_VAULT_POOL) {
            preferredBadge
        } else {
            pickRotating(vaultSavePool, lastVaultBadgeIndex, random) { lastVaultBadgeIndex = it }
        }
        return BadgeEvent(
            badge = badge,
            songTitle = savedSongTitle,
            streakCount = streakCount
        )
    }

    private fun <T> pickRotating(
        pool: List<T>,
        lastIndex: Int,
        random: Random,
        updateLast: (Int) -> Unit
    ): T {
        if (pool.size <= 1) return pool.first()
        var idx = random.nextInt(pool.size)
        if (idx == lastIndex) {
            idx = (idx + 1 + random.nextInt(pool.size - 1)) % pool.size
        }
        updateLast(idx)
        return pool[idx]
    }
}
