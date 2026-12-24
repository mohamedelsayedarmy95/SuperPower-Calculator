package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.ExactBinding
import com.superpowercalculator.math.contracts.ExactBindingSnapshot
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.InvocationStopped
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Operation
import com.superpowercalculator.math.contracts.PrecisionInfo
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.ResultMetadata
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.StopReason
import com.superpowercalculator.math.contracts.Trace
import com.superpowercalculator.math.contracts.TraceMode
import com.superpowercalculator.math.contracts.VerificationCheck
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationMethod
import com.superpowercalculator.math.contracts.VerificationRecord
import com.superpowercalculator.math.contracts.VerificationRequirement
import com.superpowercalculator.math.contracts.VerificationScope
import com.superpowercalculator.math.contracts.WorkspaceUnits
import com.superpowercalculator.math.parser.ExpressionParser
import com.superpowercalculator.math.parser.Expr
import com.superpowercalculator.math.parser.UnaryOperator
import com.superpowercalculator.math.parser.BinaryOperator
import com.superpowercalculator.math.parser.ParseOutcome
import java.util.concurrent.Semaphore

/**
 * Exact evaluation of one expression: parse, evaluate, verify, render, trace.
 *
 * Safe to share between threads; every request gets its own [InvocationContext]. One engine
 * runs at most two evaluations at a time and refuses another instead of queueing it. The limit
 * belongs to the instance, so a caller that wants it to hold must share one engine.
 * Every failure is a typed result. Only JVM errors such as running out of memory propagate.
 */
