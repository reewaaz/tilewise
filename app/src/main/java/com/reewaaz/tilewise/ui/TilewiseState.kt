package com.reewaaz.tilewise.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.reewaaz.tilewise.core.Achievements
import com.reewaaz.tilewise.core.Badge
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.DailyResult
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.GameStats
import com.reewaaz.tilewise.core.PuzzleKind
import com.reewaaz.tilewise.core.WordEntry
import com.reewaaz.tilewise.core.WordRepository
import com.reewaaz.tilewise.data.GameStore
import com.reewaaz.tilewise.data.ThemeMode
import java.time.LocalDate
import kotlin.random.Random

enum class AppScreen { GAME, DAILY, INSIGHTS, SETTINGS }

enum class InsightsTab(val label: String) {
    STATS("Stats"), BADGES("Badges"), LIBRARY("Word bank")
}

enum class LibraryCorpus(val label: String) {
    ANSWERS("Playable"), ALL("All words")
}

/**
 * Root app state. Owns immutable snapshots of persisted data (stats, dailies, badges,
 * settings) and one [GameController] per mode. Everything is local and offline.
 */
class TilewiseState(
    context: Context,
    val random: Random = Random.Default,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
) {
    private val appContext = context.applicationContext
    val repository = WordRepository(appContext)
    val store = GameStore(appContext)

    val today: LocalDate get() = todayProvider()

    var themeMode by mutableStateOf(store.themeMode)
    var hapticsEnabled by mutableStateOf(store.hapticsEnabled)
    var colorBlindAssist by mutableStateOf(store.colorBlindAssist)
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

    var currentMode by mutableStateOf(store.lastMode)

    val controllers = mutableStateMapOf<GameMode, GameController>()

    /** Loaded lazily; the full dictionary is only built when the Word bank tab opens. */
    val allEntries: List<WordEntry> by lazy(LazyThreadSafetyMode.NONE) { repository.allEntries() }

    init {
        controllers[currentMode] = buildController(currentMode)
    }

    val currentController: GameController get() = controllers.getValue(currentMode)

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

        val badgeMap = unlockedBadges.toMutableMap()
        val newlyUnlocked = Achievements.unlockNew(
            stats = stats,
            dailyResults = dailyResults,
            unlocked = badgeMap,
            today = today,
        )
        if (newlyUnlocked.isNotEmpty()) {
            unlockedBadges = badgeMap
            store.saveUnlockedBadges(badgeMap)
        }
        return newlyUnlocked
    }

    // ------------------------------------------------------------------ navigation

    fun selectMode(mode: GameMode) {
        if (mode == currentMode) return
        controllerFor(mode)
        currentMode = mode
        store.lastMode = mode
    }

    fun openDaily(mode: GameMode, date: LocalDate = today) {
        val controller = controllerFor(mode)
        currentMode = mode
        store.lastMode = mode
        controller.startDaily(date)
        screen = AppScreen.GAME
    }

    fun playFree(mode: GameMode) {
        val controller = controllerFor(mode)
        currentMode = mode
        store.lastMode = mode
        controller.startFree()
        screen = AppScreen.GAME
    }

    fun openDailyHub() {
        screen = AppScreen.DAILY
    }

    fun openInsights(tab: InsightsTab? = null) {
        if (tab != null) insightsTab = tab
        screen = AppScreen.INSIGHTS
    }

    fun openSettings() {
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

    /** True when today still has at least one unplayed daily word. */
    fun hasUnfinishedDailyToday(): Boolean =
        GameMode.entries.any { dailyResultForToday(it) == null }

    // ---------------------------------------------------------------------- reset

    /** Clears stats, badges, daily history, saved boards and recents; keeps preferences. */
    fun resetProgress() {
        store.resetProgress()
        stats = GameStats()
        dailyResults = emptyMap()
        unlockedBadges = emptyMap()
        controllers.clear()
        controllers[currentMode] = buildController(currentMode)
    }
}
