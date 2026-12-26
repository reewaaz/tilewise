package com.reewaaz.tilewise.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tilewise.audio.LocalSounds
import com.reewaaz.tilewise.audio.Sfx
import com.reewaaz.tilewise.core.KeyPress

@Composable
fun LadderScreen(state: TilewiseState, controller: LadderController) {
    val colors = LocalTileColors.current
    val palette = colors.mode(controller.game.accentMode)
    val sounds = LocalSounds.current
    val puzzle = controller.puzzle
    val canUndo = controller.entered.isNotEmpty() && !controller.completed && !controller.resultSheetVisible

    MiniGameScaffold(
        state = state,
        controller = controller,
        bottomBar = { metrics ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(metrics.blockHeight)
                    .padding(horizontal = 12.dp),
            ) {
                GameKeyboard(
                    keyStates = emptyMap(),
                    palette = palette,
                    keyHeight = metrics.keyHeight,
                    rowGap = metrics.rowGap,
                    trayPadding = metrics.trayPadding,
                    hapticsEnabled = state.hapticsEnabled,
                    onKey = { key ->
                        if (key !is KeyPress.Enter) sounds?.play(Sfx.KEY, state.soundEnabled)
                        controller.onKey(key)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LadderPill(text = puzzle.start, container = colors.surfaceMuted, content = colors.ink)
                            Text(
                                text = "  →  ",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.inkMuted,
                            )
                            LadderPill(text = puzzle.target, container = palette.accentSoft, content = palette.accentText)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "Step ${(controller.stepsUsed + 1).coerceAtMost(puzzle.steps)} of ${puzzle.steps} · change one letter each rung",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = colors.inkMuted,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedPillButton(
                        text = "Undo",
                        onClick = {
                            if (canUndo) {
                                controller.undo()
                                sounds?.play(Sfx.KEY, state.soundEnabled)
                            }
                        },
                        modifier = Modifier.graphicsLayer { alpha = if (canUndo) 1f else 0.35f },
                        height = 38.dp,
                        container = colors.surface,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    // Start word
                    LadderRung(
                        position = 0,
                        label = "Start",
                        word = puzzle.start,
                        style = RungStyle.Start,
                    )
                    // Words already entered
                    controller.entered.forEachIndexed { index, word ->
                        val isTarget = word == puzzle.target
                        LadderRung(
                            position = index + 1,
                            label = if (isTarget) "Target" else "Step ${index + 1}",
                            word = word,
                            style = if (isTarget) RungStyle.Target else RungStyle.Entered,
                            showTargetBadge = isTarget,
                        )
                    }
                    if (!controller.completed) {
                        val remaining = (puzzle.steps - controller.entered.size).coerceAtLeast(0)
                        for (k in 1..remaining) {
                            val position = controller.entered.size + k
                            when {
                                k == 1 -> LadderRung(
                                    position = position,
                                    label = if (position == puzzle.steps) "Last rung" else "Step $position",
                                    word = "",
                                    style = RungStyle.Current,
                                    draft = controller.draft,
                                    shakeTrigger = controller.shakeTrigger,
                                )
                                position == puzzle.steps -> LadderRung(
                                    position = position,
                                    label = "Target",
                                    word = puzzle.target,
                                    style = RungStyle.Target,
                                    showTargetBadge = true,
                                )
                                else -> LadderRung(
                                    position = position,
                                    label = "Step $position",
                                    word = "",
                                    style = RungStyle.Empty,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Type a ${puzzle.length}-letter word and press Enter. Each rung changes exactly one letter.",
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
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

private enum class RungStyle { Start, Entered, Current, Empty, Target }

@Composable
private fun LadderPill(text: String, container: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, letterSpacing = 0.5.sp),
            color = content,
            maxLines = 1,
        )
    }
}

@Composable
private fun LadderRung(
    position: Int,
    label: String,
    word: String,
    style: RungStyle,
    draft: String = "",
    shakeTrigger: Int = 0,
    showTargetBadge: Boolean = false,
) {
    val colors = LocalTileColors.current
    val palette = colors.mode(com.reewaaz.tilewise.core.MiniGame.LADDER.accentMode)
    val rowShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(rowShape)
            .background(if (style == RungStyle.Current) palette.accentSoft.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(25.dp)
                .clip(CircleShape)
                .background(
                    when (style) {
                        RungStyle.Target -> palette.accentSoft
                        RungStyle.Current -> palette.accent
                        else -> colors.surfaceMuted
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (position == 0) "S" else position.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp, letterSpacing = 0.sp),
                color = when (style) {
                    RungStyle.Target -> palette.accentText
                    RungStyle.Current -> palette.onAccent
                    else -> colors.inkMuted
                },
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            modifier = Modifier.width(50.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 0.2.sp),
            color = when (style) {
                RungStyle.Current -> palette.accentText
                RungStyle.Target -> palette.accentText
                else -> colors.inkMuted
            },
            maxLines = 1,
        )
        Spacer(Modifier.width(6.dp))

        when (style) {
            RungStyle.Current -> {
                MiniDraftTiles(
                    draft = draft,
                    length = wordLengthFallback(draft, label),
                    palette = palette,
                    shakeTrigger = shakeTrigger,
                    tileWidth = 34.dp,
                    tileHeight = 36.dp,
                )
            }
            else -> {
                val letters: List<Char?> = if (style == RungStyle.Empty) List(4) { null } else word.map { it }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    letters.forEach { ch ->
                        val tileShape = RoundedCornerShape(10.dp)
                        val bg = when (style) {
                            RungStyle.Target -> palette.accentSoft
                            RungStyle.Start -> colors.surfaceMuted
                            RungStyle.Empty -> colors.surfaceMuted.copy(alpha = 0.5f)
                            else -> colors.surface
                        }
                        val fg = when (style) {
                            RungStyle.Target -> palette.accentText
                            RungStyle.Start -> colors.ink
                            RungStyle.Empty -> colors.inkFaint
                            else -> colors.ink
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 34.dp, height = 36.dp)
                                .clip(tileShape)
                                .background(bg)
                                .border(
                                    width = 1.dp,
                                    color = when (style) {
                                        RungStyle.Target -> palette.accent.copy(alpha = 0.5f)
                                        RungStyle.Empty -> colors.border.copy(alpha = 0.5f)
                                        else -> colors.border
                                    },
                                    shape = tileShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = ch?.toString() ?: "",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 17.sp),
                                color = fg,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (showTargetBadge && style == RungStyle.Target) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.accentSoft)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "TARGET",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 8.5.sp, letterSpacing = 0.5.sp),
                    color = palette.accentText,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun wordLengthFallback(draft: String, label: String): Int = 4
