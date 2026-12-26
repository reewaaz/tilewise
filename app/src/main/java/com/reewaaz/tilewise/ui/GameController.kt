package com.reewaaz.tilewise.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.reewaaz.tilewise.core.ActiveGame
import com.reewaaz.tilewise.core.Badge
import com.reewaaz.tilewise.core.DailyPuzzle
import com.reewaaz.tilewise.core.DailyResult
import com.reewaaz.tilewise.core.GameEngine
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.Guess
import com.reewaaz.tilewise.core.KeyPress
import com.reewaaz.tilewise.core.LetterState
import com.reewaaz.tilewise.core.PuzzleKind
import com.reewaaz.tilewise.core.WordRepository
import com.reewaaz.tilewise.data.GameStore
import java.time.LocalDate
import java.util.Locale
import kotlin.random.Random

enum class ToastTone { INFO, ERROR, HINT, SUCCESS }

data class ToastMessage(val id: Long, val text: String, val tone: ToastTone)

/** Snapshot of the row currently being typed (including an optional revealed hint). */
data class CurrentRow(
    val cells: List<Char?>,
    val hintPos: Int?,
    val cursorPos: Int?,
    val isFull: Boolean,
)

/**
 * Compose state holder for one mode's active board. One controller exists per mode so
 * switching modes never loses an in-progress puzzle. All three boards are persisted.
 */
