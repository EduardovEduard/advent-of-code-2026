package day09

import common.runDay

data class Point(val row: Int, val col: Int)

enum class Dir {
    LEFT,
    RIGHT,
    UP,
    DOWN;

    fun step(p: Point): Point = when (this) {
        LEFT -> Point(p.row, p.col - 1)
        RIGHT -> Point(p.row, p.col + 1)
        UP -> Point(p.row - 1, p.col)
        DOWN -> Point(p.row + 1, p.col)
    }

    fun reverse(): Dir = when(this) {
        LEFT -> RIGHT
        RIGHT -> LEFT
        UP -> DOWN
        DOWN -> UP
    }
}

enum class Cell(val ch: Char, val openTo: Set<Dir>, val ttp: Long) {
    OBSTRUCTION('#', setOf(), -1L),
    DAMAGED('.', Dir.entries.toSet(), -1L),
    VERTICAL('|', setOf(Dir.DOWN, Dir.UP), 2L),
    HORIZONTAL('-', setOf(Dir.LEFT, Dir.RIGHT), 3L),
    TOP_LEFT('F', setOf(Dir.RIGHT, Dir.DOWN), 5L),
    TOP_RIGHT('7', setOf(Dir.LEFT, Dir.DOWN), 7L),
    BOTTOM_LEFT('L', setOf(Dir.RIGHT, Dir.UP), 11L),
    BOTTOM_RIGHT('J', setOf(Dir.LEFT, Dir.UP), 13L);

    fun isOpenTo(dir: Dir) = openTo.contains(dir)

    companion object {
        fun fromDirs(dirs: Set<Dir>): Cell? = Cell.entries.firstOrNull { it.openTo == dirs }
    }
}

class Board(val grid: ArrayList<ArrayList<Cell>>) {
    val rows = grid.size
    val cols = grid[0].size

    fun vacantDirections(p: Point, onlyDamaged: Boolean = false): Set<Dir> {
        val directions = listOf(Dir.DOWN, Dir.UP, Dir.LEFT, Dir.RIGHT)
        val knownCellDirections = hashSetOf<Dir>()
        val damagedCellDirections = hashSetOf<Dir>()
        val candidates = directions.forEach { dir ->
            val step = dir.step(p)
            if (!inside(step)) {
                return@forEach
            }
            val cell = at(step)
            if (!cell.isOpenTo(dir.reverse())) {
                return@forEach
            }
            if (cell == Cell.DAMAGED) {
                damagedCellDirections.add(dir)
            } else {
                knownCellDirections.add(dir)
            }
        }
        if (knownCellDirections.size == 2) {
            return knownCellDirections
        }
        return knownCellDirections.union(damagedCellDirections)
    }

    fun at(p: Point): Cell = grid[p.row][p.col]

    fun set(p: Point, cell: Cell) {
        if (at(p) != Cell.DAMAGED) {
            throw IllegalStateException("cell at $p is already set to ${at(p)}")
        }
        grid[p.row][p.col] = cell
    }

    private fun inside(p: Point) = p.row >= 0 && p.col >= 0 && p.row < rows && p.col < cols

    override fun toString(): String {
        return grid.joinToString("\n") { line ->
            line.joinToString("") { it.ch.toString() }
        }
    }
}

fun parse(input: String): Board {
    val grid = ArrayList(input.lines().map { line ->
        ArrayList(line.map { ch ->
            Cell.entries.first { it.ch == ch }
        })
    })
    return Board(grid)
}

fun iterateBoard(board: Board) {
    var changed = 0
    var iteration = 0
    do {
        println("Iteration #$iteration")
        println(board)

        changed = 0

        for (i in 0 until board.rows) {
            for (j in 0 until board.cols) {
                val p = Point(i, j)
                val cell = board.at(p)

                if (cell != Cell.DAMAGED) {
                    continue
                }

                val dirs = board.vacantDirections(p)
                if (dirs.size == 2) {
                    Cell.fromDirs(dirs)?.let { restoredCell ->
                        board.set(p, restoredCell)
                        changed++
                    }
                }
            }
        }

        iteration++
    } while (changed > 0)

    println("Finished!")
    println(board)
}

fun calculate(board: Board): Long {
    var total = 0L
    for (i in 0 until board.rows) {
        for (j in 0 until board.cols) {
            val p = Point(i, j)
            val ttp = board.at(p).ttp
            if (ttp < 0) {
                continue
            }
            total += ttp * (1 + i + 1000 * j)
        }
    }
    return total
}


fun solve(input: String): Any {
    val board = parse(input)
    iterateBoard(board)
    return calculate(board)
}

fun solve_followup(input: String): Any {
    return 0
}

fun main() = runDay(9, ::solve, ::solve_followup)
