package io.github.eljefeicm.imposter

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

private const val DOUBLE_TAP_MS = 500L

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        // The phone sits on the table between turns, so don't let it lock itself.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prefs = Prefs(this)
        setContent { ImposterTheme { App(prefs) } }
    }
}

@Composable
private fun App(prefs: Prefs) {
    var game by rememberSaveable { mutableStateOf<Game?>(null) }
    var askToQuit by remember { mutableStateOf(false) }

    // Buttons on one screen sit where the last screen's did, so a double tap could skip
    // someone's turn. Ignore anything that comes too soon after the previous step.
    var lastStep by remember { mutableLongStateOf(0L) }
    fun step(next: Game?) {
        val now = SystemClock.uptimeMillis()
        if (now - lastStep < DOUBLE_TAP_MS) return
        lastStep = now
        game = next
    }

    val current = game
    if (current == null) {
        SetupScreen(prefs) { players, imposters ->
            step(Game.deal(players, imposters, prefs.nextSecret()))
        }
        return
    }

    BackHandler { if (current.phase == Phase.RESULT) game = null else askToQuit = true }

    when (current.phase) {
        Phase.REVEAL -> RevealScreen(current) { step(current.nextReveal()) }
        Phase.TALK -> TalkScreen(current) { step(current.nextWord()) }
        Phase.VOTE -> VoteScreen(current) { step(current.vote(it)) }
        Phase.VOTES_IN -> VotesInScreen { step(current.showResult()) }
        Phase.RESULT -> ResultScreen(
            game = current,
            onPlayAgain = { step(Game.deal(current.players, current.imposters.size, prefs.nextSecret())) },
            onChangePlayers = { step(null) },
        )
    }

    if (askToQuit) {
        AlertDialog(
            onDismissRequest = { askToQuit = false },
            title = { Text("End this round?") },
            text = { Text("You'll go back to the player list. The word won't come up again.") },
            confirmButton = {
                TextButton(onClick = { askToQuit = false; game = null }) { Text("End round") }
            },
            dismissButton = {
                TextButton(onClick = { askToQuit = false }) { Text("Keep playing") }
            },
        )
    }
}
