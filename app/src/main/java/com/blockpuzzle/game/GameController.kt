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
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class Screen { Splash, Start, Playing }

val PALETTE = listOf(
    Color(0xFF2FAEFF), // sky blue
    Color(0xFFFF4B5C), // red
    Color(0xFFFF9A1F), // orange
    Color(0xFF3ED04F), // green
    Color(0xFFFFD21F), // yellow
    Color(0xFFA35CF2), // purple
    Color(0xFFFF5DAA), // pink
    Color(0xFF19D6C8)  // teal
)

fun colorOf(v: Int): Color = PALETTE[(v - 1).coerceIn(0, PALETTE.size - 1)]

class Ret(
    val slot: Int, val fromC: Offset, val fromK: Float,
    val toC: Offset, val toK: Float, val piece: Piece, val born: Long
)

/** kind: 0 = circle, 1 = spinning square, 2 = sparkle */
class Particle(
    val x: Float, val y: Float, val vx: Float, val vy: Float, val color: Color,
    val size: Float, val born: Long, val life: Long, val kind: Int,
    val rot: Float, val vrot: Float
)

class FloatText(val text: String, val color: Color, val size: Float, val yFrac: Float, val born: Long)

class Ring(val born: Long, val color: Color)

private fun nowMs(): Long = System.nanoTime() / 1_000_000L

class GameController(ctx: Context, private val scope: CoroutineScope) {
    private val prefs = ctx.getSharedPreferences("bp2", Context.MODE_PRIVATE)
    val sound = SoundManager(ctx)
    private val rnd = Random(System.nanoTime())

    // ---- persistent settings / score (same keys as before: nothing is lost on update) ----
    var best by mutableIntStateOf(prefs.getInt("best", 0))
    var soundOn by mutableStateOf(prefs.getBoolean("sound", true))
    var seenHint by mutableStateOf(prefs.getBoolean("seen", false))

    // ---- game state ----
    var screen by mutableStateOf(Screen.Splash)
    var showSettings by mutableStateOf(false)
    var settingsInGame by mutableStateOf(false)
    var gameOver by mutableStateOf(false)
    var alive by mutableStateOf(false)
    var dimBoard by mutableStateOf(false)
    var locked by mutableStateOf(false)
    var board by mutableStateOf(IntArray(N * N))
    val pieces = mutableStateListOf<Piece?>(null, null, null)
    var score by mutableIntStateOf(0)
    var combo by mutableIntStateOf(0)
    var totalLines by mutableIntStateOf(0)
    var maxCombo by mutableIntStateOf(0)
    var newBest by mutableStateOf(false)
    private var bestAtStart = 0

    // ---- geometry (set by the UI) ----
    var pad = 0f
    var cell = 0f
    var boardOrigin = Offset.Zero
    val slotRects = Array(3) { Rect.Zero }

