package day09

import common.runDay

private class UnionFind(size: Int) {
    private val parent = IntArray(size) { it }
    val rank = IntArray(size) { 1 }

    fun find(cell: Int): Int {
        var root = cell
        while (parent[root] != root) {
            parent[root] = parent[parent[root]]
            root = parent[root]
        }
        return root
    }

    fun union(a: Int, b: Int) {
        val larger = if (rank[a] >= rank[b]) a else b
        val smaller = if (larger == a) b else a
        parent[smaller] = larger
        rank[larger] += rank[smaller]
    }
}

private data class Point(val row: Int, val col: Int)

private data class Edge(val from: Int, val to: Int, val dir: Dir)

private enum class Dir {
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

private enum class Cell(val ch: Char, val openTo: Set<Dir>, val ttp: Long) {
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

private class Board(val grid: ArrayList<ArrayList<Cell>>) {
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

    fun inside(p: Point) = p.row >= 0 && p.col >= 0 && p.row < rows && p.col < cols

    override fun toString(): String {
        return grid.joinToString("\n") { line ->
            line.joinToString("") { it.ch.toString() }
        }
    }
}

private fun parse(input: String): Board {
    val grid = ArrayList(input.lines().map { line ->
        ArrayList(line.map { ch ->
            Cell.entries.first { it.ch == ch }
        })
    })
    return Board(grid)
}

private fun iterateBoard(board: Board) {
    var changed = 0
    do {
        changed = 0
        (0 until board.rows * board.cols).forEach {
            val p = Point(it / board.cols, it % board.cols)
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
    } while (changed > 0)
}

private fun calculate(board: Board): Long {
    return (0 until board.rows * board.cols).sumOf {
        val i = it / board.cols
        val j = it % board.cols
        val p = Point(i, j)
        board.at(p).ttp.takeIf { it > 0 }?.let {
            it * (1 + i + 1000 * j)
        } ?: 0
    }
}


fun solve(input: String): Any {
    val board = parse(input)
    iterateBoard(board)
    return calculate(board)
}

fun solve_followup(input: String): Long {
    val board = parse(input)
    val n = board.rows * board.cols
    val traceIndices = (0 until n).filter {
        val p = Point(it / board.cols, it % board.cols)
        board.at(p) != Cell.OBSTRUCTION
    }
    val shapes = Cell.entries.filter { it.openTo.size == 2 }
    val possibleCells = Array(n) { mutableListOf<Cell>() }
    val edges = mutableListOf<Edge>()

    for (traceIdx in traceIndices) {
        val p = Point(traceIdx / board.cols, traceIdx % board.cols)
        val cell = board.at(p)
        val available = Dir.entries.filter { dir ->
            val neighbor = dir.step(p)
            board.inside(neighbor) && board.at(neighbor) != Cell.OBSTRUCTION
        }
        val candidates = if (cell == Cell.DAMAGED) shapes else listOf(cell)
        possibleCells[traceIdx].addAll(candidates.filter {
            available.containsAll(it.openTo)
        })
        check(possibleCells[traceIdx].isNotEmpty()) { "No valid shapes at $p" }

        for (dir in available) {
            if (dir == Dir.RIGHT || dir == Dir.DOWN) {
                val neighbor = dir.step(p)
                edges.add(Edge(traceIdx, neighbor.row * board.cols + neighbor.col, dir))
            }
        }
    }

    fun restrict(cell: Int, dir: Dir, open: Boolean): Boolean {
        val candidates = possibleCells[cell]
        val changed = candidates.removeAll { it.isOpenTo(dir) != open }
        check(candidates.isNotEmpty()) {
            "No valid shapes at ${Point(cell / board.cols, cell % board.cols)}"
        }
        return changed
    }

    val uf = UnionFind(n)
    val processedForced = mutableSetOf<Edge>()
    var closedLoop = false
    var removedEdge: Boolean
    do {
        var narrowed: Boolean
        do {
            narrowed = false
            for ((from, to, dir) in edges) {
                val reverse = dir.reverse()
                val fromOpen = possibleCells[from].first().isOpenTo(dir)
                if (possibleCells[from].all { it.isOpenTo(dir) == fromOpen } && restrict(to, reverse, fromOpen)) {
                    narrowed = true
                }
                val toOpen = possibleCells[to].first().isOpenTo(reverse)
                if (possibleCells[to].all { it.isOpenTo(reverse) == toOpen } && restrict(from, dir, toOpen)) {
                    narrowed = true
                }
            }
        } while (narrowed)

        for (edge in edges) {
            if (!possibleCells[edge.from].all { it.isOpenTo(edge.dir) } || !processedForced.add(edge)) continue
            val a = uf.find(edge.from)
            val b = uf.find(edge.to)
            if (a == b) {
                check(uf.rank[a] == traceIndices.size) { "Forced edge closes a premature loop: $edge" }
                closedLoop = true
            } else {
                uf.union(a, b)
            }
        }

        removedEdge = false
        for ((from, to, dir) in edges) {
            val candidates = possibleCells[from]
            if (candidates.none { it.isOpenTo(dir) } || candidates.all { it.isOpenTo(dir) }) {
                continue
            }
            val root = uf.find(from)
            if (root == uf.find(to) && uf.rank[root] < traceIndices.size) {
                restrict(from, dir, false)
                restrict(to, dir.reverse(), false)
                removedEdge = true
            }
        }
    } while (removedEdge)

    val unresolved = traceIndices.count { possibleCells[it].size > 1 }
    check(unresolved == 0) { "Propagation stalled with $unresolved unresolved traces" }
    check(closedLoop) { "The repaired board must form one closed loop" }
    for (cell in traceIndices) {
        val point = Point(cell / board.cols, cell % board.cols)
        if (board.at(point) == Cell.DAMAGED) board.set(point, possibleCells[cell].single())
    }
    return calculate(board)
}

fun main() = runDay(9, ::solve, ::solve_followup)
