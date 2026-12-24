package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.ExactBindingSnapshot
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.ExactValue
import com.superpowercalculator.math.contracts.LimitBreach
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.Operation
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.Trace
import com.superpowercalculator.math.contracts.TraceMode
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationMethod
import com.superpowercalculator.math.contracts.VerificationRecord
import com.superpowercalculator.math.contracts.VerificationRequirement
import com.superpowercalculator.math.contracts.VerificationScope
import com.superpowercalculator.math.engine.exact.ExactEngine
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Narrow seam around the authoritative mathematical engine so production uses one
 * session-owned [ExactEngine] while JVM tests can exercise both real engine execution
 * and controlled failure/concurrency/version-mismatch fixtures.
 */
fun interface CalculatorEngine {
    fun evaluate(request: ComputationRequest): MathResult
}

class RealExactEngineAdapter(
    private val engine: ExactEngine = ExactEngine(),
) : CalculatorEngine {
    override fun evaluate(request: ComputationRequest): MathResult = engine.evaluate(request)
}

/**
 * Complete snapshot identity compared across every field before publishing a worker result.
 * [sourceId] carries zero user expression text and is always well within 64 characters.
 */
data class RequestIdentity(
    val sessionId: Long,
    val hostEpoch: Long,
    val revision: Long,
    val requestId: Long,
    val sourceId: String,
) {
    init {
        require(sourceId.length in 1..ComputationRequest.MAX_SOURCE_ID_LENGTH) {
            "sourceId must be 1..${ComputationRequest.MAX_SOURCE_ID_LENGTH} chars"
        }
    }

    companion object {
        fun create(
            sessionId: Long,
            hostEpoch: Long,
            revision: Long,
            requestId: Long,
        ): RequestIdentity {
            val id = "s$sessionId-e$hostEpoch-r$revision-q$requestId"
            return RequestIdentity(
                sessionId = sessionId,
                hostEpoch = hostEpoch,
                revision = revision,
                requestId = requestId,
                sourceId = id,
            )
        }
    }
}

enum class MemoryOperation(internal val expression: String) {
    ADD("Mem+A"),
    SUBTRACT("Mem-A"),
}

/** Why a request was dispatched. It travels with the snapshot so completion routing cannot drift. */
sealed class DispatchPurpose {
    /** The user's own calculation. */
    data object Ordinary : DispatchPurpose()

    /** An internal memory update. Its result is never a calculation, history entry or saved record. */
    data class Memory(val actionId: Long, val operation: MemoryOperation) : DispatchPurpose()
}

/**
 * Immutable worker input captured at dispatch time.
 */
data class CalculationSnapshot(
    val identity: RequestIdentity,
    val rawExpression: String,
    val representation: ExactRepresentation,
    val verificationRequirement: VerificationRequirement,
    val budget: Budget = Budget(),
    val profile: ExactRequestProfile = ExactRequestProfile.LITERAL,
    val bindings: ExactBindingSnapshot? = null,
    val purpose: DispatchPurpose = DispatchPurpose.Ordinary,
) {
    init {
        require(profile.acceptsBindings == (bindings != null)) {
            "only a bound snapshot carries exact premises"
        }
    }
}

/**
 * Request-scoped cooperative cancellation token backed by an atomic flag.
 */
class AtomicCancellationToken : CancellationToken {
    private val cancelled = AtomicBoolean(false)
    private val cancelSource = AtomicReference("caller")
    private val cancelTimestamp = AtomicReference<Long?>(null)

    fun cancel(reason: String, epochMillis: Long = System.currentTimeMillis()) {
        if (cancelled.compareAndSet(false, true)) {
            cancelSource.set(reason)
            cancelTimestamp.set(epochMillis)
        }
    }

    override fun isCancelled(): Boolean = cancelled.get()

    override val source: String
        get() = cancelSource.get()

    override val requestedAtEpochMillis: Long?
        get() = cancelTimestamp.get()
}

enum class MessageTone {
    Warning,
    Error,
    Info,
}

/**
 * Typed localization keys for all engine outcomes, diagnostics, and limits.
 * Presentation resolves Android string resources from these keys and never displays
 * raw engine `fallbackText` or `toString()` output.
 */
