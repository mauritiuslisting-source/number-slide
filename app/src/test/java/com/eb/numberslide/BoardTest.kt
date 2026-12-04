package com.eb.numberslide

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BoardTest {

    @Test fun solvedBoardIsSolved() {
        for (n in 3..5) assertTrue(Board.solved(n).isSolved)
    }

    @Test fun shuffledBoardsAreSolvableAndUnsolved() {
        val rnd = Random(42)
        for (n in 3..5) repeat(200) {
            val b = Board.shuffled(n, rnd)
            assertTrue(b.isSolvable())
            assertFalse(b.isSolved)
        }
    }

    @Test fun classicUnsolvable15() {
        // 14 and 15 swapped: the famous impossible position.
        val tiles = (1..13).toList() + listOf(15, 14, 0)
        assertFalse(Board(4, tiles).isSolvable())
    }

    @Test fun randomWalkFromSolvedStaysSolvable() {
        val rnd = Random(7)
        for (n in 3..5) {
            var b = Board.solved(n)
            repeat(500) {
                val dir = Direction.entries[rnd.nextInt(4)]
                b.tileForSwipe(dir)?.let { b = b.slide(it).first }
                assertTrue(b.isSolvable())
            }
        }
    }

    @Test fun slideMovesWholeRow() {
        // 1 2 3 / 4 5 6 / 7 8 _ ; tap 7 slides 7 and 8 right.
        val (b, moved) = Board.solved(3).slide(6)
        assertEquals(2, moved)
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 0, 7, 8), b.tiles)
    }

    @Test fun slideMovesWholeColumn() {
        val (b, moved) = Board.solved(3).slide(2)
        assertEquals(2, moved)
        assertEquals(listOf(1, 2, 0, 4, 5, 3, 7, 8, 6), b.tiles)
    }

    @Test fun tapOffLineDoesNothing() {
        val (b, moved) = Board.solved(3).slide(0)
        assertEquals(0, moved)
        assertEquals(Board.solved(3), b)
    }

    @Test fun swipeDirections() {
        val b = Board.solved(3) // blank at bottom-right
        assertNull(b.tileForSwipe(Direction.Left))
        assertNull(b.tileForSwipe(Direction.Up))
        assertEquals(7, b.tileForSwipe(Direction.Right))
        assertEquals(5, b.tileForSwipe(Direction.Down))
    }
}
