package com.reewaaz.tilewise

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.KeyPress
import com.reewaaz.tilewise.core.LadderEngine
import com.reewaaz.tilewise.data.GameStore
import com.reewaaz.tilewise.ui.GroupsController
import com.reewaaz.tilewise.ui.HiveController
import com.reewaaz.tilewise.ui.InsightsTab
import com.reewaaz.tilewise.ui.LadderController
import com.reewaaz.tilewise.ui.MiniController
import com.reewaaz.tilewise.ui.SwapController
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

/** Layout checks on a compact 360 × 640 dp phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-xhdpi")
class SmallScreenScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/snapshots").apply { mkdirs() }
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 12, 25)

    private fun capture(name: String, settleMillis: Long = 1000) {
        Thread.sleep(settleMillis)
        compose.waitForIdle()
        compose.activityRule.scenario.onActivity { activity ->
            val view: View = activity.window.decorView
            if (view.width == 0 || view.height == 0) return@onActivity
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            FileOutputStream(File(outDir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun freshState(seenHowTo: Boolean = true): TilewiseState {
        context.getSharedPreferences(GameStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        val store = GameStore(context)
        store.hasSeenHowTo = seenHowTo
        return TilewiseState(context, random = Random(7), todayProvider = { today })
    }

    private fun TilewiseState.playCandidate(candidates: List<String>) {
        val c = currentController
        val word = candidates.firstOrNull { it != c.answer && repository.isValid(it, c.mode.length) } ?: candidates.first()
        word.forEach { c.onKey(KeyPress.Letter(it)) }
        c.onKey(KeyPress.Enter)
        check(c.guesses.isNotEmpty())
        c.completeReveal()
    }

    private fun TilewiseState.typeDraft(draft: String) {
        draft.forEach { currentController.onKey(KeyPress.Letter(it)) }
    }

    @Test
    fun smallHardBoard() {
        val state = freshState()
        state.selectMode(GameMode.HARD)
        state.playCandidate(listOf("PLANET", "SILVER", "GARDEN"))
        state.playCandidate(listOf("CRADLE", "FLOWER", "BRIDGE"))
        state.typeDraft("ST")
        compose.setContent { TilewiseApp(state) }
        capture("small_01_hard.png")
    }

    @Test
    fun smallMediumBoard() {
        val state = freshState()
        state.selectMode(GameMode.MEDIUM)
        state.playCandidate(listOf("CRANE", "SLATE", "MELON"))
        state.playCandidate(listOf("SLATE", "SPOUT", "PLUMB"))
        state.playCandidate(listOf("MINTY", "MELON", "CRANE"))
        state.typeDraft("PL")
        compose.setContent { TilewiseApp(state) }
        capture("small_02_medium.png")
    }

    @Test
    fun smallHowToPlay() {
        val state = freshState(seenHowTo = false)
        compose.setContent { TilewiseApp(state) }
        capture("small_03_how_to.png")
    }

    @Test
    fun smallResultOverlay() {
        val state = freshState()
        state.playCandidate(listOf("CRAB", "WISP", "PACK"))
        state.playCandidate(listOf("SLOT", "FIRE", "MINT"))
        val c = state.currentController
        c.answer.forEach { c.onKey(KeyPress.Letter(it)) }
        c.onKey(KeyPress.Enter)
        c.completeReveal()
        c.openResultSheet()
        compose.setContent { TilewiseApp(state) }
        capture("small_04_result.png")
    }

    @Test
    fun smallDailyAndStatsScreens() {
        val state = freshState()
        state.openDailyHub()
        compose.setContent { TilewiseApp(state) }
        capture("small_05_daily.png")
    }

    @Test
    fun smallSettingsScreen() {
        val state = freshState()
        state.openSettings()
        compose.setContent { TilewiseApp(state) }
        capture("small_06_settings.png")
    }

    @Test
    fun smallInsightsScreen() {
        val state = freshState()
        state.openInsights(InsightsTab.STATS)
        compose.setContent { TilewiseApp(state) }
        capture("small_07_stats.png")
    }

    // ------------------------------------------------------------- v1.1 screens

    private fun submitMiniWord(controller: MiniController, word: String) {
        word.forEach { controller.onKey(KeyPress.Letter(it)) }
        controller.onKey(KeyPress.Enter)
    }

    @Test
    fun smallHiveBoard() {
        val state = freshState()
        state.switchToMini(MiniGame.HIVE)
        val c = state.miniController(MiniGame.HIVE) as HiveController
        submitMiniWord(c, c.board.curatedWords.first())
        "AR".forEach { c.onKey(KeyPress.Letter(it)) }
        compose.setContent { TilewiseApp(state) }
        capture("small_08_hive.png")
    }

    @Test
    fun smallLadderBoard() {
        val state = freshState()
        state.switchToMini(MiniGame.LADDER)
        val c = state.miniController(MiniGame.LADDER) as LadderController
        val path = LadderEngine.shortestPath(c.puzzle.start, c.puzzle.target, 4, state.repository)!!
        submitMiniWord(c, path[1])
        path[2].take(2).forEach { c.onKey(KeyPress.Letter(it)) }
        compose.setContent { TilewiseApp(state) }
        capture("small_09_ladder.png")
    }

    @Test
    fun smallGroupsBoard() {
        val state = freshState()
        state.switchToMini(MiniGame.GROUPS)
        val c = state.miniController(MiniGame.GROUPS) as GroupsController
        c.puzzle.categories[0].words.forEach { c.toggleWord(it) }
        c.submitSelection()
        c.puzzle.categories[1].words.take(1).forEach { c.toggleWord(it) }
        c.puzzle.categories[2].words.take(1).forEach { c.toggleWord(it) }
        compose.setContent { TilewiseApp(state) }
        capture("small_10_groups.png")
    }

    @Test
    fun smallSwapBoard() {
        val state = freshState()
        state.switchToMini(MiniGame.SWAP)
        val c = state.miniController(MiniGame.SWAP) as SwapController
        c.onTileClick(4)
        compose.setContent { TilewiseApp(state) }
        capture("small_11_swap.png")
    }

    @Test
    fun smallGameSwitcher() {
        val state = freshState()
        state.openGameSwitcher()
        compose.setContent { TilewiseApp(state) }
        capture("small_12_switcher.png")
    }

    @Test
    fun smallHardWithTallestKeyboard() {
        val state = freshState()
        state.updateKeyboardScale(1.5f)
        state.selectMode(GameMode.HARD)
        state.playCandidate(listOf("PLANET", "SILVER", "GARDEN"))
        state.playCandidate(listOf("CRADLE", "FLOWER", "BRIDGE"))
        state.typeDraft("ST")
        compose.setContent { TilewiseApp(state) }
        capture("small_13_hard_tall_keyboard.png")
    }

    @Test
    fun smallHiveWithTallKeyboard() {
        val state = freshState()
        state.updateKeyboardScale(1.5f)
        state.switchToMini(MiniGame.HIVE)
        val c = state.miniController(MiniGame.HIVE) as HiveController
        submitMiniWord(c, c.board.curatedWords.first())
        compose.setContent { TilewiseApp(state) }
        capture("small_14_hive_tall_keyboard.png")
    }
}
