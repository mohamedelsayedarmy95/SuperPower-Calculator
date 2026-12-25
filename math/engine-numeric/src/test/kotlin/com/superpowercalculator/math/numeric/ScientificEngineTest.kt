package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/**
 * Findings A01 to A11 are listed in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01.md, findings
 * N01 to N10 in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md, and
 * finding N12 in docs/reports/CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02.md.
 */
class ScientificEngineTest {
    private val clock = MonotonicClock { 0L }

    private fun request(raw: String, precision: ScientificPrecision = ScientificPrecision.P16,
        mode: ScientificExactness = ScientificExactness.ALLOW_APPROXIMATE,
        policy: ScientificVerification = ScientificVerification.REQUIRED,
        budget: ScientificBudget = ScientificBudget(),
        cancellation: CancellationToken = CancellationToken.NEVER) =
        ScientificRequest(raw, "engine-test", ScientificProfile.REAL_LITERAL_V1,
            precision, mode, policy, budget, cancellation)

    private fun run(raw: String, precision: ScientificPrecision = ScientificPrecision.P16,
        mode: ScientificExactness = ScientificExactness.ALLOW_APPROXIMATE,
        policy: ScientificVerification = ScientificVerification.REQUIRED,
        budget: ScientificBudget = ScientificBudget()) =
        ScientificEngine.evaluateWithClock(request(raw, precision, mode, policy, budget), clock)

    private fun success(outcome: ScientificOutcome): ScientificOutcome.Success =
        outcome as ScientificOutcome.Success

    private fun failure(outcome: ScientificOutcome, kind: ScientificFailureKind,
        reason: ScientificFailureReason): ScientificOutcome.Failure {
        val failed = outcome as ScientificOutcome.Failure
        assertEquals(kind, failed.kind)
        assertEquals(reason, failed.reason)
        return failed
    }

    @Test fun exactResultHasCheckedAuthorityAndContext() {
        val s = success(run("١e−٣+0.009"))
        val v = s.value as ScientificValue.ExactReal
        assertEquals(Rational.of(1, 100), v.rational)
        assertEquals("1/100", v.displayText)
        assertEquals("١e−٣+0.009", s.metadata.expression)
        assertEquals("engine-test", s.metadata.sourceId)
        assertEquals(ScientificProfile.REAL_LITERAL_V1, s.metadata.profile)
        assertEquals(ScientificCheckStatus.VERIFIED, s.metadata.checkStatus)
        assertEquals(ScientificCheckMethod.SCIENTIFIC_SOURCE_AND_CERTIFICATE_V1, s.metadata.checkMethod)
        assertEquals(ScientificCheckScope.FULL_EXPRESSION, s.metadata.checkScope)
        assertNull(s.metadata.checkUnavailable)
    }

    @Test fun exactOnlyHasNoWorkingPrecisionAndNoApproximateValue() {
        val s = success(run("sqrt(81/16)", mode = ScientificExactness.EXACT_ONLY,
            budget = ScientificBudget(workingDigits = 0)))
        assertEquals(Rational.of(9, 4), (s.value as ScientificValue.ExactReal).rational)
        assertNull(s.metadata.workingDigits)
        assertEquals(1, s.metadata.passes)
    }

    @Test fun approximateResultCarriesBoundsDisplayAndError() {
        val s = success(run("sqrt(2)"))
        val v = s.value as ScientificValue.EnclosedReal
        assertEquals("1.414213562373095", v.displayText)
        assertEquals(0, BigDecimal(v.lowerText).compareTo(v.lower))
        assertEquals(0, BigDecimal(v.upperText).compareTo(v.upper))
        assertEquals(0, BigDecimal(v.absoluteErrorText).compareTo(v.absoluteError))
        assertTrue(v.lower.multiply(v.lower).compareTo(BigDecimal("2")) <= 0)
        assertTrue(v.upper.multiply(v.upper).compareTo(BigDecimal("2")) >= 0)
        assertTrue(v.absoluteError.compareTo(v.rounded.subtract(v.lower).abs()) >= 0)
        assertTrue(v.absoluteError.compareTo(v.upper.subtract(v.rounded).abs()) >= 0)
        assertEquals(32, s.metadata.workingDigits)
        assertEquals(1, s.metadata.passes)
        assertEquals(ScientificCheckStatus.VERIFIED, s.metadata.checkStatus)
    }

    @Test fun singletonEnclosureIsNotExactAuthority() {
        val v = success(run("0/sqrt(2)")).value as ScientificValue.EnclosedReal
        assertEquals(0, v.lower.signum())
        assertEquals(0, v.upper.signum())
        assertEquals(0, v.absoluteError.signum())
        assertTrue(success(run("0*sqrt(2)")).value is ScientificValue.ExactReal)
    }

    @Test fun exactOnlyIrrationalRootAndNegativeRootAreDistinct() {
        failure(run("sqrt(2)", mode = ScientificExactness.EXACT_ONLY),
            ScientificFailureKind.UNSUPPORTED, ScientificFailureReason.UNSUPPORTED_OPERATION)
        failure(run("sqrt(-2)", mode = ScientificExactness.EXACT_ONLY),
            ScientificFailureKind.UNDEFINED, ScientificFailureReason.DOMAIN_UNDEFINED)
    }

