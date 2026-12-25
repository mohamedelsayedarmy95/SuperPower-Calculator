package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger

class ScientificEvaluatorTest {
    private val clock = MonotonicClock { 0L }

    private inline fun <reified T : Throwable> expect(block: () -> Unit): T {
        try {
            block()
        } catch (failure: Throwable) {
            if (failure is T) return failure
            throw failure
        }
        throw AssertionError("expected " + T::class.java.name)
    }

    private fun run(
        raw: String,
        mode: ScientificExactness = ScientificExactness.ALLOW_APPROXIMATE,
        working: Int = 32,
        budget: ScientificBudget = ScientificBudget(),
        block: (ScientificPassCandidate, NumericArena) -> Unit,
    ) {
        val req = ScientificRequest(raw, "eval-test", ScientificProfile.REAL_LITERAL_V1,
            ScientificPrecision.P16, mode, ScientificVerification.REQUIRED, budget)
        val ledger = NumericLedger(budget, req.cancellation, clock)
        val source = NumericArena(ledger, NumericLane.EVALUATOR)
        val pass = NumericArena(ledger, NumericLane.EVALUATOR)
        try {
            val tree = ScientificParser(source).parse(ScientificLexer(req, source).scan())
            val result = ScientificEvaluator(req, pass,
                if (mode == ScientificExactness.EXACT_ONLY) null else working).evaluate(tree)
            block(result, pass)
        } finally {
            pass.close()
            source.close()
            assertEquals(0L, ledger.heldUnits)
        }
    }

    private fun exact(raw: String, expected: Rational,
        mode: ScientificExactness = ScientificExactness.ALLOW_APPROXIMATE) =
        run(raw, mode) { candidate, _ ->
            assertEquals(expected, (candidate.result as NumericCandidate.Exact).value)
        }

    private fun interval(candidate: ScientificPassCandidate): ScientificIntervals.Interval =
        (candidate.result as NumericCandidate.Enclosed).interval

    private fun contains(value: ScientificIntervals.Interval, expected: BigDecimal) {
        assertTrue(value.lower.value.compareTo(expected) <= 0)
        assertTrue(value.upper.value.compareTo(expected) >= 0)
    }

    private fun issue(raw: String, expected: EvaluationIssue,
        mode: ScientificExactness = ScientificExactness.ALLOW_APPROXIMATE,
        start: Int? = null) {
        val failure = expect<ScientificEvaluationFailure> { run(raw, mode) { _, _ -> } }
        assertEquals(raw, expected, failure.issue)
        if (start != null) assertEquals(raw, start, failure.span.start)
    }

    @Test fun exactPrecedenceAndIntegerPower() {
        exact("2^3^2", Rational.of(512))
        exact("-2^2", Rational.of(-4))
        exact("(-2)^2", Rational.of(4))
        exact("2^-3", Rational.of(1, 8))
        exact("2^-3^2", Rational.of(1, 512))
        exact("8÷4×2−1+3", Rational.of(6))
    }

    @Test fun exactScientificInputAndRationalRoot() {
        exact("١e−٣+0.009", Rational.of(1, 100))
        exact("sqrt(81/16)", Rational.of(9, 4))
        exact("sqrt(0)", Rational.ZERO)
        exact("sqrt(٤)/٣", Rational.of(2, 3))
    }

    @Test fun exactOnlyDoesNotRequireWorkingDigits() =
        run("1/3", ScientificExactness.EXACT_ONLY, budget = ScientificBudget(workingDigits = 0)) { c, _ ->
            assertNull(c.workingDigits)
            assertEquals(Rational.of(1, 3), (c.result as NumericCandidate.Exact).value)
        }

    @Test fun approximatePassChecksWorkingCapEvenBeforeExactArithmetic() {
        val failure = expect<NumericLimitReached> {
            run("1", working = 32, budget = ScientificBudget(workingDigits = 31)) { _, _ -> }
        }
        assertEquals(NumericLimit.WORKING_DIGITS, failure.limit)
    }

