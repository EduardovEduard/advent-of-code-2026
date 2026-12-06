package day06

import common.runDay
import kotlin.math.sqrt

data class Grid(val inDegree: HashMap<Int, Int>, val graph: HashMap<Int, HashSet<Int>>)

data class Point(val x: Int, val y: Int) {
    fun allTransformations() = listOf(
        Point(x, y),
        Point(-x, y),
        Point(x, -y),
        Point(-x, -y),
        Point(y, x),
        Point(-y, x),
        Point(y, -x),
        Point(-y, -x),
    )
}

fun parse(input: String): Grid {
    val inDegree = hashMapOf<Int, Int>()
    val graph = hashMapOf<Int, HashSet<Int>>()

    for (line in input.lines()) {
        val (node, neighbours) = line.split("-")
        val parent = node.toInt()
        neighbours.split(",").map { it.toInt() }.forEach { neighbour ->
            graph.computeIfAbsent(parent) { HashSet() }
                .add(neighbour)
            graph.computeIfAbsent(neighbour) { HashSet() }
                .add(parent)
            inDegree.compute(neighbour) { _, v -> v?.plus(1) ?: 1 }
            inDegree.compute(parent) { _, v -> v?.plus(1) ?: 1 }
        }
    }

    return Grid(inDegree, graph)
}

fun findMiddle(grid: Grid): Int {
    val q = ArrayDeque<Int>()
    val minDegree = grid.inDegree.values.min()
    grid.inDegree.forEach { (k, deg) ->
        if (deg == minDegree) {
            q.add(k)
        }
    }
    while (grid.graph.size > 1) {
        val next = q.removeFirst()
        if (!grid.graph.containsKey(next)) {
            continue
        }
        val children = grid.graph.getValue(next)
        children.forEach { grid.graph.getValue(it).remove(next) }
        children.forEach { grid.inDegree.computeIfPresent(it) { _, v -> v - 1 } }
        grid.graph.remove(next)
        grid.inDegree.remove(next)

        children.forEach { q.add(it) }
    }
    return grid.graph.keys.first()
}

fun solve(input: String): Any {
    val grid = parse(input)
    println(grid)
    return findMiddle(grid)
}

fun distance(graph: Map<Int, Set<Int>>, from: Int, to: Int): Int {
    val q = ArrayDeque<Pair<Int, Int>>()
    q.add(from to 0)
    val seen = HashSet<Int>()
    while (q.isNotEmpty()) {
        val (next, d) = q.removeFirst()
        if (next in seen) {
            continue
        }
        if (next == to) {
            return d
        }
        seen.add(next)
        for (node in graph.getValue(next)) {
            q.add(node to d + 1)
        }
    }
    return -1
}

fun solve_followup(input: String): Any {
    val grid = parse(input)
    val squareSize = sqrt(grid.graph.size.toDouble()).toInt()
    if (squareSize * squareSize != grid.graph.size) {
        throw IllegalStateException("WTF! $squareSize, ${grid.graph.size}")
    }
    val corners = grid.inDegree.filter { it.value == 2 }.keys.toList()
    val cornerPairs = arrayListOf<Pair<Int, Int>>()
    for (i in 0 until corners.size) {
        for (j in i + 1 until corners.size) {
            cornerPairs.add(corners[i] to corners[j])
        }
    }
    val adjacentCorners = cornerPairs.asSequence().first {
        distance(grid.graph, it.first, it.second) == squareSize - 1
    }

    val reference = mapOf(
        1 to Point(30, 47),
        2 to Point(59, 29),
        3 to Point(35, 56)
    )
    val p1 = calculateRelativeCoordinates(1, grid.graph, adjacentCorners.first, adjacentCorners.second, squareSize)
    val p2 = calculateRelativeCoordinates(2, grid.graph, adjacentCorners.first, adjacentCorners.second, squareSize)
    val p3 = calculateRelativeCoordinates(3, grid.graph, adjacentCorners.first, adjacentCorners.second, squareSize)
    val p2026  = calculateRelativeCoordinates(2026, grid.graph, adjacentCorners.first, adjacentCorners.second, squareSize)

    val p1t = p1.allTransformations()
    val p2t = p2.allTransformations()
    val p3t = p3.allTransformations()
    val p7t = p2026.allTransformations()

    for (i in p1t.indices) {
        val translation = Point(reference.getValue(1).x - p1t[i].x, reference.getValue(1).y - p1t[i].y)
        val p2Translated = Point(p2t[i].x + translation.x, p2t[i].y + translation.y)
        val p3Translated = Point(p3t[i].x + translation.x, p3t[i].y + translation.y)

        if (p2Translated == reference.getValue(2) && p3Translated == reference.getValue(3)) {
            return Point(p7t[i].x + translation.x, p7t[i].y + translation.y)
        }
    }
    return Point(-1, -1)
}

fun calculateRelativeCoordinates(node: Int, graph: Map<Int, Set<Int>>, c1: Int, c2: Int, gridSize: Int): Point {
    val D1 = distance(graph, c1, node)
    val D2 = distance(graph, c2, node)
    /*
     * x + y = D1 (0, 0) corner
     * N - x + y = D2 (0, N) corner
     *
     * x = D1 - y
     * N - D1 + 2y = D2
     *
     * y = (D2 - N + d1) / 2
     * x = D1 - y
     */
    val y = (D2 - (gridSize - 1) + D1) / 2
    val x = D1 - y
    return Point(x, y)
}

fun main() = runDay(6, ::solve, ::solve_followup)
