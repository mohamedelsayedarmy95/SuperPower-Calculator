package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger

/**
 * Findings A01 to A11 are listed in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01.md, findings
 * N01 to N10 in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md.
 */
class IndependentCertificateTest {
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

    private fun run(raw: String, precision: ScientificPrecision = ScientificPrecision.P16,
        working: Int = 32, budget: ScientificBudget = ScientificBudget(),
        mode: ScientificExactness = ScientificExactness.ALLOW_APPROXIMATE,
        block: (ScientificRequest, ScientificPassCandidate, ScientificIntervals, NumericLedger) -> Unit) {
        val request = ScientificRequest(raw, "proof-test", ScientificProfile.REAL_LITERAL_V1,
            precision, mode, ScientificVerification.REQUIRED, budget)
        val ledger = NumericLedger(budget, request.cancellation, clock)
        val source = NumericArena(ledger, NumericLane.EVALUATOR)
        val pass = NumericArena(ledger, NumericLane.EVALUATOR)
        try {
            val tree = ScientificParser(source).parse(ScientificLexer(request, source).scan())
            val candidate = ScientificEvaluator(request, pass,
                if (mode == ScientificExactness.EXACT_ONLY) null else working).evaluate(tree)
            block(request, candidate, ScientificIntervals(pass, working), ledger)
        } finally {
            pass.close()
            source.close()
            assertEquals(0L, ledger.heldUnits)
        }
    }

    private fun check(req: ScientificRequest, c: ScientificPassCandidate,
        rounded: ScientificIntervals.Rounded?, ledger: NumericLedger) {
        val before = ledger.heldUnits
        val verifier = NumericArena(ledger, NumericLane.VERIFIER)
        try {
            IndependentCertificateChecker(req, verifier).check(c, rounded)
        } finally {
            verifier.close()
            assertEquals(before, ledger.heldUnits)
        }
    }

    private fun round(req: ScientificRequest, c: ScientificPassCandidate, m: ScientificIntervals) =
        (c.result as? NumericCandidate.Enclosed)?.let { m.rounded(it.interval, req.precision.significantDigits) }

    private fun good(raw: String) = run(raw) { req, c, m, ledger ->
        check(req, c, round(req, c, m), ledger)
        assertTrue(ledger.operations(NumericLane.VERIFIER) > 0)
    }

    private fun altered(r: NodeEvidence, result: NumericCandidate = r.result,
        rule: NumericRule = r.rule, span: ScientificSpan = r.span,
        token: ScientificSpan = r.tokenSpan, left: Int = r.left, right: Int = r.right,
        index: Int = r.nodeIndex, promotion: ScientificIntervals.Interval? = r.leftPromotion,
        power: EnclosedPowerEvidence? = r.power, nonsquare: NonsquareWitness? = r.nonsquare): NodeEvidence =
        NodeEvidence(index, r.kind, span, token, left, right, rule, result,
            promotion, r.rightPromotion, power, nonsquare)

    private fun replace(c: ScientificPassCandidate, index: Int, node: NodeEvidence): ScientificPassCandidate {
        val records = c.evidence.toMutableList()
        records[index] = node
        return ScientificPassCandidate(c.workingDigits, records)
    }

    private fun decimal(m: ScientificIntervals, text: String): DirectedDecimals.Decimal {
        val v = BigDecimal(text)
        return m.decimals.decimal(v.unscaledValue(), v.scale())
    }

    private fun interval(m: ScientificIntervals, lo: String, hi: String) =
        m.interval(decimal(m, lo), decimal(m, hi))

    @Test fun exactOperationsAndIndependentGrammar() {
        for (raw in listOf("2^3^2", "-2^2", "(-2)^2", "2^-3^2", "8÷4×2−1+3",
            "sqrt(81/16)", "١e−٣+0.009", "sqrt (٤)/٣", "1+\r\n\t٢e−٣",
            "000.00123000e+3", "0e0001000", "2^--3")) good(raw)
    }

