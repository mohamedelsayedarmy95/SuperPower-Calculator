package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Trace
import com.superpowercalculator.math.contracts.TraceCondition
import com.superpowercalculator.math.contracts.TraceMode
import com.superpowercalculator.math.contracts.TraceRule
import com.superpowercalculator.math.contracts.TraceStep
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationMethod
import com.superpowercalculator.math.contracts.VerificationScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every step is compared with a value derived by hand, not with a second evaluation. */
class TraceIntegrityTest {
    private fun steps(expression: String, engine: ExactEngine = ExactEngine()): List<TraceStep> {
        val trace = exact(evaluate(expression, trace = TraceMode.REQUIRED, engine = engine)).metadata.trace
        return (trace as Trace.Available).steps
    }

    private fun render(step: TraceStep) =
        "${step.rule.id}(${step.operands.joinToString(",") { it.value.toString() }})=${step.result}"

    @Test
    fun stepsFollowExecutionOrderAndLinkTheirOperands() {
        val steps = steps("1+2*3")

        assertEquals(listOf("T2.multiply-cross-cancel(2,3)=6", "T3.add-lcm(1,6)=7"), steps.map(::render))
        assertEquals(listOf(0, 1), steps.map { it.stepIndex })
        assertEquals(listOf(null, 0), steps[1].operands.map { it.stepIndex })
        assertEquals(2 to 5, steps[0].sourceSpan.start to steps[0].sourceSpan.end)
        assertEquals(0 to 5, steps[1].sourceSpan.start to steps[1].sourceSpan.end)
    }

    @Test
    fun fractionStepsCarryTheirIntermediateValues() {
        assertEquals(
            listOf(
                "T5.divide-by-reciprocal(1,2)=1/2",
                "T5.divide-by-reciprocal(1,3)=1/3",
                "T3.add-lcm(1/2,1/3)=5/6",
                "T2.multiply-cross-cancel(5/6,6)=5",
            ),
            steps("(1/2+1/3)*6").map(::render),
        )
    }

    @Test
    fun decimalConversionIsAStepWithoutOperands() {
        assertEquals(
            listOf("decimal.to-rational()=1/10", "decimal.to-rational()=1/5", "T3.add-lcm(1/10,1/5)=3/10"),
            steps("0.1+0.2").map(::render),
        )
    }

    @Test
    fun powerRulesNameTheCaseThatRanAndItsConditions() {
        val negative = steps("2^-2")
        assertEquals(listOf("T7.unary-minus(2)=-2", "T6.power-negative(2,-2)=1/4"), negative.map(::render))
        assertEquals(
            listOf(TraceCondition.EXPONENT_IS_BOUNDED_INTEGER, TraceCondition.BASE_NONZERO),
            negative[1].conditions,
        )
        assertEquals(listOf("power.zero-exponent(7,0)=1"), steps("7^0").map(::render))
        assertEquals(listOf("power.zero-base(0,3)=0"), steps("0^3").map(::render))
        assertEquals(listOf("T4.power-positive(3,2)=9"), steps("3^2").map(::render))
    }

    @Test
    fun divisionAndSubtractionRecordTheirRules() {
        val steps = steps("5-4/2")

        assertEquals(listOf("T5.divide-by-reciprocal(4,2)=2", "T3.subtract-lcm(5,2)=3"), steps.map(::render))
        assertEquals(listOf(TraceCondition.DIVISOR_NONZERO), steps[0].conditions)
        assertEquals(TraceRule.DIVIDE_BY_RECIPROCAL.version, steps[0].rule.version)
    }

    @Test
    fun checkedStepsSayHowTheyWereChecked() {
        val verification = steps("+4").single().verification

        assertEquals(VerificationDisposition.VERIFIED_EXACT, verification.disposition)
        assertEquals(VerificationMethod.INDEPENDENT_REIMPLEMENTATION, verification.method)
        assertEquals(VerificationScope.NODE, verification.scope)
    }

    @Test
    fun uncheckedStepsClaimNothing() {
        val unchecked = ExactEngine({ _, _ -> VerificationOutcome.Unavailable(emptyList()) }, MonotonicClock.SYSTEM)

        val verification = steps("1+1", unchecked).single().verification

        assertEquals(VerificationDisposition.NOT_CHECKED, verification.disposition)
        assertNull(verification.method)
        assertEquals(VerificationScope.NONE, verification.scope)
    }