    @Test fun negativeRootDomainPrecedesExactnessMode() {
        issue("sqrt(-2)", EvaluationIssue.UNDEFINED, ScientificExactness.EXACT_ONLY, 0)
        issue("sqrt(-2)", EvaluationIssue.UNDEFINED, start = 0)
        issue("sqrt(2)", EvaluationIssue.UNSUPPORTED_OPERATION, ScientificExactness.EXACT_ONLY, 0)
    }

    @Test fun exactZeroIdentityRequiresBothDefinedOperands() {
        exact("0*sqrt(2)", Rational.ZERO)
        exact("sqrt(2)*0", Rational.ZERO)
        issue("0*sqrt(2)", EvaluationIssue.UNSUPPORTED_OPERATION, ScientificExactness.EXACT_ONLY)
        issue("0*(1/0)", EvaluationIssue.UNDEFINED)
        issue("0*sqrt(-1)", EvaluationIssue.UNDEFINED)
    }

    @Test fun exactZeroIdentityKeepsEvidenceOfIrrationalOperand() = run("0*sqrt(2)") { c, _ ->
        val root = c.evidence.last()
        assertEquals(NumericRule.EXACT_ZERO_PRODUCT, root.rule)
        assertEquals(NumericRule.IRRATIONAL_ROOT, c.evidence[root.right].rule)
        assertTrue(c.evidence[root.right].result is NumericCandidate.Enclosed)
        assertNull(root.leftPromotion)
        assertNull(root.rightPromotion)
    }

    @Test fun zeroDividedByEnclosedNonzeroRemainsEnclosed() = run("0/sqrt(2)") { c, _ ->
        val z = interval(c)
        assertEquals(0, z.lower.sign)
        assertEquals(0, z.upper.sign)
        assertEquals(NumericRule.ENCLOSED_BINARY, c.evidence.last().rule)
        assertNotNull(c.evidence.last().leftPromotion)
        assertNull(c.evidence.last().rightPromotion)
    }

    @Test fun singletonEnclosedZeroDomainIsProvenUndefined() {
        issue("1/(0/sqrt(2))", EvaluationIssue.UNDEFINED, start = 1)
        issue("(0/sqrt(2))^0", EvaluationIssue.UNDEFINED, start = 11)
        issue("(0/sqrt(2))^-1", EvaluationIssue.UNDEFINED)
    }

    @Test fun singletonEnclosedRootAndUnarySignsDoNotPromoteAuthority() {
        run("sqrt(0/sqrt(2))") { c, _ ->
            val z = interval(c)
            assertEquals(0, z.lower.sign)
            assertEquals(0, z.upper.sign)
            assertEquals(NumericRule.ENCLOSED_ROOT, c.evidence.last().rule)
        }
        run("-(0/sqrt(2))") { c, _ ->
            assertEquals(0, interval(c).lower.sign)
            assertEquals(NumericRule.ENCLOSED_NEGATE, c.evidence.last().rule)
        }
    }

    @Test fun exactZeroDenominatorIsCheckedBeforeMixedPromotion() {
        issue("sqrt(2)/0", EvaluationIssue.UNDEFINED, start = 7)
    }

    @Test fun unresolvedDenominatorAndRootRefineInsteadOfClamping() {
        issue("1/(sqrt(2)*sqrt(2)-2)", EvaluationIssue.UNRESOLVED_DOMAIN)
        issue("sqrt(sqrt(2)*sqrt(2)-2)", EvaluationIssue.UNRESOLVED_DOMAIN)
        issue("(sqrt(2)*sqrt(2)-2)^0", EvaluationIssue.UNRESOLVED_DOMAIN)
        issue("(sqrt(2)*sqrt(2)-2)^-1", EvaluationIssue.UNRESOLVED_DOMAIN)
    }

