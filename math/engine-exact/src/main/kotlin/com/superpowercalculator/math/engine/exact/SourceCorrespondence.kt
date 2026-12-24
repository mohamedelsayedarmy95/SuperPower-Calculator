package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.WorkspaceUnits
import com.superpowercalculator.math.parser.BinaryOperator
import com.superpowercalculator.math.parser.Expr
import com.superpowercalculator.math.parser.UnaryOperator

/**
 * Establishes that a tree is the parse of its source under the selected exact grammar without parsing it again.
 *
 * The grammar is unambiguous, so a tree is the parse exactly when writing it out gives the
 * source's symbols in order and every child is allowed to stand where it does. Both are checked
 * in one walk with an explicit stack, which also confirms each node's source range. The walk
 * shares no code with the lexer or the tree builder. Use once. Tests: SourceCorrespondenceTest.
 */
internal class SourceCorrespondence(
    private val source: String,
    private val work: VerifierWork,
    private val boundSourceId: String? = null,
    private val arabicIndicDigits: Boolean = false,
) {
    private sealed class Step(val node: Expr) {
        /** [node] must be at least as tight-binding as [minimum] where it stands. */
        class Visit(node: Expr, val minimum: Int) : Step(node)

        /** One operator or parenthesis, spelled by any character of [accepted]. */
        class Symbol(node: Expr, val accepted: String, val opening: SourceSpan? = null, val end: Int? = null) : Step(node)

        class Number(node: Expr, val raw: String) : Step(node)

        class Name(val reference: Expr.BindingReference) : Step(reference)

        class StartsHere(node: Expr) : Step(node)

        class EndsHere(node: Expr) : Step(node)
    }

    /** What the grammar allows on each side of an operator, and how the operator is written. */
    private data class Rule(val left: Int, val spelling: String, val right: Int)

    private val pending = ArrayList<Step>()
    private var position = 0
    private var line = 1
    private var lineStart = 0

    /** Null when tree and source correspond, otherwise the range of the first node that does not. */
    fun firstDiscrepancy(root: Expr): SourceSpan? {
        push { Step.Visit(root, SUM) }
        while (pending.isNotEmpty()) {
            work.iterate()
            val step = pending.removeAt(pending.lastIndex)
            if (!holds(step)) return step.node.span
        }
        skipWhitespace()
        return if (position == source.length) null else root.span
    }

    private fun holds(step: Step): Boolean = when (step) {
        is Step.Visit -> (levelOf(step.node) >= step.minimum && matchesSourceIdentity(step.node)).also {
            allowed -> if (allowed) expand(step.node)
        }
        is Step.Symbol -> readSymbol(step)
        is Step.Number -> readNumber(step)
        is Step.Name -> readName(step.reference)
        is Step.StartsHere -> {
            skipWhitespace()
            matchesStart(step.node.span)
        }
        is Step.EndsHere -> position == step.node.span.end
    }

    /** Pushes the written form of [node] in reverse, so that it is read left to right. */
    private fun expand(node: Expr) {
        for (group in node.groupingSpans.asReversed()) push { Step.Symbol(node, ")", end = group.end) }
        push { Step.EndsHere(node) }
        when (node) {
            is Expr.IntegerLiteral -> push { Step.Number(node, node.raw) }
            is Expr.DecimalLiteral -> push { Step.Number(node, node.raw) }
            is Expr.BindingReference -> push { Step.Name(node) }
            is Expr.UnaryOp -> {
                push { Step.Visit(node.operand, SIGN) }
                push { Step.Symbol(node, if (node.op == UnaryOperator.MINUS) MINUS else PLUS) }
            }
            is Expr.BinaryOp -> {
                val (left, spelling, right) = ruleFor(node.op)
                push { Step.Visit(node.right, right) }
                push { Step.Symbol(node, spelling) }
                push { Step.Visit(node.left, left) }
            }
        }
        push { Step.StartsHere(node) }
        for (group in node.groupingSpans) push { Step.Symbol(node, "(", opening = group) }
    }

    private fun ruleFor(op: BinaryOperator): Rule = when (op) {
        BinaryOperator.ADD -> Rule(SUM, PLUS, PRODUCT)
        BinaryOperator.SUB -> Rule(SUM, MINUS, PRODUCT)
        BinaryOperator.MUL -> Rule(PRODUCT, "*\u00D7", SIGN)
        BinaryOperator.DIV -> Rule(PRODUCT, "/\u00F7", SIGN)
        BinaryOperator.POW -> Rule(ATOM, "^", SIGN)
    }

    private fun levelOf(node: Expr): Int {
        if (node.groupingSpans.isNotEmpty()) return ATOM
        return when (node) {
            is Expr.IntegerLiteral, is Expr.DecimalLiteral, is Expr.BindingReference -> ATOM
            is Expr.UnaryOp -> SIGN
            is Expr.BinaryOp -> when (node.op) {
                BinaryOperator.ADD, BinaryOperator.SUB -> SUM
                BinaryOperator.MUL, BinaryOperator.DIV -> PRODUCT
                BinaryOperator.POW -> POWER
            }
        }
    }

    private fun readSymbol(step: Step.Symbol): Boolean {
        skipWhitespace()
        if (step.opening != null && !matchesStart(step.opening)) return false
        if (position >= source.length || source[position] !in step.accepted) return false
        position++
        return step.end == null || step.end == position
    }

    /** The whole run of digits and points must be the literal, so no neighbour can be absorbed. */
    private fun readNumber(step: Step.Number): Boolean {
        skipWhitespace()
        val start = position
        while (position < source.length && (isDigit(source[position]) || source[position] == '.')) {
            work.iterate()
            position++
        }
        return source.substring(start, position) == step.raw && isSpelledAs(step.node, step.raw)
    }

    private fun isSpelledAs(node: Expr, raw: String): Boolean {
        if (node !is Expr.DecimalLiteral) return raw.isNotEmpty() && raw.all(::isDigit)
        val point = raw.indexOf('.')
        return point > 0 && point < raw.lastIndex && raw.indices.all { it == point || isDigit(raw[it]) }
    }

    private fun matchesStart(span: SourceSpan): Boolean =
        position == span.start && (boundSourceId == null ||
            (span.sourceId == boundSourceId && span.line == line && span.column == position - lineStart + 1))

    private fun matchesSourceIdentity(node: Expr): Boolean {
        val id = boundSourceId ?: return node !is Expr.BindingReference
        if (node.span.sourceId != id) return false
        for (group in node.groupingSpans) {
            work.iterate()
            if (group.sourceId != id) return false
        }
        return true
    }

    /** Independent maximal-name scan and spelling-to-slot mapping; never calls the lexer. */
    private fun readName(node: Expr.BindingReference): Boolean {
        if (boundSourceId == null) return false
        skipWhitespace()
        val start = position
        val startLine = line
        val column = start - lineStart + 1
        while (position < source.length) {
            val ch = source[position]
            if (ch !in 'A'..'Z' && ch !in 'a'..'z' && !isDigit(ch) && ch != '_') break
            work.iterate()
            position++
        }
        val length = position - start
        if (length !in 1..3 || length != node.raw.length ||
            !source.regionMatches(start, node.raw, 0, length)
        ) return false
        val expected = when {
            length == 3 && node.raw == "Ans" -> BindingSlot.ANS
            length == 3 && node.raw == "Mem" -> BindingSlot.MEM
            length == 1 && node.raw[0] in 'A'..'Z' -> BindingSlot.valueOf(node.raw)
            else -> return false
        }
        return node.slot == expected && node.span.start == start && node.span.end == position &&
            node.span.sourceId == boundSourceId && node.span.line == startLine && node.span.column == column
    }

    private fun skipWhitespace() {
        while (position < source.length && (source[position] == ' ' || source[position] in '\t'..'\r')) {
            work.iterate()
            val ch = source[position++]
            if (ch == '\n' || (ch == '\r' && source.getOrNull(position) != '\n')) {
                line++
                lineStart = position
            }
        }
    }

    /** This check's own digit rule; a profile without Arabic-Indic digits must not see one here. */
    private fun isDigit(character: Char) =
        character in '0'..'9' || (arabicIndicDigits && character.code in 0x660..0x669)

    /** The entry is charged before it is built. */
    private inline fun push(step: () -> Step) {
        work.keep(WorkspaceUnits.RECORD)
        pending.add(step())
    }

    private companion object {
        // How tightly each grammar rule binds, from expr down to atom.
        const val SUM = 1
        const val PRODUCT = 2
        const val SIGN = 3
        const val POWER = 4
        const val ATOM = 5

        const val PLUS = "+"
        const val MINUS = "-\u2212"
    }
}
