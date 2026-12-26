package com.reewaaz.tilewise.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.reewaaz.tilewise.core.GroupsEngine
import com.reewaaz.tilewise.core.GroupsPuzzle
import com.reewaaz.tilewise.core.HiveBoard
import com.reewaaz.tilewise.core.HiveEngine
import com.reewaaz.tilewise.core.HivePuzzle
import com.reewaaz.tilewise.core.KeyPress
import com.reewaaz.tilewise.core.LadderEngine
import com.reewaaz.tilewise.core.LadderPuzzle
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.MiniResult
import com.reewaaz.tilewise.core.PuzzleKind
import com.reewaaz.tilewise.core.PuzzleRepository
import com.reewaaz.tilewise.core.ScrambleBoard
import com.reewaaz.tilewise.core.ScrambleEngine
import com.reewaaz.tilewise.core.ScramblePuzzle
import com.reewaaz.tilewise.core.SwapEngine
import com.reewaaz.tilewise.core.SwapPuzzle
import com.reewaaz.tilewise.core.WordRepository
import com.reewaaz.tilewise.core.DailyPuzzle
import java.time.LocalDate
import java.util.Locale
import kotlin.random.Random

/**
 * Shared Compose state for the five extra puzzles. Each controller owns one active board,
 * starts in free play and can switch to a deterministic daily puzzle.
 */
abstract class MiniController(
    val game: MiniGame,
    protected val repository: WordRepository,
    protected val puzzles: PuzzleRepository,
    protected val random: Random,
    protected val todayDate: LocalDate,
    private val onResult: (MiniResult) -> Unit,
) {
    var kind by mutableStateOf(PuzzleKind.FREE)
        private set
    var dateKey by mutableStateOf<String?>(null)
        private set
    var puzzleNonce by mutableIntStateOf(0)
        private set
    var hintUsed by mutableStateOf(false)
        protected set
    var completed by mutableStateOf(false)
        protected set
    var won by mutableStateOf(false)
        protected set
    var result by mutableStateOf<MiniResult?>(null)
        protected set
    var resultSheetVisible by mutableStateOf(false)
        protected set
    var toast by mutableStateOf<ToastMessage?>(null)
        protected set

    private var nextToastId = 0L

    val isDaily: Boolean get() = kind == PuzzleKind.DAILY
    open val canKeepPlaying: Boolean get() = false
    open val usesKeyboard: Boolean get() = false
    protected abstract val currentPuzzleIndex: Int

    protected abstract fun setupPuzzle(index: Int, daily: Boolean, dateKey: String?)

    protected fun startFreshFree() {
        begin(PuzzleKind.FREE, null, nextFreeIndex(puzzles.count(game), null))
    }

    fun startFree() {
        begin(PuzzleKind.FREE, null, nextFreeIndex(puzzles.count(game), currentPuzzleIndex))
    }

    fun startDaily(date: LocalDate = todayDate) {
        val key = DailyPuzzle.dateKey(date)
        if (kind == PuzzleKind.DAILY && dateKey == key) {
            // Resuming the live daily board: bring back its result if it was already finished.
            resultSheetVisible = completed
            return
        }
        begin(PuzzleKind.DAILY, key, puzzles.dailyIndex(date, game))
    }

    protected fun begin(newKind: PuzzleKind, newDate: String?, index: Int) {
        kind = newKind
        dateKey = newDate
        hintUsed = false
        completed = false
        won = false
        result = null
        resultSheetVisible = false
        toast = null
        setupPuzzle(index, newKind == PuzzleKind.DAILY, newDate)
        puzzleNonce++
    }

    private fun nextFreeIndex(count: Int, current: Int?): Int {
        if (count <= 1) return 0
        var candidate: Int
        var guard = 0
        do {
            candidate = random.nextInt(count)
        } while (candidate == current && guard++ < 24)
        return candidate
    }

    fun matches(kind: PuzzleKind, dateKey: String?): Boolean = this.kind == kind && this.dateKey == dateKey

    fun dismissResultSheet() {
        resultSheetVisible = false
    }

    protected fun finish(won: Boolean, score: Int, moves: Int, summary: String) {
        if (completed) return
        completed = true
        this.won = won
        val record = MiniResult(
            dateKey = dateKey.takeIf { isDaily },
            game = game,
            won = won,
            score = score,
            moves = moves,
            summary = summary,
            hintUsed = hintUsed,
        )
        result = record
        resultSheetVisible = true
        onResult(record)
    }

    protected fun emitToast(text: String, tone: ToastTone) {
        toast = ToastMessage(++nextToastId, text, tone)
    }

    fun clearToast(id: Long) {
        if (toast?.id == id) toast = null
    }

    open fun useHint() {}
    open fun onKey(key: KeyPress) {}
    open fun undo() {}
    open fun resetPuzzle() {}
}

