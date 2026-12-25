package com.reewaaz.tilewise.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tilewise.core.Badge
import com.reewaaz.tilewise.core.BadgeIcon
import com.reewaaz.tilewise.core.DailyMetrics
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.LetterState
import com.reewaaz.tilewise.core.WordDefinition
import com.reewaaz.tilewise.core.WordEntry

const val REPO_URL = "https://github.com/reewaaz/tilewise"

fun winTitle(guessCount: Int): String = when (guessCount) {
    1 -> "Genius!"
    2 -> "Magnificent!"
    3 -> "Splendid!"
    4 -> "Great job!"
    5 -> "Nice work!"
    else -> "Phew!"
}

fun badgeIcon(icon: BadgeIcon): ImageVector = when (icon) {
    BadgeIcon.FIRST_STEP -> Icons.Outlined.Flag
    BadgeIcon.LUCKY -> Icons.Outlined.AutoAwesome
    BadgeIcon.QUICK -> Icons.Outlined.Bolt
    BadgeIcon.TRIPLE -> Icons.Outlined.WorkspacePremium
    BadgeIcon.STREAK3 -> Icons.Outlined.LocalFireDepartment
    BadgeIcon.STREAK10 -> Icons.Outlined.MilitaryTech
    BadgeIcon.WORDS -> Icons.AutoMirrored.Outlined.MenuBook
    BadgeIcon.CENTURY -> Icons.Outlined.EmojiEvents
    BadgeIcon.HARD -> Icons.Outlined.FitnessCenter
    BadgeIcon.DAILY -> Icons.Outlined.CalendarMonth
    BadgeIcon.DAILY_WEEK -> Icons.Outlined.EventAvailable
    BadgeIcon.SWEEP -> Icons.Outlined.DoneAll
}

/** Text shared from the result overlay and completion panel. Never reveals the answer letters. */
fun buildShareText(state: TilewiseState, controller: GameController): String {
    val mode = controller.mode
    val (correct, present, absent) = when (mode) {
        GameMode.EASY, GameMode.MEDIUM -> Triple("🟩", "🟨", "⬜")
        GameMode.HARD -> Triple("🟥", "🟧", "⬛")
    }
    val date = DailyPuzzle.parseDateKeyOrNull(controller.dateKey)
    val header = if (controller.isDaily && date != null) {
        "Tilewise Daily · ${DailyPuzzle.shortDate(date)} · ${mode.label} (${mode.length})"
    } else {
        "Tilewise · ${mode.label} (${mode.length})"
    }
    val score = if (controller.won) {
        "Solved in ${controller.guesses.size}/6" + if (controller.hintUsed) " (hint used)" else ""
    } else {
        "X/6" + if (controller.hintUsed) " (hint used)" else ""
    }
    val grid = controller.guesses.joinToString("\n") { guess ->
        guess.marks.joinToString("") { mark ->
            when (mark.state) {
                LetterState.CORRECT -> correct
                LetterState.PRESENT -> present
                LetterState.ABSENT -> absent
            }
        }
    }
    return buildString {
        append(header).append('\n')
        append(score).append("\n\n")
        append(grid).append("\n\n")
        append("Play Tilewise: ").append(REPO_URL)
    }
}

// ------------------------------------------------------------------ result overlay