    @Test fun strictOperandOrderReportsFirstEncounteredFailure() {
        issue("(1/0)+sqrt(2)", EvaluationIssue.UNDEFINED, ScientificExactness.EXACT_ONLY, 2)
        issue("sqrt(2)+(1/0)", EvaluationIssue.UNSUPPORTED_OPERATION, ScientificExactness.EXACT_ONLY, 0)
    }

    @Test fun malformedOrUnsupportedSourceIsNotEvaluated() {
        val malformed = expect<ScientificSyntaxFailure> { run("1/0+1e+") { _, _ -> } }
        assertEquals(ScientificDiagnosticCode.MALFORMED_TOKEN, malformed.diagnostic.code)
        val unsupported = expect<ScientificSyntaxFailure> { run("1/0+pi") { _, _ -> } }
        assertEquals(ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, unsupported.diagnostic.code)
    }

    @Test fun integerExponentIsRequiredRegardlessOfBase() {
        issue("2^(1/2)", EvaluationIssue.UNSUPPORTED_OPERATION)
        issue("(-8)^(1/3)", EvaluationIssue.UNSUPPORTED_OPERATION)
        issue("2^sqrt(2)", EvaluationIssue.UNSUPPORTED_OPERATION)
        issue("2^(0/sqrt(2))", EvaluationIssue.UNSUPPORTED_OPERATION)
    }

    @Test fun exactAndEnclosedPowerZeroRules() {
        exact("sqrt(2)^0", Rational.ONE)
        exact("(-sqrt(2))^0", Rational.ONE)
        issue("0^0", EvaluationIssue.UNDEFINED)
        issue("0^-1", EvaluationIssue.UNDEFINED)
        exact("0^2", Rational.ZERO)
        run("(0/sqrt(2))^2") { c, _ ->
            assertEquals(0, interval(c).upper.sign)
            assertEquals(NumericRule.ENCLOSED_POWER, c.evidence.last().rule)
        }
    }

    @Test fun integerExponentBoundAppliesToComputedExponentBeforeNarrowing() {
        val failure = expect<NumericLimitReached> {
            run("2^(8+3)", budget = ScientificBudget(exponentMagnitude = 10)) { _, _ -> }
        }
        assertEquals(NumericLimit.EXPONENT, failure.limit)
        assertEquals(11L, failure.measured)
        assertFalse(failure.predicted)
        val large = expect<NumericLimitReached> { run("2^(10^1000)") { _, _ -> } }
        assertEquals(NumericLimit.EXPONENT, large.limit)
        assertEquals(Long.MAX_VALUE, large.measured)
        assertTrue(large.predicted)
    }

    @Test fun componentLimitNeverDowngradesExactPowerToApproximation() {
        val failure = expect<NumericLimitReached> { run("1.0041667^360") { _, _ -> } }
        assertEquals(NumericLimit.COMPONENT_BITS, failure.limit)
    }

    @Test fun promotionsArePresentOnlyForExactChildOfMixedOperation() {
        run("1/3+sqrt(2)") { c, _ ->
            val root = c.evidence.last()
            assertNotNull(root.leftPromotion)
            assertNull(root.rightPromotion)
            val promotion = requireNotNull(root.leftPromotion)
            assertTrue(promotion.lower.value.multiply(BigDecimal("3")).compareTo(BigDecimal.ONE) <= 0)
            assertTrue(promotion.upper.value.multiply(BigDecimal("3")).compareTo(BigDecimal.ONE) >= 0)
        }
        run("sqrt(2)+1/3") { c, _ ->
            assertNull(c.evidence.last().leftPromotion)
            assertNotNull(c.evidence.last().rightPromotion)
        }
        run("sqrt(2)+sqrt(3)") { c, _ ->
            assertNull(c.evidence.last().leftPromotion)
            assertNull(c.evidence.last().rightPromotion)
        }
    }

