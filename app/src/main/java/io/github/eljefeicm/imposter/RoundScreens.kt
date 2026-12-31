package io.github.eljefeicm.imposter

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---- Looking at your card ----

@Composable
fun RevealScreen(game: Game, onNext: () -> Unit) = key(game.turn) {
    var held by remember { mutableStateOf(false) }
    var seen by rememberSaveable { mutableStateOf(false) }

    Table {
        PassHeader(game.players[game.turn], game.turn, game.players.size)
        Spacer(Modifier.height(20.dp))
        SecretCard(
            held = held,
            imposter = game.turn in game.imposters,
            text = if (game.turn in game.imposters) game.hint else game.word,
            onSeen = { seen = true },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        Key(
            text = if (held) "Let go to hide" else "Hold to see your card",
            pressed = held,
            minHeight = 92,
            modifier = Modifier
                .semantics { role = Role.Button }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        held = true
                        try {
                            // Sliding a finger off the button is fine; only lifting it hides the card.
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            held = false
                        }
                    }
                },
        )
        Spacer(Modifier.height(10.dp))
        val last = game.turn == game.players.lastIndex
        val ready = seen && !held
        Key(
            text = if (last) "Everyone's seen their card" else "Next player: ${game.players[game.turn + 1]}",
            pressed = false,
            enabled = ready,
            face = Paper,
            edge = Color(0xFFB9B4A4),
            modifier = Modifier.pressable(ready, onNext),
        )
    }
}

/**
 * Face down unless held. Word and hint cards look the same from across the table, and the
 * secret is only ever drawn while the button is down.
 */
@Composable
private fun SecretCard(held: Boolean, imposter: Boolean, text: String, onSeen: () -> Unit, modifier: Modifier) {
    val flip = remember { Animatable(0f) }
    LaunchedEffect(held) { if (held) flip.animateTo(180f, tween(220)) else flip.snapTo(0f) }
    val faceUp = held && flip.value > 90f
    LaunchedEffect(faceUp) { if (faceUp) onSeen() }

    Box(
        modifier
            .graphicsLayer {
                rotationY = if (held) flip.value else 0f
                cameraDistance = 14f * density
            }
            .clip(CardShape)
            .background(Paper),
    ) {
        if (faceUp) {
            Column(
                Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }.padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (imposter) "You're the imposter.\nYour hint is" else "You're not the imposter.\nThe word is",
                    style = body(19.sp, PaperText),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                val longest = text.split(" ", "-").maxOf { it.length }
                Text(text, style = display(if (longest > 9) 38.sp else 50.sp, Ink), textAlign = TextAlign.Center)
            }
        } else {
            CardBack()
        }
    }
}

@Composable
private fun CardBack() {
    Canvas(Modifier.fillMaxSize().padding(12.dp).clip(CardShape).background(Marigold)) {
        val gap = 34.dp.toPx()
        val stroke = 3.dp.toPx()
        var x = -size.height
        while (x < size.width) {
            drawLine(MarigoldDeep, Offset(x, 0f), Offset(x + size.height, size.height), stroke)
            drawLine(MarigoldDeep, Offset(x + size.height, 0f), Offset(x, size.height), stroke)
            x += gap
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(112.dp).clip(CircleShape).background(Paper), contentAlignment = Alignment.Center) {
            Text("?", style = display(64.sp, Ink))
        }
    }
}

