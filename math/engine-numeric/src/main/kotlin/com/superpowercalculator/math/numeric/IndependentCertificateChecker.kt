package com.superpowercalculator.math.numeric

/**
 * Independent proof checker for the entire admitted expression. A mismatch
 * is never an unavailable check. This component does not issue public results.
 */
internal class IndependentCertificateChecker(
    private val request: ScientificRequest, private val arena: NumericArena,
) {
    private val ledger get() = arena.ledger
    private var used = false

    private sealed class Checked {
        class Exact(val value: IndependentArithmetic.Ratio) : Checked()
        class Enclosed(val value: IndependentArithmetic.Range) : Checked()
    }

    private fun exact(value: Checked): IndependentArithmetic.Ratio =
        (value as? Checked.Exact)?.value ?: throw ScientificVerificationMismatch()

    private fun enclosed(value: Checked): IndependentArithmetic.Range =
        (value as? Checked.Enclosed)?.value ?: throw ScientificVerificationMismatch()

    private fun exactZero(value: Checked): Boolean = value is Checked.Exact && value.value.n.signum() == 0

    private fun read(math: IndependentArithmetic, candidate: NumericCandidate): Checked {
        arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
        return when (candidate) {
            is NumericCandidate.Exact -> Checked.Exact(math.exact(candidate.value))
            is NumericCandidate.Enclosed -> {
                verifyClaim(request.exactness == ScientificExactness.ALLOW_APPROXIMATE)
                Checked.Enclosed(math.range(candidate.interval))
            }
        }
    }

    private fun same(math: IndependentArithmetic, a: Checked, b: Checked) {
        when (a) {
            is Checked.Exact -> math.equal(a.value, exact(b))
            is Checked.Enclosed -> math.equal(a.value, enclosed(b))
        }
    }

    private fun rule(record: NodeEvidence, expected: NumericRule) {
        verifyClaim(record.rule == expected)
        if (expected != NumericRule.ENCLOSED_BINARY)
            verifyClaim(record.leftPromotion == null && record.rightPromotion == null)
        if (expected != NumericRule.ENCLOSED_POWER) verifyClaim(record.power == null)
        if (expected != NumericRule.IRRATIONAL_ROOT) verifyClaim(record.nonsquare == null)
    }

    private fun promote(math: IndependentArithmetic, child: Checked,
        promotion: ScientificIntervals.Interval?): IndependentArithmetic.Range =
        when (child) {
            is Checked.Exact -> {
                val evidence = promotion ?: throw ScientificVerificationMismatch()
                val range = math.range(evidence)
                math.contains(range, child.value)
                range
            }
            is Checked.Enclosed -> {
                verifyClaim(promotion == null)
                child.value
            }
        }

    private fun binary(math: IndependentArithmetic, r: NodeEvidence, a: Checked, b: Checked, out: Checked) {
        if (a is Checked.Exact && b is Checked.Exact) {
            rule(r, NumericRule.EXACT_BINARY)
            math.equal(exact(out), math.binary(r.kind, a.value, b.value))
        } else if (r.kind == ScientificNodeKind.MULTIPLY && (exactZero(a) || exactZero(b))) {
            rule(r, NumericRule.EXACT_ZERO_PRODUCT)
            math.equal(exact(out), math.zero())
        } else {
            rule(r, NumericRule.ENCLOSED_BINARY)
            if (r.kind == ScientificNodeKind.DIVIDE && b is Checked.Exact)
                verifyClaim(b.value.n.signum() != 0)
            math.encloseBinary(r.kind, promote(math, a, r.leftPromotion),
                promote(math, b, r.rightPromotion), enclosed(out))
        }
    }

    private fun root(math: IndependentArithmetic, r: NodeEvidence, child: Checked, out: Checked) {
        when (child) {
            is Checked.Exact -> {
                verifyClaim(child.value.n.signum() >= 0)
                when (out) {
                    is Checked.Exact -> {
                        rule(r, NumericRule.EXACT_ROOT)
                        verifyClaim(out.value.n.signum() >= 0)
                        math.equal(math.multiply(out.value, out.value), child.value)
                    }
                    is Checked.Enclosed -> {
                        rule(r, NumericRule.IRRATIONAL_ROOT)
                        val witness = r.nonsquare ?: throw ScientificVerificationMismatch()
                        val component = when (witness.component) {
                            RootComponent.NUMERATOR -> child.value.n
                            RootComponent.DENOMINATOR -> child.value.d
                        }
                        math.provesNonsquare(component, witness.floor)
                        math.encloseRoot(child.value, child.value, out.value)
                    }
                }
            }
            is Checked.Enclosed -> {
                rule(r, NumericRule.ENCLOSED_ROOT)
                math.encloseRoot(child.value.lo, child.value.hi, enclosed(out))
            }
        }
    }

    private fun power(math: IndependentArithmetic, r: NodeEvidence, base: Checked,
        exponent: Checked, out: Checked) {
        val n = math.integerExponent(exact(exponent))
        if (base is Checked.Exact) {
            rule(r, NumericRule.EXACT_POWER)
            math.equal(math.exactPower(base.value, n), exact(out))
            return
        }
        val input = enclosed(base)
        if (n <= 0) math.nonzero(input)
        if (n == 0) {
            rule(r, NumericRule.NONZERO_ENCLOSED_POWER_ZERO)
            math.equal(math.one(), exact(out))
            return
        }
        rule(r, NumericRule.ENCLOSED_POWER)
        val evidence = r.power ?: throw ScientificVerificationMismatch()
        verifyClaim(evidence.exponent == n && evidence.steps.size <= 19)
        val magnitude = if (n < 0) -n else n
        var index = 0
        var current = input

        fun consume(kind: PowerStepKind, bit: Int) {
            ledger.iterate(NumericLane.VERIFIER)
            verifyClaim(index < evidence.steps.size)
            val step = evidence.steps[index]
            verifyClaim(step.index == index && step.bitIndex == bit && step.kind == kind)
            val result = math.range(step.result)
            when (kind) {
                PowerStepKind.SQUARE -> math.encloseSquare(current, result)
                PowerStepKind.MULTIPLY_BASE ->
                    math.encloseBinary(ScientificNodeKind.MULTIPLY, current, input, result)
                PowerStepKind.RECIPROCAL -> {
                    val one = math.one()
                    arena.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
                    math.encloseBinary(ScientificNodeKind.DIVIDE,
                        IndependentArithmetic.Range(one, one), current, result)
                }
            }
            current = result
            index++
        }

        // Independently derive expected sequence from the ten possible bits,
        // skipping the leading set bit. No evaluator recurrence is replayed.
        var started = false
        for (bit in 9 downTo 0) {
            ledger.iterate(NumericLane.VERIFIER)
            val set = magnitude and (1 shl bit) != 0
            if (!started) {
                started = set
                continue
            }
            consume(PowerStepKind.SQUARE, bit)
            if (set) consume(PowerStepKind.MULTIPLY_BASE, bit)
        }
        if (n < 0) consume(PowerStepKind.RECIPROCAL, -1)
        verifyClaim(index == evidence.steps.size)
        math.equal(current, enclosed(out))
    }

    /**
     * The caller retains the candidate and its parse/pass arenas during this
     * check. The verifier owns all reconstruction and proof intermediates.
     */
    fun check(candidate: ScientificPassCandidate, rounded: ScientificIntervals.Rounded?) {
        check(!used)
        used = true
        require(arena.lane == NumericLane.VERIFIER && request.budget == ledger.budget)
        ledger.checkpoint()
        arena.retain(5L * NumericUnits.RECORD + 8L * NumericUnits.REFERENCE)
        val nodes = IndependentSourceProof(request, arena).checkSource(candidate)
        val math = IndependentArithmetic(arena, candidate.workingDigits)
        arena.retain(NumericUnits.RECORD + nodes.size.toLong() * NumericUnits.REFERENCE)
        val checked = ArrayList<Checked>(nodes.size)
        for (index in nodes.indices) {
            ledger.iterate(NumericLane.VERIFIER)
            val node = nodes[index]
            val record = candidate.evidence[index]
            val out = read(math, record.result)
            when (node.kind) {
                ScientificNodeKind.LITERAL -> rule(record, NumericRule.LITERAL)
                ScientificNodeKind.GROUP, ScientificNodeKind.POSITIVE -> {
                    rule(record, if (node.kind == ScientificNodeKind.GROUP) NumericRule.GROUP else NumericRule.UNARY_PLUS)
                    same(math, checked[node.left], out)
                }
                ScientificNodeKind.NEGATIVE -> {
                    when (val child = checked[node.left]) {
                        is Checked.Exact -> {
                            rule(record, NumericRule.EXACT_NEGATE)
                            math.equal(math.negate(child.value), exact(out))
                        }
                        is Checked.Enclosed -> {
                            rule(record, NumericRule.ENCLOSED_NEGATE)
                            val result = enclosed(out)
                            math.contains(result, math.negate(child.value.lo))
                            math.contains(result, math.negate(child.value.hi))
                        }
                    }
                }
                ScientificNodeKind.ADD, ScientificNodeKind.SUBTRACT,
                ScientificNodeKind.MULTIPLY, ScientificNodeKind.DIVIDE ->
                    binary(math, record, checked[node.left], checked[node.right], out)
                ScientificNodeKind.ROOT -> root(math, record, checked[node.left], out)
                ScientificNodeKind.POWER -> power(math, record, checked[node.left], checked[node.right], out)
                else -> throw ScientificVerificationMismatch()
            }
            checked.add(out)
        }
        when (val result = checked.last()) {
            is Checked.Exact -> verifyClaim(rounded == null)
            is Checked.Enclosed -> {
                val claim = rounded ?: throw ScientificVerificationMismatch()
                val original = (candidate.result as NumericCandidate.Enclosed).interval
                IndependentRounding(arena, math, request.precision.significantDigits,
                    candidate.workingDigits ?: throw ScientificVerificationMismatch())
                    .check(original, result.value, claim)
            }
        }
        ledger.checkpoint()
    }
}
