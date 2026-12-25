package com.superpowercalculator.math.numeric

import java.math.BigInteger

/**
 * Checks source correspondence and literal authority only. No success verdict
 * for arithmetic may be inferred from this phase. Independent raw parse and
 * literal reconstruction share only the bounded integer primitive layer.
 */
internal class IndependentSourceProof(private val request: ScientificRequest, private val arena: NumericArena) {
    private val ints = BoundedIntegers(arena)
    private val ledger get() = arena.ledger
    private var used = false

    private fun same(a: ScientificSpan, b: ScientificSpan): Boolean =
        a.sourceId == b.sourceId && a.start == b.start && a.endExclusive == b.endExclusive &&
            a.line == b.line && a.column == b.column && a.endLine == b.endLine &&
            a.endColumn == b.endColumn

    private fun smallInteger(value: Int): BigInteger {
        require(value in 0..1_000_000_000)
        val bits = if (value == 0) 0L else {
            var n = value
            var count = 0L
            while (n != 0) {
                ledger.iterate(NumericLane.VERIFIER)
                n = n ushr 1
                count++
            }
            count
        }
        return arena.primitive(bits, credits = 0) {
            arena.retainInteger(bits)
            BigInteger.valueOf(value.toLong())
        }
    }

    private fun literal(node: CheckedSourceNode, record: NodeEvidence) {
        verifyClaim(record.rule == NumericRule.LITERAL && record.leftPromotion == null &&
            record.rightPromotion == null && record.power == null && record.nonsquare == null)
        val candidate = record.result
        if (candidate !is NumericCandidate.Exact) throw ScientificVerificationMismatch()
        // Claims about the value alone come first: a quota that runs out while the
        // digits are rebuilt must not hide a value that is already disproved.
        val numerator = candidate.value.numerator
        val denominator = candidate.value.denominator
        verifyClaim(numerator.signum() >= 0 && denominator.signum() > 0)
        verifyClaim(ints.bits(numerator) <= ledger.budget.componentBits &&
            ints.bits(denominator) <= ledger.budget.componentBits)
        verifyClaim(ints.compare(ints.gcd(numerator, denominator), BigInteger.ONE) == 0)
        val raw = request.expression
        // Reconstruct in base-10 chunks, not the evaluator's normalized text/BigInteger(String).
        var coefficient = BigInteger.ZERO
        var chunk = 0
        var digits = 0
        var billion: BigInteger? = null
        for (i in node.span.start until node.mantissaEnd) {
            ledger.iterate(NumericLane.VERIFIER)
            val c = raw[i]
            if (c == '.') continue
            val d = if (c.code in 48..57) c.code - 48 else c.code - 1632
            verifyClaim(d in 0..9)
            chunk = chunk * 10 + d
            digits++
            if (digits == 9) {
                val radix = billion ?: smallInteger(1_000_000_000).also { billion = it }
                coefficient = ints.add(ints.multiply(coefficient, radix), smallInteger(chunk))
                digits = 0
                chunk = 0
            }
        }
        if (digits != 0) {
            coefficient = ints.add(ints.multiply(coefficient, ints.powerOfTen(digits)),
                smallInteger(chunk))
        }
        // n/d = coefficient * 10^(written exponent - fractional digits).
        // Cross multiplication avoids evaluator reduction and does not require
        // an intermediate unreduced Rational to fit the retained component cap.
        if (coefficient.signum() == 0) {
            verifyClaim(numerator.signum() == 0)
            return
        }
        val scale = node.exponent - node.fraction
        if (scale >= 0) {
            val rhs = ints.multiply(ints.multiply(coefficient, ints.powerOfTen(scale)), denominator)
            verifyClaim(ints.compare(numerator, rhs) == 0)
        } else {
            val lhs = ints.multiply(numerator, ints.powerOfTen(-scale))
            verifyClaim(ints.compare(lhs, ints.multiply(coefficient, denominator)) == 0)
        }
    }

    private fun scheduled(w: Int): Boolean = when (request.precision) {
        ScientificPrecision.P16 -> w == 32 || w == 64 || w == 128 || w == 256
        ScientificPrecision.P34 -> w == 50 || w == 100 || w == 200 || w == 256
        ScientificPrecision.P50 -> w == 66 || w == 132 || w == 256
        ScientificPrecision.P100 -> w == 116 || w == 232 || w == 256
    }

    fun checkSource(candidate: ScientificPassCandidate): List<CheckedSourceNode> {
        check(!used)
        used = true
        require(arena.lane == NumericLane.VERIFIER && request.budget == ledger.budget)
        ledger.checkpoint()
        arena.retain(3L * NumericUnits.RECORD + 4L * NumericUnits.REFERENCE)
        val working = candidate.workingDigits
        verifyClaim(if (request.exactness == ScientificExactness.EXACT_ONLY) working == null
            else working != null && working in 1..ledger.budget.workingDigits && scheduled(working))
        val nodes = IndependentSource(request, arena).reconstruct()
        verifyClaim(candidate.evidence.size == nodes.size)
        for (index in nodes.indices) {
            ledger.iterate(NumericLane.VERIFIER)
            val node = nodes[index]
            val record = candidate.evidence[index]
            verifyClaim(record.nodeIndex == index && record.kind == node.kind &&
                record.left == node.left && record.right == node.right &&
                same(record.span, node.span) && same(record.tokenSpan, node.operator))
            if (node.kind == ScientificNodeKind.LITERAL) literal(node, record)
        }
        ledger.checkpoint()
        return nodes
    }
}
