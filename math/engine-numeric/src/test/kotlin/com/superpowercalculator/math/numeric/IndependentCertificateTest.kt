package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/**
 * Findings A01 to A11 are listed in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01.md, findings
 * N01 to N10 in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md, and
 * finding N12 in docs/reports/CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02.md.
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
        power: EnclosedPowerEvidence? = r.power, nonsquare: NonsquareWitness? = r.nonsquare,
        kind: ScientificNodeKind = r.kind,
        rightPromotion: ScientificIntervals.Interval? = r.rightPromotion): NodeEvidence =
        NodeEvidence(index, kind, span, token, left, right, rule, result,
            promotion, rightPromotion, power, nonsquare)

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
        run("123456789012345678901234567890", budget = ScientificBudget(componentBits = 128, verifierOperations = 0)) { req, c, m, ledger ->
            val r = c.evidence[0]
            val one = interval(m, "1", "1")
            // IR03-05: valid Rational, but one bit beyond this request's component ceiling.
            val oversized = BigInteger.ONE.shiftLeft(128)
            assertEquals(129, oversized.bitLength())
            for (forged in listOf(altered(r, result = NumericCandidate.Exact(Rational.of(-1))),
                altered(r, result = NumericCandidate.Exact(Rational.of(oversized, BigInteger.ONE))),
                altered(r, result = NumericCandidate.Exact(Rational.of(BigInteger.ONE, oversized))),
                altered(r, result = NumericCandidate.Enclosed(one)), altered(r, rule = NumericRule.GROUP),
                altered(r, promotion = one), altered(r, rightPromotion = one),
                altered(r, power = EnclosedPowerEvidence(1, emptyList())),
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

    private fun exact(value: Long) = NumericCandidate.Exact(Rational.of(value))

    private fun enclosure(r: NodeEvidence) = (r.result as NumericCandidate.Enclosed).interval

    private fun asked(like: ScientificRequest, raw: String = like.expression, budget: ScientificBudget = like.budget) =
        ScientificRequest(raw, like.sourceId, like.profile, like.precision, like.exactness, like.verification, budget)

    /** The rounding is derived from the forged result, so only the forged field is left to refuse. */
    private fun assertRefused(name: String, req: ScientificRequest, c: ScientificPassCandidate,
        m: ScientificIntervals, ledger: NumericLedger) {
        val outcome = runCatching { check(req, c, round(req, c, m), ledger) }.exceptionOrNull()
        assertTrue("$name: $outcome", outcome is ScientificVerificationMismatch)
    }

    /** The honest final record passes and none of its forged versions does. */
    private fun refuseFinalRecords(raw: String,
        forge: (NodeEvidence, ScientificIntervals) -> Map<String, NodeEvidence>) =
        run(raw) { req, c, m, ledger ->
            check(req, c, round(req, c, m), ledger)
            for ((name, record) in forge(c.evidence.last(), m))
                assertRefused("$raw $name", req, replace(c, c.evidence.lastIndex, record), m, ledger)
        }

    // Finding N12: many of the checks behind the following tests could be removed without failing
    // another test. Each test forges one field and keeps the rest of the claim consistent with it.
    @Test fun everyRuleRefusesAnotherNameAndForeignEvidence() {
        val sources = mapOf("2" to NumericRule.LITERAL, "(2)" to NumericRule.GROUP,
            "+2" to NumericRule.UNARY_PLUS, "-2" to NumericRule.EXACT_NEGATE,
            "-sqrt(2)" to NumericRule.ENCLOSED_NEGATE, "1+2" to NumericRule.EXACT_BINARY,
            "sqrt(2)+sqrt(3)" to NumericRule.ENCLOSED_BINARY, "0*sqrt(2)" to NumericRule.EXACT_ZERO_PRODUCT,
            "sqrt(4)" to NumericRule.EXACT_ROOT, "sqrt(2)" to NumericRule.IRRATIONAL_ROOT,
            "sqrt(sqrt(2))" to NumericRule.ENCLOSED_ROOT, "2^3" to NumericRule.EXACT_POWER,
            "sqrt(2)^2" to NumericRule.ENCLOSED_POWER, "sqrt(2)^0" to NumericRule.NONZERO_ENCLOSED_POWER_ZERO)
        assertEquals(NumericRule.entries.toSet(), sources.values.toSet())
        for ((raw, rule) in sources) refuseFinalRecords(raw) { r, m ->
            assertEquals(raw, rule, r.rule)
            val one = interval(m, "1", "1")
            buildMap<String, NodeEvidence> {
                for (other in NumericRule.entries) if (other != rule) put("as $other", altered(r, rule = other))
                put("with a left promotion", altered(r, promotion = one))
                put("with a right promotion", altered(r, rightPromotion = one))
                if (rule != NumericRule.ENCLOSED_POWER)
                    put("with a power proof", altered(r, power = EnclosedPowerEvidence(1, emptyList())))
                if (rule != NumericRule.IRRATIONAL_ROOT)
                    put("with a witness",
                        altered(r, nonsquare = NonsquareWitness(RootComponent.NUMERATOR, BigInteger.ONE)))
            }
        }
    }

    // Finding N12, continued.
    @Test fun everyExactRuleRefusesAnotherValue() {
        for ((raw, value) in listOf("(2)" to 3L, "+2" to 3L, "-2" to 2L, "1+2" to 7L, "1-2" to 7L, "2*3" to 7L,
            "6/3" to 7L, "0*sqrt(2)" to 1L, "sqrt(4)" to 3L, "2^3" to 9L, "2^-3" to 8L, "sqrt(2)^0" to 2L))
            refuseFinalRecords(raw) { r, _ -> mapOf("as $value" to altered(r, result = exact(value))) }
    }

    // Finding N12, continued: even the true value is refused under the other kind of authority.
    @Test fun exactAndEnclosedAuthorityAreNotInterchangeable() {
        for ((raw, value) in listOf("(sqrt(2)^2)" to 2L, "+sqrt(2)^2" to 2L, "-sqrt(2)^2" to -2L,
            "sqrt(2)*sqrt(2)" to 2L, "sqrt(sqrt(2)^4)" to 2L, "sqrt(2)^2" to 2L))
            refuseFinalRecords(raw) { r, _ -> mapOf("as exact" to altered(r, result = exact(value))) }
        for ((raw, value) in listOf("2" to "2", "(2)" to "2", "+2" to "2", "-2" to "-2", "1+2" to "3",
            "0*sqrt(2)" to "0", "sqrt(4)" to "2", "2^3" to "8", "sqrt(2)^0" to "1"))
            refuseFinalRecords(raw) { r, m ->
                mapOf("as an enclosure" to altered(r, result = NumericCandidate.Enclosed(interval(m, value, value))))
            }
    }

    private fun nudged(m: ScientificIntervals, d: DirectedDecimals.Decimal, units: Long) =
        m.decimals.decimal(d.value.unscaledValue().add(BigInteger.valueOf(units)), d.scale)

    /** The last step of a power is its result, so both are forged alike. */
    private fun withEnclosure(r: NodeEvidence, forged: ScientificIntervals.Interval): NodeEvidence {
        val result = NumericCandidate.Enclosed(forged)
        val proof = r.power ?: return altered(r, result = result)
        val step = proof.steps.last()
        return altered(r, result = result, power = EnclosedPowerEvidence(proof.exponent,
            proof.steps.dropLast(1) + PowerStep(step.index, step.bitIndex, step.kind, forged)))
    }

    // Finding N12, continued: cancellation leaves these operands 23 or 24 digits, so in most results
    // each end is fixed by a corner of its own.
    @Test fun everyEnclosureIsRefusedWhenOneEndIsAUnitTooNarrow() {
        val a = "(sqrt(2)-1.4142135)"
        val b = "(sqrt(3)-1.7320508)"
        for (raw in listOf("-$a", "$a+$b", "$a-$b", "$a*$b", "-$a*$b", "$a/$b", "-$a/$b", "sqrt(2)", "sqrt$a",
            "$a^2", "(-$a)^2", "$a^3", "$a^-1", "1+$a", "1/$a"))
            refuseFinalRecords(raw) { r, m ->
                val own = enclosure(r)
                mapOf("with a raised lower end" to withEnclosure(r, m.interval(nudged(m, own.lower, 1), own.upper)),
                    "with a lowered upper end" to withEnclosure(r, m.interval(own.lower, nudged(m, own.upper, -1))))
            }
    }

    // Finding N12, continued: these results repeat an enclosure that is already proved.
    @Test fun aRepeatedEnclosureMayNotEvenBecomeWider() {
        for (raw in listOf("(sqrt(2))", "+sqrt(2)", "sqrt(2)^1", "sqrt(2)^3")) refuseFinalRecords(raw) { r, m ->
            val own = enclosure(r)
            mapOf("lowered" to m.interval(nudged(m, own.lower, -1), own.upper),
                "raised" to m.interval(own.lower, nudged(m, own.upper, 1)))
                .mapValues { (_, wider) -> altered(r, result = NumericCandidate.Enclosed(wider)) }
        }
    }

    /** Honest evidence for one source, edited to claim another source with the same layout. */
    private fun refuseBorrowed(claimed: String, evaluated: String,
        edit: (MutableList<NodeEvidence>, ScientificIntervals) -> Unit = { _, _ -> }) =
        run(evaluated) { req, c, m, ledger ->
            val records = c.evidence.toMutableList()
            edit(records, m)
            assertRefused("$claimed from $evaluated", asked(req, claimed),
                ScientificPassCandidate(c.workingDigits, records), m, ledger)
        }

    private fun MutableList<NodeEvidence>.claim(index: Int, result: NumericCandidate) {
        this[index] = altered(this[index], result = result)
    }

    // Finding N12, continued.
    @Test fun evidenceComputedForAnotherSourceIsRefused() {
        for ((claimed, evaluated) in listOf("2+3" to "2+4", "0.5" to "0.7", "5e1" to "5e2", "0" to "1", "1" to "2",
            "1-2" to "1+2")) refuseBorrowed(claimed, evaluated)
        refuseBorrowed("1+sqrt(2)", "2+sqrt(2)") { records, _ -> records.claim(0, exact(1)) }
        for ((claimed, evaluated) in listOf("0/0" to "0/1", "0^0" to "0^1"))
            refuseBorrowed(claimed, evaluated) { records, _ ->
                records.claim(1, exact(0))
                records.claim(2, exact(1))
            }
        refuseBorrowed("2^(1/2)", "2^(1/1)") { records, _ ->
            val half = NumericCandidate.Exact(Rational.of(1, 2))
            records.claim(2, exact(2))
            records.claim(3, half)
            records.claim(4, half)
        }
        // The low 32 bits of this exponent are 1.
        refuseBorrowed("2^4294967297", "2^0000000001") { records, _ -> records.claim(1, exact(4_294_967_297L)) }
    }

    // Finding N12, continued: an enclosure that reaches zero proves neither x^0 = 1 nor a quotient.
    @Test fun enclosureThatReachesZeroIsNoProofOfANonzeroValue() {
        val zero = "(sqrt(2)*sqrt(2)-2)"
        for (base in listOf(zero, "($zero^2)", "(-$zero^2)")) refuseBorrowed("$base^0", "$base^2") { records, _ ->
            val last = records.lastIndex
            records.claim(last - 1, exact(0))
            records[last] = altered(records[last], rule = NumericRule.NONZERO_ENCLOSED_POWER_ZERO,
                result = exact(1), power = null)
        }
        refuseBorrowed("0/$zero", "0*$zero") { records, m ->
            val point = interval(m, "0", "0")
            records[records.lastIndex] = altered(records.last(), kind = ScientificNodeKind.DIVIDE,
                rule = NumericRule.ENCLOSED_BINARY, promotion = point, result = NumericCandidate.Enclosed(point))
        }
    }

    private fun moved(s: ScientificSpan, field: Int): ScientificSpan {
        fun at(index: Int, value: Int) = if (index == field) value + 1 else value
        return ScientificSpan(s.sourceId, at(0, s.start), at(1, s.endExclusive), at(2, s.line),
            at(3, s.column), at(4, s.endLine), at(5, s.endColumn))
    }

    // Finding N12, continued.
    @Test fun everyFieldOfARecordIsTiedToTheSource() = refuseFinalRecords("2+3") { r, _ ->
        buildMap<String, NodeEvidence> {
            put("with another index", altered(r, index = 0))
            put("with another left link", altered(r, left = 1))
            put("with another right link", altered(r, right = 0))
            put("without a left link", altered(r, left = -1))
            put("without a right link", altered(r, right = -1))
            put("as a product", altered(r, kind = ScientificNodeKind.MULTIPLY, result = exact(6)))
            for (field in 0..5) {
                put("with span field $field moved", altered(r, span = moved(r.span, field)))
                put("with token field $field moved", altered(r, token = moved(r.tokenSpan, field)))
            }
        }
    }

    // Finding N12, continued.
    @Test fun everyFieldOfAPowerProofIsChecked() = refuseFinalRecords("sqrt(2)^3") { r, _ ->
        val proof = requireNotNull(r.power)
        val step = proof.steps.last()
        fun ending(index: Int = step.index, bit: Int = step.bitIndex, kind: PowerStepKind = step.kind) =
            EnclosedPowerEvidence(proof.exponent, proof.steps.dropLast(1) + PowerStep(index, bit, kind, step.result))
        mapOf("without a proof" to null,
            "with another exponent" to EnclosedPowerEvidence(proof.exponent + 1, proof.steps),
            "with another step index" to ending(index = 0),
            "with another bit" to ending(bit = 1),
            "with another kind of step" to ending(kind = PowerStepKind.SQUARE),
            "with one step too many" to EnclosedPowerEvidence(proof.exponent,
                proof.steps + PowerStep(proof.steps.size, step.bitIndex, step.kind, step.result)))
            .mapValues { (_, forged) -> altered(r, power = forged) }
    }

    // Finding N12, continued: the squares of both ends are enclosed here, only zero itself is missing.
    @Test fun squareOfAStraddlingBaseMustContainZeroItself() =
        run("(sqrt(2)*sqrt(2)-2)^2+1") { req, c, m, ledger ->
            val index = c.evidence.indexOfFirst { it.rule == NumericRule.ENCLOSED_POWER }
            val node = c.evidence[index]
            val base = enclosure(c.evidence[node.left])
            val squares = listOf(base.lower, base.upper).map { m.decimals.exactMultiply(it, it) }
                .sortedWith { x, y -> m.decimals.compare(x, y) }
            val withoutZero = m.interval(m.decimals.round(squares.first(), 32, RoundingMode.FLOOR),
                m.decimals.round(squares.last(), 32, RoundingMode.CEILING))
            assertEquals(1, withoutZero.lower.sign)
            assertRefused("square without zero", req, replace(c, index, withEnclosure(node, withoutZero)), m, ledger)
        }

    // Finding N12, continued: the two ends round to different neighbours, so neither may be displayed.
    @Test fun bothEndsMustRoundToTheDisplayedValue() =
        run("0/sqrt(2)+1.0000000000000005") { req, c, m, ledger ->
            val wide = NumericCandidate.Enclosed(interval(m, "1.0000000000000004", "1.0000000000000006"))
            val forged = replace(c, c.evidence.lastIndex, altered(c.evidence.last(), result = wide))
            for (display in listOf("1", "1.000000000000001")) {
                val claim = ScientificIntervals.Rounded(decimal(m, display), decimal(m, "0.0000000000000006"))
                expect<ScientificVerificationMismatch> { check(req, forged, claim, ledger) }
            }
        }

    // Finding N12, continued.
    @Test fun displayedValueMayNotHaveMoreDigitsThanRequested() = run("sqrt(2)") { req, c, m, ledger ->
        val honest = requireNotNull(round(req, c, m))
        val longer = ScientificIntervals.Rounded(decimal(m, "1.4142135623730950"), honest.absoluteError)
        assertEquals(0, honest.value.value.compareTo(longer.value.value))
        expect<ScientificVerificationMismatch> { check(req, c, longer, ledger) }
    }

    /** Truthful size metadata, whether or not the value is admissible. */
    private fun endpoint(unscaled: BigInteger, scale: Int): DirectedDecimals.Decimal {
        val value = BigDecimal(unscaled, scale)
        return DirectedDecimals.Decimal(value, unscaled.bitLength().toLong(), value.precision(),
            if (unscaled.signum() == 0) 0L else value.precision() - 1L - scale)
    }

    // Finding N12, continued: each limit of an endpoint on both sides, then each size field alone.
    @Test fun endpointLimitsAndSizeFieldsAreCheckedOneByOne() {
        val arena = NumericArena(NumericLedger(ScientificBudget(), clock = clock), NumericLane.VERIFIER)
        try {
            val math = IndependentArithmetic(arena, 256)
            val one = BigInteger.ONE
            val nines = BigInteger.TEN.pow(256).subtract(one)
            assertEquals(851, nines.bitLength())
            for (honest in listOf(endpoint(one, 4096), endpoint(one, -4096), endpoint(nines, 4351),
                endpoint(nines, -3841), endpoint(BigInteger.ZERO, 0))) math.decimal(honest)
            val half = endpoint(BigInteger.valueOf(5), 1)
            for ((name, forged) in listOf("257 digits" to endpoint(BigInteger.TEN.pow(256), 0),
                "below the least exponent" to endpoint(one, 4097),
                "above the greatest scale" to endpoint(nines, 4352),
                "above the greatest exponent" to endpoint(nines, -3842),
                "zero with a scale" to endpoint(BigInteger.ZERO, 5),
                "bits" to DirectedDecimals.Decimal(half.value, half.bits + 1L, half.digits, half.adjusted),
                "digits" to DirectedDecimals.Decimal(half.value, half.bits, half.digits + 1, half.adjusted),
                "exponent" to DirectedDecimals.Decimal(half.value, half.bits, half.digits, half.adjusted + 1L))) {
                val outcome = runCatching { math.decimal(forged) }.exceptionOrNull()
                assertTrue("$name: $outcome", outcome is ScientificVerificationMismatch)
            }
            expect<ScientificVerificationMismatch> {
                math.range(ScientificIntervals.Interval(endpoint(one, 0), half))
            }
        } finally {
            arena.close()
        }
    }

    private fun assertBudgetBinds(raw: String, enough: ScientificBudget, tooSmall: ScientificBudget) =
        run(raw) { req, c, _, _ ->
            fun outcome(budget: ScientificBudget) = runCatching {
                check(asked(req, budget = budget), c, null, NumericLedger(budget, clock = clock))
            }.exceptionOrNull()
            assertNull("$raw $enough", outcome(enough))
            assertTrue("$raw $tooSmall", outcome(tooSmall) is ScientificVerificationMismatch)
        }

    // Finding N12, continued: the checker applies the request's limits to the source it reads itself.
    @Test fun requestLimitsBindTheCheckerToo() {
        val raw = "((1.2e3))+3"
        assertBudgetBinds(raw, ScientificBudget(inputUnits = 11), ScientificBudget(inputUnits = 10))
        assertBudgetBinds(raw, ScientificBudget(tokens = 7), ScientificBudget(tokens = 6))
        assertBudgetBinds(raw, ScientificBudget(literalDigits = 3), ScientificBudget(literalDigits = 2))
        assertBudgetBinds(raw, ScientificBudget(exponentMagnitude = 3), ScientificBudget(exponentMagnitude = 2))
        assertBudgetBinds(raw, ScientificBudget(groupingDepth = 2), ScientificBudget(groupingDepth = 1))
        assertBudgetBinds(raw, ScientificBudget(astNodes = 5), ScientificBudget(astNodes = 4))
        assertBudgetBinds(raw, ScientificBudget(astDepth = 4), ScientificBudget(astDepth = 3))
        assertBudgetBinds("2^3", ScientificBudget(exponentMagnitude = 3), ScientificBudget(exponentMagnitude = 2))
        assertBudgetBinds("1", ScientificBudget(workingDigits = 32), ScientificBudget(workingDigits = 31))
        for (fourBits in listOf("8", "0.125", "2^-3"))
            assertBudgetBinds(fourBits, ScientificBudget(componentBits = 4), ScientificBudget(componentBits = 3))
    }

    // Finding N12, continued.
    @Test fun workingPrecisionMustFitTheExactnessMode() {
        run("1+2") { req, c, _, ledger ->
            val absent = ScientificPassCandidate(null, c.evidence)
            expect<ScientificVerificationMismatch> { check(req, absent, null, ledger) }
        }
        run("1+2", mode = ScientificExactness.EXACT_ONLY) { req, c, _, ledger ->
            val present = ScientificPassCandidate(32, c.evidence)
            expect<ScientificVerificationMismatch> { check(req, present, null, ledger) }
        }
    }

    // Finding N12, continued: the checker has its own copy of the four schedules.
    @Test fun eachPresetAcceptsOnlyItsOwnSchedule() {
        for ((precision, schedule) in listOf(
            ScientificPrecision.P16 to listOf(32, 64, 128, 256),
            ScientificPrecision.P34 to listOf(50, 100, 200, 256),
            ScientificPrecision.P50 to listOf(66, 132, 256),
            ScientificPrecision.P100 to listOf(116, 232, 256))) {
            run("1", precision) { req, c, _, ledger ->
                for (working in 1..256) {
                    val claimed = ScientificPassCandidate(working, c.evidence)
                    if (working in schedule) check(req, claimed, null, ledger)
                    else expect<ScientificVerificationMismatch> { check(req, claimed, null, ledger) }
                }
            }
        }
    }

    // Finding N12, continued: squaring this witness would exhaust a quota and hide the mismatch.
    @Test fun oversizedWitnessIsAMismatchNotAnUnavailableCheck() = refuseFinalRecords("sqrt(2)") { r, _ ->
        val witness = NonsquareWitness(RootComponent.NUMERATOR, BigInteger.ONE.shiftLeft(20_000))
        mapOf("with an oversized witness" to altered(r, nonsquare = witness))
    }
}
