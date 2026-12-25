package com.superpowercalculator.math.numeric

/**
 * Scientific-only limits. The accepted exact Budget remains unchanged.
 * Logical workspace units are not a measurement of JVM heap consumption.
 */
data class ScientificBudget(
    val inputUnits: Int = 4096,
    val literalDigits: Int = 1024,
    val exponentMagnitude: Int = 1000,
    val tokens: Int = 2048,
    val groupingDepth: Int = 64,
    val astDepth: Int = 4096,
    val astNodes: Int = 4096,
    val componentBits: Int = 8192,
    val temporaryBits: Int = 32768,
    val workingDigits: Int = 256,
    val evaluatorOperations: Int = 10000,
    val evaluatorIterations: Int = 100000,
    val verifierOperations: Int = 10000,
    val verifierIterations: Int = 100000,
    val verifierBits: Int = 32768,
    val workspaceUnits: Long = 16777216L,
    val deadlineMillis: Long = 5000L,
    val outputUnits: Int = 8192,
) {
    init {
        require(inputUnits in 0..4096 && literalDigits in 0..1024)
        require(exponentMagnitude in 0..1000 && tokens in 0..2048)
        require(groupingDepth in 0..64 && astDepth in 0..4096 && astNodes in 0..4096)
        require(componentBits in 0..8192 && temporaryBits in 0..32768)
        require(workingDigits in 0..256)
        require(evaluatorOperations in 0..10000 && evaluatorIterations in 0..100000)
        require(verifierOperations in 0..10000 && verifierIterations in 0..100000)
        require(verifierBits in 0..32768)
        require(workspaceUnits in 0L..16777216L && deadlineMillis in 0L..5000L)
        require(outputUnits in 0..8192)
    }
}

internal enum class NumericLane { EVALUATOR, VERIFIER }

internal enum class NumericLimit {
    INPUT, DIGITS, EXPONENT, TOKENS, GROUPING, AST_DEPTH, AST_NODES,
    COMPONENT_BITS, TEMPORARY_BITS, WORKING_DIGITS, OPERATIONS, ITERATIONS,
    WORKSPACE, DEADLINE, OUTPUT, DECIMAL_SCALE, DECIMAL_EXPONENT,
}

internal class NumericCancelled : RuntimeException()

internal class NumericLimitReached(
    val limit: NumericLimit,
    val ceiling: Long,
    val measured: Long,
    val predicted: Boolean,
) : RuntimeException()

/** A checker-only quota is not a shared hard failure (R-04). */
internal class CheckUnavailable(
    val limit: NumericLimit,
    val ceiling: Long,
    val measured: Long,
    val predicted: Boolean,
) : RuntimeException()

internal class UndefinedArithmetic : RuntimeException()
