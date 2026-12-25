package com.reewaaz.tilewise.core

/** The three moods of Tilewise. Each mode hides a word of a fixed length. */
enum class GameMode(
    val length: Int,
    val label: String,
    val title: String,
    val subtitle: String,
    val slug: String,
) {
    EASY(4, "Easy", "EASY MODE", "(4-letter word length)", "easy"),
    MEDIUM(5, "Medium", "MEDIUM MODE", "(5-letter word length)", "medium"),
    HARD(6, "Hard", "HARD MODE", "(6-letter word length)", "hard");

    companion object {
        fun fromSlug(slug: String?): GameMode? = entries.firstOrNull { it.slug == slug }
        fun forLength(length: Int): GameMode? = entries.firstOrNull { it.length == length }
    }
}

enum class LetterState { CORRECT, PRESENT, ABSENT }

data class LetterMark(val letter: Char, val state: LetterState)

data class Guess(val word: String, val marks: List<LetterMark>) {
    val isWinning: Boolean get() = marks.isNotEmpty() && marks.all { it.state == LetterState.CORRECT }
}

/** Input events from either the on-screen keyboard or a physical keyboard. */
sealed interface KeyPress {
    data class Letter(val value: Char) : KeyPress
    data object Backspace : KeyPress
    data object Enter : KeyPress
}

enum class PuzzleKind { FREE, DAILY }

/** Everything needed to restore an in-progress or just-finished board. */
data class ActiveGame(
    val mode: GameMode,
    val kind: PuzzleKind,
    val dateKey: String? = null,
    val answer: String,
    val guesses: List<Guess> = emptyList(),
    val hintPos: Int? = null,
    val hintUsed: Boolean = false,
    val completed: Boolean = false,
    val won: Boolean = false,
)
