/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.ui.directory

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kpt.core.base.designsystem.theme.KptTheme

/** A letter section and the header index it starts at in the lazy list (1 header + N rows per section). */
private class DirectorySections<T>(
    val groups: List<Pair<Char, List<T>>>,
    val headerIndexOf: Map<Char, Int>,
) {
    val letters: List<Char> get() = groups.map { it.first }
}

private fun <T> buildSections(items: List<T>, letterOf: (T) -> Char): DirectorySections<T> {
    val grouped = LinkedHashMap<Char, MutableList<T>>()
    items.forEach { grouped.getOrPut(letterOf(it)) { mutableListOf() } += it }
    val groups = grouped.map { (letter, rows) -> letter to rows.toList() }
    val headerIndexOf = LinkedHashMap<Char, Int>()
    var index = 0
    groups.forEach { (letter, rows) ->
        headerIndexOf[letter] = index
        index += 1 + rows.size
    }
    return DirectorySections(groups, headerIndexOf)
}

/**
 * An A–Z sectioned directory list with an auto-hide fast-scroll rail — the shared body of the
 * Clients · Groups · Centres tabs.
 *
 * The whole roster is in memory (the stores walk every page, `fetchAllPages`), so the rail can jump to
 * ANY letter — infinite-scroll paging could not, which is why the directory loads the full list. A
 * [LazyColumn] still renders only the visible rows, so a 1,000-row office scrolls at native speed.
 *
 * ## The rail is custom + auto-hide, on purpose
 *
 * Compose Foundation ships no alphabet fast-scroller (and RecyclerView never had one in the platform
 * either — it took `androidx.recyclerview`'s FastScroller or a third-party lib). So the rail is
 * hand-built and **auto-hide (Material)**: invisible at rest, it fades in while the list scrolls or the
 * rail is dragged, lifts the current section's letter in the brand colour, shows a big letter bubble as
 * the thumb drags, and fades back out shortly after the last interaction — so it never sits over a row's
 * Call button while the officer reads.
 *
 * @param items the rows, ALREADY sorted by the same key the rail groups on (name A–Z).
 * @param letterOf the section letter for a row (its name's first letter, upper-cased).
 * @param key a stable key per row.
 * @param listState hoisted so the caller can drive FAB expand/collapse and keep scroll across tab
 *   switches; defaults to a fresh one for tabs that need neither.
 * @param row renders one row — typically a [DirectoryRow].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> DirectoryList(
    items: List<T>,
    letterOf: (T) -> Char,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    row: @Composable (T) -> Unit,
) {
    val sections = remember(items) { buildSections(items, letterOf) }
    val showRail = sections.letters.size > 1

    Box(modifier = modifier.fillMaxSize()) {
        // Rows use the FULL width (no reserved gutter) so the list is aligned edge-to-edge; the rail
        // floats ON TOP of the trailing edge and only appears while scrolling.
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().testTag(DirectoryTestTags.LIST),
        ) {
            sections.groups.forEach { (letter, rows) ->
                stickyHeader(key = "header-$letter") { SectionHeader(letter) }
                items(rows, key = { key(it) }) { row(it) }
            }
        }
        if (showRail) {
            DirectoryRail(sections = sections, listState = listState)
        }
    }
}

/** The auto-hide A–Z rail: owns its own visibility, drag state and jump. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun <T> BoxScope.DirectoryRail(
    sections: DirectorySections<T>,
    listState: LazyListState,
) {
    val scope = rememberCoroutineScope()
    val letters = sections.letters
    var dragging by remember { mutableStateOf(false) }
    var activeLetter by remember { mutableStateOf(letters.first()) }

    val currentLetter by remember(sections) {
        derivedStateOf {
            val top = listState.firstVisibleItemIndex
            sections.groups.lastOrNull { (letter, _) -> (sections.headerIndexOf[letter] ?: 0) <= top }?.first
                ?: letters.first()
        }
    }

    // Auto-hide: visible while the list scrolls or the rail is dragged, then fades out after idle.
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress, dragging) {
        if (listState.isScrollInProgress || dragging) {
            shown = true
        } else {
            delay(RAIL_IDLE_HIDE_MS)
            shown = false
        }
    }
    // Match the AOSP FastScroller: snap in quickly on scroll, fade out slowly (~300ms) once hidden.
    val railAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = if (shown) RAIL_FADE_IN_MS else RAIL_FADE_OUT_MS),
        label = "railAlpha",
    )

    fun jumpTo(letter: Char) {
        dragging = true
        activeLetter = letter
        shown = true
        sections.headerIndexOf[letter]?.let { index -> scope.launch { listState.scrollToItem(index) } }
    }

    FastScrollRail(
        letters = letters,
        active = if (dragging) activeLetter else currentLetter,
        railAlpha = railAlpha,
        onPick = ::jumpTo,
        onPickEnd = { dragging = false },
        modifier = Modifier.align(Alignment.CenterEnd),
    )
}

@Composable
private fun SectionHeader(letter: Char) {
    Text(
        text = letter.toString(),
        style = KptTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = KptTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .background(KptTheme.colorScheme.surface)
            .padding(start = KptTheme.spacing.md, top = KptTheme.spacing.sm, bottom = KptTheme.spacing.xs)
            .testTag(DirectoryTestTags.SECTION_HEADER),
    )
}

/**
 * The slim A–Z strip on the trailing edge: a floating pill (soft container, rounded) that overlays the
 * list's right edge, muted letters with the active one lifted in the brand colour. Wraps its own height
 * (vertically centred by the caller) so it reads as a floating index, not a full-height bar. Hidden at
 * rest via [railAlpha]; drag or tap a letter to jump the list.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FastScrollRail(
    letters: List<Char>,
    active: Char,
    railAlpha: Float,
    onPick: (Char) -> Unit,
    onPickEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var heightPx by remember { mutableStateOf(1) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RAIL_LETTER_GAP),
        modifier = modifier
            .padding(end = KptTheme.spacing.xs)
            .width(RAIL_WIDTH)
            .alpha(railAlpha)
            .background(KptTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(RAIL_WIDTH))
            .padding(vertical = KptTheme.spacing.sm)
            .testTag(DirectoryTestTags.RAIL)
            .pointerInput(letters) {
                heightPx = size.height.coerceAtLeast(1)
                detectTapGestures { offset ->
                    onPick(letters[letterAt(offset.y, heightPx, letters.size)])
                    onPickEnd()
                }
            }
            .pointerInput(letters) {
                heightPx = size.height.coerceAtLeast(1)
                detectVerticalDragGestures(
                    onDragStart = { onPick(letters[letterAt(it.y, heightPx, letters.size)]) },
                    onDragEnd = onPickEnd,
                    onDragCancel = onPickEnd,
                ) { change, _ -> onPick(letters[letterAt(change.position.y, heightPx, letters.size)]) }
            },
    ) {
        letters.forEach { letter ->
            val on = letter == active
            Text(
                text = letter.toString(),
                // The active section's letter lifts bigger + bolder — the rail's focus cue while scrolling.
                style = if (on) KptTheme.typography.titleSmall else KptTheme.typography.labelMedium,
                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                color = if (on) KptTheme.colorScheme.primary else KptTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(RAIL_LETTER_SIZE),
            )
        }
    }
}

/** Which letter index a touch at [y] over a rail of [height] px with [count] letters lands on. */
private fun letterAt(y: Float, height: Int, count: Int): Int {
    if (count <= 1) return 0
    return (y / height * count).toInt().coerceIn(0, count - 1)
}

private val RAIL_WIDTH = 32.dp
private val RAIL_LETTER_SIZE = 24.dp
private val RAIL_LETTER_GAP = 2.dp

// Auto-hide timing, from the AOSP FastScroller: visible while scrolling, then ~1.5s after the last
// interaction it fades out over ~300ms; it snaps back in fast (~150ms) the moment scrolling resumes.
private const val RAIL_IDLE_HIDE_MS = 1500L
private const val RAIL_FADE_IN_MS = 150
private const val RAIL_FADE_OUT_MS = 300
