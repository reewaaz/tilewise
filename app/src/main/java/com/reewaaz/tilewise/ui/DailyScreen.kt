package com.reewaaz.tilewise.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.DailyResult
import com.reewaaz.tilewise.core.DailyResults
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.MiniResult
import com.reewaaz.tilewise.core.WordOfTheDay
import com.reewaaz.tilewise.core.wordOfTheDay
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DailyScreen(state: TilewiseState, modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    val context = LocalContext.current
    val today = state.today
    val todayKey = DailyPuzzle.dateKey(today)
    val results = state.dailyResults[todayKey] ?: emptyMap()
    val miniResults = state.miniDailyResults[todayKey] ?: emptyMap()
    val miniSolvedDays = remember(state.miniDailyResults) { state.miniSolvedDates() }
    val solvedToday = state.solvedTodayCount()
    val playedToday = state.playedTodayCount()
    val streak = state.dailyStreak()
    val bestStreak = state.bestDailyStreak()
    val word = remember(today) { wordOfTheDay(today, state.repository) }
    val notice = state.dailyResultNotice

    BackHandler(enabled = notice == null) { state.goBack() }

    Box(modifier = modifier.fillMaxSize()) {
        AppBackground(
            mode = null,
            modifier = if (notice != null) Modifier.clearAndSetSemantics {} else Modifier,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                SubScreenTopBar(title = "Puzzle of the Day", onBack = { state.goBack() })
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    DailyHeroCard(
                        today = today,
                        results = results,
                        miniResults = miniResults,
                        solvedToday = solvedToday,
                        playedToday = playedToday,
                        streak = streak,
                        bestStreak = bestStreak,
                    )
                    Spacer(Modifier.height(14.dp))

                    WordOfTheDayCard(
                        word = word,
                        today = today,
                        onShare = {
                            shareText(
                                context,
                                buildWordOfDayShare(word, today),
                                chooserTitle = "Share the Word of the Day",
                            )
                        },
                    )
                    Spacer(Modifier.height(16.dp))

                    HubSectionHeader(title = "Word Guess · daily", count = "3 puzzles")
                    Spacer(Modifier.height(7.dp))
                    GameMode.entries.forEach { mode ->
                        val result = results[mode]
                        val inProgress = state.controllers[mode]
                            ?.takeIf { it.isDaily && !it.completed && it.dateKey == todayKey }
                            ?.guesses?.size
                        val answer = if (result != null && !result.won) {
                            DailyPuzzle.answerFor(today, mode, state.repository.answers(mode.length))
                        } else {
                            null
                        }
                        DailyModeCard(
                            mode = mode,
                            result = result,
                            inProgressGuesses = inProgress,
                            missedAnswer = answer,
                            onClick = { state.openDaily(mode, today) },
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    Spacer(Modifier.height(4.dp))
                    HubSectionHeader(title = "More puzzles · daily", count = "5 puzzles")
                    Spacer(Modifier.height(7.dp))
                    MiniGame.entries.toList().chunked(2).forEach { rowGames ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowGames.forEach { game ->
                                val live = state.miniControllers[game]
                                    ?.takeIf { it.isDaily && it.dateKey == todayKey && !it.completed }
                                DailyMiniCard(
                                    game = game,
                                    result = miniResults[game],
                                    inProgress = live != null,
                                    onClick = { state.openMiniDaily(game, today) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowGames.size == 1) Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    Spacer(Modifier.height(8.dp))
                    MonthCalendarCard(today = today, dailyResults = state.dailyResults, miniSolvedDays = miniSolvedDays)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Eight daily puzzles follow your device's local date and reset at midnight. The calendar marks today with a ring and tints every day with a solved puzzle; the dots show which Word Guess modes and extra puzzles were solved.",
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                        color = colors.inkFaint,
                    )
                    Spacer(Modifier.height(22.dp))
                }
            }
        }
        if (notice != null) {
            MiniDailyResultNoticeOverlay(state = state, result = notice)
        }
    }
}

private fun buildWordOfDayShare(word: WordOfTheDay, date: LocalDate): String = buildString {
    append("Tilewise Word of the Day · ").append(DailyPuzzle.shortDate(date)).append('\n')
    append(word.word).append(" · ").append(word.mode.length).append(" letters\n")
    word.definition?.let { append(it.partOfSpeech).append(" · ").append(it.definition).append('\n') }
    append("\nPlay Tilewise: ").append(REPO_URL)
}

@Composable
private fun HubSectionHeader(title: String, count: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionLabel(text = title, modifier = Modifier.weight(1f))
        Text(
            text = count,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
            color = LocalTileColors.current.inkMuted,
        )
    }
}

@Composable
private fun DailyHeroCard(
    today: LocalDate,
    results: Map<GameMode, DailyResult>,
    miniResults: Map<MiniGame, MiniResult>,
    solvedToday: Int,
    playedToday: Int,
    streak: Int,
    bestStreak: Int,
) {
    val colors = LocalTileColors.current
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(text = "Puzzle of the Day", color = colors.brandText)
                Spacer(Modifier.height(5.dp))
                Text(
                    text = DailyPuzzle.prettyDate(today),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        lineHeight = 27.sp,
                    ),
                    color = colors.ink,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "Eight puzzles. One daily ritual. Same for everyone.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = colors.inkMuted,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(colors.streakSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.streakAccent,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "$streak",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 19.sp),
                    color = colors.ink,
                )
                Text(
                    text = "day streak",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                    color = colors.inkMuted,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            GameMode.entries.forEach { mode ->
                val result = results[mode]
                val barColor = when {
                    result?.won == true -> colors.mode(mode).accent
                    result != null -> colors.inkFaint
                    else -> colors.track
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
            Spacer(Modifier.width(3.dp))
            MiniGame.entries.forEach { game ->
                val result = miniResults[game]
                val barColor = when {
                    result?.won == true -> colors.mode(game.accentMode).accent
                    result != null -> colors.inkFaint
                    else -> colors.track
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$playedToday of 8 played" + if (solvedToday > 0) " · $solvedToday solved" else "",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
                color = colors.inkMuted,
            )
            Text(
                text = if (bestStreak > 0) "Best: $bestStreak ${if (bestStreak == 1) "day" else "days"}" else "Solve one to start a streak",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
                color = colors.inkMuted,
            )
        }
    }
}

@Composable
private fun WordOfTheDayCard(word: WordOfTheDay, today: LocalDate, onShare: () -> Unit) {
    val colors = LocalTileColors.current
    val palette = colors.mode(word.mode)
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(text = "Word of the Day", color = palette.accentText)
                Spacer(Modifier.height(5.dp))
                Text(
                    text = word.word,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 31.sp,
                        letterSpacing = 2.sp,
                    ),
                    color = colors.ink,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "${word.mode.length} LETTERS · ${word.mode.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.6.sp),
                            color = palette.accentText,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = DailyPuzzle.shortDate(today),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 0.5.sp),
                        color = colors.inkFaint,
                    )
                }
            }
            SquareIconButton(
                icon = Icons.Outlined.Share,
                contentDescription = "Share Word of the Day",
                onClick = onShare,
                size = 38.dp,
                container = colors.surfaceMuted,
                borderColor = colors.border,
            )
        }
        Spacer(Modifier.height(12.dp))
        val definition = word.definition
        if (definition != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceMuted)
                    .padding(horizontal = 15.dp, vertical = 12.dp),
            ) {
                Text(
                    text = definition.partOfSpeech.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 0.9.sp),
                    color = palette.accentText,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = definition.definition,
                    style = TextStyle(
                        fontFamily = InstrumentSerif,
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                    ),
                    color = colors.ink,
                )
            }
        } else {
            Text(
                text = "A six-letter word picked fresh for today. Look it up in the Word bank for more.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = colors.inkMuted,
            )
        }
    }
}

