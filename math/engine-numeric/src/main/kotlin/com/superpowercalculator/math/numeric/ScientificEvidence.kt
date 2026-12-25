package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.Rational
import java.math.BigInteger

/**
 * Evaluator candidates are not admitted scientific results. These records are
 * deliberately module-internal, and the independent checker treats every field
 * as untrusted, including kind, links, spans, promotion bounds and step order.
 */
internal sealed class NumericCandidate {
    class Exact(val value: Rational) : NumericCandidate()
    class Enclosed(val interval: ScientificIntervals.Interval) : NumericCandidate()
}

internal enum class NumericRule {
    LITERAL, GROUP, UNARY_PLUS, EXACT_NEGATE, ENCLOSED_NEGATE,
    EXACT_BINARY, ENCLOSED_BINARY, EXACT_ZERO_PRODUCT,
    EXACT_ROOT, IRRATIONAL_ROOT, ENCLOSED_ROOT,
    EXACT_POWER, ENCLOSED_POWER, NONZERO_ENCLOSED_POWER_ZERO,
}

internal enum class PowerStepKind { SQUARE, MULTIPLY_BASE, RECIPROCAL }

/**
 * A step consumes the previous step's enclosure (or the checked base for
 * step 0). MULTIPLY_BASE also consumes that original base; RECIPROCAL
 * consumes exact one as numerator. Bit indices descend from the bit below
 * the leading 1; the final reciprocal has bitIndex -1.
 */
internal class PowerStep(
    val index: Int,
    val bitIndex: Int,
    val kind: PowerStepKind,
    val result: ScientificIntervals.Interval,
)

internal class EnclosedPowerEvidence(val exponent: Int, val steps: List<PowerStep>)

/** A nonsquare reduced component proves the rational root cannot be rational. */
internal enum class RootComponent { NUMERATOR, DENOMINATOR }

internal class NonsquareWitness(val component: RootComponent, val floor: BigInteger)

/** Exactly one record for each independently reconstructable postorder node. */
internal class NodeEvidence(
    val nodeIndex: Int,
    val kind: ScientificNodeKind,
    val span: ScientificSpan,
    val tokenSpan: ScientificSpan,
    val left: Int,
    val right: Int,
    val rule: NumericRule,
    val result: NumericCandidate,
    val leftPromotion: ScientificIntervals.Interval?,
    val rightPromotion: ScientificIntervals.Interval?,
    val power: EnclosedPowerEvidence?,
    val nonsquare: NonsquareWitness? = null,
)

/** A complete pass, never exposed as a public success or a verified value. */
internal class ScientificPassCandidate(
    val workingDigits: Int?,
    val evidence: List<NodeEvidence>,
) {
    val result: NumericCandidate get() = evidence.last().result
}

/**
 * All that one pass asks the checker to confirm: its evidence and the rounding
 * derived from it. Nothing in a claim is read for publication before the check.
 */
internal class ScientificPassClaim(
    val candidate: ScientificPassCandidate,
    val rounded: ScientificIntervals.Rounded?,
)

internal enum class EvaluationIssue {
    UNDEFINED, UNSUPPORTED_OPERATION, UNRESOLVED_DOMAIN,
}

internal class ScientificEvaluationFailure(
    val issue: EvaluationIssue,
    val span: ScientificSpan,
) : RuntimeException()