// ----------------------------------------------------------------------------- Hive

class HiveController(
    repository: WordRepository,
    puzzles: PuzzleRepository,
    random: Random,
    todayDate: LocalDate,
    onResult: (MiniResult) -> Unit,
) : MiniController(MiniGame.HIVE, repository, puzzles, random, todayDate, onResult) {

    lateinit var puzzle: HivePuzzle
        private set
    lateinit var board: HiveBoard
        private set
    var foundWords by mutableStateOf<List<String>>(emptyList())
        private set
    var draft by mutableStateOf("")
        private set
    var shakeTrigger by mutableIntStateOf(0)
        private set
    private var index = -1

    override val currentPuzzleIndex: Int get() = index
    override val canKeepPlaying: Boolean get() = true
    override val usesKeyboard: Boolean get() = true

    val foundSet: Set<String> get() = foundWords.toSet()
    val score: Int get() = foundWords.sumOf { HiveEngine.score(it) }
    val rank: String get() = HiveEngine.rankName(score, board.maxScore)
    val goalProgress: Float get() = (score.toFloat() / board.goalScore).coerceIn(0f, 1f)
    val geniusProgress: Float get() = (score.toFloat() / board.maxScore).coerceIn(0f, 1f)

    init {
        startFreshFree()
    }

    override fun setupPuzzle(index: Int, daily: Boolean, dateKey: String?) {
        this.index = index
        puzzle = puzzles.hives[index % puzzles.hives.size]
        board = HiveEngine.analyze(puzzle, repository)
        foundWords = emptyList()
        draft = ""
        shakeTrigger = 0
    }

    fun tapLetter(letter: Char) {
        if (resultSheetVisible) return
        val upper = letter.uppercaseChar()
        if (upper in puzzle.letters && draft.length < 6) {
            draft += upper
        }
    }

    override fun onKey(key: KeyPress) {
        if (resultSheetVisible) return
        when (key) {
            is KeyPress.Letter -> {
                val ch = key.value.uppercase(Locale.ROOT).firstOrNull() ?: return
                if (ch in 'A'..'Z' && draft.length < 6) draft += ch
            }
            KeyPress.Backspace -> if (draft.isNotEmpty()) draft = draft.dropLast(1)
            KeyPress.Enter -> submit()
        }
    }

    private fun reject(message: String) {
        emitToast(message, ToastTone.ERROR)
        shakeTrigger++
    }

    private fun submit() {
        if (resultSheetVisible) return
        val word = draft.uppercase(Locale.ROOT)
        when {
            word.isEmpty() -> reject("Type a word first")
            word.length < 4 -> reject("Words need at least 4 letters")
            word.any { it !in puzzle.letters } -> reject("Use only the six hive letters")
            puzzle.center !in word -> reject("Every word must use ${puzzle.center}")
            word !in board.acceptedWords -> reject("Not in the word list")
            word in foundSet -> {
                draft = ""
                emitToast("Already found: $word", ToastTone.INFO)
            }
            else -> {
                foundWords = foundWords + word
                draft = ""
                val points = HiveEngine.score(word)
                val pangram = word.length == 6 && word.toSet().size == 6
                emitToast("+$points · $word${if (pangram) " · pangram!" else ""}", ToastTone.SUCCESS)
                if (!completed && score >= board.goalScore) {
                    finish(
                        won = true,
                        score = score,
                        moves = foundWords.size,
                        summary = "$score points · ${foundWords.size} words · $rank",
                    )
                }
            }
        }
    }

    override fun useHint() {
        if (resultSheetVisible) return
        if (hintUsed) {
            emitToast("Hint already used for this puzzle", ToastTone.INFO)
            return
        }
        val hint = HiveEngine.hintWord(board, foundSet)
        if (hint == null) {
            emitToast("You found every word!", ToastTone.INFO)
            return
        }
        hintUsed = true
        foundWords = foundWords + hint
        draft = ""
        val points = HiveEngine.score(hint)
        emitToast("Hint: +$points · $hint", ToastTone.HINT)
        if (!completed && score >= board.goalScore) {
            finish(
                won = true,
                score = score,
                moves = foundWords.size,
                summary = "$score points · ${foundWords.size} words · $rank",
            )
        }
    }
}

