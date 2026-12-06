package com.example.data

import com.example.model.CatalogFilters
import com.example.model.CatalogGroup
import com.example.model.CatalogSong

object BeatlesCatalogData {

    private fun canonical(title: String): String = title
        .lowercase()
        .replace(Regex("\\s*\\(.*?\\)"), "")
        .replace(Regex("[^a-z0-9]"), "")

    private fun makeSlug(prefix: String, index: Int, title: String): String {
        val clean = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(36)
        return "${prefix}_${index.toString().padStart(2, '0')}_$clean"
    }

    private fun albumTracks(
        prefix: String,
        album: String,
        year: Int,
        eraHint: Int,
        group: CatalogGroup,
        accentColor: Long,
        tracks: List<Pair<String, Boolean>>
    ): List<CatalogSong> = tracks.mapIndexed { idx, (title, isAlt) ->
        CatalogSong(
            id = makeSlug(prefix, idx + 1, title),
            title = title,
            canonicalTitle = canonical(title),
            album = album,
            year = year,
            catalogGroup = group,
            alternateTake = isAlt,
            eraHint = eraHint,
            albumAccentColor = accentColor
        )
    }

    private fun studioAlbum(
        prefix: String,
        album: String,
        year: Int,
        eraHint: Int,
        accentColor: Long,
        titles: List<String>
    ): List<CatalogSong> = albumTracks(
        prefix = prefix,
        album = album,
        year = year,
        eraHint = eraHint,
        group = CatalogGroup.OFFICIAL_STUDIO,
        accentColor = accentColor,
        tracks = titles.map { it to false }
    )

