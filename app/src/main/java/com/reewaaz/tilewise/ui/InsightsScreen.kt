package com.reewaaz.tilewise.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tilewise.core.Achievements
import com.reewaaz.tilewise.core.BadgeProgress
import com.reewaaz.tilewise.core.DailyMetrics
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.MiniStats
import com.reewaaz.tilewise.core.StatsBlock
import com.reewaaz.tilewise.core.WordEntry
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun InsightsScreen(state: TilewiseState, modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    var detailEntry by remember { mutableStateOf<WordEntry?>(null) }

    BackHandler(enabled = detailEntry == null) { state.goBack() }
    Box(modifier = modifier.fillMaxSize()) {
        AppBackground(
            modifier = if (detailEntry != null) Modifier.clearAndSetSemantics {} else Modifier,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                SubScreenTopBar(title = "Insights", onBack = { state.goBack() })
                InsightsTabs(
                    selected = state.insightsTab,
                    onSelect = { state.insightsTab = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    when (state.insightsTab) {
                        InsightsTab.STATS -> StatsTab(state)
                        InsightsTab.BADGES -> BadgesTab(state)
                        InsightsTab.LIBRARY -> LibraryTab(state, onOpenWord = { detailEntry = it })
                    }
                }
            }
        }
        detailEntry?.let { entry ->
            WordDetailOverlay(entry = entry, onDismiss = { detailEntry = null })
        }
    }
}

@Composable
private fun InsightsTabs(selected: InsightsTab, onSelect: (InsightsTab) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(shape)
            .background(colors.surfaceMuted)
            .border(1.dp, colors.border.copy(alpha = 0.75f), shape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InsightsTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val icon = when (tab) {
                InsightsTab.STATS -> Icons.Outlined.BarChart
                InsightsTab.BADGES -> Icons.Outlined.WorkspacePremium
                InsightsTab.LIBRARY -> Icons.AutoMirrored.Outlined.MenuBook
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) colors.ink else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(tab) }
                    .semantics {
                        contentDescription = tab.label
                        this.selected = isSelected
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) colors.backgroundTop else colors.inkMuted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    ),
                    color = if (isSelected) colors.backgroundTop else colors.inkMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

// -------------------------------------------------------------------------- stats

