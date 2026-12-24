package com.superpowercalculator.app.calculator

import androidx.annotation.StringRes
import com.superpowercalculator.app.R
import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.Stage

/**
 * Resolves typed domain keys into Android string resources.
 * Never reads engine `fallbackText` or exception strings.
 */
object CalculatorUiText {
    @StringRes
    fun messageRes(key: MessageKey): Int = when (key) {
        MessageKey.LEX_EMPTY_INPUT -> R.string.diag_lex_empty_input
        MessageKey.LEX_UNSUPPORTED_CHARACTER -> R.string.diag_lex_unsupported_char
        MessageKey.LEX_INVALID_DECIMAL -> R.string.diag_lex_invalid_decimal
        MessageKey.PARSE_REVISE_HIGHLIGHTED -> R.string.diag_parse_revise
        MessageKey.PARSE_UNCLOSED_PAREN -> R.string.diag_parse_unclosed_paren
        MessageKey.PARSE_INCOMPLETE_EXPR -> R.string.diag_parse_incomplete
        MessageKey.SEM_AMBIGUOUS_INPUT -> R.string.diag_sem_ambiguous
        MessageKey.SEM_UNKNOWN_FUNCTION -> R.string.diag_sem_unknown_function
        MessageKey.SEM_UNSUPPORTED_OPERATOR -> R.string.diag_sem_unsupported_operator
        MessageKey.SEM_NON_INTEGER_EXPONENT -> R.string.diag_sem_non_integer_exponent
        MessageKey.SEM_NON_TERMINATING_DECIMAL -> R.string.diag_sem_non_terminating_decimal
        MessageKey.ARITH_DIVISION_BY_ZERO -> R.string.diag_arith_div_zero
        MessageKey.ARITH_ZERO_TO_ZERO -> R.string.diag_arith_zero_to_zero
        MessageKey.ARITH_ZERO_TO_NEG -> R.string.diag_arith_zero_to_neg
        MessageKey.LIMIT_INPUT_LENGTH -> R.string.diag_limit_input_length
        MessageKey.LIMIT_DIGITS -> R.string.diag_limit_digits
        MessageKey.LIMIT_TOKENS -> R.string.diag_limit_tokens
        MessageKey.LIMIT_NESTING -> R.string.diag_limit_nesting
        MessageKey.LIMIT_AST_DEPTH -> R.string.diag_limit_ast_depth
        MessageKey.LIMIT_AST_NODES -> R.string.diag_limit_ast_nodes
        MessageKey.LIMIT_EXPONENT -> R.string.diag_limit_exponent
        MessageKey.LIMIT_BIT_LENGTH -> R.string.diag_limit_bit_length
        MessageKey.LIMIT_OPERATIONS -> R.string.diag_limit_operations
        MessageKey.LIMIT_ITERATIONS -> R.string.diag_limit_iterations
        MessageKey.LIMIT_RESULT_SIZE_GENERIC -> R.string.diag_limit_result_size_generic
        MessageKey.LIMIT_RESULT_SIZE_DECIMAL -> R.string.diag_limit_result_size_decimal
        MessageKey.LIMIT_TRACE_STEPS -> R.string.diag_limit_trace_steps
        MessageKey.LIMIT_TRACE_PAYLOAD -> R.string.diag_limit_trace_payload
        MessageKey.LIMIT_DEADLINE -> R.string.diag_limit_deadline
        MessageKey.LIMIT_MEMORY -> R.string.diag_limit_memory
        MessageKey.LIMIT_CONCURRENCY -> R.string.diag_limit_concurrency
        MessageKey.VERIFY_REQUIRED_INCOMPLETE -> R.string.diag_verify_required_incomplete
        MessageKey.VERIFY_MISMATCH -> R.string.diag_verify_mismatch
        MessageKey.VERIFY_NOT_RUN -> R.string.diag_verify_not_run
        MessageKey.TRACE_ORIGIN_INVALID -> R.string.diag_trace_origin_invalid
        MessageKey.INTERNAL_ERROR -> R.string.diag_internal_error
        MessageKey.UNAVAILABLE_RESULT_TYPE -> R.string.diag_unavailable_result_type
        MessageKey.SEM_UNKNOWN_NAME -> R.string.diag_sem_unknown_name
        MessageKey.SEM_MISSING_BINDING -> R.string.diag_sem_missing_binding
        MessageKey.SEM_BINDING_REFERENCE_REQUIRED -> R.string.diag_sem_binding_reference_required
        MessageKey.TRACE_BINDING_UNAVAILABLE -> R.string.diag_trace_binding_unavailable
        MessageKey.TRACE_BINDING_UNSUPPORTED -> R.string.diag_trace_binding_unsupported
    }