// ---- Saying related words ----

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TalkScreen(game: Game, onNext: () -> Unit) = Table {
    val round = "Round ${game.talkRound} of $WORDS_EACH"
    Text(if (game.turn == 0) "$round  ·  Goes first" else round, style = body())
    Spacer(Modifier.height(2.dp))
    val name = game.players[game.speaker]
    Text(name, style = display(if (name.length > 10) 34.sp else 44.sp), modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(6.dp))
    Text("Say one word related to the secret word.", style = body())
    Spacer(Modifier.height(20.dp))
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        game.speakingOrder.forEach { player ->
            val now = player == game.speaker
            val view = remember { BringIntoViewRequester() }
            LaunchedEffect(now) { if (now) view.bringIntoView() }
            Row(
                Modifier.fillMaxWidth().bringIntoViewRequester(view)
                    .clip(CardShape).background(if (now) Paper else FeltDeep)
                    .heightIn(min = 52.dp).padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    game.players[player],
                    style = body(19.sp, if (now) Ink else Paper, FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
                WordDots(game.wordsSaidBy(player), if (now) Ink else Marigold)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    val n = game.imposters.size
    Text(if (n == 1) "There is 1 imposter." else "There are $n imposters.", style = body())
    Spacer(Modifier.height(12.dp))
    MainButton(
        if (game.isLastWord) "Start voting" else "Next: ${game.players[game.nextWord().speaker]}",
        onClick = onNext,
    )
}

/** One dot per word a player owes, filled in once it has been said. */
@Composable
private fun WordDots(said: Int, color: Color) {
    Row(
        Modifier.semantics { contentDescription = "$said of $WORDS_EACH words said" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(WORDS_EACH) { i ->
            Box(Modifier.size(14.dp).border(2.dp, color, CircleShape).background(if (i < said) color else Color.Transparent, CircleShape))
        }
    }
}

// ---- Voting ----

@Composable
fun VoteScreen(game: Game, onVote: (Set<Int>) -> Unit) = key(game.turn) {
    val needed = game.imposters.size
    var picks by remember { mutableStateOf(emptySet<Int>()) }

    Table {
        PassHeader(game.players[game.turn], game.turn, game.players.size)
        Spacer(Modifier.height(10.dp))
        Text(
            if (needed == 1) "Who's the imposter? Keep your vote secret." else "Who are the $needed imposters? Keep your votes secret.",
            style = body(),
        )
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            game.players.forEachIndexed { player, name ->
                if (player == game.turn) return@forEachIndexed
                val picked = player in picks
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(if (picked) Marigold else Paper)
                        .toggleable(picked, role = if (needed == 1) Role.RadioButton else Role.Checkbox) {
                            picks = when {
                                picked -> picks - player
                                needed == 1 -> setOf(player)
                                picks.size < needed -> picks + player
                                else -> picks
                            }
                        }
                        .heightIn(min = 60.dp)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, style = body(20.sp, Ink, FontWeight.Bold), modifier = Modifier.weight(1f))
                    if (picked) Text("Your vote", style = body(15.sp, Ink, FontWeight.Bold))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        val left = needed - picks.size
        MainButton(
            text = when {
                left == 0 -> if (needed == 1) "Lock in vote" else "Lock in votes"
                needed == 1 -> "Pick a player"
                else -> "Pick $left more"
            },
            enabled = left == 0,
        ) { onVote(picks) }
    }
}

@Composable
fun VotesInScreen(onShow: () -> Unit) = Table {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
        Title("All votes are in")
        Spacer(Modifier.height(10.dp))
        Text("Put the phone where everyone can see it.", style = body(19.sp))
    }
    MainButton("Show the result", onClick = onShow)
}

// ---- Result ----

@Composable
fun ResultScreen(game: Game, onPlayAgain: () -> Unit, onChangePlayers: () -> Unit) = Table {
    val many = game.imposters.size > 1
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Title(if (game.groupWins) "The group wins!" else if (many) "The imposters win!" else "The imposter wins!")
        Spacer(Modifier.height(8.dp))
        val out = game.votedOut.map { game.players[it] }
        val caught = if (many) " You caught ${game.caught.size} of ${game.imposters.size}." else ""
        Text(
            if (out.isEmpty()) "The vote was tied, so nobody is voted out." else "Voted out: ${out.joinToString(" and ")}.$caught",
            style = body(),
        )
        Spacer(Modifier.height(18.dp))
        Column(Modifier.fillMaxWidth().clip(CardShape).background(Paper).padding(20.dp)) {
            Text(if (many) "The imposters were" else "The imposter was", style = body(16.sp, PaperText))
            game.imposters.sorted().forEach { Text(game.players[it], style = display(34.sp, Red)) }
            Spacer(Modifier.height(14.dp))
            Text("The word was", style = body(16.sp, PaperText))
            Text(game.word, style = display(34.sp, Ink))
            Spacer(Modifier.height(14.dp))
            Text("The hint was", style = body(16.sp, PaperText))
            Text(game.hint, style = body(21.sp, Ink, FontWeight.Bold))
        }
        Spacer(Modifier.height(20.dp))
        Text("Votes", style = body(19.sp, Paper, FontWeight.Bold))
        Spacer(Modifier.height(6.dp))
        val counts = game.voteCounts
        game.players.indices.sortedByDescending { counts[it] }.forEach { player ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(
                    game.players[player] + if (player in game.imposters) " (imposter)" else "",
                    style = body(18.sp, Paper),
                    modifier = Modifier.weight(1f),
                )
                Text("${counts[player]}", style = body(18.sp, Paper, FontWeight.Bold))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    MainButton("Play again", onClick = onPlayAgain)
    QuietButton("Change players", onClick = onChangePlayers)
}
