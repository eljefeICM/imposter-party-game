package io.github.eljefeicm.imposter

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

private const val MAX_PLAYERS = 20
private const val MAX_NAME = 16
private val RowHeight = 56.dp
private val RowGap = 8.dp

private class Seat(name: String) {
    var name by mutableStateOf(name)
    val focus = FocusRequester()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(prefs: Prefs, onStart: (players: List<String>, imposters: Int) -> Unit) {
    val seats = remember { mutableStateListOf<Seat>().apply { addAll(prefs.names.map(::Seat)) } }
    var imposters by remember { mutableIntStateOf(prefs.imposterCount) }
    var focusNext by remember { mutableStateOf<Seat?>(null) }
    val focusManager = LocalFocusManager.current
    val scroll = rememberScrollState()

    LaunchedEffect(Unit) { snapshotFlow { seats.map { it.name } }.collect { prefs.names = it } }
    LaunchedEffect(focusNext) { focusNext?.focus?.requestFocus(); focusNext = null }

    // A blank row still plays, under the name shown in its placeholder.
    val names = seats.mapIndexed { i, seat -> seat.name.trim().ifEmpty { "Player ${i + 1}" } }
    val duplicate = names.groupBy { it.lowercase() }.values.firstOrNull { it.size > 1 }?.first()
    val most = maxImposters(seats.size)
    val count = imposters.coerceIn(1, most)

    fun addSeat() {
        if (seats.size < MAX_PLAYERS) Seat("").let { seats += it; focusNext = it }
    }

    Table {
        Title("Who's playing?")
        Spacer(Modifier.height(4.dp))
        Text("List everyone in the order the phone gets passed. Drag to reorder.", style = body())
        Spacer(Modifier.height(16.dp))

        SeatList(
            seats = seats,
            scroll = scroll,
            onNext = { i -> if (i < seats.lastIndex) focusNext = seats[i + 1] else if (seats[i].name.isBlank()) focusManager.clearFocus() else addSeat() },
            onAdd = ::addSeat,
            modifier = Modifier.weight(1f),
        )

        Spacer(Modifier.height(12.dp))
        if (!WindowInsets.isImeVisible) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Imposters", style = body(19.sp, Paper, FontWeight.Bold), modifier = Modifier.weight(1f))
                StepButton("−", "Fewer imposters", count > 1) { imposters = count - 1; prefs.imposterCount = imposters }
                Box(Modifier.width(52.dp), contentAlignment = Alignment.Center) { Text("$count", style = display(28.sp)) }
                StepButton("+", "More imposters", count < most) { imposters = count + 1; prefs.imposterCount = imposters }
            }
            Spacer(Modifier.height(14.dp))
        }
        val problem = when {
            seats.size < MIN_PLAYERS -> "Add at least $MIN_PLAYERS players"
            duplicate != null -> "Two players are called $duplicate"
            else -> null
        }
        MainButton(problem ?: "Deal the cards", enabled = problem == null) { onStart(names, count) }
    }
}