    @StringRes
    fun limitKindRes(kind: LimitKind): Int = when (kind) {
        LimitKind.INPUT_LENGTH -> R.string.limit_kind_input_length
        LimitKind.DIGITS -> R.string.limit_kind_digits
        LimitKind.EXPONENT -> R.string.limit_kind_exponent
        LimitKind.TOKENS -> R.string.limit_kind_tokens
        LimitKind.NESTING -> R.string.limit_kind_nesting
        LimitKind.AST_DEPTH -> R.string.limit_kind_ast_depth
        LimitKind.AST_NODES -> R.string.limit_kind_ast_nodes
        LimitKind.BIT_LENGTH -> R.string.limit_kind_bit_length
        LimitKind.OPERATIONS -> R.string.limit_kind_operations
        LimitKind.ITERATIONS -> R.string.limit_kind_iterations
        LimitKind.RESULT_SIZE -> R.string.limit_kind_result_size
        LimitKind.TRACE_STEPS -> R.string.limit_kind_trace_steps
        LimitKind.TRACE_PAYLOAD -> R.string.limit_kind_trace_payload
        LimitKind.DEADLINE -> R.string.limit_kind_deadline
        LimitKind.MEMORY -> R.string.limit_kind_memory
        LimitKind.CONCURRENCY -> R.string.limit_kind_concurrency
    }

    @StringRes
    fun stageRes(stage: Stage): Int = when (stage) {
        Stage.INPUT -> R.string.stage_input
        Stage.LEXING -> R.string.stage_lexing
        Stage.PARSING -> R.string.stage_parsing
        Stage.EVALUATION -> R.string.stage_evaluation
        Stage.VERIFICATION -> R.string.stage_verification
        Stage.FORMATTING -> R.string.stage_formatting
        Stage.TRACE -> R.string.stage_trace
        Stage.COMPLETION -> R.string.stage_completion
    }

    @StringRes
    fun measurementRes(measurement: Measurement): Int = when (measurement) {
        Measurement.OBSERVED -> R.string.limit_measurement_observed
        Measurement.PREDICTED -> R.string.limit_measurement_predicted
    }

    /** Sentence for a memory or variable action. Its only argument is the slot name. */
    @StringRes
    fun memoryStatusRes(status: MemoryStatus): Int = when (status) {
        MemoryStatus.MEMORY_STORED -> R.string.calc_memory_stored
        MemoryStatus.MEMORY_UPDATED -> R.string.calc_memory_updated
        MemoryStatus.MEMORY_CLEARED -> R.string.calc_memory_cleared
        MemoryStatus.VARIABLE_STORED -> R.string.calc_variable_stored
        MemoryStatus.VARIABLE_CLEARED -> R.string.calc_variable_cleared
        MemoryStatus.FAILED -> R.string.calc_memory_failed
        MemoryStatus.CANCELLED -> R.string.calc_memory_action_cancelled
        MemoryStatus.BUSY -> R.string.calc_memory_action_busy
    }

    /**
     * Why a memory action failed. The visible result stays on screen and the user's expression is
     * not at fault, so messages that say otherwise are replaced.
     */
    @StringRes
    fun memoryFailureRes(key: MessageKey): Int = when (key) {
        MessageKey.VERIFY_REQUIRED_INCOMPLETE -> R.string.calc_memory_check_incomplete
        MessageKey.VERIFY_MISMATCH -> R.string.calc_memory_check_mismatch
        MessageKey.LIMIT_DEADLINE -> R.string.calc_memory_timed_out
        else -> messageRes(key)
    }

    @StringRes
    fun keypadContentDescriptionRes(key: KeypadKey): Int? = when (key) {
        KeypadKey.LEFT_PAREN -> R.string.key_left_paren
        KeypadKey.RIGHT_PAREN -> R.string.key_right_paren
        KeypadKey.POWER -> R.string.key_power
        KeypadKey.BACKSPACE -> R.string.key_backspace
        KeypadKey.DIVIDE -> R.string.key_divide
        KeypadKey.MULTIPLY -> R.string.key_multiply
        KeypadKey.MINUS -> R.string.key_minus
        KeypadKey.PLUS -> R.string.key_plus
        KeypadKey.DECIMAL -> R.string.key_decimal
        KeypadKey.ANS -> R.string.calc_insert_ans
        KeypadKey.MEM -> R.string.calc_memory_recall
        else -> null
    }

    /** What the editor must say about saving the current draft, or null when nothing differs. */
    @StringRes
    internal fun draftSavingRes(profile: ExactRequestProfile, storage: HistoryPersistenceUi): Int? = when {
        profile.acceptsBindings -> namedValueSavingRes(storage)
        profile == ExactRequestProfile.LITERAL_LOCALIZED && !storage.savesExactValues ->
            if (storage.admitsCalculations && storage.schema == HistorySchema.LITERAL) {
                R.string.calc_localized_not_saved
            } else {
                R.string.calc_localized_session_only
            }
        else -> null
    }

    @StringRes
    internal fun namedValueSavingRes(storage: HistoryPersistenceUi): Int =
        if (storage.savesExactValues) R.string.calc_bound_saved else R.string.calc_bound_session_only

    @StringRes
    fun valueOriginRes(value: CapturedValue): Int = when {
        value.binding.origin.kind == BindingOriginKind.HISTORICAL_UNTRUSTED -> R.string.calc_origin_saved_history
        value.originChecked -> R.string.calc_ans_origin_checked
        else -> R.string.calc_ans_origin_unchecked
    }

    /**
     * Presentation-only bidi isolation for inline ASCII math tokens inside localized prose.
     * Never applied to raw editor text or canonical clipboard payloads.
     */
    fun isolateLtrForDisplay(value: String): String = "\u2066$value\u2069"
}