// ------------------------------------------------------------------------- Scramble

class ScrambleController(
    repository: WordRepository,
    puzzles: PuzzleRepository,
    random: Random,
    todayDate: LocalDate,
    onResult: (MiniResult) -> Unit,
) : MiniController(MiniGame.SCRAMBLE, repository, puzzles, random, todayDate, onResult) {

    lateinit var puzzle: ScramblePuzzle
        private set
    lateinit var board: ScrambleBoard
        private set
    var foundWords by mutableStateOf<List<String>>(emptyList())
        private set
    var draft by mutableStateOf("")
        private set
    var shakeTrigger by mutableIntStateOf(0)
        private set
    private var index = -1

    override val currentPuzzleIndex: Int get() = index
    override val canKeepPlaying: Boolean get() = true
    override val usesKeyboard: Boolean get() = true

    val foundSet: Set<String> get() = foundWords.toSet()
    val score: Int get() = foundWords.sumOf { ScrambleEngine.score(it) }
    val scoreProgress: Float get() = (foundWords.size.toFloat() / board.goalCount).coerceIn(0f, 1f)

    init {
        startFreshFree()
    }

    override fun setupPuzzle(index: Int, daily: Boolean, dateKey: String?) {
        this.index = index
        puzzle = puzzles.scrambles[index % puzzles.scrambles.size]
        board = ScrambleEngine.analyze(puzzle, repository)
        foundWords = emptyList()
        draft = ""
        shakeTrigger = 0
    }

    fun tapLetter(letter: Char) {
        if (resultSheetVisible) return
        if (draft.length < puzzle.letters.length) draft += letter.uppercaseChar()
    }

    override fun onKey(key: KeyPress) {
        if (resultSheetVisible) return
        when (key) {
            is KeyPress.Letter -> {
                val ch = key.value.uppercase(Locale.ROOT).firstOrNull() ?: return
                if (ch in 'A'..'Z' && draft.length < puzzle.letters.length) draft += ch
            }
            KeyPress.Backspace -> if (draft.isNotEmpty()) draft = draft.dropLast(1)
            KeyPress.Enter -> submit()
        }
    }

    private fun reject(message: String) {
        emitToast(message, ToastTone.ERROR)
        shakeTrigger++
    }

    private fun submit() {
        if (resultSheetVisible) return
        val word = draft.uppercase(Locale.ROOT)
        when {
            word.isEmpty() -> reject("Type a word first")
            word.length < 4 -> reject("Words need at least 4 letters")
            word !in board.acceptedWords -> reject("Not in the word list")
            word in foundSet -> {
                draft = ""
                emitToast("Already found: $word", ToastTone.INFO)
            }
            else -> {
                foundWords = foundWords + word
                draft = ""
                emitToast("+${ScrambleEngine.score(word)} · $word", ToastTone.SUCCESS)
                if (!completed && foundWords.size >= board.goalCount) {
                    finish(
                        won = true,
                        score = score,
                        moves = foundWords.size,
                        summary = "${foundWords.size} words · $score points",
                    )
                }
            }
        }
    }

    override fun useHint() {
        if (resultSheetVisible) return
        if (hintUsed) {
            emitToast("Hint already used for this puzzle", ToastTone.INFO)
            return
        }
        val hint = ScrambleEngine.hintWord(board, foundSet)
        if (hint == null) {
            emitToast("You found every word!", ToastTone.INFO)
            return
        }
        hintUsed = true
        foundWords = foundWords + hint
        draft = ""
        emitToast("Hint: +${ScrambleEngine.score(hint)} · $hint", ToastTone.HINT)
        if (!completed && foundWords.size >= board.goalCount) {
            finish(
                won = true,
                score = score,
                moves = foundWords.size,
                summary = "${foundWords.size} words · $score points",
            )
        }
    }
}

