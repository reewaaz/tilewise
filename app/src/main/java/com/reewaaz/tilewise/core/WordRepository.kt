package com.reewaaz.tilewise.core

import android.content.Context
import org.json.JSONObject
import java.util.Locale

data class WordDefinition(val partOfSpeech: String, val definition: String)

data class WordEntry(
    val word: String,
    val length: Int,
    val isAnswer: Boolean,
    val definition: WordDefinition?,
)

data class DictionaryStats(
    val validByLength: Map<Int, Int>,
    val answersByLength: Map<Int, Int>,
    val definitions: Int,
) {
    val totalValid: Int get() = validByLength.values.sum()
    val totalAnswers: Int get() = answersByLength.values.sum()
}

/**
 * Offline access to Tilewise's bundled dictionary.
 *
 * Assets live in assets/dictionary:
 *   valid_4/5/6.txt      accepted guesses
 *   answers_4/5/6.txt    hand-vetted hidden answers (always a subset of valid)
 *   definitions.tsv      WordNet part of speech + definition
 *   meta.json            counts written by tools/build_dictionary.py
 */
class WordRepository(private val context: Context) {

    private val validCache = mutableMapOf<Int, Set<String>>()
    private val answerCache = mutableMapOf<Int, List<String>>()
    private val answerSetCache = mutableMapOf<Int, Set<String>>()

    private val definitions: Map<String, WordDefinition> by lazy {
        val result = HashMap<String, WordDefinition>(20_000)
        context.assets.open("dictionary/definitions.tsv").bufferedReader().useLines { lines ->
            lines.forEach { line ->
                val first = line.indexOf('\t')
                if (first <= 0) return@forEach
                val second = line.indexOf('\t', first + 1)
                if (second <= first + 1) return@forEach
                val word = line.substring(0, first).uppercase(Locale.ROOT)
                result[word] = WordDefinition(
                    partOfSpeech = line.substring(first + 1, second),
                    definition = line.substring(second + 1),
                )
            }
        }
        result
    }

    private val dictionaryStats: DictionaryStats by lazy { loadStats() }

    @Synchronized
    fun validWords(length: Int): Set<String> {
        if (length !in 4..6) return emptySet()
        return validCache.getOrPut(length) { readWordList("valid_$length.txt").toSet() }
    }

    @Synchronized
    fun answers(length: Int): List<String> {
        if (length !in 4..6) return emptyList()
        return answerCache.getOrPut(length) { readWordList("answers_$length.txt") }
    }

    @Synchronized
    fun answerSet(length: Int): Set<String> {
        if (length !in 4..6) return emptySet()
        return answerSetCache.getOrPut(length) { answers(length).toSet() }
    }

    fun isValid(word: String, length: Int): Boolean =
        word.trim().uppercase(Locale.ROOT) in validWords(length)

    fun isAnswer(word: String, length: Int): Boolean =
        word.trim().uppercase(Locale.ROOT) in answerSet(length)

    fun definition(word: String): WordDefinition? = definitions[word.uppercase(Locale.ROOT)]

    fun answerCount(mode: GameMode): Int = answers(mode.length).size

    fun validCount(length: Int): Int = dictionaryStats.validByLength[length] ?: validWords(length).size

    fun answerCount(length: Int): Int = dictionaryStats.answersByLength[length] ?: answers(length).size

    fun statistics(): DictionaryStats = dictionaryStats

    fun answer(word: String): String? =
        GameMode.forLength(word.length)?.takeIf { isAnswer(word, it.length) }?.let { word.uppercase(Locale.ROOT) }

    /** Every accepted word (answers first in each length) for the library tab. Sorted A–Z. */
    fun allEntries(): List<WordEntry> {
        val answerMarks = HashMap<String, Int>(4_000)
        GameMode.entries.forEach { mode ->
            answers(mode.length).forEach { answerMarks[it] = mode.length }
        }
        val entries = ArrayList<WordEntry>(dictionaryStats.totalValid)
        GameMode.entries.forEach { mode ->
            validWords(mode.length).forEach { word ->
                entries += WordEntry(
                    word = word,
                    length = mode.length,
                    isAnswer = answerMarks[word] == mode.length,
                    definition = definition(word),
                )
            }
        }
        entries.sortBy { it.word }
        return entries
    }

    private fun readWordList(file: String): List<String> =
        context.assets.open("dictionary/$file").bufferedReader().useLines { lines ->
            lines.map { it.trim().uppercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toList()
        }

    private fun loadStats(): DictionaryStats {
        val fallback = DictionaryStats(
            validByLength = GameMode.entries.associate { it.length to validWords(it.length).size },
            answersByLength = GameMode.entries.associate { it.length to answers(it.length).size },
            definitions = definitions.size,
        )
        return runCatching {
            val raw = context.assets.open("dictionary/meta.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val lengths = root.getJSONObject("lengths")
            val valid = GameMode.entries.associate { mode ->
                val obj = lengths.getJSONObject(mode.length.toString())
                mode.length to obj.getInt("valid")
            }
            val ans = GameMode.entries.associate { mode ->
                val obj = lengths.getJSONObject(mode.length.toString())
                mode.length to obj.getInt("answers")
            }
            DictionaryStats(valid, ans, root.optInt("totalDefinitions", definitions.size))
        }.getOrDefault(fallback)
    }
}