class ExactEngine internal constructor(
    private val verifier: Verifier,
    private val clock: MonotonicClock,
) {
    constructor(clock: MonotonicClock = MonotonicClock.SYSTEM) : this(IndependentVerifier, clock)

    private val parser = ExpressionParser()
    private val slots = Semaphore(MAX_ACTIVE_EVALUATIONS)

    fun evaluate(request: ComputationRequest): MathResult =
        try {
            val context = InvocationContext(request.budget, request.cancellation, clock)
            if (slots.tryAcquire()) {
                try {
                    settle(attempt(request, context), request, context)
                } finally {
                    slots.release()
                }
            } else {
                refuse(request, context)
            }
        } catch (defect: RuntimeException) {
            // A defect, including one in a caller's token or clock, must never look like an
            // answer or escape as an exception. Its message is not shown.
            rejectedResult(ResultState.ERROR, Diagnostic(DiagnosticCode.INTERNAL_ERROR), request)
        }

    /** No slot is free. Nothing waits, and a cancellation already requested still wins. */
    private fun refuse(request: ComputationRequest, context: InvocationContext): MathResult =
        try {
            context.stop(
                LimitKind.CONCURRENCY,
                MAX_ACTIVE_EVALUATIONS.toLong(),
                MAX_ACTIVE_EVALUATIONS + 1L,
                Measurement.OBSERVED,
                Stage.INPUT,
            )
        } catch (stopped: InvocationStopped) {
            stoppedResult(stopped.reason, request)
        }

    private fun attempt(request: ComputationRequest, context: InvocationContext): MathResult =
        try {
            compute(request, context)
        } catch (stopped: InvocationStopped) {
            stoppedResult(stopped.reason, request)
        } catch (rejected: EvaluationRejected) {
            rejectedResult(rejected.state, rejected.diagnostic, request)
        }

    private fun compute(request: ComputationRequest, context: InvocationContext): MathResult {
        val bindings = request.bindings
        if (bindings != null) chargeBindings(request, bindings, context)
        val parsed = when (val outcome = parser.parse(request.expression, request.sourceId, context, request.profile)) {
            is ParseOutcome.Parsed -> outcome
            is ParseOutcome.Rejected -> return syntaxResult(outcome.diagnostic, request)
            is ParseOutcome.Stopped -> return stoppedResult(outcome.reason, request)
        }
        val root = parsed.root
        val evidence = bindings?.let { referencedBindings(root, it, context) }
        if (bindings != null && request.trace == TraceMode.REQUIRED) {
            return rejectedResult(ResultState.UNSUPPORTED, Diagnostic(DiagnosticCode.TRACE_BINDING_UNSUPPORTED, root.extent), request)
        }
        val evaluation = Evaluator(parsed.nodeCount, context, bindings).evaluate(root)
        val value = checkNotNull(evaluation.values[root.index]) { "expression has no value" }

        val diagnostics = ArrayList<Diagnostic>()
        val outcome = verify(
            VerificationInput(
                request.expression, root, evaluation.values, value, bindings, request.sourceId,
                request.profile.acceptsArabicIndicDigits,
            ),
            context,
        )
        val record = when {
            outcome is VerificationOutcome.Mismatch -> return mismatchResult(outcome, request)
            outcome is VerificationOutcome.Passed &&
                (if (bindings == null) coversExpression(outcome.checks, parsed.nodeCount)
                    else coversBoundExpression(outcome.checks, root, parsed.nodeCount, context)) ->
                verificationRecord(
                    request,
                    VerificationDisposition.VERIFIED_EXACT,
                    if (bindings == null) VerificationScope.FULL_EXPRESSION else VerificationScope.FULL_EXPRESSION_WITH_BINDINGS,
                    outcome.checks,
                    if (evidence == null) VERIFIER_LIMITATIONS
                        else BOUND_VERIFIER_LIMITATIONS + historyLimitation(evidence),
                )
            else -> {
                if (request.verification == VerificationRequirement.REQUIRED) return uncheckedResult(request)
                diagnostics.add(Diagnostic(DiagnosticCode.VERIFY_UNAVAILABLE))
                verificationRecord(
                    request, VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
                    limitations = if (evidence == null) UNCHECKED_LIMITATIONS
                        else BOUND_UNCHECKED_LIMITATIONS + historyLimitation(evidence),
                )
            }
        }

        val rendered = Renderer(context).render(value, request.representation, root.extent)
        val verified = record.disposition == VerificationDisposition.VERIFIED_EXACT
        val trace = if (bindings != null && request.trace == TraceMode.OPTIONAL) {
            Trace.Unavailable(Diagnostic(DiagnosticCode.TRACE_BINDING_UNAVAILABLE))
        } else trace(request.trace, TraceAssembler(evaluation, verified, context), context)
        if (trace is Trace.Unavailable && request.trace != TraceMode.NONE) diagnostics.add(trace.reason)
        context.checkpoint(Stage.COMPLETION)

        val metadata = metadata(request, root.extent, record, trace, PrecisionInfo(exact = true), evidence)
        return MathResult.Exact(rendered, metadata, diagnostics)
    }

    private fun verify(input: VerificationInput, context: InvocationContext): VerificationOutcome {
        context.checkpoint(Stage.VERIFICATION)
        // The verifier gets its own copy of the values, so it cannot change what is published.
        context.retain(Stage.VERIFICATION, WorkspaceUnits.REFERENCE * input.values.size)
        return verifier.verify(
            VerificationInput(
                input.source, input.root, input.values.copyOf(), input.published, input.bindings, input.sourceId,
                input.arabicIndicDigits,
            ),
            context,
        )
    }

    /** The source check, one value check per node and the published form, all passed. */
    private fun coversExpression(checks: List<VerificationCheck>, nodeCount: Int): Boolean =
        checks.all { it.passed } &&
            checks.any { it.operation == Operation.SOURCE_CORRESPONDENCE } &&
            checks.any { it.operation == Operation.CANONICAL_FORM } &&
            checks.count { it.method == VerificationMethod.INDEPENDENT_REIMPLEMENTATION } == nodeCount

    /** Charge the whole immutable environment before reading any supplied premise. */
    private fun chargeBindings(request: ComputationRequest, bindings: ExactBindingSnapshot, context: InvocationContext) {
        context.checkpoint(Stage.INPUT)
        val limit = context.budget.maxInputUnits
        if (request.expression.length > limit) {
            context.stop(LimitKind.INPUT_LENGTH, limit.toLong(), request.expression.length.toLong(), Measurement.OBSERVED, Stage.INPUT)
        }
        context.retain(Stage.INPUT, 2 * WorkspaceUnits.RECORD + ExactBindingSnapshot.CAPACITY * WorkspaceUnits.REFERENCE)
        for (entry in bindings.entries) {
            context.iterate(Stage.INPUT)
            // For a negative value bitLength can be one below its magnitude; use a conservative
            // byte-ceiling without allocating an absolute value merely to measure the charge.
            val numeratorBits = entry.value.numerator.bitLength().toLong() +
                if (entry.value.numerator.signum() < 0) 1L else 0L
            val denominatorBits = entry.value.denominator.bitLength().toLong()
            val origin = entry.origin
            val units = 4 * WorkspaceUnits.RECORD + WorkspaceUnits.REFERENCE +
                (numeratorBits + 7L) / 8L + (denominatorBits + 7L) / 8L +
                WorkspaceUnits.text(origin.sourceId.length) + WorkspaceUnits.text(origin.versions.contract.length) +
                WorkspaceUnits.text(origin.versions.grammar.length) + WorkspaceUnits.text(origin.versions.engine.length)
            context.retain(Stage.INPUT, units)
        }
    }

    /** Preflight all reference occurrences in source order before any arithmetic can run. */
    private fun referencedBindings(root: Expr, bindings: ExactBindingSnapshot, context: InvocationContext): ExactBindingSnapshot {
        context.retain(Stage.EVALUATION, 4 * WorkspaceUnits.RECORD +
            5L * ExactBindingSnapshot.CAPACITY * WorkspaceUnits.REFERENCE)
        val used = arrayOfNulls<ExactBinding>(ExactBindingSnapshot.CAPACITY)
        val pending = ArrayList<Expr>()
        context.retain(Stage.EVALUATION, WorkspaceUnits.REFERENCE)
        pending.add(root)
        val arithmetic = ExactArithmetic(context)
        while (pending.isNotEmpty()) {
            context.iterate(Stage.EVALUATION)
            val node = pending.removeAt(pending.lastIndex)
            when (node) {
                is Expr.BindingReference -> {
                    val entry = bindings[node.slot] ?: throw EvaluationRejected(
                        ResultState.ERROR, Diagnostic(DiagnosticCode.SEM_MISSING_BINDING, node.span),
                    )
                    // Magnitude admission may copy the numerator's sign. A supplied component
                    // can exceed a lowered bit cap, so size that temporary from the input itself.
                    val bits = maxOf(entry.value.numerator.bitLength().toLong() + 1L,
                        entry.value.denominator.bitLength().toLong())
                    context.reserve(Stage.EVALUATION, WorkspaceUnits.integer(bits) + 1L) {
                        arithmetic.admit(entry.value)
                    }
                    used[node.slot.ordinal] = entry
                }
                is Expr.UnaryOp -> {
                    context.retain(Stage.EVALUATION, WorkspaceUnits.REFERENCE)
                    pending.add(node.operand)
                }
                is Expr.BinaryOp -> {
                    context.retain(Stage.EVALUATION, 2 * WorkspaceUnits.REFERENCE)
                    pending.add(node.right)
                    pending.add(node.left)
                }
                is Expr.IntegerLiteral, is Expr.DecimalLiteral -> Unit
            }
        }
        val entries = used.filterNotNull()
        if (entries.isEmpty()) throw EvaluationRejected(
            ResultState.ERROR, Diagnostic(DiagnosticCode.SEM_BINDING_REFERENCE_REQUIRED, root.extent),
        )
        return ExactBindingSnapshot.of(*entries.toTypedArray())
    }

    /** A count alone cannot prove coverage: match each exact operation and source occurrence. */
    private fun coversBoundExpression(
        checks: List<VerificationCheck>, root: Expr, nodeCount: Int, context: InvocationContext,
    ): Boolean {
        if (checks.size != nodeCount + 2) return false
        context.retain(Stage.VERIFICATION, (nodeCount + 2L) * (2 * WorkspaceUnits.RECORD + 3 * WorkspaceUnits.REFERENCE))
        val expected = HashSet<VerificationCheck>()
        expected.add(VerificationCheck(VerificationMethod.STRUCTURAL_CHECK, Operation.SOURCE_CORRESPONDENCE, root.span, true))
        expected.add(VerificationCheck(VerificationMethod.STRUCTURAL_CHECK, Operation.CANONICAL_FORM, root.span, true))
        val pending = ArrayList<Expr>()
        pending.add(root)
        while (pending.isNotEmpty()) {
            context.iterate(Stage.VERIFICATION)
            val node = pending.removeAt(pending.lastIndex)
            val operation = when (node) {
                is Expr.IntegerLiteral -> Operation.INTEGER_LITERAL
                is Expr.DecimalLiteral -> Operation.DECIMAL_LITERAL
                is Expr.BindingReference -> Operation.BOUND_OPERAND
                is Expr.UnaryOp -> {
                    pending.add(node.operand)
                    if (node.op == UnaryOperator.MINUS) Operation.UNARY_MINUS else Operation.UNARY_PLUS
                }
                is Expr.BinaryOp -> {
                    pending.add(node.right)
                    pending.add(node.left)
                    when (node.op) {
                        BinaryOperator.ADD -> Operation.ADD
                        BinaryOperator.SUB -> Operation.SUBTRACT
                        BinaryOperator.MUL -> Operation.MULTIPLY
                        BinaryOperator.DIV -> Operation.DIVIDE
                        BinaryOperator.POW -> Operation.POWER
                    }
                }
            }
            if (!expected.add(VerificationCheck(VerificationMethod.INDEPENDENT_REIMPLEMENTATION, operation, node.span, true))) {
                return false
            }
        }
        for (check in checks) {
            context.iterate(Stage.VERIFICATION)
            if (!expected.remove(check)) return false
        }
        return expected.isEmpty()
    }

    /** Says so when a used premise was read back from saved history. */
    private fun historyLimitation(evidence: ExactBindingSnapshot): List<String> =
        if (evidence.entries.any { it.origin.kind == BindingOriginKind.HISTORICAL_UNTRUSTED }) {
            listOf(HISTORICAL_PREMISE_LIMITATION)
        } else {
            emptyList()
        }

    private fun verificationRecord(
        request: ComputationRequest,
        disposition: VerificationDisposition,
        scope: VerificationScope,
        checks: List<VerificationCheck> = emptyList(),
        limitations: List<String> = emptyList(),
    ) = VerificationRecord(disposition, scope, checks, limitations, versions = request.profile.versions)

    private fun metadata(
        request: ComputationRequest,
        span: SourceSpan? = null,
        verification: VerificationRecord = if (request.profile == ExactRequestProfile.LITERAL) VerificationRecord.NOT_CHECKED
            else verificationRecord(request, VerificationDisposition.NOT_CHECKED, VerificationScope.NONE),
        trace: Trace = Trace.NOT_REQUESTED,
        precision: PrecisionInfo? = null,
        evidence: ExactBindingSnapshot? = null,
    ) = ResultMetadata(span, request.budget, verification, trace, precision,
        versions = request.profile.versions, bindingEvidence = evidence)

    private fun trace(mode: TraceMode, assembler: TraceAssembler, context: InvocationContext): Trace {
        if (mode == TraceMode.NONE) return Trace.NOT_REQUESTED
        return when (val outcome = assembler.assemble()) {
            is TraceOutcome.Complete -> Trace.Available(outcome.steps)
            is TraceOutcome.TooLarge -> {
                if (mode == TraceMode.REQUIRED) {
                    context.stop(
                        outcome.kind,
                        outcome.limit.toLong(),
                        outcome.observed,
                        Measurement.OBSERVED,
                        Stage.TRACE,
                    )
                }
                Trace.Unavailable(Diagnostic(DiagnosticCode.TRACE_LIMIT))
            }
        }
    }

    private fun syntaxResult(diagnostic: Diagnostic, request: ComputationRequest): MathResult {
        val unsupported = diagnostic.code == DiagnosticCode.SEM_UNKNOWN_FUNCTION ||
            diagnostic.code == DiagnosticCode.SEM_UNSUPPORTED_OPERATOR ||
            diagnostic.code == DiagnosticCode.SEM_UNKNOWN_NAME
        return rejectedResult(if (unsupported) ResultState.UNSUPPORTED else ResultState.ERROR, diagnostic, request)
    }

    private fun mismatchResult(outcome: VerificationOutcome.Mismatch, request: ComputationRequest): MathResult {
        val failed = outcome.checks.firstOrNull { !it.passed }
        // A tree that is not the written one puts the whole expression in doubt, not one node.
        val scope = if (failed?.operation == Operation.SOURCE_CORRESPONDENCE) {
            if (request.profile.acceptsBindings) VerificationScope.FULL_EXPRESSION_WITH_BINDINGS
            else VerificationScope.FULL_EXPRESSION
        } else {
            VerificationScope.NODE
        }
        val record = verificationRecord(request, VerificationDisposition.FAILED, scope, outcome.checks)
        return MathResult.Error(
            Diagnostic(DiagnosticCode.VERIFY_MISMATCH, failed?.span),
            metadata(request, verification = record),
        )
    }

    private fun uncheckedResult(request: ComputationRequest): MathResult {
        val record = verificationRecord(request, VerificationDisposition.INCONCLUSIVE, VerificationScope.NONE)
        return MathResult.Inconclusive(
            Diagnostic(DiagnosticCode.VERIFY_UNAVAILABLE),
            metadata(request, verification = record),
        )
    }

    private fun rejectedResult(state: ResultState, diagnostic: Diagnostic, request: ComputationRequest): MathResult {
        val metadata = metadata(request)
        return when (state) {
            ResultState.UNDEFINED -> MathResult.Undefined(diagnostic, metadata)
            ResultState.UNSUPPORTED -> MathResult.Unsupported(diagnostic, metadata)
            else -> MathResult.Error(diagnostic, metadata)
        }
    }

    private fun stoppedResult(reason: StopReason, request: ComputationRequest): MathResult {
        val metadata = metadata(request)
        return when (reason) {
            is StopReason.LimitReached ->
                MathResult.ResourceLimit(reason.breach, Diagnostic(reason.breach.kind.code), metadata)
            is StopReason.CancellationRequested ->
                MathResult.Cancelled(reason.stage, reason.source, reason.requestedAtEpochMillis, metadata)
        }
    }

    /**
     * The last word on stopping: a cancellation or an expired deadline noticed by now replaces
     * any other outcome, so a late answer is never delivered.
     */
    private fun settle(result: MathResult, request: ComputationRequest, context: InvocationContext): MathResult {
        if (result is MathResult.Cancelled) return result
        context.cancellationAt(Stage.COMPLETION)?.let { return stoppedResult(it, request) }
        if (result is MathResult.ResourceLimit) return result
        val breach = context.deadlineBreachAt(Stage.COMPLETION) ?: return result
        return stoppedResult(StopReason.LimitReached(breach), request)
    }

    private companion object {
        const val MAX_ACTIVE_EVALUATIONS = 2

        val UNCHECKED_LIMITATIONS = listOf("The full expression was not checked.")

        const val HISTORICAL_PREMISE_LIMITATION =
            "At least one premise was read from saved history, and its origin is unverified."

        val BOUND_UNCHECKED_LIMITATIONS = listOf(
            "The full expression was not checked.",
            "Captured premises are inputs, not proof of their earlier derivation.",
        )

        val BOUND_VERIFIER_LIMITATIONS = listOf(
            "The expression and arithmetic were checked relative to the captured exact premises.",
            "The earlier derivation and provenance of those premises were not independently proved.",
            "Both routes rely on the platform's BigInteger arithmetic.",
        )

        val VERIFIER_LIMITATIONS = listOf(
            "The tree is matched to the text by the grammar's rules, not by a formal proof.",
            "Both routes rely on the platform's BigInteger arithmetic.",
        )
    }
}
