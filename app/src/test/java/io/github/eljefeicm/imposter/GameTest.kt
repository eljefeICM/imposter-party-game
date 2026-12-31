package io.github.eljefeicm.imposter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import kotlin.random.Random

class GameTest {
    private val names = listOf("Ann", "Ben", "Cat", "Dan", "Eve", "Fay")
    private val secret = Secret("Pizza", "Delivery")

    private fun voting(imposters: Set<Int>, players: Int = 6) =
        Game(names.take(players), imposters, "Pizza", "Delivery", starter = 0, phase = Phase.VOTE)

    @Test fun dealGivesTheChosenNumberOfImposters() {
        for (players in 3..6) for (count in 1..maxImposters(players)) repeat(50) {
            val game = Game.deal(names.take(players), count, secret, Random(it))
            assertEquals(count, game.imposters.size)
            assertTrue(game.imposters.all { i -> i in 0 until players })
        }
    }

    @Test fun everyoneCanBeImposterAndEveryoneCanStart() {
        val games = (0 until 500).map { Game.deal(names, 1, secret, Random(it)) }
        assertEquals(names.indices.toSet(), games.flatMap { it.imposters }.toSet())
        assertEquals(names.indices.toSet(), games.map { it.starter }.toSet())
    }

    @Test fun imposterLimits() {
        assertEquals(listOf(1, 2, 2, 3, 3, 4), (3..8).map(::maxImposters))
    }

    @Test fun phoneIsPassedInOrderThenTalkingStarts() {
        var game = Game.deal(names, 2, secret, Random(1))
        for (i in names.indices) {
            assertEquals(Phase.REVEAL, game.phase)
            assertEquals(i, game.turn)
            game = game.nextReveal()
        }
        assertEquals(Phase.TALK, game.phase)
    }

    @Test fun speakingGoesRoundTheTableFromTheStarter() {
        val game = Game(names, setOf(0), "w", "h", starter = 4)
        assertEquals(listOf(4, 5, 0, 1, 2, 3), game.speakingOrder)
    }

    @Test fun everyoneSaysTwoWordsThenVotingStarts() {
        var game = Game(names.take(3), setOf(0), "w", "h", starter = 1, phase = Phase.TALK)
        val spoke = mutableListOf<Int>()
        while (game.phase == Phase.TALK) {
            spoke += game.speaker
            assertEquals(if (spoke.size <= 3) 1 else 2, game.talkRound)
            for (p in 0..2) assertEquals(spoke.dropLast(1).count { it == p }, game.wordsSaidBy(p))
            assertEquals(spoke.size == 6, game.isLastWord)
            game = game.nextWord()
        }
        assertEquals(listOf(1, 2, 0, 1, 2, 0), spoke)
        assertEquals(Phase.VOTE, game.phase)
        assertEquals(0, game.turn)
    }

    @Test fun groupWinsWhenTheImposterGetsMostVotes() {
        var game = voting(setOf(2), players = 4)
        listOf(2, 2, 0, 2).forEach { game = game.vote(setOf(it)) }
        assertEquals(Phase.VOTES_IN, game.phase)
        assertEquals(listOf(1, 0, 3, 0), game.voteCounts)
        assertTrue(game.groupWins)
    }

    @Test fun imposterWinsWhenSomeoneElseIsVotedOut() {
        var game = voting(setOf(2), players = 4)
        listOf(1, 0, 0, 0).forEach { game = game.vote(setOf(it)) }
        assertEquals(setOf(0), game.votedOut)
        assertFalse(game.groupWins)
    }

    @Test fun aTieVotesNobodyOut() {
        var game = voting(setOf(2), players = 4)
        listOf(2, 2, 0, 0).forEach { game = game.vote(setOf(it)) }
        assertTrue(game.votedOut.isEmpty())
        assertFalse(game.groupWins)
    }

    @Test fun twoImpostersTiedForFirstAreBothCaught() {
        var game = voting(setOf(0, 1), players = 4)
        listOf(setOf(1, 2), setOf(0, 3), setOf(0, 1), setOf(0, 1)).forEach { game = game.vote(it) }
        assertEquals(setOf(0, 1), game.votedOut)
        assertTrue(game.groupWins)
    }

    @Test fun catchingOnlyOneOfTwoIsNotAWin() {
        var game = voting(setOf(0, 1), players = 4)
        listOf(setOf(2, 3), setOf(0, 2), setOf(0, 3), setOf(0, 2)).forEach { game = game.vote(it) }
        assertEquals(setOf(0, 2), game.votedOut)
        assertEquals(setOf(0), game.caught)
        assertFalse(game.groupWins)
    }

    @Test(expected = IllegalArgumentException::class)
    fun nobodyCanVoteForThemselves() {
        voting(setOf(2)).vote(setOf(0))
    }

    @Test fun gameSurvivesSerialization() {
        val game = voting(setOf(0, 1)).vote(setOf(2, 3))
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(game) }.toByteArray()
        assertEquals(game, ObjectInputStream(ByteArrayInputStream(bytes)).readObject())
    }

    @Test fun wordsAreUniqueAndHintsDoNotContainThem() {
        assertEquals(SECRETS.size, SECRETS.map { it.word.lowercase() }.toSet().size)
        SECRETS.forEach {
            assertTrue(it.word, it.word.isNotBlank() && it.hint.isNotBlank())
            assertFalse(it.word, it.hint.contains(it.word, ignoreCase = true) || it.word.contains(it.hint, ignoreCase = true))
        }
    }

    @Test fun usedWordsAreSkippedUntilAllAreUsed() {
        val used = SECRETS.drop(1).map { it.word }.toSet()
        repeat(20) { assertEquals(SECRETS[0], pickSecret(used)) }
        pickSecret(SECRETS.map { it.word }.toSet())
    }
}