    @Test
    fun traceThatWasNotRequestedIsExplicitlyUnavailable() {
        val trace = exact(evaluate("1+1")).metadata.trace

        assertEquals(DiagnosticCode.TRACE_UNAVAILABLE, (trace as Trace.Unavailable).reason.code)
    }

    @Test
    fun optionalTraceOverTheStepCapIsDroppedWhole() {
        val result = exact(evaluate("1+1+1+1", Budget(maxTraceSteps = 2), trace = TraceMode.OPTIONAL))

        assertEquals("4", result.value.text)
        assertEquals(DiagnosticCode.TRACE_LIMIT, (result.metadata.trace as Trace.Unavailable).reason.code)
        assertEquals(DiagnosticCode.TRACE_LIMIT, result.diagnostics.single().code)
    }

    @Test
    fun requiredTraceOverTheStepCapIsAResourceLimit() {
        assertEquals(3, (exact(evaluate("1+1+1+1", Budget(maxTraceSteps = 3), trace = TraceMode.REQUIRED))
            .metadata.trace as Trace.Available).steps.size)

        val result = evaluate("1+1+1+1", Budget(maxTraceSteps = 2), trace = TraceMode.REQUIRED)

        assertState(com.superpowercalculator.math.contracts.ResultState.RESOURCE_LIMIT, DiagnosticCode.LIMIT_TRACE_SIZE, result)
        assertEquals(LimitKind.TRACE_STEPS, limitOf(result).kind)
    }

    @Test
    fun payloadCapFollowsTheDocumentedAccounting() {
        // One step costs 16, each literal operand 4 + 4, and the result value 4.
        exact(evaluate("1+2", Budget(maxTracePayloadUnits = 36), trace = TraceMode.REQUIRED))

        val breach = limitOf(evaluate("1+2", Budget(maxTracePayloadUnits = 35), trace = TraceMode.REQUIRED))

        assertEquals(LimitKind.TRACE_PAYLOAD, breach.kind)
        assertEquals(36L, breach.observed)
    }

    @Test
    fun reusedResultsAreChargedByReferenceNotByValue() {
        // Step one: 36. Step two: 16, a 4-unit reference, a literal 8 and a 4-unit result.
        exact(evaluate("1+2+3", Budget(maxTracePayloadUnits = 68), trace = TraceMode.REQUIRED))

        assertEquals(68L, limitOf(evaluate("1+2+3", Budget(maxTracePayloadUnits = 67), trace = TraceMode.REQUIRED)).observed)
    }

    @Test
    fun thousandTermSumTracesWithinTheDefaults() {
        val steps = steps(List(1000) { "1" }.joinToString("+"))

        assertEquals(999, steps.size)
        assertEquals("1000", steps.last().result.toString())
        assertEquals(997, steps.last().operands.first().stepIndex)
    }

    @Test
    fun theDefaultStepCapAdmits1024StepsInEveryTraceMode() {
        // Stacked signs give one step each while staying far inside the token and depth caps.
        val admitted = "-".repeat(1024) + "1"
        val oneMore = "-$admitted"

        assertEquals(1024, steps(admitted).size)
        assertEquals("-1", exact(evaluate(oneMore)).value.text)
        val optional = exact(evaluate(oneMore, trace = TraceMode.OPTIONAL))
        assertEquals("-1", optional.value.text)
        assertEquals(DiagnosticCode.TRACE_LIMIT, (optional.metadata.trace as Trace.Unavailable).reason.code)
        assertEquals(LimitKind.TRACE_STEPS, limitOf(evaluate(oneMore, trace = TraceMode.REQUIRED)).kind)
    }

    @Test
    fun exposedStepListsCannotBeChanged() {
        val steps = steps("1+1")

        @Suppress("UNCHECKED_CAST")
        val mutable = steps as MutableList<TraceStep>
        assertThrows(UnsupportedOperationException::class.java) { mutable.clear() }
        assertTrue(steps.single().operands.isNotEmpty())
    }
}
