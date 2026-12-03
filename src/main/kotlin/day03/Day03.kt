package day03

import common.runDay
import kotlin.math.max

enum class Cell {
    TREE,
    DIRT;
}

data class Grid(val rows: Int, val cols: Int, val cells: List<List<Cell>>)

fun readForest(input: String): Grid {
    val rows = input.split("\n")
    val cells = rows.map { row ->
        row.map { if (it == '.') Cell.DIRT else Cell.TREE }
    }
    return Grid(rows.size, rows[0].length, cells)
}

fun solve(input: String): Any {
    val forest = readForest(input)
    var result = 0
    for (i in 0..forest.rows) {
        for (j in 0..forest.cols) {
            result += check(j, i, forest.cells)
        }
    }
    return result
}

fun check(col: Int, row: Int, cells: List<List<Cell>>): Int {
    val (cols, rows) = cells.size to cells[0].size
    var size = 1
    var result = 0
    while (col + size < cols && row + size < rows) {
        val cells = listOf(
            cells[row][col],
            cells[row + size][col],
            cells[row][col + size],
            cells[row + size][col + size]
        )
        if (cells.all { it == Cell.TREE }) {
            result++
        }
        size++
    }
    return result
}

fun checkWithRotations(col: Int, row: Int, cells: List<List<Cell>>): Int {
    val (cols, rows) = cells.size to cells[0].size
    var size = 1
    var result = 0
    while (col + size < cols && row + size < rows) {
        for (i in 0..max(size - 1, 0)) {
            val cells = listOf(
                cells[row][col + i],
                cells[row + size - i][col],
                cells[row + i][col + size],
                cells[row + size][col + size - i]
            )
            if (cells.all { it == Cell.TREE }) {
                result++
            }
        }
        size++
    }
    return result
}

fun solve_followup(input: String): Any {
    val forest = readForest(input)
    var result = 0
    for (i in 0..forest.rows) {
        for (j in 0..forest.cols) {
            result += checkWithRotations(j, i, forest.cells)
        }
    }
    return result
}

fun main() = runDay(3, ::solve, ::solve_followup)
