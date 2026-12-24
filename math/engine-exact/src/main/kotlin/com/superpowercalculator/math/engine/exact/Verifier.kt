package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.ExactBindingSnapshot
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationCheck
import com.superpowercalculator.math.parser.Expr

/**
 * What the engine read and computed: [source] is the raw expression, [values] holds one value
 * per node, at [Expr.index], and [published] is the value about to be returned.
 * [arabicIndicDigits] is what the request's profile allows in a number, not what the parser found.
 */
internal class VerificationInput(
    val source: String,
    val root: Expr,
    val values: Array<Rational?>,
    val published: Rational,
    val bindings: ExactBindingSnapshot? = null,
    val sourceId: String = root.span.sourceId,
    val arabicIndicDigits: Boolean = false,
)

/** A verifier can only agree, disagree or give up. It has no way to supply a value. */
internal sealed class VerificationOutcome {
    abstract val checks: List<VerificationCheck>

    class Passed(override val checks: List<VerificationCheck>) : VerificationOutcome()

    class Mismatch(override val checks: List<VerificationCheck>) : VerificationOutcome()

    /** The verifier's own budget ran out before every node was covered. */
    class Unavailable(override val checks: List<VerificationCheck>) : VerificationOutcome()
}

internal fun interface Verifier {
    fun verify(input: VerificationInput, context: InvocationContext): VerificationOutcome
}
