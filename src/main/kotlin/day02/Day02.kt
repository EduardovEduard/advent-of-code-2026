package day02

import common.runDay

val waypoints = "roygbv"

private fun distances(): HashMap<Char, HashMap<Char, Int>> {
    val distances = HashMap<Char, HashMap<Char, Int>>()
    waypoints.forEachIndexed { i, ch1 ->
        waypoints.forEachIndexed { j, ch2 ->
            val map = distances.getOrPut(ch1) { HashMap() }
            val dist = (j - i).mod(waypoints.length)
            map[ch2] = if (dist == 0) waypoints.length else dist
        }
    }
    return distances
}

fun solve(input: String): Any {
    val distances = distances()
    return input.fold('r' to 0,  { acc, ch ->
        val (pos, dist) = acc
        ch to dist + distances.getValue(pos)
            .getValue(ch)
    }).second
}

fun solve_followup(input: String): Any {
    val distances = distances()
    val counter = HashMap<Char, Int>()
    input.forEach { ch ->
        counter.compute(ch) { k, v ->
            if (v == null) 1 else v + 1
        }
    }
    var pos = 'r'
    var result = 0
    while (counter.isNotEmpty()) {
        val dest = counter.keys.maxBy { dest ->
            distances.getValue(pos)
                .getValue(dest)
        }
        counter[dest] = counter.getValue(dest) - 1
        if (counter.getValue(dest) == 0) {
            counter.remove(dest)
        }
        result += distances.getValue(pos)
            .getValue(dest)
        pos = dest
    }
    return result
}

fun main() = runDay(2, ::solve, ::solve_followup)