// --------------------------------------------------------------------------- Ladder

class LadderController(
    repository: WordRepository,
    puzzles: PuzzleRepository,
    random: Random,
    todayDate: LocalDate,
    onResult: (MiniResult) -> Unit,
) : MiniController(MiniGame.LADDER, repository, puzzles, random, todayDate, onResult) {

    lateinit var puzzle: LadderPuzzle
        private set
    /** Rungs entered after the start word, including the target when solved. */
    var entered by mutableStateOf<List<String>>(emptyList())
        private set
    var draft by mutableStateOf("")
        private set
    var shakeTrigger by mutableIntStateOf(0)
        private set
    private var index = -1

    override val currentPuzzleIndex: Int get() = index
    override val usesKeyboard: Boolean get() = true
    val currentWord: String get() = entered.lastOrNull() ?: puzzle.start
    val stepsUsed: Int get() = entered.size
    val stepsLeft: Int get() = (puzzle.steps - entered.size).coerceAtLeast(0)

    init {
        startFreshFree()
    }

    override fun setupPuzzle(index: Int, daily: Boolean, dateKey: String?) {
        this.index = index
        puzzle = puzzles.ladders[index % puzzles.ladders.size]
        entered = emptyList()
        draft = ""
        shakeTrigger = 0
    }

    override fun onKey(key: KeyPress) {
        if (resultSheetVisible || completed) return
        when (key) {
            is KeyPress.Letter -> {
                val ch = key.value.uppercase(Locale.ROOT).firstOrNull() ?: return
                if (ch in 'A'..'Z' && draft.length < puzzle.length) draft += ch
            }
            KeyPress.Backspace -> if (draft.isNotEmpty()) draft = draft.dropLast(1)
            KeyPress.Enter -> submit()
        }
    }

    private fun reject(message: String) {
        emitToast(message, ToastTone.ERROR)
        shakeTrigger++
    }

    private fun submit() {
        if (completed || resultSheetVisible) return
        val word = draft.uppercase(Locale.ROOT)
        when {
            word.length != puzzle.length -> reject("Enter a ${puzzle.length}-letter word")
            word == currentWord -> reject("Change one letter")
            !LadderEngine.differsByOne(currentWord, word) -> reject("Change exactly one letter")
            !repository.isValid(word, puzzle.length) -> reject("Not in the word list")
            word != puzzle.target && entered.size + 1 >= puzzle.steps -> reject("Last rung must be ${puzzle.target}")
            else -> {
                entered = entered + word
                draft = ""
                if (word == puzzle.target) {
                    emitToast("Landed on ${puzzle.target}!", ToastTone.SUCCESS)
                    finish(
                        won = true,
                        score = LadderEngine.score(puzzle, entered.size, hintUsed),
                        moves = entered.size,
                        summary = "${entered.size} steps" + if (hintUsed) " · hint used" else "",
                    )
                } else {
                    emitToast("Nice step: $word", ToastTone.SUCCESS)
                }
            }
        }
    }

    override fun undo() {
        if (completed || resultSheetVisible || entered.isEmpty()) return
        entered = entered.dropLast(1)
        draft = ""
    }

    override fun useHint() {
        if (completed || resultSheetVisible) return
        if (hintUsed) {
            emitToast("Hint already used for this puzzle", ToastTone.INFO)
            return
        }
        val path = LadderEngine.shortestPath(currentWord, puzzle.target, puzzle.length, repository)
        val next = path?.getOrNull(1)
        val remaining = puzzle.steps - entered.size
        if (path == null || next == null) {
            emitToast("No ladder from here — undo a rung", ToastTone.ERROR)
            return
        }
        if (path.size - 1 > remaining) {
            emitToast("Too far from the top — undo a rung first", ToastTone.ERROR)
            return
        }
        hintUsed = true
        entered = entered + next
        draft = ""
        emitToast("Hint: $next", ToastTone.HINT)
        if (next == puzzle.target) {
            finish(
                won = true,
                score = LadderEngine.score(puzzle, entered.size, hintUsed),
                moves = entered.size,
                summary = "${entered.size} steps · hint used",
            )
        }
    }
}

