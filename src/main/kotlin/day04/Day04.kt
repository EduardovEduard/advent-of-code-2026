package day04

import common.runDay

fun solve(input: String): Any {
    val barcodes = input.split("\n")
    return barcodes.sumOf(::calculate)
}

fun calculate(barcode: String): Int {
    val n = barcode.length
    for (m in 1 until n) {
        if (check(m, barcode)) {
            return m
        }
    }
    return n
}

private fun check(m: Int, barcode: String): Boolean {
    val result = MutableList<Char?>(m) { null }
    barcode.forEachIndexed { index, ch ->
        if (ch == '?') {
            return@forEachIndexed
        }
        if (result[index % m] == null) {
            result[index % m] = ch
        } else if (result[index % m] != ch) {
            return false
        }
    }
    return true
}

fun solve_followup(input: String): Any {
    val barcode = input.split("\n")
        .joinToString("")
    return calculate(barcode)
}

fun main() = runDay(4, ::solve, ::solve_followup)
