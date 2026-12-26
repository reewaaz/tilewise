package com.reewaaz.tilewise

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.GroupsEngine
import com.reewaaz.tilewise.core.HiveEngine
import com.reewaaz.tilewise.core.HivePuzzle
import com.reewaaz.tilewise.core.LadderEngine
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.PuzzleRepository
import com.reewaaz.tilewise.core.ScrambleEngine
import com.reewaaz.tilewise.core.ScramblePuzzle
import com.reewaaz.tilewise.core.SwapEngine
import com.reewaaz.tilewise.core.WordRepository
import com.reewaaz.tilewise.core.wordOfTheDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MiniGamesTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var words: WordRepository
    private lateinit var puzzles: PuzzleRepository
    private val today: LocalDate = LocalDate.of(2026, 12, 26)

    @Before
    fun setUp() {
        words = WordRepository(context)
        puzzles = PuzzleRepository(context)
    }

    @Test
    fun puzzlePacksLoadWithExpectedCounts() {
        assertEquals(40, puzzles.hives.size)
        assertEquals(42, puzzles.scrambles.size)
        assertEquals(40, puzzles.ladders.size)
        assertEquals(32, puzzles.swaps.size)
        assertEquals(12, puzzles.groups.size)
        MiniGame.entries.forEach { game ->
            assertEquals(puzzles.count(game), when (game) {
                MiniGame.HIVE -> puzzles.hives.size
                MiniGame.SCRAMBLE -> puzzles.scrambles.size
                MiniGame.LADDER -> puzzles.ladders.size
                MiniGame.GROUPS -> puzzles.groups.size
                MiniGame.SWAP -> puzzles.swaps.size
            })
            val index = puzzles.dailyIndex(today, game)
            assertTrue(index in 0 until puzzles.count(game))
            assertEquals(index, puzzles.dailyIndex(today, game))
        }
    }

    @Test
    fun hivePuzzlesAreWellFormed() {
        var checked = 0
        for (puzzle in puzzles.hives) {
            assertEquals(5, puzzle.outer.size)
            assertEquals(6, puzzle.letters.size)
            assertFalse(puzzle.center in puzzle.outer)
            for (ch in puzzle.letters) assertTrue("$ch must be A-Z", ch in 'A'..'Z')
            checked++
        }
        assertEquals(40, checked)
        val board = HiveEngine.analyze(puzzles.hives.first(), words)
        assertTrue(board.curatedWords.isNotEmpty())
        assertTrue(board.acceptedWords.containsAll(board.curatedWords))
        assertTrue(board.maxScore > 0)
        assertTrue(board.goalScore in 1..board.maxScore)
        assertTrue(board.curatedWords.all { it.length in 4..6 && puzzles.hives.first().center in it })
        assertTrue(board.curatedWords.all { word -> word.all { it in puzzles.hives.first().letters } })
        // Every curated word is accepted by the validator too.
        assertTrue(board.curatedWords.all { it in board.acceptedWords })
    }

    @Test
    fun hiveScoringAndRanksFollowTheRules() {
        assertEquals(1, HiveEngine.score("WORD"))
        assertEquals(2, HiveEngine.score("PLANT"))
        assertEquals(3, HiveEngine.score("LETTER")) // 6 letters, repeated letters: no pangram bonus
        assertEquals(9, HiveEngine.score("GARDEN")) // 6 distinct letters: 3 + 6 pangram bonus
        assertEquals(9, HiveEngine.score("PLANET"))
        assertEquals("Beginner", HiveEngine.rankName(0, 100))
        assertEquals("Good", HiveEngine.rankName(45, 100))
        assertEquals("Solid", HiveEngine.rankName(60, 100))
        assertEquals("Genius", HiveEngine.rankName(100, 100))
        assertEquals("Genius", HiveEngine.rankName(120, 100))
    }

    @Test
    fun hiveValidationRejectsWrongLettersAndMissingCenter() {
        val puzzle = HivePuzzle(center = 'R', outer = listOf('C', 'E', 'O', 'T', 'V'))
        val board = HiveEngine.analyze(puzzle, words)
        // "COVE" has no R, so it cannot be accepted.
        assertFalse(board.acceptedWords.contains("COVE"))
        // "COVER" uses only c/o/v/e/r and includes R.
        assertTrue(board.acceptedWords.contains("COVER"))
        assertTrue(board.curatedWords.all { 'R' in it })
        assertTrue(board.acceptedWords.all { 'R' in it && it.all { ch -> ch in puzzle.letters } })
        assertNotNull(HiveEngine.hintWord(board, emptySet()))
    }

    @Test
    fun scramblePuzzlesAreWellFormed() {
        for (puzzle in puzzles.scrambles) {
            assertTrue(puzzle.letters.length in 5..6)
            assertTrue(puzzle.letters.all { it in 'A'..'Z' })
            val board = ScrambleEngine.analyze(puzzle, words)
            assertTrue("Expected a curated set for ${puzzle.letters}", board.curatedWords.size >= 5)
            assertTrue(board.goalCount in 1..board.curatedWords.size)
            assertTrue(board.acceptedWords.containsAll(board.curatedWords))
            assertTrue(board.curatedWords.all { it.length in 4..puzzle.letters.length })
            // At least one word uses every letter (a full-length word exists in the pack).
            assertTrue(board.curatedWords.any { it.length == puzzle.letters.length })
        }
        assertEquals(1, ScrambleEngine.score("WORD"))
        assertEquals(2, ScrambleEngine.score("WORDS"))
        assertEquals(3, ScrambleEngine.score("GARDEN"))
    }

    @Test
    fun scrambleRejectsWordsThatNeedMoreLetters() {
        val puzzle = ScramblePuzzle(letters = "AABBCD")
        val board = ScrambleEngine.analyze(puzzle, words)
        // "CAB" is three letters and is never allowed.
        assertFalse(board.acceptedWords.contains("CAB"))
        // Three As are more than the two available.
        assertFalse(board.acceptedWords.contains("ABACAS"))
        assertTrue(board.acceptedWords.all { it.length in 4..6 })
    }

    @Test
    fun ladderPacksHaveShortValidPaths() {
        for (puzzle in puzzles.ladders) {
            assertEquals(4, puzzle.start.length)
            assertEquals(4, puzzle.target.length)
            assertNotEquals(puzzle.start, puzzle.target)
            assertTrue(puzzle.steps in 4..5)
            assertTrue(words.isValid(puzzle.start, 4))
            assertTrue(words.isValid(puzzle.target, 4))
            val path = LadderEngine.shortestPath(puzzle.start, puzzle.target, 4, words)
            assertNotNull("No ladder from ${puzzle.start} to ${puzzle.target}", path)
            assertEquals(puzzle.start, path!!.first())
            assertEquals(puzzle.target, path.last())
            assertTrue("Shortest path should fit in ${puzzle.steps} steps", path.size - 1 <= puzzle.steps)
            for (i in 1 until path.size) {
                assertTrue("Bad step ${path[i - 1]} -> ${path[i]}", LadderEngine.differsByOne(path[i - 1], path[i]))
                assertTrue(words.isValid(path[i], 4))
            }
        }
    }

    @Test
    fun ladderDiffAndScoring() {
        assertTrue(LadderEngine.differsByOne("COLD", "CORD"))
        assertFalse(LadderEngine.differsByOne("COLD", "COLD"))
        assertFalse(LadderEngine.differsByOne("COLD", "WARM"))
        assertFalse(LadderEngine.differsByOne("COLD", "CORDS"))
        val puzzle = puzzles.ladders.first()
        val parScore = LadderEngine.score(puzzle, puzzle.steps, hintUsed = false)
        assertTrue(parScore > LadderEngine.score(puzzle, puzzle.steps + 1, hintUsed = false))
        assertTrue(parScore > LadderEngine.score(puzzle, puzzle.steps, hintUsed = true))
        assertNotNull(LadderEngine.shortestPath(puzzle.start, puzzle.start, 4, words))
    }

    @Test
    fun groupsPuzzlesAreConsistentAndUnique() {
        val ids = mutableSetOf<String>()
        for (puzzle in puzzles.groups) {
            assertTrue(ids.add(puzzle.id))
            assertEquals(16, puzzle.board.size)
            assertEquals(16, puzzle.board.toSet().size)
            assertEquals(4, puzzle.categories.size)
            val fromCategories = puzzle.categories.flatMap { it.words }
            assertEquals(16, fromCategories.size)
            assertEquals(puzzle.board.toSet(), fromCategories.toSet())
            assertEquals(setOf(0, 1, 2, 3), puzzle.categories.map { it.difficulty }.toSet())
            puzzle.categories.forEach { category ->
                assertEquals(4, category.words.size)
                assertTrue(category.name.isNotBlank())
                assertTrue(category.words.all { it == it.uppercase() })
            }
            val firstCategoryWords = puzzle.categories[0].words
            assertEquals(0, GroupsEngine.matchingCategory(puzzle, firstCategoryWords))
            assertFalse(GroupsEngine.isOneAway(puzzle, firstCategoryWords))
            val mixed = listOf(puzzle.categories[1].words[0], puzzle.categories[1].words[1], puzzle.categories[1].words[2], puzzle.categories[2].words[0])
            assertEquals(null, GroupsEngine.matchingCategory(puzzle, mixed))
            assertTrue(GroupsEngine.isOneAway(puzzle, mixed))
            assertEquals(null, GroupsEngine.matchingCategory(puzzle, firstCategoryWords.take(3)))
        }
    }

    @Test
    fun swapPuzzlesAreSolvableBalancedWordSquares() {
        for (puzzle in puzzles.swaps) {
            assertEquals(4, puzzle.solution.size)
            assertEquals(16, puzzle.solutionTiles.size)
            assertEquals(16, puzzle.initialTiles.size)
            assertTrue(puzzle.solution.all { words.isValid(it, 4) })
            assertTrue(puzzle.par in 5..7)
            assertTrue(puzzle.maxSwaps >= puzzle.par)
            // Solution rows AND columns are the four words (symmetric square).
            val solutionTiles = puzzle.solutionTiles
            assertTrue(SwapEngine.isSolved(solutionTiles, words))
            for (i in 0 until 4) {
                assertEquals(puzzle.solution[i], SwapEngine.rowWord(solutionTiles, i))
                assertEquals(puzzle.solution[i], SwapEngine.columnWord(solutionTiles, i))
            }
            assertFalse("${puzzle.solution}: scrambled board should not already be solved", SwapEngine.isSolved(puzzle.initialTiles, words))
            assertTrue(puzzle.initialTiles.groupingBy { it }.eachCount() == solutionTiles.groupingBy { it }.eachCount())
        }
    }

    @Test
    fun swapEngineSwapsHintsAndScoresStars() {
        val puzzle = puzzles.swaps.first()
        val initial = puzzle.initialTiles
        val pair = SwapEngine.hintSwap(initial, puzzle)
        assertNotNull(pair)
        val swapped = SwapEngine.swap(initial, pair!!.first, pair.second)
        assertNotEquals(initial, swapped)
        val mismatchBefore = SwapEngine.solutionMatches(initial, puzzle).count { !it }
        val mismatchAfter = SwapEngine.solutionMatches(swapped, puzzle).count { !it }
        assertTrue(mismatchAfter < mismatchBefore)
        assertEquals(initial, SwapEngine.swap(swapped, pair.first, pair.second))
        assertEquals(3, SwapEngine.stars(puzzle.par, puzzle.par))
        assertEquals(2, SwapEngine.stars(puzzle.par + 1, puzzle.par))
        assertEquals(2, SwapEngine.stars(puzzle.par + 2, puzzle.par))
        assertEquals(1, SwapEngine.stars(puzzle.par + 3, puzzle.par))
        assertTrue(SwapEngine.validLines(initial, words).size == 8)
        assertNotNull(SwapEngine.hintSwap(initial, puzzle))
        assertEquals(null, SwapEngine.hintSwap(puzzle.solutionTiles, puzzle))
    }

    @Test
    fun wordOfTheDayIsDeterministicAndAlwaysDefined() {
        val first = wordOfTheDay(today, words)
        val second = wordOfTheDay(today, words)
        assertEquals(first, second)
        assertEquals(GameMode.HARD, first.mode)
        assertEquals(6, first.word.length)
        assertTrue(words.isAnswer(first.word, 6))
        assertNotNull(first.definition)
        assertTrue(first.definition!!.definition.isNotBlank())
        val otherDay = wordOfTheDay(today.plusDays(1), words)
        assertEquals(6, otherDay.word.length)
        // Every pool word is a real, defined six-letter answer, and picks vary across dates.
        assertTrue(first.word in com.reewaaz.tilewise.core.WORD_OF_THE_DAY_POOL)
        com.reewaaz.tilewise.core.WORD_OF_THE_DAY_POOL.forEach { word ->
            assertTrue("$word must be a hard answer", words.isAnswer(word, 6))
            assertNotNull("$word needs a definition", words.definition(word))
        }
        val picks = (0 until 60).map { wordOfTheDay(today.plusDays(it.toLong()), words).word }.toSet()
        assertTrue(picks.size >= 25)
    }

    @Test
    fun genericDailyHashIsStableAndBounded() {
        val a = DailyPuzzle.indexFor(today, "hive", 40)
        val b = DailyPuzzle.indexFor(today, "hive", 40)
        assertEquals(a, b)
        assertTrue(a in 0 until 40)
        val dateA = (0 until 60).map { DailyPuzzle.indexFor(today.plusDays(it.toLong()), MiniGame.SWAP.id, 32) }
        assertTrue(dateA.toSet().size >= 20)
        assertEquals(0, DailyPuzzle.indexFor(today, "x", 0))
        // Existing Word Guess hash wiring stays put.
        assertEquals(DailyPuzzle.indexFor(today, "easy", 10), DailyPuzzle.indexFor(today, GameMode.EASY, 10))
    }
}