// --------------------------------------------------------------------------- Groups

class GroupsController(
    repository: WordRepository,
    puzzles: PuzzleRepository,
    random: Random,
    todayDate: LocalDate,
    onResult: (MiniResult) -> Unit,
) : MiniController(MiniGame.GROUPS, repository, puzzles, random, todayDate, onResult) {

    lateinit var puzzle: GroupsPuzzle
        private set
    var solvedGroups by mutableStateOf<List<Int>>(emptyList())
        private set
    var mistakes by mutableIntStateOf(0)
        private set
    var selectedWords by mutableStateOf<List<String>>(emptyList())
        private set
    var boardOrder by mutableStateOf<List<String>>(emptyList())
        private set
    private var index = -1

    override val currentPuzzleIndex: Int get() = index
    val mistakesLeft: Int get() = (GroupsEngine.MAX_MISTAKES - mistakes).coerceAtLeast(0)
    val solvedWordSet: Set<String> get() = solvedGroups.flatMap { puzzle.categories[it].words.map(String::uppercase) }.toSet()
    val remainingWords: List<String> get() = boardOrder.filter { it !in solvedWordSet }
    val canSubmit: Boolean get() = selectedWords.size == 4 && !completed && !resultSheetVisible

    init {
        startFreshFree()
    }

    override fun setupPuzzle(index: Int, daily: Boolean, dateKey: String?) {
        this.index = index
        puzzle = puzzles.groups[index % puzzles.groups.size]
        solvedGroups = emptyList()
        mistakes = 0
        selectedWords = emptyList()
        boardOrder = puzzle.board
    }

    fun toggleWord(word: String) {
        if (completed || resultSheetVisible) return
        val w = word.uppercase(Locale.ROOT)
        if (w in solvedWordSet) return
        selectedWords = if (w in selectedWords) {
            selectedWords - w
        } else if (selectedWords.size < 4) {
            selectedWords + w
        } else {
            selectedWords
        }
    }

    fun clearSelection() {
        if (completed || resultSheetVisible) return
        selectedWords = emptyList()
    }

    fun shuffleBoard() {
        if (completed || resultSheetVisible) return
        boardOrder = remainingWords.shuffled(random) + solvedGroups.flatMap { puzzle.categories[it].words.map(String::uppercase) }
    }

    fun submitSelection() {
        if (!canSubmit) return
        val words = selectedWords
        val match = GroupsEngine.matchingCategory(puzzle, words)
        if (match != null) {
            solvedGroups = solvedGroups + match
            selectedWords = emptyList()
            val category = puzzle.categories[match]
            emitToast("Solved: ${category.name}", ToastTone.SUCCESS)
            if (solvedGroups.size == puzzle.categories.size) {
                val summary = when (mistakes) {
                    0 -> "Flawless · no mistakes"
                    1 -> "Solved with 1 mistake"
                    else -> "Solved with $mistakes mistakes"
                }
                finish(won = true, score = (4 - mistakes).coerceAtLeast(1) * 25, moves = mistakes, summary = summary)
            }
        } else {
            val oneAway = GroupsEngine.isOneAway(puzzle, words)
            mistakes++
            selectedWords = emptyList()
            if (mistakes >= GroupsEngine.MAX_MISTAKES) {
                emitToast("Out of tries", ToastTone.ERROR)
                finish(
                    won = false,
                    score = 0,
                    moves = mistakes,
                    summary = "Out of tries · ${solvedGroups.size}/4 groups",
                )
            } else {
                val left = GroupsEngine.MAX_MISTAKES - mistakes
                val tail = if (left == 1) "1 mistake left" else "$left mistakes left"
                emitToast(if (oneAway) "One away! $tail" else "Not quite — $tail", ToastTone.ERROR)
            }
        }
    }

    override fun useHint() {
        if (completed || resultSheetVisible) return
        if (hintUsed) {
            emitToast("Hint already used for this puzzle", ToastTone.INFO)
            return
        }
        val next = puzzle.categories.indices.filter { it !in solvedGroups }.minByOrNull { puzzle.categories[it].difficulty } ?: return
        hintUsed = true
        solvedGroups = solvedGroups + next
        selectedWords = emptyList()
        emitToast("Hint: ${puzzle.categories[next].name}", ToastTone.HINT)
        if (solvedGroups.size == puzzle.categories.size) {
            finish(
                won = true,
                score = (4 - mistakes).coerceAtLeast(1) * 25,
                moves = mistakes,
                summary = "Solved with a hint" + if (mistakes > 0) " · $mistakes ${if (mistakes == 1) "mistake" else "mistakes"}" else "",
            )
        }
    }
}

