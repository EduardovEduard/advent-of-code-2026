package day11

import common.runDay
import kotlin.math.max
import kotlin.math.min

val regexPlus = Regex("^acc = acc \\+ (-?\\d+)( if acc ([>|<]) (-?\\d+))?$")
val regexMunis = Regex("^acc = (-?\\d+) - acc( if acc ([>|<]) (-?\\d+))?$")

sealed class Relation(val bound: Long) {
    abstract fun compare(acc: Long): Boolean
    abstract fun reverse(): Relation

    class Less(bound: Long) : Relation(bound) {
        override fun compare(acc: Long) = acc < bound
        override fun reverse() = GreaterEqual(bound)
    }

    class Greater(bound: Long) : Relation(bound) {
        override fun compare(acc: Long) = acc > bound
        override fun reverse() = LessEqual(bound)
    }

    class LessEqual(bound: Long): Relation(bound) {
        override fun compare(acc: Long) = acc <= bound
        override fun reverse() = Greater(bound)
    }

    class GreaterEqual(bound: Long): Relation(bound) {
        override fun compare(acc: Long) = acc >= bound
        override fun reverse() = Less(bound)
    }

    companion object {
        fun fromChar(char: Char?, bound: Long?): Relation? {
            if (char == null || bound == null) {
                return null
            }
            return when (char) {
                '>' -> Greater(bound)
                '<' -> Less(bound)
                else -> throw IllegalArgumentException("$char is not a valid relation")
            }
        }
    }
}

sealed class Expression(val relation: Relation?) {
    abstract fun eval(acc: Long): Long

    abstract fun reverseEval(inputSet: InputSet): InputSet

    class Add(val variable: Long, relation: Relation? = null) : Expression(relation) {
        override fun eval(acc: Long): Long {
            return if (relation == null || relation.compare(acc)) {
                acc + variable
            } else {
                acc
            }
        }

        override fun reverseEval(inputSet: InputSet): InputSet {
            if (relation == null) {
                return inputSet.map { it - variable }
            }
            return inputSet.extendWithBound(relation) { it - variable }
        }
    }

    class Subtract(val variable: Long, relation: Relation? = null) : Expression(relation) {
        override fun eval(acc: Long): Long {
            return if (relation == null || relation.compare(acc)) {
                variable - acc
            } else {
                acc
            }
        }

        override fun reverseEval(inputSet: InputSet): InputSet {
            if (relation == null) {
                // IS = var - X => X = var - IS
                return inputSet.map { variable - it }
            }
            return inputSet.extendWithBound(relation) { variable - it }
        }

        override fun toString(): String {
            return "acc = $variable - acc" + if (relation != null) {
                " if $relation"
            } else ""
        }
    }
}

fun parse(input: String): List<Expression> {
    return input.lines().map { line ->
        val plus = regexPlus.matchEntire(line)
        if (plus != null) {
            val groups = plus.groups
            val variable = groups.get(1)!!.value.toLong()
            val condition = groups.get(3)?.value?.first()
            val bound = groups.get(4)?.value?.toLong()
            return@map Expression.Add(variable, Relation.fromChar(condition, bound))
        }

        val munis = regexMunis.matchEntire(line)
        if (munis != null) {
            val groups = munis.groups
            val variable = groups.get(1)!!.value.toLong()
            val condition = groups.get(3)?.value?.first()
            val bound = groups.get(4)?.value?.toLong()
            return@map Expression.Subtract(variable, Relation.fromChar(condition, bound))
        }

        throw IllegalArgumentException(line)
    }
}

fun solve(input: String): Any {
    val expressions = parse(input)
    return expressions.fold(2026L) { acc, exp ->
        exp.eval(acc)
    }
}

data class Region(val l: Long, val r: Long): Comparable<Region> {
    fun isEmpty() = l == r

    override fun compareTo(other: Region): Int {
        val leftComparison = l.compareTo(other.l)
        return if (leftComparison == 0) {
            r.compareTo(other.r)
        } else {
            leftComparison
        }
    }

    fun apply(op: (Long) -> Long): Region {
        val newL = op(l)
        val newR = op(r)
        return if (newL <= newR) {
            Region(newL, newR)
        } else {
            Region(newR + 1, newL + 1)
        }
    }

    fun cut(relation: Relation): Region? {
        val bound = relation.bound
        return when (relation) {
            is Relation.Greater -> Region(max(l, bound + 1), max(r, bound + 1)).takeIf { !it.isEmpty() }
            is Relation.Less -> Region(min(l, bound), min(r, bound)).takeIf { !it.isEmpty() }
            is Relation.GreaterEqual -> Region(max(l, bound), max(r, bound)).takeIf { !it.isEmpty() }
            is Relation.LessEqual -> Region(min(l, bound + 1), min(r, bound + 1)).takeIf { !it.isEmpty() }
        }
    }
}
data class InputSet(val chunks: List<Region>) {
    fun size() = chunks.sumOf { it.r - it.l }

    fun cut(relation: Relation) = InputSet(chunks.mapNotNull { it.cut(relation) })

    fun map(op: (Long) -> Long): InputSet = InputSet(chunks.map { it.apply(op) })

    fun extendWithBound(relation: Relation, op: (Long) -> Long): InputSet {
        val mappedRegions = chunks.mapNotNull { it.apply(op).cut(relation) }
        val originalInput = chunks.mapNotNull { it.cut(relation.reverse()) }
        return InputSet(merge(mappedRegions + originalInput))
    }

    fun merge(regions: List<Region>): List<Region> {
        if (regions.isEmpty()) {
            return emptyList()
        }
        val result = arrayListOf<Region>()
        val sorted = regions.sortedBy { it.l }
        var l = sorted.first().l
        var r = sorted.first().r
        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (next.l <= r) {
                r = max(r, next.r)
            } else {
                result.add(Region(l, r))
                l = next.l
                r = next.r
            }
        }
        result.add(Region(l, r))
        return result
    }

    companion object {
        fun point(p: Long) = InputSet(listOf(Region(p, p + 1)))
    }
}

fun solve_followup(input: String): Any {
    val expressions = parse(input)
    return expressions.reversed().fold(InputSet.point(2026L)) { inputSet, expression ->
        expression.reverseEval(inputSet)
    }.size()
}

fun main() = runDay(11, ::solve, ::solve_followup)
