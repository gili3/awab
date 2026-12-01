package com.blockpuzzle.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EngineTest {
    @Test
    fun linesAreDetected() {
        val b = IntArray(N * N)
        for (c in 0 until N) b[3 * N + c] = 1
        for (r in 0 until N) b[r * N + 5] = 1
        val l = Engine.lines(b)
        assertEquals(2, l.count)
        assertEquals(15, l.cells.size)
    }

    @Test
    fun shapesAreParsed() {
        assertEquals(39, Shapes.all.size)
        assertTrue(Shapes.all.all { it.size > 0 && it.w > 0 && it.h > 0 })
    }

    @Test
    fun fitsRespectsBoundsAndOccupancy() {
        val b = IntArray(N * N)
        val domino = Shapes.all[1]
        assertTrue(Engine.fits(b, domino, 0, 0))
        assertTrue(!Engine.fits(b, domino, 0, N - 1))
        b[0] = 1
        assertTrue(!Engine.fits(b, domino, 0, 0))
    }

    @Test
    fun difficultyRisesWithScore() {
        fun avg(score: Int): Double {
            val rnd = Random(1)
            var s = 0
            var n = 0
            repeat(300) { Engine.generate(IntArray(N * N), score, rnd).forEach { s += it.shape.size; n++ } }
            return s.toDouble() / n
        }
        val a = avg(0)
        val b = avg(750)
        val c = avg(1500)
        assertTrue(a < b && b < c)
        assertTrue(a < 3.2)
    }

    @Test
    fun generatedSetsAreMostlySolvable() {
        val rnd = Random(5)
        var bad = 0
        repeat(100) {
            val b = IntArray(N * N) { if (rnd.nextFloat() < 0.4f) 1 else 0 }
            val set = Engine.generate(b, 1000, rnd)
            assertEquals(3, set.size)
            if (set.any { Engine.canAny(b, it.shape) } && !Engine.solvable(b, set.map { it.shape })) bad++
        }
        assertTrue("unsolvable sets: $bad", bad <= 5)
    }

    @Test
    fun scoring() {
        assertEquals(1, Engine.points(1, 0, 0))
        assertEquals(3 + 30 + 45, Engine.points(3, 3, 0))
        assertEquals(5 + 10 + 20, Engine.points(5, 1, 2))
    }
}
