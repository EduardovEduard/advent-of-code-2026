package day07

import common.runDay
import com.microsoft.z3.*
import java.math.BigInteger

data class Point(val x: Int, val y: Int)

sealed interface Instruction {
    val id: String

    data class Absolute(
        override val id: String,
        val x: Int,
        val y: Int,
    ) : Instruction

    data class Relative(
        override val id: String,
        val anchor: String,
        val dx: Int,
        val dy: Int,
    ) : Instruction

    data class Middle(
        override val id: String,
        val a: String,
        val b: String,
    ) : Instruction
}

sealed interface Loc {
    val x: Int
    val y: Int

    data class Absolute(override val x: Int, override val y: Int) : Loc

    class Relative(anchor: Loc, dx: Int, dy: Int) : Loc {
        override val x = anchor.x + dx
        override val y = anchor.y + dy
    }

    class Middle(a: Loc, b: Loc) : Loc {
        val diff = Point((a.x - b.x) / 2, (a.y - b.y) / 2)

        override val x = a.x - diff.x
        override val y = a.y - diff.y
    }
}

val absoluteRegex =
    Regex("""(\w+) is at (-?\d+),(-?\d+)""")

val relativeRegex =
    Regex("""(\w+) is ([+-]\d+),([+-]\d+) from (\w+)""")

val betweenRegex =
    Regex("""(\w+) is between (\w+) and (\w+)""")

fun parseInstruction(line: String): Instruction {
    absoluteRegex.matchEntire(line)?.let {
        val (id, x, y) = it.destructured
        return Instruction.Absolute(
            id, x.toInt(), y.toInt()
        )
    }

    relativeRegex.matchEntire(line)?.let {
        val (id, dx, dy, anchor) = it.destructured
        return Instruction.Relative(
            id, anchor, dx.toInt(), dy.toInt()
        )
    }

    betweenRegex.matchEntire(line)?.let {
        val (id, a, b) = it.destructured
        return Instruction.Middle(id, a, b)
    }

    error("WTF: $line")
}

fun parseInstructions(input: String): List<Instruction> =
    input.lines().map(::parseInstruction)

fun parseLoc(
    id: String,
    instructions: Map<String, Instruction>,
    cache: MutableMap<String, Loc>,
): Loc {
    cache[id]?.let { return it }

    val loc = when (val instruction = instructions.getValue(id)) {
        is Instruction.Absolute -> Loc.Absolute(
            instruction.x,
            instruction.y
        )

        is Instruction.Relative -> Loc.Relative(
            parseLoc(instruction.anchor, instructions, cache),
            instruction.dx,
            instruction.dy
        )

        is Instruction.Middle -> Loc.Middle(
            parseLoc(instruction.a, instructions, cache),
            parseLoc(instruction.b, instructions, cache)
        )
    }

    cache[id] = loc
    return loc
}

fun shovelLoc(input: String): Loc {
    val instructions = parseInstructions(input)
        .associateBy { it.id }

    return parseLoc("SHOVEL", instructions, hashMapOf())
}

fun solve(input: String): Any {
    val shovel = shovelLoc(input)
    return Point(shovel.x, shovel.y)
}

fun solveAxis(
    instructions: List<Instruction>,
    target: String,
    isX: Boolean,
): Int {
    Context().use { ctx ->
        val solver = ctx.mkSolver()

        for ((index, instruction) in instructions.withIndex()) {
            val variable = ctx.mkRealConst(instruction.id)

            val constraint = when (instruction) {
                is Instruction.Absolute -> {
                    val value = if (isX)
                        instruction.x
                    else
                        instruction.y

                    ctx.mkEq(variable, ctx.mkReal(value))
                }

                is Instruction.Relative -> {
                    val delta = if (isX)
                        instruction.dx
                    else
                        instruction.dy

                    ctx.mkEq(
                        variable,
                        ctx.mkAdd(
                            ctx.mkRealConst(instruction.anchor),
                            ctx.mkReal(delta)
                        )
                    )
                }

                is Instruction.Middle -> {
                    ctx.mkEq(
                        ctx.mkMul(ctx.mkReal(2), variable),
                        ctx.mkAdd(
                            ctx.mkRealConst(instruction.a),
                            ctx.mkRealConst(instruction.b)
                        )
                    )
                }
            }

            solver.assertAndTrack(
                constraint,
                ctx.mkBoolConst("c_$index")
            )
        }

        val status = solver.check()

        check(status == Status.SATISFIABLE) { "WTF!" }
        val result = solver.model.eval(ctx.mkRealConst(target), true)
        val rational = result as RatNum
        if (rational.bigIntDenominator != BigInteger.ONE) {
            throw IllegalStateException("WTF $rational")
        }
        return rational.bigIntNumerator.intValueExact()
    }
}

fun solve_followup(input: String): Any {
    val instructions = parseInstructions(input)

    return Point(
        solveAxis(instructions, "X", true),
        solveAxis(instructions, "X", false)
    )
}

fun main() = runDay(7, ::solve, ::solve_followup)
