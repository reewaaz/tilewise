package com.reewaaz.tilewise.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tilewise.audio.LocalSounds
import com.reewaaz.tilewise.audio.Sfx
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.GameEngine
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.KeyPress
import com.reewaaz.tilewise.core.LetterMark
import com.reewaaz.tilewise.core.LetterState
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.min

enum class TileKind { EMPTY_FUTURE, CURRENT_EMPTY, TYPED, HINT, EVALUATED }

data class TileVisual(
    val kind: TileKind,
    val letter: Char? = null,
    val mark: LetterMark? = null,
    val isCursor: Boolean = false,
)

@Composable
fun GameScreen(
    state: TilewiseState,
    controller: GameController,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTileColors.current
    val palette = colors.mode(controller.mode)
    val haptics = LocalHapticFeedback.current
    val sounds = LocalSounds.current
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }

    // Staggered tile flip → apply keyboard colours and reveal the result.
    LaunchedEffect(controller.animatingRow) {
        if (controller.animatingRow != null) {
            delay(controller.revealDurationMs())
            controller.completeReveal()
        }
    }
    // Give a winning row a moment to bounce before the result overlay opens.
    LaunchedEffect(controller.pendingResultSheet, controller.animatingRow, controller.completed) {
        if (controller.pendingResultSheet && controller.animatingRow == null && controller.completed) {
            delay(420)
            controller.openResultSheet()
        }
    }
    LaunchedEffect(controller.toast?.id) {
        val current = controller.toast ?: return@LaunchedEffect
        when (current.tone) {
            ToastTone.ERROR -> {
                sounds?.play(Sfx.ERROR, state.soundEnabled)
                if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            ToastTone.HINT -> sounds?.play(Sfx.HINT, state.soundEnabled)
            ToastTone.SUCCESS -> sounds?.play(Sfx.REVEAL, state.soundEnabled)
            ToastTone.INFO -> Unit
        }
        delay(1900)
        controller.clearToast(current.id)
    }
    LaunchedEffect(controller.resultSheetVisible) {
        if (controller.resultSheetVisible) {
            sounds?.play(if (controller.won) Sfx.WIN else Sfx.LOSE, state.soundEnabled)
            if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    LaunchedEffect(controller.mode, controller.puzzleNonce) {
        runCatching { focusRequester.requestFocus() }
    }

    AppBackground(mode = controller.mode, modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (state.showHowTo || controller.resultSheetVisible) return@onPreviewKeyEvent false
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter -> {
                            controller.onKey(KeyPress.Enter)
                            true
                        }
                        Key.Backspace -> {
                            controller.onKey(KeyPress.Backspace)
                            true
                        }
                        else -> {
                            val code = event.utf16CodePoint
                            if (code in 65..90 || code in 97..122) {
                                controller.onKey(KeyPress.Letter(code.toChar().uppercaseChar()))
                                true
                            } else {
                                false
                            }
                        }
                    }
                },
        ) {
            val compact = maxHeight < 700.dp
            val keyboard = keyboardMetrics(compact = compact, scale = state.keyboardScale)
            val keyHeight = keyboard.keyHeight
            val rowGap = keyboard.rowGap
            val trayPadding = keyboard.trayPadding
            val bottomBlockHeight = keyboard.blockHeight

            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                GameTopBar(
                    mode = controller.mode,
                    palette = palette,
                    hintAvailable = !controller.hintUsed && !controller.completed,
                    dailyDot = state.hasUnfinishedDailyToday(),
                    onSwitchGame = { state.openGameSwitcher() },
                    onHint = { controller.useHint() },
                    onInsights = { state.openInsights(InsightsTab.STATS) },
                    onDaily = { state.openDailyHub() },
                    onSettings = { state.openSettings() },
                )
                ModePills(
                    current = controller.mode,
                    onSelect = { state.selectMode(it) },
                )
                Spacer(Modifier.height(2.dp))
                PuzzleCaption(state = state, controller = controller, palette = palette)
                Spacer(Modifier.height(2.dp))

                // Board fills the space between the header and the keyboard block. Tiles size
                // themselves to fit both the available width and height, so every screen fits.
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    val gap = if (maxHeight < 360.dp) 6.dp else 8.dp
                    val length = controller.mode.length
                    val tileWidth = (maxWidth - gap * (length - 1)) / length
                    val tileHeight = (maxHeight - gap * (GameEngine.MAX_GUESSES - 1)) / GameEngine.MAX_GUESSES
                    val tileSize = minOf(tileWidth, tileHeight, 64.dp)

                    key(controller.mode, controller.puzzleNonce) {
                        GameBoard(
                            controller = controller,
                            tileSize = tileSize,
                            gap = gap,
                            palette = palette,
                            assist = state.colorBlindAssist,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    controller.toast?.let { toast ->
                        ToastPill(
                            toast = toast,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 2.dp),
                        )
                    }
                }

                // Fixed-height bottom block: keyboard while playing, completion panel when done.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bottomBlockHeight)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = controller.showCompletionPanel,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
                        label = "keyboard-completion",
                    ) { finished ->
                        if (!finished) {
                            GameKeyboard(
                                keyStates = controller.keyboard,
                                palette = palette,
                                keyHeight = keyHeight,
                                rowGap = rowGap,
                                trayPadding = trayPadding,
                                hapticsEnabled = state.hapticsEnabled,
                                onKey = { key ->
                                    if (key !is KeyPress.Enter) sounds?.play(Sfx.KEY, state.soundEnabled)
                                    controller.onKey(key)
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            CompletionPanel(
                                state = state,
                                controller = controller,
                                palette = palette,
                                onShare = {
                                    shareText(
                                        context,
                                        buildShareText(state, controller),
                                        chooserTitle = "Share your Tilewise result",
                                    )
                                },
                                onSecondary = {
                                    if (controller.isDaily) {
                                        controller.dismissResultSheet()
                                        controller.startFree()
                                    } else {
                                        controller.dismissResultSheet()
                                        state.openInsights(InsightsTab.STATS)
                                    }
                                },
                                onPrimary = {
                                    if (controller.isDaily) {
                                        controller.dismissResultSheet()
                                        state.openDailyHub()
                                    } else {
                                        controller.dismissResultSheet()
                                        controller.startFree()
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
                Spacer(Modifier.navigationBarsPadding().height(6.dp))
            }
        }
    }
}

// ------------------------------------------------------------------- top header

@Composable
private fun GameTopBar(
    mode: GameMode,
    palette: ModePalette,
    hintAvailable: Boolean,
    dailyDot: Boolean,
    onSwitchGame: () -> Unit,
    onHint: () -> Unit,
    onInsights: () -> Unit,
    onDaily: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = LocalTileColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconButton(
            icon = Icons.Outlined.Lightbulb,
            contentDescription = if (hintAvailable) "Use hint" else "Hint used",
            onClick = onHint,
            tint = if (hintAvailable) colors.ink else colors.inkFaint,
            dotColor = if (hintAvailable) palette.accent else null,
        )
        AppIconButton(
            icon = Icons.Outlined.BarChart,
            contentDescription = "Stats, badges and word bank",
            onClick = onInsights,
            tint = colors.ink,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onSwitchGame)
                .semantics { contentDescription = "Switch game" }
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = mode.title,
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
                text = mode.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                ),
                color = colors.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
        AppIconButton(
            icon = Icons.Outlined.CalendarMonth,
            contentDescription = "Daily puzzles",
            onClick = onDaily,
            tint = colors.ink,
            dotColor = if (dailyDot) palette.accent else null,
        )
        AppIconButton(
            icon = Icons.Outlined.Settings,
            contentDescription = "Settings",
            onClick = onSettings,
            tint = colors.ink,
        )
    }
}

@Composable
private fun ModePills(
    current: GameMode,
    onSelect: (GameMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTileColors.current
    val active = colors.mode(current)
    Row(
        modifier = modifier.fillMaxWidth().height(24.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameMode.entries.forEach { mode ->
            val isSelected = mode == current
            val barWidth by animateDpAsState(
                targetValue = if (isSelected) 34.dp else 22.dp,
                animationSpec = tween(220),
                label = "pill-width",
            )
            val barColor by animateColorAsState(
                targetValue = if (isSelected) active.accent else colors.track,
                animationSpec = tween(220),
                label = "pill-color",
            )
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(24.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Tab, onClick = { onSelect(mode) })
                    .semantics {
                        contentDescription = "Switch to ${mode.label} mode"
                        selected = isSelected
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
        }
    }
}

@Composable
private fun PuzzleCaption(state: TilewiseState, controller: GameController, palette: ModePalette) {
    val colors = LocalTileColors.current
    val dailyDate = DailyPuzzle.parseDateKeyOrNull(controller.dateKey)
    val label = if (controller.isDaily && dailyDate != null) {
        "DAILY · ${DailyPuzzle.shortDate(dailyDate)}"
    } else {
        val count = NumberFormat.getIntegerInstance(Locale.US).format(state.repository.answerCount(controller.mode))
        "FREE PLAY · $count WORDS"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(palette.accent),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                letterSpacing = 0.9.sp,
            ),
            color = colors.inkMuted,
            maxLines = 1,
        )
    }
}

@Composable
fun ToastPill(toast: ToastMessage, modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    val container = when (toast.tone) {
        ToastTone.ERROR -> colors.error
        ToastTone.HINT, ToastTone.INFO, ToastTone.SUCCESS -> colors.ink
    }
    val content = when (toast.tone) {
        ToastTone.ERROR -> colors.surface
        ToastTone.HINT, ToastTone.INFO, ToastTone.SUCCESS -> colors.backgroundTop
    }
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .shadow(8.dp, shape)
            .clip(shape)
            .background(container)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = toast.text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
            color = content,
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------------ board

@Composable
private fun GameBoard(
    controller: GameController,
    tileSize: Dp,
    gap: Dp,
    palette: ModePalette,
    assist: Boolean,
    modifier: Modifier = Modifier,
) {
    val guesses = controller.guesses
    val current = if (!controller.completed && controller.animatingRow == null) controller.currentRow() else null
    val length = controller.mode.length

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (row in 0 until GameEngine.MAX_GUESSES) {
            when {
                row < guesses.size -> {
                    val guess = guesses[row]
                    val animate = controller.animatingRow == row
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        guess.marks.forEachIndexed { col, mark ->
                            key(col) {
                                GameTile(
                                    visual = TileVisual(TileKind.EVALUATED, letter = mark.letter, mark = mark),
                                    size = tileSize,
                                    palette = palette,
                                    assist = assist,
                                    animateReveal = animate,
                                    revealDelayMs = col * 85,
                                    celebrate = controller.celebrateRow == row,
                                    colIndex = col,
                                    rowNumber = row + 1,
                                    columnNumber = col + 1,
                                )
                            }
                        }
                    }
                }
                row == guesses.size && current != null -> {
                    ShakeRow(trigger = controller.shakeTrigger, gap = gap) {
                        for (col in 0 until length) {
                            val letter = current.cells[col]
                            val isHint = col == current.hintPos
                            val visual = when {
                                isHint -> TileVisual(TileKind.HINT, letter = letter)
                                letter != null -> TileVisual(TileKind.TYPED, letter = letter)
                                else -> TileVisual(TileKind.CURRENT_EMPTY, isCursor = col == current.cursorPos)
                            }
                            key(col) {
                                GameTile(
                                    visual = visual,
                                    size = tileSize,
                                    palette = palette,
                                    assist = assist,
                                    animateReveal = false,
                                    revealDelayMs = 0,
                                    celebrate = false,
                                    colIndex = col,
                                    rowNumber = row + 1,
                                    columnNumber = col + 1,
                                )
                            }
                        }
                    }
                }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (col in 0 until length) {
                            key(col) {
                                GameTile(
                                    visual = TileVisual(TileKind.EMPTY_FUTURE),
                                    size = tileSize,
                                    palette = palette,
                                    assist = assist,
                                    animateReveal = false,
                                    revealDelayMs = 0,
                                    celebrate = false,
                                    colIndex = col,
                                    rowNumber = row + 1,
                                    columnNumber = col + 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShakeRow(
    trigger: Int,
    gap: Dp,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val offsetX = remember { Animatable(0f) }
    var lastTrigger by remember { mutableIntStateOf(trigger) }
    val amplitude = with(LocalDensity.current) { 11.dp.toPx() }
    LaunchedEffect(trigger) {
        if (trigger != lastTrigger && trigger > 0) {
            lastTrigger = trigger
            offsetX.snapTo(0f)
            offsetX.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 360
                    0f at 0
                    -amplitude at 55
                    amplitude at 115
                    -amplitude * 0.70f at 175
                    amplitude * 0.70f at 235
                    -amplitude * 0.35f at 295
                    0f at 360
                },
            )
        }
    }
    Row(
        modifier = modifier.graphicsLayer { translationX = offsetX.value },
        horizontalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

@Composable
private fun GameTile(
    visual: TileVisual,
    size: Dp,
    palette: ModePalette,
    assist: Boolean,
    animateReveal: Boolean,
    revealDelayMs: Int,
    celebrate: Boolean,
    colIndex: Int,
    rowNumber: Int,
    columnNumber: Int,
) {
    val colors = LocalTileColors.current
    val rotation = remember { Animatable(0f) }
    var evaluatedVisible by remember { mutableStateOf(visual.kind != TileKind.EVALUATED) }
    val bounce = remember { Animatable(0f) }

    LaunchedEffect(animateReveal, visual.kind) {
        if (animateReveal && visual.kind == TileKind.EVALUATED) {
            evaluatedVisible = false
            rotation.snapTo(0f)
            delay(revealDelayMs.toLong())
            rotation.animateTo(90f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
            evaluatedVisible = true
            rotation.snapTo(-90f)
            rotation.animateTo(0f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
        } else {
            evaluatedVisible = true
            rotation.snapTo(0f)
        }
    }

    LaunchedEffect(celebrate) {
        if (celebrate) {
            bounce.snapTo(0f)
            delay(30L + colIndex * 65L)
            bounce.animateTo(-1f, tween(durationMillis = 115, easing = FastOutSlowInEasing))
            bounce.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.36f, stiffness = 260f),
            )
        } else {
            bounce.snapTo(0f)
        }
    }

    val showEvaluated = visual.kind == TileKind.EVALUATED && evaluatedVisible
    val mark = visual.mark
    val background: Color
    val contentColor: Color
    val borderColor: Color
    val borderWidth: Dp
    if (showEvaluated && mark != null) {
        when (mark.state) {
            LetterState.CORRECT -> {
                background = palette.correct
                contentColor = palette.onCorrect
            }
            LetterState.PRESENT -> {
                background = palette.present
                contentColor = palette.onPresent
            }
            LetterState.ABSENT -> {
                background = palette.absent
                contentColor = palette.onAbsent
            }
        }
        borderColor = Color.Transparent
        borderWidth = 0.dp
    } else {
        when (visual.kind) {
            TileKind.EMPTY_FUTURE -> {
                background = colors.tileEmpty
                contentColor = colors.inkFaint
                borderColor = Color.Transparent
                borderWidth = 0.dp
            }
            TileKind.CURRENT_EMPTY -> {
                background = colors.tileTyped
                contentColor = colors.ink
                borderColor = if (visual.isCursor) palette.accent else colors.tileTypedBorder.copy(alpha = 0.72f)
                borderWidth = if (visual.isCursor) 2.2.dp else 1.4.dp
            }
            TileKind.TYPED -> {
                background = colors.tileTyped
                contentColor = colors.ink
                borderColor = colors.tileTypedBorder
                borderWidth = 1.8.dp
            }
            TileKind.HINT -> {
                background = palette.accentSoft
                contentColor = colors.ink
                borderColor = palette.accent
                borderWidth = 2.dp
            }
            TileKind.EVALUATED -> {
                // Only visible for a frame before/after the flip animation starts.
                background = colors.tileTyped
                contentColor = colors.ink
                borderColor = colors.tileTypedBorder
                borderWidth = 1.8.dp
            }
        }
    }

    val corner = (size.value * 0.23f).coerceIn(10f, 16f).dp
    val shape = RoundedCornerShape(corner)
    val letter = visual.letter ?: mark?.letter
    val fontSize = (size.value * 0.42f).coerceIn(19f, 30f).sp
    val tilePx = with(LocalDensity.current) { size.toPx() }

    val description = when {
        visual.kind == TileKind.EMPTY_FUTURE -> "Empty tile, row $rowNumber column $columnNumber"
        visual.kind == TileKind.HINT -> "${letter ?: '?'}, hint letter, row $rowNumber column $columnNumber"
        visual.kind == TileKind.CURRENT_EMPTY ->
            if (visual.isCursor) "Current cell, row $rowNumber column $columnNumber" else "Empty cell, row $rowNumber column $columnNumber"
        visual.kind == TileKind.EVALUATED && mark != null -> {
            val stateText = when (mark.state) {
                LetterState.CORRECT -> "correct"
                LetterState.PRESENT -> "in the word, wrong spot"
                LetterState.ABSENT -> "not in the word"
            }
            "${mark.letter}, $stateText"
        }
        else -> "${letter ?: '?'}, not submitted"
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                rotationX = rotation.value
                cameraDistance = 14f * density
                translationY = bounce.value * tilePx * 0.11f
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(background)
                .then(if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (letter != null) {
                Text(
                    text = letter.toString(),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = Figtree,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = fontSize,
                        lineHeight = (fontSize.value * 1.05f).sp,
                    ),
                    color = contentColor,
                    maxLines = 1,
                )
            }
            if (visual.kind == TileKind.HINT) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    tint = palette.accentText,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .size((size.value * 0.19f).coerceIn(10f, 13f).dp),
                )
            }
            if (showEvaluated && assist && mark != null) {
                StateMarker(
                    state = mark.state,
                    color = contentColor.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(9.dp),
                )
            }
        }
    }
}

/** Tiny shape markers (tick / diamond / dash) for the colour-blind assist setting. */
@Composable
private fun StateMarker(state: LetterState, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.20f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (state) {
            LetterState.CORRECT -> {
                val path = Path().apply {
                    moveTo(w * 0.08f, h * 0.54f)
                    lineTo(w * 0.40f, h * 0.84f)
                    lineTo(w * 0.94f, h * 0.18f)
                }
                drawPath(path, color, style = stroke)
            }
            LetterState.PRESENT -> {
                val path = Path().apply {
                    moveTo(w * 0.50f, h * 0.06f)
                    lineTo(w * 0.94f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.94f)
                    lineTo(w * 0.06f, h * 0.50f)
                    close()
                }
                drawPath(path, color, style = stroke)
            }
            LetterState.ABSENT -> drawLine(
                color = color,
                start = Offset(w * 0.08f, h * 0.50f),
                end = Offset(w * 0.92f, h * 0.50f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
        }
    }
}

// --------------------------------------------------------------------- keyboard

@Composable
fun GameKeyboard(
    keyStates: Map<Char, LetterState>,
    palette: ModePalette,
    keyHeight: Dp,
    rowGap: Dp,
    trayPadding: Dp,
    hapticsEnabled: Boolean,
    onKey: (KeyPress) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTileColors.current
    val trayShape = RoundedCornerShape(24.dp)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .clip(trayShape)
                .background(colors.keyboardTray)
                .border(1.dp, colors.border.copy(alpha = 0.75f), trayShape)
                .padding(horizontal = 7.dp, vertical = trayPadding),
        ) {
            val gap = 5.dp
            val unit = (maxWidth - gap * 9) / 10
            val fontSize = (unit.value * 0.43f).coerceIn(13.5f, 16.5f).sp
            Column(verticalArrangement = Arrangement.spacedBy(rowGap)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    "QWERTYUIOP".forEach { ch ->
                        KeyCap(
                            letter = ch,
                            state = keyStates[ch],
                            width = unit,
                            height = keyHeight,
                            palette = palette,
                            fontSize = fontSize,
                            hapticsEnabled = hapticsEnabled,
                            onKey = onKey,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = (unit + gap) / 2),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    "ASDFGHJKL".forEach { ch ->
                        KeyCap(
                            letter = ch,
                            state = keyStates[ch],
                            width = unit,
                            height = keyHeight,
                            palette = palette,
                            fontSize = fontSize,
                            hapticsEnabled = hapticsEnabled,
                            onKey = onKey,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    EnterKey(
                        width = unit * 1.56f,
                        height = keyHeight,
                        palette = palette,
                        hapticsEnabled = hapticsEnabled,
                        onKey = onKey,
                    )
                    "ZXCVBNM".forEach { ch ->
                        KeyCap(
                            letter = ch,
                            state = keyStates[ch],
                            width = unit,
                            height = keyHeight,
                            palette = palette,
                            fontSize = fontSize,
                            hapticsEnabled = hapticsEnabled,
                            onKey = onKey,
                        )
                    }
                    BackspaceKey(
                        width = unit * 1.44f,
                        height = keyHeight,
                        hapticsEnabled = hapticsEnabled,
                        onKey = onKey,
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyCap(
    letter: Char,
    state: LetterState?,
    width: Dp,
    height: Dp,
    palette: ModePalette,
    fontSize: TextUnit,
    hapticsEnabled: Boolean,
    onKey: (KeyPress) -> Unit,
) {
    val colors = LocalTileColors.current
    val haptics = LocalHapticFeedback.current
    val background = when (state) {
        LetterState.CORRECT -> palette.correct
        LetterState.PRESENT -> palette.present
        LetterState.ABSENT -> palette.absent
        null -> colors.keyBg
    }
    val contentColor = when (state) {
        LetterState.CORRECT -> palette.onCorrect
        LetterState.PRESENT -> palette.onPresent
        LetterState.ABSENT -> palette.onAbsent
        null -> colors.keyText
    }
    val borderColor = if (state == null) colors.keyBorder else Color.Transparent
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(90), label = "key-scale")
    val shape = RoundedCornerShape(9.dp)

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onKey(KeyPress.Letter(letter))
                },
            )
            .semantics { contentDescription = "Key $letter" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter.toString(),
            color = contentColor,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = Figtree,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = (fontSize.value * 1.1f).sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun EnterKey(
    width: Dp,
    height: Dp,
    palette: ModePalette,
    hapticsEnabled: Boolean,
    onKey: (KeyPress) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(90), label = "enter-scale")
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(palette.enter)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onKey(KeyPress.Enter)
                },
            )
            .semantics { contentDescription = "Enter guess" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "ENTER",
            color = palette.onEnter,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = Figtree,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.5.sp,
                letterSpacing = 0.25.sp,
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun BackspaceKey(
    width: Dp,
    height: Dp,
    hapticsEnabled: Boolean,
    onKey: (KeyPress) -> Unit,
) {
    val colors = LocalTileColors.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(90), label = "backspace-scale")
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(colors.keyBg)
            .border(1.dp, colors.keyBorder, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onKey(KeyPress.Backspace)
                },
            )
            .semantics { contentDescription = "Delete letter" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.Backspace,
            contentDescription = null,
            tint = colors.keyText,
            modifier = Modifier.size(20.dp),
        )
    }
}

// ------------------------------------------------------------- completion panel

@Composable
private fun CompletionPanel(
    state: TilewiseState,
    controller: GameController,
    palette: ModePalette,
    onShare: () -> Unit,
    onSecondary: () -> Unit,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTileColors.current
    val guessCount = controller.guesses.size
    val title = if (controller.won) winTitle(guessCount) else "The word was ${controller.answer}"
    val subtitle = when {
        controller.won && controller.hintUsed -> "Solved in $guessCount of 6 · hint used"
        controller.won -> "Solved in $guessCount of 6 guesses"
        else -> "Out of guesses — better luck next word"
    }
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (controller.won) Icons.Outlined.EmojiEvents else Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accentText,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                        ),
                        color = colors.ink,
                        maxLines = 1,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp),
                        color = colors.inkMuted,
                        maxLines = 1,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SquareIconButton(
                    icon = Icons.Outlined.Share,
                    contentDescription = "Share result",
                    onClick = onShare,
                    size = 44.dp,
                    container = colors.surfaceMuted,
                    borderColor = colors.border,
                )
                OutlinedPillButton(
                    text = if (controller.isDaily) "Free play" else "Stats",
                    onClick = onSecondary,
                    modifier = Modifier.weight(1f),
                    height = 44.dp,
                    container = colors.surface,
                )
                FilledPillButton(
                    text = if (controller.isDaily) "Daily hub" else "Next word",
                    onClick = onPrimary,
                    modifier = Modifier.weight(1.18f),
                    height = 44.dp,
                    container = palette.accent,
                    contentColor = palette.onAccent,
                )
            }
        }
    }
}