@Composable
fun ResultOverlay(
    state: TilewiseState,
    controller: GameController,
    onDismiss: () -> Unit,
) {
    val colors = LocalTileColors.current
    val palette = colors.mode(controller.mode)
    val context = LocalContext.current
    val mode = controller.mode
    val won = controller.won
    val guessCount = controller.guesses.size
    val definition = state.repository.definition(controller.answer)
    val overall = state.stats.overall
    val dailyStreak = DailyMetrics.currentStreak(state.dailyResults, state.today)
    val bestDaily = DailyMetrics.bestStreak(state.dailyResults)
    val todayWins = DailyMetrics.wonModes(state.dailyResults, state.today).size

    ModalOverlay(onDismiss = onDismiss) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(58.dp)
                .clip(CircleShape)
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (won) Icons.Outlined.EmojiEvents else Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = palette.accentText,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (won) winTitle(guessCount) else "So close!",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.ink,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = if (won) {
                "Solved in $guessCount of 6" + if (controller.hintUsed) " · hint used" else ""
            } else {
                "The word was"
            },
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = controller.answer,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 34.sp,
                letterSpacing = 3.sp,
            ),
            color = colors.ink,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmallTag(text = "${mode.label.uppercase()} · ${mode.length} LETTERS", container = palette.accentSoft, content = palette.accentText)
            if (controller.isDaily) {
                Spacer(Modifier.width(6.dp))
                Spacer(Modifier.width(2.dp))
                SmallTag(text = "DAILY", container = colors.surfaceMuted, content = colors.inkMuted)
            }
        }
        if (definition != null) {
            Spacer(Modifier.height(14.dp))
            DefinitionCard(definition = definition, accent = palette.accentText)
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (controller.isDaily) {
                ResultStat(
                    title = "Daily streak",
                    value = "$dailyStreak",
                    caption = "best $bestDaily",
                    modifier = Modifier.weight(1f),
                )
                ResultStat(
                    title = "Today's dailies",
                    value = "$todayWins / 3",
                    caption = "solved today",
                    modifier = Modifier.weight(1f),
                )
            } else {
                ResultStat(
                    title = "Win rate",
                    value = "${overall.winRatePercent}%",
                    caption = "${overall.wins} of ${overall.played} solved",
                    modifier = Modifier.weight(1f),
                )
                ResultStat(
                    title = "Win streak",
                    value = "${overall.currentStreak}",
                    caption = "best ${overall.maxStreak}",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (controller.unlockedBadgesInResult.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            NewBadgeCallout(controller.unlockedBadgesInResult)
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedPillButton(
                text = "Share",
                icon = Icons.Outlined.Share,
                onClick = {
                    shareText(context, buildShareText(state, controller), chooserTitle = "Share your Tilewise result")
                },
                modifier = Modifier.weight(1f),
                height = 50.dp,
            )
            FilledPillButton(
                text = if (controller.isDaily) "Daily hub" else "Next word",
                onClick = {
                    if (controller.isDaily) {
                        controller.dismissResultSheet()
                        state.openDailyHub()
                    } else {
                        controller.dismissResultSheet()
                        controller.startFree()
                    }
                },
                modifier = Modifier.weight(1.15f),
                height = 50.dp,
                container = palette.accent,
                contentColor = palette.onAccent,
            )
        }
    }
}

@Composable
private fun SmallTag(text: String, container: Color, content: Color) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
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
private fun DefinitionCard(definition: WordDefinition, accent: Color) {
    val colors = LocalTileColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceMuted)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Text(
            text = definition.partOfSpeech.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp, fontSize = 10.sp),
            color = accent,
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
}

@Composable
private fun ResultStat(title: String, value: String, caption: String, modifier: Modifier = Modifier) {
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

@Composable
private fun NewBadgeCallout(badges: List<Badge>) {
    val colors = LocalTileColors.current
    val first = badges.first()
    val label = if (badges.size == 1) {
        "Badge unlocked · ${first.title}"
    } else {
        "Badge unlocked · ${first.title} +${badges.size - 1} more"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(colors.brandSoft)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = badgeIcon(first.icon),
            contentDescription = null,
            tint = colors.brandText,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
            color = colors.brandText,
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------- how to play

@Composable
fun HowToPlayOverlay(onDismiss: () -> Unit) {
    val colors = LocalTileColors.current
    val palette = colors.mode(GameMode.EASY)
    ModalOverlay(onDismiss = onDismiss) {
        SectionLabel(text = "How to play", color = palette.accentText)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Guess the hidden word in six tries.",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 23.sp),
            color = colors.ink,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Every guess must be a real word of the right length. Tile colours show how close you are.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(14.dp))

        ExampleHintRow(
            word = "PACK",
            states = listOf(LetterState.CORRECT, LetterState.ABSENT, LetterState.ABSENT, LetterState.ABSENT),
            caption = "P is in the word and in the right spot.",
        )
        Spacer(Modifier.height(10.dp))
        ExampleHintRow(
            word = "SPAR",
            states = listOf(LetterState.ABSENT, LetterState.PRESENT, LetterState.ABSENT, LetterState.ABSENT),
            caption = "P is in the word, but in a different spot.",
        )
        Spacer(Modifier.height(10.dp))
        ExampleHintRow(
            word = "COLD",
            states = listOf(LetterState.ABSENT, LetterState.ABSENT, LetterState.ABSENT, LetterState.ABSENT),
            caption = "None of these letters are in the word.",
        )

        Spacer(Modifier.height(16.dp))
        TipRow("Three moods, three lengths", "Switch with the pills under the title: Easy is 4 letters, Medium 5, Hard 6. Each has its own colours.")
        TipRow("One hint per word", "Tap the lightbulb to reveal a letter in the row you are typing. The little corner badge marks it as a hint.")
        TipRow("Daily puzzle", "The calendar holds three words each day — the same ones for everyone. Solve any daily word to grow your streak.")
        TipRow("Stats, badges & word bank", "The chart icon opens your win rate, guess distribution, twelve badges and the full offline dictionary.")
        TipRow("Colour-blind assist", "Turn on shape markers in Settings if you prefer ticks, diamonds and dashes alongside colour.")

        Spacer(Modifier.height(18.dp))
        FilledPillButton(
            text = "Let's play",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            height = 50.dp,
            container = colors.brandAccent,
            contentColor = colors.onBrandAccent,
        )
    }
}

@Composable
private fun ExampleHintRow(word: String, states: List<LetterState>, caption: String) {
    val colors = LocalTileColors.current
    val palette = colors.mode(GameMode.EASY)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Example guess $word" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            word.forEachIndexed { index, ch ->
                val (bg, fg) = when (states[index]) {
                    LetterState.CORRECT -> palette.correct to palette.onCorrect
                    LetterState.PRESENT -> palette.present to palette.onPresent
                    LetterState.ABSENT -> palette.absent to palette.onAbsent
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ch.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 17.sp),
                        color = fg,
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = caption,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
            color = colors.ink,
        )
    }
}

