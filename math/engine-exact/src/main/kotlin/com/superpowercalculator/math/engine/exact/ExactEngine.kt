package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.ComputationRequest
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
        val parsed = when (val outcome = parser.parse(request.expression, request.sourceId, context)) {
            is ParseOutcome.Parsed -> outcome
            is ParseOutcome.Rejected -> return syntaxResult(outcome.diagnostic, request)
            is ParseOutcome.Stopped -> return stoppedResult(outcome.reason, request)
        }
        val root = parsed.root
        val evaluation = Evaluator(parsed.nodeCount, context).evaluate(root)
        val value = checkNotNull(evaluation.values[root.index]) { "expression has no value" }

        val diagnostics = ArrayList<Diagnostic>()
        val outcome = verify(VerificationInput(request.expression, root, evaluation.values, value), context)
        val record = when {
            outcome is VerificationOutcome.Mismatch -> return mismatchResult(outcome, request)
            outcome is VerificationOutcome.Passed && coversExpression(outcome.checks, parsed.nodeCount) ->
                VerificationRecord(
                    VerificationDisposition.VERIFIED_EXACT,
                    VerificationScope.FULL_EXPRESSION,
                    outcome.checks,
                    VERIFIER_LIMITATIONS,
                )
            else -> {
                if (request.verification == VerificationRequirement.REQUIRED) return uncheckedResult(request)
                diagnostics.add(Diagnostic(DiagnosticCode.VERIFY_UNAVAILABLE))
                NOT_CHECKED_IN_FULL
            }
        }

        val rendered = Renderer(context).render(value, request.representation, root.extent)
        val verified = record.disposition == VerificationDisposition.VERIFIED_EXACT
        val trace = trace(request.trace, TraceAssembler(evaluation, verified, context), context)
        if (trace is Trace.Unavailable && request.trace != TraceMode.NONE) diagnostics.add(trace.reason)
        context.checkpoint(Stage.COMPLETION)

        val metadata = ResultMetadata(
            span = root.extent,
            budget = request.budget,
            verification = record,
            trace = trace,
            precision = PrecisionInfo(exact = true),
        )
        return MathResult.Exact(rendered, metadata, diagnostics)
    }

    private fun verify(input: VerificationInput, context: InvocationContext): VerificationOutcome {
        context.checkpoint(Stage.VERIFICATION)
        // The verifier gets its own copy of the values, so it cannot change what is published.
        context.retain(Stage.VERIFICATION, WorkspaceUnits.REFERENCE * input.values.size)
        return verifier.verify(VerificationInput(input.source, input.root, input.values.copyOf(), input.published), context)
    }

    /** The source check, one value check per node and the published form, all passed. */
    private fun coversExpression(checks: List<VerificationCheck>, nodeCount: Int): Boolean =
        checks.all { it.passed } &&
            checks.any { it.operation == Operation.SOURCE_CORRESPONDENCE } &&
            checks.any { it.operation == Operation.CANONICAL_FORM } &&
            checks.count { it.method == VerificationMethod.INDEPENDENT_REIMPLEMENTATION } == nodeCount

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
            diagnostic.code == DiagnosticCode.SEM_UNSUPPORTED_OPERATOR
        return rejectedResult(if (unsupported) ResultState.UNSUPPORTED else ResultState.ERROR, diagnostic, request)
    }

    private fun mismatchResult(outcome: VerificationOutcome.Mismatch, request: ComputationRequest): MathResult {
        val failed = outcome.checks.firstOrNull { !it.passed }
        // A tree that is not the written one puts the whole expression in doubt, not one node.
        val scope = if (failed?.operation == Operation.SOURCE_CORRESPONDENCE) {
            VerificationScope.FULL_EXPRESSION
        } else {
            VerificationScope.NODE
        }
        val record = VerificationRecord(VerificationDisposition.FAILED, scope, outcome.checks)
        return MathResult.Error(
            Diagnostic(DiagnosticCode.VERIFY_MISMATCH, failed?.span),
            ResultMetadata(span = null, budget = request.budget, verification = record),
        )
    }

    private fun uncheckedResult(request: ComputationRequest): MathResult {
        val record = VerificationRecord(VerificationDisposition.INCONCLUSIVE, VerificationScope.NONE)
        return MathResult.Inconclusive(
            Diagnostic(DiagnosticCode.VERIFY_UNAVAILABLE),
            ResultMetadata(span = null, budget = request.budget, verification = record),
        )
    }

    private fun rejectedResult(state: ResultState, diagnostic: Diagnostic, request: ComputationRequest): MathResult {
        val metadata = ResultMetadata(span = null, budget = request.budget)
        return when (state) {
            ResultState.UNDEFINED -> MathResult.Undefined(diagnostic, metadata)
            ResultState.UNSUPPORTED -> MathResult.Unsupported(diagnostic, metadata)
            else -> MathResult.Error(diagnostic, metadata)
        }
    }

    private fun stoppedResult(reason: StopReason, request: ComputationRequest): MathResult {
        val metadata = ResultMetadata(span = null, budget = request.budget)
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

        val NOT_CHECKED_IN_FULL = VerificationRecord(
            VerificationDisposition.NOT_CHECKED,
            VerificationScope.NONE,
            limitations = listOf("The full expression was not checked."),
        )

        val VERIFIER_LIMITATIONS = listOf(
            "The tree is matched to the text by the grammar's rules, not by a formal proof.",
            "Both routes rely on the platform's BigInteger arithmetic.",
        )
    }
}
