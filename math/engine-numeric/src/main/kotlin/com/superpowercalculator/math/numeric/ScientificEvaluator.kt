package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.Rational
import java.math.BigInteger

/**
 * Single-pass evaluator. The caller owns the parse and pass arenas and must
 * not close either while evidence is live. No counters are reset here.
 * A successful pass is only a candidate; admission and checking are separate.
 */
internal class ScientificEvaluator(
    private val request: ScientificRequest,
    private val arena: NumericArena,
    private val workingDigits: Int?,
) {
    private val ledger get() = arena.ledger
    private val lane get() = arena.lane
    private var intervalEngine: ScientificIntervals? = null
    private var used = false

    init {
        require(lane == NumericLane.EVALUATOR && request.budget == ledger.budget)
        if (request.exactness == ScientificExactness.EXACT_ONLY) {
            require(workingDigits == null)
        } else {
            require(workingDigits != null && workingDigits in 1..256)
            ledger.checkLimit(NumericLimit.WORKING_DIGITS, ledger.budget.workingDigits, workingDigits)
        }
        // Evaluator plus its exact/integer/literal helpers and their owned helpers.
        arena.retain(8L * NumericUnits.RECORD + 12L * NumericUnits.REFERENCE)
    }

    private val exact = ScientificExact(arena)
    private val ints = BoundedIntegers(arena)
    private val literals = ScientificLiteral(arena)

    private fun intervals(): ScientificIntervals {
        val existing = intervalEngine
        if (existing != null) return existing
        check(workingDigits != null)
        arena.retain(4L * NumericUnits.RECORD + 6L * NumericUnits.REFERENCE)
        return ScientificIntervals(arena, workingDigits).also { intervalEngine = it }
    }

    private fun exactValue(value: Rational): NumericCandidate.Exact {
        arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
        return NumericCandidate.Exact(value)
    }

    private fun enclosure(value: ScientificIntervals.Interval): NumericCandidate.Enclosed {
        arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
        return NumericCandidate.Enclosed(value)
    }

    private fun failure(issue: EvaluationIssue, span: ScientificSpan): Nothing {
        ledger.checkpoint()
        arena.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
        throw ScientificEvaluationFailure(issue, span)
    }

    private class Computed(
        val result: NumericCandidate,
        val rule: NumericRule,
        val leftPromotion: ScientificIntervals.Interval? = null,
        val rightPromotion: ScientificIntervals.Interval? = null,
        val power: EnclosedPowerEvidence? = null,
        val nonsquare: NonsquareWitness? = null,
    )

    private fun computed(
        result: NumericCandidate, rule: NumericRule,
        leftPromotion: ScientificIntervals.Interval? = null,
        rightPromotion: ScientificIntervals.Interval? = null,
        power: EnclosedPowerEvidence? = null,
        nonsquare: NonsquareWitness? = null,
    ): Computed {
        arena.retain(NumericUnits.RECORD + 6L * NumericUnits.REFERENCE)
        return Computed(result, rule, leftPromotion, rightPromotion, power, nonsquare)
    }

    private fun isExactZero(value: NumericCandidate): Boolean =
        value is NumericCandidate.Exact && value.value.numerator.signum() == 0

    private fun requireNonzero(value: ScientificIntervals.Interval) {
        if (value.lower.sign == 0 && value.upper.sign == 0) throw UndefinedArithmetic()
        if (value.lower.sign <= 0 && value.upper.sign >= 0) throw ScientificIntervals.Unresolved()
    }

    private fun binary(node: ScientificNode, a: NumericCandidate, b: NumericCandidate): Computed {
        if (a is NumericCandidate.Exact && b is NumericCandidate.Exact) {
            val result = when (node.kind) {
                ScientificNodeKind.ADD -> exact.add(a.value, b.value)
                ScientificNodeKind.SUBTRACT -> exact.subtract(a.value, b.value)
                ScientificNodeKind.MULTIPLY -> exact.multiply(a.value, b.value)
                ScientificNodeKind.DIVIDE -> exact.divide(a.value, b.value)
                else -> error("non-binary node")
            }
            return computed(exactValue(result), NumericRule.EXACT_BINARY)
        }
        // Both child records already exist: no identity masks an unevaluated operand.
        if (node.kind == ScientificNodeKind.MULTIPLY && (isExactZero(a) || isExactZero(b))) {
            return computed(exactValue(exact.canonical(BigInteger.ZERO, BigInteger.ONE)),
                NumericRule.EXACT_ZERO_PRODUCT)
        }
        if (node.kind == ScientificNodeKind.DIVIDE) {
            when (b) {
                is NumericCandidate.Exact -> if (isExactZero(b)) throw UndefinedArithmetic()
                is NumericCandidate.Enclosed -> requireNonzero(b.interval)
            }
        }
        val math = intervals()
        val left = when (a) {
            is NumericCandidate.Exact -> math.fromExact(a.value)
            is NumericCandidate.Enclosed -> a.interval
        }
        val right = when (b) {
            is NumericCandidate.Exact -> math.fromExact(b.value)
            is NumericCandidate.Enclosed -> b.interval
        }
        val result = when (node.kind) {
            ScientificNodeKind.ADD -> math.add(left, right)
            ScientificNodeKind.SUBTRACT -> math.subtract(left, right)
            ScientificNodeKind.MULTIPLY -> math.multiply(left, right)
            ScientificNodeKind.DIVIDE -> math.divide(left, right)
            else -> error("non-binary node")
        }
        return computed(enclosure(result), NumericRule.ENCLOSED_BINARY,
            if (a is NumericCandidate.Exact) left else null,
            if (b is NumericCandidate.Exact) right else null)
    }

    private fun root(node: ScientificNode, child: NumericCandidate): Computed = when (child) {
        is NumericCandidate.Exact -> {
            // exactRoot tests the negative domain before exactness-mode handling (R-03).
            when (val root = exact.exactRoot(child.value)) {
                is ExactRoot.Square -> computed(exactValue(root.value), NumericRule.EXACT_ROOT)
                is ExactRoot.Nonsquare -> {
                    if (request.exactness == ScientificExactness.EXACT_ONLY)
                        failure(EvaluationIssue.UNSUPPORTED_OPERATION, node.token.span)
                    computed(enclosure(intervals().rootOfExact(child.value)), NumericRule.IRRATIONAL_ROOT,
                        nonsquare = root.witness)
                }
            }
        }
        is NumericCandidate.Enclosed ->
            computed(enclosure(intervals().root(child.interval)), NumericRule.ENCLOSED_ROOT)
    }

    private fun integerExponent(node: ScientificNode, value: NumericCandidate): Int {
        if (value !is NumericCandidate.Exact ||
            ints.compare(value.value.denominator, BigInteger.ONE) != 0)
            failure(EvaluationIssue.UNSUPPORTED_OPERATION, node.token.span)
        val n = value.value.numerator
        val magnitude = ints.magnitude(n)
        val cap = ledger.budget.exponentMagnitude
        val bits = magnitude.bitLength()
        // A positive magnitude with >10 bits necessarily exceeds 1000.
        // Narrow only after a bit-length proof; never wrap an unbounded exponent.
        if (bits <= 10) {
            val small = magnitude.toInt()
            if (small <= cap) return if (n.signum() < 0) -small else small
        }
        // Long.MAX_VALUE is a saturated lower bound for a magnitude beyond Long.
        val saturated = bits > 63
        val observed = if (saturated) Long.MAX_VALUE else magnitude.toLong()
        ledger.hard(NumericLimit.EXPONENT, cap.toLong(), observed, saturated)
    }

    private fun power(node: ScientificNode, base: NumericCandidate, exponent: NumericCandidate): Computed {
        val n = integerExponent(node, exponent)
        if (base is NumericCandidate.Exact) {
            return computed(exactValue(exact.power(base.value, n)), NumericRule.EXACT_POWER)
        }
        check(base is NumericCandidate.Enclosed)
        val input = base.interval
        if (n <= 0) requireNonzero(input)
        if (n == 0) {
            return computed(exactValue(exact.canonical(BigInteger.ONE, BigInteger.ONE)),
                NumericRule.NONZERO_ENCLOSED_POWER_ZERO)
        }
        val math = intervals()
        val magnitude = if (n < 0) -n else n
        // n <= 1000 has at most 10 binary digits. Leading 1 initializes
        // from the base; at most 9 squares + 9 multiplies + 1 reciprocal.
        val maxSteps = 19
        arena.retain(NumericUnits.RECORD + maxSteps * NumericUnits.REFERENCE)
        val steps = ArrayList<PowerStep>(maxSteps)
        var current = input

        fun record(kind: PowerStepKind, bit: Int, result: ScientificIntervals.Interval) {
            ledger.checkpoint()
            check(steps.size < maxSteps)
            arena.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
            steps.add(PowerStep(steps.size, bit, kind, result))
            current = result
        }

        var leading = 0
        var scan = magnitude
        while (scan > 1) {
            ledger.iterate(lane)
            scan = scan ushr 1
            leading++
        }
        for (bit in leading - 1 downTo 0) {
            ledger.iterate(lane)
            record(PowerStepKind.SQUARE, bit, math.square(current))
            if ((magnitude ushr bit) and 1 != 0)
                record(PowerStepKind.MULTIPLY_BASE, bit, math.multiply(current, input))
        }
        if (n < 0) {
            val one = math.decimals.decimal(BigInteger.ONE, 0)
            record(PowerStepKind.RECIPROCAL, -1, math.divide(math.interval(one, one), current))
        }
        arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
        val evidence = EnclosedPowerEvidence(n, steps)
        return computed(enclosure(current), NumericRule.ENCLOSED_POWER, power = evidence)
    }

    private fun operation(node: ScientificNode, records: List<NodeEvidence>): Computed {
        fun child(index: Int): NumericCandidate {
            check(index in records.indices)
            return records[index].result
        }
        return when (node.kind) {
            ScientificNodeKind.LITERAL ->
                computed(exactValue(literals.decode(request.expression, node.token)), NumericRule.LITERAL)
            ScientificNodeKind.GROUP -> computed(child(node.left), NumericRule.GROUP)
            ScientificNodeKind.POSITIVE -> computed(child(node.left), NumericRule.UNARY_PLUS)
            ScientificNodeKind.NEGATIVE -> when (val a = child(node.left)) {
                is NumericCandidate.Exact -> computed(exactValue(exact.negate(a.value)), NumericRule.EXACT_NEGATE)
                is NumericCandidate.Enclosed ->
                    computed(enclosure(intervals().negate(a.interval)), NumericRule.ENCLOSED_NEGATE)
            }
            ScientificNodeKind.ROOT -> root(node, child(node.left))
            ScientificNodeKind.ADD, ScientificNodeKind.SUBTRACT,
            ScientificNodeKind.MULTIPLY, ScientificNodeKind.DIVIDE ->
                binary(node, child(node.left), child(node.right))
            ScientificNodeKind.POWER -> power(node, child(node.left), child(node.right))
            ScientificNodeKind.UNKNOWN, ScientificNodeKind.UNKNOWN_CALL,
            ScientificNodeKind.IMPLICIT_MULTIPLY, ScientificNodeKind.PERCENT,
            ScientificNodeKind.FACTORIAL, ScientificNodeKind.EQUAL ->
                error("classification-only node escaped parser")
        }
    }

    fun evaluate(tree: ScientificTree): ScientificPassCandidate {
        check(!used) { "scientific evaluator is single-use" }
        used = true
        ledger.checkpoint()
        require(tree.nodes.isNotEmpty())
        ledger.checkLimit(NumericLimit.AST_NODES, ledger.budget.astNodes, tree.nodes.size)
        arena.retain(NumericUnits.RECORD + tree.nodes.size.toLong() * NumericUnits.REFERENCE)
        val records = ArrayList<NodeEvidence>(tree.nodes.size)
        for (index in tree.nodes.indices) {
            ledger.iterate(lane)
            val node = tree.nodes[index]
            val value = try {
                operation(node, records)
            } catch (_: UndefinedArithmetic) {
                failure(EvaluationIssue.UNDEFINED, node.token.span)
            } catch (_: ScientificIntervals.Unresolved) {
                failure(EvaluationIssue.UNRESOLVED_DOMAIN, node.token.span)
            }
            arena.retain(NumericUnits.RECORD + 9L * NumericUnits.REFERENCE)
            records.add(NodeEvidence(index, node.kind, node.span, node.token.span, node.left, node.right,
                value.rule, value.result, value.leftPromotion, value.rightPromotion, value.power, value.nonsquare))
        }
        ledger.checkpoint()
        arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
        return ScientificPassCandidate(workingDigits, records)
    }
}
