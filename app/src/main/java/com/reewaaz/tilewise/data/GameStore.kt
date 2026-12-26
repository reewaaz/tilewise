package com.reewaaz.tilewise.data

import android.content.Context
import com.reewaaz.tilewise.core.ActiveGame
import com.reewaaz.tilewise.core.DailyResult
import com.reewaaz.tilewise.core.DailyResults
import com.reewaaz.tilewise.core.GameEngine
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.GameStats
import com.reewaaz.tilewise.core.MiniDailyResults
import com.reewaaz.tilewise.core.MiniGame
import com.reewaaz.tilewise.core.MiniResult
import com.reewaaz.tilewise.core.MiniStats
import com.reewaaz.tilewise.core.MiniStatsMap
import com.reewaaz.tilewise.core.PuzzleKind
import com.reewaaz.tilewise.core.StatsBlock
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class ThemeMode(val storage: String) {
    SYSTEM("system"), LIGHT("light"), DARK("dark");

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storage == value } ?: SYSTEM
    }
}

/**
 * Small, offline SharedPreferences store. Everything is local to the device:
 * settings, stats, daily results, badges, active boards and recently used answers.
 */
class GameStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ---------------------------------------------------------------- settings

    var themeMode: ThemeMode
        get() = ThemeMode.fromStorage(prefs.getString(KEY_THEME, null))
        set(value) = prefs.edit().putString(KEY_THEME, value.storage).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS, value).apply()

    var colorBlindAssist: Boolean
        get() = prefs.getBoolean(KEY_ASSIST, false)
        set(value) = prefs.edit().putBoolean(KEY_ASSIST, value).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND, value).apply()

    /** On-screen keyboard height multiplier. 1.0 is the design default. */
    var keyboardScale: Float
        get() = prefs.getFloat(KEY_KEYBOARD_SCALE, 1.0f).coerceIn(MIN_KEYBOARD_SCALE, MAX_KEYBOARD_SCALE)
        set(value) = prefs.edit()
            .putFloat(KEY_KEYBOARD_SCALE, value.coerceIn(MIN_KEYBOARD_SCALE, MAX_KEYBOARD_SCALE))
            .apply()

    var hasSeenHowTo: Boolean
        get() = prefs.getBoolean(KEY_SEEN_HOW_TO, false)
        set(value) = prefs.edit().putBoolean(KEY_SEEN_HOW_TO, value).apply()

    var lastMode: GameMode
        get() = GameMode.fromSlug(prefs.getString(KEY_LAST_MODE, null)) ?: GameMode.EASY
        set(value) = prefs.edit().putString(KEY_LAST_MODE, value.slug).apply()

    // ------------------------------------------------------------------- stats

    fun loadStats(): GameStats {
        val raw = prefs.getString(KEY_STATS, null) ?: return GameStats()
        return runCatching {
            val root = JSONObject(raw)
            GameStats(
                overall = parseStatsBlock(root.optJSONObject("overall")),
                byMode = GameMode.entries.associateWith { mode ->
                    parseStatsBlock(root.optJSONObject(mode.slug))
                },
            ).sanitized()
        }.getOrDefault(GameStats())
    }

    fun saveStats(stats: GameStats) {
        val root = JSONObject()
        root.put("overall", statsBlockToJson(stats.overall))
        GameMode.entries.forEach { mode ->
            root.put(mode.slug, statsBlockToJson(stats.mode(mode)))
        }
        prefs.edit().putString(KEY_STATS, root.toString()).apply()
    }

    private fun statsBlockToJson(block: StatsBlock): JSONObject = JSONObject()
        .put("played", block.played)
        .put("wins", block.wins)
        .put("currentStreak", block.currentStreak)
        .put("maxStreak", block.maxStreak)
        .put("distribution", JSONArray(block.distribution))
        .put("winsWithoutHint", block.winsWithoutHint)
        .put("hintGames", block.hintGames)

    private fun parseStatsBlock(obj: JSONObject?): StatsBlock {
        if (obj == null) return StatsBlock()
        val distArray = obj.optJSONArray("distribution")
        val dist = List(GameEngine.MAX_GUESSES) { index ->
            distArray?.optInt(index, 0) ?: 0
        }
        return StatsBlock(
            played = obj.optInt("played", 0),
            wins = obj.optInt("wins", 0),
            currentStreak = obj.optInt("currentStreak", 0),
            maxStreak = obj.optInt("maxStreak", 0),
            distribution = dist,
            winsWithoutHint = obj.optInt("winsWithoutHint", 0),
            hintGames = obj.optInt("hintGames", 0),
        )
    }

    // ----------------------------------------------------------- daily results

    fun loadDailyResults(): DailyResults {
        val raw = prefs.getString(KEY_DAILY, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, Map<GameMode, DailyResult>>()
            root.keys().forEach { dateKey ->
                val dayObj = root.optJSONObject(dateKey) ?: return@forEach
                val byMode = LinkedHashMap<GameMode, DailyResult>()
                GameMode.entries.forEach { mode ->
                    val obj = dayObj.optJSONObject(mode.slug) ?: return@forEach
                    val guessesArray = obj.optJSONArray("guesses") ?: JSONArray()
                    val guesses = (0 until guessesArray.length())
                        .map { guessesArray.optString(it).uppercase(Locale.ROOT) }
                        .filter { it.length == mode.length }
                    byMode[mode] = DailyResult(
                        dateKey = dateKey,
                        mode = mode,
                        won = obj.optBoolean("won", false),
                        guesses = guesses,
                        hintUsed = obj.optBoolean("hintUsed", false),
                    )
                }
                if (byMode.isNotEmpty()) result[dateKey] = byMode
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveDailyResults(results: DailyResults) {
        val root = JSONObject()
        results.forEach { (dateKey, byMode) ->
            val dayObj = JSONObject()
            byMode.forEach { (mode, entry) ->
                dayObj.put(
                    mode.slug,
                    JSONObject()
                        .put("won", entry.won)
                        .put("hintUsed", entry.hintUsed)
                        .put("guesses", JSONArray(entry.guesses)),
                )
            }
            root.put(dateKey, dayObj)
        }
        prefs.edit().putString(KEY_DAILY, root.toString()).apply()
    }

    // ------------------------------------------------------------------ badges

    fun loadUnlockedBadges(): MutableMap<String, Long> {
        val raw = prefs.getString(KEY_BADGES, null) ?: return mutableMapOf()
        return runCatching {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, Long>()
            root.keys().forEach { id -> result[id] = root.optLong(id, 0L) }
            result
        }.getOrDefault(mutableMapOf())
    }

    fun saveUnlockedBadges(badges: Map<String, Long>) {
        val root = JSONObject()
        badges.forEach { (id, time) -> root.put(id, time) }
        prefs.edit().putString(KEY_BADGES, root.toString()).apply()
    }

    // -------------------------------------------------------- mini-game records

    fun loadMiniStats(): MiniStatsMap {
        val raw = prefs.getString(KEY_MINI_STATS, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<MiniGame, MiniStats>()
            MiniGame.entries.forEach { game ->
                val obj = root.optJSONObject(game.id) ?: return@forEach
                result[game] = MiniStats(
                    played = obj.optInt("played", 0),
                    wins = obj.optInt("wins", 0),
                    currentStreak = obj.optInt("currentStreak", 0),
                    maxStreak = obj.optInt("maxStreak", 0),
                    bestScore = obj.optInt("bestScore", 0),
                ).sanitized()
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveMiniStats(stats: MiniStatsMap) {
        val root = JSONObject()
        stats.forEach { (game, block) ->
            root.put(
                game.id,
                JSONObject()
                    .put("played", block.played)
                    .put("wins", block.wins)
                    .put("currentStreak", block.currentStreak)
                    .put("maxStreak", block.maxStreak)
                    .put("bestScore", block.bestScore),
            )
        }
        prefs.edit().putString(KEY_MINI_STATS, root.toString()).apply()
    }

    fun loadMiniDailyResults(): MiniDailyResults {
        val raw = prefs.getString(KEY_MINI_DAILY, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, Map<MiniGame, MiniResult>>()
            root.keys().forEach { dateKey ->
                val dayObj = root.optJSONObject(dateKey) ?: return@forEach
                val byGame = LinkedHashMap<MiniGame, MiniResult>()
                MiniGame.entries.forEach { game ->
                    val obj = dayObj.optJSONObject(game.id) ?: return@forEach
                    byGame[game] = MiniResult(
                        dateKey = dateKey,
                        game = game,
                        won = obj.optBoolean("won", false),
                        score = obj.optInt("score", 0),
                        moves = obj.optInt("moves", 0),
                        summary = obj.optString("summary", ""),
                        hintUsed = obj.optBoolean("hintUsed", false),
                    )
                }
                if (byGame.isNotEmpty()) result[dateKey] = byGame
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveMiniDailyResults(results: MiniDailyResults) {
        val root = JSONObject()
        results.forEach { (dateKey, byGame) ->
            val dayObj = JSONObject()
            byGame.forEach { (game, entry) ->
                dayObj.put(
                    game.id,
                    JSONObject()
                        .put("won", entry.won)
                        .put("score", entry.score)
                        .put("moves", entry.moves)
                        .put("summary", entry.summary)
                        .put("hintUsed", entry.hintUsed),
                )
            }
            root.put(dateKey, dayObj)
        }
        prefs.edit().putString(KEY_MINI_DAILY, root.toString()).apply()
    }

    // ----------------------------------------------------------- active boards

    fun loadActive(mode: GameMode): ActiveGame? {
        val raw = prefs.getString(activeKey(mode), null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val answer = obj.optString("answer").uppercase(Locale.ROOT)
            if (answer.length != mode.length || !answer.all { it in 'A'..'Z' }) return null
            val kind = if (obj.optString("kind") == PuzzleKind.DAILY.name.lowercase()) PuzzleKind.DAILY else PuzzleKind.FREE
            val dateKey = if (obj.isNull("dateKey")) null else obj.optString("dateKey").takeIf { it.isNotBlank() }
            val guessesArray = obj.optJSONArray("guesses") ?: JSONArray()
            val guesses = (0 until guessesArray.length())
                .map { guessesArray.optString(it).uppercase(Locale.ROOT) }
                .filter { it.length == mode.length }
                .take(GameEngine.MAX_GUESSES)
                .map { GameEngine.buildGuess(it, answer) }
            val hintPos = if (obj.has("hintPos") && !obj.isNull("hintPos")) {
                obj.optInt("hintPos", -1).takeIf { it in 0 until mode.length }
            } else {
                null
            }
            val won = guesses.lastOrNull()?.isWinning == true
            val completed = won || guesses.size >= GameEngine.MAX_GUESSES
            ActiveGame(
                mode = mode,
                kind = kind,
                dateKey = dateKey,
                answer = answer,
                guesses = guesses,
                hintPos = if (completed) null else hintPos,
                hintUsed = obj.optBoolean("hintUsed", false) || hintPos != null,
                completed = completed,
                won = won,
            )
        }.getOrNull()
    }

    fun saveActive(game: ActiveGame) {
        val obj = JSONObject()
            .put("kind", game.kind.name.lowercase())
            .put("dateKey", game.dateKey ?: JSONObject.NULL)
            .put("answer", game.answer)
            .put("guesses", JSONArray(game.guesses.map { it.word }))
            .put("hintPos", game.hintPos ?: JSONObject.NULL)
            .put("hintUsed", game.hintUsed)
            .put("completed", game.completed)
            .put("won", game.won)
        prefs.edit().putString(activeKey(game.mode), obj.toString()).apply()
    }

    fun removeActive(mode: GameMode) {
        prefs.edit().remove(activeKey(mode)).apply()
    }

    // --------------------------------------------------------- recently played

    fun loadRecentAnswers(mode: GameMode): List<String> {
        val raw = prefs.getString(recentKey(mode), null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                array.optString(index).uppercase(Locale.ROOT).takeIf { it.length == mode.length }
            }
        }.getOrDefault(emptyList())
    }

    fun saveRecentAnswers(mode: GameMode, words: List<String>) {
        prefs.edit().putString(recentKey(mode), JSONArray(words).toString()).apply()
    }

    // ------------------------------------------------------------------- reset

    /** Clears progress and saved games while keeping theme, haptics and accessibility settings. */
    fun resetProgress() {
        val editor = prefs.edit()
        editor.remove(KEY_STATS)
        editor.remove(KEY_DAILY)
        editor.remove(KEY_BADGES)
        editor.remove(KEY_MINI_STATS)
        editor.remove(KEY_MINI_DAILY)
        GameMode.entries.forEach { mode ->
            editor.remove(activeKey(mode))
            editor.remove(recentKey(mode))
        }
        editor.apply()
    }

    private fun activeKey(mode: GameMode) = "active_v1_${mode.slug}"
    private fun recentKey(mode: GameMode) = "recent_v1_${mode.slug}"

    companion object {
        const val PREFS_NAME = "tilewise_store"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_ASSIST = "color_blind_assist"
        private const val KEY_SEEN_HOW_TO = "seen_how_to"
        private const val KEY_LAST_MODE = "last_mode"
        private const val KEY_STATS = "stats_v1"
        private const val KEY_DAILY = "daily_v1"
        private const val KEY_BADGES = "badges_v1"
        private const val KEY_MINI_STATS = "mini_stats_v1"
        private const val KEY_MINI_DAILY = "mini_daily_v1"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_KEYBOARD_SCALE = "keyboard_scale"
        const val MIN_KEYBOARD_SCALE = 0.8f
        const val MAX_KEYBOARD_SCALE = 1.5f
    }
}