    // ---- drag state ----
    var dragSlot by mutableIntStateOf(-1)
    var dragCenter by mutableStateOf(Offset.Zero)   // smoothed centre of the dragged piece
    private var dragTarget = Offset.Zero            // raw centre following the finger
    private var dragBorn = 0L
    private var dragFromK = 0.5f
    private var lastTick = 0L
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
    }

    val inputEnabled: Boolean
        get() = screen == Screen.Playing && !showSettings && !gameOver && !locked && alive

    fun setGeometry(side: Float) {
        pad = side * 0.012f
        cell = (side - 2f * pad) / N
    }

    /** Size (px) of a piece's cell while it sits in the tray: each piece is scaled to fill its slot. */
    fun trayCellFor(p: Piece, w: Float, h: Float): Float {
        if (cell <= 0f) return 0f
        if (w <= 0f || h <= 0f) return cell * 0.5f
        return min(cell * 0.6f, min(w * 0.84f / p.shape.w, h * 0.9f / p.shape.h))
    }

    // ---------------- settings ----------------
    fun toggleSound() {
        soundOn = !soundOn
        sound.enabled = soundOn
        prefs.edit().putBoolean("sound", soundOn).apply()
    }

    fun openSettings() {
        settingsInGame = screen == Screen.Playing
        if (dragSlot >= 0) clearDrag()
        showSettings = true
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
        newBest = false
        bestAtStart = best
        locked = false
        gameOver = false
        dimBoard = false
        showSettings = false
        clearing.clear()
        pop.clear()
        particles.clear()
        rings.clear()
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
        dimBoard = true
        prefs.edit().putInt("best", best).apply()
        scope.launch {
            delay(450)
            gameOver = true
            locked = false
        }
    }

    // ---------------- drag & drop ----------------
    /** Slot under the finger; when the (enlarged) touch zones overlap the nearest centre wins. */
    fun slotAt(p: Offset): Int {
        var bestSlot = -1
        var bestD = Float.MAX_VALUE
        for (i in 0 until 3) {
            if (pieces[i] == null) continue
            val r = slotRects[i].inflate(14f)
            if (!r.contains(p)) continue
            val d = hypot(p.x - r.center.x, p.y - r.center.y)
            if (d < bestD) {
                bestD = d
                bestSlot = i
            }
        }
        return bestSlot
    }

    fun startDrag(slot: Int, pos: Offset): Boolean {
        if (!inputEnabled || dragSlot >= 0) return false
        val p = pieces[slot] ?: return false
        val sr = slotRects[slot]
        ret = null
        dragR = Int.MIN_VALUE
        dragC = Int.MIN_VALUE
        dragSlot = slot
        dragFromK = if (cell > 0f) trayCellFor(p, sr.width, sr.height) / cell else 0.6f
        dragCenter = sr.center
        dragBorn = nowMs()
        lastTick = dragBorn
        hasFx = true
        sound.pick()
        moveDrag(pos)
        return true
    }

    /** Size of the dragged piece relative to a board cell: grows from tray size with a soft overshoot. */
    fun dragScale(): Float {
        val f = ((now - dragBorn) / 150f).coerceIn(0f, 1f)
        val u = f - 1f
        val c1 = 1.70158f
        val e = 1f + (c1 + 1f) * u * u * u + c1 * u * u
        return dragFromK + (1f - dragFromK) * e
    }

    fun moveDrag(pos: Offset) {
        val slot = dragSlot
        if (slot < 0) return
        val p = pieces[slot] ?: return
        val w = p.shape.w * cell
        val h = p.shape.h * cell
        dragTarget = Offset(pos.x, pos.y - h / 2f - cell * 1.5f)
        val x = dragTarget.x - w / 2f
        val y = dragTarget.y - h / 2f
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
        if (dragNear) sound.bad()
        if (p != null) {
            val sr = slotRects[slot]
            ret = Ret(
                slot, dragCenter, dragScale(),
                sr.center, trayCellFor(p, sr.width, sr.height) / max(cell, 1f), p, nowMs()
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
        hasFx = true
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
            spawnClearFx(nb, l.cells, k, start)
            shakeBorn = start
            shakeK = k
            if (k >= 3) {
                flashBorn = start + 120L
                flashStrength = min(0.7f, k * 0.14f)
            }
            if (combo > 1) rings.add(Ring(start + 120L, comboColor(combo)))

            // sound is delayed so the pop lands exactly when the blocks burst
            val lc = l.count
            val cb = combo
            scope.launch {
                delay(110)
                sound.clear(lc, cb)
            }

            val comboWords = listOf("NICE!", "GREAT!", "AMAZING!", "INCREDIBLE!", "LEGENDARY!")
            val head = when {
                lc >= 4 -> "MEGA CLEAR!"
                lc == 3 -> "TRIPLE!"
                lc == 2 -> "DOUBLE!"
                combo > 1 -> comboWords[(combo - 2).coerceIn(0, 4)]
                else -> "LINE CLEAR!"
            }
            floats.add(FloatText(head, levelColor(k), 24f + k * 4f, 0.24f, start))
            if (combo > 1) {
                floats.add(FloatText("COMBO ×$combo", comboColor(combo), 20f + min(combo, 5) * 2f, 0.38f, start))
            }
            hasFx = true
            val cleared = Engine.cleared(nb, l)
            scope.launch {
                delay(560)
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
            if (score > bestAtStart) newBest = true
            prefs.edit().putInt("best", best).apply()
        }
        floats.add(FloatText("+$n", Color.White, 20f + k * 2f, 0.58f, nowMs()))
        hasFx = true
    }

    private fun levelColor(k: Int): Color = listOf(
        Color.White, Color(0xFFFDE047), Color(0xFFFB923C), Color(0xFFF472B6), Color(0xFFC084FC)
    )[(k - 1).coerceIn(0, 4)]

    private fun comboColor(c: Int): Color = listOf(
        Color(0xFFFDE047), Color(0xFFFB923C), Color(0xFFF472B6), Color(0xFFC084FC)
    )[(c - 2).coerceIn(0, 3)]

    private fun spawnClearFx(b: IntArray, cells: Set<Int>, k: Int, start: Long) {
        val sc = cell / 50f
        val per = min(2 + k * 2, max(2, 150 / max(1, cells.size)))
        val life = 480L + k * 90L
        for (i in cells) {
            val r = i / N
            val c = i % N
            val cx = pad + (c + 0.5f) * cell
            val cy = pad + (r + 0.5f) * cell
            val col = colorOf(b[i])
            val born = start + ((i % N) + (i / N)) * 8L + 130L   // when this block reaches its burst
            for (n in 0 until per) {
                val a = rnd.nextFloat() * 2f * PI.toFloat()
                val dist = (34f + k * 20f + rnd.nextFloat() * 44f) * sc
                val vx = cos(a) * dist / life
                val vy = sin(a) * dist / life
                val size = (5f + rnd.nextFloat() * (3f + k * 2f)) * sc
                val kind = n % 3
                val pc = if (kind == 2) lerp(col, Color.White, 0.55f) else col
                particles.add(
                    Particle(cx, cy, vx, vy, pc, size, born, life, kind, rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 0.6f)
                )
            }
        }
    }

    // ---------------- per-frame ----------------
    fun tick(t: Long) {
        now = t
        if (dragSlot >= 0) {
            val dt = (t - lastTick).coerceIn(1L, 50L).toFloat()
            val a = 1f - exp(-dt / 24f)
            dragCenter = dragCenter + (dragTarget - dragCenter) * a
        }
        lastTick = t
        particles.removeAll { t - it.born > it.life }
        rings.removeAll { t - it.born > 700L }
        floats.removeAll { t - it.born > 1000L }
        pop.entries.removeAll { t - it.value > 300L }
        val r = ret
        if (r != null && t - r.born > 180L) ret = null
        hasFx = dragSlot >= 0 || particles.isNotEmpty() || rings.isNotEmpty() || floats.isNotEmpty() ||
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