enum class MessageKey {
    LEX_EMPTY_INPUT,
    LEX_UNSUPPORTED_CHARACTER,
    LEX_INVALID_DECIMAL,
    PARSE_REVISE_HIGHLIGHTED,
    PARSE_UNCLOSED_PAREN,
    PARSE_INCOMPLETE_EXPR,
    SEM_AMBIGUOUS_INPUT,
    SEM_UNKNOWN_FUNCTION,
    SEM_UNSUPPORTED_OPERATOR,
    SEM_NON_INTEGER_EXPONENT,
    SEM_NON_TERMINATING_DECIMAL,
    ARITH_DIVISION_BY_ZERO,
    ARITH_ZERO_TO_ZERO,
    ARITH_ZERO_TO_NEG,
    LIMIT_INPUT_LENGTH,
    LIMIT_DIGITS,
    LIMIT_TOKENS,
    LIMIT_NESTING,
    LIMIT_AST_DEPTH,
    LIMIT_AST_NODES,
    LIMIT_EXPONENT,
    LIMIT_BIT_LENGTH,
    LIMIT_OPERATIONS,
    LIMIT_ITERATIONS,
    LIMIT_RESULT_SIZE_GENERIC,
    LIMIT_RESULT_SIZE_DECIMAL,
    LIMIT_TRACE_STEPS,
    LIMIT_TRACE_PAYLOAD,
    LIMIT_DEADLINE,
    LIMIT_MEMORY,
    LIMIT_CONCURRENCY,
    VERIFY_REQUIRED_INCOMPLETE,
    VERIFY_MISMATCH,
    VERIFY_NOT_RUN,
    TRACE_ORIGIN_INVALID,
    INTERNAL_ERROR,
    UNAVAILABLE_RESULT_TYPE,
    SEM_UNKNOWN_NAME,
    SEM_MISSING_BINDING,
    SEM_BINDING_REFERENCE_REQUIRED,
    TRACE_BINDING_UNAVAILABLE,
    TRACE_BINDING_UNSUPPORTED,
}

enum class RecoveryAction {
    ShowFraction,
    RequireCheck,
    CalculateWithOptionalCheck,
    Retry,
    ViewLimitDetails,
}

data class LimitDetail(
    val kind: LimitKind,
    val stage: Stage,
    val limit: Long,
    val observed: Long,
    val measurement: Measurement,
)

enum class ExactDisplayForm {
    INTEGER,
    FRACTION,
    DECIMAL,
}

data class CheckSummary(
    val isChecked: Boolean,
    val disposition: VerificationDisposition,
    val scope: VerificationScope,
    val methods: List<VerificationMethod>,
    val checkCount: Int,
    val hasSourceCorrespondence: Boolean,
    val sharesPlatformBigInteger: Boolean,
    val limitations: List<String>,
    val versions: ContractVersions,
)

/**
 * Precomputed, immutable presentation payload prepared entirely on the CPU worker thread.
 * No recomposition triggers BigInteger conversion or exact formatting.
 */
data class ExactResultDisplay(
    val canonicalText: String,
    val numeratorText: String,
    val denominatorText: String,
    val representation: ExactRepresentation,
    val form: ExactDisplayForm,
    val isInteger: Boolean,
    val characterCount: Int,
    val checkSummary: CheckSummary,
) {
    val canSwitchRepresentation: Boolean get() = !isInteger
    val oppositeRepresentation: ExactRepresentation
        get() = if (representation == ExactRepresentation.FRACTION) {
            ExactRepresentation.DECIMAL
        } else {
            ExactRepresentation.FRACTION
        }
}

data class AcceptedExactResult(
    val identity: RequestIdentity,
    val verificationRequirement: VerificationRequirement,
    val display: ExactResultDisplay,
    val engineResult: MathResult.Exact,
) {
    /** True when a check of this result covers arithmetic on saved values, never those values. */
    val restsOnSavedPremise: Boolean
        get() = engineResult.metadata.bindingEvidence?.entries.orEmpty()
            .any { it.origin.kind == BindingOriginKind.HISTORICAL_UNTRUSTED }
}

