package com.reewaaz.tilewise.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale

/** Loads the bundled offline packs for Hive, Scramble, Ladder, Groups and Swap. */
class PuzzleRepository(private val context: Context) {

    val hives: List<HivePuzzle> by lazy {
        readArray("hive.json").map { obj ->
            val outerArray = obj.getJSONArray("outer")
            HivePuzzle(
                center = obj.getString("center").uppercase(Locale.ROOT).first(),
                outer = (0 until outerArray.length()).map { outerArray.getString(it).uppercase(Locale.ROOT).first() },
            )
        }
    }

    val scrambles: List<ScramblePuzzle> by lazy {
        readArray("scramble.json").map { obj ->
            ScramblePuzzle(
                letters = obj.getString("letters").uppercase(Locale.ROOT),
                base = if (obj.has("base")) obj.getString("base").uppercase(Locale.ROOT) else null,
            )
        }
    }

    val ladders: List<LadderPuzzle> by lazy {
        readArray("ladders.json").map { obj ->
            LadderPuzzle(
                start = obj.getString("start").uppercase(Locale.ROOT),
                target = obj.getString("target").uppercase(Locale.ROOT),
                steps = obj.getInt("steps"),
            )
        }
    }

    val groups: List<GroupsPuzzle> by lazy {
        readArray("groups.json").map { obj ->
            val boardArray = obj.getJSONArray("board")
            val board = (0 until boardArray.length()).map { boardArray.getString(it).uppercase(Locale.ROOT) }
            val categoryArray = obj.getJSONArray("categories")
            val categories = (0 until categoryArray.length()).map { index ->
                val cat = categoryArray.getJSONObject(index)
                val wordsArray = cat.getJSONArray("words")
                GroupCategory(
                    name = cat.getString("name"),
                    words = (0 until wordsArray.length()).map { wordsArray.getString(it).uppercase(Locale.ROOT) },
                    difficulty = cat.optInt("difficulty", index),
                )
            }
            GroupsPuzzle(id = obj.getString("id"), board = board, categories = categories)
        }
    }

    val swaps: List<SwapPuzzle> by lazy {
        readArray("swaps.json").map { obj ->
            val solutionArray = obj.getJSONArray("solution")
            SwapPuzzle(
                solution = (0 until solutionArray.length()).map { solutionArray.getString(it).uppercase(Locale.ROOT) },
                initial = obj.getString("initial").uppercase(Locale.ROOT),
                par = obj.optInt("par", 6),
                maxSwaps = obj.optInt("maxSwaps", 10),
            )
        }
    }

    fun count(game: MiniGame): Int = when (game) {
        MiniGame.HIVE -> hives.size
        MiniGame.SCRAMBLE -> scrambles.size
        MiniGame.LADDER -> ladders.size
        MiniGame.GROUPS -> groups.size
        MiniGame.SWAP -> swaps.size
    }

    fun dailyIndex(date: LocalDate, game: MiniGame): Int = DailyPuzzle.indexFor(date, game.id, count(game))

    private fun readArray(file: String): List<JSONObject> {
        val raw = context.assets.open("puzzles/$file").bufferedReader().use { it.readText() }
        val array = JSONArray(raw)
        return (0 until array.length()).map { array.getJSONObject(it) }
    }
}
