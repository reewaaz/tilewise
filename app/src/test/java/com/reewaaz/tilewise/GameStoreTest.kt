package com.reewaaz.tilewise

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tilewise.core.ActiveGame
import com.reewaaz.tilewise.core.DailyResult
import com.reewaaz.tilewise.core.DailyResults
import com.reewaaz.tilewise.core.GameEngine
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.GameStats
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.MiniResult
import com.reewaaz.tilewise.core.MiniStats
import com.reewaaz.tilewise.core.PuzzleKind
import com.reewaaz.tilewise.core.StatsBlock
import com.reewaaz.tilewise.data.GameStore
import com.reewaaz.tilewise.data.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GameStoreTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var store: GameStore

    @Before
    fun setUp() {
        context.getSharedPreferences(GameStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        store = GameStore(context)
    }

    @Test
    fun settingsHaveSensibleDefaultsAndPersist() {
        assertEquals(ThemeMode.SYSTEM, store.themeMode)
        assertTrue(store.hapticsEnabled)
        assertFalse(store.colorBlindAssist)
        assertFalse(store.hasSeenHowTo)
        assertEquals(GameMode.EASY, store.lastMode)
        assertTrue(store.soundEnabled)
        assertEquals(1.0f, store.keyboardScale, 0.0001f)

        store.themeMode = ThemeMode.DARK
        store.hapticsEnabled = false
        store.colorBlindAssist = true
        store.soundEnabled = false
        store.keyboardScale = 1.25f
        store.hasSeenHowTo = true
        store.lastMode = GameMode.HARD

        val reopened = GameStore(context)
        assertEquals(ThemeMode.DARK, reopened.themeMode)
        assertFalse(reopened.hapticsEnabled)
        assertTrue(reopened.colorBlindAssist)
        assertFalse(reopened.soundEnabled)
        assertEquals(1.25f, reopened.keyboardScale, 0.0001f)
        assertTrue(reopened.hasSeenHowTo)
        assertEquals(GameMode.HARD, reopened.lastMode)

        // The keyboard height slider is clamped to its supported range.
        reopened.keyboardScale = 9f
        assertEquals(GameStore.MAX_KEYBOARD_SCALE, GameStore(context).keyboardScale, 0.0001f)
        reopened.keyboardScale = 0.1f
        assertEquals(GameStore.MIN_KEYBOARD_SCALE, GameStore(context).keyboardScale, 0.0001f)
    }

    @Test
    fun miniStatsAndMiniDailyResultsRoundTrip() {
        val stats = mapOf(
            MiniGame.HIVE to MiniStats(played = 3, wins = 2, currentStreak = 1, maxStreak = 2, bestScore = 48),
            MiniGame.GROUPS to MiniStats(played = 1, wins = 0, currentStreak = 0, maxStreak = 0, bestScore = 0),
        )
        store.saveMiniStats(stats)
        assertEquals(stats, GameStore(context).loadMiniStats())

        val date = "2026-12-26"
        val results = mapOf(
            date to linkedMapOf(
                MiniGame.HIVE to MiniResult(date, MiniGame.HIVE, won = true, score = 40, moves = 11, summary = "40 points · 11 words · Solid", hintUsed = false),
                MiniGame.GROUPS to MiniResult(date, MiniGame.GROUPS, won = false, score = 0, moves = 4, summary = "Out of tries · 1/4 groups", hintUsed = true),
            ),
        )
        store.saveMiniDailyResults(results)
        val loaded = GameStore(context).loadMiniDailyResults()
        assertEquals(results, loaded)
    }

    @Test
    fun resetAlsoClearsMiniRecordsButKeepsNewPreferences() {
        val date = "2026-12-26"
        store.saveMiniStats(mapOf(MiniGame.SWAP to MiniStats(played = 1, wins = 1, currentStreak = 1, maxStreak = 1, bestScore = 72)))
        store.saveMiniDailyResults(mapOf(date to mapOf(MiniGame.LADDER to MiniResult(date, MiniGame.LADDER, won = true, score = 100, moves = 4, summary = "4 steps"))))
        store.soundEnabled = false
        store.keyboardScale = 1.35f
        store.resetProgress()
        val reopened = GameStore(context)
        assertTrue(reopened.loadMiniStats().isEmpty())
        assertTrue(reopened.loadMiniDailyResults().isEmpty())
        assertFalse(reopened.soundEnabled)
        assertEquals(1.35f, reopened.keyboardScale, 0.0001f)
    }

    @Test
    fun statsRoundTripIncludingPerModeBlocks() {
        var stats = GameStats()
        stats = stats.record(GameMode.EASY, true, 2, false)
        stats = stats.record(GameMode.MEDIUM, false, 6, false)
        stats = stats.record(GameMode.HARD, true, 4, true)
        store.saveStats(stats)

        val loaded = GameStore(context).loadStats()
        assertEquals(stats.overall, loaded.overall)
        GameMode.entries.forEach { mode ->
            assertEquals(stats.mode(mode), loaded.mode(mode))
        }
        assertEquals(listOf(0, 1, 0, 0, 0, 0), loaded.mode(GameMode.EASY).distribution)
        assertEquals(1, loaded.mode(GameMode.HARD).hintGames)
        assertEquals(0, loaded.mode(GameMode.HARD).winsWithoutHint) // the only Hard win used a hint
    }

    @Test
    fun dailyResultsRoundTrip() {
        val date = "2026-12-25"
        val results: DailyResults = mapOf(
            date to linkedMapOf(
                GameMode.EASY to DailyResult(date, GameMode.EASY, true, listOf("CRAB", "FIRE"), false),
                GameMode.HARD to DailyResult(date, GameMode.HARD, false, listOf("PLANET", "GARDEN"), true),
            ),
            "2026-12-24" to mapOf(
                GameMode.MEDIUM to DailyResult("2026-12-24", GameMode.MEDIUM, true, listOf("CRANE"), true),
            ),
        )
        store.saveDailyResults(results)
        val loaded = GameStore(context).loadDailyResults()
        assertEquals(results, loaded)
    }

    @Test
    fun badgesRoundTrip() {
        store.saveUnlockedBadges(mapOf("first_steps" to 1000L, "lucky_one" to 2000L))
        assertEquals(mapOf("first_steps" to 1000L, "lucky_one" to 2000L), GameStore(context).loadUnlockedBadges())
    }

    @Test
    fun activeGamesRoundTripForEveryMode() {
        for (mode in GameMode.entries) {
            val answer = when (mode) {
                GameMode.EASY -> "MINT"
                GameMode.MEDIUM -> "CRANE"
                GameMode.HARD -> "GARDEN"
            }
            val guessWords = when (mode) {
                GameMode.EASY -> listOf("CRAB", "SLOT")
                GameMode.MEDIUM -> listOf("SLATE", "PLUMB")
                GameMode.HARD -> listOf("PLANET", "CRADLE")
            }
            val game = ActiveGame(
                mode = mode,
                kind = PuzzleKind.DAILY,
                dateKey = "2026-12-25",
                answer = answer,
                guesses = guessWords.map { GameEngine.buildGuess(it, answer) },
                hintPos = 2,
                hintUsed = true,
            )
            store.saveActive(game)
            val loaded = GameStore(context).loadActive(mode)
            assertEquals(game, loaded)
        }
    }

    @Test
    fun completedActiveGameIsDerivedFromGuesses() {
        val win = ActiveGame(
            mode = GameMode.EASY,
            kind = PuzzleKind.FREE,
            answer = "MINT",
            guesses = listOf("CRAB", "MINT").map { GameEngine.buildGuess(it, "MINT") },
            hintPos = null,
            hintUsed = false,
            completed = true,
            won = true,
        )
        store.saveActive(win)
        val loadedWin = store.loadActive(GameMode.EASY)!!
        assertTrue(loadedWin.completed)
        assertTrue(loadedWin.won)
        assertTrue(loadedWin.guesses[1].isWinning)

        val lossWords = listOf("CRAB", "SLOT", "PACK", "WISP", "FIRE", "COLD")
        val loss = ActiveGame(
            mode = GameMode.EASY,
            kind = PuzzleKind.FREE,
            answer = "MINT",
            guesses = lossWords.map { GameEngine.buildGuess(it, "MINT") },
        )
        store.saveActive(loss)
        val loadedLoss = store.loadActive(GameMode.EASY)!!
        assertTrue(loadedLoss.completed)
        assertFalse(loadedLoss.won)
        assertEquals(6, loadedLoss.guesses.size)
        assertNull(loadedLoss.hintPos)
    }

    @Test
    fun recentAnswersRoundTripPerMode() {
        store.saveRecentAnswers(GameMode.EASY, listOf("MINT", "FIRE", "CRAB"))
        store.saveRecentAnswers(GameMode.HARD, listOf("GARDEN"))
        val reopened = GameStore(context)
        assertEquals(listOf("MINT", "FIRE", "CRAB"), reopened.loadRecentAnswers(GameMode.EASY))
        assertEquals(listOf("GARDEN"), reopened.loadRecentAnswers(GameMode.HARD))
        assertEquals(emptyList<String>(), reopened.loadRecentAnswers(GameMode.MEDIUM))
    }

    @Test
    fun resetProgressClearsOnlyProgressAndSavedBoards() {
        val stats = GameStats().record(GameMode.EASY, true, 3, false)
        store.saveStats(stats)
        store.saveDailyResults(mapOf("2026-12-25" to mapOf(GameMode.EASY to DailyResult("2026-12-25", GameMode.EASY, true, listOf("CRAB"), false))))
        store.saveUnlockedBadges(mapOf("first_steps" to 5L))
        store.saveActive(ActiveGame(GameMode.EASY, PuzzleKind.FREE, answer = "MINT"))
        store.saveRecentAnswers(GameMode.EASY, listOf("MINT"))
        store.themeMode = ThemeMode.DARK
        store.hapticsEnabled = false
        store.colorBlindAssist = true
        store.hasSeenHowTo = true
        store.lastMode = GameMode.MEDIUM

        store.resetProgress()

        val reopened = GameStore(context)
        assertEquals(GameStats(), reopened.loadStats())
        assertTrue(reopened.loadDailyResults().isEmpty())
        assertTrue(reopened.loadUnlockedBadges().isEmpty())
        assertTrue(reopened.loadMiniStats().isEmpty())
        assertTrue(reopened.loadMiniDailyResults().isEmpty())
        assertNull(reopened.loadActive(GameMode.EASY))
        assertTrue(reopened.loadRecentAnswers(GameMode.EASY).isEmpty())
        // Preferences survive a reset.
        assertEquals(ThemeMode.DARK, reopened.themeMode)
        assertFalse(reopened.hapticsEnabled)
        assertTrue(reopened.colorBlindAssist)
        assertTrue(reopened.hasSeenHowTo)
        assertEquals(GameMode.MEDIUM, reopened.lastMode)
    }

    @Test
    fun corruptedJsonFallsBackToDefaults() {
        val prefs = context.getSharedPreferences(GameStore.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("stats_v1", "{not json")
            .putString("daily_v1", "[]")
            .putString("badges_v1", "oops")
            .putString("active_v1_easy", "{broken")
            .putString("recent_v1_easy", "???")
            .putString("mini_stats_v1", "not json")
            .putString("mini_daily_v1", "[]")
            .commit()
        val reopened = GameStore(context)
        assertEquals(GameStats(), reopened.loadStats())
        assertTrue(reopened.loadDailyResults().isEmpty())
        assertTrue(reopened.loadUnlockedBadges().isEmpty())
        assertTrue(reopened.loadMiniStats().isEmpty())
        assertTrue(reopened.loadMiniDailyResults().isEmpty())
        assertTrue(reopened.loadMiniStats().isEmpty())
        assertTrue(reopened.loadMiniDailyResults().isEmpty())
        assertNull(reopened.loadActive(GameMode.EASY))
        assertTrue(reopened.loadRecentAnswers(GameMode.EASY).isEmpty())
    }

    @Test
    fun statsSanitizerRepairsImpossibleValues() {
        val prefs = context.getSharedPreferences(GameStore.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(
            "stats_v1",
            """{"overall":{"played":2,"wins":9,"currentStreak":4,"maxStreak":1,"distribution":[1,-2],"winsWithoutHint":-1,"hintGames":-3}}""",
        ).commit()
        val loaded = GameStore(context).loadStats()
        assertEquals(2, loaded.overall.played)
        assertEquals(2, loaded.overall.wins)
        assertEquals(4, loaded.overall.maxStreak)
        assertEquals(6, loaded.overall.distribution.size)
        assertEquals(0, loaded.overall.winsWithoutHint)
        assertEquals(0, loaded.overall.hintGames)
        assertEquals(3, loaded.sanitized().byMode.size)
        assertEquals(StatsBlock(), loaded.mode(GameMode.HARD))
    }
}
