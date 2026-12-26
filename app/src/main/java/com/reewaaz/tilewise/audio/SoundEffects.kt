package com.reewaaz.tilewise.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import com.reewaaz.tilewise.R

enum class Sfx(val resId: Int) {
    KEY(R.raw.sfx_key),
    REVEAL(R.raw.sfx_reveal),
    HINT(R.raw.sfx_hint),
    ERROR(R.raw.sfx_error),
    WIN(R.raw.sfx_win),
    LOSE(R.raw.sfx_lose),
}

/**
 * Tiny pooled sound-effect player. Fails silently if audio is unavailable (for example in
 * headless test environments) so gameplay is never blocked by sound.
 */
class SoundEffects(context: Context) {
    private val pool: SoundPool? = runCatching {
        SoundPool.Builder()
            .setMaxStreams(5)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
    }.getOrNull()

    private val loaded = mutableMapOf<Sfx, Int>()

    @Volatile
    private var released = false

    init {
        val ctx = context.applicationContext
        Sfx.entries.forEach { sfx ->
            runCatching {
                val id = pool?.load(ctx, sfx.resId, 1) ?: 0
                if (id != 0) loaded[sfx] = id
            }
        }
    }

    fun play(sfx: Sfx, enabled: Boolean, volume: Float = 0.62f) {
        if (!enabled || released) return
        val id = loaded[sfx] ?: return
        runCatching { pool?.play(id, volume, volume, 1, 0, 1f) }
    }

    fun release() {
        released = true
        runCatching { pool?.release() }
    }
}

val LocalSounds = staticCompositionLocalOf<SoundEffects?> { null }
