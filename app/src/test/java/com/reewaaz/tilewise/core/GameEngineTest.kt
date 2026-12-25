package com.reewaaz.tilewise.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private fun states(guess: String, answer: String) =
        GameEngine.evaluate(guess, answer).map { it.state }

    private fun correct() = LetterState.CORRECT
    private fun present() = LetterState.PRESENT
    private fun absent() = LetterState.ABSENT

    @Test
    fun exactMatchIsAllCorrect() {
        assertEquals(List(5) { correct() }, states("CRANE", "CRANE"))
        assertEquals(List(4) { correct() }, states("WISP", "WISP"))
        assertEquals(List(6) { correct() }, states("GARDEN", "GARDEN"))
        assertTrue(GameEngine.buildGuess("crane", "CRANE").isWinning)
    }

    @Test
    fun wrongSpotAndAbsentLettersAreScored() {
        // Answer PINE: PACK → P correct, A/C/K absent.
        assertEquals(listOf(correct(), absent(), absent(), absent()), states("PACK", "PINE"))
        // SPAR → S absent, P present (P is at index 0 in PINE), A/R absent.
        assertEquals(listOf(absent(), present(), absent(), absent()), states("SPAR", "PINE"))
        assertEquals(listOf(absent(), absent(), absent(), absent()), states("COLD", "PINE"))
    }

    @Test
    fun duplicateLettersInGuessAreOnlyCountedAsOftenAsInAnswer() {
        // APPLE vs PAPER: P at 0 is present, A at 1 is present, P at 2 is correct, E at 3 is present, R absent.
        assertEquals(
            listOf(present(), present(), correct(), present(), absent()),
            states("PAPER", "APPLE"),
        )
        // ROBOT vs FLOOR: the first O in FLOOR consumes the spare O; the later O is only present.
        assertEquals(
            listOf(absent(), absent(), present(), correct(), present()),
            states("FLOOR", "ROBOT"),
        )
        // ROBOT vs ROGER: the first R is exact; the later R has no spare copy left.
        assertEquals(
            listOf(correct(), correct(), absent(), absent(), absent()),
            states("ROGER", "ROBOT"),
        )
    }

    @Test
    fun exactMatchesAreReservedBeforePresentMatches() {
        // ROBOT vs OOOOR: both exact O matches are claimed before the leftover R becomes present.
        assertEquals(
            listOf(absent(), correct(), absent(), correct(), present()),
            states("OOOOR", "ROBOT"),
        )
    }

    @Test
    fun evaluationReturnsLettersInGuessOrder() {
        val marks = GameEngine.evaluate("crane", "SPINE")
        assertEquals(listOf('C', 'R', 'A', 'N', 'E'), marks.map { it.letter })
        // C absent, R absent, A absent, N correct, E correct.
        assertEquals(listOf(absent(), absent(), absent(), correct(), correct()), marks.map { it.state })
    }

    @Test
    fun mismatchedLengthsAreRejected() {
        var threw = false
        try {
            GameEngine.evaluate("CRANE", "WISP")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun keyboardStatesKeepTheBestStatePerLetter() {
        val guesses = listOf(
            GameEngine.buildGuess("CRANE", "SPINE"), // C absent, R absent, A absent, N correct, E correct
            GameEngine.buildGuess("SPARE", "SPINE"), // S correct, P correct, A absent, R absent, E correct
            GameEngine.buildGuess("ROAST", "SPINE"), // R/O/A/T absent; S would be present
        )
        val keys = GameEngine.keyboardStates(guesses)
        assertEquals(LetterState.CORRECT, keys['S'])
        assertEquals(LetterState.CORRECT, keys['P'])
        assertEquals(LetterState.CORRECT, keys['N'])
        assertEquals(LetterState.CORRECT, keys['E'])
        assertEquals(LetterState.ABSENT, keys['C'])
        assertEquals(LetterState.ABSENT, keys['A'])
        assertEquals(LetterState.ABSENT, keys['R'])
    }

    @Test
    fun keyboardUpgradesAbsentToPresentAndPresentToCorrect() {
        // Answer ABIDE. CRANE: A correct, E present, C/R/N absent.
        // Then ABIDE: A correct, B correct, I correct, D correct, E correct.
        val guesses = listOf(
            GameEngine.buildGuess("CRANE", "ABIDE"),
            GameEngine.buildGuess("ABIDE", "ABIDE"),
        )
        val keys = GameEngine.keyboardStates(guesses)
        assertEquals(LetterState.CORRECT, keys['A'])
        assertEquals(LetterState.CORRECT, keys['E'])
        assertEquals(LetterState.CORRECT, keys['B'])
        assertEquals(LetterState.ABSENT, keys['C'])
        assertEquals(LetterState.ABSENT, keys['R'])
        assertFalse(keys.containsKey('Z'))
        assertTrue(GameEngine.keyboardStates(emptyList()).isEmpty())
    }

    @Test
    fun presentStateUpgradesToCorrectOnALaterGuess() {
        // Answer CRANE. SLATE: L absent, A correct? SLATE has A at index 2, CRANE A at index 2 → correct.
        // Use SPARE: S absent, P absent, A correct, R present, E correct.
        // Then CRANE: R becomes correct.
        val guesses = listOf(
            GameEngine.buildGuess("SPARE", "CRANE"),
            GameEngine.buildGuess("CRANE", "CRANE"),
        )
        val keys = GameEngine.keyboardStates(guesses)
        assertEquals(LetterState.PRESENT, GameEngine.keyboardStates(listOf(guesses.first()))['R'])
        assertEquals(LetterState.CORRECT, keys['R'])
    }
}