data class AcceptedFailure(
    val identity: RequestIdentity,
    val representation: ExactRepresentation,
    val verificationRequirement: VerificationRequirement,
    val tone: MessageTone,
    val messageKey: MessageKey,
    val span: ValidatedSpan?,
    val limitDetail: LimitDetail?,
    val recoveryActions: List<RecoveryAction>,
    val requiresEditBeforeRetry: Boolean,
)

/**
 * Trace disposition mapped at the adapter boundary for regression verification.
 * The first slice always sends [TraceMode.NONE] and never exposes a trace UI control.
 */
sealed class TraceDisposition {
    data object NoneRequested : TraceDisposition()
    data class Available(val stepCount: Int) : TraceDisposition()
    data object Unavailable : TraceDisposition()
    data object BudgetExceeded : TraceDisposition()
    data object OriginRejected : TraceDisposition()
}

sealed class WorkerEvaluationOutcome {
    data class Exact(val result: AcceptedExactResult) : WorkerEvaluationOutcome()
    data class Failure(val failure: AcceptedFailure) : WorkerEvaluationOutcome()
    data class Cancelled(val stage: Stage?) : WorkerEvaluationOutcome()
}

/**
 * Evaluates a [CalculationSnapshot] on a background worker thread, enforces version/state/
 * verification fail-closed invariants, captures lazy canonical exact text off-main, and checks
 * cooperative cancellation before and after formatting.
 */
object ExactEngineAdapter {
    fun executeOnWorker(
        engine: CalculatorEngine,
        snapshot: CalculationSnapshot,
        token: CancellationToken,
    ): WorkerEvaluationOutcome {
        if (token.isCancelled()) {
            return WorkerEvaluationOutcome.Cancelled(Stage.INPUT)
        }
        val request = ComputationRequest(
            expression = snapshot.rawExpression,
            budget = snapshot.budget,
            verification = snapshot.verificationRequirement,
            trace = TraceMode.NONE,
            representation = snapshot.representation,
            cancellation = token,
            sourceId = snapshot.identity.sourceId,
            profile = snapshot.profile,
            bindings = snapshot.bindings,
        )
        val rawResult = try {
            engine.evaluate(request)
        } catch (_: RuntimeException) {
            return WorkerEvaluationOutcome.Failure(
                failureFor(
                    snapshot = snapshot,
                    tone = MessageTone.Error,
                    messageKey = MessageKey.INTERNAL_ERROR,
                ),
            )
        }
        if (token.isCancelled()) {
            return WorkerEvaluationOutcome.Cancelled(Stage.COMPLETION)
        }
        return mapResultOnWorker(rawResult, snapshot, token)
    }

    /**
     * Maps any [MathResult] into a typed [WorkerEvaluationOutcome] while enforcing all
     * P04 truth, version, span, and fail-closed invariants.
     */
    fun mapResultOnWorker(
        result: MathResult,
        snapshot: CalculationSnapshot,
        token: CancellationToken = CancellationToken.NEVER,
    ): WorkerEvaluationOutcome {
        if (result is MathResult.Cancelled && snapshot.profile == ExactRequestProfile.LITERAL) {
            return WorkerEvaluationOutcome.Cancelled(result.stage)
        }

        if (result.metadata.versions != snapshot.profile.versions ||
            (snapshot.profile != ExactRequestProfile.LITERAL &&
                result.metadata.verification.versions != snapshot.profile.versions)
        ) {
            return WorkerEvaluationOutcome.Failure(
                failureFor(
                    snapshot = snapshot,
                    tone = MessageTone.Info,
                    messageKey = MessageKey.UNAVAILABLE_RESULT_TYPE,
                ),
            )
        }

        return when (result) {
            is MathResult.Exact -> mapExactResult(result, snapshot, token)
            is MathResult.Undefined -> mapUndefined(result, snapshot)
            is MathResult.Unsupported -> mapUnsupported(result, snapshot)
            is MathResult.Inconclusive -> mapInconclusive(snapshot)
            is MathResult.ResourceLimit -> mapResourceLimit(result, snapshot)
            is MathResult.Error -> mapError(result, snapshot)
            is MathResult.Approximate,
            is MathResult.ConditionallyValid,
            is MathResult.NoSolution,
            is MathResult.InfiniteSolutions,
            -> WorkerEvaluationOutcome.Failure(
                failureFor(
                    snapshot = snapshot,
                    tone = MessageTone.Info,
                    messageKey = MessageKey.UNAVAILABLE_RESULT_TYPE,
                ),
            )
            is MathResult.Cancelled -> WorkerEvaluationOutcome.Cancelled(result.stage)
        }
    }

