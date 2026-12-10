package day10

import common.runDay
import java.util.EnumSet
import java.util.PriorityQueue
import kotlin.math.min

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

    fun reverse(): Dir = when (this) {
        LEFT -> RIGHT
        RIGHT -> LEFT
        UP -> DOWN
        DOWN -> UP
    }
}

private enum class Cell(val ch: Char) {
    CRYSTAL('#'),
    ROBOT('@'),
    EMPTY('.'),
    SHELTER('S')
}

private class Board(val grid: ArrayList<ArrayList<Cell>>) {
    val rows = grid.size
    val cols = grid[0].size

    val robotLocations: Set<Point> = findAll(Cell.ROBOT)
    val shelterLocations: Set<Point> = findAll(Cell.SHELTER)

    fun step(p: Point, dir: Dir): Point {
        val step = dir.step(p)
        if (!inside(step) || at(step) == Cell.CRYSTAL) {
            return p
        }
        return step
    }

    fun neighbours(p: Point, allowedTypes: Set<Cell> = EnumSet.of(Cell.EMPTY, Cell.SHELTER)): Set<Point> {
        return Dir.entries.mapNotNull { dir ->
            val p = dir.step(p)
            p.takeIf { inside(it) && (at(it) in allowedTypes) }
        }.toSet()
    }

    fun point(idx: Int) = Point(idx / cols, idx % cols)

    fun at(p: Point): Cell = grid[p.row][p.col]

    fun inside(p: Point) = p.row >= 0 && p.col >= 0 && p.row < rows && p.col < cols

    private fun findAll(cell: Cell): Set<Point> {
        return (0 until rows * cols).mapNotNull {
            val p = point(it)
            return@mapNotNull if (at(p) != cell) {
                null
            } else {
                p
            }
        }.toSet()
    }

    override fun toString(): String {
        return grid.joinToString("\n") { line ->
            line.joinToString("") { it.ch.toString() }
        }
    }
}

private fun parse(input: String): List<Board> {
    val grids = input.split("\n\n")
    return grids.map { grid ->
        Board(ArrayList(grid.lines().map { line ->
            ArrayList(line.map { ch ->
                Cell.entries.first { it.ch == ch }
            })
        }))
    }
}


private fun bfs(board: Board): Long {
    val result = ArrayList<Long>()
    val q = ArrayDeque<Pair<Point, Long>>()
    val origins = board.robotLocations
    origins.forEach { q.add(it to 0L) }

    val seen = HashSet(origins)
    while (q.isNotEmpty()) {
        val (p, d) = q.removeFirst()
        if (board.at(p) == Cell.SHELTER) {
            result.add(d)
            continue
        }
        val candidates = board.neighbours(p)
        candidates.forEach { candidate ->
            if (seen.add(candidate)) {
                q.add(candidate to d + 1)
            }
        }
    }
    check(result.size == origins.size) { "Sizes do not match: $result, $origins" }
    return result.sum()
}

fun solve(input: String): Any {
    val boards = parse(input)
    return boards.fold(1L) { acc, board ->
        acc * bfs(board)
    }
}

private fun buildDistanceMap(board: Board): Map<Point, Long> {
    val origins = board.shelterLocations
    val result = HashMap<Point, Long>()
    val q = ArrayDeque<Pair<Point, Long>>()
    origins.forEach { q.add(it to 0L) }

    val seen = HashSet(origins)
    while (q.isNotEmpty()) {
        val (p, d) = q.removeFirst()
        result[p] = d

        val allowedTypes = EnumSet.complementOf(EnumSet.of(Cell.CRYSTAL))
        val candidates = board.neighbours(p, allowedTypes)
        candidates.forEach { candidate ->
            if (seen.add(candidate)) {
                q.add(candidate to d + 1)
            }
        }
    }
    return result
}

private data class SearchState(val robots: Set<Point>, val distance: Long) {
    fun isFinal(board: Board) = board.shelterLocations == robots
}

private fun broadcast(board: Board): Long {
    val distanceMap = buildDistanceMap(board)
    val origins = board.robotLocations
    val initialState = SearchState(origins, 0)

    val stateDistances = HashMap<Set<Point>, Long>()
    val queue = PriorityQueue<SearchState>(Comparator.comparing { state ->
        state.distance + state.robots.maxOf(distanceMap::getValue)
    })
    queue.add(initialState)

    while (queue.isNotEmpty()) {
        val state = queue.remove()
        if (state.isFinal(board)) {
            return state.distance
        }

        if (state.robots in stateDistances && stateDistances.getValue(state.robots) < state.distance) {
            continue
        }
        stateDistances[state.robots] = state.distance

        val newStates = Dir.entries.map { dir ->
            val newLocations = state.robots.map { board.step(it, dir) }.toSet()
            SearchState(newLocations, state.distance + 1)
        }
        for (nextState in newStates) {
            val knownDistance = stateDistances[nextState.robots] ?: Long.MAX_VALUE
            if (nextState.distance < knownDistance) {
                stateDistances[nextState.robots] = nextState.distance
                queue.add(nextState)
            }
        }
    }

    throw IllegalStateException("No final state reached")
}

fun solve_followup(input: String): Any {
    val boards = parse(input)
    return boards.fold(1L) { acc, board ->
        acc * broadcast(board)
    }
}

fun main() = runDay(10, ::solve, ::solve_followup)