@Composable
private fun SeatList(
    seats: MutableList<Seat>,
    scroll: ScrollState,
    onNext: (Int) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val pitch = with(density) { (RowHeight + RowGap).toPx() }
    val edge = with(density) { 48.dp.toPx() }
    var viewport by remember { mutableIntStateOf(0) }
    var dragged by remember { mutableStateOf<Seat?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    fun move(from: Int, to: Int) = seats.add(to, seats.removeAt(from))

    fun dragBy(delta: Float) {
        val seat = dragged ?: return
        dragOffset += delta
        var i = seats.indexOf(seat)
        while (dragOffset > pitch / 2 && i < seats.lastIndex) {
            move(i, ++i); dragOffset -= pitch
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        while (dragOffset < -pitch / 2 && i > 0) {
            move(i, --i); dragOffset += pitch
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // Keep scrolling while a dragged row is held against the top or bottom of the list.
    LaunchedEffect(dragged) {
        while (dragged != null) {
            withFrameNanos { }
            val top = seats.indexOf(dragged) * pitch + dragOffset - scroll.value
            val step = when {
                top < edge / 2 -> -12f
                top + pitch > viewport - edge / 2 -> 12f
                else -> 0f
            }
            if (step != 0f) dragBy(scroll.scrollBy(step))
        }
    }

    Column(
        modifier
            .fillMaxWidth()
            .onSizeChanged { viewport = it.height }
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        seats.forEachIndexed { i, seat ->
            key(seat) {
                val isDragged = seat === dragged
                SeatRow(
                    seat = seat,
                    position = i,
                    canRemove = seats.size > MIN_PLAYERS,
                    onRemove = { seats.remove(seat) },
                    onNext = { onNext(seats.indexOf(seat)) },
                    onMoveUp = { seats.indexOf(seat).let { if (it > 0) move(it, it - 1) } },
                    onMoveDown = { seats.indexOf(seat).let { if (it < seats.lastIndex) move(it, it + 1) } },
                    handle = Modifier.pointerInput(seat) {
                        detectDragGestures(
                            onDragStart = { dragged = seat; dragOffset = 0f },
                            onDragEnd = { dragged = null },
                            onDragCancel = { dragged = null },
                            onDrag = { change, amount -> change.consume(); dragBy(amount.y) },
                        )
                    },
                    modifier = Modifier
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragged) dragOffset else 0f
                            val scale = if (isDragged) 1.02f else 1f
                            scaleX = scale; scaleY = scale
                        }
                        .then(if (isDragged) Modifier.shadow(10.dp, CardShape) else Modifier),
                )
            }
        }
        if (seats.size < MAX_PLAYERS) QuietButton("+ Add player", onClick = onAdd)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SeatRow(
    seat: Seat,
    position: Int,
    canRemove: Boolean,
    onRemove: () -> Unit,
    onNext: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    handle: Modifier,
    modifier: Modifier,
) {
    val label = seat.name.ifBlank { "Player ${position + 1}" }
    Row(
        modifier.fillMaxWidth().height(RowHeight).clip(CardShape).background(Paper),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            handle.size(52.dp, RowHeight).semantics {
                contentDescription = "Reorder $label"
                customActions = listOf(
                    CustomAccessibilityAction("Move up") { onMoveUp(); true },
                    CustomAccessibilityAction("Move down") { onMoveDown(); true },
                )
            },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(18.dp, 12.dp)) {
                for (line in 0..2) {
                    val y = size.height * line / 2
                    drawLine(PaperText, Offset(0f, y), Offset(size.width, y), 2.5.dp.toPx(), StrokeCap.Round)
                }
            }
        }
        BasicTextField(
            value = seat.name,
            onValueChange = { seat.name = it.replace("\n", "").take(MAX_NAME) },
            singleLine = true,
            textStyle = body(19.sp, Ink, FontWeight.Bold),
            cursorBrush = SolidColor(Ink),
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { onNext() }),
            modifier = Modifier.weight(1f).focusRequester(seat.focus).semantics { contentDescription = "Name of player ${position + 1}" },
            decorationBox = { field ->
                Box(Modifier.height(RowHeight), contentAlignment = Alignment.CenterStart) {
                    if (seat.name.isEmpty()) Text("Player ${position + 1}", style = body(19.sp, PaperText))
                    field()
                }
            },
        )
        if (canRemove) {
            Box(
                Modifier.size(52.dp, RowHeight).clickable(role = Role.Button, onClick = onRemove)
                    .semantics { contentDescription = "Remove $label" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(13.dp)) {
                    drawLine(PaperText, Offset.Zero, Offset(size.width, size.height), 2.5.dp.toPx(), StrokeCap.Round)
                    drawLine(PaperText, Offset(size.width, 0f), Offset(0f, size.height), 2.5.dp.toPx(), StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (enabled) Paper else FeltDeep)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Text(symbol, style = display(26.sp, if (enabled) Ink else FeltText.copy(alpha = 0.5f))) }
}
