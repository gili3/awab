package com.blockpuzzle.game

import kotlin.math.exp
import kotlin.random.Random

class Lines(val count: Int, val cells: Set<Int>)

/** Pure game rules: no Android/Compose dependencies, fully unit-testable. */
object Engine {

    fun fits(b: IntArray, s: PieceShape, r: Int, c: Int): Boolean {
        if (r < 0 || c < 0 || r + s.h > N || c + s.w > N) return false
        for (cell in s.cells) {
            if (b[(r + cell.y) * N + c + cell.x] != 0) return false
        }
        return true
    }

    fun canAny(b: IntArray, s: PieceShape): Boolean {
        for (r in 0..(N - s.h)) {
            for (c in 0..(N - s.w)) {
                if (fits(b, s, r, c)) return true
            }
        }
        return false
    }

    fun lines(b: IntArray): Lines {
        val cells = HashSet<Int>()
        var n = 0
        for (i in 0 until N) {
            var row = true
            var col = true
            for (j in 0 until N) {
                if (b[i * N + j] == 0) row = false
                if (b[j * N + i] == 0) col = false
            }
            if (row) {
                n++
                for (j in 0 until N) cells.add(i * N + j)
            }
            if (col) {
                n++
                for (j in 0 until N) cells.add(j * N + i)
            }
        }
        return Lines(n, cells)
    }

    fun withPiece(b: IntArray, s: PieceShape, r: Int, c: Int, color: Int): IntArray {
        val nb = b.copyOf()
        for (cell in s.cells) nb[(r + cell.y) * N + c + cell.x] = color
        return nb
    }

    fun cleared(b: IntArray, l: Lines): IntArray {
        val nb = b.copyOf()
        for (i in l.cells) nb[i] = 0
        return nb
    }

    /** Can all given shapes be placed one after another (line clears simulated)? Bounded search. */
    fun solvable(b: IntArray, shapes: List<PieceShape>, budget: Int = 1500): Boolean {
        var bud = budget
        fun rec(t: IntArray, rem: List<PieceShape>): Boolean {
            if (rem.isEmpty()) return true
            if (bud-- <= 0) return true
            for (k in rem.indices) {
                val s = rem[k]
                val rest = rem.filterIndexed { j, _ -> j != k }
                for (r in 0..(N - s.h)) {
                    for (c in 0..(N - s.w)) {
                        if (!fits(t, s, r, c)) continue
                        val u = withPiece(t, s, r, c, 1)
                        val l = lines(u)
                        for (i in l.cells) u[i] = 0
                        if (rec(u, rest) || bud <= 0) return true
                    }
                }
            }
            return false
        }
        return rec(b, shapes)
    }

    /** Target piece size (in cells): small at the start, bigger with score, easier when the board is crowded. */
    fun targetSize(score: Int, filled: Int): Double {
        val base = 0.5 + 5.3 * minOf(1.0, score / 1500.0)
        val mercy = if (filled > 36) 1.6 else if (filled > 28) 0.8 else 0.0
        return maxOf(0.5, base - mercy)
    }

    fun pickShape(t: Double, rnd: Random): PieceShape {
        val all = Shapes.all
        val w = DoubleArray(all.size) {
            val x = all[it].size - t
            exp(-x * x / 3.0) + 0.04
        }
        var r = rnd.nextDouble() * w.sum()
        for (i in w.indices) {
            r -= w[i]
            if (r < 0) return all[i]
        }
        return all[0]
    }

    fun generate(b: IntArray, score: Int, rnd: Random): List<Piece> {
        val t = targetSize(score, b.count { it != 0 })
        repeat(30) {
            val c = List(3) { Piece(pickShape(t, rnd), rnd.nextInt(COLORS) + 1) }
            if (c.count { canAny(b, it.shape) } >= 2 && solvable(b, c.map { it.shape })) return c
        }
        val small = Shapes.all.filter { it.size <= 3 }
        val ok = small.filter { canAny(b, it) }
        val pool = if (ok.isEmpty()) small else ok
        return List(3) { Piece(pool[rnd.nextInt(pool.size)], rnd.nextInt(COLORS) + 1) }
    }

    fun points(placed: Int, lines: Int, combo: Int): Int =
        placed + lines * 10 + (if (lines > 1) lines * lines * 5 else 0) + (if (combo > 1) combo * 10 else 0)
}
