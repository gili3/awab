package com.blockpuzzle.game

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class Screen { Start, Playing }

val PALETTE = listOf(
    Color(0xFF3B82F6), Color(0xFF14B8A6), Color(0xFFFB7185), Color(0xFFA855F7),
    Color(0xFFFB923C), Color(0xFFFACC15), Color(0xFF34D399), Color(0xFFEC4899)
)

fun colorOf(v: Int): Color = PALETTE[(v - 1).coerceIn(0, PALETTE.size - 1)]

class Ret(val slot: Int, val from: Offset, val to: Offset, val piece: Piece, val born: Long)

class Particle(
    val x: Float, val y: Float, val vx: Float, val vy: Float, val color: Color,
    val size: Float, val born: Long, val life: Long, val square: Boolean
)

class FloatText(val text: String, val color: Color, val size: Float, val yFrac: Float, val born: Long)

class Ring(val born: Long, val color: Color)

private fun nowMs(): Long = System.nanoTime() / 1_000_000L

class GameController(ctx: Context, private val scope: CoroutineScope) {
    private val prefs = ctx.getSharedPreferences("bp2", Context.MODE_PRIVATE)
    val sound = SoundManager(ctx)
    private val haptics = Haptics(ctx)
    private val rnd = Random(System.nanoTime())

    // ---- persistent settings / score ----
    var best by mutableIntStateOf(prefs.getInt("best", 0))
    var soundOn by mutableStateOf(prefs.getBoolean("sound", true))
    var hapticsOn by mutableStateOf(prefs.getBoolean("haptics", true))
    var seenHint by mutableStateOf(prefs.getBoolean("seen", false))

    // ---- game state ----
    var screen by mutableStateOf(Screen.Start)
    var showSettings by mutableStateOf(false)
    var gameOver by mutableStateOf(false)
    var alive by mutableStateOf(false)
    var dimBoard by mutableStateOf(false)
    var locked by mutableStateOf(false)
    var board by mutableStateOf(IntArray(N * N))
    val pieces = mutableStateListOf<Piece?>(null, null, null)
    var score by mutableIntStateOf(0)
    var combo = 0
    var totalLines by mutableIntStateOf(0)
    var maxCombo by mutableIntStateOf(0)

    // ---- geometry (set by the UI) ----
    var pad = 0f
    var cell = 0f
    var boardOrigin = Offset.Zero
    val slotRects = Array(3) { Rect.Zero }

    // ---- drag state ----
    var dragSlot by mutableIntStateOf(-1)
    var dragTopLeft by mutableStateOf(Offset.Zero)
    var dragR by mutableIntStateOf(Int.MIN_VALUE)
    var dragC by mutableIntStateOf(Int.MIN_VALUE)
    var dragOk by mutableStateOf(false)
    var dragNear by mutableStateOf(false)
    var previewLines by mutableStateOf<Set<Int>>(emptySet())
    var ret by mutableStateOf<Ret?>(null)

    // ---- effects ----
    var now by mutableLongStateOf(0L)
    var hasFx by mutableStateOf(false)
    val particles = ArrayList<Particle>()
    val rings = ArrayList<Ring>()
    val floats = mutableStateListOf<FloatText>()
    val clearing = HashMap<Int, Long>()
    val pop = HashMap<Int, Long>()
    private var flashBorn = -10_000L
    private var flashStrength = 0f
    private var shakeBorn = -10_000L
    private var shakeK = 0

    init {
        sound.enabled = soundOn
        haptics.enabled = hapticsOn
    }

    val inputEnabled: Boolean
        get() = screen == Screen.Playing && !showSettings && !gameOver && !locked && alive

    fun setGeometry(side: Float) {
        pad = side * 0.012f
        cell = (side - 2f * pad) / N
    }

    // ---------------- settings ----------------
    fun toggleSound() {
        soundOn = !soundOn
        sound.enabled = soundOn
        prefs.edit().putBoolean("sound", soundOn).apply()
    }

    fun toggleHaptics() {
        hapticsOn = !hapticsOn
        haptics.enabled = hapticsOn
        prefs.edit().putBoolean("haptics", hapticsOn).apply()
    }

    fun click() = sound.click()

    fun release() = sound.release()

    // ---------------- flow ----------------
    fun startGame() {
        alive = true
        board = IntArray(N * N)
        score = 0
        combo = 0
        totalLines = 0
        maxCombo = 0
        locked = false
        gameOver = false
        dimBoard = false
        showSettings = false
        clearing.clear()
        pop.clear()
        clearDrag()
        ret = null
        screen = Screen.Playing
        newSet()
    }