    @Test fun exactOnlyProofHasNoRoundedClaim() =
        run("sqrt(81/16)", mode = ScientificExactness.EXACT_ONLY) { req, c, _, ledger ->
            check(req, c, null, ledger)
        }

    @Test fun intervalProofsIncludeAllOperationsAndNamedIdentities() {
        for (raw in listOf("sqrt(2)", "-sqrt(2)", "1/3+sqrt(2)", "sqrt(2)-1/3",
            "sqrt(2)*sqrt(3)", "sqrt(2)/(-sqrt(3))", "sqrt(sqrt(2))",
            "0*sqrt(2)", "sqrt(2)^0", "0/sqrt(2)", "sqrt(0/sqrt(2))",
            "sqrt(2)^13", "sqrt(2)^-5", "sqrt(2)^1")) good(raw)
    }

    @Test fun largePowerProofAndP100RoundingTarget() =
        run("sqrt(2)^1000", ScientificPrecision.P100, 116) { req, c, m, ledger ->
            check(req, c, round(req, c, m), ledger)
        }

    @Test fun wrongLiteralIsRejectedEvenWhenStructureMatches() = run("2+3") { req, c, _, ledger ->
        val bad = replace(c, 0, altered(c.evidence[0], result = NumericCandidate.Exact(Rational.of(4))))
        expect<ScientificVerificationMismatch> { check(req, bad, null, ledger) }
    }

    // Finding N08: with no quota left to rebuild the digits, a literal claim that its own value
    // or attached evidence already disproves is still a mismatch, and only an honest one is unchecked.
    @Test fun disprovedLiteralClaimIsNotReportedAsUnchecked() =
        run("123456789012345678901234567890", budget = ScientificBudget(verifierOperations = 0)) { req, c, _, ledger ->
            val r = c.evidence[0]
            for (forged in listOf(altered(r, result = NumericCandidate.Exact(Rational.of(-1))),
                altered(r, nonsquare = NonsquareWitness(RootComponent.NUMERATOR, BigInteger.ONE)))) {
                expect<ScientificVerificationMismatch> { check(req, replace(c, 0, forged), null, ledger) }
            }
            expect<CheckUnavailable> { check(req, c, null, ledger) }
        }

    @Test fun wrongExactArithmeticWithCorrectLiteralsIsRejected() = run("2+3") { req, c, _, ledger ->
        val bad = replace(c, c.evidence.lastIndex, altered(c.evidence.last(),
            result = NumericCandidate.Exact(Rational.of(6))))
        expect<ScientificVerificationMismatch> { check(req, bad, null, ledger) }
    }

    @Test fun changedOperatorSpanAndSourceIdentityAreRejected() = run("1+2") { req, c, _, ledger ->
        val r = c.evidence.last()
        val s = r.tokenSpan
        val forged = ScientificSpan("other", s.start, s.endExclusive, s.line, s.column, s.endLine, s.endColumn)
        val bad = replace(c, c.evidence.lastIndex, altered(r, token = forged))
        expect<ScientificVerificationMismatch> { check(req, bad, null, ledger) }
    }

    @Test fun alteredRawCoordinatesAreRejected() = run("1+\r\n2") { req, c, _, ledger ->
        val r = c.evidence[1]
        val s = r.span
        val forged = ScientificSpan(s.sourceId, s.start, s.endExclusive, s.line + 1, s.column, s.endLine, s.endColumn)
        val bad = replace(c, 1, altered(r, span = forged))
        expect<ScientificVerificationMismatch> { check(req, bad, null, ledger) }
    }

    @Test fun swappedChildLinksAreRejectedEvenForCommutativeOperator() = run("1+2") { req, c, _, ledger ->
        val r = c.evidence.last()
        val bad = replace(c, c.evidence.lastIndex, altered(r, left = r.right, right = r.left))
        expect<ScientificVerificationMismatch> { check(req, bad, null, ledger) }
    }

