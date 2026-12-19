package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.SourceSpan

/** Unwinds the lexer or parser to [ExpressionParser] with the first problem found. */
internal class SyntaxRejected(val diagnostic: Diagnostic) : RuntimeException(null, null, false, false)

internal fun reject(code: DiagnosticCode, span: SourceSpan): Nothing = throw SyntaxRejected(Diagnostic(code, span))
