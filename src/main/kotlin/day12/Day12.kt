package day12

import common.runDay
import java.util.PriorityQueue
import kotlin.String
import kotlin.collections.getValue

private enum class Cell(val char: Char) {
    EMPTY('.'),
    WALL('#');

    companion object {
        fun fromChar(c: Char) = Cell.entries.first { it.char == c }
    }
}

private data class Mundane(val cells: List<List<Cell>>, val doorways: Map<Dir, Point>) {
    fun isInside(p: Point) = p.row >= 0 && p.col >= 0 && p.row < cells.size && p.col < cells[0].size

    fun at(p: Point): Cell = cells[p.row][p.col]
}

private data class Room(val recursive: List<String>, val mundane: Mundane)

private val roomHeader = Regex("""Room "(.)":""")

private enum class Dir(val idx: Int) {
    LEFT(0),
    RIGHT(4),
    UP(8),
    DOWN(12);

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

private data class Point(val row: Int, val col: Int)

private class DistanceTable {
    val distances = LongArray(16) { -1 }

    companion object {
        fun ofRoom(room: Room): DistanceTable {
            return DistanceTable().apply {
                fillDist(Dir.LEFT, room.mundane)
                fillDist(Dir.RIGHT, room.mundane)
                fillDist(Dir.DOWN, room.mundane)
                fillDist(Dir.UP, room.mundane)
            }
        }
    }

    override fun toString(): String {
        return buildString {
            Dir.entries.forEach { d1 ->
                Dir.entries.forEach { d2 ->
                    append("${d1.name} -> ${d2.name}: ${distances[d1.idx + d2.idx / 4]}\n")
                }
            }
        }
    }

    fun dist(from: Dir, to: Dir) = distances[from.idx + to.idx / 4]

    private fun fillDist(from: Dir, room: Mundane) {
        val q = ArrayDeque<Pair<Point, Long>>()
        val seen = hashSetOf<Point>()
        q.add(room.doorways.getValue(from) to 0)

        while (q.isNotEmpty()) {
            val (p, dist) = q.removeFirst()
            if (p in seen) {
                continue
            }
            seen.add(p)
            for ((dir, doorway) in room.doorways) {
                if (doorway == p) distances[from.idx + dir.idx / 4] = dist
            }
            Dir.entries.forEach { d ->
                val next = d.step(p)
                if (room.isInside(next) && room.at(next) == Cell.EMPTY && next !in seen) {
                    q.add(next to dist + 1)
                }
            }
        }
    }
}

private fun parse(input: String): Map<Char, Room> {
    val lines = input.lineSequence().filterNot { it.isBlank() }.iterator()
    val rooms = mutableMapOf<Char, Room>()

    fun readSquare(): List<String> {
        val first = lines.next()
        return listOf(first) + List(first.length - 1) { lines.next() }
    }

    while (lines.hasNext()) {
        val header = lines.next()
        val match = roomHeader.matchEntire(header)!!
        val name = match.groupValues[1].single()
        val recursive = readSquare()
        val mundane = readSquare()
        val mundaneCells = mundane.map { row ->
            row.map(Cell::fromChar)
        }

        val bottom = mundaneCells.lastIndex
        val right = mundaneCells.first().lastIndex
        val rows = mundaneCells.indices
        val cols = mundaneCells.first().indices

        val doorways = mapOf(
            Dir.LEFT to Point(rows.first { mundaneCells[it][0] == Cell.EMPTY }, 0),
            Dir.UP to Point(0, cols.first { mundaneCells[0][it] == Cell.EMPTY }),
            Dir.RIGHT to Point(rows.first { mundaneCells[it][right] == Cell.EMPTY }, right),
            Dir.DOWN to Point(bottom, cols.first { mundaneCells[bottom][it] == Cell.EMPTY })
        )

        rooms[name] = Room(recursive, Mundane(mundaneCells, doorways))
    }

    return rooms
}

private data class Node(val row: Int, val col: Int, val dir: Dir) {
    fun onBoundary(size: Int) = when (dir) {
        Dir.LEFT -> col == 0
        Dir.RIGHT -> col == size - 1
        Dir.UP -> row == 0
        Dir.DOWN -> row == size - 1
    }

