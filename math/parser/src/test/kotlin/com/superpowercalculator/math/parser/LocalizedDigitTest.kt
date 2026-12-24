package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.ExactRequestProfile.BOUND
import com.superpowercalculator.math.contracts.ExactRequestProfile.BOUND_LOCALIZED
import com.superpowercalculator.math.contracts.ExactRequestProfile.LITERAL
import com.superpowercalculator.math.contracts.ExactRequestProfile.LITERAL_LOCALIZED
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.LimitBreach
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.StopReason
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Arabic-Indic digits U+0660 to U+0669 under the localized profiles. The digits are written as
 * escapes, so that no editor or font can change which character a case is about.
 */
class LocalizedDigitTest {
    private val localized = listOf(LITERAL_LOCALIZED, BOUND_LOCALIZED)

    private fun parse(source: String, profile: ExactRequestProfile, budget: Budget = Budget()): ParseOutcome =
        ExpressionParser().parse(
            source, "test", InvocationContext(budget, CancellationToken.NEVER, MonotonicClock.SYSTEM), profile,
        )

    private fun tree(source: String, profile: ExactRequestProfile = LITERAL_LOCALIZED): Expr =
        when (val outcome = parse(source, profile)) {
            is ParseOutcome.Parsed -> outcome.root
            is ParseOutcome.Rejected -> throw AssertionError("rejected: ${outcome.diagnostic}")
            is ParseOutcome.Stopped -> throw AssertionError("stopped: ${outcome.reason}")
        }

    private fun rejection(source: String, profile: ExactRequestProfile): Diagnostic =
        (parse(source, profile) as? ParseOutcome.Rejected)?.diagnostic
            ?: throw AssertionError("$profile accepted a rejected case")

    private fun breach(source: String): LimitBreach {
        val stopped = parse(source, LITERAL_LOCALIZED) as ParseOutcome.Stopped
        return (stopped.reason as StopReason.LimitReached).breach
    }

    /** Rejects a digit table that is shifted, reversed or short, and a raw spelling rewritten to ASCII. */
    @Test
    fun everyDigitHasItsOwnValueAndKeepsItsSpelling() {
        val digits = listOf(
            "\u0660" to 0L, "\u0661" to 1L, "\u0662" to 2L, "\u0663" to 3L, "\u0664" to 4L,
            "\u0665" to 5L, "\u0666" to 6L, "\u0667" to 7L, "\u0668" to 8L, "\u0669" to 9L,
        )
        for (profile in localized) {
            for ((raw, value) in digits) {
                val literal = tree(raw, profile) as Expr.IntegerLiteral
                assertEquals(BigInteger.valueOf(value), literal.value)
                assertEquals(raw, literal.raw)
            }
        }
    }

    /** Rejects a lexer that ends a number where the kind of digit changes. */
    @Test
    fun oneNumberMayMixBothKindsOfDigit() {
        val decimal = tree("1\u0662.\u06650") as Expr.DecimalLiteral
        assertEquals(Rational.of(25, 2), decimal.exact)
        assertEquals("1\u0662.\u06650", decimal.raw)
        assertEquals(BigInteger.valueOf(907L), (tree("\u06690\u0667") as Expr.IntegerLiteral).value)
    }

    /** Rejects offsets counted in a rewritten source instead of the raw one. */
    @Test
    fun spansCountRawUnitsAcrossLines() {
        val sum = tree("\u0661\u0662\r\n +(\u0663)") as Expr.BinaryOp
        assertEquals(SourceSpan(0, 2, 1, 1, "test"), sum.left.span)
        assertEquals(SourceSpan(7, 8, 2, 4, "test"), sum.right.span)
        assertEquals(SourceSpan(6, 9, 2, 3, "test"), sum.right.extent)
    }

    /** Rejects widening the older grammars, whose stored results must keep their meaning. */
    @Test
    fun olderProfilesStillRejectTheDigits() {
        for (profile in listOf(LITERAL, BOUND)) {
            val diagnostic = rejection("1+\u0662", profile)
            assertEquals(DiagnosticCode.LEX_UNSUPPORTED_UNICODE, diagnostic.code)
            assertEquals(SourceSpan(2, 3, 1, 3, "test"), diagnostic.span)
        }
        assertEquals("(+ 1 2)", shape(tree("1+2", LITERAL_LOCALIZED)))
    }

