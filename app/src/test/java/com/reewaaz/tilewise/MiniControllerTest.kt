package com.reewaaz.tilewise

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.GameStats
import com.reewaaz.tilewise.core.HiveEngine
import com.reewaaz.tilewise.core.KeyPress
import com.reewaaz.tilewise.core.LadderEngine
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.MiniStats
import com.reewaaz.tilewise.core.PuzzleKind
import com.reewaaz.tilewise.core.ScrambleEngine
import com.reewaaz.tilewise.core.SwapEngine
import com.reewaaz.tilewise.data.GameStore
import com.reewaaz.tilewise.data.ThemeMode
import com.reewaaz.tilewise.ui.AppScreen
import com.reewaaz.tilewise.ui.GroupsController
import com.reewaaz.tilewise.ui.HiveController
import com.reewaaz.tilewise.ui.LadderController
import com.reewaaz.tilewise.ui.MiniController
import com.reewaaz.tilewise.ui.ScrambleController
import com.reewaaz.tilewise.ui.SwapController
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
class MiniControllerTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val today: LocalDate = LocalDate.of(2026, 12, 26)

    @Before
    fun setUp() {
        context.getSharedPreferences(GameStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun newState(random: Random = Random(13), date: LocalDate = today): TilewiseState =
        TilewiseState(context, random = random, todayProvider = { date })

    private fun MiniController.type(text: String) {
        text.forEach { onKey(KeyPress.Letter(it)) }
    }

    private fun MiniController.enter() = onKey(KeyPress.Enter)

    private fun MiniController.submit(word: String) {
        type(word)
        enter()
    }

    // ------------------------------------------------------------------------- Hive

    @Test
    fun hiveValidatesHintsScoresAndRecordsGoals() {
        val state = newState(Random(21))
        val c = state.miniController(MiniGame.HIVE) as HiveController
        assertEquals(MiniGame.HIVE, c.game)
        assertTrue(c.usesKeyboard)
        assertTrue(c.canKeepPlaying)
        assertEquals(PuzzleKind.FREE, c.kind)

        // Rejects letters outside the hive.
        c.submit("ZZZZ")
        assertEquals(ToastTone.ERROR, c.toast?.tone)
        assertEquals("Use only the six hive letters", c.toast?.text)
        assertEquals(1, c.shakeTrigger)
        assertEquals(0, c.foundWords.size)
        repeat(4) { c.onKey(KeyPress.Backspace) }
        assertEquals("", c.draft)

        // Simple valid words work, score and do not repeat.
        val firstWord = c.board.curatedWords.last()
        c.submit(firstWord.lowercase())
        assertEquals(listOf(firstWord), c.foundWords)
        assertEquals(HiveEngine.score(firstWord), c.score)
        assertEquals(ToastTone.SUCCESS, c.toast?.tone)
        assertEquals("", c.draft)

        c.submit(firstWord)
        assertEquals(1, c.foundWords.size)
        assertEquals(ToastTone.INFO, c.toast?.tone)
        assertEquals("Already found: $firstWord", c.toast?.text)

        // Hint reveals a high-value curated word and can only be used once.
        c.useHint()
        assertTrue(c.hintUsed)
        assertEquals(ToastTone.HINT, c.toast?.tone)
        assertTrue(c.foundWords.size == 2)
        val afterHint = c.foundWords.size
        c.useHint()
        assertEquals(ToastTone.INFO, c.toast?.tone)
        assertEquals(afterHint, c.foundWords.size)
        assertNull(state.miniStats[MiniGame.HIVE])

        // Keep finding words until the goal is reached.
        val remaining = c.board.curatedWords.filter { it !in c.foundSet }
        var guard = 0
        for (word in remaining) {
            if (c.completed) break
            c.submit(word)
            guard++
        }
        assertTrue("Goal should be reachable from curated words", c.completed)
        assertTrue(c.won)
        assertTrue(c.resultSheetVisible)
        val result = c.result!!
        assertTrue(result.won)
        assertEquals(c.score, result.score)
        assertEquals(c.foundWords.size, result.moves)
        assertTrue(c.score >= c.board.goalScore)
        assertTrue(result.summary.contains("points"))
        assertTrue(result.hintUsed)
        val stats = state.miniStats.getValue(MiniGame.HIVE)
        assertEquals(1, stats.played)
        assertEquals(1, stats.wins)
        assertEquals(result.score, stats.bestScore)
        assertTrue(guard > 0)

        // While the overlay is open input is blocked; after dismissing, extra words are allowed.
        c.submit(c.board.curatedWords.first { it !in c.foundSet })
        assertTrue(c.completed)
        c.dismissResultSheet()
        val before = c.foundWords.size
        val extra = c.board.curatedWords.first { it !in c.foundSet }
        c.submit(extra)
        assertEquals(before + 1, c.foundWords.size)
        assertEquals(1, state.miniStats.getValue(MiniGame.HIVE).played) // recorded once

        // Free play resets the board and hint.
        c.startFree()
        assertFalse(c.completed)
        assertFalse(c.hintUsed)
        assertTrue(c.foundWords.isEmpty())
        assertEquals("", c.draft)
        assertFalse(c.resultSheetVisible)
    }

    @Test
    fun hiveDailyResultIsRecordedAndAlreadyDoneNoticeAppearsAfterRestart() {
        val state = newState(Random(22))
        val c = state.miniController(MiniGame.HIVE) as HiveController
        c.startDaily(today)
        assertTrue(c.isDaily)
        assertEquals("2026-12-26", c.dateKey)
        assertEquals(state.puzzleRepository.hives[state.puzzleRepository.dailyIndex(today, MiniGame.HIVE)], c.puzzle)

        // Solve the daily from curated words.
        for (word in c.board.curatedWords) {
            if (c.completed) break
            c.submit(word)
        }
        assertTrue(c.completed && c.won)
        val record = state.miniDailyResultForToday(MiniGame.HIVE)
        assertNotNull(record)
        assertEquals(today.toString(), record!!.dateKey)
        assertEquals(MiniGame.HIVE, record.game)
        assertTrue(record.won)
        assertTrue(state.miniSolvedDates().contains(today))
        assertEquals(1, state.dailyStreak())
        assertEquals("2026-12-26", GameStore(context).loadMiniDailyResults().keys.first())
        assertEquals(record, GameStore(context).loadMiniDailyResults().getValue("2026-12-26").getValue(MiniGame.HIVE))
        // Word Guess daily stats/history stay separate.
        assertEquals(GameStats(), state.stats)
        assertTrue(state.dailyResults.isEmpty())

        // Tapping the same live daily again reopens its overlay.
        c.dismissResultSheet()
        state.openDailyHub()
        state.openMiniDaily(MiniGame.HIVE, today)
        assertEquals(AppScreen.MINIGAME, state.screen)
        assertTrue(c.resultSheetVisible)

        // Simulate a fresh process: the finished daily shows a summary notice instead of a board.
        val reopened = newState(Random(99))
        reopened.openDailyHub()
        reopened.openMiniDaily(MiniGame.HIVE, today)
        assertEquals(AppScreen.DAILY, reopened.screen)
        assertEquals(record, reopened.dailyResultNotice)
        reopened.dismissDailyResultNotice()
        assertNull(reopened.dailyResultNotice)
        reopened.playMiniFree(MiniGame.HIVE)
        assertEquals(AppScreen.MINIGAME, reopened.screen)
        val fresh = reopened.miniController(MiniGame.HIVE) as HiveController
        assertFalse(fresh.isDaily)
        assertFalse(fresh.completed)
        // Daily history is untouched by the new free round.
        assertEquals(record, reopened.miniDailyResultForToday(MiniGame.HIVE))
    }

    // --------------------------------------------------------------------- Scramble

    @Test
    fun scrambleAcceptsLettersHintsAndReachesTheWordGoal() {
        val state = newState(Random(31))
        val c = state.miniController(MiniGame.SCRAMBLE) as ScrambleController
        assertTrue(c.usesKeyboard)
        assertEquals(PuzzleKind.FREE, c.kind)

        c.submit("ZZZZ")
        assertEquals(ToastTone.ERROR, c.toast?.tone)
        assertEquals(1, c.shakeTrigger)
        c.onKey(KeyPress.Backspace)
        repeat(3) { c.onKey(KeyPress.Backspace) }

        // Tapping the shown letters appends them; keyboard backspaces remove them.
        c.tapLetter(c.puzzle.letters[0])
        c.tapLetter(c.puzzle.letters[1])
        assertEquals(2, c.draft.length)
        repeat(2) { c.onKey(KeyPress.Backspace) }
        assertEquals("", c.draft)

        val word = c.board.curatedWords.first()
        c.submit(word)
        assertEquals(listOf(word), c.foundWords)
        assertEquals(ToastTone.SUCCESS, c.toast?.tone)
        assertEquals(ScrambleEngine.score(word), c.score)
        c.submit(word)
        assertEquals(ToastTone.INFO, c.toast?.tone)

        c.useHint()
        assertTrue(c.hintUsed)
        assertEquals(ToastTone.HINT, c.toast?.tone)
        assertEquals(2, c.foundWords.size)

        for (next in c.board.curatedWords.filter { it !in c.foundSet }) {
            if (c.completed) break
            c.submit(next)
        }
        assertTrue(c.completed && c.won)
        val result = c.result!!
        assertEquals(c.foundWords.size, result.moves)
        assertEquals(c.score, result.score)
        assertTrue(result.summary.contains("words"))
        assertTrue(result.hintUsed)
        assertEquals(1, state.miniStats.getValue(MiniGame.SCRAMBLE).wins)

        // Overlay blocks input until dismissed; then findings continue.
        c.dismissResultSheet()
        val before = c.foundWords.size
        val extra = c.board.curatedWords.first { it !in c.foundSet }
        c.submit(extra)
        assertEquals(before + 1, c.foundWords.size)
        assertEquals(1, state.miniStats.getValue(MiniGame.SCRAMBLE).played)

        c.startDaily(today)
        assertTrue(c.isDaily)
        assertEquals(state.puzzleRepository.dailyIndex(today, MiniGame.SCRAMBLE), state.puzzleRepository.scrambles.indexOf(c.puzzle))
        for (next in c.board.curatedWords) {
            if (c.completed) break
            c.submit(next)
        }
        assertTrue(c.won)
        assertEquals(today.toString(), state.miniDailyResultForToday(MiniGame.SCRAMBLE)?.dateKey)
    }

    // ----------------------------------------------------------------------- Ladder

    @Test
    fun ladderValidatesStepsUndoHintsAndSolvesDaily() {
        val state = newState(Random(41))
        val c = state.miniController(MiniGame.LADDER) as LadderController
        c.startDaily(today)
        assertTrue(c.isDaily)
        assertEquals(PuzzleKind.DAILY, c.kind)
        val puzzle = c.puzzle
        assertEquals(state.puzzleRepository.ladders[state.puzzleRepository.dailyIndex(today, MiniGame.LADDER)], puzzle)
        val path = LadderEngine.shortestPath(puzzle.start, puzzle.target, puzzle.length, state.repository)!!
        assertTrue(path.size - 1 <= puzzle.steps)

        // Short word rejected.
        c.submit("AB")
        assertEquals("Enter a 4-letter word", c.toast?.text)
        assertEquals(ToastTone.ERROR, c.toast?.tone)
        c.onKey(KeyPress.Backspace)
        c.onKey(KeyPress.Backspace)

        // Same word rejected.
        c.submit(puzzle.start)
        assertEquals("Change one letter", c.toast?.text)
        repeat(4) { c.onKey(KeyPress.Backspace) }

        // Word differing by more than one letter rejected.
        val far = if (puzzle.start == "ZZZZ") "AAAA" else "ZZZZ"
        if (!LadderEngine.differsByOne(puzzle.start, far)) {
            c.submit(far)
            assertEquals("Change exactly one letter", c.toast?.text)
            repeat(4) { c.onKey(KeyPress.Backspace) }
        }

        // First real step, undo, then hint.
        c.submit(path[1])
        assertEquals(listOf(path[1]), c.entered)
        assertEquals(path[1], c.currentWord)
        assertEquals(ToastTone.SUCCESS, c.toast?.tone)
        c.undo()
        assertTrue(c.entered.isEmpty())
        assertEquals(puzzle.start, c.currentWord)

        c.useHint()
        assertTrue(c.hintUsed)
        assertEquals(ToastTone.HINT, c.toast?.tone)
        assertEquals(listOf(path[1]), c.entered)
        // Hint cannot be reused.
        c.useHint()
        assertEquals(ToastTone.INFO, c.toast?.tone)
        assertEquals(listOf(path[1]), c.entered)

        // Climb the rest of the shortest path.
        for (next in path.drop(2)) {
            if (c.completed) break
            c.submit(next)
        }
        assertTrue("Ladder should be complete", c.completed)
        assertTrue(c.won)
        assertEquals(puzzle.target, c.entered.last())
        assertTrue(c.entered.size <= puzzle.steps)
        assertTrue(c.resultSheetVisible)
        val result = c.result!!
        assertTrue(result.won)
        assertTrue(result.hintUsed)
        assertEquals(c.entered.size, result.moves)
        assertTrue(result.summary.contains("steps"))
        assertEquals(1, state.miniStats.getValue(MiniGame.LADDER).wins)
        assertEquals(result, state.miniDailyResultForToday(MiniGame.LADDER))
        assertEquals(today.toString(), result.dateKey)
        assertEquals(1, state.dailyStreak()) // daily streak counts any solved daily puzzle

        // Finished daily ignores input/undo.
        c.submit("WORD")
        c.undo()
        assertEquals(path.last(), c.entered.last())
    }

    @Test
    fun ladderStartFreeHasKeyboardAndChangesPuzzle() {
        val state = newState(Random(42))
        val c = state.miniController(MiniGame.LADDER) as LadderController
        val first = c.puzzle
        c.startFree()
        assertFalse(c.isDaily)
        assertFalse(c.completed)
        assertTrue(c.entered.isEmpty())
        assertFalse(c.hintUsed)
        assertTrue(c.usesKeyboard)
        // The generator has 40 puzzles, so 20 draws must move away from the first one at least once.
        var changed = false
        var prev = c.puzzle
        repeat(20) {
            c.startFree()
            if (c.puzzle != prev) changed = true
            prev = c.puzzle
        }
        assertTrue(changed)
        assertNotNull(first)
    }

    // ----------------------------------------------------------------------- Groups

    @Test
    fun groupsSolveOneAwayHintAndLossFlow() {
        val state = newState(Random(51))
        val c = state.miniController(MiniGame.GROUPS) as GroupsController
        val puzzle = c.puzzle
        assertEquals(16, c.remainingWords.size)

        // Toggle and select exactly four words.
        val cat0 = puzzle.categories[0].words
        cat0.forEach { c.toggleWord(it) }
        assertEquals(cat0.toSet(), c.selectedWords.toSet())
        c.toggleWord(cat0[0])
        assertEquals(3, c.selectedWords.size)
        c.toggleWord(cat0[0])
        assertTrue(c.canSubmit)
        c.submitSelection()
        assertEquals(listOf(0), c.solvedGroups)
        assertEquals(12, c.remainingWords.size)
        assertEquals(ToastTone.SUCCESS, c.toast?.tone)
        assertEquals(0, c.mistakes)

        // Three from one group + one from another = one away, one mistake.
        val cat1 = puzzle.categories[1].words
        val cat2 = puzzle.categories[2].words
        listOf(cat1[0], cat1[1], cat1[2], cat2[0]).forEach { c.toggleWord(it) }
        c.submitSelection()
        assertEquals(1, c.mistakes)
        assertEquals(3, c.mistakesLeft)
        assertTrue(c.toast?.text?.startsWith("One away!") == true)
        assertEquals(ToastTone.ERROR, c.toast?.tone)
        assertTrue(c.selectedWords.isEmpty())
        assertEquals(listOf(0), c.solvedGroups)

        // Hint solves the easiest remaining category (cat1).
        c.useHint()
        assertTrue(c.hintUsed)
        assertEquals(listOf(0, 1), c.solvedGroups)
        assertEquals(ToastTone.HINT, c.toast?.tone)
        c.useHint()
        assertEquals(ToastTone.INFO, c.toast?.tone)

        // Finish categories 2 and 3.
        cat2.forEach { c.toggleWord(it) }
        c.submitSelection()
        assertEquals(listOf(0, 1, 2), c.solvedGroups)
        assertFalse(c.completed)
        puzzle.categories[3].words.forEach { c.toggleWord(it) }
        c.submitSelection()
        assertTrue(c.completed && c.won)
        val result = c.result!!
        assertEquals(75, result.score) // (4 - 1 mistake) * 25
        assertEquals(1, result.moves)
        assertTrue(result.summary.contains("1 mistake"))
        assertTrue(result.hintUsed)
        assertEquals(1, state.miniStats.getValue(MiniGame.GROUPS).wins)
        c.dismissResultSheet()
        // After completion the board ignores input.
        c.toggleWord(cat0[0])
        assertTrue(c.selectedWords.isEmpty())

        // A fresh free board can be lost with four wrong submissions.
        c.startFree()
        assertFalse(c.completed)
        assertTrue(c.solvedGroups.isEmpty())
        assertEquals(0, c.mistakes)
        assertNotEquals(puzzle.id, c.puzzle.id)
        val fresh = c.puzzle
        val wrong = listOf(fresh.categories[0].words[0], fresh.categories[0].words[1], fresh.categories[1].words[0], fresh.categories[1].words[1])
        repeat(4) { attempt ->
            wrong.forEach { c.toggleWord(it) }
            c.submitSelection()
            if (attempt < 3) {
                assertFalse(c.completed)
                assertEquals(attempt + 1, c.mistakes)
            }
        }
        assertTrue(c.completed)
        assertFalse(c.won)
        assertEquals(4, c.mistakes)
        assertTrue(c.result!!.summary.startsWith("Out of tries"))
        assertTrue(c.resultSheetVisible)
        val stats = state.miniStats.getValue(MiniGame.GROUPS)
        assertEquals(2, stats.played)
        assertEquals(1, stats.wins)
        assertEquals(0, stats.currentStreak)
        assertEquals(1, stats.maxStreak)
        c.dismissResultSheet()
        c.startDaily(today)
        assertTrue(c.isDaily)
        assertEquals(state.puzzleRepository.groups[state.puzzleRepository.dailyIndex(today, MiniGame.GROUPS)], c.puzzle)
        c.shuffleBoard()
        assertEquals(16, c.boardOrder.size)
        assertEquals(c.puzzle.board.toSet(), c.boardOrder.toSet())
    }

    // ------------------------------------------------------------------------- Swap

    @Test
    fun swapHintResetWinAndOutOfSwapsLoss() {
        val state = newState(Random(61))
        val c = state.miniController(MiniGame.SWAP) as SwapController
        val puzzle = c.puzzle
        assertEquals(puzzle.initialTiles, c.tiles)
        assertFalse(SwapEngine.isSolved(c.tiles, state.repository))

        // Selecting the same tile twice deselects it.
        c.onTileClick(0)
        assertEquals(0, c.selectedIndex)
        c.onTileClick(0)
        assertNull(c.selectedIndex)
        assertEquals(0, c.swapsUsed)

        // Hint performs one helpful swap.
        c.useHint()
        assertTrue(c.hintUsed)
        assertEquals(1, c.swapsUsed)
        assertEquals(ToastTone.HINT, c.toast?.tone)
        c.useHint()
        assertEquals(ToastTone.INFO, c.toast?.tone)
        assertEquals(1, c.swapsUsed)

        // Greedily finish with solution-fixing swaps.
        var guard = 0
        while (!c.completed && guard++ < 20) {
            val pair = SwapEngine.hintSwap(c.tiles, puzzle) ?: break
            c.onTileClick(pair.first)
            c.onTileClick(pair.second)
        }
        assertTrue("Swap puzzle should be solvable in a handful of swaps", c.completed)
        assertTrue(c.won)
        assertTrue(c.resultSheetVisible)
        val result = c.result!!
        assertTrue(result.won)
        assertEquals(c.swapsUsed, result.moves)
        assertTrue(c.swapsUsed <= puzzle.maxSwaps)
        val stars = SwapEngine.stars(c.swapsUsed, puzzle.par)
        assertEquals(stars * 20 + c.swapsLeft * 2, result.score)
        assertTrue(result.summary.contains("Solved in ${c.swapsUsed} swaps"))
        assertTrue(result.hintUsed)
        assertEquals(1, state.miniStats.getValue(MiniGame.SWAP).wins)
        assertTrue(state.miniStats.getValue(MiniGame.SWAP).bestScore >= result.score)
        assertTrue(SwapEngine.isSolved(c.tiles, state.repository))

        // Next free puzzle and reset restore the initial board.
        c.dismissResultSheet()
        c.startFree()
        assertFalse(c.completed)
        assertFalse(c.hintUsed)
        assertEquals(0, c.swapsUsed)
        assertEquals(c.puzzle.initialTiles, c.tiles)
        val initial = c.tiles
        c.onTileClick(0)
        c.onTileClick(1)
        assertEquals(1, c.swapsUsed)
        c.resetPuzzle()
        assertEquals(initial, c.tiles)
        assertEquals(0, c.swapsUsed)
        assertNull(c.selectedIndex)
        assertEquals(ToastTone.INFO, c.toast?.tone)

        // Toggling the same two tiles 10 times exhausts the swap budget.
        repeat(10) {
            c.onTileClick(0)
            c.onTileClick(1)
        }
        assertTrue(c.completed)
        assertFalse(c.won)
        assertEquals(puzzleToMax(c.puzzle), c.swapsUsed)
        assertTrue(c.result!!.summary.startsWith("Out of swaps"))
        assertEquals(ToastTone.INFO, c.toast?.tone)
        c.dismissResultSheet()
        // No more swaps after the loss.
        val swapsAtLoss = c.swapsUsed
        c.onTileClick(0)
        c.onTileClick(1)
        assertEquals(swapsAtLoss, c.swapsUsed)
        val stats = state.miniStats.getValue(MiniGame.SWAP)
        assertEquals(2, stats.played)
        assertEquals(1, stats.wins)

        c.startDaily(today)
        assertTrue(c.isDaily)
        assertEquals(state.puzzleRepository.swaps[state.puzzleRepository.dailyIndex(today, MiniGame.SWAP)], c.puzzle)
        assertEquals("2026-12-26", c.dateKey)
    }

    private fun puzzleToMax(puzzle: com.reewaaz.tilewise.core.SwapPuzzle): Int = puzzle.maxSwaps

    // -------------------------------------------------------- combined stats & reset

    @Test
    fun combinedDailyStreakAndResetCoverMiniGames() {
        val state = newState(Random(71))
        state.dismissHowTo()
        // Solve a mini daily (Ladder) with its shortest path.
        val ladder = state.miniController(MiniGame.LADDER) as LadderController
        ladder.startDaily(today)
        val path = LadderEngine.shortestPath(ladder.puzzle.start, ladder.puzzle.target, 4, state.repository)!!
        path.drop(1).forEach { ladder.submit(it) }
        assertTrue(ladder.completed && ladder.won)
        assertEquals(1, state.dailyStreak())
        assertEquals(today, state.miniSolvedDates().single())
        assertEquals(1, state.solvedTodayCount())
        assertTrue(state.playedTodayCount() >= 1)
        assertTrue(state.hasUnfinishedDailyToday())

        // Preferences persist through reset.
        state.updateThemeMode(ThemeMode.DARK)
        state.updateSound(false)
        state.updateKeyboardScale(1.3f)
        state.openDailyHub()
        state.openSettings()
        state.resetProgress()
        assertEquals(AppScreen.SETTINGS, state.screen)
        assertEquals(GameStats(), state.stats)
        assertTrue(state.miniStats.isEmpty())
        assertTrue(state.miniDailyResults.isEmpty())
        assertTrue(state.miniControllers.isEmpty())
        assertNull(state.activeMiniGame)
        assertNull(state.dailyResultNotice)
        assertEquals(0, state.dailyStreak())
        assertFalse(state.miniSolvedDates().contains(today))
        // Preferences are kept.
        assertEquals(ThemeMode.DARK, state.themeMode)
        assertFalse(state.soundEnabled)
        assertEquals(1.3f, state.keyboardScale, 0.001f)
        val store = GameStore(context)
        assertTrue(store.loadMiniStats().isEmpty())
        assertTrue(store.loadMiniDailyResults().isEmpty())
        assertEquals(ThemeMode.DARK, store.themeMode)
        assertFalse(store.soundEnabled)
        assertEquals(1.3f, store.keyboardScale, 0.001f)
        // State and store agree after a reset before any mini game is reopened.
        assertEquals(MiniStats(), state.miniStats[MiniGame.HIVE] ?: MiniStats())
        // Game switcher and mini navigation still work after reset.
        state.goBack()
        state.openGameSwitcher()
        assertTrue(state.showGameSwitcher)
        state.switchToMini(MiniGame.HIVE)
        assertFalse(state.showGameSwitcher)
        assertEquals(AppScreen.MINIGAME, state.screen)
        assertEquals(MiniGame.HIVE, state.activeMiniGame)
        // Word Guess mode switching from the switcher still works.
        state.goToWordGuess(GameMode.MEDIUM)
        assertEquals(AppScreen.GAME, state.screen)
        assertEquals(GameMode.MEDIUM, state.currentMode)
    }
}
