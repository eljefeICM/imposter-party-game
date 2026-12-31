package io.github.eljefeicm.imposter

import java.io.Serializable
import kotlin.random.Random

const val MIN_PLAYERS = 3

/** How many times the talking goes round the table before the vote. */
const val WORDS_EACH = 2

/** Imposters can be at most half the table, so the others always stand a chance. */
fun maxImposters(playerCount: Int): Int = (playerCount / 2).coerceAtLeast(1)

enum class Phase { REVEAL, TALK, VOTE, VOTES_IN, RESULT }

/**
 * One round. Players are stored in the order the phone is passed, and are referred to
 * everywhere else by their position in that list. Every step returns a new copy.
 */
data class Game(
    val players: List<String>,
    val imposters: Set<Int>,
    val word: String,
    val hint: String,
    val starter: Int,
    val phase: Phase = Phase.REVEAL,
    /** During REVEAL and VOTE, who has the phone. During TALK, how many words have been said so far. */
    val turn: Int = 0,
    /** One set of suspects per player who has voted, in passing order. */
    val ballots: List<Set<Int>> = emptyList(),
) : Serializable {

    /** Players in speaking order: the starter first, then round the table. */
    val speakingOrder: List<Int>
        get() = players.indices.map { (starter + it) % players.size }

    /** Who is saying a word now. Only meaningful during TALK. */
    val speaker: Int get() = speakingOrder[turn % players.size]

    /** Which time round the table this is, counting from 1. */
    val talkRound: Int get() = turn / players.size + 1

    val isLastWord: Boolean get() = turn == players.size * WORDS_EACH - 1

    fun wordsSaidBy(player: Int): Int =
        turn / players.size + if (speakingOrder.indexOf(player) < turn % players.size) 1 else 0

    val voteCounts: List<Int>
        get() = players.indices.map { player -> ballots.count { player in it } }

    /**
     * The players voted out: as many as there are imposters, by most votes. If a tie runs
     * past the last place, nobody in that tie is voted out.
     */
    val votedOut: Set<Int>
        get() {
            val counts = voteCounts
            return players.indices.filter { player ->
                counts[player] > 0 && counts.count { it >= counts[player] } <= imposters.size
            }.toSet()
        }

    val caught: Set<Int> get() = imposters intersect votedOut

    val groupWins: Boolean get() = caught.size == imposters.size

    fun nextReveal(): Game {
        check(phase == Phase.REVEAL)
        return if (turn < players.lastIndex) copy(turn = turn + 1) else copy(phase = Phase.TALK, turn = 0)
    }

    /** Moves to the next speaker, or to the vote once everyone has said all their words. */
    fun nextWord(): Game {
        check(phase == Phase.TALK)
        return if (isLastWord) copy(phase = Phase.VOTE, turn = 0) else copy(turn = turn + 1)
    }

    fun vote(suspects: Set<Int>): Game {
        check(phase == Phase.VOTE)
        require(suspects.size == imposters.size && turn !in suspects)
        val next = copy(ballots = ballots + listOf(suspects))
        return if (turn < players.lastIndex) next.copy(turn = turn + 1) else next.copy(phase = Phase.VOTES_IN, turn = 0)
    }

    fun showResult(): Game {
        check(phase == Phase.VOTES_IN)
        return copy(phase = Phase.RESULT)
    }

    companion object {
        private const val serialVersionUID = 1L

        fun deal(players: List<String>, imposterCount: Int, secret: Secret, random: Random = Random.Default): Game {
            require(players.size >= MIN_PLAYERS)
            require(imposterCount in 1..maxImposters(players.size))
            return Game(
                players = players.toList(),
                imposters = players.indices.shuffled(random).take(imposterCount).toSet(),
                word = secret.word,
                hint = secret.hint,
                starter = random.nextInt(players.size),
            )
        }
    }
}