    @Test fun missingDuplicateAndOrphanEvidenceIsRejected() = run("1+2") { req, c, _, ledger ->
        for (records in listOf(c.evidence.dropLast(1), c.evidence + c.evidence.last(),
            c.evidence.mapIndexed { i, r -> if (i == 1) c.evidence[0] else r })) {
            expect<ScientificVerificationMismatch> {
                check(req, ScientificPassCandidate(c.workingDigits, records), null, ledger)
            }
        }
    }

    @Test fun negativeExactRootCannotClaimARealSuccess() = run("sqrt(4)") { req, c, _, ledger ->
        val bad = replace(c, c.evidence.lastIndex, altered(c.evidence.last(),
            result = NumericCandidate.Exact(Rational.of(-2))))
        expect<ScientificVerificationMismatch> { check(req, bad, null, ledger) }
    }

    // Finding A05: a perfect square has no valid nonsquare witness.
    @Test fun perfectSquareCannotBeDowngradedToIrrationalRoot() = run("sqrt(4)") { req, c, m, ledger ->
        for ((component, floor) in listOf(RootComponent.NUMERATOR to 1L, RootComponent.NUMERATOR to 2L,
            RootComponent.DENOMINATOR to 0L, RootComponent.DENOMINATOR to 1L)) {
            val witness = NonsquareWitness(component, BigInteger.valueOf(floor))
            val bad = replace(c, c.evidence.lastIndex, altered(c.evidence.last(),
                rule = NumericRule.IRRATIONAL_ROOT, result = NumericCandidate.Enclosed(interval(m, "2", "2")),
                nonsquare = witness))
            expect<ScientificVerificationMismatch> { check(req, bad, round(req, bad, m), ledger) }
        }
    }

    @Test fun narrowRootIsRejectedDespiteIdenticalDisplayedDigits() = run("sqrt(2)") { req, c, m, ledger ->
        val actual = (c.result as NumericCandidate.Enclosed).interval
        val narrowed = m.interval(actual.lower, actual.lower)
        val bad = replace(c, c.evidence.lastIndex, altered(c.evidence.last(),
            result = NumericCandidate.Enclosed(narrowed)))
        val original = requireNotNull(round(req, c, m))
        val forged = requireNotNull(round(req, bad, m))
        assertEquals(0, original.value.value.compareTo(forged.value.value))
        expect<ScientificVerificationMismatch> { check(req, bad, forged, ledger) }
    }

    @Test fun missingOrUnsoundExactPromotionIsRejected() = run("1/3+sqrt(2)") { req, c, m, ledger ->
        for (promotion in listOf(null, interval(m, "0.33", "0.33"))) {
            val bad = replace(c, c.evidence.lastIndex, altered(c.evidence.last(), promotion = promotion))
            expect<ScientificVerificationMismatch> { check(req, bad, round(req, c, m), ledger) }
        }
    }

    @Test fun singletonEnclosureCannotBeForgedIntoExactZero() = run("0/sqrt(2)") { req, c, _, ledger ->
        val bad = replace(c, c.evidence.lastIndex, altered(c.evidence.last(),
            rule = NumericRule.EXACT_ZERO_PRODUCT, result = NumericCandidate.Exact(Rational.ZERO)))
        expect<ScientificVerificationMismatch> { check(req, bad, null, ledger) }
    }

    @Test fun forgedEndpointMetadataIsRejected() = run("sqrt(2)") { req, c, m, ledger ->
        val actual = (c.result as NumericCandidate.Enclosed).interval
        val lo = actual.lower
        val fake = DirectedDecimals.Decimal(lo.value, lo.bits + 1L, lo.digits, lo.adjusted)
        val bad = replace(c, c.evidence.lastIndex, altered(c.evidence.last(),
            result = NumericCandidate.Enclosed(ScientificIntervals.Interval(fake, actual.upper))))
        expect<ScientificVerificationMismatch> { check(req, bad, round(req, c, m), ledger) }
    }

    @Test fun wrongPowerStepOrderOrMissingReciprocalIsRejected() = run("sqrt(2)^-5") { req, c, m, ledger ->
        val r = c.evidence.last()
        val power = requireNotNull(r.power)
        for (steps in listOf(power.steps.reversed(), power.steps.dropLast(1))) {
            val bad = replace(c, c.evidence.lastIndex,
                altered(r, power = EnclosedPowerEvidence(power.exponent, steps)))
            expect<ScientificVerificationMismatch> { check(req, bad, round(req, c, m), ledger) }
        }
    }

