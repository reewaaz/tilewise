package com.reewaaz.tilewise.core

import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Deterministic, timezone-friendly daily puzzle selection (same word for everyone, offline). */
object DailyPuzzle {
    fun dateKey(date: LocalDate = LocalDate.now()): String = date.toString()

    fun indexFor(date: LocalDate, mode: GameMode, answerCount: Int): Int {
        if (answerCount <= 0) return 0
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("tilewise:${mode.slug}:${dateKey(date)}".toByteArray(Charsets.UTF_8))
        var value = 0L
        for (i in 0 until 4) {
            value = (value shl 8) or (digest[i].toLong() and 0xFF)
        }
        return (value % answerCount).toInt()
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