    val allSongs: List<CatalogSong> by lazy {
        buildList {
            // === OFFICIAL UK STUDIO CATALOG (Please Please Me -> Let It Be + Past Masters) ===
            addAll(
                studioAlbum(
                    "ppm", "Please Please Me", 1963, 1, 0xFF3E4A3D,
                    listOf(
                        "I Saw Her Standing There", "Misery", "Anna (Go to Him)", "Chains",
                        "Boys", "Ask Me Why", "Please Please Me", "Love Me Do",
                        "P.S. I Love You", "Baby It's You", "Do You Want to Know a Secret",
                        "A Taste of Honey", "There's a Place", "Twist and Shout"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "wtb", "With the Beatles", 1963, 1, 0xFF262626,
                    listOf(
                        "It Won't Be Long", "All I've Got to Do", "All My Loving", "Don't Bother Me",
                        "Little Child", "Till There Was You", "Please Mister Postman", "Roll Over Beethoven",
                        "Hold Me Tight", "You Really Got a Hold on Me", "I Wanna Be Your Man",
                        "Devil in Her Heart", "Not a Second Time", "Money (That's What I Want)"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "ahdn", "A Hard Day's Night", 1964, 2, 0xFF23395B,
                    listOf(
                        "A Hard Day's Night", "I Should Have Known Better", "If I Fell",
                        "I'm Happy Just to Dance with You", "And I Love Her", "Tell Me Why",
                        "Can't Buy Me Love", "Any Time at All", "I'll Cry Instead",
                        "Things We Said Today", "When I Get Home", "You Can't Do That", "I'll Be Back"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "bfs", "Beatles for Sale", 1964, 2, 0xFF7B4B2A,
                    listOf(
                        "No Reply", "I'm a Loser", "Baby's in Black", "Rock and Roll Music",
                        "I'll Follow the Sun", "Mr. Moonlight", "Kansas City / Hey-Hey-Hey-Hey!",
                        "Eight Days a Week", "Words of Love", "Honey Don't", "Every Little Thing",
                        "I Don't Want to Spoil the Party", "What You're Doing", "Everybody's Trying to Be My Baby"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "hlp", "Help!", 1965, 2, 0xFF1D4E89,
                    listOf(
                        "Help!", "The Night Before", "You've Got to Hide Your Love Away",
                        "I Need You", "Another Girl", "You're Going to Lose That Girl",
                        "Ticket to Ride", "Act Naturally", "It's Only Love",
                        "You Like Me Too Much", "Tell Me What You See", "I've Just Seen a Face",
                        "Yesterday", "Dizzy Miss Lizzy"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "rs", "Rubber Soul", 1965, 2, 0xFF5D4628,
                    listOf(
                        "Drive My Car", "Norwegian Wood (This Bird Has Flown)", "You Won't See Me",
                        "Nowhere Man", "Think for Yourself", "The Word", "Michelle",
                        "What Goes On", "Girl", "I'm Looking Through You", "In My Life",
                        "Wait", "If I Needed Someone", "Run for Your Life"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "rev", "Revolver", 1966, 3, 0xFF2D2B38,
                    listOf(
                        "Taxman", "Eleanor Rigby", "I'm Only Sleeping", "Love You To",
                        "Here, There and Everywhere", "Yellow Submarine", "She Said She Said",
                        "Good Day Sunshine", "And Your Bird Can Sing", "For No One",
                        "Doctor Robert", "I Want to Tell You", "Got to Get You Into My Life",
                        "Tomorrow Never Knows"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "sgt", "Sgt. Pepper's Lonely Hearts Club Band", 1967, 3, 0xFFC83E7D,
                    listOf(
                        "Sgt. Pepper's Lonely Hearts Club Band", "With a Little Help from My Friends",
                        "Lucy in the Sky with Diamonds", "Getting Better", "Fixing a Hole",
                        "She's Leaving Home", "Being for the Benefit of Mr. Kite!",
                        "Within You Without You", "When I'm Sixty-Four", "Lovely Rita",
                        "Good Morning Good Morning", "Sgt. Pepper's Lonely Hearts Club Band (Reprise)",
                        "A Day in the Life"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "mmt", "Magical Mystery Tour", 1967, 3, 0xFFE07A22,
                    listOf(
                        "Magical Mystery Tour", "The Fool on the Hill", "Flying", "Blue Jay Way",
                        "Your Mother Should Know", "I Am the Walrus", "Hello, Goodbye",
                        "Strawberry Fields Forever", "Penny Lane", "Baby, You're a Rich Man",
                        "All You Need Is Love"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "wht", "The Beatles (White Album)", 1968, 4, 0xFFD9D9D9,
                    listOf(
                        "Back in the U.S.S.R.", "Dear Prudence", "Glass Onion", "Ob-La-Di, Ob-La-Da",
                        "Wild Honey Pie", "The Continuing Story of Bungalow Bill", "While My Guitar Gently Weeps",
                        "Happiness Is a Warm Gun", "Martha My Dear", "I'm So Tired", "Blackbird",
                        "Piggies", "Rocky Raccoon", "Don't Pass Me By", "Why Don't We Do It in the Road?",
                        "I Will", "Julia", "Birthday", "Yer Blues", "Mother Nature's Son",
                        "Everybody's Got Something to Hide Except Me and My Monkey", "Sexy Sadie",
                        "Helter Skelter", "Long, Long, Long", "Revolution 1", "Honey Pie",
                        "Savoy Truffle", "Cry Baby Cry", "Revolution 9", "Good Night"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "ys", "Yellow Submarine", 1969, 3, 0xFFD4A017,
                    listOf(
                        "Only a Northern Song", "All Together Now",
                        "Hey Bulldog", "It's All Too Much"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "ar", "Abbey Road", 1969, 5, 0xFF4B6B50,
                    listOf(
                        "Come Together", "Something", "Maxwell's Silver Hammer", "Oh! Darling",
                        "Octopus's Garden", "I Want You (She's So Heavy)", "Here Comes the Sun",
                        "Because", "You Never Give Me Your Money", "Sun King", "Mean Mr. Mustard",
                        "Polythene Pam", "She Came In Through the Bathroom Window", "Golden Slumbers",
                        "Carry That Weight", "The End", "Her Majesty"
                    )
                )
            )
            addAll(
                studioAlbum(
                    "lib", "Let It Be", 1970, 5, 0xFF333A45,
                    listOf(
                        "Two of Us", "Dig a Pony", "Across the Universe", "I Me Mine",
                        "Dig It", "Let It Be", "Maggie Mae", "I've Got a Feeling",
                        "One After 909", "The Long and Winding Road", "For You Blue", "Get Back"
                    )
                )
            )
            // Official non-album singles & EPs (Past Masters)
            addAll(
                studioAlbum(
                    "pm", "Past Masters", 1968, 3, 0xFF2E2E30,
                    listOf(
                        "From Me to You", "Thank You Girl", "She Loves You", "I'll Get You",
                        "I Want to Hold Your Hand", "This Boy", "Komm, gib mir deine Hand",
                        "Sie liebt dich", "Long Tall Sally", "I Call Your Name", "Slow Down",
                        "Matchbox", "I Feel Fine", "She's a Woman", "Bad Boy", "Yes It Is",
                        "I'm Down", "Day Tripper", "We Can Work It Out", "Paperback Writer",
                        "Rain", "Lady Madonna", "The Inner Light", "Hey Jude", "Revolution",
                        "Don't Let Me Down", "The Ballad of John and Yoko", "Old Brown Shoe",
                        "You Know My Name (Look Up the Number)"
                    )
                )
            )

            // === LIVE AT THE BBC (1994, Vol. 1 — Full Musical Tracklist) ===
            addAll(
                albumTracks(
                    "bbc", "Live at the BBC", 1994, 1, CatalogGroup.LIVE_BBC, 0xFF6B4F3B,
                    listOf(
                        // BBC-exclusive covers & songs not on UK studio albums
                        "Soldier of Love" to false,
                        "Clarabella" to false,
                        "Keep Your Hands Off My Baby" to false,
                        "Young Blood" to false,
                        "A Shot of Rhythm and Blues" to false,
                        "Some Other Guy" to false,
                        "Crying, Waiting, Hoping" to false,
                        "To Know Her Is to Love Her" to false,
                        "I'll Be on My Way" to false,
                        "Memphis, Tennessee" to false,
                        "That's All Right (Mama)" to false,
                        "Carol" to false,
                        "Too Much Monkey Business" to false,
                        "I Got a Woman" to false,
                        "Nothin' Shakin'" to false,
                        "Lonesome Tears in My Eyes" to false,
                        "So How Come (No One Loves Me)" to false,
                        "Sweet Little Sixteen" to false,
                        "Johnny B. Goode" to false,
                        "Ooh! My Soul" to false,
                        "Don't Ever Change" to false,
                        "I Forgot to Remember to Forget" to false,
                        "The Hippy Hippy Shake" to false,
                        "Glad All Over" to false,
                        "I Just Don't Understand" to false,
                        "A Taste of Honey (Live at the BBC)" to true,
                        "Sure to Fall (In Love with You)" to false,
                        "The Honeymoon Song" to false,
                        "I'm Gonna Sit Right Down and Cry (Over You)" to false,
                        "I Got to Find My Baby" to false,
                        "Lucille" to false,
                        // BBC live versions of official Beatles catalog tracks
                        "From Me to You (Live at the BBC)" to true,
                        "Thank You Girl (Live at the BBC)" to true,
                        "Baby It's You (Live at the BBC)" to true,
                        "Do You Want to Know a Secret (Live at the BBC)" to true,
                        "Roll Over Beethoven (Live at the BBC)" to true,
                        "I Wanna Be Your Man (Live at the BBC)" to true,
                        "Till There Was You (Live at the BBC)" to true,
                        "Please Mister Postman (Live at the BBC)" to true,
                        "Love Me Do (Live at the BBC)" to true,
                        "Long Tall Sally (Live at the BBC)" to true,
                        "Chains (Live at the BBC)" to true,
                        "Matchbox (Live at the BBC)" to true,
                        "All My Loving (Live at the BBC)" to true,
                        "Slow Down (Live at the BBC)" to true,
                        "A Hard Day's Night (Live at the BBC)" to true,
                        "Things We Said Today (Live at the BBC)" to true,
                        "You Really Got a Hold on Me (Live at the BBC)" to true,
                        "I Feel Fine (Live at the BBC)" to true,
                        "She's a Woman (Live at the BBC)" to true,
                        "Everybody's Trying to Be My Baby (Live at the BBC)" to true,
                        "Rock and Roll Music (Live at the BBC)" to true,
                        "Ticket to Ride (Live at the BBC)" to true,
                        "Dizzy Miss Lizzy (Live at the BBC)" to true,
                        "Kansas City / Hey-Hey-Hey-Hey! (Live at the BBC)" to true,
                        "Honey Don't (Live at the BBC)" to true
                    )
                )
            )

            // === ON AIR – LIVE AT THE BBC VOLUME 2 (2013 — Full Musical Tracklist) ===
            addAll(
                albumTracks(
                    "bbc2", "On Air – Live at the BBC Volume 2", 2013, 1, CatalogGroup.LIVE_BBC, 0xFF7D593D,
                    listOf(
                        // BBC Vol. 2 exclusive covers not on Vol. 1 or UK studio albums
                        "I'm Talking About You" to false,
                        "Lend Me Your Comb" to false,
                        "Beautiful Dreamer" to false,
                        // BBC Vol. 2 performances of songs not already on Vol. 1
                        "Words of Love (On Air – Live at the BBC Vol. 2)" to true,
                        "Anna (Go to Him) (On Air – Live at the BBC Vol. 2)" to true,
                        "Please Please Me (On Air – Live at the BBC Vol. 2)" to true,
                        "Misery (On Air – Live at the BBC Vol. 2)" to true,
                        "Boys (On Air – Live at the BBC Vol. 2)" to true,
                        "Ask Me Why (On Air – Live at the BBC Vol. 2)" to true,
                        "There's a Place (On Air – Live at the BBC Vol. 2)" to true,
                        "P.S. I Love You (On Air – Live at the BBC Vol. 2)" to true,
                        "Devil in Her Heart (On Air – Live at the BBC Vol. 2)" to true,
                        "Twist and Shout (On Air – Live at the BBC Vol. 2)" to true,
                        "I Saw Her Standing There (On Air – Live at the BBC Vol. 2)" to true,
                        "I'll Get You (On Air – Live at the BBC Vol. 2)" to true,
                        "She Loves You (On Air – Live at the BBC Vol. 2)" to true,
                        "Money (That's What I Want) (On Air – Live at the BBC Vol. 2)" to true,
                        "I Want to Hold Your Hand (On Air – Live at the BBC Vol. 2)" to true,
                        "This Boy (On Air – Live at the BBC Vol. 2)" to true,
                        "If I Fell (On Air – Live at the BBC Vol. 2)" to true,
                        "And I Love Her (On Air – Live at the BBC Vol. 2)" to true,
                        "You Can't Do That (On Air – Live at the BBC Vol. 2)" to true,
                        "I'll Follow the Sun (On Air – Live at the BBC Vol. 2)" to true,
                        // Additional alternate BBC Vol. 2 performances of tracks also on Vol. 1
                        "Do You Want to Know a Secret (On Air – Live at the BBC Vol. 2)" to true,
                        "Lucille (On Air – Live at the BBC Vol. 2)" to true,
                        "Chains (On Air – Live at the BBC Vol. 2)" to true,
                        "Till There Was You (On Air – Live at the BBC Vol. 2)" to true,
                        "The Hippy Hippy Shake (On Air – Live at the BBC Vol. 2)" to true,
                        "Roll Over Beethoven (On Air – Live at the BBC Vol. 2)" to true,
                        "Please Mister Postman (On Air – Live at the BBC Vol. 2)" to true,
                        "Sure to Fall (In Love with You) (On Air – Live at the BBC Vol. 2)" to true,
                        "Glad All Over (On Air – Live at the BBC Vol. 2)" to true,
                        "Memphis, Tennessee (On Air – Live at the BBC Vol. 2)" to true,
                        "From Me to You (On Air – Live at the BBC Vol. 2)" to true,
                        "I Got a Woman (On Air – Live at the BBC Vol. 2)" to true,
                        "Long Tall Sally (On Air – Live at the BBC Vol. 2)" to true,
                        "Honey Don't (On Air – Live at the BBC Vol. 2)" to true,
                        "Kansas City / Hey-Hey-Hey-Hey! (On Air – Live at the BBC Vol. 2)" to true,
                        "I Feel Fine (On Air – Live at the BBC Vol. 2)" to true
                    )
                )
            )

            // === ANTHOLOGY 1, 2 & 3 ===
            addAll(
                albumTracks(
                    "ant", "Anthology 1–3", 1995, 2, CatalogGroup.ANTHOLOGY, 0xFF8C5332,
                    listOf(
                        "Free as a Bird" to false,
                        "Real Love" to false,
                        "In Spite of All the Danger" to false,
                        "That'll Be the Day" to false,
                        "Cayenne" to false,
                        "Cry for a Shadow" to false,
                        "My Bonnie" to false,
                        "Hello Little Girl" to false,
                        "Like Dreamers Do" to false,
                        "Three Cool Cats" to false,
                        "Besame Mucho" to false,
                        "How Do You Do It" to false,
                        "Leave My Kitten Alone" to false,
                        "If You've Got Trouble" to false,
                        "That Means a Lot" to false,
                        "12-Bar Original" to false,
                        "What's the New Mary Jane" to false,
                        "Not Guilty" to false,
                        "Junk" to false,
                        "Step Inside Love / Los Paranoias" to false,
                        "Teddy Boy" to false,
                        "Come and Get It" to false,
                        "All Things Must Pass (Anthology Demo)" to false,
                        // Famous Anthology alternate takes (controlled by duplicate toggle)
                        "Strawberry Fields Forever (Take 1)" to true,
                        "While My Guitar Gently Weeps (Acoustic Demo)" to true,
                        "Yesterday (Take 1)" to true,
                        "A Day in the Life (Take 1)" to true,
                        "Helter Skelter (Take 2)" to true,
                        "Something (Demo)" to true,
                        "Norwegian Wood (Take 1)" to true,
                        "I'm Looking Through You (Take 1)" to true,
                        "And Your Bird Can Sing (Take 2)" to true,
                        "Across the Universe (Take 2)" to true,
                        "Let It Be (Take 1)" to true,
                        "Eleanor Rigby (Strings Only)" to true
                    )
                )
            )

            // === LOVE (2006) ===
            addAll(
                albumTracks(
                    "lov", "Love", 2006, 3, CatalogGroup.LOVE, 0xFFB8336A,
                    listOf(
                        "Drive My Car / The Word / What You're Doing" to false,
                        "Gnik Nus" to false,
                        "Something / Blue Jay Way" to false,
                        "Being for the Benefit of Mr. Kite! / I Want You / Helter Skelter" to false,
                        "Blackbird / Yesterday" to false,
                        "Within You Without You / Tomorrow Never Knows" to false,
                        "Here Comes the Sun / The Inner Light" to false,
                        "Come Together / Dear Prudence / Cry Baby Cry" to false,
                        "Eleanor Rigby / Julia (Transition)" to false,
                        // Single-song Love remixes (controlled by duplicate toggle)
                        "Because (Love Version)" to true,
                        "Get Back (Love Version)" to true,
                        "Glass Onion (Love Version)" to true,
                        "I Am the Walrus (Love Version)" to true,
                        "I Want to Hold Your Hand (Love Version)" to true,
                        "Help! (Love Version)" to true,
                        "Strawberry Fields Forever (Love Version)" to true,
                        "Lucy in the Sky with Diamonds (Love Version)" to true,
                        "Octopus's Garden (Love Version)" to true,
                        "Lady Madonna (Love Version)" to true,
                        "Revolution (Love Version)" to true,
                        "Back in the U.S.S.R. (Love Version)" to true,
                        "While My Guitar Gently Weeps (Love Acoustic)" to true,
                        "A Day in the Life (Love Version)" to true,
                        "Hey Jude (Love Version)" to true,
                        "All You Need Is Love (Love Version)" to true
                    )
                )
            )
        }
    }

    private val byIdMap: Map<String, CatalogSong> by lazy { allSongs.associateBy { it.id } }

    fun findById(id: String): CatalogSong? = byIdMap[id]

    fun filterSongs(filters: CatalogFilters): List<CatalogSong> {
        val selected = allSongs.filter { song ->
            when (song.catalogGroup) {
                CatalogGroup.OFFICIAL_STUDIO -> filters.includeOfficial
                CatalogGroup.LIVE_BBC -> filters.includeBbc
                CatalogGroup.ANTHOLOGY -> filters.includeAnthology
                CatalogGroup.LOVE -> filters.includeLove
            }
        }
        if (filters.includeDuplicates) {
            return selected
        }
        val seenCanonical = HashSet<String>()
        return selected.filter { song ->
            if (song.alternateTake && song.canonicalTitle in seenCanonical) {
                false
            } else {
                seenCanonical.add(song.canonicalTitle)
            }
        }
    }
}
