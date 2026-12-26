package com.reewaaz.tilewise.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tilewise.audio.LocalSounds
import com.reewaaz.tilewise.audio.Sfx
import com.reewaaz.tilewise.core.GroupCategory
import com.reewaaz.tilewise.core.GameMode

// --------------------------------------------------------------------------- Groups

@Composable
fun GroupsScreen(state: TilewiseState, controller: GroupsController) {
    val colors = LocalTileColors.current
    val palette = colors.mode(controller.game.accentMode)
    val sounds = LocalSounds.current
    val haptics = LocalHapticFeedback.current
    val puzzle = controller.puzzle
    val selected = controller.selectedWords
    val allRevealed = controller.completed
    val revealedOrder: List<Int> = if (allRevealed) {
        controller.solvedGroups + puzzle.categories.indices.filter { it !in controller.solvedGroups }
    } else {
        controller.solvedGroups
    }
    val canAct = !controller.completed && !controller.resultSheetVisible

    MiniGameScaffold(
        state = state,
        controller = controller,
        bottomBar = {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SquareIconButton(
                        icon = Icons.Outlined.Shuffle,
                        contentDescription = "Shuffle words",
                        onClick = {
                            if (canAct) {
                                controller.shuffleBoard()
                                sounds?.play(Sfx.KEY, state.soundEnabled)
                            }
                        },
                        size = 48.dp,
                        container = colors.surface,
                        borderColor = colors.border,
                    )
                    OutlinedPillButton(
                        text = "Clear",
                        onClick = {
                            if (canAct) controller.clearSelection()
                        },
                        modifier = Modifier.weight(1f).graphicsLayer { alpha = if (selected.isNotEmpty() && canAct) 1f else 0.38f },
                        height = 48.dp,
                        container = colors.surface,
                    )
                    FilledPillButton(
                        text = "Submit (${selected.size}/4)",
                        onClick = {
                            if (controller.canSubmit) {
                                controller.submitSelection()
                                if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        modifier = Modifier.weight(1.25f),
                        height = 48.dp,
                        container = palette.accent,
                        contentColor = palette.onAccent,
                        enabled = controller.canSubmit,
                    )
                }
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Find four groups of four",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 14.sp),
                            color = colors.ink,
                        )
                        Spacer(Modifier.height(5.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(4) { index ->
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (index < controller.mistakes) colors.error else colors.track),
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${controller.mistakesLeft} mistakes left",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
                                color = colors.inkMuted,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${controller.solvedGroups.size}/4",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp),
                            color = palette.accentText,
                        )
                        Text(
                            text = "groups",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                            color = colors.inkMuted,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 6.dp, bottom = 30.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    revealedOrder.forEach { categoryIndex ->
                        SolvedGroupBar(
                            category = puzzle.categories[categoryIndex],
                            revealedOnly = categoryIndex !in controller.solvedGroups,
                        )
                    }
                    if (!allRevealed && controller.remainingWords.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        controller.remainingWords.chunked(2).forEach { rowWords ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowWords.forEach { word ->
                                    GroupWordTile(
                                        word = word,
                                        selected = word in selected,
                                        onClick = {
                                            controller.toggleWord(word)
                                            sounds?.play(Sfx.KEY, state.soundEnabled)
                                            if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (rowWords.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Select four words that share a hidden link, then tap Submit. Groups can be anything: meanings, phrases, wordplay.",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center,
                        )
                    } else if (allRevealed && !controller.won) {
                        Text(
                            text = "The remaining groups are revealed above. Better luck on the next round!",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                MiniToast(
                    controller = controller,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun GroupWordTile(
    word: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTileColors.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (selected) colors.ink else colors.surface)
            .border(1.2.dp, if (selected) colors.ink else colors.border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$word${if (selected) ", selected" else ""}" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = word,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                letterSpacing = 0.4.sp,
            ),
            color = if (selected) colors.backgroundTop else colors.ink,
            maxLines = 1,
        )
    }
}

@Composable
private fun SolvedGroupBar(category: GroupCategory, revealedOnly: Boolean) {
    val colors = LocalTileColors.current
    val (bg, fg) = if (revealedOnly) {
        colors.surfaceMuted to colors.inkMuted
    } else {
        categoryColors(category.difficulty, colors)
    }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .padding(horizontal = 13.dp, vertical = 10.dp)
            .semantics { contentDescription = "Category ${category.name}: ${category.words.joinToString(", ")}" },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = category.name.uppercase(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.7.sp,
                ),
                color = fg.copy(alpha = 0.9f),
                maxLines = 1,
            )
            if (revealedOnly) {
                Text(
                    text = "REVEALED",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 8.5.sp, letterSpacing = 0.6.sp),
                    color = fg,
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = category.words.joinToString("  ·  "),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
            color = fg,
        )
    }
}

private fun categoryColors(difficulty: Int, colors: TileColors): Pair<Color, Color> = when (difficulty.coerceIn(0, 3)) {
    0 -> colors.mode(GameMode.EASY).correct to colors.mode(GameMode.EASY).onCorrect
    1 -> colors.mode(GameMode.MEDIUM).present to colors.mode(GameMode.MEDIUM).onPresent
    2 -> colors.mode(GameMode.HARD).correct to colors.mode(GameMode.HARD).onCorrect
    else -> colors.mode(GameMode.HARD).absent to colors.mode(GameMode.HARD).onAbsent
}

// ----------------------------------------------------------------------------- Swap

@Composable
fun SwapScreen(state: TilewiseState, controller: SwapController) {
    val colors = LocalTileColors.current
    val palette = colors.mode(controller.game.accentMode)
    val sounds = LocalSounds.current
    val haptics = LocalHapticFeedback.current
    val puzzle = controller.puzzle
    val tiles = controller.tiles
    val valid = controller.validLines
    val matches = controller.matchesSolution
    val canPlay = !controller.completed && !controller.resultSheetVisible

    MiniGameScaffold(state = state, controller = controller) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${controller.swapsLeft}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 21.sp),
                                color = if (controller.swapsLeft <= 3) colors.error else colors.ink,
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "swaps left",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp),
                                color = colors.inkMuted,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        MiniLinearProgress(
                            progress = controller.validCount / 8f,
                            color = palette.accent,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "${controller.validCount} of 8 lines are real words · par ${puzzle.par} swaps",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = colors.inkMuted,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    OutlinedPillButton(
                        text = "Reset",
                        icon = Icons.Outlined.Refresh,
                        onClick = {
                            if (canPlay) {
                                controller.resetPuzzle()
                                sounds?.play(Sfx.KEY, state.soundEnabled)
                            }
                        },
                        modifier = Modifier.graphicsLayer { alpha = if (canPlay) 1f else 0.38f },
                        height = 38.dp,
                        container = colors.surface,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 6.dp, bottom = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Tap two tiles to swap them. Sage tiles are already home — make every row and column a real word.",
                        modifier = Modifier.padding(horizontal = 8.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.5.sp),
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        for (row in 0 until 4) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                for (col in 0 until 4) {
                                    val tileIndex = row * 4 + col
                                    SwapTile(
                                        letter = tiles[tileIndex],
                                        index = tileIndex,
                                        selected = controller.selectedIndex == tileIndex,
                                        atHome = matches[tileIndex],
                                        palette = palette,
                                        enabled = canPlay,
                                        onClick = {
                                            val before = controller.swapsUsed
                                            controller.onTileClick(tileIndex)
                                            if (controller.swapsUsed > before) {
                                                sounds?.play(Sfx.REVEAL, state.soundEnabled)
                                            } else {
                                                sounds?.play(Sfx.KEY, state.soundEnabled)
                                            }
                                            if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    )
                                }
                                LineIndicator(valid = valid[row], description = "Row ${row + 1}", palette = palette)
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            for (col in 0 until 4) {
                                LineIndicator(valid = valid[4 + col], description = "Column ${col + 1}", palette = palette)
                            }
                            Spacer(Modifier.size(22.dp))
                        }
                    }
                    if (controller.completed && !controller.won) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Solution: ${puzzle.solution.joinToString("  ·  ")}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Par ${puzzle.par} swaps · ${puzzle.maxSwaps} swaps allowed · resetting keeps the same board",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center,
                    )
                }
                MiniToast(
                    controller = controller,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun SwapTile(
    letter: Char,
    index: Int,
    selected: Boolean,
    atHome: Boolean,
    palette: ModePalette,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalTileColors.current
    val shape = RoundedCornerShape(16.dp)
    val background = when {
        selected -> palette.accentSoft
        atHome -> palette.correct
        else -> colors.surface
    }
    val contentColor = when {
        selected -> colors.ink
        atHome -> palette.onCorrect
        else -> colors.ink
    }
    val borderColor = when {
        selected -> palette.accent
        atHome -> palette.correct.copy(alpha = 0.0f)
        else -> colors.border
    }
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(shape)
            .background(background)
            .border(if (selected) 2.5.dp else 1.2.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "Tile $letter, row ${index / 4 + 1} column ${index % 4 + 1}" +
                    (if (selected) ", selected" else "") + (if (atHome) ", at home" else "")
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter.toString(),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 23.sp),
            color = contentColor,
        )
    }
}

@Composable
private fun LineIndicator(valid: Boolean, description: String, palette: ModePalette) {
    val colors = LocalTileColors.current
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (valid) palette.correct else colors.surfaceMuted)
            .border(1.dp, if (valid) palette.correct else colors.border, CircleShape)
            .semantics { contentDescription = "$description ${if (valid) "valid" else "not valid"}" },
        contentAlignment = Alignment.Center,
    ) {
        if (valid) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = palette.onCorrect,
                modifier = Modifier.size(13.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(colors.inkFaint.copy(alpha = 0.55f)),
            )
        }
    }
}
