package com.superpowercalculator.math.contracts

import java.math.RoundingMode

/** Wire names follow ENGINE_CONTRACT section 3. */
enum class ResultState {
    EXACT,
    APPROXIMATE,
    CONDITIONALLY_VALID,
    NO_SOLUTION,
    INFINITE_SOLUTIONS,
    UNDEFINED,
    INCONCLUSIVE,
    UNSUPPORTED,
    RESOURCE_LIMIT,
    CANCELLED,
    ERROR,
}

enum class NumberDomain { REAL, COMPLEX }

/** Part of the contract for the scientific phase; P03 arithmetic has no angle mode. */
enum class AngleMode { DEGREES, RADIANS, GRADIANS }

data class PrecisionInfo(
    val exact: Boolean,
    val significantDigits: Int? = null,
    val rounding: RoundingMode? = null,
)

data class Assumption(val subject: String, val condition: String, val origin: String)

/** Justification for a solver outcome. P03 declares the states but produces neither. */
data class SolutionEvidence(val domain: NumberDomain, val justification: String)

class ResultMetadata @JvmOverloads constructor(
    val span: SourceSpan?,
    val budget: Budget,
    val verification: VerificationRecord = VerificationRecord.NOT_CHECKED,
    val trace: Trace = Trace.NOT_REQUESTED,
    val precision: PrecisionInfo? = null,
    val domain: NumberDomain = NumberDomain.REAL,
    val angleMode: AngleMode? = null,
    assumptions: List<Assumption> = emptyList(),
    val versions: ContractVersions = ContractVersions.CURRENT,
    /** Only referenced exact premises; never populated for a non-value outcome. */
    val bindingEvidence: ExactBindingSnapshot? = null,
) {
    val assumptions: List<Assumption> = assumptions.snapshot()

    init {
        if (versions.acceptsBindings) {
            require(verification.versions == versions) { "bound verification version must match its result" }
            require(trace is Trace.Unavailable) { "bound traces are not supported by this profile" }
        } else {
            require(bindingEvidence == null) { "binding evidence requires the bound profile" }
            require(!verification.versions.acceptsBindings) { "bound verification requires its result profile" }
            val localized = ContractVersions.LITERAL_LOCALIZED
            require((versions == localized) == (verification.versions == localized)) {
                "localized verification version must match its result"
            }
        }
    }
}

/**
 * The immutable envelope every evaluation returns. Only EXACT, APPROXIMATE and
 * CONDITIONALLY_VALID carry a value; every other state is unable to hold one, and also refuses
 * a trace or a verified disposition that could leak one.
 */
sealed class MathResult(
    val state: ResultState,
    val metadata: ResultMetadata,
    diagnostics: List<Diagnostic>,
) {
    val diagnostics: List<Diagnostic> = diagnostics.snapshot()

    init {
        if (metadata.versions.acceptsBindings) {
            when (state) {
                ResultState.EXACT -> require((metadata.bindingEvidence?.size ?: 0) > 0) {
                    "bound exact result needs referenced premise evidence"
                }
                ResultState.ERROR, ResultState.UNSUPPORTED, ResultState.UNDEFINED,
                ResultState.INCONCLUSIVE, ResultState.RESOURCE_LIMIT, ResultState.CANCELLED ->
                    require(metadata.bindingEvidence == null) { "a non-value result cannot carry premises" }
                else -> throw IllegalArgumentException("result state is not supported by the bound exact profile")
            }
        }
    }

    class Exact(
        val value: ExactValue,
        metadata: ResultMetadata,
        diagnostics: List<Diagnostic> = emptyList(),
    ) : MathResult(ResultState.EXACT, metadata, diagnostics) {
        init {
            require(
                metadata.verification.disposition == VerificationDisposition.VERIFIED_EXACT ||
                    metadata.verification.disposition == VerificationDisposition.NOT_CHECKED,
            ) { "an exact value cannot carry a failed or inconclusive check" }
        }
    }

    class Approximate(
        val value: ApproximateValue,
        metadata: ResultMetadata,
    ) : MathResult(ResultState.APPROXIMATE, metadata, emptyList())

    class ConditionallyValid(
        val value: ExactValue,
        conditions: List<Assumption>,
        metadata: ResultMetadata,
    ) : MathResult(ResultState.CONDITIONALLY_VALID, metadata, emptyList()) {
        val conditions: List<Assumption> = conditions.snapshot()

        init {
            require(this.conditions.isNotEmpty()) { "a conditional result needs its conditions" }
        }
    }

    /** Base of the states that have no value. */
    sealed class WithoutValue(
        state: ResultState,
        metadata: ResultMetadata,
        diagnostics: List<Diagnostic>,
    ) : MathResult(state, metadata, diagnostics) {
        init {
            require(metadata.trace is Trace.Unavailable) { "a result without a value carries no trace" }
            val disposition = metadata.verification.disposition
            require(
                disposition != VerificationDisposition.VERIFIED_EXACT &&
                    disposition != VerificationDisposition.VERIFIED_APPROXIMATE,
            ) { "a result without a value cannot be verified" }
        }
    }

    class NoSolution(
        val evidence: SolutionEvidence,
        metadata: ResultMetadata,
    ) : WithoutValue(ResultState.NO_SOLUTION, metadata, emptyList())

    class InfiniteSolutions(
        val evidence: SolutionEvidence,
        metadata: ResultMetadata,
    ) : WithoutValue(ResultState.INFINITE_SOLUTIONS, metadata, emptyList())

    class Undefined(
        val reason: Diagnostic,
        metadata: ResultMetadata,
    ) : WithoutValue(ResultState.UNDEFINED, metadata, listOf(reason))

    class Inconclusive(
        val reason: Diagnostic,
        metadata: ResultMetadata,
    ) : WithoutValue(ResultState.INCONCLUSIVE, metadata, listOf(reason))

    class Unsupported(
        val reason: Diagnostic,
        metadata: ResultMetadata,
    ) : WithoutValue(ResultState.UNSUPPORTED, metadata, listOf(reason))

    class ResourceLimit(
        val breach: LimitBreach,
        val reason: Diagnostic,
        metadata: ResultMetadata,
    ) : WithoutValue(ResultState.RESOURCE_LIMIT, metadata, listOf(reason))

    class Cancelled(
        val stage: Stage,
        val source: String,
        val requestedAtEpochMillis: Long?,
        metadata: ResultMetadata,
    ) : WithoutValue(ResultState.CANCELLED, metadata, listOf(Diagnostic(DiagnosticCode.CANCELLED)))

    class Error(
        val reason: Diagnostic,
        metadata: ResultMetadata,
    ) : WithoutValue(ResultState.ERROR, metadata, listOf(reason))
}
