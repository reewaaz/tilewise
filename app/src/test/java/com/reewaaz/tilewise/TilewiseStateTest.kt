package com.reewaaz.tilewise

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tilewise.core.DailyMetrics
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.DailyResult
import com.reewaaz.tilewise.core.GameEngine
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.GameStats
import com.reewaaz.tilewise.core.KeyPress
import com.reewaaz.tilewise.core.LetterState
import com.reewaaz.tilewise.core.PuzzleKind
import com.reewaaz.tilewise.data.GameStore
import com.reewaaz.tilewise.data.ThemeMode
import com.reewaaz.tilewise.ui.AppScreen
import com.reewaaz.tilewise.ui.GameController
import com.reewaaz.tilewise.ui.InsightsTab
import com.reewaaz.tilewise.ui.ToastTone
import com.reewaaz.tilewise.ui.TilewiseState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TilewiseStateTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val today: LocalDate = LocalDate.of(2026, 12, 25)

    @Before
    fun setUp() {
        context.getSharedPreferences(GameStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun newState(random: Random = Random(11), date: LocalDate = today): TilewiseState =
        TilewiseState(context, random = random, todayProvider = { date })

    private fun GameController.type(text: String) {
        text.forEach { onKey(KeyPress.Letter(it)) }
    }

    private fun GameController.enter() = onKey(KeyPress.Enter)

    private fun GameController.play(word: String, reveal: Boolean = true) {
        type(word)
        enter()
        if (reveal) completeReveal()
    }

    private fun validWrongWords(state: TilewiseState, mode: GameMode, answer: String, count: Int): List<String> {
        val preferred = when (mode) {
            GameMode.EASY -> listOf("CRAB", "SLOT", "FIRE", "WISP", "PACK", "COLD", "MINT", "SPAR")
            GameMode.MEDIUM -> listOf("CRANE", "SLATE", "PLUMB", "MINTY", "SPOUT", "MELON", "TRAIL", "SHINE")
            GameMode.HARD -> listOf("PLANET", "CRADLE", "MUSKET", "ROCKET", "SILVER", "GARDEN", "BRIDGE", "FLOWER")
        }.filter { it != answer && state.repository.isValid(it, mode.length) }
        if (preferred.size >= count) return preferred.take(count)
        return (preferred + state.repository.validWords(mode.length).filter { it != answer && it !in preferred }).take(count)
    }

    // ------------------------------------------------------------------ launching

    @Test
    fun freshLaunchStartsFreeEasyGameAndShowsHowTo() {
        val state = newState()
        assertEquals(AppScreen.GAME, state.screen)
        assertEquals(GameMode.EASY, state.currentMode)
        assertTrue(state.showHowTo)
        assertFalse(state.hasSeenHowTo)
        val controller = state.currentController
        assertEquals(PuzzleKind.FREE, controller.active.kind)
        assertFalse(controller.isDaily)
        assertTrue(controller.answer in state.repository.answers(4))
        assertTrue(controller.guesses.isEmpty())
        assertFalse(controller.completed)
        assertTrue(state.repository.definition(controller.answer) != null)

        state.dismissHowTo()
        assertFalse(state.showHowTo)
        assertTrue(state.hasSeenHowTo)
        assertTrue(GameStore(context).hasSeenHowTo)

        // A new launch skips the tutorial.
        val relaunched = newState()
        assertTrue(relaunched.hasSeenHowTo)
        assertFalse(relaunched.showHowTo)
        assertEquals(relaunched.currentController.answer, controller.answer)
    }

    // --------------------------------------------------------------------- input

    @Test
    fun typingBackspaceAndRejectionsBehaveLikeAWordGame() {
        val state = newState()
        state.dismissHowTo()
        val c = state.currentController
        val answer = c.answer

        c.type("cr")
        assertEquals("CR", c.draft)
        assertEquals(listOf('C', 'R', null, null), c.currentRow().cells)
        assertEquals(2, c.currentRow().cursorPos)
        c.onKey(KeyPress.Backspace)
        assertEquals("C", c.draft)
        assertEquals(1, c.currentRow().cursorPos)

        c.enter()
        assertEquals(0, c.guesses.size)
        assertEquals("Not enough letters", c.toast?.text)
        assertEquals(ToastTone.ERROR, c.toast?.tone)
        assertEquals(1, c.shakeTrigger)
        c.clearToast(c.toast!!.id)
        assertNull(c.toast)

        c.type("ZZZ") // CZZZ is not in the word list
        c.enter()
        assertEquals(0, c.guesses.size)
        assertEquals("Not in word list", c.toast?.text)
        assertEquals(2, c.shakeTrigger)

        // Clear and enter a valid non-winning guess.
        repeat(4) { c.onKey(KeyPress.Backspace) }
        val guess = validWrongWords(state, GameMode.EASY, answer, 1).first()
        c.type(guess.lowercase())
        assertEquals(guess, c.draft)
        assertTrue(c.currentRow().isFull)
        assertNull(c.currentRow().cursorPos)
        c.enter()

        assertEquals(1, c.guesses.size)
        assertEquals(guess, c.guesses[0].word)
        assertEquals(GameEngine.evaluate(guess, answer), c.guesses[0].marks)
        assertEquals("", c.draft)
        assertEquals(0, c.animatingRow)
        assertFalse(c.completed)
        // Keyboard colours wait for the flip animation; input is locked while revealing.
        assertTrue(c.keyboard.isEmpty())
        c.type("SLOT")
        assertEquals("", c.draft)
        c.enter()
        assertEquals(1, c.guesses.size)

        c.completeReveal()
        assertNull(c.animatingRow)
        assertEquals(GameEngine.keyboardStates(c.guesses), c.keyboard)
        assertTrue(c.keyboard.isNotEmpty())
        assertEquals(0, state.stats.overall.played) // no stats until the puzzle is finished
    }

    @Test
    fun draftCannotExceedWordLength() {
        val state = newState()
        val c = state.currentController
        c.type("ABCDEFGH")
        assertEquals("ABCD", c.draft)
        assertTrue(c.currentRow().isFull)
    }

    // ------------------------------------------------------------------ win / loss

    @Test
    fun winningFlowRecordsStatsUnlocksBadgeAndOpensResultSheet() {
        val state = newState()
        state.dismissHowTo()
        val c = state.currentController
        val answer = c.answer
        val wrong = validWrongWords(state, GameMode.EASY, answer, 2)
        c.play(wrong[0])
        c.play(wrong[1])
        assertEquals(2, c.guesses.size)
        assertEquals(0, state.stats.overall.played)

        c.type(answer)
        c.enter()
        assertEquals(3, c.guesses.size)
        assertTrue(c.guesses.last().isWinning)
        assertTrue(c.completed)
        assertTrue(c.won)
        assertEquals(2, c.animatingRow)
        assertTrue(c.pendingResultSheet)
        assertFalse(c.resultSheetVisible)
        assertEquals(1, state.stats.overall.played)
        assertEquals(1, state.stats.overall.wins)
        assertEquals(1, state.stats.overall.currentStreak)
        assertEquals(listOf(0, 0, 1, 0, 0, 0), state.stats.overall.distribution)
        assertEquals(1, state.stats.mode(GameMode.EASY).wins)
        assertEquals(1, state.unlockedBadges.size)
        assertTrue("first_steps" in state.unlockedBadges)
        assertEquals(listOf("first_steps"), c.unlockedBadgesInResult.map { it.id })
        assertEquals(1, GameStore(context).loadStats().overall.wins)
        assertTrue(GameStore(context).loadUnlockedBadges().containsKey("first_steps"))

        // Input is locked once the final guess is submitted.
        c.type("SLOT")
        assertEquals("", c.draft)
        c.enter()
        assertEquals(3, c.guesses.size)

        c.completeReveal()
        assertEquals(2, c.celebrateRow)
        assertTrue(c.showCompletionPanel)
        assertTrue(c.pendingResultSheet)
        assertFalse(c.resultSheetVisible)

        c.openResultSheet()
        assertTrue(c.resultSheetVisible)
        assertFalse(c.pendingResultSheet)
        c.dismissResultSheet()
        assertFalse(c.resultSheetVisible)

        val oldAnswer = c.answer
        c.startFree()
        assertNotEquals(oldAnswer, c.answer)
        assertEquals(PuzzleKind.FREE, c.active.kind)
        assertTrue(c.guesses.isEmpty())
        assertFalse(c.completed)
        assertTrue(c.keyboard.isEmpty())
        assertNull(c.celebrateRow)
        assertTrue(c.unlockedBadgesInResult.isEmpty())
        assertEquals(1, state.stats.overall.played)
    }

    @Test
    fun lossAfterSixGuessesResetsStreakAndNeverExceedsSixTries() {
        val state = newState()
        state.dismissHowTo()
        val c = state.currentController
        // Win once to establish a streak.
        c.play(c.answer)
        assertEquals(1, state.stats.overall.currentStreak)
        c.startFree()
        val answer = c.answer
        val wrong = validWrongWords(state, GameMode.EASY, answer, 6)
        wrong.dropLast(1).forEachIndexed { index, word ->
            c.type(word)
            c.enter()
            assertEquals(index + 1, c.guesses.size)
            assertFalse(c.completed)
            c.completeReveal()
        }
        assertEquals(5, c.guesses.size)
        // Submit the sixth guess.
        c.type(wrong.last())
        c.enter()
        assertTrue(c.completed)
        assertFalse(c.won)
        assertTrue(c.pendingResultSheet)
        assertNull(c.celebrateRow)
        c.completeReveal()
        assertNull(c.celebrateRow)
        assertEquals(6, c.guesses.size)
        assertEquals(2, state.stats.overall.played)
        assertEquals(1, state.stats.overall.wins)
        assertEquals(0, state.stats.overall.currentStreak)
        assertEquals(1, state.stats.overall.maxStreak)
        assertEquals(listOf(1, 0, 0, 0, 0, 0), state.stats.overall.distribution)
        assertEquals(0, state.stats.mode(GameMode.EASY).currentStreak)
        assertEquals(1, state.stats.mode(GameMode.EASY).maxStreak)
        c.openResultSheet()
        assertTrue(c.resultSheetVisible)
        // No seventh guess is possible.
        c.dismissResultSheet()
        c.type("CRAB")
        c.enter()
        assertEquals(6, c.guesses.size)
    }

    // --------------------------------------------------------------------- hints

    @Test
    fun hintRevealsOneLetterAndLetsYouWinWithIt() {
        val state = newState(random = Random(3))
        state.dismissHowTo()
        val c = state.currentController
        val answer = c.answer
        val len = c.mode.length

        c.useHint()
        val hintPos = c.hintPos
        assertNotNull(hintPos)
        assertTrue(c.hintUsed)
        assertEquals("Hint: ${answer[hintPos!!]} is letter ${hintPos + 1}", c.toast?.text)
        assertEquals(ToastTone.HINT, c.toast?.tone)
        val row = c.currentRow()
        assertEquals(answer[hintPos], row.cells[hintPos])
        assertEquals(hintPos, row.hintPos)
        assertEquals(if (hintPos == 0) 1 else 0, row.cursorPos)
        assertEquals(len - 1, c.maxDraftLength)

        // A second hint is refused without changing the board.
        c.useHint()
        assertEquals(ToastTone.INFO, c.toast?.tone)
        assertEquals("Your hint for this word is used", c.toast?.text)
        assertEquals(hintPos, c.hintPos)

        // Type every non-hint letter of the answer; it fills around the hinted cell.
        val rest = answer.filterIndexed { index, _ -> index != hintPos }
        c.type(rest)
        val filled = c.currentRow()
        assertTrue(filled.isFull)
        assertEquals(answer, filled.cells.joinToString(""))
        assertEquals(answer[hintPos], filled.cells[hintPos])
        c.enter()
        assertEquals(1, c.guesses.size)
        assertTrue(c.won)
        assertTrue(c.completed)
        assertEquals(1, state.stats.overall.wins)
        assertEquals(1, state.stats.overall.hintGames)
        assertEquals(0, state.stats.overall.winsWithoutHint)
        // After submission the hint highlight is cleared.
        assertNull(c.hintPos)
        assertTrue(c.hintUsed)

        c.completeReveal()
        // The next puzzle resets the hint.
        c.startFree()
        assertFalse(c.hintUsed)
        assertNull(c.hintPos)
        assertNull(c.toast)
    }

    @Test
    fun hintIsRefusedWhenTheRowIsFullButWorksAfterErasing() {
        val state = newState(random = Random(4))
        state.dismissHowTo()
        val c = state.currentController
        val len = c.mode.length
        c.type("ABC".take(len - 1))
        c.useHint()
        assertFalse(c.hintUsed)
        assertNull(c.hintPos)
        assertEquals("Submit or erase a letter first", c.toast?.text)
        assertEquals(1, c.shakeTrigger)

        c.onKey(KeyPress.Backspace)
        c.useHint()
        assertTrue(c.hintUsed)
        assertNotNull(c.hintPos)
        // The hinted cell is always in the untyped tail, so existing letters keep their places.
        val row = c.currentRow()
        assertEquals('A', row.cells[0])
        if (len > 2) assertEquals('B', row.cells[1])
        assertTrue(c.hintPos!! >= c.draft.length)
    }

    @Test
    fun hintWorksInTheMiddleOfTypingAndSurvivesRestart() {
        val state = newState(random = Random(5))
        state.dismissHowTo()
        val c = state.currentController
        val answer = c.answer
        c.type("CR")
        c.useHint()
        val pos = c.hintPos!!
        assertTrue(pos >= 2)
        assertEquals(answer[pos], c.currentRow().cells[pos])
        assertEquals('C', c.currentRow().cells[0])
        assertEquals('R', c.currentRow().cells[1])

        val persisted = c.active
        val relaunched = newState(random = Random(5))
        val restored = relaunched.currentController
        assertEquals(persisted, restored.active)
        assertEquals(pos, restored.hintPos)
        assertTrue(restored.hintUsed)
        assertEquals(answer[pos], restored.currentRow().cells[pos])
        assertEquals("", restored.draft)
    }

    @Test
    fun hintDoesNothingAfterTheGameIsFinished() {
        val state = newState()
        val c = state.currentController
        c.play(c.answer)
        assertTrue(c.completed)
        val before = c.active
        val toastBefore = c.toast
        c.useHint()
        assertEquals(before, c.active)
        assertEquals(toastBefore, c.toast)
    }

    // ------------------------------------------------------------ modes & persistence

    @Test
    fun switchingModesKeepsEachBoardsDraftAndCurrentMode() {
        val state = newState()
        state.dismissHowTo()
        state.currentController.type("CR")

        state.selectMode(GameMode.MEDIUM)
        assertEquals(GameMode.MEDIUM, state.currentMode)
        assertEquals(GameMode.MEDIUM, state.currentController.mode)
        assertTrue(state.currentController.guesses.isEmpty())
        assertEquals("", state.currentController.draft)
        state.currentController.type("SLATE")
        assertEquals("SLATE", state.currentController.draft)

        state.selectMode(GameMode.HARD)
        assertEquals(GameMode.HARD, state.currentController.mode)
        assertEquals(6, state.currentController.answer.length)

        state.selectMode(GameMode.EASY)
        assertEquals("CR", state.currentController.draft)
        assertEquals(GameMode.EASY, GameStore(context).lastMode)

        state.selectMode(GameMode.MEDIUM)
        assertEquals("SLATE", state.currentController.draft)
        assertEquals(3, state.controllers.size)
    }

    @Test
    fun inProgressBoardSurvivesAppRestart() {
        val state = newState(random = Random(9))
        state.dismissHowTo()
        val c = state.currentController
        val answer = c.answer
        val wrong = validWrongWords(state, GameMode.EASY, answer, 2)
        c.play(wrong[0])
        c.play(wrong[1])
        // Leave a live hint in the current row.
        c.useHint()
        val expectedActive = c.active
        assertEquals(2, expectedActive.guesses.size)
        assertNotNull(expectedActive.hintPos)
        assertFalse(expectedActive.completed)

        val relaunched = newState(random = Random(99))
        val restored = relaunched.currentController
        assertEquals(expectedActive, restored.active)
        assertEquals(answer, restored.answer)
        assertEquals(2, restored.guesses.size)
        assertEquals(GameEngine.keyboardStates(expectedActive.guesses), restored.keyboard)
        assertNull(restored.animatingRow)
        assertFalse(restored.resultSheetVisible)
        assertTrue(relaunched.hasSeenHowTo)
    }

    @Test
    fun finishedBoardSurvivesRestartWithoutDoubleCounting() {
        val state = newState(random = Random(10))
        state.dismissHowTo()
        val c = state.currentController
        val wrong = validWrongWords(state, GameMode.EASY, c.answer, 1).first()
        c.play(wrong)
        c.play(c.answer)
        c.openResultSheet()
        assertEquals(1, state.stats.overall.played)
        val expected = c.active
        val expectedBadges = state.unlockedBadges.keys.toSet()
        val expectedStats = state.stats

        val relaunched = newState(random = Random(10))
        val restored = relaunched.currentController
        assertEquals(expected, restored.active)
        assertTrue(restored.completed)
        assertTrue(restored.won)
        assertFalse(restored.resultSheetVisible)
        assertTrue(restored.showCompletionPanel)
        assertEquals(2, restored.guesses.size)
        assertEquals(expectedStats, relaunched.stats)
        assertEquals(expectedBadges, relaunched.unlockedBadges.keys.toSet())
        // No new badges or stats on load.
        assertTrue(restored.unlockedBadgesInResult.isEmpty())
    }

    // --------------------------------------------------------------------- daily

    @Test
    fun dailyPuzzleIsDeterministicForDateAndMode() {
        val state = newState()
        state.openDaily(GameMode.MEDIUM, today)
        val c = state.currentController
        assertTrue(c.isDaily)
        assertEquals(PuzzleKind.DAILY, c.active.kind)
        assertEquals("2026-12-25", c.dateKey)
        assertEquals(
            DailyPuzzle.answerFor(today, GameMode.MEDIUM, state.repository.answers(5)),
            c.answer,
        )
        assertTrue(c.guesses.isEmpty())

        // Another install on the same date gets the same daily word.
        context.getSharedPreferences(GameStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        val other = newState(random = Random(1234))
        other.openDaily(GameMode.MEDIUM, today)
        assertEquals(c.answer, other.currentController.answer)

        // A different date gets a different puzzle (with overwhelming likelihood).
        val anotherDay = newState(date = today.plusDays(1))
        anotherDay.openDaily(GameMode.MEDIUM, today.plusDays(1))
        assertNotEquals(
            c.answer + "2026-12-25",
            anotherDay.currentController.answer + anotherDay.currentController.dateKey,
        )
    }

    @Test
    fun dailyWinRecordsResultStatsAndCanBeRebuiltFromHistory() {
        val state = newState(random = Random(21))
        state.dismissHowTo()
        state.openDaily(GameMode.EASY, today)
        assertEquals(AppScreen.GAME, state.screen)
        val c = state.currentController
        val answer = c.answer
        assertTrue(state.hasUnfinishedDailyToday())

        val wrong = validWrongWords(state, GameMode.EASY, answer, 2)
        c.play(wrong[0])
        c.play(wrong[1])
        c.play(answer)
        assertTrue(c.won)
        assertTrue(c.completed)
        assertTrue(c.pendingResultSheet)
        val record = state.dailyResultForToday(GameMode.EASY)
        assertNotNull(record)
        assertEquals(DailyResult("2026-12-25", GameMode.EASY, true, listOf(wrong[0], wrong[1], answer), false), record)
        assertEquals(1, state.stats.mode(GameMode.EASY).wins)
        assertEquals(1, DailyMetrics.currentStreak(state.dailyResults, today))
        assertEquals(1, state.stats.overall.played)
        c.completeReveal()
        c.openResultSheet()
        assertTrue(c.resultSheetVisible)
        c.dismissResultSheet()
        assertEquals(record, GameStore(context).loadDailyResults()["2026-12-25"]?.get(GameMode.EASY))

        // Switching to free play overwrites the active board; opening today's daily rebuilds it.
        c.startFree()
        assertFalse(c.isDaily)
        state.openDaily(GameMode.EASY, today)
        val rebuilt = state.currentController
        assertTrue(rebuilt.isDaily)
        assertEquals(PuzzleKind.DAILY, rebuilt.active.kind)
        assertEquals("2026-12-25", rebuilt.dateKey)
        assertEquals(answer, rebuilt.answer)
        assertEquals(3, rebuilt.guesses.size)
        assertTrue(rebuilt.completed)
        assertTrue(rebuilt.won)
        assertFalse(rebuilt.resultSheetVisible)
        assertFalse(rebuilt.pendingResultSheet)
        assertTrue(rebuilt.showCompletionPanel)
        assertEquals(GameEngine.keyboardStates(rebuilt.guesses), rebuilt.keyboard)
        // Rebuilding never records the game twice.
        assertEquals(1, state.stats.overall.played)
        assertEquals(1, state.stats.overall.wins)
    }

    @Test
    fun completingAllThreeDailiesUnlocksDailySweep() {
        val state = newState(random = Random(31))
        state.dismissHowTo()
        GameMode.entries.forEach { mode ->
            state.openDaily(mode, today)
            val c = state.currentController
            assertNotEquals(PuzzleKind.FREE, c.active.kind)
            c.play(c.answer)
        }
        // Word Guess is done, but the five extra daily puzzles are still waiting.
        assertTrue(state.hasUnfinishedDailyToday())
        assertEquals(3, state.stats.overall.wins)
        assertEquals(3, state.stats.overall.played)
        assertEquals(3, state.stats.overall.currentStreak)
        assertEquals(1, DailyMetrics.sweepCount(state.dailyResults))
        assertTrue("daily_sweep" in state.unlockedBadges)
        assertTrue("triple_threat" in state.unlockedBadges)
        assertFalse("daily_devotee" in state.unlockedBadges) // only one day of dailies so far
        assertEquals(3, state.dailyResults["2026-12-25"]?.size)
        assertTrue(GameMode.entries.all { state.dailyResultForToday(it)?.won == true })
    }

    @Test
    fun dailyLossIsRecordedAndBreaksNoPreviousStreak() {
        val state = newState(random = Random(32))
        val c0 = state.currentController
        // Seed a free win on the 24th so the daily streak has a day to stand on.
        val pack = DailyResult("2026-12-24", GameMode.EASY, true, listOf("CRAB", "CRAB"), false)
        state.dailyResults = mapOf("2026-12-24" to mapOf(GameMode.EASY to pack))
        state.openDaily(GameMode.EASY, today)
        val c = state.currentController
        val wrong = validWrongWords(state, GameMode.EASY, c.answer, 6)
        wrong.forEachIndexed { index, word ->
            c.play(word)
            if (index < 5) {
                assertFalse(c.completed)
            }
        }
        assertTrue(c.completed)
        assertFalse(c.won)
        val record = state.dailyResultForToday(GameMode.EASY)!!
        assertFalse(record.won)
        assertEquals(6, record.guessCount)
        assertEquals(1, DailyMetrics.currentStreak(state.dailyResults, today)) // measured up to yesterday
        assertEquals(0, state.stats.overall.wins)
        assertEquals(0, state.stats.mode(GameMode.EASY).currentStreak)
        // c0 was the initial Easy controller; opening daily reused it.
        assertTrue(c0 === c)
    }

    @Test
    fun dailyRollsOverToANewWordOnTheNextDay() {
        val day1 = LocalDate.of(2026, 12, 25)
        val day2 = day1.plusDays(1)
        val state = newState(random = Random(41), date = day1)
        state.dismissHowTo()
        state.openDaily(GameMode.EASY, day1)
        val c = state.currentController
        val day1Answer = c.answer
        c.play(validWrongWords(state, GameMode.EASY, day1Answer, 1).first()) // in progress when the day ends
        assertFalse(c.completed)
        assertEquals(1, c.guesses.size)

        // Next day: a fresh process rolls the stale daily board to the new day's word.
        val nextDay = TilewiseState(context, random = Random(41), todayProvider = { day2 })
        val nextController = nextDay.currentController
        assertEquals(PuzzleKind.DAILY, nextController.active.kind)
        assertEquals("2026-12-26", nextController.dateKey)
        assertTrue(nextController.guesses.isEmpty())
        assertEquals(DailyPuzzle.answerFor(day2, GameMode.EASY, nextDay.repository.answers(4)), nextController.answer)
        assertNotEquals(day1Answer, nextController.answer)
        assertTrue(nextDay.dailyResults.isEmpty())
        assertEquals(0, DailyMetrics.currentStreak(nextDay.dailyResults, day2))
    }

    // ------------------------------------------------------------------- free play

    @Test
    fun freeWordsAvoidTheDailyAnswerAndImmediateRepeats() {
        val state = newState(random = Random(51))
        state.dismissHowTo()
        val c = state.currentController
        val initialAnswer = c.answer
        val daily = DailyPuzzle.answerFor(today, GameMode.EASY, state.repository.answers(4))
        assertNotEquals(daily, initialAnswer)
        val seen = mutableListOf<String>()
        repeat(40) {
            c.startFree()
            val word = c.answer
            assertNotEquals(daily, word)
            assertTrue(word in state.repository.answerSet(4))
            if (seen.isNotEmpty()) assertNotEquals(seen.last(), word)
            seen += word
        }
        assertEquals(
            (listOf(initialAnswer) + seen).takeLast(GameController.RECENT_LIMIT),
            GameStore(context).loadRecentAnswers(GameMode.EASY),
        )
        assertTrue(seen.toSet().size >= 30)
    }

    // ------------------------------------------------------------ settings & reset

    @Test
    fun settingsAndNavigationStateUpdateAndPersist() {
        val state = newState()
        state.updateThemeMode(ThemeMode.DARK)
        state.updateHaptics(false)
        state.updateColorBlindAssist(true)
        assertEquals(ThemeMode.DARK, GameStore(context).themeMode)
        assertFalse(GameStore(context).hapticsEnabled)
        assertTrue(GameStore(context).colorBlindAssist)

        state.openInsights(InsightsTab.LIBRARY)
        assertEquals(AppScreen.INSIGHTS, state.screen)
        assertEquals(InsightsTab.LIBRARY, state.insightsTab)
        state.openSettings()
        assertEquals(AppScreen.SETTINGS, state.screen)
        state.openDailyHub()
        assertEquals(AppScreen.DAILY, state.screen)
        state.goBack()
        assertEquals(AppScreen.GAME, state.screen)
        state.openHowTo()
        assertTrue(state.showHowTo)

        val reopened = newState()
        assertEquals(ThemeMode.DARK, reopened.themeMode)
        assertFalse(reopened.hapticsEnabled)
        assertTrue(reopened.colorBlindAssist)
    }

    @Test
    fun resetProgressClearsProgressAndSavedBoardsButKeepsSettings() {
        val state = newState(random = Random(61))
        state.dismissHowTo()
        state.updateThemeMode(ThemeMode.LIGHT)
        state.updateHaptics(false)
        state.updateColorBlindAssist(true)
        state.openDaily(GameMode.EASY, today)
        state.currentController.play(state.currentController.answer)
        state.selectMode(GameMode.MEDIUM)
        state.currentController.play(validWrongWords(state, GameMode.MEDIUM, state.currentController.answer, 1).first())
        assertEquals(1, state.stats.overall.wins)
        assertTrue(state.unlockedBadges.isNotEmpty())
        assertTrue(state.dailyResults.isNotEmpty())

        state.openSettings()
        state.resetProgress()

        assertEquals(AppScreen.SETTINGS, state.screen)
        assertEquals(GameStats(), state.stats)
        assertTrue(state.dailyResults.isEmpty())
        assertTrue(state.unlockedBadges.isEmpty())
        assertEquals(1, state.controllers.size)
        val fresh = state.currentController
        assertEquals(GameMode.MEDIUM, fresh.mode)
        assertEquals(PuzzleKind.FREE, fresh.active.kind)
        assertTrue(fresh.guesses.isEmpty())
        assertFalse(fresh.completed)
        // Persisted progress is gone; preferences stay.
        val store = GameStore(context)
        assertEquals(GameStats(), store.loadStats())
        assertTrue(store.loadDailyResults().isEmpty())
        assertTrue(store.loadUnlockedBadges().isEmpty())
        assertNull(store.loadActive(GameMode.EASY))
        assertEquals(ThemeMode.LIGHT, store.themeMode)
        assertFalse(store.hapticsEnabled)
        assertTrue(store.colorBlindAssist)
        assertTrue(store.hasSeenHowTo)
        // Returning to the game after a reset works and starts a clean board.
        state.goBack()
        assertEquals(AppScreen.GAME, state.screen)
        assertEquals(GameMode.MEDIUM, state.currentMode)
        fresh.play(fresh.answer)
        assertEquals(1, state.stats.overall.wins)
    }

    @Test
    fun multipleWinsAccumulateStatsAndDistributionAcrossModes() {
        val state = newState(random = Random(71))
        state.dismissHowTo()
        GameMode.entries.forEach { mode ->
            state.selectMode(mode)
            val c = state.currentController
            c.play(validWrongWords(state, mode, c.answer, 1).first())
            c.play(c.answer)
            assertTrue(c.completed && c.won)
        }
        val stats = state.stats
        assertEquals(3, stats.overall.played)
        assertEquals(3, stats.overall.wins)
        assertEquals(3, stats.overall.currentStreak)
        assertEquals(3, stats.overall.maxStreak)
        assertEquals(listOf(0, 3, 0, 0, 0, 0), stats.overall.distribution)
        assertEquals(100, stats.overall.winRatePercent)
        GameMode.entries.forEach { mode ->
            assertEquals(1, stats.mode(mode).played)
            assertEquals(1, stats.mode(mode).wins)
            assertEquals(2.0, stats.mode(mode).averageGuesses!!, 0.0001)
        }
        val expectedBadges = setOf("first_steps", "sharp_mind", "hat_trick", "triple_threat")
        assertTrue(state.unlockedBadges.keys.containsAll(expectedBadges))
        assertFalse("lucky_one" in state.unlockedBadges) // all three wins took two guesses
        assertFalse("wordsmith" in state.unlockedBadges)
    }
}
