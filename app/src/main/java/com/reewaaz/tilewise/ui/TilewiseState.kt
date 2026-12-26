package com.reewaaz.tilewise.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.reewaaz.tilewise.core.Achievements
import com.reewaaz.tilewise.core.Badge
import com.reewaaz.tilewise.core.DailyMetrics
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.DailyResult
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.GameStats
import com.reewaaz.tilewise.core.MiniDailyResults
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.MiniResult
import com.reewaaz.tilewise.core.MiniStats
import com.reewaaz.tilewise.core.MiniStatsMap
import com.reewaaz.tilewise.core.PuzzleKind
import com.reewaaz.tilewise.core.PuzzleRepository
import com.reewaaz.tilewise.core.WordEntry
import com.reewaaz.tilewise.core.WordRepository
import com.reewaaz.tilewise.data.GameStore
import com.reewaaz.tilewise.data.ThemeMode
import java.time.LocalDate
import kotlin.random.Random

enum class AppScreen { GAME, MINIGAME, DAILY, INSIGHTS, SETTINGS }

enum class InsightsTab(val label: String) {
    STATS("Stats"), BADGES("Badges"), LIBRARY("Word bank")
}

enum class LibraryCorpus(val label: String) {
    ANSWERS("Playable"), ALL("All words")
}

/**
 * Root app state. Owns immutable snapshots of persisted data (stats, dailies, badges,
 * settings), one [GameController] per Word Guess mode and one [MiniController] per extra puzzle.
 */
