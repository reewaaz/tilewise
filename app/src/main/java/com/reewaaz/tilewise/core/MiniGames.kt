package com.reewaaz.tilewise.core

import kotlin.math.ceil

/** The five extra puzzles that sit alongside Word Guess. */
enum class MiniGame(val id: String, val title: String, val tagline: String, val accentMode: GameMode) {
    HIVE("hive", "Hive", "Spell words from six letters", GameMode.MEDIUM),
    SCRAMBLE("scramble", "Scramble", "Untangle letters into words", GameMode.EASY),
    LADDER("ladder", "Ladder", "Step one letter at a time", GameMode.HARD),
    GROUPS("groups", "Groups", "Find four hidden connections", GameMode.EASY),
    SWAP("swap", "Swap", "Rearrange tiles into crossing words", GameMode.EASY);

    companion object {
        fun fromId(id: String?): MiniGame? = entries.firstOrNull { it.id == id }
    }
}

/** One finished daily or free play session for a mini game. */
data class MiniResult(
    val dateKey: String? = null,
    val game: MiniGame,
    val won: Boolean,
    val score: Int,
    val moves: Int,
    val summary: String,
    val hintUsed: Boolean = false,
)

data class MiniStats(
    val played: Int = 0,
    val wins: Int = 0,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val bestScore: Int = 0,
) {
    val winRatePercent: Int get() = if (played == 0) 0 else kotlin.math.round(wins * 100f / played).toInt()

    fun record(won: Boolean, score: Int): MiniStats {
        val streak = if (won) currentStreak + 1 else 0
        return copy(
            played = played + 1,
            wins = wins + if (won) 1 else 0,
            currentStreak = streak,
            maxStreak = maxOf(maxStreak, streak),
            bestScore = maxOf(bestScore, score),
        )
    }

    fun sanitized(): MiniStats = copy(
        played = played.coerceAtLeast(0),
        wins = wins.coerceIn(0, played.coerceAtLeast(0)),
        currentStreak = currentStreak.coerceAtLeast(0),
        maxStreak = maxOf(maxStreak, currentStreak, 0),
        bestScore = bestScore.coerceAtLeast(0),
    )
}

typealias MiniStatsMap = Map<MiniGame, MiniStats>
typealias MiniDailyResults = Map<String, Map<MiniGame, MiniResult>>

// ----------------------------------------------------------------------------- Hive

data class HivePuzzle(val center: Char, val outer: List<Char>) {
    val letters: Set<Char> get() = outer.toSet() + center
}

data class HiveBoard(
    val puzzle: HivePuzzle,
    val acceptedWords: Set<String>,
    val curatedWords: List<String>,
    val maxScore: Int,
    val goalScore: Int,
)

object HiveEngine {
    const val GOAL_FRACTION = 0.60
    private val rankThresholds = listOf(
        0.0 to "Beginner",
        0.15 to "Good Start",
        0.30 to "Moving Up",
        0.45 to "Good",
        0.60 to "Solid",
        0.72 to "Nice",
        0.82 to "Great",
        0.92 to "Amazing",
        1.00 to "Genius",
    )

    fun score(word: String): Int {
        val w = word.uppercase()
        var points = w.length - 3
        if (w.length >= 6 && w.toSet().size >= 6) points += 6
        return points.coerceAtLeast(0)
    }

    fun analyze(puzzle: HivePuzzle, repository: WordRepository): HiveBoard {
        val center = puzzle.center.uppercaseChar()
        val letters = puzzle.letters.map { it.uppercaseChar() }.toSet()

        fun playable(words: List<String>): List<String> = words.filter { word ->
            word.length in 4..6 && center in word && word.all { it in letters }
        }

        val accepted = GameMode.entries.asSequence()
            .flatMap { repository.validWords(it.length).asSequence() }
            .filter { word -> word.length in 4..6 && center in word && word.all { it in letters } }
            .toSet()
        val curated = playable(
            GameMode.entries.flatMap { repository.answers(it.length) },
        ).sortedWith(compareByDescending<String> { score(it) }.thenBy { it })
        val maxScore = curated.sumOf { score(it) }.coerceAtLeast(1)
        val goalScore = ceil(maxScore * GOAL_FRACTION).toInt().coerceIn(1, maxScore)
        return HiveBoard(
            puzzle = HivePuzzle(center, puzzle.outer.map { it.uppercaseChar() }),
            acceptedWords = accepted,
            curatedWords = curated,
            maxScore = maxScore,
            goalScore = goalScore,
        )
    }

