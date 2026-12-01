package common

import java.io.File

fun readInput(day: Int, part: Int): String? {
    val file = File("src/main/kotlin/day%02d/input$part.txt".format(day))
    return if (file.exists()) file.readText().trimEnd('\n', '\r') else null
}

fun runDay(day: Int, solve: (String) -> Any?, solveFollowup: (String) -> Any?) {
    for ((part, fn) in listOf(1 to solve, 2 to solveFollowup)) {
        val input = readInput(day, part)
        if (input.isNullOrEmpty()) println("Day $day part $part: input$part.txt is missing or empty")
        else println("Day $day part $part: ${fn(input)}")
    }
}
