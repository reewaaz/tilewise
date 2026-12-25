package com.reewaaz.tilewise.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tilewise.core.DailyMetrics
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.DailyResult
import com.reewaaz.tilewise.core.DailyResults
import com.reewaaz.tilewise.core.GameMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DailyScreen(state: TilewiseState, modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    val today = state.today
    val todayKey = DailyPuzzle.dateKey(today)
    val results = state.dailyResults[todayKey] ?: emptyMap()
    val solvedToday = GameMode.entries.count { results[it]?.won == true }
    val playedToday = GameMode.entries.count { results[it] != null }
    val streak = DailyMetrics.currentStreak(state.dailyResults, today)
    val bestStreak = DailyMetrics.bestStreak(state.dailyResults)

    BackHandler { state.goBack() }
    AppBackground(mode = null, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            SubScreenTopBar(title = "Daily", onBack = { state.goBack() })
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
                    solvedToday = solvedToday,
                    playedToday = playedToday,
                    streak = streak,
                    bestStreak = bestStreak,
                )
                Spacer(Modifier.height(16.dp))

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

                Spacer(Modifier.height(6.dp))
                MonthCalendarCard(today = today, dailyResults = state.dailyResults)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Daily puzzles follow your device's local date and reset at midnight. The calendar marks today with a ring; the three dots below a date show which modes were played.",
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                    color = colors.inkFaint,
                )
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun DailyHeroCard(
    today: LocalDate,
    results: Map<GameMode, DailyResult>,
    solvedToday: Int,
    playedToday: Int,
    streak: Int,
    bestStreak: Int,
) {
    val colors = LocalTileColors.current
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(text = "Today's puzzles", color = colors.brandText)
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
                    text = "Same three words for everyone, every day.",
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
            horizontalArrangement = Arrangement.spacedBy(7.dp),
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
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$playedToday of 3 played" + if (solvedToday > 0) " · $solvedToday solved" else "",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
                color = colors.inkMuted,
            )
            Text(
                text = if (bestStreak > 0) "Best: $bestStreak ${if (bestStreak == 1) "day" else "days"}" else "Win one to start a streak",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
                color = colors.inkMuted,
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
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        borderColor = if (result?.won == true) palette.accent.copy(alpha = 0.40f) else colors.border,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 13.dp),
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
private fun MonthCalendarCard(today: LocalDate, dailyResults: DailyResults) {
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
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 16.dp),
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
                    text = "Daily solved",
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
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GameMode.entries.forEachIndexed { index, mode ->
                if (index > 0) Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(colors.mode(mode).accent),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${mode.label} · ${mode.length}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 0.2.sp),
                    color = colors.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    today: LocalDate,
    dailyResults: DailyResults,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTileColors.current
    val dateKey = date.toString()
    val dayResults = dailyResults[dateKey] ?: emptyMap()
    val solvedAny = dayResults.values.any { it.won }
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
        }
    }
}