    /**
     * Explicit trace-mapping boundary check (for contract/regression testing).
     */
    fun mapTraceDisposition(mode: TraceMode, trace: Trace): TraceDisposition {
        if (mode == TraceMode.NONE) return TraceDisposition.NoneRequested
        return when (trace) {
            is Trace.Available -> TraceDisposition.Available(trace.steps.size)
            is Trace.Unavailable -> when (trace.reason.code) {
                DiagnosticCode.TRACE_LIMIT -> TraceDisposition.BudgetExceeded
                DiagnosticCode.TRACE_ORIGIN_INVALID -> TraceDisposition.OriginRejected
                else -> TraceDisposition.Unavailable
            }
        }
    }

    private fun mapExactResult(
        result: MathResult.Exact,
        snapshot: CalculationSnapshot,
        token: CancellationToken,
    ): WorkerEvaluationOutcome {
        // Verify representation matches request (no silent format substitution).
        val valueMatchesRequest = when (snapshot.representation) {
            ExactRepresentation.FRACTION -> result.value is ExactValue.Fraction
            ExactRepresentation.DECIMAL -> result.value is ExactValue.Decimal
        }
        if (!valueMatchesRequest) {
            return WorkerEvaluationOutcome.Failure(
                failureFor(
                    snapshot = snapshot,
                    tone = MessageTone.Error,
                    messageKey = MessageKey.INTERNAL_ERROR,
                ),
            )
        }

        // Reject impossible verification metadata or unchecked REQUIRED responses fail-closed.
        val verification = result.metadata.verification
        if (verification.versions != snapshot.profile.versions) {
            return WorkerEvaluationOutcome.Failure(
                failureFor(
                    snapshot = snapshot,
                    tone = MessageTone.Info,
                    messageKey = MessageKey.UNAVAILABLE_RESULT_TYPE,
                ),
            )
        }

        if (snapshot.profile.acceptsBindings && !matchesBindingEvidence(result, snapshot)) {
            return WorkerEvaluationOutcome.Failure(
                failureFor(snapshot, MessageTone.Error, MessageKey.INTERNAL_ERROR),
            )
        }

        val isFullyChecked = isGenuineFullExpressionCheck(verification, snapshot.profile)
        if (verification.disposition == VerificationDisposition.VERIFIED_EXACT && !isFullyChecked) {
            return WorkerEvaluationOutcome.Failure(
                failureFor(
                    snapshot = snapshot,
                    tone = MessageTone.Error,
                    messageKey = MessageKey.INTERNAL_ERROR,
                ),
            )
        }
        if (snapshot.verificationRequirement == VerificationRequirement.REQUIRED && !isFullyChecked) {
            return mapInconclusive(snapshot)
        }

        // Capture lazy canonical text and components ONCE on the CPU worker thread.
        val rational = result.value.rational
        val canonicalText = result.value.text
        if (token.isCancelled()) {
            return WorkerEvaluationOutcome.Cancelled(Stage.FORMATTING)
        }
        if (canonicalText.length > Budget.MAX_RESULT_UNITS) {
            return WorkerEvaluationOutcome.Failure(
                failureFor(
                    snapshot = snapshot,
                    tone = MessageTone.Warning,
                    messageKey = MessageKey.LIMIT_RESULT_SIZE_GENERIC,
                ),
            )
        }
        val numeratorText = rational.numerator.toString()
        val denominatorText = rational.denominator.toString()
        if (token.isCancelled()) {
            return WorkerEvaluationOutcome.Cancelled(Stage.COMPLETION)
        }

        val form = when {
            rational.isInteger -> ExactDisplayForm.INTEGER
            snapshot.representation == ExactRepresentation.DECIMAL -> ExactDisplayForm.DECIMAL
            else -> ExactDisplayForm.FRACTION
        }
        val methods = verification.checks.map { it.method }.distinct()
        val hasSourceCheck = verification.checks.any { it.operation == Operation.SOURCE_CORRESPONDENCE && it.passed }
        val checkSummary = CheckSummary(
            isChecked = isFullyChecked,
            disposition = verification.disposition,
            scope = verification.scope,
            methods = methods,
            checkCount = verification.checks.size,
            hasSourceCorrespondence = hasSourceCheck,
            sharesPlatformBigInteger = isFullyChecked,
            limitations = verification.limitations,
            versions = verification.versions,
        )

        val display = ExactResultDisplay(
            canonicalText = canonicalText,
            numeratorText = numeratorText,
            denominatorText = denominatorText,
            representation = snapshot.representation,
            form = form,
            isInteger = rational.isInteger,
            characterCount = canonicalText.length,
            checkSummary = checkSummary,
        )
        return WorkerEvaluationOutcome.Exact(
            AcceptedExactResult(
                identity = snapshot.identity,
                verificationRequirement = snapshot.verificationRequirement,
                display = display,
                engineResult = result,
            ),
        )
    }

