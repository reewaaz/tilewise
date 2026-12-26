package com.reewaaz.tilewise.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Stairs
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.reewaaz.tilewise.audio.LocalSounds
import com.reewaaz.tilewise.audio.Sfx
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.MiniResult
import kotlinx.coroutines.delay

fun miniGameIcon(game: MiniGame): ImageVector = when (game) {
    MiniGame.HIVE -> Icons.Outlined.Hexagon
    MiniGame.SCRAMBLE -> Icons.Outlined.Shuffle
    MiniGame.LADDER -> Icons.Outlined.Stairs
    MiniGame.GROUPS -> Icons.Outlined.Category
    MiniGame.SWAP -> Icons.Outlined.SwapHoriz
}

/** Shared header for the five extra puzzles: back + hint on the left, title switcher, daily + settings. */
@Composable
private fun MiniTopBar(state: TilewiseState, controller: MiniController, palette: ModePalette) {
    val colors = LocalTileColors.current
    val hintAvailable = !controller.hintUsed && !controller.completed
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back to Word Guess",
            onClick = { state.goBack() },
            tint = colors.ink,
        )
        AppIconButton(
            icon = Icons.Outlined.Lightbulb,
            contentDescription = if (hintAvailable) "Use hint" else "Hint used",
            onClick = { controller.useHint() },
            tint = if (hintAvailable) colors.ink else colors.inkFaint,
            dotColor = if (hintAvailable) palette.accent else null,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) { state.openGameSwitcher() }
                .semantics { contentDescription = "Switch game" }
                .padding(vertical = 4.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = controller.game.title.uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        letterSpacing = 0.5.sp,
                    ),
                    color = colors.ink,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = controller.game.tagline,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp),
                color = colors.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
        AppIconButton(
            icon = Icons.Outlined.CalendarMonth,
            contentDescription = "Puzzle of the Day",
            onClick = { state.openDailyHub() },
            tint = colors.ink,
            dotColor = if (state.hasUnfinishedDailyToday()) palette.accent else null,
        )
        AppIconButton(
            icon = Icons.Outlined.Settings,
            contentDescription = "Settings",
            onClick = { state.openSettings() },
            tint = colors.ink,
        )
    }
}

/**
 * Shared frame for mini games: header, content area, optional bottom bar (keyboard or actions),
 * toast sound handling and the result overlay. Underlying semantics are hidden while an overlay
 * is open so screen readers and UI tests only see the active dialog.
 */
@Composable
fun MiniGameScaffold(
    state: TilewiseState,
    controller: MiniController,
    modifier: Modifier = Modifier,
    bottomBar: (@Composable (KeyboardMetrics) -> Unit)? = null,
    content: @Composable BoxScope.(KeyboardMetrics) -> Unit,
) {
    val colors = LocalTileColors.current
    val mode = controller.game.accentMode
    val palette = colors.mode(mode)
    val sounds = LocalSounds.current
    val haptics = LocalHapticFeedback.current

    BackHandler(enabled = !controller.resultSheetVisible) { state.goBack() }

    LaunchedEffect(controller.toast?.id) {
        val toast = controller.toast ?: return@LaunchedEffect
        when (toast.tone) {
            ToastTone.ERROR -> {
                sounds?.play(Sfx.ERROR, state.soundEnabled)
                if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            ToastTone.HINT -> sounds?.play(Sfx.HINT, state.soundEnabled)
            ToastTone.SUCCESS -> sounds?.play(Sfx.REVEAL, state.soundEnabled)
            ToastTone.INFO -> Unit
        }
        delay(2100)
        controller.clearToast(toast.id)
    }
    LaunchedEffect(controller.resultSheetVisible) {
        if (controller.resultSheetVisible) {
            val result = controller.result
            sounds?.play(if (result?.won == true) Sfx.WIN else Sfx.LOSE, state.soundEnabled)
            if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AppBackground(
            mode = mode,
            modifier = if (controller.resultSheetVisible) Modifier.clearAndSetSemantics {} else Modifier,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val compact = maxHeight < 700.dp
                val metrics = keyboardMetrics(compact = compact, scale = state.keyboardScale)
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    MiniTopBar(state = state, controller = controller, palette = palette)
                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        content(metrics)
                    }
                    if (bottomBar != null) bottomBar(metrics)
                    Spacer(Modifier.navigationBarsPadding().height(6.dp))
                }
            }
        }
        if (controller.resultSheetVisible) {
            MiniResultOverlay(state = state, controller = controller)
        }
    }
}