    fun rankName(score: Int, maxScore: Int): String {
        val fraction = if (maxScore <= 0) 1.0 else score.toDouble() / maxScore
        var rank = rankThresholds.first().second
        for ((threshold, name) in rankThresholds) {
            if (fraction + 1e-9 >= threshold) rank = name
        }
        return rank
    }

    /** Curated high-value words the player has not found yet, best first. */
    fun hintWord(board: HiveBoard, found: Set<String>): String? =
        board.curatedWords.firstOrNull { it !in found }
}

// ------------------------------------------------------------------------- Scramble

data class ScramblePuzzle(val letters: String, val base: String? = null)

data class ScrambleBoard(
    val puzzle: ScramblePuzzle,
    val acceptedWords: Set<String>,
    val curatedWords: List<String>,
    val goalCount: Int,
)

object ScrambleEngine {
    const val GOAL_FRACTION = 0.60

    fun score(word: String): Int = when (word.length) {
        4 -> 1
        5 -> 2
        else -> 3
    }

    private fun fits(word: String, counts: IntArray): Boolean {
        val need = IntArray(26)
        for (ch in word) {
            val i = ch - 'A'
            if (i !in 0..25) return false
            need[i]++
        }
        return need.indices.all { need[it] <= counts[it] }
    }

    fun analyze(puzzle: ScramblePuzzle, repository: WordRepository): ScrambleBoard {
        val letters = puzzle.letters.uppercase()
        val counts = IntArray(26)
        for (ch in letters) {
            val i = ch - 'A'
            if (i in 0..25) counts[i]++
        }
        val maxLen = letters.length
        val accepted = (4..maxLen).asSequence()
            .flatMap { length -> repository.validWords(length).asSequence() }
            .filter { fits(it, counts) }
            .toSet()
        val curated = (4..maxLen).flatMap { length -> repository.answers(length) }
            .filter { fits(it, counts) }
            .sortedWith(compareByDescending<String> { it.length }.thenBy { it })
            .distinct()
        val goal = minOf(curated.size, maxOf(5, ceil(curated.size * GOAL_FRACTION).toInt()))
        return ScrambleBoard(
            puzzle = ScramblePuzzle(letters, puzzle.base?.uppercase()),
            acceptedWords = accepted,
            curatedWords = curated,
            goalCount = goal.coerceAtLeast(1),
        )
    }

    fun hintWord(board: ScrambleBoard, found: Set<String>): String? =
        board.curatedWords.firstOrNull { it !in found }
}

// --------------------------------------------------------------------------- Ladder

data class LadderPuzzle(val start: String, val target: String, val steps: Int) {
    val length: Int get() = start.length
}

object LadderEngine {
    fun differsByOne(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diffs = 0
        for (i in a.indices) {
            if (a[i] != b[i]) {
                diffs++
                if (diffs > 1) return false
            }
        }
        return diffs == 1
    }

    /** Shortest ladder from [from] to [target] using accepted words of [length]. */
    fun shortestPath(from: String, target: String, length: Int, repository: WordRepository): List<String>? {
        val start = from.uppercase()
        val goal = target.uppercase()
        if (start == goal) return listOf(goal)
        val words = repository.validWords(length)
        if (start !in words || goal !in words) return null

        val patterns = HashMap<String, MutableList<String>>()
        for (word in words) {
            for (i in 0 until length) {
                val pattern = word.substring(0, i) + '*' + word.substring(i + 1)
                patterns.getOrPut(pattern) { ArrayList() }.add(word)
            }
        }
        val previous = HashMap<String, String?>()
        previous[start] = null
        val queue = ArrayDeque<String>()
        queue.add(start)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current == goal) break
            for (i in 0 until length) {
                val pattern = current.substring(0, i) + '*' + current.substring(i + 1)
                patterns[pattern]?.forEach { next ->
                    if (next !in previous) {
                        previous[next] = current
                        queue.add(next)
                    }
                }
            }
        }
        if (goal !in previous) return null
        val path = ArrayList<String>()
        var cursor: String? = goal
        while (cursor != null) {
            path.add(cursor)
            cursor = previous[cursor]
        }
        path.reverse()
        return path
    }

    fun score(puzzle: LadderPuzzle, moves: Int, hintUsed: Boolean): Int =
        (100 - (moves - puzzle.steps).coerceAtLeast(0) * 12 - if (hintUsed) 20 else 0).coerceAtLeast(20)
}

