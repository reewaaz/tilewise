package com.reewaaz.tilewise.core

import java.time.LocalDate

enum class BadgeIcon {
    FIRST_STEP, LUCKY, QUICK, TRIPLE, STREAK3, STREAK10,
    WORDS, CENTURY, HARD, DAILY, DAILY_WEEK, SWEEP,
}

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val icon: BadgeIcon,
    val target: Int,
)

data class BadgeProgress(
    val badge: Badge,
    val current: Int,
    val target: Int,
    val unlocked: Boolean,
) {
    val fraction: Float get() = if (target <= 0) 1f else (current.toFloat() / target).coerceIn(0f, 1f)
}

/** Twelve collectible badges computed from local stats and daily history. */
object Achievements {
    val all: List<Badge> = listOf(
        Badge("first_steps", "First Steps", "Win your very first word", BadgeIcon.FIRST_STEP, 1),
        Badge("lucky_one", "Lucky One", "Solve a word on the very first guess", BadgeIcon.LUCKY, 1),
        Badge("sharp_mind", "Sharp Mind", "Solve a word in two guesses or fewer", BadgeIcon.QUICK, 1),
        Badge("hat_trick", "Hat Trick", "Win three games in a row", BadgeIcon.STREAK3, 3),
        Badge("triple_threat", "Triple Threat", "Win at least once in all three modes", BadgeIcon.TRIPLE, 3),
        Badge("wordsmith", "Wordsmith", "Solve 25 words", BadgeIcon.WORDS, 25),
        Badge("hard_boiled", "Hard Boiled", "Win 10 Hard words without a hint", BadgeIcon.HARD, 10),
        Badge("unstoppable", "Unstoppable", "Win ten games in a row", BadgeIcon.STREAK10, 10),
        Badge("centurion", "Centurion", "Solve 100 words", BadgeIcon.CENTURY, 100),
        Badge("daily_devotee", "Daily Devotee", "Reach a 3-day daily streak", BadgeIcon.DAILY, 3),
        Badge("week_of_words", "Week of Words", "Reach a 7-day daily streak", BadgeIcon.DAILY_WEEK, 7),
        Badge("daily_sweep", "Daily Sweep", "Solve all three daily words in one day", BadgeIcon.SWEEP, 1),
    )

    fun progress(
        stats: GameStats,
        dailyResults: DailyResults,
        today: LocalDate = LocalDate.now(),
        extraSolvedDates: Set<LocalDate> = emptySet(),
    ): List<BadgeProgress> {
        val overall = stats.overall
        val solvedByMode = GameMode.entries.count { stats.mode(it).wins > 0 }
        val solvedDates = DailyMetrics.solvedDates(dailyResults) + extraSolvedDates
        val bestDaily = DailyMetrics.bestStreakFromDates(solvedDates)
        val currentDaily = DailyMetrics.currentStreakFromDates(solvedDates, today)
        val sweeps = DailyMetrics.sweepCount(dailyResults)
        val quick = overall.distribution.getOrElse(0) { 0 } + overall.distribution.getOrElse(1) { 0 }
        val values: Map<String, Int> = mapOf(
            "first_steps" to overall.wins.coerceAtMost(1),
            "lucky_one" to overall.distribution.getOrElse(0) { 0 }.coerceAtMost(1),
            "sharp_mind" to quick.coerceAtMost(1),
            "hat_trick" to overall.maxStreak,
            "triple_threat" to solvedByMode,
            "wordsmith" to overall.wins,
            "hard_boiled" to stats.mode(GameMode.HARD).winsWithoutHint,
            "unstoppable" to overall.maxStreak,
            "centurion" to overall.wins,
            "daily_devotee" to maxOf(bestDaily, currentDaily),
            "week_of_words" to maxOf(bestDaily, currentDaily),
            "daily_sweep" to sweeps.coerceAtMost(1),
        )
        return all.map { badge ->
            val value = (values[badge.id] ?: 0).coerceAtLeast(0)
            BadgeProgress(
                badge = badge,
                current = value.coerceAtMost(badge.target),
                target = badge.target,
                unlocked = value >= badge.target,
            )
        }
    }

    /** Returns badges that have just been earned and persist them via [unlocked]. */
    fun unlockNew(
        stats: GameStats,
        dailyResults: DailyResults,
        unlocked: MutableMap<String, Long>,
        nowMillis: Long = System.currentTimeMillis(),
        today: LocalDate = LocalDate.now(),
        extraSolvedDates: Set<LocalDate> = emptySet(),
    ): List<Badge> {
        val newly = mutableListOf<Badge>()
        progress(stats, dailyResults, today, extraSolvedDates).forEach { entry ->
            if (entry.unlocked && entry.badge.id !in unlocked) {
                unlocked[entry.badge.id] = nowMillis
                newly += entry.badge
            }
        }
        return newly
    }
}
