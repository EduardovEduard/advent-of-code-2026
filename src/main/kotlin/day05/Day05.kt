package day05

import common.runDay

interface Button {
    fun apply(display: Long): Long
}

class NumButton(val num: Long) : Button {
    override fun apply(display: Long) = display * 10 + num
}

class MulButton(val num: Long) : Button {
    override fun apply(display: Long) = display * num
}

open class DivButton(val num: Long) : Button {
    override fun apply(display: Long) = display / num
}

class ReplaceButton(val from: Char, val to: Char) : Button {
    override fun apply(display: Long) = display
        .toString()
        .replace(from, to)
        .toLong()
}

class OctButton : Button {
    override fun apply(display: Long) = display.toString(8).toLong()
}

class BackspaceButton : DivButton(10)

class ButtonParser(val regex: Regex, val creator: (MatchResult) -> Button) {
    fun parse(input: String): Button? = regex.matchEntire(input)?.let(creator)
}

class ButtonGuard(val button: Button) : Button {
    override fun apply(display: Long): Long {
        val result = button.apply(display)
        if (result > 9999) {
            return display
        }
        return result
    }
}

fun parse(input: String): List<Button> {
    val buttonInputs = input.split(" ")
    val parsers = listOf(
        ButtonParser(Regex("^\\[(\\d)]$")) { NumButton(it.groups[1]!!.value.toLong())},
        ButtonParser(Regex("^\\[\\*(\\d)]$")) { MulButton(it.groups[1]!!.value.toLong())},
        ButtonParser(Regex("^\\[/(\\d)]$")) { DivButton(it.groups[1]!!.value.toLong()) },
        ButtonParser(Regex("^\\[(\\d)->(\\d)]$")) { ReplaceButton(it.groups[1]!!.value.first(), it.groups[2]!!.value.first()) },
        ButtonParser(Regex("^\\[oct]$")) { OctButton() },
        ButtonParser(Regex("^\\[bksp]$")) { BackspaceButton() },
    )
    return buttonInputs.map { button ->
        parsers.firstNotNullOf { it.parse(button) }
    }
}

fun dfs(display: Long, buttons: List<Button>, depth: Int, seen: HashSet<Long>) {
    if (depth >= 3) {
        seen.add(display)
        return
    }

    for (button in buttons) {
        dfs(button.apply(display), buttons, depth + 1, seen)
    }
}

fun solve(input: String): Any {
    val buttons = parse(input)
    val seen = HashSet<Long>()
    dfs(0, buttons, 0, seen)
    return seen.sum()
}

fun dfsFull(display: Long, buttons: List<Button>, seen: HashSet<Long>) {
    if (display in seen) {
        return
    }
    seen.add(display)
    for (button in buttons) {
        dfsFull(button.apply(display), buttons, seen)
    }
}

fun solve_followup(input: String): Any {
    val buttons = parse(input).map(::ButtonGuard)
    val seen = HashSet<Long>()
    dfsFull(0, buttons, seen)
    return seen.sum()
}

fun main() = runDay(5, ::solve, ::solve_followup)