    /** Rejects Character.isDigit, a range that is one too wide, and any separator or format character. */
    @Test
    fun everyOtherNumeralSeparatorAndFormatCharacterIsRejected() {
        val hostile = listOf(
            '\u065F', '\u066A', // the neighbours of the accepted range
            '\u066B', '\u066C', '\u060C', // Arabic decimal and thousands separators, Arabic comma
            '\u06F0', '\u06F4', '\u06F9', // Persian digits
            '\u0966', '\u09E6', '\uFF11', '\u00B2', // Devanagari, Bengali, fullwidth, superscript
            '\u061C', '\u200E', '\u200F', '\u202A', '\u202D', '\u202E', '\u2066', '\u2069', // direction controls
            '\u00A0', '\u200B', '\u200D', '\uFEFF', '\u0640', // spaces, joiners, tatweel
        )
        for (profile in localized) {
            for (character in hostile) {
                val diagnostic = rejection("\u0661${character}\u0662", profile)
                val label = "U+%04X".format(character.code)
                assertEquals(label, DiagnosticCode.LEX_UNSUPPORTED_UNICODE, diagnostic.code)
                assertEquals(label, SourceSpan(1, 2, 1, 2, "test"), diagnostic.span)
            }
        }
    }

    /** Rejects a name scan that stops before an Arabic digit and so reads Ans. */
    @Test
    fun aDigitAfterANameMakesOneUnknownName() {
        for (name in listOf("Ans\u0662", "A\u0660", "Mem_\u0663", "Z\u06641", "_\u0661")) {
            val diagnostic = rejection("1+$name", BOUND_LOCALIZED)
            assertEquals(DiagnosticCode.SEM_UNKNOWN_NAME, diagnostic.code)
            assertEquals(SourceSpan(2, 2 + name.length, 1, 3, "test"), diagnostic.span)
        }
    }

    /** Rejects implicit multiplication, and names leaking into the literal grammar. */
    @Test
    fun namesNeedAnOperatorAndTheBoundProfile() {
        assertTrue(parse("\u0662Ans", BOUND_LOCALIZED) is ParseOutcome.Rejected)
        assertTrue(parse("Ans \u0662", BOUND_LOCALIZED) is ParseOutcome.Rejected)
        assertEquals(DiagnosticCode.LEX_UNEXPECTED_CHAR, rejection("Ans+\u0662", LITERAL_LOCALIZED).code)
        val product = tree("Ans\u00D7\u0662", BOUND_LOCALIZED) as Expr.BinaryOp
        assertEquals(BinaryOperator.MUL, product.op)
        assertEquals(BindingSlot.ANS, (product.left as Expr.BindingReference).slot)
    }

    /** Rejects a relaxed decimal rule; the whole malformed number stays the reported range. */
    @Test
    fun aDecimalStillNeedsDigitsOnBothSidesOfOnePoint() {
        for (number in listOf("\u0661.", "\u0661.\u0662.\u0663", "\u0661..\u0662")) {
            val diagnostic = rejection(number, LITERAL_LOCALIZED)
            assertEquals(DiagnosticCode.LEX_INVALID_DECIMAL, diagnostic.code)
            assertEquals(SourceSpan(0, number.length, 1, 1, "test"), diagnostic.span)
        }
        assertEquals(
            rejection(".5", LITERAL).code,
            rejection(".\u0665", LITERAL_LOCALIZED).code,
        )
    }

    /** Rejects digits that escape the literal cap or are counted in bytes. */
    @Test
    fun digitCapCountsEachDigitOnce() {
        val nines = tree("\u0669".repeat(1024)) as Expr.IntegerLiteral
        assertEquals(BigInteger.TEN.pow(1024) - BigInteger.ONE, nines.value)
        val tooLong = breach("\u0669".repeat(1025))
        assertEquals(LimitKind.DIGITS, tooLong.kind)
        assertEquals(1025L, tooLong.observed)
    }

    /** Rejects comparing raw Arabic digits with an ASCII threshold when the size limit is close. */
    @Test
    fun componentLimitComparesValuesAndNotCharacters() {
        // Seven bits hold 127 and not 128.
        val budget = Budget(maxBitLength = 7)
        val accepted = parse("\u0661\u0662\u0667", LITERAL_LOCALIZED, budget) as ParseOutcome.Parsed
        assertEquals(BigInteger.valueOf(127L), (accepted.root as Expr.IntegerLiteral).value)
        val stopped = parse("\u0661\u0662\u0668", LITERAL_LOCALIZED, budget) as ParseOutcome.Stopped
        val expected = (parse("128", LITERAL, budget) as ParseOutcome.Stopped).reason as StopReason.LimitReached
        assertEquals(expected.breach.kind, (stopped.reason as StopReason.LimitReached).breach.kind)
    }
}