// ----------------------------------------------------------------------------- Swap

class SwapController(
    repository: WordRepository,
    puzzles: PuzzleRepository,
    random: Random,
    todayDate: LocalDate,
    onResult: (MiniResult) -> Unit,
) : MiniController(MiniGame.SWAP, repository, puzzles, random, todayDate, onResult) {

    lateinit var puzzle: SwapPuzzle
        private set
    var tiles by mutableStateOf<List<Char>>(emptyList())
        private set
    var swapsUsed by mutableIntStateOf(0)
        private set
    var selectedIndex by mutableStateOf<Int?>(null)
        private set
    private var index = -1

    override val currentPuzzleIndex: Int get() = index
    val swapsLeft: Int get() = (puzzle.maxSwaps - swapsUsed).coerceAtLeast(0)
    val validLines: List<Boolean> get() = SwapEngine.validLines(tiles, repository)
    val matchesSolution: List<Boolean> get() = SwapEngine.solutionMatches(tiles, puzzle)
    val validCount: Int get() = validLines.count { it }

    init {
        startFreshFree()
    }

    override fun setupPuzzle(index: Int, daily: Boolean, dateKey: String?) {
        this.index = index
        puzzle = puzzles.swaps[index % puzzles.swaps.size]
        tiles = puzzle.initialTiles
        swapsUsed = 0
        selectedIndex = null
    }

    fun onTileClick(tileIndex: Int) {
        if (completed || resultSheetVisible) return
        val first = selectedIndex
        when {
            first == null -> selectedIndex = tileIndex
            first == tileIndex -> selectedIndex = null
            else -> {
                selectedIndex = null
                val nextTiles = SwapEngine.swap(tiles, first, tileIndex)
                if (nextTiles == tiles) return
                tiles = nextTiles
                swapsUsed++
                afterBoardChange()
            }
        }
    }

    private fun afterBoardChange() {
        if (SwapEngine.isSolved(tiles, repository)) {
            val stars = SwapEngine.stars(swapsUsed, puzzle.par)
            finish(
                won = true,
                score = stars * 20 + swapsLeft * 2,
                moves = swapsUsed,
                summary = "Solved in $swapsUsed swaps · $stars ${if (stars == 1) "star" else "stars"}",
            )
        } else if (swapsLeft <= 0) {
            finish(
                won = false,
                score = 0,
                moves = swapsUsed,
                summary = "Out of swaps · ${validCount}/8 lines",
            )
        }
    }

    override fun useHint() {
        if (completed || resultSheetVisible) return
        if (hintUsed) {
            emitToast("Hint already used for this puzzle", ToastTone.INFO)
            return
        }
        val pair = SwapEngine.hintSwap(tiles, puzzle) ?: return
        hintUsed = true
        selectedIndex = null
        tiles = SwapEngine.swap(tiles, pair.first, pair.second)
        swapsUsed++
        emitToast("Hint placed a tile for you", ToastTone.HINT)
        afterBoardChange()
    }

    override fun resetPuzzle() {
        if (completed || resultSheetVisible) return
        tiles = puzzle.initialTiles
        swapsUsed = 0
        selectedIndex = null
        emitToast("Board reset", ToastTone.INFO)
    }
}