    private fun isGenuineFullExpressionCheck(record: VerificationRecord, profile: ExactRequestProfile): Boolean {
        if (record.disposition != VerificationDisposition.VERIFIED_EXACT) return false
        val expectedScope = if (profile.acceptsBindings) VerificationScope.FULL_EXPRESSION_WITH_BINDINGS
            else VerificationScope.FULL_EXPRESSION
        if (record.scope != expectedScope) return false
        if (record.versions != profile.versions) return false
        if (record.checks.isEmpty()) return false
        if (!record.checks.all { it.passed }) return false
        val hasIndependent = record.checks.any { it.method == VerificationMethod.INDEPENDENT_REIMPLEMENTATION }
        val hasSource = record.checks.any { it.operation == Operation.SOURCE_CORRESPONDENCE }
        return hasIndependent && hasSource
    }

    /**
     * Check the result's named-input evidence against the captured request, not a live bank.
     * This bounded token scan checks only expected named premises; syntax and mathematical
     * source correspondence still belong to the engine and its independent verifier.
     */
    private fun matchesBindingEvidence(result: MathResult.Exact, snapshot: CalculationSnapshot): Boolean {
        val supplied = snapshot.bindings ?: return false
        val evidence = result.metadata.bindingEvidence ?: return false
        val text = snapshot.rawExpression
        val localized = snapshot.profile.acceptsArabicIndicDigits
        if (text.length > snapshot.budget.maxInputUnits) return false
        val expected = HashSet<BindingSlot>()
        val occurrences = HashSet<SourceSpan>()
        var position = 0
        var line = 1
        var lineStart = 0
        while (position < text.length) {
            val ch = text[position]
            if (ch in 'a'..'z' || ch in 'A'..'Z' || ch == '_') {
                val start = position
                while (position < text.length) {
                    val next = text[position]
                    if (next !in 'a'..'z' && next !in 'A'..'Z' && next !in '0'..'9' && next != '_' &&
                        !(localized && next in '\u0660'..'\u0669')
                    ) break
                    position++
                }
                if (position - start > 3) return false
                val slot = BindingSlot.fromSpelling(text.substring(start, position)) ?: return false
                if (supplied[slot] == null) return false
                expected.add(slot)
                occurrences.add(SourceSpan(start, position, line, start - lineStart + 1, snapshot.identity.sourceId))
            } else {
                position++
                if (ch == '\n' || (ch == '\r' && text.getOrNull(position) != '\n')) {
                    line++
                    lineStart = position
                }
            }
        }
        if (expected.isEmpty() || evidence.size != expected.size ||
            evidence.entries.any { it.slot !in expected || supplied[it.slot] != it }
        ) return false
        val record = result.metadata.verification
        if (record.disposition == VerificationDisposition.NOT_CHECKED) {
            return record.scope == VerificationScope.NONE
        }
        // Reject checked metadata whose structural or arithmetic checks point outside
        // the captured source, even when the named-input subset itself agrees.
        if (record.checks.any {
            ExpressionEdit.validateDiagnosticSpan(it.span, snapshot.identity.sourceId, text) == null
        }) return false
        val premiseChecks = record.checks.filter { it.operation == Operation.BOUND_OPERAND }
        return premiseChecks.size == occurrences.size && premiseChecks.all {
            it.passed && it.method == VerificationMethod.INDEPENDENT_REIMPLEMENTATION && it.span in occurrences
        } && premiseChecks.map { it.span }.toSet() == occurrences
    }

