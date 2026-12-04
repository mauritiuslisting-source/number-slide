package com.eb.numberslide

import kotlin.random.Random

/**
 * Immutable sliding-puzzle board. Tiles are stored row by row; 0 is the empty cell.
 * The solved state is 1, 2, ..., n*n-1, 0.
 */
data class Board(val size: Int, val tiles: List<Int>) {

    init {
        require(size >= 2) { "size must be at least 2" }
        require(tiles.size == size * size) { "expected ${size * size} tiles" }
    }

    val blankIndex: Int get() = tiles.indexOf(0)

    val isSolved: Boolean
        get() = tiles.indices.all { i -> tiles[i] == if (i == tiles.lastIndex) 0 else i + 1 }

    fun row(index: Int) = index / size
    fun col(index: Int) = index % size

    /** True if tapping the cell at [index] would slide one or more tiles. */
    fun canMove(index: Int): Boolean {
        val b = blankIndex
        return index != b && (row(index) == row(b) || col(index) == col(b))
    }

    /**
     * Slides every tile between [index] and the blank one step toward the blank.
     * Returns the new board and how many tiles moved (0 if the tap was not in line with the blank).
     */
    fun slide(index: Int): Pair<Board, Int> {
        if (!canMove(index)) return this to 0
        val b = blankIndex
        val step = when {
            row(index) == row(b) -> if (index < b) -1 else 1
            else -> if (index < b) -size else size
        }
        val next = tiles.toMutableList()
        var cur = b
        var moved = 0
        while (cur != index) {
            next[cur] = next[cur + step]
            cur += step
            moved++
        }
        next[index] = 0
        return Board(size, next) to moved
    }

    /**
     * Swipe support: a swipe in [dir] moves the tile next to the blank (on the opposite side)
     * into the blank. Returns the index of that tile, or null if there is none.
     */
    fun tileForSwipe(dir: Direction): Int? {
        val b = blankIndex
        val r = row(b)
        val c = col(b)
        return when (dir) {
            Direction.Left -> if (c < size - 1) b + 1 else null
            Direction.Right -> if (c > 0) b - 1 else null
            Direction.Up -> if (r < size - 1) b + size else null
            Direction.Down -> if (r > 0) b - size else null
        }
    }

    companion object {
        fun solved(size: Int) = Board(size, List(size * size) { i -> if (i == size * size - 1) 0 else i + 1 })

        /** A uniformly random solvable, unsolved arrangement. */
        fun shuffled(size: Int, random: Random = Random.Default): Board {
            while (true) {
                val b = Board(size, (0 until size * size).shuffled(random))
                if (b.isSolvable() && !b.isSolved) return b
            }
        }
    }

    /**
     * Standard solvability test. Odd width: inversion count must be even.
     * Even width: (inversions + blank row counted from the bottom, 1-based) must be odd.
     */
    fun isSolvable(): Boolean {
        val values = tiles.filter { it != 0 }
        var inversions = 0
        for (i in values.indices) for (j in i + 1 until values.size) if (values[i] > values[j]) inversions++
        return if (size % 2 == 1) {
            inversions % 2 == 0
        } else {
            val blankRowFromBottom = size - row(blankIndex)
            (inversions + blankRowFromBottom) % 2 == 1
        }
    }
}

enum class Direction { Left, Right, Up, Down }
