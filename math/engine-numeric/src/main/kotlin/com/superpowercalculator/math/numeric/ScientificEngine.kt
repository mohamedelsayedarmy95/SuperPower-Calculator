package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import java.math.BigDecimal
import java.math.BigInteger

/** Result types expose only immutable values; no public numeric ingress or copy factory. */
sealed class ScientificValue {
    sealed class ExactReal : ScientificValue() {
        abstract val rational: Rational
    }

    sealed class EnclosedReal : ScientificValue() {
        abstract val lower: BigDecimal
        abstract val upper: BigDecimal
        abstract val rounded: BigDecimal
        abstract val absoluteError: BigDecimal
        abstract val lowerText: String
        abstract val upperText: String
        abstract val absoluteErrorText: String
    }

    /** Exact fraction text or the rounded decimal's text; digit count is not a precision claim. */
    abstract val displayText: String
}

enum class ScientificCheckStatus { VERIFIED, NOT_CHECKED }
enum class ScientificCheckMethod { SCIENTIFIC_SOURCE_AND_CERTIFICATE_V1 }
enum class ScientificCheckScope { FULL_EXPRESSION }

enum class ScientificFailureKind {
    ERROR, UNSUPPORTED, UNDEFINED, RESOURCE_LIMIT, CANCELLED, INCONCLUSIVE,
}

enum class ScientificFailureReason {
    SYNTAX, UNSUPPORTED_SYNTAX, UNSUPPORTED_OPERATION, DOMAIN_UNDEFINED,
    RESOURCE_LIMIT, CANCELLED, DOMAIN_UNRESOLVED, ROUNDING_UNRESOLVED,
    CHECK_UNAVAILABLE, SCIENTIFIC_VERIFICATION_MISMATCH, INTERNAL_ERROR,
}

/** The limit identity is the stable scientific ledger enum name. */
sealed class ScientificLimitDetail {
    abstract val limit: String
    abstract val ceiling: Long
    abstract val measured: Long
    abstract val predicted: Boolean
}

sealed class ScientificMetadata {
    abstract val expression: String
    abstract val sourceId: String
    abstract val profile: ScientificProfile
    abstract val precision: ScientificPrecision
    abstract val exactness: ScientificExactness
    abstract val verificationPolicy: ScientificVerification
    abstract val budget: ScientificBudget
    /** Execution context only; not a claim of achieved significant digits. */
    abstract val workingDigits: Int?
    abstract val passes: Int
    abstract val checkStatus: ScientificCheckStatus
    abstract val checkMethod: ScientificCheckMethod?
    abstract val checkScope: ScientificCheckScope?
    abstract val checkUnavailable: ScientificLimitDetail?
    val domain: String get() = "REAL"
    val angle: String get() = "NOT_APPLICABLE"
    val trace: String get() = "NONE"
    val rounding: String get() = "HALF_EVEN"
}

sealed class ScientificOutcome {
    sealed class Success : ScientificOutcome() {
        abstract val value: ScientificValue
        abstract val metadata: ScientificMetadata
    }

    /** No numeric result, reusable value, success metadata or proof payload. */
    sealed class Failure : ScientificOutcome() {
        abstract val kind: ScientificFailureKind
        abstract val reason: ScientificFailureReason
        abstract val span: ScientificSpan?
        abstract val syntax: ScientificDiagnosticCode?
        abstract val limit: ScientificLimitDetail?
    }
}

/**
 * Sole public evaluation entry point. Synchronous and request-local; no cache,
 * global mutable state, app integration, arbitrary result factory or IO.
 */
object ScientificEngine {
    fun evaluate(request: ScientificRequest): ScientificOutcome =
        evaluateWithClock(request, MonotonicClock.SYSTEM)

    /**
     * Deterministic host-test seam only. Public evaluate never replaces a claim.
     * A replacement takes the place of the pass's finished claim, so the independent
     * bounded snapshot is the first code to read it; the checker then reads only
     * owned evidence, and it cannot receive unchecked
     * authority even under OPTIONAL.
     */
    @JvmSynthetic
    internal fun evaluateWithClock(
        request: ScientificRequest, clock: MonotonicClock,
        forge: ((ScientificPassClaim) -> ScientificPassClaim)? = null,
    ): ScientificOutcome = Coordinator(request, clock, forge).evaluate()

    private class ExactResult(
        override val rational: Rational,
        override val displayText: String,
    ) : ScientificValue.ExactReal()

    private class EnclosedResult(
        override val lower: BigDecimal,
        override val upper: BigDecimal,
        override val rounded: BigDecimal,
        override val absoluteError: BigDecimal,
        override val displayText: String,
        override val lowerText: String,
        override val upperText: String,
        override val absoluteErrorText: String,
    ) : ScientificValue.EnclosedReal()