@Composable
private fun StatsTab(state: TilewiseState) {
    val colors = LocalTileColors.current
    val stats = state.stats
    val overall = stats.overall
    val dailyStreak = state.dailyStreak()
    val bestDaily = state.bestDailyStreak()
    val filter = state.statsModeFilter
    val distributionBlock = filter?.let { stats.mode(it) } ?: overall
    val filterPalette = filter?.let { colors.mode(it) }
    val accent = filterPalette?.accent ?: colors.ink
    val accentText = filterPalette?.accentText ?: colors.ink
    val onAccent = filterPalette?.onAccent ?: colors.backgroundTop

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SoftCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SectionLabel(text = "Win rate")
                    Spacer(Modifier.height(8.dp))
                    DonutRing(
                        progress = overall.winRatePercent / 100f,
                        color = colors.brandAccent,
                        trackColor = colors.track,
                        modifier = Modifier.size(86.dp),
                        strokeWidth = 9.dp,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${overall.winRatePercent}%",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 22.sp,
                                ),
                                color = colors.ink,
                            )
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    Text(
                        text = "${overall.wins} of ${overall.played} solved",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.5.sp),
                        color = colors.inkMuted,
                        maxLines = 1,
                    )
                }
            }
            SoftCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = colors.streakAccent,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        SectionLabel(text = "Daily streak")
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$dailyStreak",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 34.sp,
                            lineHeight = 38.sp,
                        ),
                        color = colors.ink,
                    )
                    Text(
                        text = if (dailyStreak == 1) "day in a row" else "days in a row",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.5.sp),
                        color = colors.inkMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    WeekStrip(solvedDays = state.allDailySolvedDates(), today = state.today)
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = if (bestDaily > 0) "Best: $bestDaily ${if (bestDaily == 1) "day" else "days"}" else "Solve a daily to begin",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                        color = colors.inkMuted,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        SoftCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickStat(label = "Played", value = "${overall.played}", modifier = Modifier.weight(1f))
                StatDivider()
                QuickStat(label = "Solved", value = "${overall.wins}", modifier = Modifier.weight(1f))
                StatDivider()
                QuickStat(
                    label = "Avg guesses",
                    value = overall.averageGuesses?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                    modifier = Modifier.weight(1f),
                )
                StatDivider()
                QuickStat(label = "Hints used", value = "${overall.hintGames}", modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(12.dp))

        SoftCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Guess distribution",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                    color = colors.ink,
                )
                Text(
                    text = "${distributionBlock.played} played",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.5.sp),
                    color = colors.inkMuted,
                )
            }
            Spacer(Modifier.height(11.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    text = "All",
                    selected = filter == null,
                    activeContainer = colors.ink,
                    activeContent = colors.backgroundTop,
                    onClick = { state.statsModeFilter = null },
                    modifier = Modifier.weight(1f),
                )
                GameMode.entries.forEach { mode ->
                    val palette = colors.mode(mode)
                    FilterChip(
                        text = mode.label,
                        selected = filter == mode,
                        activeContainer = palette.accent,
                        activeContent = palette.onAccent,
                        onClick = { state.statsModeFilter = mode },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            val maxCount = (distributionBlock.distribution.maxOrNull() ?: 0).coerceAtLeast(1)
            for (index in 0 until 6) {
                val count = distributionBlock.distribution.getOrElse(index) { 0 }
                Row(
                    modifier = Modifier.fillMaxWidth().height(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${index + 1}",
                        modifier = Modifier.width(16.dp),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                        color = if (count > 0) colors.ink else colors.inkMuted,
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceMuted),
                    ) {
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((count.toFloat() / maxCount).coerceAtLeast(0.10f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "$count",
                        modifier = Modifier.width(26.dp),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
                        color = if (count > 0) accentText else colors.inkFaint,
                    )
                }
                if (index < 5) Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.height(12.dp))
            DividerLine()
            Spacer(Modifier.height(10.dp))
            val scopeLabel = filter?.let { "${it.label} mode" } ?: "All modes"
            Text(
                text = "$scopeLabel · ${distributionBlock.played} played · ${distributionBlock.winRatePercent}% win rate · streak ${distributionBlock.currentStreak} · best ${distributionBlock.maxStreak}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                color = colors.inkMuted,
            )
        }
        Spacer(Modifier.height(12.dp))

        SoftCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(14.dp),
        ) {
            Text(
                text = "By mode",
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                color = colors.ink,
            )
            Spacer(Modifier.height(8.dp))
            GameMode.entries.forEach { mode ->
                ModeStatRow(
                    mode = mode,
                    block = stats.mode(mode),
                    selected = filter == mode,
                    onClick = { state.statsModeFilter = if (state.statsModeFilter == mode) null else mode },
                )
                if (mode != GameMode.HARD) Spacer(Modifier.height(4.dp))
            }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Text(
                text = "Puzzle shelf",
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                color = colors.ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Hive, Scramble, Ladder, Groups and Swap",
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = colors.inkMuted,
            )
            Spacer(Modifier.height(8.dp))
            MiniGame.entries.forEach { game ->
                val block = state.miniStats[game] ?: MiniStats()
                val palette = colors.mode(game.accentMode)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = miniGameIcon(game),
                            contentDescription = null,
                            tint = palette.accentText,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                            color = colors.ink,
                        )
                        Text(
                            text = if (block.played == 0) "Not played yet" else "${block.played} played · ${block.winRatePercent}% solved · streak ${block.currentStreak}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = colors.inkMuted,
                            maxLines = 1,
                        )
                    }
                    if (block.bestScore > 0) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${block.bestScore}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 14.sp),
                                color = palette.accentText,
                            )
                            Text(
                                text = "best",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 9.sp, letterSpacing = 0.2.sp),
                                color = colors.inkMuted,
                            )
                        }
                    }
                }
            }
        }

        if (overall.played == 0) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "No games yet — your stats will bloom here after your first word.",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colors.inkMuted,
            )
            Spacer(Modifier.height(10.dp))
            FilledPillButton(
                text = "Play your first word",
                onClick = { state.goBack() },
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
                container = colors.brandAccent,
                contentColor = colors.onBrandAccent,
            )
        }
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun WeekStrip(solvedDays: Set<LocalDate>, today: LocalDate) {
    val colors = LocalTileColors.current
    val days = (6 downTo 0).map { offset ->
        val day = today.minusDays(offset.toLong())
        day to (day in solvedDays)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        days.forEach { (date, solved) ->
            val isToday = date == today
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = date.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.ENGLISH),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = if (isToday) colors.ink else colors.inkFaint,
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (solved) colors.streakAccent else colors.track)
                        .then(
                            if (isToday) Modifier.border(1.5.dp, colors.streakAccent, CircleShape) else Modifier,
                        ),
                )
            }
        }
    }
}

