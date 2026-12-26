package com.reewaaz.tilewise.core

import java.time.LocalDate
import kotlin.math.roundToInt

/** Played / won / streak counters and guess distribution for a group of games. */
data class StatsBlock(
    val played: Int = 0,
    val wins: Int = 0,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val distribution: List<Int> = List(GameEngine.MAX_GUESSES) { 0 },
    val winsWithoutHint: Int = 0,
    val hintGames: Int = 0,
) {
    val losses: Int get() = (played - wins).coerceAtLeast(0)
    val winRatePercent: Int get() = if (played == 0) 0 else (wins * 100f / played).roundToInt()
    val averageGuesses: Double?
        get() {
            val totalWins = distribution.sum()
            if (totalWins == 0) return null
            val total = distribution.foldIndexed(0) { index, acc, count -> acc + (index + 1) * count }
            return total.toDouble() / totalWins
        }

    fun record(won: Boolean, guessCount: Int, hintUsed: Boolean): StatsBlock {
        val index = (guessCount - 1).coerceIn(0, GameEngine.MAX_GUESSES - 1)
        val dist = if (won) {
            distribution.toMutableList().also { it[index] = it[index] + 1 }
        } else {
            distribution
        }
        val newCurrent = if (won) currentStreak + 1 else 0
        return copy(
            played = played + 1,
            wins = wins + if (won) 1 else 0,
            currentStreak = newCurrent,
            maxStreak = maxOf(maxStreak, newCurrent),
            distribution = dist.padToSix(),
            winsWithoutHint = winsWithoutHint + if (won && !hintUsed) 1 else 0,
            hintGames = hintGames + if (hintUsed) 1 else 0,
        )
    }

    fun sanitized(): StatsBlock = copy(
        played = played.coerceAtLeast(0),
        wins = wins.coerceIn(0, played.coerceAtLeast(0)),
        currentStreak = currentStreak.coerceAtLeast(0),
        maxStreak = maxOf(maxStreak, currentStreak, 0),
        distribution = distribution.padToSix().map { it.coerceAtLeast(0) },
        winsWithoutHint = winsWithoutHint.coerceAtLeast(0),
        hintGames = hintGames.coerceAtLeast(0),
    )

    private fun List<Int>.padToSix(): List<Int> =
        List(GameEngine.MAX_GUESSES) { getOrElse(it) { 0 } }
}

data class GameStats(
    val overall: StatsBlock = StatsBlock(),
    val byMode: Map<GameMode, StatsBlock> = GameMode.entries.associateWith { StatsBlock() },
) {
    fun mode(mode: GameMode): StatsBlock = byMode[mode] ?: StatsBlock()

    fun record(mode: GameMode, won: Boolean, guessCount: Int, hintUsed: Boolean): GameStats = copy(
        overall = overall.record(won, guessCount, hintUsed),
        byMode = byMode + (mode to mode(mode).record(won, guessCount, hintUsed)),
    )

    fun sanitized(): GameStats = GameStats(
        overall = overall.sanitized(),
        byMode = GameMode.entries.associateWith { mode(it).sanitized() },
    )
}

/** One finished daily puzzle. Guesses are stored so a completed board can be rebuilt later. */
data class DailyResult(
    val dateKey: String,
    val mode: GameMode,
    val won: Boolean,
    val guesses: List<String>,
    val hintUsed: Boolean,
) {
    val guessCount: Int get() = guesses.size
}

typealias DailyResults = Map<String, Map<GameMode, DailyResult>>

/** Calendar-day helpers for daily streaks, sweeps and week strips. */
object DailyMetrics {
    fun wonModes(dailyResults: DailyResults, date: LocalDate): Set<GameMode> =
        dailyResults[date.toString()]?.filterValues { it.won }?.keys ?: emptySet()

    fun playedModes(dailyResults: DailyResults, date: LocalDate): Set<GameMode> =
        dailyResults[date.toString()]?.keys ?: emptySet()

    fun currentStreak(dailyResults: DailyResults, today: LocalDate = LocalDate.now()): Int =
        currentStreakFromDates(solvedDates(dailyResults), today)

    fun bestStreak(dailyResults: DailyResults): Int =
        bestStreakFromDates(solvedDates(dailyResults))

    fun currentStreakFromDates(solved: Set<LocalDate>, today: LocalDate = LocalDate.now()): Int {
        var cursor = if (today in solved) today else today.minusDays(1)
        var streak = 0
        while (cursor in solved) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun bestStreakFromDates(dates: Set<LocalDate>): Int {
        val sorted = dates.sorted()
        if (sorted.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i - 1].plusDays(1) == sorted[i]) run + 1 else 1
            if (run > best) best = run
        }
        return best
    }

    fun sweepCount(dailyResults: DailyResults): Int = dailyResults.values.count { byMode ->
        GameMode.entries.all { byMode[it]?.won == true }
    }

    fun lastSevenDays(dailyResults: DailyResults, today: LocalDate = LocalDate.now()): List<Pair<LocalDate, Boolean>> =
        (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            day to wonModes(dailyResults, day).isNotEmpty()
        }

    fun solvedDates(dailyResults: DailyResults): Set<LocalDate> =
        dailyResults.entries
            .mapNotNull { (key, results) ->
                if (results.values.any { it.won }) DailyPuzzle.parseDateKeyOrNull(key) else null
            }
            .toSet()
}