@Composable
private fun DailyMiniCard(
    game: MiniGame,
    result: MiniResult?,
    inProgress: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTileColors.current
    val palette = colors.mode(game.accentMode)
    val status = when {
        result?.won == true -> "Solved · ${result.score} pts"
        result != null -> when (game) {
            MiniGame.GROUPS -> "Out of tries"
            MiniGame.SWAP -> "Out of swaps"
            else -> "Finished"
        }
        inProgress -> "In progress"
        else -> "Not started yet"
    }
    SoftCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        borderColor = if (result?.won == true) palette.accent.copy(alpha = 0.40f) else colors.border,
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 11.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = miniGameIcon(game),
                    contentDescription = null,
                    tint = palette.accentText,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 14.sp),
                    color = colors.ink,
                    maxLines = 1,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                    ),
                    color = if (result?.won == true || inProgress) palette.accentText else colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(3.dp))
            Icon(
                imageVector = if (result?.won == true) Icons.Outlined.Check else Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = if (result?.won == true) palette.accentText else colors.inkFaint,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun DailyModeCard(
    mode: GameMode,
    result: DailyResult?,
    inProgressGuesses: Int?,
    missedAnswer: String?,
    onClick: () -> Unit,
) {
    val colors = LocalTileColors.current
    val palette = colors.mode(mode)
    val status: String
    val statusColor: Color
    when {
        result != null && result.won -> {
            status = "Solved in ${result.guessCount} ${if (result.guessCount == 1) "guess" else "guesses"}" +
                if (result.hintUsed) " · hint used" else ""
            statusColor = palette.accentText
        }
        result != null -> {
            status = "Missed · the word was ${missedAnswer ?: "hidden"}"
            statusColor = colors.inkMuted
        }
        inProgressGuesses != null -> {
            status = "In progress · $inProgressGuesses ${if (inProgressGuesses == 1) "guess" else "guesses"} used"
            statusColor = palette.accentText
        }
        else -> {
            status = "Not started yet"
            statusColor = colors.inkMuted
        }
    }

    SoftCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Daily ${mode.label} · ${mode.length} letters" },
        shape = RoundedCornerShape(22.dp),
        borderColor = if (result?.won == true) palette.accent.copy(alpha = 0.40f) else colors.border,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(palette.correct),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = mode.length.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp),
                    color = palette.onCorrect,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.5.sp),
                        color = colors.ink,
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "${mode.length} letters",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                        color = colors.inkMuted,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 12.5.sp),
                    color = statusColor,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when {
                        result?.won == true -> Icons.Outlined.Check
                        result != null -> Icons.Outlined.ChevronRight
                        else -> Icons.Outlined.PlayArrow
                    },
                    contentDescription = null,
                    tint = palette.accentText,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun MonthCalendarCard(today: LocalDate, dailyResults: DailyResults, miniSolvedDays: Set<LocalDate>) {
    val colors = LocalTileColors.current
    val month = YearMonth.from(today)
    val firstDay = month.atDay(1)
    val daysInMonth = month.lengthOfMonth()
    val leadingBlanks = firstDay.dayOfWeek.value - 1 // Monday-first grid
    val totalCells = leadingBlanks + daysInMonth
    val weeks = (totalCells + 6) / 7
    val monthTitle = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH).format(firstDay)
    val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")

    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = monthTitle,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                color = colors.ink,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(colors.brandAccent))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Puzzle solved",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp),
                    color = colors.inkMuted,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 0.3.sp),
                    color = colors.inkFaint,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        for (week in 0 until weeks) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val cellIndex = week * 7 + col
                    val dayNumber = cellIndex - leadingBlanks + 1
                    if (dayNumber !in 1..daysInMonth) {
                        Spacer(Modifier.weight(1f).height(46.dp))
                    } else {
                        val date = month.atDay(dayNumber)
                        CalendarDayCell(
                            date = date,
                            today = today,
                            dailyResults = dailyResults,
                            miniSolved = date in miniSolvedDays,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GameMode.entries.forEachIndexed { index, mode ->
                if (index > 0) Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(colors.mode(mode).accent),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 9.5.sp, letterSpacing = 0.1.sp),
                    color = colors.inkMuted,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(colors.brandAccent),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "More",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 9.5.sp, letterSpacing = 0.1.sp),
                color = colors.inkMuted,
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    today: LocalDate,
    dailyResults: DailyResults,
    miniSolved: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTileColors.current
    val dateKey = date.toString()
    val dayResults = dailyResults[dateKey] ?: emptyMap()
    val solvedAny = dayResults.values.any { it.won } || miniSolved
    val isToday = date == today
    val isFuture = date.isAfter(today)
    val textColor = when {
        isFuture -> colors.inkFaint.copy(alpha = 0.55f)
        solvedAny || isToday -> colors.ink
        else -> colors.inkMuted
    }
    val circleShape = CircleShape
    Column(
        modifier = modifier.height(46.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(31.dp)
                .clip(circleShape)
                .background(if (solvedAny) colors.brandSoft else Color.Transparent)
                .then(
                    when {
                        isToday && solvedAny -> Modifier.border(1.5.dp, colors.brandAccent, circleShape)
                        isToday -> Modifier.border(1.5.dp, colors.ink, circleShape)
                        else -> Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (solvedAny || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                    fontSize = 12.5.sp,
                ),
                color = textColor,
            )
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
        ) {
            GameMode.entries.forEach { mode ->
                val result = dayResults[mode]
                val dotColor = when {
                    result == null -> Color.Transparent
                    result.won -> colors.mode(mode).accent
                    else -> colors.inkFaint.copy(alpha = 0.60f)
                }
                Box(
                    modifier = Modifier
                        .size(3.5.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
            Box(
                modifier = Modifier
                    .size(3.5.dp)
                    .clip(CircleShape)
                    .background(if (miniSolved) colors.brandAccent else Color.Transparent),
            )
        }
    }
}
