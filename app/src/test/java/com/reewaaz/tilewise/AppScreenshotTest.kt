package com.reewaaz.tilewise

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tilewise.core.Achievements
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.DailyResult
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.GameStats
import com.reewaaz.tilewise.core.KeyPress
import com.reewaaz.tilewise.core.LadderEngine
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.MiniResult
import com.reewaaz.tilewise.core.MiniStats
import com.reewaaz.tilewise.data.GameStore
import com.reewaaz.tilewise.data.ThemeMode
import com.reewaaz.tilewise.ui.GroupsController
import com.reewaaz.tilewise.ui.HiveController
import com.reewaaz.tilewise.ui.InsightsTab
import com.reewaaz.tilewise.ui.LadderController
import com.reewaaz.tilewise.ui.ScrambleController
import com.reewaaz.tilewise.ui.SwapController
import com.reewaaz.tilewise.ui.MiniController
import com.reewaaz.tilewise.ui.TilewiseApp
import com.reewaaz.tilewise.ui.TilewiseState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import kotlin.random.Random

/** Renders real Compose screens through Robolectric for visual review. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class AppScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/snapshots").apply { mkdirs() }
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 12, 25)

    private fun save(bitmap: Bitmap, name: String) {
        FileOutputStream(File(outDir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun capture(name: String, settleMillis: Long = 1100) {
        Thread.sleep(settleMillis)
        compose.waitForIdle()
        compose.activityRule.scenario.onActivity { activity ->
            val view: View = activity.window.decorView
            if (view.width == 0 || view.height == 0) return@onActivity
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            save(bitmap, name)
        }
    }

    private fun seed(store: GameStore) {
        var stats = GameStats()
        val sequence = listOf(
            Triple(GameMode.EASY, true, 3),
            Triple(GameMode.EASY, true, 4),
            Triple(GameMode.EASY, false, 6),
            Triple(GameMode.EASY, true, 2),
            Triple(GameMode.MEDIUM, true, 3),
            Triple(GameMode.MEDIUM, true, 5),
            Triple(GameMode.HARD, true, 4),
            Triple(GameMode.HARD, true, 6),
            Triple(GameMode.EASY, true, 1),
            Triple(GameMode.MEDIUM, true, 4),
            Triple(GameMode.MEDIUM, false, 6),
            Triple(GameMode.HARD, true, 5),
            Triple(GameMode.EASY, true, 3),
            Triple(GameMode.EASY, true, 2),
            Triple(GameMode.MEDIUM, true, 3),
            Triple(GameMode.HARD, true, 4),
            Triple(GameMode.EASY, true, 4),
            Triple(GameMode.MEDIUM, true, 2),
            Triple(GameMode.HARD, false, 6),
            Triple(GameMode.EASY, true, 3),
        )
        sequence.forEachIndexed { index, (mode, won, guesses) ->
            stats = stats.record(mode, won, guesses, hintUsed = index == 4 || index == 13)
        }
        store.saveStats(stats)

        val dailies = mutableMapOf<String, MutableMap<GameMode, DailyResult>>()
        fun daily(date: LocalDate, mode: GameMode, won: Boolean, guesses: Int, hint: Boolean = false) {
            val words = when (mode) {
                GameMode.EASY -> listOf("CRAB", "SLOT", "FIRE", "MINT", "WISP", "PACK")
                GameMode.MEDIUM -> listOf("CRANE", "SLATE", "PLUMB", "MINTY", "SPOUT", "MELON")
                GameMode.HARD -> listOf("PLANET", "CRADLE", "MUSKET", "ROCKET", "SILVER", "GARDEN")
            }.take(guesses.coerceAtMost(6))
            val key = date.toString()
            dailies.getOrPut(key) { linkedMapOf() }[mode] = DailyResult(key, mode, won, words, hint)
        }
        // A five-day run earlier in the month, then a gap, then a current four-day streak.
        for (day in 15..19) daily(LocalDate.of(2026, 12, day), GameMode.EASY, true, (day % 4) + 1)
        daily(LocalDate.of(2026, 12, 22), GameMode.EASY, true, 4)
        daily(LocalDate.of(2026, 12, 22), GameMode.HARD, true, 5)
        daily(LocalDate.of(2026, 12, 23), GameMode.EASY, true, 2)
        daily(LocalDate.of(2026, 12, 23), GameMode.MEDIUM, false, 6)
        daily(LocalDate.of(2026, 12, 24), GameMode.EASY, true, 3)
        daily(LocalDate.of(2026, 12, 24), GameMode.MEDIUM, true, 4)
        daily(LocalDate.of(2026, 12, 24), GameMode.HARD, true, 5)
        daily(LocalDate.of(2026, 12, 25), GameMode.EASY, true, 3)
        daily(LocalDate.of(2026, 12, 25), GameMode.MEDIUM, true, 4)
        store.saveDailyResults(dailies)

        val unlocked = store.loadUnlockedBadges()
        Achievements.unlockNew(stats, dailies, unlocked, nowMillis = 1_798_000_000_000L, today = today)
        if ("daily_devotee" !in unlocked) unlocked["daily_devotee"] = 1_798_000_000_000L
        store.saveUnlockedBadges(unlocked)

        // Extra puzzles: stats for the puzzle shelf + a few daily results for the hub and calendar.
        store.saveMiniStats(
            mapOf(
                MiniGame.HIVE to MiniStats(played = 9, wins = 7, currentStreak = 2, maxStreak = 4, bestScore = 52),
                MiniGame.SCRAMBLE to MiniStats(played = 6, wins = 4, currentStreak = 1, maxStreak = 3, bestScore = 24),
                MiniGame.LADDER to MiniStats(played = 8, wins = 8, currentStreak = 3, maxStreak = 5, bestScore = 100),
                MiniGame.GROUPS to MiniStats(played = 5, wins = 3, currentStreak = 0, maxStreak = 2, bestScore = 75),
                MiniGame.SWAP to MiniStats(played = 4, wins = 2, currentStreak = 1, maxStreak = 2, bestScore = 74),
            ),
        )
        val miniDaily = linkedMapOf<String, MutableMap<MiniGame, MiniResult>>()
        fun mini(date: LocalDate, game: MiniGame, won: Boolean, score: Int, moves: Int, summary: String, hint: Boolean = false) {
            val key = date.toString()
            miniDaily.getOrPut(key) { linkedMapOf() }[game] = MiniResult(key, game, won, score, moves, summary, hint)
        }
        mini(LocalDate.of(2026, 12, 23), MiniGame.SCRAMBLE, true, 18, 8, "8 words · 18 points")
        mini(LocalDate.of(2026, 12, 24), MiniGame.HIVE, true, 45, 10, "45 points · 10 words · Solid")
        mini(LocalDate.of(2026, 12, 24), MiniGame.LADDER, true, 100, 4, "4 steps")
        mini(LocalDate.of(2026, 12, 25), MiniGame.HIVE, true, 48, 11, "48 points · 11 words · Solid")
        mini(LocalDate.of(2026, 12, 25), MiniGame.SCRAMBLE, true, 21, 9, "9 words · 21 points")
        mini(LocalDate.of(2026, 12, 25), MiniGame.LADDER, true, 88, 4, "4 steps · hint used", hint = true)
        store.saveMiniDailyResults(miniDaily)
    }

    private fun freshState(dark: Boolean = false, seeded: Boolean = true, seenHowTo: Boolean = true): TilewiseState {
        context.getSharedPreferences(GameStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        val store = GameStore(context)
        store.hasSeenHowTo = seenHowTo
        if (seeded) seed(store)
        if (dark) store.themeMode = ThemeMode.DARK
        return TilewiseState(context, random = Random(7), todayProvider = { today })
    }

    private fun TilewiseState.playGuess(word: String) {
        val controller = currentController
        val before = controller.guesses.size
        word.forEach { controller.onKey(KeyPress.Letter(it)) }
        controller.onKey(KeyPress.Enter)
        check(controller.guesses.size == before + 1) { "Guess $word was rejected for mode ${controller.mode}" }
    }

    private fun TilewiseState.playAndReveal(word: String) {
        playGuess(word)
        currentController.completeReveal()
    }

    private fun TilewiseState.typeDraft(draft: String) {
        draft.forEach { currentController.onKey(KeyPress.Letter(it)) }
    }

    private fun TilewiseState.chooseGuess(candidates: List<String>): String =
        candidates.firstOrNull { it != currentController.answer && runCatching { repository.isValid(it, currentController.mode.length) }.getOrDefault(false) }
            ?: candidates.first()

    @Test
    fun gameEasy() {
        val state = freshState()
        state.playAndReveal(state.chooseGuess(listOf("CRAB", "PACK", "WISP")))
        state.playAndReveal(state.chooseGuess(listOf("SLOT", "MINT", "FIRE")))
        state.typeDraft("FI")
        compose.setContent { TilewiseApp(state) }
        capture("01_game_easy.png")
    }

    @Test
    fun gameMedium() {
        val state = freshState()
        state.selectMode(GameMode.MEDIUM)
        state.playAndReveal(state.chooseGuess(listOf("CRANE", "SLATE", "MELON")))
        state.playAndReveal(state.chooseGuess(listOf("SLATE", "SPOUT", "PLUMB")))
        state.playAndReveal(state.chooseGuess(listOf("MINTY", "MELON", "CRANE")))
        state.typeDraft("PL")
        compose.setContent { TilewiseApp(state) }
        capture("02_game_medium.png")
    }

    @Test
    fun gameHard() {
        val state = freshState()
        state.selectMode(GameMode.HARD)
        state.playAndReveal(state.chooseGuess(listOf("PLANET", "SILVER", "GARDEN")))
        state.playAndReveal(state.chooseGuess(listOf("CRADLE", "FLOWER", "BRIDGE")))
        state.typeDraft("RO")
        compose.setContent { TilewiseApp(state) }
        capture("03_game_hard.png")
    }

    @Test
    fun gameHardDark() {
        val state = freshState(dark = true)
        state.selectMode(GameMode.HARD)
        state.playAndReveal(state.chooseGuess(listOf("PLANET", "SILVER", "GARDEN")))
        state.playAndReveal(state.chooseGuess(listOf("CRADLE", "FLOWER", "BRIDGE")))
        state.typeDraft("ST")
        compose.setContent { TilewiseApp(state) }
        capture("04_game_hard_dark.png")
    }

    @Test
    fun howToPlay() {
        val state = freshState(seeded = false, seenHowTo = false)
        compose.setContent { TilewiseApp(state) }
        capture("05_how_to_play.png")
    }

    @Test
    fun resultOverlay() {
        val state = freshState()
        state.playAndReveal(state.chooseGuess(listOf("CRAB", "WISP", "PACK")))
        state.playAndReveal(state.chooseGuess(listOf("SLOT", "FIRE", "MINT")))
        state.playAndReveal(state.currentController.answer)
        state.currentController.openResultSheet()
        compose.setContent { TilewiseApp(state) }
        capture("06_result_win.png")
    }

    @Test
    fun resultOverlayDark() {
        val state = freshState(dark = true)
        state.selectMode(GameMode.HARD)
        state.playAndReveal(state.chooseGuess(listOf("PLANET", "ROCKET", "GARDEN")))
        state.playAndReveal(state.chooseGuess(listOf("CRADLE", "FLOWER", "BRIDGE")))
        state.playAndReveal(state.chooseGuess(listOf("SILVER", "STONE", "LIGHT")))
        state.playAndReveal(state.currentController.answer)
        state.currentController.openResultSheet()
        compose.setContent { TilewiseApp(state) }
        capture("07_result_hard_dark.png")
    }

    @Test
    fun dailyScreen() {
        val state = freshState()
        state.openDailyHub()
        compose.setContent { TilewiseApp(state) }
        capture("08_daily.png")
    }

    @Test
    fun dailyDark() {
        val state = freshState(dark = true)
        state.openDailyHub()
        compose.setContent { TilewiseApp(state) }
        capture("09_daily_dark.png")
    }

    @Test
    fun statsTab() {
        val state = freshState()
        state.openInsights(InsightsTab.STATS)
        compose.setContent { TilewiseApp(state) }
        capture("10_stats.png")
    }

    @Test
    fun statsTabScrolled() {
        val state = freshState()
        state.openInsights(InsightsTab.STATS)
        compose.setContent { TilewiseApp(state) }
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction())[0].performTouchInput { swipeUp() }
        capture("11_stats_scrolled.png", settleMillis = 700)
    }

    @Test
    fun statsTabMediumFilter() {
        val state = freshState()
        state.openInsights(InsightsTab.STATS)
        state.statsModeFilter = GameMode.MEDIUM
        compose.setContent { TilewiseApp(state) }
        capture("12_stats_medium.png")
    }

    @Test
    fun statsTabDark() {
        val state = freshState(dark = true)
        state.openInsights(InsightsTab.STATS)
        compose.setContent { TilewiseApp(state) }
        capture("13_stats_dark.png")
    }

    @Test
    fun badgesTab() {
        val state = freshState()
        state.openInsights(InsightsTab.BADGES)
        compose.setContent { TilewiseApp(state) }
        capture("14_badges.png")
    }

    @Test
    fun libraryTab() {
        val state = freshState()
        state.openInsights(InsightsTab.LIBRARY)
        state.libraryQuery = "light"
        compose.setContent { TilewiseApp(state) }
        capture("15_library.png", settleMillis = 1500)
    }

    @Test
    fun libraryTabAllWords() {
        val state = freshState()
        state.openInsights(InsightsTab.LIBRARY)
        state.libraryCorpus = com.reewaaz.tilewise.ui.LibraryCorpus.ALL
        state.libraryQuery = "serendip"
        compose.setContent { TilewiseApp(state) }
        capture("16_library_all.png", settleMillis = 1500)
    }

    @Test
    fun settings() {
        val state = freshState()
        state.openSettings()
        compose.setContent { TilewiseApp(state) }
        capture("17_settings.png")
    }

    @Test
    fun settingsScrolled() {
        val state = freshState()
        state.openSettings()
        compose.setContent { TilewiseApp(state) }
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("Data & licences"))
        capture("18_settings_scrolled.png", settleMillis = 600)
    }

    @Test
    fun hintInProgress() {
        val state = freshState()
        state.playAndReveal(state.chooseGuess(listOf("CRAB", "PACK", "WISP")))
        state.typeDraft("CR")
        state.currentController.useHint()
        compose.setContent { TilewiseApp(state) }
        capture("19_hint.png")
    }

    @Test
    fun completionPanelBehindResult() {
        val state = freshState()
        state.playAndReveal(state.chooseGuess(listOf("CRAB", "WISP", "PACK")))
        state.playAndReveal(state.chooseGuess(listOf("SLOT", "FIRE", "MINT")))
        state.playAndReveal(state.currentController.answer)
        compose.setContent { TilewiseApp(state) }
        capture("20_completion_panel.png")
    }

    @Test
    fun colourBlindAssistMarkers() {
        val state = freshState()
        state.updateColorBlindAssist(true)
        state.selectMode(GameMode.HARD)
        state.playAndReveal(state.chooseGuess(listOf("PLANET", "SILVER", "GARDEN")))
        state.playAndReveal(state.chooseGuess(listOf("CRADLE", "FLOWER", "BRIDGE")))
        state.typeDraft("ST")
        compose.setContent { TilewiseApp(state) }
        capture("21_colour_blind_assist.png")
    }

    @Test
    fun emptyStats() {
        val state = freshState(seeded = false)
        state.openInsights(InsightsTab.STATS)
        compose.setContent { TilewiseApp(state) }
        capture("22_stats_empty.png")
    }

    @Test
    fun badgesScrolled() {
        val state = freshState()
        state.openInsights(InsightsTab.BADGES)
        compose.setContent { TilewiseApp(state) }
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction())[0].performTouchInput { swipeUp() }
        capture("23_badges_scrolled.png", settleMillis = 700)
    }

    // --------------------------------------------------------------- v1.1 screens

    private fun TilewiseState.submitMiniWord(controller: MiniController, word: String) {
        word.forEach { controller.onKey(KeyPress.Letter(it)) }
        controller.onKey(KeyPress.Enter)
        if (controller.resultSheetVisible) controller.dismissResultSheet()
    }

    @Test
    fun gameSwitcher() {
        val state = freshState()
        state.openGameSwitcher()
        compose.setContent { TilewiseApp(state) }
        capture("24_game_switcher.png")
    }

    @Test
    fun hiveScreen() {
        val state = freshState()
        state.switchToMini(MiniGame.HIVE)
        val c = state.miniController(MiniGame.HIVE) as HiveController
        c.useHint()
        val next = c.board.curatedWords.first { it !in c.foundSet && it.length <= 5 }
        state.submitMiniWord(c, next)
        "AR".forEach { c.onKey(KeyPress.Letter(it)) }
        compose.setContent { TilewiseApp(state) }
        capture("25_hive.png")
    }

    @Test
    fun scrambleScreen() {
        val state = freshState()
        state.switchToMini(MiniGame.SCRAMBLE)
        val c = state.miniController(MiniGame.SCRAMBLE) as ScrambleController
        state.submitMiniWord(c, c.board.curatedWords.first())
        c.board.curatedWords.getOrNull(1)?.let { if (c.draft.length + it.length <= 6) Unit }
        "ST".forEach { c.onKey(KeyPress.Letter(it)) }
        compose.setContent { TilewiseApp(state) }
        capture("26_scramble.png")
    }

    @Test
    fun ladderScreen() {
        val state = freshState()
        state.switchToMini(MiniGame.LADDER)
        val c = state.miniController(MiniGame.LADDER) as LadderController
        val path = LadderEngine.shortestPath(c.puzzle.start, c.puzzle.target, 4, state.repository)!!
        state.submitMiniWord(c, path[1])
        if (path.size > 2) path[2].take(2).forEach { c.onKey(KeyPress.Letter(it)) }
        compose.setContent { TilewiseApp(state) }
        capture("27_ladder.png")
    }

    @Test
    fun groupsScreen() {
        val state = freshState()
        state.switchToMini(MiniGame.GROUPS)
        val c = state.miniController(MiniGame.GROUPS) as GroupsController
        val puzzle = c.puzzle
        puzzle.categories[0].words.forEach { c.toggleWord(it) }
        c.submitSelection()
        puzzle.categories[1].words.take(2).forEach { c.toggleWord(it) }
        compose.setContent { TilewiseApp(state) }
        capture("28_groups.png")
    }

    @Test
    fun swapScreen() {
        val state = freshState()
        state.switchToMini(MiniGame.SWAP)
        val c = state.miniController(MiniGame.SWAP) as SwapController
        c.onTileClick(0)
        compose.setContent { TilewiseApp(state) }
        capture("29_swap.png")
    }

    @Test
    fun groupsResultOverlay() {
        val state = freshState()
        state.switchToMini(MiniGame.GROUPS)
        val c = state.miniController(MiniGame.GROUPS) as GroupsController
        val puzzle = c.puzzle
        puzzle.categories[1].words.forEach { c.toggleWord(it) }
        c.submitSelection() // one deliberate mistake
        listOf(0, 2, 3).forEach { cat ->
            puzzle.categories[cat].words.forEach { c.toggleWord(it) }
            c.submitSelection()
        }
        compose.setContent { TilewiseApp(state) }
        capture("30_mini_result.png")
    }

    @Test
    fun statsWithPuzzleShelf() {
        val state = freshState()
        state.openInsights(InsightsTab.STATS)
        compose.setContent { TilewiseApp(state) }
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction())[0].performTouchInput { swipeUp() }
        compose.onAllNodes(hasScrollAction())[0].performTouchInput { swipeUp() }
        capture("31_stats_shelf.png", settleMillis = 700)
    }

    @Test
    fun hardModeWithTallKeyboard() {
        val state = freshState()
        state.updateKeyboardScale(1.45f)
        state.selectMode(GameMode.HARD)
        state.playAndReveal(state.chooseGuess(listOf("PLANET", "SILVER", "GARDEN")))
        state.playAndReveal(state.chooseGuess(listOf("CRADLE", "FLOWER", "BRIDGE")))
        state.typeDraft("ST")
        compose.setContent { TilewiseApp(state) }
        capture("32_hard_tall_keyboard.png")
    }

    @Test
    fun settingsKeyboardControls() {
        val state = freshState()
        state.updateKeyboardScale(1.35f)
        state.openSettings()
        compose.setContent { TilewiseApp(state) }
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction())[0].performTouchInput { swipeUp() }
        capture("33_settings_keyboard.png", settleMillis = 700)
    }

    @Test
    fun dailyHubWithMiniPuzzles() {
        val state = freshState()
        state.openDailyHub()
        compose.setContent { TilewiseApp(state) }
        capture("34_daily_hub.png")
    }
}