    /** Home button: if a game is running it can be resumed. */
    fun goHome() {
        showSettings = false
        if (dragSlot >= 0) clearDrag()
        screen = Screen.Start
    }

    fun resume() {
        screen = Screen.Playing
    }

    private fun newSet() {
        val set = Engine.generate(board, score, rnd)
        for (i in 0 until 3) pieces[i] = set[i]
    }

    private fun afterMove() {
        if (pieces.all { it == null }) newSet()
        val anyPlaceable = pieces.any { it != null && Engine.canAny(board, it.shape) }
        if (!anyPlaceable) endGame()
    }

    private fun endGame() {
        alive = false
        locked = true
        sound.over()
        haptics.over()
        dimBoard = true
        prefs.edit().putInt("best", best).apply()
        scope.launch {
            delay(450)
            gameOver = true
            locked = false
        }
    }

    // ---------------- drag & drop ----------------
    fun slotAt(p: Offset): Int {
        for (i in 0 until 3) {
            if (pieces[i] != null && slotRects[i].inflate(8f).contains(p)) return i
        }
        return -1
    }

    fun startDrag(slot: Int, pos: Offset): Boolean {
        if (!inputEnabled || pieces[slot] == null || dragSlot >= 0) return false
        ret = null
        dragR = Int.MIN_VALUE
        dragC = Int.MIN_VALUE
        dragSlot = slot
        sound.pick()
        haptics.tick()
        moveDrag(pos)
        return true
    }

    fun moveDrag(pos: Offset) {
        val slot = dragSlot
        if (slot < 0) return
        val p = pieces[slot] ?: return
        val w = p.shape.w * cell
        val h = p.shape.h * cell
        val x = pos.x - w / 2f
        val y = pos.y - h - cell * 1.5f
        dragTopLeft = Offset(x, y)
        val fc = (x - boardOrigin.x - pad) / cell
        val fr = (y - boardOrigin.y - pad) / cell
        var c = fc.roundToInt()
        var r = fr.roundToInt()
        if (!Engine.fits(board, p.shape, r, c)) {
            // snap to the closest legal spot within ~1 cell
            var bd = 0.85f
            var br = r
            var bc = c
            for (a in -1..1) {
                for (b in -1..1) {
                    val rr = r + a
                    val cc = c + b
                    if (Engine.fits(board, p.shape, rr, cc)) {
                        val dd = hypot(rr - fr, cc - fc)
                        if (dd < bd) {
                            bd = dd
                            br = rr
                            bc = cc
                        }
                    }
                }
            }
            r = br
            c = bc
        }
        if (r == dragR && c == dragC) return
        dragR = r
        dragC = c
        dragNear = r > -p.shape.h && r < N && c > -p.shape.w && c < N
        dragOk = dragNear && Engine.fits(board, p.shape, r, c)
        previewLines = if (dragOk) {
            Engine.lines(Engine.withPiece(board, p.shape, r, c, 1)).cells
        } else {
            emptySet()
        }
    }

    fun endDrag() {
        val slot = dragSlot
        if (slot < 0) return
        val p = pieces[slot]
        if (p != null && dragOk) {
            val r = dragR
            val c = dragC
            clearDrag()
            place(slot, p, r, c)
            return
        }
        if (dragNear) {
            sound.bad()
            haptics.bad()
        }
        if (p != null) {
            val sr = slotRects[slot]
            ret = Ret(
                slot, dragTopLeft,
                Offset(sr.center.x - p.shape.w * cell / 2f, sr.center.y - p.shape.h * cell / 2f),
                p, nowMs()
            )
            hasFx = true
        }
        clearDrag()
    }

    fun cancelDrag() {
        if (dragSlot >= 0) clearDrag()
    }

    private fun clearDrag() {
        dragSlot = -1
        dragNear = false
        dragOk = false
        previewLines = emptySet()
    }