@Composable
fun MiniToast(controller: MiniController, modifier: Modifier = Modifier) {
    controller.toast?.let { toast ->
        ToastPill(toast = toast, modifier = modifier)
    }
}

@Composable
fun MiniLinearProgress(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = LocalTileColors.current.track,
    height: Dp = 7.dp,
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(trackColor),
    ) {
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(height)
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
        }
    }
}

/** Editable letter slots shared by Hive, Scramble and Ladder, with an error shake. */
@Composable
fun MiniDraftTiles(
    draft: String,
    length: Int,
    palette: ModePalette,
    shakeTrigger: Int,
    modifier: Modifier = Modifier,
    tileWidth: Dp = if (length >= 6) 34.dp else 38.dp,
    tileHeight: Dp = 42.dp,
) {
    val colors = LocalTileColors.current
    val offsetX = remember { Animatable(0f) }
    var lastTrigger by remember { mutableIntStateOf(shakeTrigger) }
    val amplitude = with(LocalDensity.current) { 9.dp.toPx() }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger != lastTrigger && shakeTrigger > 0) {
            lastTrigger = shakeTrigger
            offsetX.snapTo(0f)
            offsetX.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 340
                    0f at 0
                    -amplitude at 55
                    amplitude at 115
                    -amplitude * 0.65f at 175
                    amplitude * 0.65f at 235
                    0f at 340
                },
            )
        }
    }
    Row(
        modifier = modifier.graphicsLayer { translationX = offsetX.value },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 0 until length) {
            val filled = index < draft.length
            val active = index == draft.length
            val shape = RoundedCornerShape(11.dp)
            Box(
                modifier = Modifier
                    .size(width = tileWidth, height = tileHeight)
                    .clip(shape)
                    .background(if (filled) colors.surface else colors.surfaceMuted.copy(alpha = 0.55f))
                    .border(
                        width = if (active) 2.dp else if (filled) 1.4.dp else 1.dp,
                        color = if (active) palette.accent else if (filled) colors.tileTypedBorder else colors.border.copy(alpha = 0.65f),
                        shape = shape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (filled) {
                    Text(
                        text = draft[index].toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
                        color = colors.ink,
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------- result overlays

private fun resultTitle(controller: MiniController): String {
    val result = controller.result ?: return ""
    if (!result.won) {
        return when (controller.game) {
            MiniGame.GROUPS -> "Out of tries"
            MiniGame.SWAP -> "Out of swaps"
            else -> "So close!"
        }
    }
    return when (controller.game) {
        MiniGame.HIVE -> "Hive solved!"
        MiniGame.SCRAMBLE -> "Scramble solved!"
        MiniGame.LADDER -> "Ladder complete!"
        MiniGame.GROUPS -> "All grouped!"
        MiniGame.SWAP -> "Wheel complete!"
    }
}

private fun movesLabel(game: MiniGame): String = when (game) {
    MiniGame.HIVE, MiniGame.SCRAMBLE -> "Words found"
    MiniGame.LADDER -> "Steps"
    MiniGame.GROUPS -> "Mistakes"
    MiniGame.SWAP -> "Swaps"
}

private fun movesCaption(game: MiniGame): String = when (game) {
    MiniGame.HIVE, MiniGame.SCRAMBLE -> "found"
    MiniGame.LADDER -> "climbed"
    MiniGame.GROUPS -> "made"
    MiniGame.SWAP -> "used"
}

fun buildMiniShareText(controller: MiniController): String {
    val result = controller.result ?: return ""
    val date = DailyPuzzle.parseDateKeyOrNull(result.dateKey)
    val header = if (controller.isDaily && date != null) {
        "Tilewise Daily · ${controller.game.title} · ${DailyPuzzle.shortDate(date)}"
    } else {
        "Tilewise · ${controller.game.title}"
    }
    val outcome = if (result.won) "Solved" else "Finished"
    return "$header\n$outcome · ${result.summary}" +
        (if (result.hintUsed) " · hint used" else "") +
        "\n\nPlay Tilewise: $REPO_URL"
}

@Composable
private fun MiniResultOverlay(state: TilewiseState, controller: MiniController) {
    val colors = LocalTileColors.current
    val palette = colors.mode(controller.game.accentMode)
    val context = LocalContext.current
    val result = controller.result ?: return

    ModalOverlay(onDismiss = { controller.dismissResultSheet() }) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(58.dp)
                .clip(CircleShape)
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (result.won) Icons.Outlined.EmojiEvents else Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = palette.accentText,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = resultTitle(controller),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
            color = colors.ink,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = result.summary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiniTag(
                text = "${controller.game.title.uppercase()} · ${if (controller.isDaily) "DAILY" else "FREE PLAY"}",
                container = palette.accentSoft,
                content = palette.accentText,
            )
            if (result.hintUsed) {
                Spacer(Modifier.width(6.dp))
                MiniTag(text = "HINT USED", container = colors.surfaceMuted, content = colors.inkMuted)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiniStat(title = "Score", value = "${result.score}", caption = if (result.won) "well played" else "next time", modifier = Modifier.weight(1f))
            MiniStat(title = movesLabel(controller.game), value = "${result.moves}", caption = movesCaption(controller.game), modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SquareIconButton(
                icon = Icons.Outlined.Share,
                contentDescription = "Share result",
                onClick = { shareText(context, buildMiniShareText(controller), chooserTitle = "Share your Tilewise result") },
                size = 48.dp,
                container = colors.surfaceMuted,
                borderColor = colors.border,
            )
            if (controller.canKeepPlaying && result.won) {
                OutlinedPillButton(
                    text = "Keep playing",
                    onClick = { controller.dismissResultSheet() },
                    modifier = Modifier.weight(1f),
                    height = 48.dp,
                )
            }
            FilledPillButton(
                text = if (controller.isDaily) "Puzzle of the Day" else "Next puzzle",
                onClick = {
                    if (controller.isDaily) {
                        controller.dismissResultSheet()
                        state.openDailyHub()
                    } else {
                        controller.dismissResultSheet()
                        controller.startFree()
                    }
                },
                modifier = Modifier.weight(if (controller.canKeepPlaying && result.won) 1.25f else 1.6f),
                height = 48.dp,
                container = palette.accent,
                contentColor = palette.onAccent,
            )
        }
    }
}

/** Shown in the Daily hub when tapping a puzzle that was already completed earlier. */
@Composable
fun MiniDailyResultNoticeOverlay(state: TilewiseState, result: MiniResult) {
    val colors = LocalTileColors.current
    val palette = colors.mode(result.game.accentMode)
    ModalOverlay(onDismiss = { state.dismissDailyResultNotice() }) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(54.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = miniGameIcon(result.game),
                contentDescription = null,
                tint = palette.accentText,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (result.won) "Already solved today!" else "Finished for today",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.ink,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = "${result.game.title} · ${result.summary}" + if (result.hintUsed) " · hint used" else "",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "A new daily puzzle arrives at midnight. Want another round now?",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedPillButton(
                text = "Close",
                onClick = { state.dismissDailyResultNotice() },
                modifier = Modifier.weight(1f),
                height = 48.dp,
            )
            FilledPillButton(
                text = "Free play",
                onClick = {
                    state.dismissDailyResultNotice()
                    state.playMiniFree(result.game)
                },
                modifier = Modifier.weight(1.2f),
                height = 48.dp,
                container = palette.accent,
                contentColor = palette.onAccent,
            )
        }
    }
}

@Composable
private fun MiniTag(text: String, container: Color, content: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp, fontSize = 10.sp),
            color = content,
            maxLines = 1,
        )
    }
}

@Composable
private fun MiniStat(title: String, value: String, caption: String, modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceMuted)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 0.4.sp),
            color = colors.inkMuted,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp),
            color = colors.ink,
            maxLines = 1,
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
            color = colors.inkMuted,
            maxLines = 1,
        )
    }
}