    fun shifted(rowOffset: Int, colOffset: Int) = Node(row + rowOffset, col + colOffset, dir)
}

private data class Block(val size: Int, val graph: Map<Node, List<Pair<Node, Long>>>) {
    val doorways = graph.keys.filter { it.onBoundary(size) }
}

private fun mundaneBlock(room: Room): Block {
    val distances = DistanceTable.ofRoom(room)
    val doors = room.mundane.doorways.mapValues {
        (dir, point) -> Node(point.row, point.col, dir)
    }
    val graph = doors.values.associateWith { from ->
        doors.values.mapNotNull { to ->
            val cost = distances.dist(from.dir, to.dir)
            (to to cost).takeIf { from != to && cost >= 0 }
        }
    }
    return Block(room.mundane.cells.size, graph)
}

private fun expandGraph(grid: List<String>, blocks: Map<Char, Block>): Block {
    val childSize = blocks.getValue(grid[0][0]).size
    val size = grid.size * childSize
    val graph = hashMapOf<Node, MutableList<Pair<Node, Long>>>()
    val neighboringDoors = mutableListOf<Node>()

    grid.forEachIndexed { rowIdx, row ->
        row.forEachIndexed { colIdx, ch ->
            val block = blocks.getValue(ch)
            val rowOffset = rowIdx * childSize
            val colOffset = colIdx * childSize

            for ((node, neighbors) in block.graph) {
                graph[node.shifted(rowOffset, colOffset)] = neighbors.mapTo(ArrayList(neighbors.size)) { (next, cost) ->
                    next.shifted(rowOffset, colOffset) to cost
                }
            }
            for (door in block.doorways) {
                if (door.dir == Dir.RIGHT || door.dir == Dir.DOWN) {
                    neighboringDoors.add(door.shifted(rowOffset, colOffset))
                }
            }
        }
    }

    for (from in neighboringDoors) {
        val next = from.dir.step(Point(from.row, from.col))
        val to = Node(next.row, next.col, from.dir.reverse())
        val neighbors = graph[to] ?: continue
        graph.getValue(from).add(to to 1L)
        neighbors.add(from to 1L)
    }
    return Block(size, graph)
}

private fun compact(block: Block): Block {
    val distances = buildMap {
        for (start in block.doorways) {
            val routes = shortest_path(block, listOf(start)).mapNotNull { (end, distance) ->
                if (end != start && end.onBoundary(block.size)) end to distance else null
            }
            if (routes.isNotEmpty()) put(start, routes)
        }
    }
    return Block(block.size, distances)
}

fun solve(input: String): Long = solve(input, expansions = 8)

fun solve(input: String, expansions: Int): Long {
    val rooms = parse(input)
    var blocks = rooms.mapValues { (_, room) ->
        mundaneBlock(room)
    }

    repeat(expansions) {
        blocks = rooms.mapValues { (_, room) ->
            compact(expandGraph(room.recursive, blocks))
        }
    }

    val workshop = expandGraph(rooms.getValue('T').recursive, blocks)
    return shortest_path(workshop)
}

private fun shortest_path(block: Block): Long {
    val starts = block.doorways.filter { it.dir == Dir.LEFT }
    val finishes = block.doorways.filter { it.dir == Dir.RIGHT }.toSet()
    val distances = shortest_path(block, starts) { it in finishes }
    return finishes.firstNotNullOfOrNull { distances[it] } ?: error("WTF!")
}

private fun shortest_path(
    block: Block,
    starts: List<Node>,
    isFinal: (Node) -> Boolean = { false }
): Map<Node, Long> {
    val q = PriorityQueue<Pair<Node, Long>>(Comparator.comparing { it.second })
    val dist = hashMapOf<Node, Long>()
    starts.forEach { q.add(it to 0L) }
    while (q.isNotEmpty()) {
        val (node, d) = q.poll()
        if (node in dist && dist.getValue(node) <= d) {
            continue
        }
        dist[node] = d
        if (isFinal(node)) break
        block.graph[node]?.forEach { child ->
            if (child.first !in dist || dist.getValue(child.first) >= d + child.second) {
                q.add(child.first to d + child.second)
            }
        }
    }
    return dist
}

fun solve_followup(input: String): Any {
    return 0
}

fun main() = runDay(12, ::solve, ::solve_followup)
