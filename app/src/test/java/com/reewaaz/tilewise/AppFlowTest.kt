package com.reewaaz.tilewise

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.GameStats
import com.reewaaz.tilewise.core.KeyPress
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.wordOfTheDay
import com.reewaaz.tilewise.core.PuzzleKind
import com.reewaaz.tilewise.data.GameStore
import com.reewaaz.tilewise.data.ThemeMode
import com.reewaaz.tilewise.ui.AppScreen
import com.reewaaz.tilewise.ui.HiveController
import com.reewaaz.tilewise.ui.InsightsTab
import com.reewaaz.tilewise.ui.TilewiseApp
import com.reewaaz.tilewise.ui.TilewiseState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.compose.ui.geometry.Offset
import java.time.LocalDate
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class AppFlowTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 12, 25)

    @Before
    fun clearStore() {
        context.getSharedPreferences(GameStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun launch(seenHowTo: Boolean = true, seedWin: Boolean = false): TilewiseState {
        val store = GameStore(context)
        store.hasSeenHowTo = seenHowTo
        val state = TilewiseState(context, random = Random(17), todayProvider = { today })
        if (seedWin) {
            val c = state.currentController
            c.answer.forEach { c.onKey(KeyPress.Letter(it)) }
            c.onKey(KeyPress.Enter)
            c.completeReveal()
            c.openResultSheet()
            c.dismissResultSheet()
        }
        compose.setContent { TilewiseApp(state) }
        compose.waitForIdle()
        return state
    }

    @Test
    fun firstRunTutorialExplainsTheGameAndDismisses() {
        val state = launch(seenHowTo = false)
        assertTrue(state.showHowTo)
        compose.onNodeWithText("HOW TO PLAY").assertExists()
        compose.onNodeWithText("Guess the hidden word in six tries.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Example guess PACK").assertExists()
        compose.onNodeWithContentDescription("Example guess SPAR").assertExists()
        compose.onNodeWithContentDescription("Example guess COLD").assertExists()

        compose.onNodeWithText("Let's play").performClick()
        compose.waitForIdle()
        assertFalse(state.showHowTo)
        assertTrue(state.hasSeenHowTo)
        assertTrue(GameStore(context).hasSeenHowTo)
        compose.onNodeWithText("Guess the hidden word in six tries.").assertDoesNotExist()
        compose.onNodeWithText("EASY MODE").assertIsDisplayed()
    }

    @Test
    fun onScreenKeyboardTypesDeletesAndUsesAHint() {
        val state = launch()
        val c = state.currentController

        listOf("C", "R", "A", "B").forEach { key ->
            compose.onNodeWithContentDescription("Key $key").performClick()
        }
        compose.waitForIdle()
        assertEquals("CRAB", c.draft)
        compose.onNodeWithContentDescription("C, not submitted").assertExists()
        compose.onNodeWithContentDescription("B, not submitted").assertExists()

        compose.onNodeWithContentDescription("Delete letter").performClick()
        compose.waitForIdle()
        assertEquals("CRA", c.draft)
        repeat(3) { compose.onNodeWithContentDescription("Delete letter").performClick() }
        compose.waitForIdle()
        assertEquals("", c.draft)

        // Hint button is available, reveals one letter and then switches to its used state.
        compose.onNodeWithContentDescription("Use hint").performClick()
        compose.waitForIdle()
        assertTrue(c.hintUsed)
        val pos = c.hintPos
        assertNotNull(pos)
        compose.onNodeWithContentDescription("Hint used").assertExists()
        compose.onNodeWithContentDescription(
            "${c.answer[pos!!]}, hint letter, row 1 column ${pos + 1}",
        ).assertExists()

        // A hint is not consumed again: the board stays the same when the button is tapped.
        val activeBefore = c.active
        compose.onNodeWithContentDescription("Hint used").performClick()
        compose.waitForIdle()
        assertEquals(activeBefore, c.active)
    }

    @Test
    fun firstEmptyRejectionShowsFeedbackWithoutAdvancing() {
        val state = launch()
        val c = state.currentController
        compose.onNodeWithContentDescription("Key C").performClick()
        compose.onNodeWithContentDescription("Enter guess").performClick()
        compose.waitForIdle()
        assertEquals(0, c.guesses.size)
        assertEquals(1, c.shakeTrigger)
        assertEquals("Not enough letters", c.toast?.text)

        // Invalid word gets a different message.
        listOf("Z", "Z", "Z").forEach { compose.onNodeWithContentDescription("Key $it").performClick() }
        compose.onNodeWithContentDescription("Enter guess").performClick()
        compose.waitForIdle()
        assertEquals(0, c.guesses.size)
        assertEquals(2, c.shakeTrigger)
        assertEquals("Not in word list", c.toast?.text)
    }

    @Test
    fun winningGuessCanBeRevealedAndCelebratedThenNextWordStarts() {
        val state = launch()
        val c = state.currentController
        val oldAnswer = c.answer
        oldAnswer.forEach { ch ->
            compose.onNodeWithContentDescription("Key $ch").performClick()
        }
        compose.onNodeWithContentDescription("Enter guess").performClick()
        compose.waitForIdle()

        // The fifth tile row immediately holds the submitted guess while the flip is pending.
        assertEquals(1, c.guesses.size)
        assertTrue(c.completed)
        assertTrue(c.won)
        c.completeReveal()
        c.openResultSheet()
        compose.waitForIdle()

        compose.onNodeWithText("Genius!").assertIsDisplayed()
        compose.onNodeWithText(oldAnswer).assertIsDisplayed()
        compose.onNodeWithText("Next word").assertIsDisplayed()
        compose.onNodeWithText("Badge unlocked", substring = true).assertExists()

        compose.onNodeWithText("Next word").performClick()
        compose.waitForIdle()
        assertFalse(c.resultSheetVisible)
        assertFalse(c.completed)
        assertTrue(c.guesses.isEmpty())
        assertNotEquals(oldAnswer, c.answer)
        assertEquals(PuzzleKind.FREE, c.active.kind)
        compose.onNodeWithText("Next word").assertDoesNotExist()
        compose.onNodeWithContentDescription("Key Q").assertExists()
    }

    @Test
    fun losingGameShowsCompletionPanelWithAnswerAndActions() {
        val state = launch()
        val c = state.currentController
        c.playWrongGuessesForTest(state)
        assertTrue(c.completed)
        assertFalse(c.won)
        c.openResultSheet()
        compose.waitForIdle()
        compose.onNodeWithText("So close!").assertIsDisplayed()
        compose.onNodeWithText("The word was").assertIsDisplayed()
        compose.onNodeWithText(c.answer).assertIsDisplayed()
        compose.onNodeWithText("Share").assertIsDisplayed()

        // Dismissing the overlay reveals the persistent completion panel behind it.
        c.dismissResultSheet()
        compose.waitForIdle()
        compose.onNodeWithText("Out of guesses — better luck next word").assertIsDisplayed()
        compose.onNodeWithText("Stats").assertIsDisplayed()
        compose.onNodeWithText("Next word").assertIsDisplayed()
    }

    @Test
    fun navigationBetweenGameDailyInsightsAndSettingsWorks() {
        val state = launch()
        compose.onNodeWithText("EASY MODE").assertIsDisplayed()

        compose.onNodeWithContentDescription("Daily puzzles").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.DAILY, state.screen)
        compose.onNodeWithText("WORD OF THE DAY").assertIsDisplayed()
        compose.onNodeWithText("December 2026").assertExists()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.GAME, state.screen)
        compose.onNodeWithText("EASY MODE").assertIsDisplayed()

        compose.onNodeWithContentDescription("Stats, badges and word bank").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.INSIGHTS, state.screen)
        assertEquals(InsightsTab.STATS, state.insightsTab)
        compose.onNodeWithText("WIN RATE").assertIsDisplayed()

        compose.onNodeWithContentDescription("Badges").performClick()
        compose.waitForIdle()
        assertEquals(InsightsTab.BADGES, state.insightsTab)
        compose.onNodeWithText("Badge collection").assertIsDisplayed()
        compose.onNodeWithText("First Steps").assertExists()

        compose.onNodeWithContentDescription("Word bank").performClick()
        compose.waitForIdle()
        assertEquals(InsightsTab.LIBRARY, state.insightsTab)
        compose.onNodeWithContentDescription("Search the word bank").performTextInput("light")
        compose.waitForIdle()
        assertEquals("light", state.libraryQuery)
        compose.onNodeWithText("AGILE").assertExists()
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.waitForIdle()
        assertEquals("", state.libraryQuery)

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.GAME, state.screen)

        compose.onNodeWithContentDescription("Settings").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.SETTINGS, state.screen)
        compose.onNodeWithText("Theme").assertIsDisplayed()
    }

    @Test
    fun dailyHubCardStartsTodaysDailyPuzzle() {
        val state = launch()
        compose.onNodeWithContentDescription("Daily puzzles").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("Not started yet")[0].assertExists()

        compose.onNodeWithContentDescription("Daily Easy · 4 letters").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.GAME, state.screen)
        assertEquals(GameMode.EASY, state.currentMode)
        val c = state.currentController
        assertTrue(c.isDaily)
        assertEquals(PuzzleKind.DAILY, c.active.kind)
        assertEquals(DailyPuzzle.dateKey(today), c.dateKey)
        assertEquals(DailyPuzzle.answerFor(today, GameMode.EASY, state.repository.answers(4)), c.answer)
        compose.onNodeWithText("DAILY · DEC 25").assertIsDisplayed()

        // Switching modes with the pills loads that mode's board.
        compose.onNodeWithContentDescription("Switch to Hard mode").performClick()
        compose.waitForIdle()
        assertEquals(GameMode.HARD, state.currentMode)
        assertEquals(6, state.currentController.answer.length)
        compose.onNodeWithText("HARD MODE").assertIsDisplayed()
    }

    @Test
    fun settingsThemeAssistAndReopenedTutorial() {
        val state = launch()
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.SETTINGS, state.screen)

        compose.onNodeWithText("Dark").performClick()
        compose.waitForIdle()
        assertEquals(ThemeMode.DARK, state.themeMode)
        assertEquals(ThemeMode.DARK, GameStore(context).themeMode)

        compose.onNodeWithText("Colour-blind assist").performClick()
        compose.waitForIdle()
        assertTrue(state.colorBlindAssist)
        assertTrue(GameStore(context).colorBlindAssist)
        compose.onNodeWithText("right spot · wrong spot · not in word").assertExists()

        compose.onNodeWithText("How to play").performClick()
        compose.waitForIdle()
        assertTrue(state.showHowTo)
        compose.onNodeWithText("Guess the hidden word in six tries.").assertIsDisplayed()
        compose.onNodeWithText("Let's play").performClick()
        compose.waitForIdle()
        assertFalse(state.showHowTo)
        assertEquals(AppScreen.SETTINGS, state.screen)
        compose.onNodeWithText("Theme").assertIsDisplayed()

        compose.onNodeWithText("Light").performClick()
        compose.waitForIdle()
        assertEquals(ThemeMode.LIGHT, state.themeMode)
    }

    @Test
    fun resetProgressRequiresConfirmationAndKeepsSettings() {
        val state = launch(seedWin = true)
        assertEquals(1, state.stats.overall.wins)
        assertTrue(state.unlockedBadges.isNotEmpty())
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Haptic feedback").performClick()
        compose.waitForIdle()
        assertFalse(state.hapticsEnabled)

        compose.onNodeWithText("Reset all progress").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Reset all progress?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Reset all progress?").assertDoesNotExist()
        assertEquals(1, state.stats.overall.wins)
        assertTrue(state.unlockedBadges.isNotEmpty())

        compose.onNodeWithText("Reset all progress").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Reset").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.SETTINGS, state.screen)
        compose.onNodeWithText("Reset all progress?").assertDoesNotExist()
        assertEquals(GameStats(), state.stats)
        assertTrue(state.dailyResults.isEmpty())
        assertTrue(state.unlockedBadges.isEmpty())
        assertFalse(state.hapticsEnabled) // preference was kept through the reset
        assertTrue(GameStore(context).hasSeenHowTo)

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.GAME, state.screen)
        compose.onNodeWithText("EASY MODE").assertIsDisplayed()
        assertEquals(GameStats(), GameStore(context).loadStats())
    }

    @Test
    fun keyboardHeightSliderSoundToggleAndMiniGameKeyboardWorkFromSettings() {
        val state = launch()
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.waitForIdle()
        assertEquals(1.0f, state.keyboardScale, 0.001f)

        val scroll = compose.onAllNodes(hasScrollAction())[0]
        scroll.performScrollToNode(hasContentDescription("Keyboard height slider"))
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Keyboard height slider").performTouchInput {
            click(Offset(width * 0.8f, height / 2f))
        }
        compose.waitForIdle()
        assertTrue("Slider should make the keyboard taller", state.keyboardScale > 1.2f)
        assertEquals(state.keyboardScale, GameStore(context).keyboardScale, 0.001f)
        compose.onNodeWithText("Reset").performClick()
        compose.waitForIdle()
        assertEquals(1.0f, state.keyboardScale, 0.001f)
        assertEquals(1.0f, GameStore(context).keyboardScale, 0.001f)

        // Sound effects toggle persists and plays silently when disabled.
        scroll.performScrollToNode(hasText("Sound effects"))
        compose.waitForIdle()
        compose.onNodeWithText("Sound effects").performClick()
        compose.waitForIdle()
        assertFalse(state.soundEnabled)
        assertFalse(GameStore(context).soundEnabled)
        compose.onNodeWithText("Sound effects").performClick()
        compose.waitForIdle()
        assertTrue(state.soundEnabled)

        // Keyboard height also drives typing puzzles such as Hive.
        state.updateKeyboardScale(1.25f)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Switch game").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Hive").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.MINIGAME, state.screen)
        val hive = state.miniController(MiniGame.HIVE) as HiveController
        val word = hive.board.curatedWords.first()
        word.forEach { ch ->
            compose.onNodeWithContentDescription("Key $ch").performClick()
        }
        compose.onNodeWithContentDescription("Enter guess").performClick()
        compose.waitForIdle()
        assertEquals(listOf(word), hive.foundWords)
        compose.onNodeWithText("HIVE").assertExists()
    }

    @Test
    fun gameSwitcherListsAndOpensAllFiveExtraPuzzles() {
        val state = launch()
        compose.onNodeWithContentDescription("Switch game").performClick()
        compose.waitForIdle()
        assertTrue(state.showGameSwitcher)
        compose.onNodeWithText("Pick your next puzzle").assertIsDisplayed()
        listOf("Hive", "Scramble", "Ladder", "Groups", "Swap").forEach { title ->
            compose.onNodeWithText(title).assertExists()
        }
        // Switch to Hive, then return to Word Guess.
        compose.onNodeWithText("Hive").performClick()
        compose.waitForIdle()
        assertFalse(state.showGameSwitcher)
        assertEquals(AppScreen.MINIGAME, state.screen)
        assertEquals(MiniGame.HIVE, state.activeMiniGame)
        compose.onNodeWithText("Spell words from six letters").assertExists()
        compose.onNodeWithContentDescription("Back to Word Guess").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.GAME, state.screen)
        compose.onNodeWithText("EASY MODE").assertIsDisplayed()

        // Switch to Groups and check its board is visible.
        compose.onNodeWithContentDescription("Switch game").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Groups").performClick()
        compose.waitForIdle()
        assertEquals(MiniGame.GROUPS, state.activeMiniGame)
        assertEquals(AppScreen.MINIGAME, state.screen)
        compose.onNodeWithText("Find four groups of four").assertIsDisplayed()
        compose.onNodeWithText("Shuffle words").assertDoesNotExist() // icon-only button
        compose.onNodeWithContentDescription("Shuffle words").assertIsDisplayed()

        // From a mini game the switcher can jump straight to a different word length.
        compose.onNodeWithContentDescription("Switch game").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Hard").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.GAME, state.screen)
        assertEquals(GameMode.HARD, state.currentMode)
        compose.onNodeWithText("HARD MODE").assertIsDisplayed()
    }

    @Test
    fun dailyHubShowsWordOfTheDayAndOpensMiniDailies() {
        val state = launch()
        val word = wordOfTheDay(today, state.repository)
        compose.onNodeWithContentDescription("Daily puzzles").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.DAILY, state.screen)
        compose.onNodeWithText("WORD OF THE DAY").assertIsDisplayed()
        compose.onNodeWithText(word.word).assertIsDisplayed()
        compose.onNodeWithContentDescription("Share Word of the Day").assertExists()
        compose.onNodeWithText("PUZZLE OF THE DAY").assertIsDisplayed()
        listOf("Hive", "Scramble", "Ladder", "Groups", "Swap").forEach { title ->
            compose.onNodeWithText(title).assertExists()
        }
        // Tapping the Hive card starts (or resumes) today's deterministic daily Hive.
        compose.onNodeWithText("Hive").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.MINIGAME, state.screen)
        val hive = state.miniController(MiniGame.HIVE) as HiveController
        assertTrue(hive.isDaily)
        assertEquals(today.toString(), hive.dateKey)
        assertEquals(state.puzzleRepository.hives[state.puzzleRepository.dailyIndex(today, MiniGame.HIVE)], hive.puzzle)
        // The calendar button in a mini game header returns to Puzzle of the Day.
        compose.onNodeWithContentDescription("Puzzle of the Day").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.DAILY, state.screen)
        compose.onNodeWithText("WORD OF THE DAY").assertIsDisplayed()
    }

    // ----------------------------------------------------------------- helpers

    private fun com.reewaaz.tilewise.ui.GameController.playWrongGuessesForTest(state: TilewiseState) {
        val answer = this.answer
        val wrong = state.repository.validWords(4).filter { it != answer }.take(6)
        wrong.forEach { word ->
            word.forEach { ch -> onKey(KeyPress.Letter(ch)) }
            onKey(KeyPress.Enter)
            completeReveal()
        }
    }
}
