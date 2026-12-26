package com.reewaaz.tilewise.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyAndAchievementsTest {

    // ------------------------------------------------------------------ daily puzzle

    @Test
    fun dailyAnswerIsDeterministicForDateAndMode() {
        val answers = List(120) { "W${it.toString().padStart(3, '0')}".take(4) }.toMutableList()
        val date = LocalDate.of(2026, 12, 25)
        val first = DailyPuzzle.answerFor(date, GameMode.EASY, answers)
        val second = DailyPuzzle.answerFor(date, GameMode.EASY, answers)
        assertEquals(first, second)
        assertEquals(first, answers[DailyPuzzle.indexFor(date, GameMode.EASY, answers.size)])
    }

    @Test
    fun dailyIndexStaysInBoundsAndSpreadsAcrossDates() {
        val date = LocalDate.of(2026, 1, 1)
        val indices = (0 until 60).map { DailyPuzzle.indexFor(date.plusDays(it.toLong()), GameMode.MEDIUM, 1249) }
        assertTrue(indices.all { it in 0 until 1249 })
        assertTrue(indices.toSet().size >= 30)
        assertEquals(0, DailyPuzzle.indexFor(date, GameMode.EASY, 0))
        assertEquals(0, DailyPuzzle.indexFor(date, GameMode.EASY, 1))
    }

    @Test
    fun dailySelectionsDifferAcrossDatesAndModes() {
        val date = LocalDate.of(2026, 12, 25)
        val easy = (0 until 30).map { DailyPuzzle.indexFor(date.plusDays(it.toLong()), GameMode.EASY, 996) }
        val medium = (0 until 30).map { DailyPuzzle.indexFor(date.plusDays(it.toLong()), GameMode.MEDIUM, 996) }
        val hard = (0 until 30).map { DailyPuzzle.indexFor(date.plusDays(it.toLong()), GameMode.HARD, 996) }
        assertNotEquals(easy, medium)
        assertNotEquals(medium, hard)
        assertTrue(easy.toSet().size > 10)
    }

    @Test
    fun dailyDateHelpers() {
        val date = LocalDate.of(2026, 12, 5)
        assertEquals("2026-12-05", DailyPuzzle.dateKey(date))
        assertEquals("Saturday, December 5", DailyPuzzle.prettyDate(date))
        assertEquals("DEC 5", DailyPuzzle.shortDate(date))
        assertEquals(date, DailyPuzzle.parseDateKeyOrNull("2026-12-05"))
        assertNull(DailyPuzzle.parseDateKeyOrNull("not-a-date"))
        assertNull(DailyPuzzle.parseDateKeyOrNull(null))
    }

    // ------------------------------------------------------------------- stats block

    @Test
    fun statsBlockRecordsStreaksDistributionAndAverages() {
        var block = StatsBlock()
        block = block.record(won = true, guessCount = 3, hintUsed = false)
        block = block.record(won = true, guessCount = 1, hintUsed = true)
        block = block.record(won = false, guessCount = 6, hintUsed = false)
        block = block.record(won = true, guessCount = 2, hintUsed = false)

        assertEquals(4, block.played)
        assertEquals(3, block.wins)
        assertEquals(1, block.losses)
        assertEquals(1, block.currentStreak)
        assertEquals(2, block.maxStreak)
        assertEquals(listOf(1, 1, 1, 0, 0, 0), block.distribution)
        assertEquals(2, block.winsWithoutHint)
        assertEquals(1, block.hintGames)
        assertEquals(75, block.winRatePercent)
        assertEquals(2.0, block.averageGuesses!!, 0.0001)
    }

    @Test
    fun emptyStatsBlockIsWellBehaved() {
        val empty = StatsBlock()
        assertEquals(0, empty.played)
        assertEquals(0, empty.winRatePercent)
        assertNull(empty.averageGuesses)
        assertEquals(6, empty.distribution.size)
    }

    @Test
    fun gameStatsRecordsOverallAndPerMode() {
        var stats = GameStats()
        stats = stats.record(GameMode.EASY, won = true, guessCount = 2, hintUsed = false)
        stats = stats.record(GameMode.EASY, won = true, guessCount = 4, hintUsed = false)
        stats = stats.record(GameMode.MEDIUM, won = false, guessCount = 6, hintUsed = false)
        stats = stats.record(GameMode.HARD, won = true, guessCount = 3, hintUsed = true)

        assertEquals(4, stats.overall.played)
        assertEquals(3, stats.overall.wins)
        assertEquals(1, stats.overall.currentStreak)
        assertEquals(2, stats.overall.maxStreak)
        assertEquals(2, stats.mode(GameMode.EASY).played)
        assertEquals(2, stats.mode(GameMode.EASY).wins)
        assertEquals(2, stats.mode(GameMode.EASY).currentStreak)
        assertEquals(0, stats.mode(GameMode.MEDIUM).wins)
        assertEquals(1, stats.mode(GameMode.HARD).hintGames)
        assertEquals(listOf(0, 1, 1, 1, 0, 0), stats.overall.distribution)
        assertEquals(3, stats.sanitized().byMode.size)
    }

    // ----------------------------------------------------------------- daily metrics

    private fun result(date: LocalDate, mode: GameMode, won: Boolean, count: Int = 3) =
        DailyResult(date.toString(), mode, won, List(count) { "TEST" }, hintUsed = false)

    private fun dailyMap(vararg results: DailyResult): DailyResults {
        val map = linkedMapOf<String, MutableMap<GameMode, DailyResult>>()
        results.forEach { entry ->
            map.getOrPut(entry.dateKey) { linkedMapOf() }[entry.mode] = entry
        }
        return map
    }

    @Test
    fun dailyStreakCountsConsecutiveSolvedDays() {
        val today = LocalDate.of(2026, 12, 25)
        val results = dailyMap(
            result(LocalDate.of(2026, 12, 22), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 22), GameMode.HARD, true),
            result(LocalDate.of(2026, 12, 23), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 23), GameMode.MEDIUM, false),
            result(LocalDate.of(2026, 12, 24), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 24), GameMode.MEDIUM, true),
            result(LocalDate.of(2026, 12, 24), GameMode.HARD, true),
            result(LocalDate.of(2026, 12, 25), GameMode.EASY, true),
            // Earlier run with a gap.
            result(LocalDate.of(2026, 12, 15), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 16), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 17), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 18), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 19), GameMode.EASY, true),
        )
        assertEquals(4, DailyMetrics.currentStreak(results, today))
        assertEquals(5, DailyMetrics.bestStreak(results))
        assertEquals(1, DailyMetrics.sweepCount(results))
        assertEquals(setOf(GameMode.EASY, GameMode.HARD), DailyMetrics.wonModes(results, LocalDate.of(2026, 12, 22)))
        assertEquals(setOf(GameMode.EASY, GameMode.MEDIUM), DailyMetrics.playedModes(results, LocalDate.of(2026, 12, 23)))
    }

    @Test
    fun dailyStreakStillCountsFromYesterdayWhenTodayIsUnplayed() {
        val today = LocalDate.of(2026, 12, 25)
        val results = dailyMap(
            result(LocalDate.of(2026, 12, 23), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 24), GameMode.MEDIUM, true),
        )
        assertEquals(2, DailyMetrics.currentStreak(results, today))
        assertEquals(0, DailyMetrics.currentStreak(emptyMap(), today))
        assertEquals(0, DailyMetrics.bestStreak(emptyMap()))
    }

    @Test
    fun aDayWithOnlyLossesDoesNotExtendAStreak() {
        val today = LocalDate.of(2026, 12, 25)
        val results = dailyMap(
            result(LocalDate.of(2026, 12, 23), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 24), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 24), GameMode.MEDIUM, true),
            result(LocalDate.of(2026, 12, 24), GameMode.HARD, true),
            result(LocalDate.of(2026, 12, 25), GameMode.EASY, false),
            result(LocalDate.of(2026, 12, 25), GameMode.MEDIUM, false),
            result(LocalDate.of(2026, 12, 25), GameMode.HARD, false),
        )
        // Today has no win, so the current streak is measured up to yesterday.
        assertEquals(2, DailyMetrics.currentStreak(results, today))
        assertEquals(1, DailyMetrics.sweepCount(results))
    }

    @Test
    fun lastSevenDaysReturnsOldestToNewest() {
        val today = LocalDate.of(2026, 12, 25)
        val results = dailyMap(
            result(LocalDate.of(2026, 12, 19), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 22), GameMode.EASY, true),
            result(LocalDate.of(2026, 12, 25), GameMode.HARD, true),
        )
        val week = DailyMetrics.lastSevenDays(results, today)
        assertEquals(7, week.size)
        assertEquals(LocalDate.of(2026, 12, 19), week.first().first)
        assertEquals(LocalDate.of(2026, 12, 25), week.last().first)
        assertEquals(listOf(true, false, false, true, false, false, true), week.map { it.second })
    }

    // ------------------------------------------------------------------- achievements

    @Test
    fun freshProfileUnlocksNothing() {
        val progress = Achievements.progress(GameStats(), emptyMap(), LocalDate.of(2026, 12, 25))
        assertEquals(12, progress.size)
        assertTrue(progress.none { it.unlocked })
        assertTrue(progress.all { it.current == 0 })
        val unlocked = mutableMapOf<String, Long>()
        assertTrue(Achievements.unlockNew(GameStats(), emptyMap(), unlocked, 100L, LocalDate.of(2026, 12, 25)).isEmpty())
    }

    @Test
    fun firstWinUnlocksStarterBadgesAndTimestampsAreStable() {
        val today = LocalDate.of(2026, 12, 25)
        val stats = GameStats().record(GameMode.EASY, won = true, guessCount = 1, hintUsed = false)
        val unlocked = mutableMapOf<String, Long>()
        val newly = Achievements.unlockNew(stats, emptyMap(), unlocked, nowMillis = 1234L, today = today)
        assertEquals(setOf("first_steps", "lucky_one", "sharp_mind"), newly.map { it.id }.toSet())
        assertEquals(1234L, unlocked["first_steps"])
        assertTrue(unlocked.keys.none { it == "hat_trick" })

        // Calling again must not duplicate badges or overwrite unlock times.
        val again = Achievements.unlockNew(stats, emptyMap(), unlocked, nowMillis = 9999L, today = today)
        assertTrue(again.isEmpty())
        assertEquals(1234L, unlocked["first_steps"])

        val progress = Achievements.progress(stats, emptyMap(), today).associateBy { it.badge.id }
        assertTrue(progress.getValue("first_steps").unlocked)
        assertTrue(progress.getValue("lucky_one").unlocked)
        assertTrue(progress.getValue("sharp_mind").unlocked)
        assertEquals(1f, progress.getValue("first_steps").fraction)
        assertEquals("First Steps", progress.getValue("first_steps").badge.title)
    }

    @Test
    fun streakWinsAcrossAllModesCountForHatTrickAndTripleThreat() {
        val today = LocalDate.of(2026, 12, 25)
        var stats = GameStats()
        stats = stats.record(GameMode.EASY, true, 4, false)
        stats = stats.record(GameMode.MEDIUM, true, 4, false)
        stats = stats.record(GameMode.HARD, true, 4, false)
        val map = Achievements.progress(stats, emptyMap(), today).associateBy { it.badge.id }
        assertTrue(map.getValue("hat_trick").unlocked)
        assertTrue(map.getValue("triple_threat").unlocked)
        assertEquals(3, map.getValue("triple_threat").current)
        assertFalse(map.getValue("unstoppable").unlocked)
        assertEquals(3, map.getValue("unstoppable").current)
    }

    @Test
    fun hardBoiledCountsOnlyHardWinsWithoutHints() {
        var stats = GameStats()
        repeat(9) { stats = stats.record(GameMode.HARD, true, 4, hintUsed = false) }
        var entry = Achievements.progress(stats, emptyMap(), LocalDate.of(2026, 12, 25)).first { it.badge.id == "hard_boiled" }
        assertFalse(entry.unlocked)
        assertEquals(9, entry.current)
        assertEquals(10, entry.target)
        stats = stats.record(GameMode.HARD, true, 4, hintUsed = true)
        entry = Achievements.progress(stats, emptyMap(), LocalDate.of(2026, 12, 25)).first { it.badge.id == "hard_boiled" }
        assertFalse(entry.unlocked)
        stats = stats.record(GameMode.HARD, true, 4, hintUsed = false)
        entry = Achievements.progress(stats, emptyMap(), LocalDate.of(2026, 12, 25)).first { it.badge.id == "hard_boiled" }
        assertTrue(entry.unlocked)
    }

    @Test
    fun dailyBadgesUseBestStreakAndSweeps() {
        val today = LocalDate.of(2026, 12, 25)
        val results = mutableMapOf<String, MutableMap<GameMode, DailyResult>>()
        fun add(date: LocalDate, mode: GameMode, won: Boolean = true) {
            results.getOrPut(date.toString()) { linkedMapOf() }[mode] = result(date, mode, won)
        }
        for (offset in 0 until 3) add(today.minusDays(offset.toLong()), GameMode.EASY)
        val stats = GameStats().record(GameMode.EASY, true, 3, false)
        var map = Achievements.progress(stats, results, today).associateBy { it.badge.id }
        assertTrue(map.getValue("daily_devotee").unlocked)
        assertFalse(map.getValue("week_of_words").unlocked)
        assertEquals(3, map.getValue("week_of_words").current)

        add(today, GameMode.MEDIUM)
        add(today, GameMode.HARD)
        map = Achievements.progress(stats, results, today).associateBy { it.badge.id }
        assertTrue(map.getValue("daily_sweep").unlocked)
        assertFalse(map.getValue("week_of_words").unlocked)

        for (offset in 3 until 7) add(today.minusDays(offset.toLong()), GameMode.EASY)
        map = Achievements.progress(stats, results, today).associateBy { it.badge.id }
        assertTrue(map.getValue("week_of_words").unlocked)
    }

    @Test
    fun wordCountBadgesScaleWithTotalWins() {
        val stats = GameStats(
            overall = StatsBlock(
                played = 120,
                wins = 100,
                currentStreak = 4,
                maxStreak = 11,
                distribution = listOf(2, 8, 20, 25, 25, 20),
            ),
        )
        val map = Achievements.progress(stats, emptyMap(), LocalDate.of(2026, 12, 25)).associateBy { it.badge.id }
        assertTrue(map.getValue("first_steps").unlocked)
        assertTrue(map.getValue("wordsmith").unlocked)
        assertTrue(map.getValue("centurion").unlocked)
        assertTrue(map.getValue("unstoppable").unlocked)
        assertEquals(100, map.getValue("centurion").current)
        assertNotNull(map.getValue("centurion").badge)
    }

    @Test
    fun miniDailySolvedDatesCountTowardDailyStreakBadges() {
        val today = LocalDate.of(2026, 12, 26)
        val extra = setOf(today, today.minusDays(1), today.minusDays(2))
        val stats = GameStats().record(GameMode.EASY, won = true, guessCount = 3, hintUsed = false)
        val progress = Achievements.progress(stats, emptyMap(), today, extra)
        val devotee = progress.first { it.badge.id == "daily_devotee" }
        assertTrue(devotee.unlocked)
        assertEquals(3, devotee.current)
        assertEquals(0, progress.first { it.badge.id == "daily_sweep" }.current)

        val unlocked = mutableMapOf<String, Long>()
        val newly = Achievements.unlockNew(stats, emptyMap(), unlocked, nowMillis = 55L, today = today, extraSolvedDates = extra)
        assertTrue(newly.any { it.id == "daily_devotee" })
        assertEquals(55L, unlocked["daily_devotee"])
        // One day is not enough for the 7-day badge.
        assertFalse(Achievements.progress(stats, emptyMap(), today, setOf(today)).first { it.badge.id == "week_of_words" }.unlocked)
    }
}