    @Test fun forgedIntermediateSquareIsRejectedEvenWithOriginalFinalResult() = run("sqrt(2)^13") { req, c, m, ledger ->
        val r = c.evidence.last()
        val power = requireNotNull(r.power)
        val first = power.steps.first()
        val steps = power.steps.toMutableList()
        steps[0] = PowerStep(first.index, first.bitIndex, first.kind, interval(m, "2", "2"))
        val bad = replace(c, c.evidence.lastIndex, altered(r, power = EnclosedPowerEvidence(power.exponent, steps)))
        expect<ScientificVerificationMismatch> { check(req, bad, round(req, c, m), ledger) }
    }

    @Test fun wrongDisplayOrTooSmallErrorIsRejected() = run("sqrt(2)") { req, c, m, ledger ->
        val original = requireNotNull(round(req, c, m))
        val wrong = ScientificIntervals.Rounded(decimal(m, "1.414213562373096"), original.absoluteError)
        val tiny = ScientificIntervals.Rounded(original.value, decimal(m, "0"))
        for (claim in listOf(wrong, tiny)) {
            expect<ScientificVerificationMismatch> { check(req, c, claim, ledger) }
        }
    }

    @Test fun inflatedErrorIsNotAnOutwardRoundedMaximum() = run("sqrt(2)") { req, c, m, ledger ->
        val original = requireNotNull(round(req, c, m))
        val forged = ScientificIntervals.Rounded(original.value, decimal(m, "1"))
        expect<ScientificVerificationMismatch> { check(req, c, forged, ledger) }
    }

    @Test fun roundingTieCannotBeClaimedForTheOddNeighbour() =
        run("0/sqrt(2)+1.0000000000000005") { req, c, m, ledger ->
            val even = requireNotNull(round(req, c, m))
            assertEquals(0, even.value.value.compareTo(BigDecimal.ONE))
            check(req, c, even, ledger)
            val odd = ScientificIntervals.Rounded(decimal(m, "1.000000000000001"), even.absoluteError)
            expect<ScientificVerificationMismatch> { check(req, c, odd, ledger) }
        }

    @Test fun verifierQuotaIsUnavailableNotMismatchOrSharedFailure() =
        run("sqrt(2)", budget = ScientificBudget(verifierOperations = 0)) { req, c, m, ledger ->
            val rounded = round(req, c, m)
            expect<CheckUnavailable> { check(req, c, rounded, ledger) }
            ledger.checkpoint()
        }

    @Test fun verifierIterationQuotaIsUnavailableAndPreservesSharedLedger() =
        run("1+2", budget = ScientificBudget(verifierIterations = 0)) { req, c, _, ledger ->
            expect<CheckUnavailable> { check(req, c, null, ledger) }
            ledger.checkpoint()
        }

    @Test fun tightSquareMustContainZeroWhenBaseStraddlesZero() =
        run("(sqrt(2)*sqrt(2)-2)^2+1") { req, c, m, ledger ->
            val original = requireNotNull(round(req, c, m))
            check(req, c, original, ledger)
            val index = c.evidence.indexOfFirst { it.rule == NumericRule.ENCLOSED_POWER }
            val node = c.evidence[index]
            val proof = requireNotNull(node.power)
            val step = proof.steps.single()
            val narrowed = m.interval(step.result.upper, step.result.upper)
            val badStep = PowerStep(step.index, step.bitIndex, step.kind, narrowed)
            val bad = replace(c, index, altered(node, power = EnclosedPowerEvidence(proof.exponent, listOf(badStep))))
            expect<ScientificVerificationMismatch> { check(req, bad, original, ledger) }
        }

