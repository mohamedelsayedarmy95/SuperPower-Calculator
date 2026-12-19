package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.SourceSpan
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Offsets are half-open UTF-16 units into the raw input; lines and columns are 1-based. */
class SourceSpanTest {
    private fun range(span: SourceSpan) = span.start to span.end

    private fun binary(source: String) = parsed(source).root as Expr.BinaryOp

    @Test
    fun operatorNodeCoversBothOperands() {
        val root = binary("12+3.5")

        assertEquals(0 to 6, range(root.span))
        assertEquals(0 to 2, range(root.left.span))
        assertEquals(3 to 6, range(root.right.span))
    }

    @Test
    fun surroundingWhitespaceIsOutsideTheNode() {
        assertEquals(2 to 7, range(binary("  1 + 2  ").span))
    }

    @Test
    fun parenthesesAreKeptAsGroupingProvenance() {
        val root = binary("(1+2)*3")

        assertEquals(0 to 7, range(root.span))
        assertEquals(1 to 4, range(root.left.span))
        assertEquals(listOf(0 to 5), root.left.groupingSpans.map(::range))
    }

    @Test
    fun nestedParenthesesAreRecordedInnermostFirst() {
        val root = parsed("((4))").root

        assertEquals(2 to 3, range(root.span))
        assertEquals(listOf(1 to 4, 0 to 5), root.groupingSpans.map(::range))
        assertEquals(0 to 5, range(root.extent))
    }

    /** PA-01: callers cannot change a parsed node's spans through the JVM List getter. */
    @Test
    fun everyGroupedNodeHasAnUnmodifiableSpanList() {
        for (source in listOf("((4))", "((0.5))", "((-4))", "((1+2))")) {
            val result = parsed(source)
            val root = result.root
            val spans = root.groupingSpans.toList()
            assertEquals(2, spans.size)
            assertThrows(UnsupportedOperationException::class.java) {
                (root.groupingSpans as MutableList<SourceSpan>).removeAt(0)
            }
            assertEquals(spans, root.groupingSpans)
            assertEquals(0 to source.length, range(root.extent))
            assertEquals(1 to source.lastIndex, range(spans.first()))
            assertEquals(result.nodeCount - 1, root.index)
        }
    }

    @Test
    fun carriageReturnLineFeedIsOneLineBreak() {
        val right = binary("1 +\r\n2").right

        assertEquals(5 to 6, range(right.span))
        assertEquals(2 to 1, right.span.line to right.span.column)
    }

    @Test
    fun blankLinesAndIndentationAreCounted() {
        val right = binary("1 +\n\n 2").right

        assertEquals(3 to 2, right.span.line to right.span.column)
    }

    @Test
    fun loneCarriageReturnAlsoBreaksTheLine() {
        val right = binary("1\r+2").right

        assertEquals(2 to 2, right.span.line to right.span.column)
    }

    @Test
    fun tabsAreNotExpanded() {
        assertEquals(2, parsed("\t1").root.span.column)
    }

    @Test
    fun unaryNodeStartsAtItsSign() {
        val root = parsed("-2^2").root as Expr.UnaryOp

        assertEquals(0 to 4, range(root.span))
        assertEquals(1 to 4, range(root.operand.span))
    }

    @Test
    fun multiplicationAndMinusAliasesOccupyOneUnit() {
        val root = binary("\u22122\u00D73")

        assertEquals(0 to 4, range(root.span))
        assertEquals(BinaryOperator.MUL, root.op)
        assertEquals(UnaryOperator.MINUS, (root.left as Expr.UnaryOp).op)
        assertEquals(3 to 4, range(root.right.span))
    }

    @Test
    fun decimalKeepsItsSpellingBesideItsValue() {
        val root = parsed("007.500").root as Expr.DecimalLiteral

        assertEquals("007.500", root.raw)
        assertEquals(Rational.of(15, 2), root.exact)
    }

    @Test
    fun integerKeepsItsSpellingBesideItsValue() {
        val root = parsed("0012").root as Expr.IntegerLiteral

        assertEquals("0012", root.raw)
        assertEquals(BigInteger.valueOf(12), root.value)
    }

    @Test
    fun spansCarryTheSourceIdentifier() {
        assertEquals("test", parsed("1").root.span.sourceId)
    }

    @Test
    fun diagnosticsReportLineAndColumn() {
        val span = requireNotNull(rejection("1+\n*2").span)

        assertEquals(2 to 1, span.line to span.column)
    }
}
