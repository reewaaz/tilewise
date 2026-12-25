package com.reewaaz.tilewise.core

/** Pure word-game rules: duplicate-aware scoring and keyboard colour priority. */
object GameEngine {
    const val MAX_GUESSES = 6

    fun evaluate(guess: String, answer: String): List<LetterMark> {
        val g = guess.uppercase()
        val a = answer.uppercase()
        require(g.length == a.length) { "Guess and answer must have the same length" }

        val states = arrayOfNulls<LetterState>(g.length)
        val remaining = IntArray(26)

        for (i in g.indices) {
            if (g[i] == a[i]) {
                states[i] = LetterState.CORRECT
            } else {
                remaining[a[i] - 'A']++
            }
        }
        for (i in g.indices) {
            if (states[i] != null) continue
            val c = g[i] - 'A'
            if (remaining[c] > 0) {
                states[i] = LetterState.PRESENT
                remaining[c]--
            } else {
                states[i] = LetterState.ABSENT
            }
        }
        return g.indices.map { LetterMark(g[it], states[it]!!) }
    }

    fun buildGuess(word: String, answer: String): Guess =
        Guess(word.uppercase(), evaluate(word, answer))

    /** A letter's key colour is the best state it has earned across all revealed guesses. */
    fun keyboardStates(guesses: List<Guess>): Map<Char, LetterState> {
        val best = mutableMapOf<Char, LetterState>()
        guesses.forEach { guess ->
            guess.marks.forEach { mark ->
                val current = best[mark.letter]
                if (current == null || rank(mark.state) > rank(current)) {
                    best[mark.letter] = mark.state
                }
            }
        }
        return best
    }

    private fun rank(state: LetterState): Int = when (state) {
        LetterState.ABSENT -> 0
        LetterState.PRESENT -> 1
        LetterState.CORRECT -> 2
    }
}