    private fun mapUndefined(
        result: MathResult.Undefined,
        snapshot: CalculationSnapshot,
    ): WorkerEvaluationOutcome.Failure {
        val key = when (result.reason.code) {
            DiagnosticCode.ARITH_DIVISION_BY_ZERO -> MessageKey.ARITH_DIVISION_BY_ZERO
            DiagnosticCode.ARITH_ZERO_TO_ZERO -> MessageKey.ARITH_ZERO_TO_ZERO
            DiagnosticCode.ARITH_ZERO_TO_NEG -> MessageKey.ARITH_ZERO_TO_NEG
            else -> mapDiagnosticCode(result.reason.code)
        }
        return WorkerEvaluationOutcome.Failure(
            failureFor(
                snapshot = snapshot,
                tone = MessageTone.Error,
                messageKey = key,
                span = validatedSpan(result.reason, snapshot),
            ),
        )
    }

    private fun mapUnsupported(
        result: MathResult.Unsupported,
        snapshot: CalculationSnapshot,
    ): WorkerEvaluationOutcome.Failure {
        val key = mapDiagnosticCode(result.reason.code)
        val recoveries = if (result.reason.code == DiagnosticCode.SEM_NON_TERMINATING_DECIMAL) {
            listOf(RecoveryAction.ShowFraction)
        } else {
            emptyList()
        }
        val tone = if (result.reason.code == DiagnosticCode.SEM_NON_TERMINATING_DECIMAL) {
            MessageTone.Info
        } else {
            MessageTone.Error
        }
        return WorkerEvaluationOutcome.Failure(
            failureFor(
                snapshot = snapshot,
                tone = tone,
                messageKey = key,
                span = validatedSpan(result.reason, snapshot),
                recoveryActions = recoveries,
            ),
        )
    }

    private fun mapInconclusive(snapshot: CalculationSnapshot): WorkerEvaluationOutcome.Failure =
        WorkerEvaluationOutcome.Failure(
            failureFor(
                snapshot = snapshot,
                tone = MessageTone.Warning,
                messageKey = MessageKey.VERIFY_REQUIRED_INCOMPLETE,
                recoveryActions = listOf(
                    RecoveryAction.RequireCheck,
                    RecoveryAction.CalculateWithOptionalCheck,
                ),
            ),
        )

    private fun mapResourceLimit(
        result: MathResult.ResourceLimit,
        snapshot: CalculationSnapshot,
    ): WorkerEvaluationOutcome.Failure {
        val breach: LimitBreach = result.breach
        val key = when (breach.kind) {
            LimitKind.INPUT_LENGTH -> MessageKey.LIMIT_INPUT_LENGTH
            LimitKind.DIGITS -> MessageKey.LIMIT_DIGITS
            LimitKind.EXPONENT -> MessageKey.LIMIT_EXPONENT
            LimitKind.TOKENS -> MessageKey.LIMIT_TOKENS
            LimitKind.NESTING -> MessageKey.LIMIT_NESTING
            LimitKind.AST_DEPTH -> MessageKey.LIMIT_AST_DEPTH
            LimitKind.AST_NODES -> MessageKey.LIMIT_AST_NODES
            LimitKind.BIT_LENGTH -> MessageKey.LIMIT_BIT_LENGTH
            LimitKind.OPERATIONS -> MessageKey.LIMIT_OPERATIONS
            LimitKind.ITERATIONS -> MessageKey.LIMIT_ITERATIONS
            LimitKind.RESULT_SIZE -> if (snapshot.representation == ExactRepresentation.DECIMAL) {
                MessageKey.LIMIT_RESULT_SIZE_DECIMAL
            } else {
                MessageKey.LIMIT_RESULT_SIZE_GENERIC
            }
            LimitKind.TRACE_STEPS -> MessageKey.LIMIT_TRACE_STEPS
            LimitKind.TRACE_PAYLOAD -> MessageKey.LIMIT_TRACE_PAYLOAD
            LimitKind.DEADLINE -> MessageKey.LIMIT_DEADLINE
            LimitKind.MEMORY -> MessageKey.LIMIT_MEMORY
            LimitKind.CONCURRENCY -> MessageKey.LIMIT_CONCURRENCY
        }

        val recoveries = buildList {
            when (breach.kind) {
                LimitKind.DEADLINE, LimitKind.CONCURRENCY -> add(RecoveryAction.Retry)
                LimitKind.RESULT_SIZE -> {
                    if (snapshot.representation == ExactRepresentation.DECIMAL) {
                        add(RecoveryAction.ShowFraction)
                    }
                }
                else -> Unit
            }
            add(RecoveryAction.ViewLimitDetails)
        }

        return WorkerEvaluationOutcome.Failure(
            failureFor(
                snapshot = snapshot,
                tone = MessageTone.Warning,
                messageKey = key,
                span = validatedSpan(result.reason, snapshot),
                limitDetail = LimitDetail(
                    kind = breach.kind,
                    stage = breach.stage,
                    limit = breach.limit,
                    observed = breach.observed,
                    measurement = breach.measurement,
                ),
                recoveryActions = recoveries,
            ),
        )
    }

