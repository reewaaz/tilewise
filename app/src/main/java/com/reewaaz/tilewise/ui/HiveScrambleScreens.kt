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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.GenericShape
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
import com.reewaaz.tilewise.core.HiveEngine
import com.reewaaz.tilewise.core.KeyPress
import com.reewaaz.tilewise.core.ScrambleEngine

private val HexagonShape = GenericShape { size, _ ->
    moveTo(size.width / 2f, 0f)
    lineTo(size.width, size.height * 0.24f)
    lineTo(size.width, size.height * 0.76f)
    lineTo(size.width / 2f, size.height)
    lineTo(0f, size.height * 0.76f)
    lineTo(0f, size.height * 0.24f)
    close()
}

@Composable
fun HiveScreen(state: TilewiseState, controller: HiveController) {
    val colors = LocalTileColors.current
    val palette = colors.mode(controller.game.accentMode)
    val sounds = LocalSounds.current
    val haptics = LocalHapticFeedback.current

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
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = controller.rank,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.5.sp),
                                    color = palette.accentText,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${controller.score} pts",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                                color = colors.ink,
                            )
                        }
                        Spacer(Modifier.height(7.dp))
                        MiniLinearProgress(
                            progress = controller.goalProgress,
                            color = palette.accent,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "Goal: ${controller.board.goalScore} pts to solve · ${controller.board.maxScore} pts for Genius",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = colors.inkMuted,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${controller.foundWords.size}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 21.sp),
                            color = colors.ink,
                        )
                        Text(
                            text = "words",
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
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(4.dp))
                    HiveCluster(
                        controller = controller,
                        palette = palette,
                        onTap = { letter ->
                            controller.tapLetter(letter)
                            sounds?.play(Sfx.KEY, state.soundEnabled)
                            if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    MiniDraftTiles(
                        draft = controller.draft,
                        length = 6,
                        palette = palette,
                        shakeTrigger = controller.shakeTrigger,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Every word needs the centre letter ${controller.puzzle.center} · 4–6 letters · pangrams +6",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    FoundWordsGrid(
                        words = controller.foundWords,
                        accentText = palette.accentText,
                        scoreOf = { HiveEngine.score(it) },
                        emptyHint = "Spell words with ${controller.puzzle.center} and tap Enter — they will collect here.",
                    )
                    Spacer(Modifier.height(26.dp))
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
private fun HiveCluster(
    controller: HiveController,
    palette: ModePalette,
    onTap: (Char) -> Unit,
) {
    val outer = controller.puzzle.outer
    // Six-cell honeycomb: three consonants/letters on the top row, two outer + the centre letter below.
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy((-15).dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            HiveCell(letter = outer[0], center = false, palette = palette, onClick = onTap)
            HiveCell(letter = outer[1], center = false, palette = palette, onClick = onTap)
            HiveCell(letter = outer[2], center = false, palette = palette, onClick = onTap)
        }
        Row(
            modifier = Modifier.padding(start = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            HiveCell(letter = outer[3], center = false, palette = palette, onClick = onTap)
            HiveCell(letter = controller.puzzle.center, center = true, palette = palette, onClick = onTap)
            HiveCell(letter = outer[4], center = false, palette = palette, onClick = onTap)
        }
    }
}

@Composable
private fun HiveCell(letter: Char, center: Boolean, palette: ModePalette, onClick: (Char) -> Unit) {
    val colors = LocalTileColors.current
    val shape = HexagonShape
    Box(
        modifier = Modifier
            .size(width = 64.dp, height = 70.dp)
            .clip(shape)
            .background(if (center) palette.present else colors.surface)
            .border(1.5.dp, if (center) palette.present else colors.border, shape)
            .clickable(role = Role.Button) { onClick(letter) }
            .semantics { contentDescription = "Letter $letter" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter.toString(),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 23.sp),
            color = if (center) palette.onPresent else colors.ink,
        )
    }
}

@Composable
fun ScrambleScreen(state: TilewiseState, controller: ScrambleController) {
    val colors = LocalTileColors.current
    val palette = colors.mode(controller.game.accentMode)
    val sounds = LocalSounds.current
    val haptics = LocalHapticFeedback.current
    val letters = controller.puzzle.letters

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
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${controller.foundWords.size} of ${controller.board.goalCount} words to solve",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp),
                            color = colors.ink,
                        )
                        Spacer(Modifier.height(7.dp))
                        MiniLinearProgress(
                            progress = controller.scoreProgress,
                            color = palette.accent,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "Score ${controller.score} pts · longer words are worth more",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = colors.inkMuted,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "${letters.length} letters",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.5.sp),
                            color = palette.accentText,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        letters.forEach { ch ->
                            val shape = RoundedCornerShape(12.dp)
                            Box(
                                modifier = Modifier
                                    .size(width = 43.dp, height = 46.dp)
                                    .clip(shape)
                                    .background(palette.accentSoft)
                                    .border(1.5.dp, palette.accent.copy(alpha = 0.55f), shape)
                                    .clickable(role = Role.Button) {
                                        controller.tapLetter(ch)
                                        sounds?.play(Sfx.KEY, state.soundEnabled)
                                        if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .semantics { contentDescription = "Letter $ch" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ch.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 21.sp),
                                    color = palette.accentText,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    MiniDraftTiles(
                        draft = controller.draft,
                        length = letters.length,
                        palette = palette,
                        shakeTrigger = controller.shakeTrigger,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tap the letters or use the keyboard · 4–${letters.length} letter words",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    FoundWordsGrid(
                        words = controller.foundWords,
                        accentText = palette.accentText,
                        scoreOf = { ScrambleEngine.score(it) },
                        emptyHint = "Find words using these letters. They will collect here.",
                    )
                    Spacer(Modifier.height(26.dp))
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
private fun FoundWordsGrid(
    words: List<String>,
    accentText: Color,
    scoreOf: (String) -> Int,
    emptyHint: String,
) {
    val colors = LocalTileColors.current
    val sorted = words.sortedWith(compareByDescending<String> { it.length }.thenBy { it })
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Found words",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp),
                color = colors.ink,
            )
            Text(
                text = "${words.size} found",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                color = colors.inkMuted,
            )
        }
        if (sorted.isEmpty()) {
            Text(
                text = emptyHint,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
            )
        } else {
            sorted.chunked(3).forEach { rowWords ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowWords.forEach { word ->
                        val shape = RoundedCornerShape(11.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(shape)
                                .background(colors.surface)
                                .border(1.dp, colors.border, shape)
                                .padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = word,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 0.3.sp),
                                color = colors.ink,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "+${scoreOf(word)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.sp),
                                color = accentText,
                                maxLines = 1,
                            )
                        }
                    }
                    repeat(3 - rowWords.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