class GameController(
    val mode: GameMode,
    private val repository: WordRepository,
    private val store: GameStore,
    private val recordResult: (
        mode: GameMode,
        kind: PuzzleKind,
        dateKey: String?,
        won: Boolean,
        guessCount: Int,
        hintUsed: Boolean,
        guessWords: List<String>,
    ) -> List<Badge>,
    private val random: Random = Random.Default,
    private val todayDate: LocalDate = LocalDate.now(),
) {
    var active: ActiveGame by mutableStateOf(resolveInitialActive())
        private set

    var draft: String by mutableStateOf("")
        private set

    var animatingRow: Int? by mutableStateOf(null)
        private set

    var shakeTrigger by mutableIntStateOf(0)
        private set

    var toast: ToastMessage? by mutableStateOf(null)
        private set

    var keyboard: Map<Char, LetterState> by mutableStateOf(keyboardFor(active))
        private set

    var pendingResultSheet: Boolean by mutableStateOf(false)
        private set

    var resultSheetVisible: Boolean by mutableStateOf(false)
        private set

    var celebrateRow: Int? by mutableStateOf(null)
        private set

    var unlockedBadgesInResult: List<Badge> by mutableStateOf(emptyList())
        private set

    var puzzleNonce by mutableIntStateOf(0)
        private set

    private var nextToastId = 0L

    val answer: String get() = active.answer
    val guesses: List<Guess> get() = active.guesses
    val completed: Boolean get() = active.completed
    val won: Boolean get() = active.won
    val isDaily: Boolean get() = active.kind == PuzzleKind.DAILY
    val dateKey: String? get() = active.dateKey
    val hintUsed: Boolean get() = active.hintUsed
    val hintPos: Int? get() = active.hintPos
    val currentRowIndex: Int get() = active.guesses.size
    val maxDraftLength: Int get() = mode.length - if (active.hintPos != null) 1 else 0
    val showCompletionPanel: Boolean get() = active.completed && animatingRow == null

    // ------------------------------------------------------------- initial load

    private fun resolveInitialActive(): ActiveGame {
        val stored = store.loadActive(mode)
        val todayKey = DailyPuzzle.dateKey(todayDate)
        if (stored != null) {
            if (stored.kind == PuzzleKind.FREE) return stored
            if (stored.dateKey == todayKey) return stored
            // A daily board from a previous day: roll forward to today's daily.
            val todayResult = store.loadDailyResults()[todayKey]?.get(mode)
            return if (todayResult != null) activeFromDailyResult(todayResult) else createDailyGame(todayKey)
        }
        val free = createFreeGame(exclude = null)
        store.saveActive(free)
        return free
    }

    private fun activeFromDailyResult(result: DailyResult): ActiveGame {
        val date = DailyPuzzle.parseDateKeyOrNull(result.dateKey) ?: todayDate
        val answer = DailyPuzzle.answerFor(date, mode, repository.answers(mode.length))
        val guesses = result.guesses
            .filter { it.length == mode.length }
            .take(GameEngine.MAX_GUESSES)
            .map { GameEngine.buildGuess(it, answer) }
        val won = guesses.lastOrNull()?.isWinning == true
        return ActiveGame(
            mode = mode,
            kind = PuzzleKind.DAILY,
            dateKey = result.dateKey,
            answer = answer,
            guesses = guesses,
            hintPos = null,
            hintUsed = result.hintUsed,
            completed = true,
            won = won,
        )
    }

    private fun createDailyGame(dateKey: String): ActiveGame {
        val date = DailyPuzzle.parseDateKeyOrNull(dateKey) ?: todayDate
        val answer = DailyPuzzle.answerFor(date, mode, repository.answers(mode.length))
        return ActiveGame(
            mode = mode,
            kind = PuzzleKind.DAILY,
            dateKey = dateKey,
            answer = answer,
        )
    }

    private fun createFreeGame(exclude: String?): ActiveGame {
        val answers = repository.answers(mode.length)
        val dailyAnswer = DailyPuzzle.answerFor(todayDate, mode, answers)
        val recent = store.loadRecentAnswers(mode)
        val recentSet = recent.toSet()
        var candidates = answers.filter { it != dailyAnswer && it != exclude && it !in recentSet }
        if (candidates.isEmpty()) {
            // The player has seen every word recently: start the cycle over.
            store.saveRecentAnswers(mode, emptyList())
            candidates = answers.filter { it != dailyAnswer && it != exclude }
            if (candidates.isEmpty()) candidates = answers
        }
        val answer = candidates[random.nextInt(candidates.size)]
        val updatedRecent = (store.loadRecentAnswers(mode) + answer).takeLast(RECENT_LIMIT)
        store.saveRecentAnswers(mode, updatedRecent)
        return ActiveGame(mode = mode, kind = PuzzleKind.FREE, answer = answer)
    }

    private fun keyboardFor(game: ActiveGame): Map<Char, LetterState> =
        GameEngine.keyboardStates(game.guesses)

    // ----------------------------------------------------------- puzzle changes

    /** Starts a fresh free-play word, keeping the current one out of the next draw if possible. */
    fun startFree() {
        val next = createFreeGame(exclude = active.answer.takeIf { active.kind == PuzzleKind.FREE })
        store.saveActive(next)
        applyNewGame(next)
    }

    /**
     * Opens today's daily puzzle. An in-progress board resumes; a completed daily is rebuilt
     * from local history; otherwise a new deterministic daily word is created.
     */
    fun startDaily(date: LocalDate = todayDate) {
        val dateKey = DailyPuzzle.dateKey(date)
        val existing = active
        if (existing.kind == PuzzleKind.DAILY && existing.dateKey == dateKey) {
            resetTransientState(keepToast = false)
            puzzleNonce++
            return
        }
        val result = store.loadDailyResults()[dateKey]?.get(mode)
        val next = if (result != null) activeFromDailyResult(result) else createDailyGame(dateKey)
        store.saveActive(next)
        applyNewGame(next)
    }

    private fun applyNewGame(next: ActiveGame) {
        active = next
        draft = ""
        animatingRow = null
        shakeTrigger = 0
        toast = null
        keyboard = keyboardFor(next)
        pendingResultSheet = false
        resultSheetVisible = false
        celebrateRow = null
        unlockedBadgesInResult = emptyList()
        puzzleNonce++
    }

    private fun resetTransientState(keepToast: Boolean) {
        draft = ""
        animatingRow = null
        pendingResultSheet = false
        resultSheetVisible = false
        celebrateRow = null
        unlockedBadgesInResult = emptyList()
        keyboard = keyboardFor(active)
        if (!keepToast) toast = null
    }

    // ------------------------------------------------------------------- input

    fun currentRow(): CurrentRow {
        val length = mode.length
        val cells = MutableList<Char?>(length) { null }
        val hint = active.hintPos
        var draftIndex = 0
        for (i in 0 until length) {
            if (i == hint) {
                cells[i] = active.answer[i]
            } else if (draftIndex < draft.length) {
                cells[i] = draft[draftIndex]
                draftIndex++
            }
        }
        val canType = !active.completed && animatingRow == null
        val cursor = if (!canType) null else (0 until length).firstOrNull { it != hint && cells[it] == null }
        return CurrentRow(
            cells = cells,
            hintPos = hint,
            cursorPos = cursor,
            isFull = cells.none { it == null },
        )
    }

    fun onKey(key: KeyPress) {
        if (animatingRow != null || active.completed || resultSheetVisible) return
        when (key) {
            is KeyPress.Letter -> {
                val ch = key.value.uppercase(Locale.ROOT).firstOrNull() ?: return
                if (ch in 'A'..'Z' && draft.length < maxDraftLength) {
                    draft += ch
                }
            }
            KeyPress.Backspace -> {
                if (draft.isNotEmpty()) draft = draft.dropLast(1)
            }
            KeyPress.Enter -> submit()
        }
    }

    private fun submit() {
        if (animatingRow != null || active.completed || resultSheetVisible) return
        val row = currentRow()
        if (!row.isFull) {
            reject("Not enough letters")
            return
        }
        val word = row.cells.joinToString("") { it?.toString() ?: "" }.uppercase(Locale.ROOT)
        if (!repository.isValid(word, mode.length)) {
            reject("Not in word list")
            return
        }

        toast = null
        val marks = GameEngine.evaluate(word, active.answer)
        val guess = Guess(word, marks)
        val newGuesses = active.guesses + guess
        val isWin = guess.isWinning
        val isFinal = isWin || newGuesses.size >= GameEngine.MAX_GUESSES
        val updated = active.copy(
            guesses = newGuesses,
            hintPos = null,
            completed = isFinal,
            won = isWin,
        )
        active = updated
        draft = ""
        store.saveActive(updated)
        animatingRow = newGuesses.lastIndex

        if (isFinal) {
            pendingResultSheet = true
            unlockedBadgesInResult = recordResult(
                mode,
                updated.kind,
                updated.dateKey,
                isWin,
                newGuesses.size,
                updated.hintUsed,
                newGuesses.map { it.word },
            )
        }
    }

    private fun reject(text: String) {
        emitToast(text, ToastTone.ERROR)
        shakeTrigger++
    }

    // ---------------------------------------------------------------- hint flow

    fun useHint() {
        if (active.completed || animatingRow != null) return
        if (active.hintUsed) {
            emitToast("Your hint for this word is used", ToastTone.INFO)
            return
        }
        val typed = draft.length
        if (typed >= mode.length - 1) {
            reject("Submit or erase a letter first")
            return
        }
        // Reveal one of the cells the player has not typed yet, so letters never shift.
        val choices = typed until mode.length
        val pos = choices.first + random.nextInt(choices.last - choices.first + 1)
        active = active.copy(hintPos = pos, hintUsed = true)
        store.saveActive(active)
        emitToast("Hint: ${active.answer[pos]} is letter ${pos + 1}", ToastTone.HINT)
    }

    // ------------------------------------------------------------- reveal flow

    fun revealDurationMs(): Long = (mode.length - 1) * 85L + 360L

    /** Called by the UI once the staggered tile flip has finished. */
    fun completeReveal() {
        val row = animatingRow ?: return
        animatingRow = null
        keyboard = GameEngine.keyboardStates(active.guesses)
        celebrateRow = if (active.completed && active.won && active.guesses.lastIndex == row) row else null
    }

    /** Opens the result overlay after a live finish (never for restored boards). */
    fun openResultSheet() {
        if (active.completed && pendingResultSheet) {
            pendingResultSheet = false
            resultSheetVisible = true
        }
    }

    fun dismissResultSheet() {
        resultSheetVisible = false
        celebrateRow = null
    }

    // ------------------------------------------------------------------- toasts

    private fun emitToast(text: String, tone: ToastTone) {
        toast = ToastMessage(id = ++nextToastId, text = text, tone = tone)
    }

    fun clearToast(id: Long) {
        if (toast?.id == id) toast = null
    }

    companion object {
        const val RECENT_LIMIT = 120
    }
}