// --------------------------------------------------------------------------- Groups

data class GroupCategory(val name: String, val words: List<String>, val difficulty: Int)

data class GroupsPuzzle(val id: String, val board: List<String>, val categories: List<GroupCategory>) {
    val categoryOf: Map<String, Int> by lazy {
        buildMap {
            categories.forEachIndexed { index, category ->
                category.words.forEach { put(it.uppercase(), index) }
            }
        }
    }
}

object GroupsEngine {
    const val MAX_MISTAKES = 4

    /** Returns the category index if all four words belong to the same group, otherwise null. */
    fun matchingCategory(puzzle: GroupsPuzzle, words: List<String>): Int? {
        if (words.size != 4) return null
        val indices = words.map { puzzle.categoryOf[it.uppercase()] ?: return null }.toSet()
        return indices.singleOrNull()
    }

    /** "One away" feedback when three of the four words share a category. */
    fun isOneAway(puzzle: GroupsPuzzle, words: List<String>): Boolean {
        val indices = words.mapNotNull { puzzle.categoryOf[it.uppercase()] }
        return indices.groupingBy { it }.eachCount().values.any { it == 3 }
    }
}

// ----------------------------------------------------------------------------- Swap

data class SwapPuzzle(
    val solution: List<String>,
    val initial: String,
    val par: Int,
    val maxSwaps: Int,
) {
    val solutionTiles: List<Char> get() = solution.joinToString("").uppercase().toList()
    val initialTiles: List<Char> get() = initial.uppercase().toList()
    val length: Int get() = 4
}

object SwapEngine {
    fun rowWord(tiles: List<Char>, row: Int): String = (0 until 4).joinToString("") { tiles[row * 4 + it].toString() }
    fun columnWord(tiles: List<Char>, col: Int): String = (0 until 4).joinToString("") { tiles[it * 4 + col].toString() }

    /** Four row flags followed by four column flags: true when that line is an accepted word. */
    fun validLines(tiles: List<Char>, repository: WordRepository): List<Boolean> {
        if (tiles.size != 16) return List(8) { false }
        val rows = (0 until 4).map { repository.isValid(rowWord(tiles, it), 4) }
        val cols = (0 until 4).map { repository.isValid(columnWord(tiles, it), 4) }
        return rows + cols
    }

    fun isSolved(tiles: List<Char>, repository: WordRepository): Boolean =
        validLines(tiles, repository).all { it }

    fun solutionMatches(tiles: List<Char>, puzzle: SwapPuzzle): List<Boolean> {
        val solution = puzzle.solutionTiles
        return tiles.mapIndexed { index, ch -> solution.getOrNull(index) == ch }
    }

    fun swap(tiles: List<Char>, first: Int, second: Int): List<Char> {
        if (first !in tiles.indices || second !in tiles.indices || first == second) return tiles
        return tiles.toMutableList().also {
            val tmp = it[first]
            it[first] = it[second]
            it[second] = tmp
        }
    }

    /** A swap that puts at least one more tile into its final cell. */
    fun hintSwap(tiles: List<Char>, puzzle: SwapPuzzle): Pair<Int, Int>? {
        val solution = puzzle.solutionTiles
        val wrong = tiles.indices.firstOrNull { tiles[it] != solution[it] } ?: return null
        // Prefer a swap that fixes both cells, then one that fixes this cell without breaking a home tile.
        val mutual = tiles.indices.firstOrNull { it != wrong && tiles[it] == solution[wrong] && tiles[wrong] == solution[it] }
        val safe = tiles.indices.firstOrNull { it != wrong && tiles[it] == solution[wrong] && tiles[it] != solution[it] }
        val partner = mutual ?: safe ?: tiles.indices.firstOrNull { it != wrong && tiles[it] == solution[wrong] } ?: return null
        return wrong to partner
    }

    fun stars(usedSwaps: Int, par: Int): Int = when {
        usedSwaps <= par -> 3
        usedSwaps <= par + 2 -> 2
        else -> 1
    }
}
