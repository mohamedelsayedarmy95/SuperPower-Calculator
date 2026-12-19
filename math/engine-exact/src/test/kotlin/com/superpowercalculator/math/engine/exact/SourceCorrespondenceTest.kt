package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Operation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import com.superpowercalculator.math.contracts.VerificationScope
import com.superpowercalculator.math.parser.BinaryOperator
import com.superpowercalculator.math.parser.BinaryOperator.ADD
import com.superpowercalculator.math.parser.BinaryOperator.MUL
import com.superpowercalculator.math.parser.BinaryOperator.POW
import com.superpowercalculator.math.parser.BinaryOperator.SUB
import com.superpowercalculator.math.parser.Expr
import com.superpowercalculator.math.parser.UnaryOperator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger

/**
 * Trees the parser would never build for their source, each with node values that are consistent
 * with the wrong tree. Their constructors are internal to the parser, hence the reflection.
 */
class SourceCorrespondenceTest {
    private class Forge {
        val values = ArrayList<Rational?>()

        private fun span(start: Int, end: Int) = SourceSpan(start, end, 1, start + 1, "expression")

        private fun <T : Expr> create(type: Class<T>, parameters: Int, vararg arguments: Any): T {
            val constructor = type.declaredConstructors.single { it.parameterCount == parameters }
            return type.cast(constructor.newInstance(*arguments))
        }

        private fun groups(pairs: Array<out Pair<Int, Int>>) = pairs.map { span(it.first, it.second) }

        fun number(raw: String, start: Int, value: Long = raw.toLong(), vararg groups: Pair<Int, Int>): Expr {
            val index = values.size
            values.add(Rational.of(value))
            return create(
                Expr.IntegerLiteral::class.java, 5,
                index, raw, BigInteger.valueOf(value), span(start, start + raw.length), groups(groups),
            )
        }

        fun sign(op: UnaryOperator, operand: Expr, start: Int, value: Long): Expr {
            val index = values.size
            values.add(Rational.of(value))
            return create(Expr.UnaryOp::class.java, 5, index, op, operand, span(start, operand.extent.end), groups(emptyArray()))
        }

        fun binary(op: BinaryOperator, left: Expr, right: Expr, value: Long, vararg groups: Pair<Int, Int>): Expr {
            val index = values.size
            values.add(Rational.of(value))
            return create(
                Expr.BinaryOp::class.java, 6,
                index, op, left, right, span(left.extent.start, right.extent.end), groups(groups),
            )
        }
    }

    private fun context() = InvocationContext(Budget(), CancellationToken.NEVER, MonotonicClock.SYSTEM)

    private fun verify(source: String, build: Forge.() -> Expr): VerificationOutcome {
        val forge = Forge()
        val root = forge.build()
        val values = forge.values.toTypedArray()
        return IndependentVerifier.verify(VerificationInput(source, root, values, values[root.index]!!), context())
    }

    private fun assertNotTheSource(source: String, build: Forge.() -> Expr) {
        val outcome = verify(source, build)
        assertTrue("$source gave $outcome", outcome is VerificationOutcome.Mismatch)
        assertEquals(Operation.SOURCE_CORRESPONDENCE, outcome.checks.single { !it.passed }.operation)
    }

    /** 2+3*4 read as (2+3)*4 without the parentheses: every value agrees with the wrong tree. */
    private fun Forge.sumFirst() = binary(MUL, binary(ADD, number("2", 0), number("3", 2), 5), number("4", 4), 20)

    @Test
    fun wrongPrecedenceWithConsistentValuesIsRejected() = assertNotTheSource("2+3*4") { sumFirst() }

    @Test
    fun changedOperatorIsRejected() =
        assertNotTheSource("6-2") { binary(ADD, number("6", 0), number("2", 2), 8) }

    @Test
    fun changedLiteralIsRejected() =
        assertNotTheSource("2+2") { binary(ADD, number("2", 0), number("3", 2), 5) }

