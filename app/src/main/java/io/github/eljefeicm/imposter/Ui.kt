package io.github.eljefeicm.imposter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// A card table: green felt, off-white cards, and yellow for whatever you press next.
val Felt = Color(0xFF0E4D3C)
val FeltDeep = Color(0xFF0A3A2D)
val FeltText = Color(0xFFB4D6C9)
val Paper = Color(0xFFF7F3E8)
val PaperText = Color(0xFF5A6660)
val Ink = Color(0xFF16201C)
val Marigold = Color(0xFFFFB627)
val MarigoldDeep = Color(0xFFB87A0B)
val Red = Color(0xFFC4323A)

val CardShape = RoundedCornerShape(14.dp)

@Composable
fun ImposterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Marigold,
            onPrimary = Ink,
            background = Felt,
            onBackground = Paper,
            surface = FeltDeep,
            onSurface = Paper,
            onSurfaceVariant = FeltText,
        ),
        content = content,
    )
}

fun display(size: TextUnit, color: Color = Paper) = TextStyle(
    fontSize = size,
    lineHeight = size * 1.1f,
    fontWeight = FontWeight.Black,
    letterSpacing = (-0.5).sp,
    color = color,
)

fun body(size: TextUnit = 17.sp, color: Color = FeltText, weight: FontWeight = FontWeight.Medium) = TextStyle(
    fontSize = size,
    lineHeight = size * 1.35f,
    fontWeight = weight,
    color = color,
)

@Composable
fun Table(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Felt)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        content = content,
    )
}

/** Tells the table whose turn it is to hold the phone. */
@Composable
fun PassHeader(name: String, turn: Int, total: Int) {
    Text("Pass the phone to  ·  ${turn + 1} of $total", style = body())
    Spacer(Modifier.height(2.dp))
    Text(name, style = display(if (name.length > 10) 34.sp else 44.sp), modifier = Modifier.semantics { heading() })
}

@Composable
fun Title(text: String) {
    Text(text, style = display(40.sp), modifier = Modifier.semantics { heading() })
}

/** A thick key that sinks when pressed. */
@Composable
fun MainButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Key(
        text = text,
        pressed = pressed,
        enabled = enabled,
        modifier = modifier.clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
    )
}

@Composable
fun Key(
    text: String,
    pressed: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Int = 60,
    face: Color = Marigold,
    edge: Color = MarigoldDeep,
    label: Color = Ink,
) {
    val sink = if (pressed) 4.dp else 0.dp
    Box(
        modifier
            .fillMaxWidth()
            .drawBehind {
                if (enabled) {
                    val r = CornerRadius(14.dp.toPx())
                    drawRoundRect(edge, topLeft = Offset(0f, 5.dp.toPx()), size = size.copy(height = size.height - 5.dp.toPx()), cornerRadius = r)
                }
            }
            .padding(bottom = 5.dp)
            .offset(y = sink)
            .clip(CardShape)
            .background(if (enabled) face else FeltDeep)
            .heightIn(min = minHeight.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = body(19.sp, if (enabled) label else FeltText.copy(alpha = 0.7f), FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun Modifier.pressable(enabled: Boolean, onClick: () -> Unit): Modifier =
    clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)

@Composable
fun QuietButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = body(color = Paper, weight = FontWeight.Bold)) }
}
