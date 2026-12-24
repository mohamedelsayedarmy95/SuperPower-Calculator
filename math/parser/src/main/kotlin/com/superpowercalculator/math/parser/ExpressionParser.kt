package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.InvocationStopped
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.StopReason
import com.superpowercalculator.math.contracts.WorkspaceUnits

sealed class ParseOutcome {
    class Parsed(val root: Expr, val nodeCount: Int) : ParseOutcome()

    class Rejected(val diagnostic: Diagnostic) : ParseOutcome()

    class Stopped(val reason: StopReason) : ParseOutcome()
}

/**
 * The single text entry point of grammar P03-EBNF-1:
 *
 * ```
 * expr       ::= add_expr
 * add_expr   ::= mul_expr (('+' | '-') mul_expr)*
 * mul_expr   ::= unary_expr (('*' | '/') unary_expr)*
 * unary_expr ::= ('+' | '-') unary_expr | power_expr
 * power_expr ::= atom ('^' unary_expr)?
 * atom       ::= INTEGER | DECIMAL | '(' expr ')'
 * ```
 *
 * The bound profiles add the 28 value names to `atom`. The localized profiles add the digits
 * U+0660 to U+0669 to INTEGER and DECIMAL. Neither changes any other rule.
 *
 * Stateless and safe to share; all per-request state lives in the [InvocationContext].
 */
class ExpressionParser {
    /** @throws IllegalArgumentException if [sourceId] is empty or too long to repeat in spans. */
    fun parse(source: String, sourceId: String, context: InvocationContext): ParseOutcome =
        parse(source, sourceId, context, ExactRequestProfile.LITERAL)

    fun parse(
        source: String,
        sourceId: String,
        context: InvocationContext,
        profile: ExactRequestProfile,
    ): ParseOutcome {
        require(sourceId.length in 1..ComputationRequest.MAX_SOURCE_ID_LENGTH) {
            "sourceId length must be 1..${ComputationRequest.MAX_SOURCE_ID_LENGTH}"
        }
        return try {
            checkLength(source, context)
            val tokens = Lexer(source, sourceId, context, profile).tokenize()
            TreeBuilder(tokens, context).build()
        } catch (rejected: SyntaxRejected) {
            ParseOutcome.Rejected(rejected.diagnostic)
        } catch (stopped: InvocationStopped) {
            ParseOutcome.Stopped(stopped.reason)
        }
    }

    private fun checkLength(source: String, context: InvocationContext) {
        context.checkpoint(Stage.INPUT)
        val limit = context.budget.maxInputUnits
        if (source.length > limit) {
            context.stop(
                LimitKind.INPUT_LENGTH,
                limit.toLong(),
                source.length.toLong(),
                Measurement.OBSERVED,
                Stage.INPUT,
            )
        }
        context.retain(Stage.INPUT, WorkspaceUnits.text(source.length))
    }
}