    @Test fun unapprovedWorkingPrecisionCannotBeUsedToClaimVerification() =
        run("1+2") { req, c, _, ledger ->
            val bad = ScientificPassCandidate(33, c.evidence)
            expect<ScientificVerificationMismatch> { check(req, bad, null, ledger) }
        }

    @Test fun rawSourceIsRereadAndUnsupportedInputCannotBorrowEvidence() =
        run("1+2") { req, c, _, ledger ->
            val different = ScientificRequest("1(2)", req.sourceId, req.profile, req.precision,
                req.exactness, req.verification, req.budget, req.cancellation)
            expect<ScientificVerificationMismatch> { check(different, c, null, ledger) }
        }

    @Test fun verifierBitQuotaIsUnavailableNotMismatch() =
        run("123456789", budget = ScientificBudget(verifierBits = 8)) { req, c, _, ledger ->
            expect<CheckUnavailable> { check(req, c, null, ledger) }
            ledger.checkpoint()
        }

    // Finding A05: a witness costs two squares and two comparisons, not a second root search.
    @Test fun largeNonsquareWitnessesAreIndependentlyVerified() {
        for (raw in listOf("sqrt(1e999)", "sqrt(1e-999)", "sqrt(2/3)", "sqrt(4/3)", "sqrt(3/4)"))
            good(raw)
        val term = "sqrt(" + "1".repeat(100) + ")"
        good(List(20) { term }.joinToString("+"))
    }

    // Finding A05: a root record without its proof is refused.
    @Test fun missingOrInvalidNonsquareWitnessIsRejected() = run("sqrt(2)") { req, c, m, ledger ->
        val r = c.evidence.last()
        val rounded = round(req, c, m)
        for (witness in listOf(null, NonsquareWitness(RootComponent.NUMERATOR, BigInteger.ZERO),
            NonsquareWitness(RootComponent.NUMERATOR, BigInteger.valueOf(2)),
            NonsquareWitness(RootComponent.NUMERATOR, BigInteger.ONE.negate()))) {
            val bad = replace(c, c.evidence.lastIndex, altered(r, nonsquare = witness))
            expect<ScientificVerificationMismatch> { check(req, bad, rounded, ledger) }
        }
    }

    // Finding A05: the witness must name the component that is not a square.
    @Test fun nonsquareWitnessMustIdentifyActualNonsquareComponent() = run("sqrt(4/3)") { req, c, m, ledger ->
        val r = c.evidence.last()
        assertEquals(RootComponent.DENOMINATOR, requireNotNull(r.nonsquare).component)
        val bad = replace(c, c.evidence.lastIndex, altered(r,
            nonsquare = NonsquareWitness(RootComponent.NUMERATOR, BigInteger.valueOf(2))))
        expect<ScientificVerificationMismatch> { check(req, bad, round(req, c, m), ledger) }
    }

    // Finding A05: a witness belongs to an irrational root only.
    @Test fun nonsquareWitnessOnNonRootNodeIsRejected() = run("1+2") { req, c, _, ledger ->
        val bad = replace(c, c.evidence.lastIndex, altered(c.evidence.last(),
            nonsquare = NonsquareWitness(RootComponent.NUMERATOR, BigInteger.ONE)))
        expect<ScientificVerificationMismatch> { check(req, bad, null, ledger) }
    }

    // Finding A07: a claim's size is checked before any arithmetic on it.
    @Test fun oversizedForgedClaimsAreMismatchBeforeVerifierAllocation() {
        val budget = ScientificBudget(componentBits = 1000, verifierBits = 1000)
        val ledger = NumericLedger(budget, clock = clock)
        val arena = NumericArena(ledger, NumericLane.VERIFIER)
        try {
            val math = IndependentArithmetic(arena, 32)
            for (coefficient in listOf(BigInteger.ONE.shiftLeft(40000), BigInteger.ONE.shiftLeft(40000).negate(),
                BigInteger.ONE.shiftLeft(851).negate())) {
                val forged = DirectedDecimals.Decimal(BigDecimal(coefficient, 0), 1L, 1, 0L)
                expect<ScientificVerificationMismatch> { math.decimal(forged) }
            }
            for (value in listOf(BigInteger.ONE.shiftLeft(5000), BigInteger.ONE.shiftLeft(5000).negate(),
                BigInteger.ONE.shiftLeft(1000).negate())) {
                expect<ScientificVerificationMismatch> { math.exact(Rational.of(value, BigInteger.ONE)) }
            }
            assertEquals(0, ledger.operations(NumericLane.VERIFIER))
        } finally {
            arena.close()
        }
    }

