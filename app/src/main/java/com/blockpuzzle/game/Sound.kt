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
        // soft rising "pluck" when a block is picked up
        reg("pick", mix(0.16f, listOf(
            Part(0f, tone(520f, 900f, 0.11f, 0.45f, 1), 1f),
            Part(0f, tone(1040f, 1800f, 0.08f, 0.12f), 1f))))
        // heavy thud + tiny click when a block locks in
        reg("place", mix(0.26f, listOf(
            Part(0f, tone(210f, 70f, 0.18f, 0.95f), 1f),
            Part(0f, tone(560f, 320f, 0.04f, 0.35f, 1), 1f),
            Part(0f, noise(0.06f, 0.35f, 0.8f), 0.7f))))
        reg("bad", mix(0.18f, listOf(Part(0f, tone(160f, 110f, 0.15f, 0.35f, 2), 1f))))
        reg("click", mix(0.08f, listOf(Part(0f, tone(740f, 560f, 0.06f, 0.4f, 1), 1f))))
        reg("over", mix(0.9f, listOf(
            Part(0f, bell(392f, 0.35f, 0.5f), 1f),
            Part(0.20f, bell(330f, 0.35f, 0.5f), 1f),
            Part(0.40f, bell(262f, 0.5f, 0.5f), 1f)), 0.12f, 0.2f))
        // layered pops: bubble burst + noise + sub boom + sparkle run; bigger for more lines
        val penta = intArrayOf(0, 2, 4, 7, 9, 12, 14, 16)
        for (k in 1..4) {
            val parts = ArrayList<Part>()
            parts.add(Part(0f, noise(0.16f + 0.05f * k, 0.5f + 0.12f * k, 0.95f), 1f))
            parts.add(Part(0f, tone(1100f + 120f * k, 180f, 0.14f, 0.6f + 0.1f * k), 1f))
            parts.add(Part(0f, tone(170f - 10f * k, 45f, 0.30f, 0.9f), 1f))
            for (i in 0..(k + 1)) {
                val f = 523.25f * 2f.pow(penta[i] / 12f)
                parts.add(Part(0.05f + i * 0.055f, bell(f, 0.22f, 0.3f), 1f))
            }
            reg("pop$k", mix(0.9f, parts, 0.11f, 0.22f))
        }
        val chime = ArrayList<Part>()
        for (i in 0..5) {
            val f = 783.99f * 2f.pow(penta[i] / 12f)
            chime.add(Part(i * 0.045f, bell(f, 0.3f, 0.3f), 1f))
        }
        reg("combo", mix(0.7f, chime, 0.1f, 0.25f))
    }

    private fun bell(f: Float, d: Float, vol: Float): FloatArray {
        val a = tone(f, f, d, vol)
        val b = tone(f * 2.01f, f * 2.01f, d * 0.6f, vol * 0.35f)
        val c = tone(f * 3.99f, f * 3.99f, d * 0.35f, vol * 0.15f)
        for (i in b.indices) a[i] += b[i]
        for (i in c.indices) a[i] += c[i]
        return a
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
        if (combo > 1) play("combo", 0.75f, 1f + 0.05f * min(combo, 6))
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

    private fun mix(total: Float, parts: List<Part>, echoDelay: Float = 0f, echoGain: Float = 0f): ShortArray {
        val n = (total * SR).toInt()
        val acc = FloatArray(n)
        for (p in parts) {
            val o = (p.offset * SR).toInt()
            for (i in p.data.indices) {
                val j = o + i
                if (j < n) acc[j] += p.data[i] * p.gain
            }
        }
        if (echoDelay > 0f) {
            val o = (echoDelay * SR).toInt()
            for (i in n - 1 downTo o) acc[i] += acc[i - o] * echoGain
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
