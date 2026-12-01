package day01

import common.runDay

fun solve(input: String): Any {
    val counter = input.lines().groupBy { it }.mapValues { it.key to it.value.size }
    return counter.values.sortedByDescending { it.second }
        .map { it.first.toInt() }
        .take(3).fold(1, Int::times)
}

fun solve_followup(input: String): Any {
    val counter = input.lines().groupBy { it }.mapValues { it.key to it.value.size }
    val nums = counter.values.sortedByDescending { it.second }
        .map { it.first.toInt() }
    return nums.takeLast(3).fold(1, Int::times)
}

fun main() = runDay(1, ::solve, ::solve_followup)