    @Test
    fun droppedGroupingIsRejectedEvenWhenTheValueIsRight() =
        assertNotTheSource("(2+3)*4") { binary(MUL, binary(ADD, number("2", 1), number("3", 3), 5), number("4", 6), 20) }

    @Test
    fun inventedGroupingIsRejected() = assertNotTheSource("2+3*4") {
        binary(MUL, binary(ADD, number("2", 0), number("3", 2), 5, 0 to 3), number("4", 4), 20)
    }

    @Test
    fun leftAssociatedPowerIsRejected() =
        assertNotTheSource("2^3^2") { binary(POW, binary(POW, number("2", 0), number("3", 2), 8), number("2", 4), 64) }

    @Test
    fun rightAssociatedSubtractionIsRejected() =
        assertNotTheSource("1-2-3") { binary(SUB, number("1", 0), binary(SUB, number("2", 2), number("3", 4), -1), 2) }

    @Test
    fun signBindingTighterThanPowerIsRejected() = assertNotTheSource("-2^2") {
        binary(POW, sign(UnaryOperator.MINUS, number("2", 1), 0, -2), number("2", 3), 4)
    }

    @Test
    fun shiftedSourceSpanIsRejected() =
        assertNotTheSource("2 + 2") { binary(ADD, number("2", 0), number("2", 2), 4) }

    @Test
    fun aLiteralThatContinuesInTheSourceIsRejected() =
        assertNotTheSource("12+1") { binary(ADD, number("1", 0), number("1", 3), 2) }

    @Test
    fun aWrongTreeThroughTheEngineShowsNoValue() {
        val engine = ExactEngine(
            { input, context ->
                val forge = Forge()
                val root = forge.sumFirst()
                val values = forge.values.toTypedArray()
                IndependentVerifier.verify(VerificationInput(input.source, root, values, values[root.index]!!), context)
            },
            MonotonicClock.SYSTEM,
        )

        for (requirement in VerificationRequirement.entries) {
            val result = evaluate("2+3*4", verification = requirement, engine = engine)

            assertState(ResultState.ERROR, DiagnosticCode.VERIFY_MISMATCH, result)
            assertEquals(VerificationDisposition.FAILED, result.metadata.verification.disposition)
        }
    }

    @Test
    fun writtenFormsTheGrammarAllowsStillVerify() {
        val expressions = listOf(
            "2+3*4", "(2+3)*4", "2^3^2", "-2^2", "(-2)^2", "2^-3", "---2^2", "2*-3", "-2^-2", "2^(4/2)",
            " ( ( 1.5 ) ) \u2212 2 \u00D7 3 \u00F7 4 ", "1\t+\r\n2", "((2))^((3))", "-(-(1))", "007.50+0",
        )

        for (expression in expressions) {
            val record = exact(evaluate(expression, verification = VerificationRequirement.REQUIRED))
                .metadata.verification

            assertEquals(expression, VerificationDisposition.VERIFIED_EXACT, record.disposition)
            assertEquals(1, record.checks.count { it.operation == Operation.SOURCE_CORRESPONDENCE && it.passed })
        }
    }

    @Test
    fun valueChecksAloneNeverEarnTheFullExpressionBadge() {
        val engine = ExactEngine(
            { input, context ->
                val full = IndependentVerifier.verify(input, context)
                VerificationOutcome.Passed(full.checks.filter { it.operation != Operation.SOURCE_CORRESPONDENCE })
            },
            MonotonicClock.SYSTEM,
        )

        val optional = exact(evaluate("2+2", engine = engine)).metadata.verification
        assertEquals(VerificationDisposition.NOT_CHECKED, optional.disposition)
        assertEquals(VerificationScope.NONE, optional.scope)
        assertTrue(optional.limitations.isNotEmpty())
        val required = evaluate("2+2", verification = VerificationRequirement.REQUIRED, engine = engine)
        assertState(ResultState.INCONCLUSIVE, DiagnosticCode.VERIFY_UNAVAILABLE, required)
    }
}
