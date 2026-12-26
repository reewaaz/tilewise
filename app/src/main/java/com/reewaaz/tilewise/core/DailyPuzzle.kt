package com.reewaaz.tilewise.core

import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Deterministic, timezone-friendly daily puzzle selection (same word for everyone, offline). */
object DailyPuzzle {
    fun dateKey(date: LocalDate = LocalDate.now()): String = date.toString()

    fun indexFor(date: LocalDate, mode: GameMode, answerCount: Int): Int =
        indexFor(date, mode.slug, answerCount)

    /** Generic deterministic index: the same date + [key] + size always picks the same item. */
    fun indexFor(date: LocalDate, key: String, count: Int): Int {
        if (count <= 0) return 0
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("tilewise:$key:${dateKey(date)}".toByteArray(Charsets.UTF_8))
        var value = 0L
        for (i in 0 until 4) {
            value = (value shl 8) or (digest[i].toLong() and 0xFF)
        }
        return (value % count).toInt()
    }

    fun answerFor(date: LocalDate, mode: GameMode, answers: List<String>): String {
        require(answers.isNotEmpty()) { "Answer list is empty for ${mode.label}" }
        return answers[indexFor(date, mode, answers.size)]
    }

    fun prettyDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH))

    fun shortDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)).uppercase(Locale.ENGLISH)

    fun parseDateKeyOrNull(key: String?): LocalDate? =
        key?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
}

/** A shareable, deterministic word-and-definition pick for the Daily hub. */
data class WordOfTheDay(val word: String, val mode: GameMode, val definition: WordDefinition?)

/**
 * Every word here is a six-letter curated answer whose WordNet sense is unmistakable and
 * evocative, so the Word of the Day always reads like a dictionary highlight.
 */
val WORD_OF_THE_DAY_POOL: List<String> = listOf(
    "MEADOW", "HARBOR", "SUMMIT", "VELVET", "CANYON", "ORCHID", "MARBLE", "BREEZE",
    "SILVER", "COPPER", "FALCON", "WILLOW", "QUARTZ", "WANDER", "GARDEN", "BRIDGE",
    "CASTLE", "PLANET", "ISLAND", "FLOWER", "WINTER", "SUMMER", "AUTUMN", "VIOLET",
    "PEPPER", "GINGER", "MUFFIN", "WAFFLE", "COOKIE", "PUZZLE", "RIDDLE", "COSMOS",
    "AURORA", "TUNNEL", "VOYAGE", "ANCHOR", "BEACON", "CANDLE", "MOSAIC", "CANVAS",
    "VIOLIN", "GUITAR", "MELODY", "RHYTHM", "POETRY", "LEGEND", "PEBBLE", "WONDER",
)

fun wordOfTheDay(date: LocalDate, repository: WordRepository): WordOfTheDay {
    val mode = GameMode.HARD
    val pool = WORD_OF_THE_DAY_POOL.filter { repository.isAnswer(it, mode.length) }
        .ifEmpty { repository.answers(mode.length) }
    val index = DailyPuzzle.indexFor(date, "word-of-the-day-v2", pool.size)
    val word = pool[index]
    return WordOfTheDay(word = word, mode = mode, definition = repository.definition(word))
}