    private fun mapError(
        result: MathResult.Error,
        snapshot: CalculationSnapshot,
    ): WorkerEvaluationOutcome.Failure {
        val code = result.reason.code
        val key = mapDiagnosticCode(code)
        val isMismatch = code == DiagnosticCode.VERIFY_MISMATCH
        val span = if (isMismatch || code == DiagnosticCode.INTERNAL_ERROR) {
            null
        } else {
            validatedSpan(result.reason, snapshot)
        }
        return WorkerEvaluationOutcome.Failure(
            failureFor(
                snapshot = snapshot,
                tone = MessageTone.Error,
                messageKey = key,
                span = span,
                requiresEditBeforeRetry = isMismatch,
            ),
        )
    }

    internal fun mapDiagnosticCode(code: DiagnosticCode): MessageKey = when (code) {
        DiagnosticCode.LEX_EMPTY_INPUT -> MessageKey.LEX_EMPTY_INPUT
        DiagnosticCode.LEX_UNEXPECTED_CHAR,
        DiagnosticCode.LEX_UNSUPPORTED_UNICODE,
        -> MessageKey.LEX_UNSUPPORTED_CHARACTER
        DiagnosticCode.LEX_INVALID_DECIMAL -> MessageKey.LEX_INVALID_DECIMAL
        DiagnosticCode.PARSE_UNEXPECTED_TOKEN,
        DiagnosticCode.PARSE_TRAILING_TOKENS,
        -> MessageKey.PARSE_REVISE_HIGHLIGHTED
        DiagnosticCode.PARSE_UNCLOSED_PAREN -> MessageKey.PARSE_UNCLOSED_PAREN
        DiagnosticCode.PARSE_INCOMPLETE_EXPR -> MessageKey.PARSE_INCOMPLETE_EXPR
        DiagnosticCode.SEM_AMBIGUOUS_INPUT -> MessageKey.SEM_AMBIGUOUS_INPUT
        DiagnosticCode.SEM_UNKNOWN_FUNCTION -> MessageKey.SEM_UNKNOWN_FUNCTION
        DiagnosticCode.SEM_UNSUPPORTED_OPERATOR -> MessageKey.SEM_UNSUPPORTED_OPERATOR
        DiagnosticCode.SEM_NON_INTEGER_EXPONENT -> MessageKey.SEM_NON_INTEGER_EXPONENT
        DiagnosticCode.SEM_NON_TERMINATING_DECIMAL -> MessageKey.SEM_NON_TERMINATING_DECIMAL
        DiagnosticCode.ARITH_DIVISION_BY_ZERO -> MessageKey.ARITH_DIVISION_BY_ZERO
        DiagnosticCode.ARITH_ZERO_TO_NEG -> MessageKey.ARITH_ZERO_TO_NEG
        DiagnosticCode.ARITH_ZERO_TO_ZERO -> MessageKey.ARITH_ZERO_TO_ZERO
        DiagnosticCode.ARITH_OVERFLOW_LIMIT -> MessageKey.LIMIT_BIT_LENGTH
        DiagnosticCode.LIMIT_INPUT_LENGTH -> MessageKey.LIMIT_INPUT_LENGTH
        DiagnosticCode.LIMIT_DIGITS -> MessageKey.LIMIT_DIGITS
        DiagnosticCode.LIMIT_EXPONENT -> MessageKey.LIMIT_EXPONENT
        DiagnosticCode.LIMIT_TOKENS -> MessageKey.LIMIT_TOKENS
        DiagnosticCode.LIMIT_NESTING -> MessageKey.LIMIT_NESTING
        DiagnosticCode.LIMIT_AST_DEPTH -> MessageKey.LIMIT_AST_DEPTH
        DiagnosticCode.LIMIT_AST_NODES -> MessageKey.LIMIT_AST_NODES
        DiagnosticCode.LIMIT_BIT_LENGTH -> MessageKey.LIMIT_BIT_LENGTH
        DiagnosticCode.LIMIT_OPERATIONS -> MessageKey.LIMIT_OPERATIONS
        DiagnosticCode.LIMIT_ITERATIONS -> MessageKey.LIMIT_ITERATIONS
        DiagnosticCode.LIMIT_RESULT_SIZE -> MessageKey.LIMIT_RESULT_SIZE_GENERIC
        DiagnosticCode.LIMIT_TRACE_SIZE -> MessageKey.LIMIT_TRACE_STEPS
        DiagnosticCode.LIMIT_DEADLINE -> MessageKey.LIMIT_DEADLINE
        DiagnosticCode.LIMIT_MEMORY -> MessageKey.LIMIT_MEMORY
        DiagnosticCode.LIMIT_CONCURRENCY -> MessageKey.LIMIT_CONCURRENCY
        DiagnosticCode.VERIFY_MISMATCH -> MessageKey.VERIFY_MISMATCH
        DiagnosticCode.VERIFY_UNAVAILABLE,
        DiagnosticCode.VERIFY_INCONCLUSIVE,
        -> MessageKey.VERIFY_REQUIRED_INCOMPLETE
        DiagnosticCode.VERIFY_NOT_RUN -> MessageKey.VERIFY_NOT_RUN
        DiagnosticCode.TRACE_UNAVAILABLE -> MessageKey.INTERNAL_ERROR
        DiagnosticCode.TRACE_LIMIT -> MessageKey.LIMIT_TRACE_STEPS
        DiagnosticCode.TRACE_ORIGIN_INVALID -> MessageKey.TRACE_ORIGIN_INVALID
        DiagnosticCode.CANCELLED -> MessageKey.INTERNAL_ERROR
        DiagnosticCode.INTERNAL_ERROR -> MessageKey.INTERNAL_ERROR
        DiagnosticCode.SEM_UNKNOWN_NAME -> MessageKey.SEM_UNKNOWN_NAME
        DiagnosticCode.SEM_MISSING_BINDING -> MessageKey.SEM_MISSING_BINDING
        DiagnosticCode.SEM_BINDING_REFERENCE_REQUIRED -> MessageKey.SEM_BINDING_REFERENCE_REQUIRED
        DiagnosticCode.TRACE_BINDING_UNAVAILABLE -> MessageKey.TRACE_BINDING_UNAVAILABLE
        DiagnosticCode.TRACE_BINDING_UNSUPPORTED -> MessageKey.TRACE_BINDING_UNSUPPORTED
    }

    private fun validatedSpan(diagnostic: Diagnostic, snapshot: CalculationSnapshot): ValidatedSpan? =
        ExpressionEdit.validateDiagnosticSpan(
            span = diagnostic.span,
            expectedSourceId = snapshot.identity.sourceId,
            rawText = snapshot.rawExpression,
        )

    private fun failureFor(
        snapshot: CalculationSnapshot,
        tone: MessageTone,
        messageKey: MessageKey,
        span: ValidatedSpan? = null,
        limitDetail: LimitDetail? = null,
        recoveryActions: List<RecoveryAction> = emptyList(),
        requiresEditBeforeRetry: Boolean = false,
    ): AcceptedFailure = AcceptedFailure(
        identity = snapshot.identity,
        representation = snapshot.representation,
        verificationRequirement = snapshot.verificationRequirement,
        tone = tone,
        messageKey = messageKey,
        span = span,
        limitDetail = limitDetail,
        recoveryActions = recoveryActions,
        requiresEditBeforeRetry = requiresEditBeforeRetry,
    )
}