class TilewiseState(
    context: Context,
    val random: Random = Random.Default,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
) {
    private val appContext = context.applicationContext
    val repository = WordRepository(appContext)
    val puzzleRepository = PuzzleRepository(appContext)
    val store = GameStore(appContext)

    val today: LocalDate get() = todayProvider()

    var themeMode by mutableStateOf(store.themeMode)
    var hapticsEnabled by mutableStateOf(store.hapticsEnabled)
    var colorBlindAssist by mutableStateOf(store.colorBlindAssist)
    var soundEnabled by mutableStateOf(store.soundEnabled)
    var keyboardScale by mutableStateOf(store.keyboardScale)
    var hasSeenHowTo by mutableStateOf(store.hasSeenHowTo)
    var showHowTo by mutableStateOf(!store.hasSeenHowTo)

    var screen by mutableStateOf(AppScreen.GAME)
    var insightsTab by mutableStateOf(InsightsTab.STATS)
    var statsModeFilter by mutableStateOf<GameMode?>(null)
    var libraryQuery by mutableStateOf("")
    var libraryCorpus by mutableStateOf(LibraryCorpus.ANSWERS)
    var libraryLength by mutableStateOf<Int?>(null)

    var stats by mutableStateOf(store.loadStats())
    var dailyResults by mutableStateOf(store.loadDailyResults())
    var unlockedBadges by mutableStateOf<Map<String, Long>>(store.loadUnlockedBadges())
    var miniStats by mutableStateOf<MiniStatsMap>(store.loadMiniStats())
    var miniDailyResults by mutableStateOf<MiniDailyResults>(store.loadMiniDailyResults())

    var currentMode by mutableStateOf(store.lastMode)
    var activeMiniGame by mutableStateOf<MiniGame?>(null)
    var showGameSwitcher by mutableStateOf(false)
    var dailyResultNotice by mutableStateOf<MiniResult?>(null)

    val controllers = mutableStateMapOf<GameMode, GameController>()
    val miniControllers = mutableStateMapOf<MiniGame, MiniController>()

    /** Loaded lazily; the full dictionary is only built when the Word bank tab opens. */
    val allEntries: List<WordEntry> by lazy(LazyThreadSafetyMode.NONE) { repository.allEntries() }

    init {
        controllers[currentMode] = buildController(currentMode)
    }

    val currentController: GameController get() = controllers.getValue(currentMode)
    val currentMiniController: MiniController
        get() = miniControllers.getValue(activeMiniGame ?: MiniGame.HIVE)

    private fun buildController(mode: GameMode): GameController = GameController(
        mode = mode,
        repository = repository,
        store = store,
        recordResult = { m, kind, dateKey, won, guessCount, hintUsed, guessWords ->
            recordGameResult(m, kind, dateKey, won, guessCount, hintUsed, guessWords)
        },
        random = random,
        todayDate = today,
    )

    private fun controllerFor(mode: GameMode): GameController =
        controllers.getOrPut(mode) { buildController(mode) }

    private fun buildMiniController(game: MiniGame): MiniController {
        val onResult: (MiniResult) -> Unit = { recordMiniResult(it) }
        return when (game) {
            MiniGame.HIVE -> HiveController(repository, puzzleRepository, random, today, onResult)
            MiniGame.SCRAMBLE -> ScrambleController(repository, puzzleRepository, random, today, onResult)
            MiniGame.LADDER -> LadderController(repository, puzzleRepository, random, today, onResult)
            MiniGame.GROUPS -> GroupsController(repository, puzzleRepository, random, today, onResult)
            MiniGame.SWAP -> SwapController(repository, puzzleRepository, random, today, onResult)
        }
    }

    fun miniController(game: MiniGame): MiniController =
        miniControllers.getOrPut(game) { buildMiniController(game) }

    // --------------------------------------------------------------- game result

    private fun recordGameResult(
        mode: GameMode,
        kind: PuzzleKind,
        dateKey: String?,
        won: Boolean,
        guessCount: Int,
        hintUsed: Boolean,
        guessWords: List<String>,
    ): List<Badge> {
        val newStats = stats.record(mode, won, guessCount, hintUsed)
        stats = newStats
        store.saveStats(newStats)

        if (kind == PuzzleKind.DAILY && dateKey != null) {
            val result = DailyResult(
                dateKey = dateKey,
                mode = mode,
                won = won,
                guesses = guessWords,
                hintUsed = hintUsed,
            )
            val updated = dailyResults.toMutableMap()
            val byMode = (updated[dateKey] ?: emptyMap()).toMutableMap()
            byMode[mode] = result
            updated[dateKey] = byMode
            dailyResults = updated
            store.saveDailyResults(updated)
        }

        return unlockAchievements()
    }

    private fun recordMiniResult(result: MiniResult) {
        val previous = miniStats[result.game] ?: MiniStats()
        val updatedStats = miniStats + (result.game to previous.record(result.won, result.score))
        miniStats = updatedStats
        store.saveMiniStats(updatedStats)

        if (result.dateKey != null) {
            val updated = miniDailyResults.toMutableMap()
            val byGame = (updated[result.dateKey] ?: emptyMap()).toMutableMap()
            byGame[result.game] = result
            updated[result.dateKey] = byGame
            miniDailyResults = updated
            store.saveMiniDailyResults(updated)
        }
        unlockAchievements()
    }

    private fun unlockAchievements(): List<Badge> {
        val badgeMap = unlockedBadges.toMutableMap()
        val newlyUnlocked = Achievements.unlockNew(
            stats = stats,
            dailyResults = dailyResults,
            unlocked = badgeMap,
            today = today,
            extraSolvedDates = miniSolvedDates(),
        )
        if (newlyUnlocked.isNotEmpty()) {
            unlockedBadges = badgeMap
            store.saveUnlockedBadges(badgeMap)
        }
        return newlyUnlocked
    }

    // ------------------------------------------------------------------ navigation

    fun selectMode(mode: GameMode) {
        if (mode != currentMode) {
            controllerFor(mode)
            currentMode = mode
            store.lastMode = mode
        }
    }

    fun goToWordGuess(mode: GameMode) {
        selectMode(mode)
        showGameSwitcher = false
        screen = AppScreen.GAME
    }

    fun openDaily(mode: GameMode, date: LocalDate = today) {
        val controller = controllerFor(mode)
        currentMode = mode
        store.lastMode = mode
        controller.startDaily(date)
        showGameSwitcher = false
        screen = AppScreen.GAME
    }

    fun playFree(mode: GameMode) {
        val controller = controllerFor(mode)
        currentMode = mode
        store.lastMode = mode
        controller.startFree()
        showGameSwitcher = false
        screen = AppScreen.GAME
    }

    /** Opens a mini game, keeping its in-memory board (or starting a fresh free board). */
    fun switchToMini(game: MiniGame) {
        miniController(game)
        activeMiniGame = game
        showGameSwitcher = false
        screen = AppScreen.MINIGAME
    }

    fun playMiniFree(game: MiniGame) {
        val controller = miniController(game)
        activeMiniGame = game
        controller.startFree()
        showGameSwitcher = false
        screen = AppScreen.MINIGAME
    }

    /**
     * Daily mini-game entry point. Resumes a live board, shows a summary if today's puzzle was
     * already finished earlier, or starts a fresh deterministic daily puzzle.
     */
    fun openMiniDaily(game: MiniGame, date: LocalDate = today) {
        val controller = miniController(game)
        val key = DailyPuzzle.dateKey(date)
        val previous = miniDailyResults[key]?.get(game)
        if (controller.matches(PuzzleKind.DAILY, key)) {
            activeMiniGame = game
            controller.startDaily(date) // resumes; reopens its result overlay if it was completed
            showGameSwitcher = false
            screen = AppScreen.MINIGAME
        } else if (previous != null) {
            dailyResultNotice = previous
        } else {
            activeMiniGame = game
            controller.startDaily(date)
            showGameSwitcher = false
            screen = AppScreen.MINIGAME
        }
    }

    fun dismissDailyResultNotice() {
        dailyResultNotice = null
    }

    fun openGameSwitcher() {
        showGameSwitcher = true
    }

    fun dismissGameSwitcher() {
        showGameSwitcher = false
    }

    fun openDailyHub() {
        showGameSwitcher = false
        screen = AppScreen.DAILY
    }

    fun openInsights(tab: InsightsTab? = null) {
        if (tab != null) insightsTab = tab
        showGameSwitcher = false
        screen = AppScreen.INSIGHTS
    }

    fun openSettings() {
        showGameSwitcher = false
        screen = AppScreen.SETTINGS
    }

    fun goBack() {
        screen = AppScreen.GAME
    }

    // -------------------------------------------------------------------- settings

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        store.themeMode = mode
    }

    fun updateHaptics(enabled: Boolean) {
        hapticsEnabled = enabled
        store.hapticsEnabled = enabled
    }

    fun updateColorBlindAssist(enabled: Boolean) {
        colorBlindAssist = enabled
        store.colorBlindAssist = enabled
    }

    fun updateSound(enabled: Boolean) {
        soundEnabled = enabled
        store.soundEnabled = enabled
    }

    fun updateKeyboardScale(scale: Float) {
        val clamped = scale.coerceIn(GameStore.MIN_KEYBOARD_SCALE, GameStore.MAX_KEYBOARD_SCALE)
        keyboardScale = clamped
        store.keyboardScale = clamped
    }

    fun openHowTo() {
        showHowTo = true
    }

    fun dismissHowTo() {
        showHowTo = false
        if (!hasSeenHowTo) {
            hasSeenHowTo = true
            store.hasSeenHowTo = true
        }
    }

    // ------------------------------------------------------------------- daily data

    fun dailyResultForToday(mode: GameMode): DailyResult? =
        dailyResults[DailyPuzzle.dateKey(today)]?.get(mode)

    fun miniDailyResultForToday(game: MiniGame): MiniResult? =
        miniDailyResults[DailyPuzzle.dateKey(today)]?.get(game)

    /** True while at least one of today's eight puzzles has no recorded result yet. */
    fun hasUnfinishedDailyToday(): Boolean {
        val key = DailyPuzzle.dateKey(today)
        val wordDone = GameMode.entries.all { dailyResults[key]?.get(it) != null }
        val miniDone = MiniGame.entries.all { miniDailyResults[key]?.get(it) != null }
        return !(wordDone && miniDone)
    }

    fun miniSolvedDates(): Set<LocalDate> =
        miniDailyResults.entries.mapNotNull { (key, byGame) ->
            if (byGame.values.any { it.won }) DailyPuzzle.parseDateKeyOrNull(key) else null
        }.toSet()

    fun allDailySolvedDates(): Set<LocalDate> =
        DailyMetrics.solvedDates(dailyResults) + miniSolvedDates()

    fun dailyStreak(): Int = DailyMetrics.currentStreakFromDates(allDailySolvedDates(), today)

    fun bestDailyStreak(): Int = DailyMetrics.bestStreakFromDates(allDailySolvedDates())

    fun playedTodayCount(): Int {
        val key = DailyPuzzle.dateKey(today)
        val wordPlayed = GameMode.entries.count { dailyResults[key]?.get(it) != null }
        val miniPlayed = MiniGame.entries.count { miniDailyResults[key]?.get(it) != null }
        return wordPlayed + miniPlayed
    }

    fun solvedTodayCount(): Int {
        val key = DailyPuzzle.dateKey(today)
        val wordSolved = GameMode.entries.count { dailyResults[key]?.get(it)?.won == true }
        val miniSolved = MiniGame.entries.count { miniDailyResults[key]?.get(it)?.won == true }
        return wordSolved + miniSolved
    }

    // ---------------------------------------------------------------------- reset

    /** Clears stats, badges, daily history, saved boards and mini records; keeps preferences. */
    fun resetProgress() {
        store.resetProgress()
        stats = GameStats()
        dailyResults = emptyMap()
        unlockedBadges = emptyMap()
        miniStats = emptyMap()
        miniDailyResults = emptyMap()
        controllers.clear()
        miniControllers.clear()
        activeMiniGame = null
        dailyResultNotice = null
        controllers[currentMode] = buildController(currentMode)
    }
}
