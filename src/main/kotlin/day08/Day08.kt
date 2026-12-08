package day08

import common.runDay
import kotlin.math.ceil
import kotlin.math.sqrt

data class Instruction(
    val seed: String,
    val start: Long,
    val length: Long
)

fun parse(input: String): Instruction {
    val lines = input.lines()
    return Instruction(
        lines[0].split(" ").last(),
        lines[1].split(" ").last().toLong(),
        lines[2].split(" ").last().toLong(),
    )
}

fun solve(input: String): Any {
    val instruction = parse(input)
    val targetSize = (instruction.start + instruction.length).toInt()
    val builder = StringBuilder(targetSize)
    builder.append(instruction.seed)
    var step = 0
    while (builder.length < targetSize) {
        for (i in step * 2 downTo step) {
            builder.append(builder[i])
        }
        step++
    }
    return builder.substring(instruction.start.toInt() - 1, targetSize - 1)
}

fun reverse_lookup(seed: String, pos: Long): String {
    var index = pos
    val n = seed.length
    while (index > n) {
        val D = 1.0 - 8.0 * (n - index)
        val step = ceil((-1.0 + sqrt(D)) / 2).toLong()
        val prevSize = n + (step * (step - 1)) / 2
        val offset = index - prevSize - 1
        index = 2 * step - 1 - offset
    }
    return seed[index.toInt() - 1].toString()
}

fun solve_followup(input: String): Any {
    val instruction = parse(input)
    return (instruction.start until (instruction.start+instruction.length)).joinToString("") { position ->
        reverse_lookup(instruction.seed, position)
    }
}

fun main() = runDay(8, ::solve, ::solve_followup)
