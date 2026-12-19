package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.LimitBreach
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.TraceMode
import com.superpowercalculator.math.contracts.VerificationRequirement
import org.junit.Assert.assertEquals

internal fun evaluate(
    expression: String,
    budget: Budget = Budget(),
    verification: VerificationRequirement = VerificationRequirement.OPTIONAL,
    trace: TraceMode = TraceMode.NONE,
    representation: ExactRepresentation = ExactRepresentation.FRACTION,
    engine: ExactEngine = ExactEngine(),
): MathResult = engine.evaluate(
    ComputationRequest(
        expression = expression,
        budget = budget,
        verification = verification,
        trace = trace,
        representation = representation,
    ),
)

internal fun describe(result: MathResult): String = buildString {
    append(result.state)
    result.diagnostics.forEach { append(' ').append(it) }
}

internal fun exact(result: MathResult): MathResult.Exact =
    result as? MathResult.Exact ?: throw AssertionError("expected EXACT, got ${describe(result)}")

internal fun assertExact(expression: String, expected: String) {
    val result = exact(evaluate(expression))
    assertEquals(expression, expected, result.value.text)
}

internal fun assertState(expected: ResultState, code: DiagnosticCode, result: MathResult) {
    assertEquals(describe(result), expected, result.state)
    assertEquals(describe(result), code, result.diagnostics.first().code)
}

internal fun limitOf(result: MathResult): LimitBreach =
    (result as? MathResult.ResourceLimit)?.breach
        ?: throw AssertionError("expected RESOURCE_LIMIT, got ${describe(result)}")

/** An expression for numerator / 2^exponent built from powers within the exponent cap. */
internal fun powerOfTwoQuotient(numerator: String, exponent: Int): String {
    val factors = List(exponent / 1000) { "2^1000" } + "2^${exponent % 1000}"
    return "$numerator/(${factors.joinToString("*")})"
}
