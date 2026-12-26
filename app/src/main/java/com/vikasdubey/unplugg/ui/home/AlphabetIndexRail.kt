package com.vikasdubey.unplugg.ui.home

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.ui.theme.SectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel
import com.vikasdubey.unplugg.ui.theme.TextDisabled

/**
 * Vertical A–Z rail for jump-scrolling a long app list.
 *
 * Both tap and drag are supported: dragging is how these are actually used — the finger slides down
 * the rail and the list follows — and a tap-only rail feels broken to anyone who has used one.
 *
 * Letters with no apps behind them are drawn dimmed and ignore input, so the rail never scrolls to
 * a misleading position. The letter under the finger is highlighted, which is the only feedback
 * available without drawing a floating bubble over the list.
 */
@Composable
fun AlphabetIndexRail(
    letters: List<Char>,
    activeLetters: Set<Char>,
    onLetterSelected: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    if (letters.isEmpty()) return

    var railHeightPx by remember { mutableIntStateOf(0) }
    var pressedLetter by remember { mutableStateOf<Char?>(null) }
    val haptics = LocalHapticFeedback.current

    /** Maps a y position on the rail to a letter, or null when it resolves to an empty one. */
    fun letterAt(y: Float): Char? {
        if (railHeightPx <= 0) return null
        val index = (y / railHeightPx * letters.size).toInt().coerceIn(0, letters.lastIndex)
        return letters[index].takeIf { it in activeLetters }
    }

    fun select(y: Float) {
        val letter = letterAt(y) ?: return
        if (letter != pressedLetter) {
            pressedLetter = letter
            // TextHandleMove is the subtle scrubbing tick, not the heavier long-press thud.
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onLetterSelected(letter)
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(24.dp)
            .onSizeChanged { railHeightPx = it.height }
            .pointerInput(letters, activeLetters, railHeightPx) {
                detectTapGestures(
                    onPress = { offset ->
                        select(offset.y)
                        tryAwaitRelease()
                        pressedLetter = null
                    }
                )
            }
            .pointerInput(letters, activeLetters, railHeightPx) {
                detectVerticalDragGestures(
                    onDragEnd = { pressedLetter = null },
                    onDragCancel = { pressedLetter = null }
                ) { change, _ -> select(change.position.y) }
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        letters.forEach { letter ->
            Text(
                text = letter.toString(),
                style = SectionLabelTextStyle,
                textAlign = TextAlign.Center,
                color = when {
                    letter == pressedLetter -> TextPrimary
                    letter in activeLetters -> TextSectionLabel
                    else -> TextDisabled
                },
                modifier = Modifier.padding(vertical = 1.dp)
            )
        }
    }
}

/**
 * The rail's alphabet: `#` for anything not starting with a letter, then A–Z.
 *
 * Fixed rather than derived from the list so the rail does not reflow as the app set changes —
 * a rail whose letters move under your finger is worse than one with a few dim entries.
 */
val INDEX_LETTERS: List<Char> = listOf('#') + ('A'..'Z').toList()

/** First index in [names] for each rail letter, used to scroll. Names must already be sorted. */
fun buildLetterIndex(names: List<String>): Map<Char, Int> {
    val index = mutableMapOf<Char, Int>()
    names.forEachIndexed { position, name ->
        val first = name.firstOrNull()?.uppercaseChar() ?: return@forEachIndexed
        val letter = if (first in 'A'..'Z') first else '#'
        index.putIfAbsent(letter, position)
    }
    return index
}