    @Test fun intervalPowerDoesNotUseSymbolicCorrelationShortcut() = run("sqrt(2)^2") { c, _ ->
        contains(interval(c), BigDecimal("2"))
        assertEquals(NumericRule.ENCLOSED_POWER, c.evidence.last().rule)
        val steps = requireNotNull(c.evidence.last().power).steps
        assertEquals(1, steps.size)
        assertEquals(PowerStepKind.SQUARE, steps[0].kind)
        assertEquals(0, steps[0].bitIndex)
    }

    @Test fun enclosedPowerOneHasNoArtificialSquareOrMultiply() = run("sqrt(2)^1") { c, _ ->
        val power = requireNotNull(c.evidence.last().power)
        assertEquals(1, power.exponent)
        assertTrue(power.steps.isEmpty())
        assertSame((c.evidence[c.evidence.last().left].result as NumericCandidate.Enclosed).interval,
            interval(c))
    }

    @Test fun leftToRightBinaryPowerStepSequenceAndIndices() = run("sqrt(2)^13") { c, _ ->
        val power = requireNotNull(c.evidence.last().power)
        assertEquals(13, power.exponent)
        assertEquals(listOf(PowerStepKind.SQUARE, PowerStepKind.MULTIPLY_BASE,
            PowerStepKind.SQUARE, PowerStepKind.SQUARE, PowerStepKind.MULTIPLY_BASE),
            power.steps.map { it.kind })
        assertEquals(listOf(2, 2, 1, 0, 0), power.steps.map { it.bitIndex })
        assertEquals((0..4).toList(), power.steps.map { it.index })
        assertSame(power.steps.last().result, interval(c))
    }

    @Test fun negativePowerRecordsReciprocalOnlyAtEnd() = run("sqrt(2)^-5") { c, _ ->
        val power = requireNotNull(c.evidence.last().power)
        assertEquals(-5, power.exponent)
        assertEquals(listOf(PowerStepKind.SQUARE, PowerStepKind.SQUARE,
            PowerStepKind.MULTIPLY_BASE, PowerStepKind.RECIPROCAL), power.steps.map { it.kind })
        assertEquals(listOf(1, 0, 0, -1), power.steps.map { it.bitIndex })
        assertSame(power.steps.last().result, interval(c))
        val result = interval(c)
        assertTrue(result.lower.value.signum() > 0)
        assertTrue(result.upper.value.compareTo(BigDecimal("0.177")) < 0)
        assertTrue(result.lower.value.compareTo(BigDecimal("0.176")) > 0)
    }

    @Test fun tightSquareAcceptsZeroLowerBoundForStraddlingBase() =
        run("(sqrt(2)*sqrt(2)-2)^2") { c, _ ->
            assertEquals(0, interval(c).lower.sign)
            assertTrue(interval(c).upper.sign > 0)
        }

    @Test fun largeEnclosedPowerContainsIndependentExactOracle() =
        run("sqrt(2)^1000", working = 116) { c, _ ->
            contains(interval(c), BigDecimal(BigInteger.ONE.shiftLeft(500)))
            val power = requireNotNull(c.evidence.last().power)
            assertEquals(9, power.steps.count { it.kind == PowerStepKind.SQUARE })
            assertEquals(5, power.steps.count { it.kind == PowerStepKind.MULTIPLY_BASE })
            assertEquals(14, power.steps.size)
        }

    @Test fun everyNodeHasExactlyOnePostorderRecordAndRawSpans() = run("sqrt(٢)+(-3)^2") { c, _ ->
        val records = c.evidence
        assertEquals(8, records.size)
        for ((index, record) in records.withIndex()) {
            assertEquals(index, record.nodeIndex)
            assertTrue(record.left < index)
            assertTrue(record.right < index)
            assertEquals("eval-test", record.span.sourceId)
            assertTrue(record.tokenSpan.start >= record.span.start)
            assertTrue(record.tokenSpan.endExclusive <= record.span.endExclusive)
        }
        assertEquals(0, records.last().span.start)
        assertEquals(14, records.last().span.endExclusive)
    }