    // ---------------- placing & clearing ----------------
    private fun place(slot: Int, p: Piece, r: Int, c: Int) {
        val nb = Engine.withPiece(board, p.shape, r, c, p.color)
        board = nb
        pieces[slot] = null
        val t = nowMs()
        for (cl in p.shape.cells) pop[(r + cl.y) * N + c + cl.x] = t
        sound.place()
        haptics.place()
        if (!seenHint) {
            seenHint = true
            prefs.edit().putBoolean("seen", true).apply()
        }
        val l = Engine.lines(nb)
        var k = 1
        val pts: Int
        if (l.count > 0) {
            combo++
            maxCombo = max(maxCombo, combo)
            totalLines += l.count
            k = min(l.count + (if (combo > 1) 1 else 0), 5)
            pts = Engine.points(p.shape.size, l.count, combo)
            locked = true
            val start = nowMs()
            for (i in l.cells) clearing[i] = start + ((i % N) + (i / N)) * 8L
            spawnClearFx(nb, l.cells, k)
            shakeBorn = start
            shakeK = k
            if (k >= 3) {
                flashBorn = start
                flashStrength = min(0.7f, k * 0.14f)
            }
            if (combo > 1) rings.add(Ring(start, comboColor(combo)))
            sound.clear(l.count, combo)
            haptics.clear(l.count)
            val label = if (combo > 1) {
                listOf("NICE!", "GREAT!", "AMAZING!", "INCREDIBLE!", "LEGENDARY!")[min(combo, 5) - 1] + " COMBO ×" + combo
            } else {
                listOf("LINE CLEAR!", "DOUBLE!", "TRIPLE!", "AMAZING!")[min(l.count, 4) - 1]
            }
            floats.add(FloatText(label, levelColor(k), 22f + k * 4f, 0.30f, start))
            hasFx = true
            val cleared = Engine.cleared(nb, l)
            scope.launch {
                delay(520)
                board = cleared
                clearing.clear()
                locked = false
                afterMove()
            }
        } else {
            combo = 0
            pts = Engine.points(p.shape.size, 0, 0)
            afterMove()
        }
        addScore(pts, k)
    }

    private fun addScore(n: Int, k: Int) {
        score += n
        if (score > best) {
            best = score
            prefs.edit().putInt("best", best).apply()
        }
        floats.add(FloatText("+$n", Color.White, 20f + k * 2f, 0.55f, nowMs()))
        hasFx = true
    }

    private fun levelColor(k: Int): Color = listOf(
        Color.White, Color(0xFFFDE047), Color(0xFFFB923C), Color(0xFFF472B6), Color(0xFFC084FC)
    )[(k - 1).coerceIn(0, 4)]

    private fun comboColor(c: Int): Color = listOf(
        Color(0xFFFDE047), Color(0xFFFB923C), Color(0xFFF472B6), Color(0xFFC084FC)
    )[(c - 2).coerceIn(0, 3)]

    private fun spawnClearFx(b: IntArray, cells: Set<Int>, k: Int) {
        val t = nowMs()
        val sc = cell / 50f
        val per = min(2 + k * 2, max(2, 150 / max(1, cells.size)))
        val life = 450L + k * 80L
        for (i in cells) {
            val r = i / N
            val c = i % N
            val cx = pad + (c + 0.5f) * cell
            val cy = pad + (r + 0.5f) * cell
            val col = colorOf(b[i])
            for (n in 0 until per) {
                val a = rnd.nextFloat() * 2f * PI.toFloat()
                val dist = (30f + k * 18f + rnd.nextFloat() * 40f) * sc
                val vx = cos(a) * dist / life
                val vy = sin(a) * dist / life
                val size = (5f + rnd.nextFloat() * (3f + k * 2f)) * sc
                particles.add(Particle(cx, cy, vx, vy, col, size, t, life, n % 3 == 0))
            }
        }
    }

    // ---------------- per-frame ----------------
    fun tick(t: Long) {
        now = t
        particles.removeAll { t - it.born > it.life }
        rings.removeAll { t - it.born > 650L }
        floats.removeAll { t - it.born > 1000L }
        pop.entries.removeAll { t - it.value > 300L }
        val r = ret
        if (r != null && t - r.born > 180L) ret = null
        hasFx = particles.isNotEmpty() || rings.isNotEmpty() || floats.isNotEmpty() ||
            clearing.isNotEmpty() || pop.isNotEmpty() || ret != null ||
            t - flashBorn < 400L || t - shakeBorn < 600L
    }

    fun flashAlpha(): Float {
        val dt = (now - flashBorn).toFloat()
        return if (dt in 0f..380f) flashStrength * sin(PI.toFloat() * dt / 380f) else 0f
    }

    private fun shake(): Float {
        val dt = (now - shakeBorn).toFloat()
        val dur = 260f + shakeK * 40f
        if (dt < 0f || dt > dur) return 0f
        return shakeK * 3f * (cell / 50f) * (1f - dt / dur)
    }

    fun shakeX(): Float = shake() * sin((now - shakeBorn) * 0.06f)
    fun shakeY(): Float = shake() * 0.5f * cos((now - shakeBorn) * 0.07f)
}
