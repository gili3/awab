package com.blockpuzzle.game

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Synthesises every sound effect at start-up (no audio assets needed) and plays them through
 * SoundPool for very low latency, so the pop is in sync with the visual effect.
 */
class SoundManager(private val ctx: Context) {
    @Volatile
    var enabled = true

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = ConcurrentHashMap<String, Int>()

    init {
        thread(name = "sound-synth") {
            try {
                build()
            } catch (e: Exception) {
                // sound is optional; the game keeps working without it
            }
        }
    }

    private fun build() {
        reg("pick", mix(0.1f, listOf(Part(0f, tone(480f, 720f, 0.08f, 0.5f), 1f))))
        reg("place", mix(0.2f, listOf(
            Part(0f, tone(230f, 110f, 0.14f, 0.9f, 1), 1f),
            Part(0f, noise(0.05f, 0.4f, 0.9f), 0.6f))))
        reg("bad", mix(0.18f, listOf(Part(0f, tone(160f, 110f, 0.15f, 0.35f, 2), 1f))))
        reg("click", mix(0.07f, listOf(Part(0f, tone(660f, 660f, 0.05f, 0.4f), 1f))))
        reg("over", mix(0.8f, listOf(
            Part(0f, tone(400f, 400f, 0.3f, 0.5f), 1f),
            Part(0.18f, tone(330f, 330f, 0.3f, 0.5f), 1f),
            Part(0.36f, tone(260f, 250f, 0.4f, 0.5f), 1f))))
        for (k in 1..4) {
            val parts = ArrayList<Part>()
            parts.add(Part(0f, noise(0.18f + 0.05f * k, 0.55f + 0.12f * k, 0.9f), 1f))
            parts.add(Part(0f, tone(700f + 80f * k, 160f, 0.22f, 0.6f + 0.1f * k), 1f))
            parts.add(Part(0f, tone(150f, 55f, 0.26f, 0.9f), 1f))
            for (i in 0..k) {
                parts.add(Part(0.06f + i * 0.06f, tone(523f * 1.25f.pow(i), 523f * 1.25f.pow(i), 0.2f, 0.35f, 1), 1f))
            }
            reg("pop$k", mix(0.7f, parts))
        }
        val chime = ArrayList<Part>()
        for (i in 0..3) {
            chime.add(Part(i * 0.05f, tone(880f * 1.2f.pow(i), 880f * 1.2f.pow(i), 0.22f, 0.35f), 1f))
        }
        reg("combo", mix(0.5f, chime))
    }

    private fun reg(name: String, pcm: ShortArray) {
        val f = File(ctx.cacheDir, "snd_$name.wav")
        writeWav(f, pcm)
        ids[name] = pool.load(f.absolutePath, 1)
    }

    private fun play(name: String, vol: Float = 1f, rate: Float = 1f) {
        if (!enabled) return
        val id = ids[name] ?: return
        val v = vol.coerceIn(0f, 1f)
        pool.play(id, v, v, 1, 0, rate)
    }

    fun pick() = play("pick", 0.7f)
    fun place() = play("place", 0.9f)
    fun bad() = play("bad", 0.5f)
    fun click() = play("click", 0.5f)
    fun over() = play("over", 0.8f)

    /** Louder / bigger pop for more lines; extra chime for combos. Call at the same moment the visuals start. */
    fun clear(lines: Int, combo: Int) {
        val k = lines.coerceIn(1, 4)
        play("pop$k", 0.6f + 0.13f * k)
        if (combo > 1) play("combo", 0.7f, 1f + 0.06f * min(combo, 5))
    }

    fun release() {
        pool.release()
    }

    // ---------- synthesis ----------
    private class Part(val offset: Float, val data: FloatArray, val gain: Float)

    private fun tone(f1: Float, f2: Float, d: Float, vol: Float, wave: Int = 0): FloatArray {
        val n = (d * SR).toInt()
        val out = FloatArray(n)
        val k = if (kotlin.math.abs(f2 - f1) < 1e-3f) 0f else ln(f2 / f1)
        val twoPi = 2f * PI.toFloat()
        for (i in 0 until n) {
            val t = i.toFloat() / SR
            val phase = if (k == 0f) twoPi * f1 * t else (twoPi * f1 * d / k) * (exp(k * t / d) - 1f)
            var s = sin(phase)
            if (wave == 1) s = (2f / PI.toFloat()) * asin(s)
            if (wave == 2) s = if (s >= 0f) 1f else -1f
            val env = min(t / 0.006f, 1f) * exp(-4.5f * t / d) * min(1f, (d - t) / 0.01f)
            out[i] = s * env * vol
        }
        return out
    }

    private fun noise(d: Float, vol: Float, bright: Float): FloatArray {
        val n = (d * SR).toInt()
        val out = FloatArray(n)
        val rnd = Random(7)
        var y = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / SR
            val a = (bright * (1f - t / d)).coerceIn(0.03f, 1f)
            val w = rnd.nextFloat() * 2f - 1f
            y += a * (w - y)
            val env = min(t / 0.003f, 1f) * exp(-5f * t / d)
            out[i] = y * env * vol * 2f
        }
        return out
    }

    private fun mix(total: Float, parts: List<Part>): ShortArray {
        val n = (total * SR).toInt()
        val acc = FloatArray(n)
        for (p in parts) {
            val o = (p.offset * SR).toInt()
            for (i in p.data.indices) {
                val j = o + i
                if (j < n) acc[j] += p.data[i] * p.gain
            }
        }
        return ShortArray(n) { (tanh(acc[it]) * 32000f).toInt().toShort() }
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val bb = ByteBuffer.allocate(44 + pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray())
        bb.putInt(36 + pcm.size * 2)
        bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray())
        bb.putInt(16)
        bb.putShort(1)
        bb.putShort(1)
        bb.putInt(SR)
        bb.putInt(SR * 2)
        bb.putShort(2)
        bb.putShort(16)
        bb.put("data".toByteArray())
        bb.putInt(pcm.size * 2)
        for (s in pcm) bb.putShort(s)
        file.writeBytes(bb.array())
    }

    private companion object {
        const val SR = 22050
    }
}
