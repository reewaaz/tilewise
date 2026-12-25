package com.reewaaz.tilewise

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.WordRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WordRepositoryTest {

    private lateinit var repo: WordRepository
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        repo = WordRepository(context)
    }

    @Test
    fun bundledMetadataMatchesTheVersionedDictionary() {
        val stats = repo.statistics()
        assertEquals(28_637, stats.totalValid)
        assertEquals(3_681, stats.totalAnswers)
        assertEquals(19_684, stats.definitions)
        assertEquals(mapOf(4 to 3_998, 5 to 8_892, 6 to 15_747), stats.validByLength)
        assertEquals(mapOf(4 to 996, 5 to 1_249, 6 to 1_436), stats.answersByLength)
        assertEquals(28_637, repo.allEntries().size)
    }

    @Test
    fun everyLengthHasThousandsOfWordsAndAThousandPlusAnswers() {
        for (mode in GameMode.entries) {
            val valid = repo.validWords(mode.length)
            val answers = repo.answers(mode.length)
            assertEquals(repo.validCount(mode.length), valid.size)
            assertEquals(repo.answerCount(mode.length), answers.size)
            assertTrue("Expected 1000+ answers for ${mode.label}", answers.size >= 990)
            assertTrue("Expected 3000+ valid guesses for ${mode.label}", valid.size >= 3_900)
            assertEquals("Answers in ${mode.label} must be unique", answers.size, answers.toSet().size)
            assertEquals("Answers must be sorted", answers.sorted(), answers)
            assertEquals("Valid words must be sorted", valid.sorted(), valid.toList())
            assertTrue(valid.all { word -> word.length == mode.length && word.all { it in 'A'..'Z' } })
            assertTrue(answers.all { word -> word.length == mode.length && word in valid })
        }
    }

    @Test
    fun everyAnswerHasAWordNetDefinition() {
        var checked = 0
        for (mode in GameMode.entries) {
            repo.answers(mode.length).forEach { word ->
                val definition = repo.definition(word)
                assertNotNull("Missing definition for $word", definition)
                assertTrue(definition!!.definition.isNotBlank())
                assertTrue(
                    "Unexpected part of speech for $word: ${definition.partOfSpeech}",
                    definition.partOfSpeech in setOf("noun", "verb", "adjective", "adverb"),
                )
                checked++
            }
        }
        assertEquals(3_681, checked)
    }

    @Test
    fun definitionLookupIsCaseInsensitive() {
        val definition = repo.definition("apple")
        assertNotNull(definition)
        assertEquals("noun", definition!!.partOfSpeech)
        assertTrue(definition.definition.contains("fruit"))
        assertEquals(definition, repo.definition("APPLE"))
        assertNull(repo.definition("zzzz"))
    }

    @Test
    fun guessesAreValidatedByLength() {
        assertTrue(repo.isValid("crane", 5))
        assertTrue(repo.isValid("CRANE", 5))
        assertFalse(repo.isValid("crane", 4))
        assertFalse(repo.isValid("zzzzz", 5))
        assertFalse(repo.isValid("abc", 3))
        assertFalse(repo.isValid("", 4))
        assertTrue(repo.isAnswer("crane", 5))
        assertFalse(repo.isAnswer("crane", 4))
        assertTrue(repo.isValid("wisp", 4))
        assertFalse(repo.isAnswer("wisp", 4))
        assertEquals("CRANE", repo.answer("crane"))
        assertNull(repo.answer("wisp"))
    }

    @Test
    fun blockedAndExplicitWordsAreNeitherAcceptedNorAnswers() {
        val blocked = listOf("fuck", "shit", "bitch", "faggot", "nigger", "cunt", "rape", "raped", "piss", "whore", "retard", "jews")
        blocked.forEach { word ->
            val mode = GameMode.forLength(word.length)
            if (mode != null) {
                assertFalse("$word must not be accepted", repo.isValid(word, mode.length))
                assertFalse("$word must not be an answer", repo.isAnswer(word, mode.length))
            }
        }
        assertFalse(repo.isAnswer("john", 4))
        assertFalse(repo.isAnswer("maya", 4))
        assertFalse(repo.isAnswer("texas", 5))
        assertFalse(repo.isAnswer("french", 6))
        assertFalse(repo.isAnswer("jordan", 6))
    }

    @Test
    fun allEntriesIndexesAnswersWithDefinitions() {
        val entries = repo.allEntries()
        assertEquals(28_637, entries.size)
        assertEquals(entries.map { it.word }.sorted(), entries.map { it.word })
        assertEquals(entries.size, entries.map { it.word }.toSet().size)
        assertEquals(3_681, entries.count { it.isAnswer })
        assertTrue(entries.all { it.length in 4..6 && it.word.length == it.length })
        assertEquals(19_684, entries.count { it.definition != null })
        assertEquals(emptySet<String>(), repo.validWords(3))
        assertEquals(emptyList<String>(), repo.answers(7))
        assertNull(repo.definition("notaword"))
        val apple = entries.first { it.word == "APPLE" }
        assertTrue(apple.isAnswer)
        assertEquals(5, apple.length)
        assertNotNull(apple.definition)
        val wisp = entries.first { it.word == "WISP" }
        assertFalse(wisp.isAnswer)
        assertEquals(4, wisp.length)
        assertNotNull(wisp.definition)
        val byLength = entries.groupingBy { it.length }.eachCount()
        assertEquals(mapOf(4 to 3_998, 5 to 8_892, 6 to 15_747), byLength)
    }

    @Test
    fun answersAndValidWordsAreCachedAndStable() {
        val first = repo.answers(4)
        val second = repo.answers(4)
        assertTrue(first === second)
        val valid = repo.validWords(4)
        assertTrue(valid === repo.validWords(4))
    }
}
