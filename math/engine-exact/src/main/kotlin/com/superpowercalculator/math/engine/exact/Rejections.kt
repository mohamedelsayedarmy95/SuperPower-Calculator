package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ResultState

/** An operation has no exact value. The caller knows which source range asked for it. */
internal class OperationRejected(
    val state: ResultState,
    val code: DiagnosticCode,
) : RuntimeException(null, null, false, false)

/** The expression has no exact value here; [diagnostic] says why and where. */
internal class EvaluationRejected(
    val state: ResultState,
    val diagnostic: Diagnostic,
) : RuntimeException(null, null, false, false)
