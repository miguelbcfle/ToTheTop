package com.example.domain

data class BeatlesTriviaQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val eraLabel: String,
    val funFact: String
)

object BeatlesTriviaBank {
    const val ALL_USED_MESSAGE =
        "All questions have been used, you are Free (as a bird) to save the song."

    val questions: List<BeatlesTriviaQuestion> = listOf(
        BeatlesTriviaQuestion(
            id = "trivia_01",
            question = "Which song was recorded by The Quarrymen in 1958 and written by Paul McCartney and George Harrison?",
            options = listOf("In Spite of All the Danger", "Cry for a Shadow", "Love Me Do", "Hello Little Girl"),
            correctIndex = 0,
            eraLabel = "Early Years",
            funFact = "It is the only Beatles-era track credited to McCartney–Harrison."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_02",
            question = "What was the very first song The Beatles performed live on The Ed Sullivan Show on February 9, 1964?",
            options = listOf("I Want to Hold Your Hand", "She Loves You", "All My Loving", "Twist and Shout"),
            correctIndex = 2,
            eraLabel = "Beatlemania",
            funFact = "They opened with 'All My Loving' in front of roughly 73 million American viewers."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_03",
            question = "Which Beatles song was the very first pop record to prominently feature backwards-recorded vocals?",
            options = listOf("Tomorrow Never Knows", "Rain", "Strawberry Fields Forever", "I'm Only Sleeping"),
            correctIndex = 1,
            eraLabel = "Psychedelic",
            funFact = "John Lennon accidentally threaded the tape backwards at home and loved the hypnotic sound."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_04",
            question = "Who plays the uncredited lead guitar solo on George Harrison's 'While My Guitar Gently Weeps'?",
            options = listOf("Jimmy Page", "Jeff Beck", "Eric Clapton", "Jimi Hendrix"),
            correctIndex = 2,
            eraLabel = "The White Album",
            funFact = "Harrison invited his close friend Eric Clapton to Abbey Road to break studio tension."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_05",
            question = "On 'Abbey Road', which Beatles song features Ringo Starr's only recorded drum solo with the band?",
            options = listOf("Come Together", "The End", "Golden Slumbers", "I Want You (She's So Heavy)"),
            correctIndex = 1,
            eraLabel = "Abbey Road",
            funFact = "Ringo hated drum solos, so Paul and George Martin convinced him to play a brief, punchy 16-bar break."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_06",
            question = "Which Beatles album was originally going to be titled 'A Doll's House'?",
            options = listOf("Revolver", "Rubber Soul", "The Beatles (White Album)", "Let It Be"),
            correctIndex = 2,
            eraLabel = "The White Album",
            funFact = "They dropped the title after the band Family released 'Music in a Doll's House' earlier in 1968."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_07",
            question = "What was Paul McCartney's working title for 'Yesterday' while he was still writing the lyrics?",
            options = listOf("Scrambled Eggs", "Bacon and Toast", "Sunday Morning", "Liverpool Blues"),
            correctIndex = 0,
            eraLabel = "Beatlemania",
            funFact = "The placeholder lyrics began: 'Scrambled eggs, oh my baby how I love your legs.'"
        ),
        BeatlesTriviaQuestion(
            id = "trivia_08",
            question = "Which song ends with a sustained E-major piano chord played simultaneously on three pianos?",
            options = listOf("Hey Jude", "A Day in the Life", "Let It Be", "Across the Universe"),
            correctIndex = 1,
            eraLabel = "Psychedelic",
            funFact = "The chord rings out for over 40 seconds as engineers cranked up the studio faders."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_09",
            question = "In what German city did The Beatles hone their marathon live stage act between 1960 and 1962?",
            options = listOf("Berlin", "Munich", "Hamburg", "Cologne"),
            correctIndex = 2,
            eraLabel = "Early Years",
            funFact = "They played up to eight hours a night at clubs like the Indra, Kaiserkeller, and Star-Club."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_10",
            question = "Which instrument did George Harrison introduce to mainstream Western rock on 'Norwegian Wood'?",
            options = listOf("Harpsichord", "Sitar", "Mellotron", "Mandolin"),
            correctIndex = 1,
            eraLabel = "Beatlemania",
            funFact = "George first picked up a sitar on the set of the film 'Help!' earlier in 1965."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_11",
            question = "Which Beatles track holds the distinction of being the shortest song in their official catalog at 23 seconds?",
            options = listOf("Wild Honey Pie", "Maggie Mae", "Her Majesty", "Dig It"),
            correctIndex = 2,
            eraLabel = "Abbey Road",
            funFact = "Originally cut from the Abbey Road medley, tape operator John Kurlander spliced it onto the end of the reel."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_12",
            question = "What famously inspired Paul McCartney to write the hard-rocking 'Helter Skelter'?",
            options = listOf("A rollercoaster in Blackpool", "Reading Pete Townshend describe a Who track as the loudest and dirtiest ever", "A jam session with Jimi Hendrix", "A broken Vox amplifier"),
            correctIndex = 1,
            eraLabel = "The White Album",
            funFact = "Paul hadn't even heard The Who's 'I Can See for Miles' yet—he just wanted to out-roar it!"
        ),
        BeatlesTriviaQuestion(
            id = "trivia_13",
            question = "Which keyboardist played the iconic electric piano solo on 'Get Back' and 'Don't Let Me Down'?",
            options = listOf("Nicky Hopkins", "Billy Preston", "George Martin", "Leon Russell"),
            correctIndex = 1,
            eraLabel = "Abbey Road",
            funFact = "Billy Preston became the only non-Beatle credited on a Beatles single label ('The Beatles with Billy Preston')."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_14",
            question = "Which Beatle sings lead vocals on 'With a Little Help from My Friends'?",
            options = listOf("John Lennon", "Paul McCartney", "George Harrison", "Ringo Starr"),
            correctIndex = 3,
            eraLabel = "Psychedelic",
            funFact = "Lennon and McCartney tailored the melody specifically to Ringo's vocal range as 'Billy Shears'."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_15",
            question = "What Beatles song was inspired by a 19th-century Victorian circus poster John Lennon bought in an antique shop?",
            options = listOf("Being for the Benefit of Mr. Kite!", "Lovely Rita", "Penny Lane", "Fixing a Hole"),
            correctIndex = 0,
            eraLabel = "Psychedelic",
            funFact = "Nearly every lyric—including Pablo Fanque and Henry the Horse—came straight off the 1843 poster."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_16",
            question = "How long did it take The Beatles to record nearly their entire debut album 'Please Please Me'?",
            options = listOf("About 13 hours in one day", "Two weeks", "One month", "Three days"),
            correctIndex = 0,
            eraLabel = "Early Years",
            funFact = "John Lennon had a bad cold and saved his shredding vocal on 'Twist and Shout' for the very last take."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_17",
            question = "Which album cover was famously photographed on August 8, 1969, in about ten minutes while police held traffic?",
            options = listOf("Let It Be", "Abbey Road", "Help!", "Rubber Soul"),
            correctIndex = 1,
            eraLabel = "Abbey Road",
            funFact = "Photographer Iain Macmillan stood on a stepladder and took only six shots—frame #5 was chosen."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_18",
            question = "Which song did George Harrison write about the UK's 95% super-tax rate in 1966?",
            options = listOf("Money (That's What I Want)", "Taxman", "Piggies", "You Never Give Me Your Money"),
            correctIndex = 1,
            eraLabel = "Psychedelic",
            funFact = "'Should five percent appear too small, be thankful I don't take it all.'"
        ),
        BeatlesTriviaQuestion(
            id = "trivia_19",
            question = "What Beatles rooftop concert took place on January 30, 1969, atop Apple Corps headquarters?",
            options = listOf("3 Savile Row, London", "3 Abbey Road, London", "10 Mathew Street, Liverpool", "251 Menlove Avenue"),
            correctIndex = 0,
            eraLabel = "Abbey Road",
            funFact = "The unannounced 42-minute set was their final public performance together."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_20",
            question = "Which song on 'Revolver' uses a string octet—and features none of the Beatles playing instruments?",
            options = listOf("For No One", "Eleanor Rigby", "Here, There and Everywhere", "Good Day Sunshine"),
            correctIndex = 1,
            eraLabel = "Psychedelic",
            funFact = "George Martin scored the biting double string quartet inspired by Bernard Herrmann's 'Psycho'."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_21",
            question = "Which Beatles song was written by Paul McCartney for John Lennon's young son Julian?",
            options = listOf("Good Night", "Hey Jude", "Golden Slumbers", "Dear Prudence"),
            correctIndex = 1,
            eraLabel = "The White Album",
            funFact = "It began as 'Hey Jules' during Paul's drive to visit Cynthia and Julian in Weybridge."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_22",
            question = "What sound effect opens 'Blackbird' and returns during the instrumental break?",
            options = listOf("An actual recording of a male blackbird singing", "A toy flute", "A Mellotron tape loop", "Paul whistling"),
            correctIndex = 0,
            eraLabel = "The White Album",
            funFact = "The birdsong came from an EMI sound effects tape recorded in 1965, paired with Paul's foot tapping."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_23",
            question = "Which song did the surviving Beatles complete in 1995 from a 1977 John Lennon cassette demo for 'Anthology 1'?",
            options = listOf("Real Love", "Free as a Bird", "Now and Then", "Grow Old with Me"),
            correctIndex = 1,
            eraLabel = "Anthology",
            funFact = "Jeff Lynne co-produced the session with Paul, George, and Ringo—and Paul & George added the bridge."
        ),
        BeatlesTriviaQuestion(
            id = "trivia_24",
            question = "Which Beatles single was the very first song ever broadcast live worldwide via satellite in 1967?",
            options = listOf("Hello, Goodbye", "All You Need Is Love", "Penny Lane", "Strawberry Fields Forever"),
            correctIndex = 1,
            eraLabel = "Psychedelic",
            funFact = "Over 400 million people across 25 countries watched the 'Our World' broadcast live from Abbey Road."
        )
    )

    fun pickNextUnusedQuestion(usedIds: Set<String>): BeatlesTriviaQuestion? {
        val unused = questions.filterNot { it.id in usedIds }
        return unused.randomOrNull()
    }
}
