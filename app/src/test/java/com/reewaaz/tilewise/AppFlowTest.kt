package com.reewaaz.tilewise

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.GameStats
import com.reewaaz.tilewise.core.KeyPress
import com.reewaaz.tilewise.core.PuzzleKind
import com.reewaaz.tilewise.data.GameStore
import com.reewaaz.tilewise.data.ThemeMode
import com.reewaaz.tilewise.ui.AppScreen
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
        compose.onNodeWithText("TODAY'S PUZZLES").assertIsDisplayed()
        compose.onNodeWithText("December 2026").assertIsDisplayed()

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

        compose.onNodeWithText("Easy").performClick()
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
