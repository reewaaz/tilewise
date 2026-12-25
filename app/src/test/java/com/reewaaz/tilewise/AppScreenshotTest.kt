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
import com.reewaaz.tilewise.data.GameStore
import com.reewaaz.tilewise.data.ThemeMode
import com.reewaaz.tilewise.ui.InsightsTab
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
}