    @Test fun cancellationBeforeIndependentCheckOverridesCandidate() {
        var cancelled = false
        val req = ScientificRequest("1", "proof-test", ScientificProfile.REAL_LITERAL_V1,
            ScientificPrecision.P16, ScientificExactness.EXACT_ONLY, ScientificVerification.REQUIRED,
            cancellation = CancellationToken { cancelled })
        val ledger = NumericLedger(req.budget, req.cancellation, clock)
        val source = NumericArena(ledger, NumericLane.EVALUATOR)
        val pass = NumericArena(ledger, NumericLane.EVALUATOR)
        try {
            val c = ScientificEvaluator(req, pass, null).evaluate(
                ScientificParser(source).parse(ScientificLexer(req, source).scan()))
            cancelled = true
            expect<NumericCancelled> { check(req, c, null, ledger) }
        } finally {
            pass.close()
            source.close()
        }
        assertEquals(0L, ledger.heldUnits)
    }

    // Finding A04: a certificate may be wider than the best enclosure if it is sound.
    @Test fun widerButSoundRootCertificateCanVerify() = run("sqrt(2)") { req, candidate, m, ledger ->
        val actual = (candidate.result as NumericCandidate.Enclosed).interval
        val ten = BigDecimal.TEN
        val lower = actual.lower.value.subtract(actual.lower.value.ulp().multiply(ten))
        val upper = actual.upper.value.add(actual.upper.value.ulp().multiply(ten))
        val widened = m.interval(m.decimals.decimal(lower.unscaledValue(), lower.scale()),
            m.decimals.decimal(upper.unscaledValue(), upper.scale()))
        val r = candidate.evidence.last()
        val widenedCandidate = replace(candidate, candidate.evidence.lastIndex,
            altered(r, result = NumericCandidate.Enclosed(widened)))
        val originalRounded = requireNotNull(round(req, candidate, m))
        val widerRounded = requireNotNull(round(req, widenedCandidate, m))
        assertEquals(0, originalRounded.value.value.compareTo(widerRounded.value.value))
        check(req, widenedCandidate, widerRounded, ledger)
    }

    // Finding A04: a quota that ends in the middle of a proof leaves the result unchecked.
    @Test fun partialVerifierQuotasDoNotMasqueradeAsMismatch() =
        run("1/3+sqrt(2)") { req, candidate, m, ledger ->
            val rounded = requireNotNull(round(req, candidate, m))
            check(req, candidate, rounded, ledger)
            val n = ledger.operations(NumericLane.VERIFIER)
            assertTrue(n > 2)
            val expected = rounded.value.value.toString()
            for (limit in listOf(0, 1, n/2, n-1, n)) {
                for (policy in ScientificVerification.entries) {
                    val fresh = ScientificRequest(req.expression, req.sourceId, req.profile,
                        req.precision, req.exactness, policy, req.budget.copy(verifierOperations = limit))
                    val outcome = ScientificEngine.evaluateWithClock(fresh, clock)
                    if (limit < n && policy == ScientificVerification.REQUIRED) {
                        val f = outcome as ScientificOutcome.Failure
                        assertEquals(ScientificFailureKind.INCONCLUSIVE, f.kind)
                        assertEquals(ScientificFailureReason.CHECK_UNAVAILABLE, f.reason)
                    } else {
                        val s = outcome as ScientificOutcome.Success
                        assertEquals(expected, s.value.displayText)
                        assertEquals(if (limit == n) ScientificCheckStatus.VERIFIED else ScientificCheckStatus.NOT_CHECKED,
                            s.metadata.checkStatus)
                    }
                }
            }
        }

}