    private class LimitDetail(
        override val limit: String,
        override val ceiling: Long,
        override val measured: Long,
        override val predicted: Boolean,
    ) : ScientificLimitDetail()

    private class Metadata(
        request: ScientificRequest,
        override val workingDigits: Int?,
        override val passes: Int,
        override val checkStatus: ScientificCheckStatus,
        override val checkUnavailable: ScientificLimitDetail?,
    ) : ScientificMetadata() {
        override val expression = request.expression
        override val sourceId = request.sourceId
        override val profile = request.profile
        override val precision = request.precision
        override val exactness = request.exactness
        override val verificationPolicy = request.verification
        override val budget = request.budget
        override val checkMethod = if (checkStatus == ScientificCheckStatus.VERIFIED)
            ScientificCheckMethod.SCIENTIFIC_SOURCE_AND_CERTIFICATE_V1 else null
        override val checkScope = if (checkStatus == ScientificCheckStatus.VERIFIED)
            ScientificCheckScope.FULL_EXPRESSION else null

        init {
            require(passes in 1..4)
            require((checkStatus == ScientificCheckStatus.NOT_CHECKED) == (checkUnavailable != null))
            require(verificationPolicy != ScientificVerification.REQUIRED ||
                checkStatus == ScientificCheckStatus.VERIFIED)
        }
    }

    private class SuccessResult(
        override val value: ScientificValue,
        override val metadata: ScientificMetadata,
    ) : ScientificOutcome.Success()

    private class FailureResult(
        override val kind: ScientificFailureKind,
        override val reason: ScientificFailureReason,
        override val span: ScientificSpan? = null,
        override val syntax: ScientificDiagnosticCode? = null,
        override val limit: ScientificLimitDetail? = null,
    ) : ScientificOutcome.Failure()

    /** Render only admitted bounded representations; no toPlainString expansion. */
    private class ScientificOutput(private val arena: NumericArena) {
        private val ledger get() = arena.ledger
        private val ints = BoundedIntegers(arena)
        private var units = 0

        private fun admit(text: String): String {
            ledger.checkLimit(NumericLimit.OUTPUT, ledger.budget.outputUnits, units + text.length)
            units += text.length
            return text
        }

        private fun integerText(n: BigInteger): String {
            val bits = ints.bits(n)
            // Conservative digit bound plus sign; reserve both conversion scratch and result.
            val bound = ((30103L * bits + 99999L) / 100000L + 2L).toInt()
            arena.retain(NumericUnits.text(bound))
            return arena.primitive(bits.toLong()) { n.toString().also { check(it.length <= bound) } }
        }

        private fun decimalText(d: DirectedDecimals.Decimal): String {
            // BigDecimal.toString uses bounded scientific notation for extreme scales.
            val bound = d.digits + 16
            arena.retain(NumericUnits.text(bound))
            return arena.primitive(d.bits) { d.value.toString().also { check(it.length <= bound) } }
        }

        fun build(candidate: NumericCandidate, claim: ScientificIntervals.Rounded?): ScientificValue {
            arena.retain(2L * NumericUnits.RECORD + 10L * NumericUnits.REFERENCE)
            return when (candidate) {
                is NumericCandidate.Exact -> {
                    check(claim == null)
                    val n = integerText(candidate.value.numerator)
                    val text = if (candidate.value.isInteger) n else {
                        val d = integerText(candidate.value.denominator)
                        ledger.checkLimit(NumericLimit.OUTPUT, ledger.budget.outputUnits, n.length + 1 + d.length)
                        arena.retain(NumericUnits.text(n.length + 1 + d.length))
                        n + "/" + d
                    }
                    ExactResult(candidate.value, admit(text))
                }
                is NumericCandidate.Enclosed -> {
                    val rounded = checkNotNull(claim)
                    val interval = candidate.interval
                    val display = admit(decimalText(rounded.value))
                    val lower = admit(decimalText(interval.lower))
                    val upper = admit(decimalText(interval.upper))
                    val error = admit(decimalText(rounded.absoluteError))
                    EnclosedResult(interval.lower.value, interval.upper.value, rounded.value.value,
                        rounded.absoluteError.value, display, lower, upper, error)
                }
            }
        }
    }