    @Test fun evaluatorUsesSharedCountersAndDoesNotRunTwice() {
        val req = ScientificRequest("1+2", "eval-test", ScientificProfile.REAL_LITERAL_V1,
            ScientificPrecision.P16, ScientificExactness.EXACT_ONLY, ScientificVerification.REQUIRED)
        val ledger = NumericLedger(req.budget, req.cancellation, clock)
        val source = NumericArena(ledger, NumericLane.EVALUATOR)
        val pass = NumericArena(ledger, NumericLane.EVALUATOR)
        try {
            val tree = ScientificParser(source).parse(ScientificLexer(req, source).scan())
            val before = ledger.iterations(NumericLane.EVALUATOR)
            val evaluator = ScientificEvaluator(req, pass, null)
            evaluator.evaluate(tree)
            assertTrue(ledger.iterations(NumericLane.EVALUATOR) > before)
            expect<IllegalStateException> { evaluator.evaluate(tree) }
        } finally {
            pass.close()
            source.close()
        }
        assertEquals(0L, ledger.heldUnits)
    }

    // Finding N12 in docs/reports/CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02.md: no test used
    // a unary plus.
    @Test fun unaryPlusKeepsValueAndAuthority() {
        exact("+2", Rational.of(2))
        exact("-(+2)", Rational.of(-2))
        exact("2^+3", Rational.of(8))
        exact("+2^2", Rational.of(4))
        run("+sqrt(2)") { c, _ ->
            val last = c.evidence.last()
            assertEquals(NumericRule.UNARY_PLUS, last.rule)
            assertSame((c.evidence[last.left].result as NumericCandidate.Enclosed).interval, interval(c))
        }
    }

    // Finding N12, continued: here zero is an end of the enclosure, not inside it.
    @Test fun enclosureThatEndsAtZeroLeavesTheDomainUnresolved() {
        for (base in listOf("((sqrt(2)*sqrt(2)-2)^2)", "(-(sqrt(2)*sqrt(2)-2)^2)")) {
            issue("1/$base", EvaluationIssue.UNRESOLVED_DOMAIN)
            issue("$base^0", EvaluationIssue.UNRESOLVED_DOMAIN)
            issue("$base^-1", EvaluationIssue.UNRESOLVED_DOMAIN)
        }
    }

    // Finding N12, continued.
    @Test fun exponentMeasurementSaturatesOnlyBeyondLong() {
        for ((raw, predicted) in listOf("2^9223372036854775807" to false, "2^9223372036854775808" to true)) {
            val failure = expect<NumericLimitReached> { run(raw) { _, _ -> } }
            assertEquals(NumericLimit.EXPONENT, failure.limit)
            assertEquals(Long.MAX_VALUE, failure.measured)
            assertEquals(raw, predicted, failure.predicted)
        }
    }

    @Test fun cancellationAfterParseDiscardsPassBeforeArithmetic() {
        var cancelled = false
        val req = ScientificRequest("1+2", "eval-test", ScientificProfile.REAL_LITERAL_V1,
            ScientificPrecision.P16, ScientificExactness.EXACT_ONLY, ScientificVerification.REQUIRED,
            cancellation = CancellationToken { cancelled })
        val ledger = NumericLedger(req.budget, req.cancellation, clock)
        val source = NumericArena(ledger, NumericLane.EVALUATOR)
        val pass = NumericArena(ledger, NumericLane.EVALUATOR)
        try {
            val tree = ScientificParser(source).parse(ScientificLexer(req, source).scan())
            cancelled = true
            expect<NumericCancelled> { ScientificEvaluator(req, pass, null).evaluate(tree) }
            assertEquals(0, ledger.operations(NumericLane.EVALUATOR))
        } finally {
            pass.close()
            source.close()
        }
        assertEquals(0L, ledger.heldUnits)
    }
}
