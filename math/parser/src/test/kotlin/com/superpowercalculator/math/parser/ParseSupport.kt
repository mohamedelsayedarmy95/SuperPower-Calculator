package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.LimitBreach
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.StopReason
import org.junit.Assert.fail

internal fun parse(source: String, budget: Budget = Budget()): ParseOutcome =
    ExpressionParser().parse(source, "test", InvocationContext(budget, CancellationToken.NEVER, MonotonicClock.SYSTEM))

internal fun parsed(source: String, budget: Budget = Budget()): ParseOutcome.Parsed =
    when (val outcome = parse(source, budget)) {
        is ParseOutcome.Parsed -> outcome
        is ParseOutcome.Rejected -> throw AssertionError("rejected: ${outcome.diagnostic}")
        is ParseOutcome.Stopped -> throw AssertionError("stopped: ${outcome.reason}")
    }

internal fun rejection(source: String): Diagnostic {
    val outcome = parse(source)
    if (outcome is ParseOutcome.Rejected) return outcome.diagnostic
    throw AssertionError("expected a diagnostic, got $outcome")
}

internal fun breach(source: String, budget: Budget = Budget()): LimitBreach {
    val outcome = parse(source, budget)
    val reason = (outcome as? ParseOutcome.Stopped)?.reason
    if (reason is StopReason.LimitReached) return reason.breach
    fail("expected a limit, got $outcome")
    throw IllegalStateException()
}

/** Prefix form such as "(+ 2 (* 3 4))". Recursive, so only for the short trees used in tests. */
internal fun shape(node: Expr): String = when (node) {
    is Expr.IntegerLiteral -> node.raw
    is Expr.DecimalLiteral -> node.raw
    is Expr.BindingReference -> node.raw
    is Expr.UnaryOp -> "(${if (node.op == UnaryOperator.MINUS) "neg" else "pos"} ${shape(node.operand)})"
    is Expr.BinaryOp -> "(${SYMBOLS.getValue(node.op)} ${shape(node.left)} ${shape(node.right)})"
}

private val SYMBOLS = mapOf(
    BinaryOperator.ADD to "+",
    BinaryOperator.SUB to "-",
    BinaryOperator.MUL to "*",
    BinaryOperator.DIV to "/",
    BinaryOperator.POW to "^",
)