    private class Coordinator(
        private val request: ScientificRequest, clock: MonotonicClock,
        private val forge: ((ScientificPassClaim) -> ScientificPassClaim)?,
    ) {
        private val ledger = NumericLedger(request.budget, request.cancellation, clock)
        private var admittedPass: NumericArena? = null

        private fun detail(e: NumericLimitReached): ScientificLimitDetail =
            LimitDetail(e.limit.name, e.ceiling, e.measured, e.predicted)

        private fun detail(e: CheckUnavailable): ScientificLimitDetail =
            LimitDetail(e.limit.name, e.ceiling, e.measured, e.predicted)

        private fun failure(kind: ScientificFailureKind, reason: ScientificFailureReason,
            span: ScientificSpan? = null, syntax: ScientificDiagnosticCode? = null,
            limit: ScientificLimitDetail? = null): ScientificOutcome.Failure =
            FailureResult(kind, reason, span, syntax, limit)

        private fun cancelled() = failure(ScientificFailureKind.CANCELLED, ScientificFailureReason.CANCELLED)

        private fun resource(e: NumericLimitReached) =
            failure(ScientificFailureKind.RESOURCE_LIMIT, ScientificFailureReason.RESOURCE_LIMIT, limit = detail(e))

        // A fixed-size value-free emergency outcome is available even when the
        // caller's output or workspace budget is zero. No dynamic error rendering.
        private fun terminal(outcome: ScientificOutcome): ScientificOutcome {
            return try {
                ledger.checkpoint()
                outcome
            } catch (_: NumericCancelled) {
                cancelled()
            } catch (e: NumericLimitReached) {
                resource(e)
            } catch (_: RuntimeException) {
                failure(ScientificFailureKind.ERROR, ScientificFailureReason.INTERNAL_ERROR)
            }
        }

        private fun schedule(): IntArray = when (request.precision) {
            ScientificPrecision.P16 -> intArrayOf(32, 64, 128, 256)
            ScientificPrecision.P34 -> intArrayOf(50, 100, 200, 256)
            ScientificPrecision.P50 -> intArrayOf(66, 132, 256)
            ScientificPrecision.P100 -> intArrayOf(116, 232, 256)
        }

        private sealed class Attempt {
            class Finished(val outcome: ScientificOutcome) : Attempt()
            class Retry(val reason: ScientificFailureReason, val span: ScientificSpan?) : Attempt()
        }

        /**
         * An injected claim may supply a stateful List, including inside power evidence.
         * Copy each reference exactly once into private, bounded, accounted storage before
         * checking. All other evidence fields are immutable; the checker validates their
         * numeric representations. No callback receives these owned lists.
         */
        private fun snapshot(injected: ScientificPassClaim, tree: ScientificTree,
            working: Int?, pass: NumericArena): ScientificPassClaim {
            val original = injected.candidate
            verifyClaim(original.workingDigits == working)
            val recordCount = original.evidence.size
            verifyClaim(recordCount == tree.nodes.size && recordCount in 1..ledger.budget.astNodes)
            pass.retain(3L * NumericUnits.RECORD + (recordCount.toLong() + 4L) * NumericUnits.REFERENCE)
            val ownedRecords = ArrayList<NodeEvidence>(recordCount)
            for (i in 0 until recordCount) {
                ledger.iterate(NumericLane.EVALUATOR)
                val record = original.evidence[i]
                val certificate = record.power
                if (certificate == null) {
                    ownedRecords.add(record)
                } else {
                    val stepCount = certificate.steps.size
                    verifyClaim(stepCount in 0..19)
                    pass.retain(3L * NumericUnits.RECORD + (stepCount.toLong() + 11L) * NumericUnits.REFERENCE)
                    val ownedSteps = ArrayList<PowerStep>(stepCount)
                    for (j in 0 until stepCount) {
                        ledger.iterate(NumericLane.EVALUATOR)
                        ownedSteps.add(certificate.steps[j])
                    }
                    ownedRecords.add(NodeEvidence(record.nodeIndex, record.kind, record.span,
                        record.tokenSpan, record.left, record.right, record.rule, record.result,
                        record.leftPromotion, record.rightPromotion,
                        EnclosedPowerEvidence(certificate.exponent, ownedSteps), record.nonsquare))
                }
            }
            return ScientificPassClaim(ScientificPassCandidate(working, ownedRecords), injected.rounded)
        }

        private fun attempt(tree: ScientificTree, working: Int?, number: Int): Attempt {
            val pass = NumericArena(ledger, NumericLane.EVALUATOR)
            try {
                val evaluated = try {
                    ScientificEvaluator(request, pass, working).evaluate(tree)
                } catch (e: ScientificEvaluationFailure) {
                    return when (e.issue) {
                        EvaluationIssue.UNDEFINED -> Attempt.Finished(failure(ScientificFailureKind.UNDEFINED,
                            ScientificFailureReason.DOMAIN_UNDEFINED, e.span))
                        EvaluationIssue.UNSUPPORTED_OPERATION -> Attempt.Finished(failure(ScientificFailureKind.UNSUPPORTED,
                            ScientificFailureReason.UNSUPPORTED_OPERATION, e.span))
                        EvaluationIssue.UNRESOLVED_DOMAIN -> Attempt.Retry(ScientificFailureReason.DOMAIN_UNRESOLVED, e.span)
                    }
                }
                val result = evaluated.result
                val rounded = if (result is NumericCandidate.Enclosed) {
                    check(working != null)
                    pass.retain(4L * NumericUnits.RECORD + 6L * NumericUnits.REFERENCE)
                    try {
                        ScientificIntervals(pass, working).rounded(result.interval, request.precision.significantDigits)
                    } catch (_: ScientificIntervals.Unresolved) {
                        return Attempt.Retry(ScientificFailureReason.ROUNDING_UNRESOLVED, tree.nodes.last().span)
                    }
                } else null
                pass.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
                val computed = ScientificPassClaim(evaluated, rounded)
                val claim = if (forge == null) computed else snapshot(forge(computed), tree, working, pass)

                val verifier = NumericArena(ledger, NumericLane.VERIFIER)
                val unavailable = try {
                    // The metadata publishes this pass's precision, so no other may be checked.
                    verifyClaim(claim.candidate.workingDigits == working)
                    IndependentCertificateChecker(request, verifier).check(claim.candidate, claim.rounded)
                    null
                } catch (e: CheckUnavailable) {
                    e
                } finally {
                    verifier.close()
                }
                ledger.checkpoint()
                if (unavailable != null && (request.verification == ScientificVerification.REQUIRED || forge != null))
                    return Attempt.Finished(failure(ScientificFailureKind.INCONCLUSIVE,
                        ScientificFailureReason.CHECK_UNAVAILABLE, limit = detail(unavailable)))

                pass.retain(5L * NumericUnits.RECORD + 20L * NumericUnits.REFERENCE)
                val value = ScientificOutput(pass).build(claim.candidate.result, claim.rounded)
                val metadata = Metadata(request, working, number,
                    if (unavailable == null) ScientificCheckStatus.VERIFIED else ScientificCheckStatus.NOT_CHECKED,
                    unavailable?.let { detail(it) })
                val out = SuccessResult(value, metadata)
                ledger.checkpoint()
                check(admittedPass == null)
                val finished = Attempt.Finished(out)
                admittedPass = pass
                return finished
            } finally {
                // Retain successful pass accounting until final admission. Failed
                // and retried passes never leave numeric evidence alive.
                if (admittedPass !== pass) pass.close()
            }
        }

        private fun execute(source: NumericArena): ScientificOutcome {
            ledger.checkpoint()
            val tree = ScientificParser(source).parse(ScientificLexer(request, source).scan())
            if (request.exactness == ScientificExactness.EXACT_ONLY) {
                ledger.iterate(NumericLane.EVALUATOR)
                return when (val result = attempt(tree, null, 1)) {
                    is Attempt.Finished -> result.outcome
                    is Attempt.Retry -> failure(ScientificFailureKind.INCONCLUSIVE, result.reason, result.span)
                }
            }
            source.retain(NumericUnits.RECORD + 16L)
            val schedule = schedule()
            var last: Attempt.Retry? = null
            for (index in schedule.indices) {
                ledger.iterate(NumericLane.EVALUATOR)
                val working = schedule[index]
                ledger.checkLimit(NumericLimit.WORKING_DIGITS, ledger.budget.workingDigits, working)
                when (val result = attempt(tree, working, index + 1)) {
                    is Attempt.Finished -> return result.outcome
                    is Attempt.Retry -> last = result
                }
            }
            val unresolved = checkNotNull(last)
            return failure(ScientificFailureKind.INCONCLUSIVE, unresolved.reason, unresolved.span)
        }

        fun evaluate(): ScientificOutcome {
            val source = NumericArena(ledger, NumericLane.EVALUATOR)
            try {
                val outcome = try {
                    execute(source)
                } catch (_: NumericCancelled) {
                    cancelled()
                } catch (e: NumericLimitReached) {
                    resource(e)
                } catch (e: ScientificSyntaxFailure) {
                    val unsupported = e.diagnostic.code == ScientificDiagnosticCode.UNSUPPORTED_SYNTAX
                    failure(if (unsupported) ScientificFailureKind.UNSUPPORTED else ScientificFailureKind.ERROR,
                        if (unsupported) ScientificFailureReason.UNSUPPORTED_SYNTAX else ScientificFailureReason.SYNTAX,
                        e.diagnostic.span, e.diagnostic.code)
                } catch (_: ScientificVerificationMismatch) {
                    failure(ScientificFailureKind.ERROR, ScientificFailureReason.SCIENTIFIC_VERIFICATION_MISMATCH)
                } catch (_: RuntimeException) {
                    // Internal exceptions are never recategorized as checker unavailability.
                    failure(ScientificFailureKind.ERROR, ScientificFailureReason.INTERNAL_ERROR)
                }
                return terminal(outcome)
            } finally {
                admittedPass?.close()
                admittedPass = null
                source.close()
            }
        }
    }
}