    @Test fun undefinedAndUnsupportedDoNotReturnValues() {
        for (raw in listOf("0*(1/0)", "1/(0/sqrt(2))", "(0/sqrt(2))^0", "0^0")) {
            failure(run(raw), ScientificFailureKind.UNDEFINED, ScientificFailureReason.DOMAIN_UNDEFINED)
        }
        failure(run("2^(1/2)"), ScientificFailureKind.UNSUPPORTED, ScientificFailureReason.UNSUPPORTED_OPERATION)
    }

    @Test fun syntaxClassificationPrecedesEvaluation() {
        val f = failure(run("1/0+1e+"), ScientificFailureKind.ERROR, ScientificFailureReason.SYNTAX)
        assertEquals(ScientificDiagnosticCode.MALFORMED_TOKEN, f.syntax)
        assertEquals(4, f.span?.start)
        failure(run("1/0+pi"), ScientificFailureKind.UNSUPPORTED, ScientificFailureReason.UNSUPPORTED_SYNTAX)
    }

    @Test fun initialWorkingCapIsHardEvenForOtherwiseExactExpression() {
        val f = failure(run("1", budget = ScientificBudget(workingDigits = 31)),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("WORKING_DIGITS", f.limit?.limit)
        assertEquals(32L, f.limit?.measured)
    }

    @Test fun refinementUsesNextScheduledPrecisionWhenDomainIsUnresolved() {
        val raw = "1/(sqrt(2)-1.4142135623730950488016887242096980785696)"
        val s = success(run(raw))
        assertEquals(64, s.metadata.workingDigits)
        assertEquals(2, s.metadata.passes)
    }

    @Test fun excludedNextScheduledPassIsHardNotScheduleExhaustion() {
        val f = failure(run("1/(sqrt(2)*sqrt(2)-2)", budget = ScientificBudget(workingDigits = 32)),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("WORKING_DIGITS", f.limit?.limit)
        assertEquals(64L, f.limit?.measured)
    }

    @Test fun normalScheduleExhaustionIsValueFreeInconclusive() {
        failure(run("1/(sqrt(2)*sqrt(2)-2)"),
            ScientificFailureKind.INCONCLUSIVE, ScientificFailureReason.DOMAIN_UNRESOLVED)
    }

    @Test fun verifierUnavailableRequiredCannotIssueValue() {
        val f = failure(run("sqrt(2)", budget = ScientificBudget(verifierOperations = 0)),
            ScientificFailureKind.INCONCLUSIVE, ScientificFailureReason.CHECK_UNAVAILABLE)
        assertEquals("OPERATIONS", f.limit?.limit)
    }

    @Test fun verifierUnavailableOptionalIssuesExplicitlyUncheckedValueWithoutRetry() {
        val s = success(run("sqrt(2)", policy = ScientificVerification.OPTIONAL,
            budget = ScientificBudget(verifierOperations = 0)))
        assertEquals(ScientificCheckStatus.NOT_CHECKED, s.metadata.checkStatus)
        assertNull(s.metadata.checkMethod)
        assertNull(s.metadata.checkScope)
        assertEquals("OPERATIONS", s.metadata.checkUnavailable?.limit)
        assertEquals(1, s.metadata.passes)
        assertEquals(32, s.metadata.workingDigits)
    }

    @Test fun optionalStillChecksWhenQuotaIsAvailable() {
        val s = success(run("2+3", policy = ScientificVerification.OPTIONAL))
        assertEquals(ScientificCheckStatus.VERIFIED, s.metadata.checkStatus)
        assertNull(s.metadata.checkUnavailable)
    }

    @Test fun outputLimitIncludesExactFractionSeparatorAndDigits() {
        val f = failure(run("1/3", budget = ScientificBudget(outputUnits = 2)),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("OUTPUT", f.limit?.limit)
        assertEquals(3L, f.limit?.measured)
        assertEquals("1/3", success(run("1/3", budget = ScientificBudget(outputUnits = 3))).value.displayText)
    }

    @Test fun outputLimitIncludesAllFourEnclosedTexts() {
        val v = success(run("sqrt(2)")).value as ScientificValue.EnclosedReal
        val count = v.displayText.length + v.lowerText.length + v.upperText.length + v.absoluteErrorText.length
        failure(run("sqrt(2)", budget = ScientificBudget(outputUnits = count - 1)),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals(v.displayText, success(run("sqrt(2)", budget = ScientificBudget(outputUnits = count))).value.displayText)
    }

    @Test fun immediateCancellationBeatsInputAndDeadlineLimits() {
        val req = request("@", budget = ScientificBudget(inputUnits = 0, deadlineMillis = 0),
            cancellation = CancellationToken { true })
        failure(ScientificEngine.evaluateWithClock(req, clock),
            ScientificFailureKind.CANCELLED, ScientificFailureReason.CANCELLED)
    }

    @Test fun deadlineZeroFailsBeforeSyntax() {
        val f = failure(run("@", budget = ScientificBudget(deadlineMillis = 0)),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("DEADLINE", f.limit?.limit)
    }

    @Test fun cancellationAtLastCheckpointRejectsPreviouslyComputedResult() {
        var checks = 0
        val baseline = request("2+3", cancellation = CancellationToken { checks++; false })
        success(ScientificEngine.evaluateWithClock(baseline, clock))
        val terminalCheck = checks
        checks = 0
        val late = request("2+3", cancellation = CancellationToken { ++checks >= terminalCheck })
        failure(ScientificEngine.evaluateWithClock(late, clock),
            ScientificFailureKind.CANCELLED, ScientificFailureReason.CANCELLED)
    }

    @Test fun deadlineAtLastCheckpointRejectsPreviouslyComputedResult() {
        var calls = 0
        val req = request("2+3")
        success(ScientificEngine.evaluateWithClock(req, MonotonicClock { calls++; 0L }))
        val terminalCall = calls
        calls = 0
        val f = failure(ScientificEngine.evaluateWithClock(req,
            MonotonicClock { if (++calls >= terminalCall) 5_000_000_000L else 0L }),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("DEADLINE", f.limit?.limit)
    }

    @Test fun zeroWorkspaceAndOutputHaveBoundedValueFreeFailure() {
        val f = failure(run("1", budget = ScientificBudget(workspaceUnits = 0, outputUnits = 0)),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("WORKSPACE", f.limit?.limit)
    }

    @Test fun precisionPresetsUseOnlyPrescribedFirstPass() {
        for ((p, w) in listOf(ScientificPrecision.P16 to 32, ScientificPrecision.P34 to 50,
            ScientificPrecision.P50 to 66, ScientificPrecision.P100 to 116)) {
            val s = success(run("sqrt(2)", p))
            assertEquals(w, s.metadata.workingDigits)
            assertEquals(1, s.metadata.passes)
            assertEquals(p, s.metadata.precision)
        }
    }

    @Test fun rationalComponentLimitNeverReturnsApproximateFallback() {
        val f = failure(run("1.0041667^360"),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("COMPONENT_BITS", f.limit?.limit)
    }

    @Test fun requestsDoNotShareStateOrCachedAuthority() {
        val a = success(run("sqrt(2)"))
        val b = success(run("sqrt(2)", policy = ScientificVerification.OPTIONAL,
            budget = ScientificBudget(verifierIterations = 0)))
        assertEquals(a.value.displayText, b.value.displayText)
        assertEquals(ScientificCheckStatus.VERIFIED, a.metadata.checkStatus)
        assertEquals(ScientificCheckStatus.NOT_CHECKED, b.metadata.checkStatus)
    }

    private fun claim(c: ScientificPassClaim, records: List<NodeEvidence> = c.candidate.evidence,
        working: Int? = c.candidate.workingDigits, rounded: ScientificIntervals.Rounded? = c.rounded) =
        ScientificPassClaim(ScientificPassCandidate(working, records), rounded)

    private fun lastRecord(c: ScientificPassClaim, result: NumericCandidate = c.candidate.result,
        left: Int = c.candidate.evidence.last().left,
        power: EnclosedPowerEvidence? = c.candidate.evidence.last().power,
        nonsquare: NonsquareWitness? = c.candidate.evidence.last().nonsquare,
        rounded: ScientificIntervals.Rounded? = c.rounded): ScientificPassClaim {
        val r = c.candidate.evidence.last()
        val forged = NodeEvidence(r.nodeIndex, r.kind, r.span, r.tokenSpan, left, r.right, r.rule,
            result, r.leftPromotion, r.rightPromotion, power, nonsquare)
        return claim(c, c.candidate.evidence.dropLast(1) + forged, rounded = rounded)
    }

    private fun interval(c: ScientificPassClaim) =
        (c.candidate.result as NumericCandidate.Enclosed).interval

    private fun enclosed(lower: DirectedDecimals.Decimal, upper: DirectedDecimals.Decimal) =
        NumericCandidate.Enclosed(ScientificIntervals.Interval(lower, upper))

    /** Truthful size metadata, so that only the forged value itself is at fault. */
    private fun endpoint(unscaled: BigInteger, scale: Int = 0): DirectedDecimals.Decimal {
        val value = BigDecimal(unscaled, scale)
        return DirectedDecimals.Decimal(value, unscaled.abs().bitLength().toLong(),
            value.precision(), value.precision() - 1L - scale)
    }

    private fun assertMismatch(name: String, raw: String = "sqrt(2)",
        mode: ScientificExactness = ScientificExactness.ALLOW_APPROXIMATE,
        forge: (ScientificPassClaim) -> ScientificPassClaim) {
        for (policy in ScientificVerification.entries) {
            val outcome = ScientificEngine.evaluateWithClock(
                request(raw, mode = mode, policy = policy), clock, forge)
            val failed = outcome as? ScientificOutcome.Failure
            assertEquals(name, ScientificFailureKind.ERROR, failed?.kind)
            assertEquals(name, ScientificFailureReason.SCIENTIFIC_VERIFICATION_MISMATCH, failed?.reason)
        }
    }

    private fun forgeExactThree(c: ScientificPassClaim) =
        lastRecord(c, result = NumericCandidate.Exact(Rational.of(3)))

    // Finding A04: a disproved claim is an ERROR, whatever the verification policy.
    @Test fun actualVerificationMismatchIsErrorUnderBothPolicies() {
        for (policy in ScientificVerification.entries) {
            val req = request("1+1", policy = policy)
            failure(ScientificEngine.evaluateWithClock(req, clock, ::forgeExactThree),
                ScientificFailureKind.ERROR, ScientificFailureReason.SCIENTIFIC_VERIFICATION_MISMATCH)
        }
    }

    // IR03-04: a List may change its answer even on a single thread.
    @Test fun verifiedPublicationUsesOwnedEvidenceNotCallerList() {
        for (policy in ScientificVerification.entries) {
            var finalReads = 0
            val outcome = ScientificEngine.evaluateWithClock(request("1+1", policy = policy), clock) { c ->
                val honest = c.candidate.evidence
                val wrong = forgeExactThree(c).candidate.evidence.last()
                val hostile = object : AbstractList<NodeEvidence>() {
                    override val size = honest.size
                    override fun get(index: Int): NodeEvidence =
                        if (index != lastIndex || ++finalReads <= 2) honest[index] else wrong
                }
                claim(c, records = hostile)
            }
            val accepted = success(outcome)
            assertEquals(ScientificCheckStatus.VERIFIED, accepted.metadata.checkStatus)
            assertEquals(Rational.of(2), (accepted.value as ScientificValue.ExactReal).rational)
            assertEquals(1, finalReads)
        }
    }

    @Test fun verifiedPowerStepsAreCopiedExactlyOnce() {
        for (policy in ScientificVerification.entries) {
            var stepReads = 0
            val outcome = ScientificEngine.evaluateWithClock(request("sqrt(2)^3", policy = policy), clock) { c ->
                val proof = requireNotNull(c.candidate.evidence.last().power)
                val original = proof.steps
                val hostile = object : AbstractList<PowerStep>() {
                    override val size = original.size
                    override fun get(index: Int): PowerStep {
                        stepReads++
                        check(stepReads <= original.size)
                        return original[index]
                    }
                }
                lastRecord(c, power = EnclosedPowerEvidence(proof.exponent, hostile))
            }
            val accepted = success(outcome)
            assertEquals(ScientificCheckStatus.VERIFIED, accepted.metadata.checkStatus)
            assertEquals("2.828427124746190", accepted.value.displayText)
            assertEquals(2, stepReads)
        }
    }

    // Finding N06: rounding used to read a forged candidate before the checker did, so some of
    // these claims ended as an internal error, an unresolved rounding or a resource limit.
    @Test fun forgedEvidenceIsAMismatchUnderBothPolicies() {
        val two = endpoint(BigInteger.valueOf(2))
        assertMismatch("no evidence") { claim(it, records = emptyList()) }
        assertMismatch("missing final record") { claim(it, records = it.candidate.evidence.dropLast(1)) }
        assertMismatch("repeated final record") {
            claim(it, records = it.candidate.evidence + it.candidate.evidence.last()) }
        assertMismatch("no working precision") { claim(it, working = null) }
        assertMismatch("exact value for an irrational root") {
            lastRecord(it, result = NumericCandidate.Exact(Rational.of(3)), rounded = null) }
        assertMismatch("missing nonsquare witness") { lastRecord(it, nonsquare = null) }
        assertMismatch("cyclic child link") { lastRecord(it, left = it.candidate.evidence.lastIndex) }
        assertMismatch("child link out of range") { lastRecord(it, left = Int.MAX_VALUE) }
        assertMismatch("enclosure for an exact sum", "1+1") { lastRecord(it, result = enclosed(two, two)) }
        assertMismatch("enclosure in an exact-only request", "1+1", ScientificExactness.EXACT_ONLY) {
            lastRecord(it, result = enclosed(two, two)) }
        assertMismatch("precision in an exact-only request", "1+1", ScientificExactness.EXACT_ONLY) {
            claim(it, working = 32) }
    }

    // Finding N06, continued: hostile endpoints reach only the checker's bounded preflight.
    @Test fun forgedIntervalsAreMismatchesUnderBothPolicies() {
        val one = BigInteger.ONE
        assertMismatch("reversed interval") {
            lastRecord(it, result = enclosed(interval(it).upper, interval(it).lower)) }
        assertMismatch("interval too wide to round") {
            lastRecord(it, result = enclosed(endpoint(one), endpoint(BigInteger.valueOf(2)))) }
        assertMismatch("endpoint scale out of range") {
            lastRecord(it, result = enclosed(endpoint(one, 9000), interval(it).upper)) }
        assertMismatch("endpoint of 40000 bits") {
            lastRecord(it, result = enclosed(interval(it).lower, endpoint(one.shiftLeft(40_000)))) }
        assertMismatch("untrue endpoint size") {
            val lower = interval(it).lower
            val untrue = DirectedDecimals.Decimal(lower.value, lower.bits + 1L, lower.digits, lower.adjusted)
            lastRecord(it, result = enclosed(untrue, interval(it).upper))
        }
        assertMismatch("unsound final power step", "sqrt(2)^3") {
            val point = enclosed(interval(it).lower, interval(it).lower)
            val proof = requireNotNull(it.candidate.evidence.last().power)
            val step = proof.steps.last()
            val forged = PowerStep(step.index, step.bitIndex, step.kind, point.interval)
            lastRecord(it, result = point,
                power = EnclosedPowerEvidence(proof.exponent, proof.steps.dropLast(1) + forged))
        }
    }

    // Finding N06, continued: the rounding is part of the claim and can be forged like the rest.
    @Test fun forgedRoundingClaimsAreMismatchesUnderBothPolicies() {
        assertMismatch("missing rounding") { claim(it, rounded = null) }
        assertMismatch("wrong display") {
            val honest = requireNotNull(it.rounded)
            val next = endpoint(honest.value.value.unscaledValue().add(BigInteger.ONE), honest.value.value.scale())
            claim(it, rounded = ScientificIntervals.Rounded(next, honest.absoluteError))
        }
        for (error in listOf(BigInteger.ZERO, BigInteger.ONE)) assertMismatch("error of $error") {
            claim(it, rounded = ScientificIntervals.Rounded(requireNotNull(it.rounded).value, endpoint(error))) }
        assertMismatch("rounding for an exact result", "1+1") {
            claim(it, rounded = ScientificIntervals.Rounded(endpoint(BigInteger.valueOf(2)), endpoint(BigInteger.ZERO))) }
    }

    // Finding N07: a claim for another scheduled precision was checked at that precision and
    // then published under this pass's metadata.
    @Test fun claimForAnotherScheduledPrecisionIsAMismatch() =
        assertMismatch("precision 64 on the first P16 pass") { claim(it, working = 64) }

    @Test fun lateCancellationAndDeadlineOutrankAProvenMismatch() {
        var checks = 0
        failure(ScientificEngine.evaluateWithClock(
            request("1+1", cancellation = CancellationToken { checks++; false }), clock, ::forgeExactThree),
            ScientificFailureKind.ERROR, ScientificFailureReason.SCIENTIFIC_VERIFICATION_MISMATCH)
        val terminalCheck = checks
        checks = 0
        failure(ScientificEngine.evaluateWithClock(
            request("1+1", cancellation = CancellationToken { ++checks >= terminalCheck }), clock, ::forgeExactThree),
            ScientificFailureKind.CANCELLED, ScientificFailureReason.CANCELLED)
        var calls = 0
        failure(ScientificEngine.evaluateWithClock(request("1+1"), MonotonicClock { calls++; 0L }, ::forgeExactThree),
            ScientificFailureKind.ERROR, ScientificFailureReason.SCIENTIFIC_VERIFICATION_MISMATCH)
        val terminalCall = calls
        calls = 0
        val late = failure(ScientificEngine.evaluateWithClock(request("1+1"),
            MonotonicClock { if (++calls >= terminalCall) 5_000_000_000L else 0L }, ::forgeExactThree),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("DEADLINE", late.limit?.limit)
    }

    // Findings A04 and A11: a replaced claim never becomes an unchecked value.
    @Test fun testInjectionCannotIssueUncheckedAuthority() {
        val req = request("1+1", policy = ScientificVerification.OPTIONAL,
            budget = ScientificBudget(verifierOperations = 0))
        failure(ScientificEngine.evaluateWithClock(req, clock, ::forgeExactThree),
            ScientificFailureKind.INCONCLUSIVE, ScientificFailureReason.CHECK_UNAVAILABLE)
    }

    // Finding A04: an internal failure is not an unavailable check.
    @Test fun unexpectedInternalExceptionIsNeverCheckUnavailable() {
        for (policy in ScientificVerification.entries) {
            val req = request("1+1", policy = policy)
            failure(ScientificEngine.evaluateWithClock(req, clock) {
                throw IllegalStateException("synthetic internal failure")
            }, ScientificFailureKind.ERROR, ScientificFailureReason.INTERNAL_ERROR)
        }
    }

    // Finding A04: rounding vectors.
    @Test fun roundingAmbiguityExhaustsScheduleWithoutWrongValue() {
        for (raw in listOf("sqrt(2)*sqrt(2)-2", "sqrt(2)*sqrt(2)*0.50000000000000025",
            "(sqrt(2)*sqrt(2)-2)+1.0000000000000005",
            "sqrt(1.0000000000000005^2+10^-1000)")) {
            failure(run(raw), ScientificFailureKind.INCONCLUSIVE, ScientificFailureReason.ROUNDING_UNRESOLVED)
        }
    }

    // Finding A04: domain vector.
    @Test fun squareRootOfUnresolvedSignRemainsValueFree() {
        failure(run("sqrt(sqrt(2)*sqrt(2)-2)"),
            ScientificFailureKind.INCONCLUSIVE, ScientificFailureReason.DOMAIN_UNRESOLVED)
    }

    // Findings A04 and A06: scale vector. At P100 the exponent of the error bound passes the limit.
    @Test fun extremeScaleVectorAcrossEveryPrecisionPreset() {
        val raw = "(sqrt(2)/10^1000/10^1000)^2"
        for (p in listOf(ScientificPrecision.P16, ScientificPrecision.P34, ScientificPrecision.P50)) {
            val s = success(run(raw, p))
            assertEquals(ScientificCheckStatus.VERIFIED, s.metadata.checkStatus)
            assertEquals(0, (s.value as ScientificValue.EnclosedReal).rounded.compareTo(BigDecimal("2E-4000")))
        }
        val f = failure(run(raw, ScientificPrecision.P100),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("DECIMAL_EXPONENT", f.limit?.limit)
        assertEquals(4096L, f.limit?.ceiling)
        // Independent reviewer predicted the actual error exponent at this vector.
        assertEquals(4115L, f.limit?.measured)
    }

    // Finding A04: component vectors.
    @Test fun exactReducedComponentLimitBoundaryVectors() {
        val s = success(run("10^1000*10^1000*10^466"))
        assertEquals(ScientificCheckStatus.VERIFIED, s.metadata.checkStatus)
        val value = (s.value as ScientificValue.ExactReal).rational
        assertEquals(BigInteger.TEN.pow(2466), value.numerator)
        assertEquals(BigInteger.ONE, value.denominator)
        assertEquals(8192, value.numerator.bitLength())
        val f = failure(run("10^1000*10^1000*10^467"),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("COMPONENT_BITS", f.limit?.limit)
        assertEquals(8192L, f.limit?.ceiling)
        assertEquals(8196L, f.limit?.measured)
    }

    // Finding A04: power and exponent vectors.
    @Test fun exactPowerAndWrittenExponentRefuseWithActualMeasurements() {
        val power = failure(run("1.0041667^360"),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("COMPONENT_BITS", power.limit?.limit)
        assertEquals(8192L, power.limit?.ceiling)
        assertEquals(8374L, power.limit?.measured)
        val literal = failure(run("1e2466"),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("EXPONENT", literal.limit?.limit)
        assertEquals(1000L, literal.limit?.ceiling)
        assertEquals(2466L, literal.limit?.measured)
    }

    // Finding A04: large power vector.
    @Test fun p100LargePowerMatchesIndependentExactOracle() {
        val s = success(run("sqrt(2)^1000", ScientificPrecision.P100))
        assertEquals(ScientificCheckStatus.VERIFIED, s.metadata.checkStatus)
        val target = BigDecimal(BigInteger.ONE.shiftLeft(500)).round(MathContext(100, RoundingMode.HALF_EVEN))
        assertEquals(0, target.compareTo((s.value as ScientificValue.EnclosedReal).rounded))
    }

    // Finding A05: twenty irrational roots must stay within the checker's quota.
    @Test fun twentyIrrationalRootsAtP34MatchIndependentOracle() {
        val raw = (2..24).filter { it !in listOf(4, 9, 16) }.joinToString("+") { "sqrt(" + it + ")" }
        val s = success(run(raw, ScientificPrecision.P34))
        assertEquals(ScientificCheckStatus.VERIFIED, s.metadata.checkStatus)
        assertEquals(0, BigDecimal("70.63378027507814609751902924566828")
            .compareTo((s.value as ScientificValue.EnclosedReal).rounded))
    }

    // Finding A09: neither trailing zeros nor a short text states a number of achieved digits.
    @Test fun roundedDecimalTextDoesNotClaimAchievedDigitCount() {
        val a = success(run("sqrt(2)*sqrt(2)"))
        val b = success(run("(sqrt(2)*sqrt(2)-2)^2+1"))
        assertEquals("2.000000000000000", a.value.displayText)
        assertEquals("1", b.value.displayText)
        assertEquals(ScientificPrecision.P16, a.metadata.precision)
        assertEquals(ScientificPrecision.P16, b.metadata.precision)
        assertEquals(ScientificCheckStatus.VERIFIED, a.metadata.checkStatus)
        assertEquals(ScientificCheckStatus.VERIFIED, b.metadata.checkStatus)
    }

    // The exact value is 5 - 1.25 * 10^(-2k) and smaller terms, so P digits need 2k + P + 2 working digits.
    // Finding N12, continued: only the schedule for 16 digits was tested beyond its first pass.
    @Test fun everyScheduledPrecisionIsUsedOnlyWhenNeeded() {
        fun raw(k: Int) = "(sqrt(10^${2 * k}+1)-10^$k)*10^${k + 1}"
        for ((precision, retries) in listOf(
            ScientificPrecision.P16 to listOf(20 to 64, 40 to 128, 100 to 256),
            ScientificPrecision.P34 to listOf(20 to 100, 60 to 200, 90 to 256),
            ScientificPrecision.P50 to listOf(30 to 132, 60 to 256),
            ScientificPrecision.P100 to listOf(60 to 232, 70 to 256))) {
            for ((index, retry) in retries.withIndex()) {
                val s = success(run(raw(retry.first), precision))
                assertEquals("5." + "0".repeat(precision.significantDigits - 1), s.value.displayText)
                assertEquals(retry.second, s.metadata.workingDigits)
                assertEquals(index + 2, s.metadata.passes)
            }
        }
        failure(run(raw(150)), ScientificFailureKind.INCONCLUSIVE, ScientificFailureReason.ROUNDING_UNRESOLVED)
    }

    @Test fun nearPerfectSquaresNeverGainExactAuthority() {
        val square = success(run("sqrt((10^40+1)^2)")).value as ScientificValue.ExactReal
        assertEquals(Rational.of(BigInteger.TEN.pow(40).add(BigInteger.ONE), BigInteger.ONE), square.rational)
        for (raw in listOf("sqrt((10^40+1)^2+1)", "sqrt((10^40+1)^2-1)", "sqrt(1/((10^40+1)^2+1))")) {
            val s = success(run(raw))
            assertTrue(raw, s.value is ScientificValue.EnclosedReal)
            assertEquals(raw, ScientificCheckStatus.VERIFIED, s.metadata.checkStatus)
        }
    }

    // Adding an enclosed zero makes the first three values exact ties at sixteen digits.
    @Test fun roundedTextHandlesTiesCarriesAndSigns() {
        for ((raw, text) in listOf(
            "0/sqrt(2)+1.0000000000000005" to "1.000000000000000",
            "0/sqrt(2)+1.0000000000000015" to "1.000000000000002",
            "0/sqrt(2)-1.0000000000000015" to "-1.000000000000002",
            "sqrt(99.9999999999999999999)" to "10.00000000000000",
            "-sqrt(2)" to "-1.414213562373095",
            "sqrt(2)/10^1000" to "1.414213562373095E-1000")) {
            val v = success(run(raw)).value as ScientificValue.EnclosedReal
            assertEquals(raw, text, v.displayText)
            assertTrue(raw, v.lower.compareTo(v.upper) <= 0)
            assertTrue(raw, v.absoluteError.compareTo(v.rounded.subtract(v.lower).abs()) >= 0)
            assertTrue(raw, v.absoluteError.compareTo(v.rounded.subtract(v.upper).abs()) >= 0)
        }
        for ((raw, text) in listOf("1/3-1" to "-2/3", "1/(-3)" to "-1/3", "-0" to "0", "0.5-1/2" to "0")) {
            assertEquals(raw, text, (success(run(raw)).value as ScientificValue.ExactReal).displayText)
        }
    }

    @Test fun exponentAndComponentBoundariesHoldForBothSigns() {
        for (raw in listOf("2^1000", "2^-1000", "sqrt(2)^-1000",
            "-(2^1000)*(2^1000)^7*2^191", "-1/((2^1000)^8*2^191)")) {
            assertEquals(raw, ScientificCheckStatus.VERIFIED, success(run(raw)).metadata.checkStatus)
        }
        // BigInteger.bitLength gives 8192 for -2^8192, whose magnitude has 8193 bits.
        for ((raw, limit, measured) in listOf(
            Triple("2^1001", "EXPONENT", 1001L), Triple("2^-1001", "EXPONENT", 1001L),
            Triple("sqrt(2)^1001", "EXPONENT", 1001L),
            Triple("-(2^1000)*(2^1000)^7*2^192", "COMPONENT_BITS", 8193L),
            Triple("1/((2^1000)^8*2^192)", "COMPONENT_BITS", 8193L))) {
            val f = failure(run(raw), ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
            assertEquals(raw, limit, f.limit?.limit)
            assertEquals(raw, measured, f.limit?.measured)
        }
    }

    private fun assertLimited(raw: String, limit: String, ceiling: Long, budget: ScientificBudget) {
        success(run(raw))
        val f = failure(run(raw, budget = budget),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals(limit, f.limit?.limit)
        assertEquals(limit, ceiling, f.limit?.ceiling)
    }

    @Test fun eachEvaluatorQuotaIsReportedByItsOwnName() {
        assertLimited("1+2", "INPUT", 2, ScientificBudget(inputUnits = 2))
        assertLimited("123", "DIGITS", 2, ScientificBudget(literalDigits = 2))
        assertLimited("1e11", "EXPONENT", 10, ScientificBudget(exponentMagnitude = 10))
        assertLimited("1+2", "TOKENS", 2, ScientificBudget(tokens = 2))
        assertLimited("((1))", "GROUPING", 1, ScientificBudget(groupingDepth = 1))
        assertLimited("-1", "AST_DEPTH", 1, ScientificBudget(astDepth = 1))
        assertLimited("1+2", "AST_NODES", 2, ScientificBudget(astNodes = 2))
        assertLimited("2^8", "COMPONENT_BITS", 8, ScientificBudget(componentBits = 8))
        assertLimited("15*17", "TEMPORARY_BITS", 8, ScientificBudget(temporaryBits = 8))
        assertLimited("1+2", "WORKING_DIGITS", 31, ScientificBudget(workingDigits = 31))
        assertLimited("1+2", "OPERATIONS", 0, ScientificBudget(evaluatorOperations = 0))
        assertLimited("1+2", "ITERATIONS", 0, ScientificBudget(evaluatorIterations = 0))
        assertLimited("1+2", "WORKSPACE", 0, ScientificBudget(workspaceUnits = 0))
        assertLimited("1+2", "DEADLINE", 0, ScientificBudget(deadlineMillis = 0))
        assertLimited("1+2", "OUTPUT", 0, ScientificBudget(outputUnits = 0))
    }

    @Test fun eachCheckerQuotaOnlyMakesTheCheckUnavailable() {
        for ((limit, budget) in listOf("OPERATIONS" to ScientificBudget(verifierOperations = 0),
            "ITERATIONS" to ScientificBudget(verifierIterations = 0),
            "TEMPORARY_BITS" to ScientificBudget(verifierBits = 0))) {
            for (raw in listOf("1+2", "sqrt(2)")) {
                val required = failure(run(raw, budget = budget),
                    ScientificFailureKind.INCONCLUSIVE, ScientificFailureReason.CHECK_UNAVAILABLE)
                assertEquals(limit, required.limit?.limit)
                val optional = success(run(raw, policy = ScientificVerification.OPTIONAL, budget = budget))
                assertEquals(ScientificCheckStatus.NOT_CHECKED, optional.metadata.checkStatus)
                assertEquals(limit, optional.metadata.checkUnavailable?.limit)
                assertEquals(success(run(raw)).value.displayText, optional.value.displayText)
            }
        }
    }

    // Finding N12: no test used a unary plus.
    @Test fun unaryPlusIsVerifiedForExactAndEnclosedOperands() {
        for ((raw, text) in listOf("+2" to "2", "+(1/3)" to "1/3", "-(+2)" to "-2", "2^+3" to "8", "+2^2" to "4",
            "+sqrt(2)" to "1.414213562373095")) {
            val s = success(run(raw))
            assertEquals(raw, text, s.value.displayText)
            assertEquals(raw, ScientificCheckStatus.VERIFIED, s.metadata.checkStatus)
        }
    }

    // Finding N12, continued: rounding concerns the whole expression, a domain question one operator.
    @Test fun unresolvedOutcomesPointToTheirCause() {
        val rounding = failure(run("sqrt(2)*sqrt(2)-2"),
            ScientificFailureKind.INCONCLUSIVE, ScientificFailureReason.ROUNDING_UNRESOLVED)
        assertEquals(0, rounding.span?.start)
        assertEquals(17, rounding.span?.endExclusive)
        val domain = failure(run("1+1/(sqrt(2)*sqrt(2)-2)"),
            ScientificFailureKind.INCONCLUSIVE, ScientificFailureReason.DOMAIN_UNRESOLVED)
        assertEquals(3, domain.span?.start)
        assertEquals(4, domain.span?.endExclusive)
    }

    // Finding N12, continued: every other test replaces the clock.
    @Test fun publicEntryUsesTheSystemClock() {
        val s = success(ScientificEngine.evaluate(request("1/3+sqrt(2)")))
        assertEquals("1.747546895706428", s.value.displayText)
        assertEquals(ScientificCheckStatus.VERIFIED, s.metadata.checkStatus)
        val slow = request("1/3+sqrt(2)", budget = ScientificBudget(deadlineMillis = 1),
            cancellation = CancellationToken { Thread.sleep(2); false })
        val f = failure(ScientificEngine.evaluate(slow),
            ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
        assertEquals("DEADLINE", f.limit?.limit)
    }

    // Finding N12, continued: no test read these fields.
    @Test fun metadataRepeatsTheRequestAndTheFixedChoices() {
        val req = request("1/4", ScientificPrecision.P50, ScientificExactness.EXACT_ONLY,
            ScientificVerification.OPTIONAL, ScientificBudget(outputUnits = 100))
        val m = success(ScientificEngine.evaluateWithClock(req, clock)).metadata
        assertEquals(ScientificPrecision.P50, m.precision)
        assertEquals(ScientificExactness.EXACT_ONLY, m.exactness)
        assertEquals(ScientificVerification.OPTIONAL, m.verificationPolicy)
        assertEquals(ScientificBudget(outputUnits = 100), m.budget)
        assertEquals("REAL", m.domain)
        assertEquals("NOT_APPLICABLE", m.angle)
        assertEquals("NONE", m.trace)
        assertEquals("HALF_EVEN", m.rounding)
    }

    @Test fun everyInterruptionPointEndsWithoutAValue() {
        val raw = "1/3+sqrt(2)"
        var readings = 0
        success(ScientificEngine.evaluateWithClock(
            request(raw, cancellation = CancellationToken { readings++; false }), clock))
        assertTrue(readings > 0)
        for (stop in 1..readings) {
            var seen = 0
            failure(ScientificEngine.evaluateWithClock(
                request(raw, cancellation = CancellationToken { ++seen >= stop }), clock),
                ScientificFailureKind.CANCELLED, ScientificFailureReason.CANCELLED)
        }
        readings = 0
        success(ScientificEngine.evaluateWithClock(request(raw), MonotonicClock { readings++; 0L }))
        // The first reading is the start time itself.
        for (stop in 2..readings) {
            var seen = 0
            val f = failure(ScientificEngine.evaluateWithClock(request(raw),
                MonotonicClock { if (++seen >= stop) 5_000_000_000L else 0L }),
                ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT)
            assertEquals("DEADLINE", f.limit?.limit)
        }
    }
}