@Composable
private fun TipRow(title: String, body: String) {
    val colors = LocalTileColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(colors.brandAccent),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                color = colors.ink,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                color = colors.inkMuted,
            )
        }
    }
}

// ---------------------------------------------------------------- word detail sheet

@Composable
fun WordDetailOverlay(entry: WordEntry, onDismiss: () -> Unit) {
    val colors = LocalTileColors.current
    val mode = GameMode.forLength(entry.length) ?: GameMode.EASY
    val palette = colors.mode(mode)
    ModalOverlay(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = entry.word,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 32.sp,
                    letterSpacing = 2.sp,
                ),
                color = colors.ink,
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = entry.length.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.accentText,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            SmallTag(
                text = "${mode.label.uppercase()} · ${entry.length} LETTERS",
                container = palette.accentSoft,
                content = palette.accentText,
            )
            SmallTag(
                text = if (entry.isAnswer) "PLAYABLE ANSWER" else "VALID GUESS",
                container = if (entry.isAnswer) colors.brandSoft else colors.surfaceMuted,
                content = if (entry.isAnswer) colors.brandText else colors.inkMuted,
            )
        }
        Spacer(Modifier.height(16.dp))
        val definition = entry.definition
        if (definition != null) {
            DefinitionCard(definition = definition, accent = palette.accentText)
        } else {
            Text(
                text = "The offline dictionary does not have a definition for this word yet, but it is accepted as a guess.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted,
            )
        }
        Spacer(Modifier.height(18.dp))
        FilledPillButton(
            text = "Close",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp,
            container = colors.ink,
            contentColor = colors.backgroundTop,
        )
    }
}

// -------------------------------------------------------------- settings overlays

@Composable
fun ResetProgressOverlay(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val colors = LocalTileColors.current
    ModalOverlay(onDismiss = onDismiss) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(54.dp)
                .clip(CircleShape)
                .background(colors.errorSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                tint = colors.onErrorSoft,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Reset all progress?",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.ink,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "This permanently clears your stats, badges, daily history, saved boards and recent words on this device. Appearance and gameplay settings stay as they are.",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedPillButton(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                height = 48.dp,
            )
            FilledPillButton(
                text = "Reset",
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                height = 48.dp,
                container = colors.error,
                contentColor = if (colors.isDark) Color(0xFF2B0D0A) else Color.White,
            )
        }
    }
}

@Composable
fun LicencesOverlay(onDismiss: () -> Unit) {
    val colors = LocalTileColors.current
    ModalOverlay(onDismiss = onDismiss) {
        SectionLabel(text = "About the data", color = colors.brandText)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Data & licences",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 23.sp),
            color = colors.ink,
        )
        Spacer(Modifier.height(12.dp))
        LicenceBlock(
            title = "Word definitions",
            body = "Definitions come from Princeton WordNet 3.0. Copyright 2006 by Princeton University. All rights reserved. WordNet is distributed under its permissive licence, which requires this notice; the full text ships in the repository's THIRD_PARTY_NOTICES.md.",
        )
        LicenceBlock(
            title = "Accepted words & answers",
            body = "Accepted guesses are built from the ENABLE1 and TWL06 English word-game lexicons. Hidden answers are a curated, frequency-ranked subset (wordfreq), checked by hand to remove slurs, explicit words, names, brands and weak puzzles. Slur filtering also uses the LDNOOBW list. Counts were frozen when this version was built, so the game works fully offline.",
        )
        LicenceBlock(
            title = "Typefaces",
            body = "Figtree and Instrument Serif are used under the SIL Open Font License 1.1. The full licence texts are in licenses/ in the source repository.",
        )
        LicenceBlock(
            title = "Libraries",
            body = "Built with Kotlin, Jetpack Compose, Material 3 and Material Icons (Apache License 2.0).",
        )
        LicenceBlock(
            title = "App code",
            body = "Tilewise is open source under the MIT License · Copyright 2026 Riwaj. Source and issues: github.com/reewaaz/tilewise",
        )
        LicenceBlock(
            title = "Privacy",
            body = "No accounts, no ads, no analytics and no internet permission. Every stat, badge and saved board lives in this app's private storage on your device.",
        )
        Spacer(Modifier.height(8.dp))
        FilledPillButton(
            text = "Close",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp,
            container = colors.ink,
            contentColor = colors.backgroundTop,
        )
    }
}

@Composable
private fun LicenceBlock(title: String, body: String) {
    val colors = LocalTileColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
            color = colors.ink,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
            color = colors.inkMuted,
        )
    }
}