@Composable
private fun QuickStat(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 19.sp),
            color = colors.ink,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, letterSpacing = 0.1.sp),
            color = colors.inkMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(LocalTileColors.current.border.copy(alpha = 0.8f)),
    )
}

@Composable
private fun FilterChip(
    text: String,
    selected: Boolean,
    activeContainer: Color,
    activeContent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTileColors.current
    val shape = RoundedCornerShape(50)
    val isSelected = selected
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .background(if (isSelected) activeContainer else colors.surfaceMuted)
            .border(1.dp, if (isSelected) activeContainer else colors.border.copy(alpha = 0.7f), shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = isSelected },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 12.sp,
            ),
            color = if (selected) activeContent else colors.inkMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun ModeStatRow(
    mode: GameMode,
    block: StatsBlock,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalTileColors.current
    val palette = colors.mode(mode)
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) colors.surfaceMuted else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = mode.length.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                color = palette.accentText,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = colors.ink,
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "${block.played} played · ${block.winRatePercent}% wins",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = colors.inkMuted,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.track),
                ) {
                    if (block.winRatePercent > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((block.winRatePercent / 100f).coerceIn(0.03f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(palette.accent),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "streak ${block.currentStreak}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 0.2.sp),
                    color = colors.inkMuted,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = if (selected) palette.accentText else colors.inkFaint,
            modifier = Modifier.size(18.dp),
        )
    }
}

// ------------------------------------------------------------------------- badges

@Composable
private fun BadgesTab(state: TilewiseState) {
    val colors = LocalTileColors.current
    val extraSolvedDates = remember(state.miniDailyResults) { state.miniSolvedDates() }
    val progress = remember(state.stats, state.dailyResults, state.today, state.unlockedBadges, extraSolvedDates) {
        Achievements.progress(state.stats, state.dailyResults, state.today, extraSolvedDates)
    }
    val unlockedCount = progress.count { it.unlocked || state.unlockedBadges.containsKey(it.badge.id) }
    val total = Achievements.all.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        SoftCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(colors.brandSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WorkspacePremium,
                        contentDescription = null,
                        tint = colors.brandText,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Badge collection",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$unlockedCount of $total unlocked · fill the shelf one word at a time",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colors.inkMuted,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.track),
            ) {
                if (unlockedCount > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(unlockedCount.toFloat() / total)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(colors.brandAccent),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        progress.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { entry ->
                    BadgeCard(
                        entry = entry,
                        unlockedAt = state.unlockedBadges[entry.badge.id],
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun BadgeCard(entry: BadgeProgress, unlockedAt: Long?, modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    val unlocked = entry.unlocked || unlockedAt != null
    val dateLabel = unlockedAt?.let { millis ->
        if (millis > 0L) {
            runCatching {
                val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                "Unlocked ${DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH).format(date)}"
            }.getOrDefault("Unlocked")
        } else {
            "Unlocked"
        }
    } ?: "Unlocked"

    SoftCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        borderColor = if (unlocked) colors.brandAccent.copy(alpha = 0.45f) else colors.border,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (unlocked) colors.brandSoft else colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = badgeIcon(entry.badge.icon),
                    contentDescription = null,
                    tint = if (unlocked) colors.brandText else colors.inkFaint,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (unlocked) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.brandAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Unlocked",
                        tint = colors.onBrandAccent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Locked",
                    tint = colors.inkFaint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = entry.badge.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp),
            color = if (unlocked) colors.ink else colors.ink.copy(alpha = 0.86f),
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = entry.badge.description,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.5.sp),
            color = colors.inkMuted,
            minLines = 2,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.track),
        ) {
            if (entry.current > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(entry.fraction.coerceAtLeast(0.05f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(if (unlocked) colors.brandAccent else colors.brandAccent.copy(alpha = 0.62f)),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (unlocked) dateLabel else "${entry.current} / ${entry.target}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 0.2.sp),
            color = if (unlocked) colors.brandText else colors.inkMuted,
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------------ library

@Composable
private fun LibraryTab(state: TilewiseState, onOpenWord: (WordEntry) -> Unit) {
    val colors = LocalTileColors.current
    val stats = remember(state) { state.repository.statistics() }
    val all = state.allEntries
    val query = state.libraryQuery
    val lengthFilter = state.libraryLength
    val corpus = state.libraryCorpus
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    val filtered = remember(all, query, lengthFilter, corpus) {
        val q = query.trim().uppercase(Locale.ROOT)
        all.asSequence()
            .filter { corpus == LibraryCorpus.ALL || it.isAnswer }
            .filter { lengthFilter == null || it.length == lengthFilter }
            .filter { entry ->
                q.isEmpty() || entry.word.contains(q) ||
                    (q.length >= 3 && entry.definition?.definition?.contains(q, ignoreCase = true) == true)
            }
            .toList()
    }

    LaunchedEffect(query, lengthFilter, corpus) {
        listState.scrollToItem(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        val searchShape = RoundedCornerShape(17.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(searchShape)
                .background(colors.surface)
                .border(1.dp, colors.border, searchShape)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search ${formatCount(stats.totalValid)} words and definitions",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        color = colors.inkFaint,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { state.libraryQuery = it.take(40) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Search the word bank" },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        color = colors.ink,
                    ),
                    cursorBrush = SolidColor(colors.brandAccent),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Search,
                    ),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { state.libraryQuery = "" }
                        .semantics { contentDescription = "Clear search" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SegmentedControl(
                options = LibraryCorpus.entries,
                selected = corpus,
                label = { it.label },
                onSelect = { state.libraryCorpus = it },
                modifier = Modifier.width(186.dp),
                height = 40.dp,
                activeContainer = colors.ink,
                activeContent = colors.backgroundTop,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "${formatCount(filtered.size)} ${if (corpus == LibraryCorpus.ANSWERS) "playable" else "words"}",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
                color = colors.inkMuted,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(9.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val lengths = listOf<Int?>(null, 4, 5, 6)
            lengths.forEach { length ->
                val mode = length?.let { GameMode.forLength(it) }
                val palette = mode?.let { colors.mode(it) }
                PillChip(
                    text = when (length) {
                        null -> "All lengths"
                        4 -> "Easy · 4"
                        5 -> "Medium · 5"
                        else -> "Hard · 6"
                    },
                    selected = lengthFilter == length,
                    onClick = { state.libraryLength = length },
                    activeContainer = palette?.accent ?: colors.ink,
                    activeContent = palette?.onAccent ?: colors.backgroundTop,
                    height = 34.dp,
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceMuted),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "No words found",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Try a shorter search, another length, or switch to All words.",
                        modifier = Modifier.padding(horizontal = 24.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = colors.inkMuted,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedPillButton(
                        text = "Clear filters",
                        onClick = {
                            state.libraryQuery = ""
                            state.libraryLength = null
                            state.libraryCorpus = LibraryCorpus.ALL
                        },
                        height = 42.dp,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                state = listState,
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(filtered, key = { _, entry -> entry.word }) { _, entry ->
                    LibraryRow(entry = entry, onClick = { onOpenWord(entry) })
                }
            }
        }
    }
}

@Composable
private fun LibraryRow(entry: WordEntry, onClick: () -> Unit) {
    val colors = LocalTileColors.current
    val mode = GameMode.forLength(entry.length) ?: GameMode.EASY
    val palette = colors.mode(mode)
    val definition = entry.definition
    val preview = definition?.let { "${it.partOfSpeech} · ${it.definition}" } ?: "No definition in the offline word bank yet"
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.word,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            letterSpacing = 0.6.sp,
                        ),
                        color = colors.ink,
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${entry.length}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 0.2.sp),
                        color = colors.inkFaint,
                    )
                    if (entry.isAnswer) {
                        Spacer(Modifier.width(7.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.brandSoft)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "ANSWER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.5.sp,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = colors.brandText,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = preview,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                    color = colors.inkMuted,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = colors.inkFaint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun formatCount(value: Int): String = NumberFormat.getIntegerInstance(Locale.US).format(value)
