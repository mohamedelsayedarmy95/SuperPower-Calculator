package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultPresentationTest {
    @Test
    fun canonicalSlicingReconstructsExactTextByteForByteWithoutStrandingPunctuation() {
        val samples = listOf(
            "-3/10",
            "0.125",
            "-${"1234567890".repeat(20)}/${"9876543210".repeat(20)}",
            "1".repeat(4933),
        )
        for (sample in samples) {
            for (width in listOf(0, 1, 2, 7, 13, 24, 60)) {
                val slices = ResultPresentation.sliceCanonicalText(sample, width)
                assertEquals(
                    "Concatenated slices must reproduce original text exactly (width=$width)",
                    sample,
                    slices.joinToString(separator = "") { it.text },
                )
                var expectedOffset = 0
                for ((idx, slice) in slices.withIndex()) {
                    assertEquals(idx, slice.lineIndex)
                    assertEquals(expectedOffset, slice.startOffset)
                    assertEquals(expectedOffset + slice.text.length, slice.endOffset)
                    if (width > 0) {
                        assertTrue(slice.text.length <= width)
                    }
                    if (width >= 2 && idx < slices.lastIndex && slice.text.length > 1) {
                        val tail = slice.text.last()
                        assertFalse(
                            "Punctuation '$tail' must not be stranded at end of line",
                            tail == '-' || tail == '/' || tail == '.',
                        )
                    }
                    expectedOffset = slice.endOffset
                }
            }
        }
    }

    @Test
    fun measuredOneLineWidthControlsInlineWithoutShrinking() {
        val longDisplay = ExactResultDisplay(
            canonicalText = "1234567890123456789012345",
            numeratorText = "1234567890123456789012345",
            denominatorText = "1",
            representation = ExactRepresentation.FRACTION,
            form = ExactDisplayForm.INTEGER,
            isInteger = true,
            characterCount = 25,
            checkSummary = CheckSummary(
                isChecked = true,
                disposition = VerificationDisposition.VERIFIED_EXACT,
                scope = VerificationScope.FULL_EXPRESSION,
                methods = emptyList(),
                checkCount = 1,
                hasSourceCorrespondence = true,
                sharesPlatformBigInteger = true,
                limitations = emptyList(),
                versions = ContractVersions.CURRENT,
            ),
        )
        assertFalse(ResultPresentation.fitsInline(longDisplay, 320) { 321 })
        assertFalse(ResultPresentation.fitsInline(longDisplay, 320) { null })

        val mediumInt = longDisplay.copy(canonicalText = "12345678", numeratorText = "12345678", characterCount = 8)
        assertTrue(ResultPresentation.fitsInline(mediumInt, 320) { 320 })
        assertFalse(ResultPresentation.fitsInline(mediumInt, 320) { 321 })
        assertFalse(ResultPresentation.fitsInline(mediumInt, 0) { error("unusable viewport") })
    }

    @Test
    fun fractionFitsOnlyWhenBothMeasuredComponentsFit() {
        val fraction = ExactResultDisplay(
            canonicalText = "-3/101",
            numeratorText = "-3",
            denominatorText = "101",
            representation = ExactRepresentation.FRACTION,
            form = ExactDisplayForm.FRACTION,
            isInteger = false,
            characterCount = 6,
            checkSummary = CheckSummary(
                isChecked = false,
                disposition = VerificationDisposition.NOT_CHECKED,
                scope = VerificationScope.NONE,
                methods = emptyList(),
                checkCount = 0,
                hasSourceCorrespondence = false,
                sharesPlatformBigInteger = true,
                limitations = emptyList(),
                versions = ContractVersions.CURRENT,
            ),
        )
        val widths = mapOf("-3" to 43, "101" to 60)
        assertTrue(ResultPresentation.fitsInline(fraction, 60, widths::getValue))
        assertFalse(ResultPresentation.fitsInline(fraction, 59, widths::getValue))
        assertFalse(ResultPresentation.fitsInline(fraction, 60) { if (it == "-3") null else widths.getValue(it) })
    }

    @Test
    fun measuredReaderCapacityKeepsEveryDigitReachableAtZeroOrUnevenViewportWidths() {
        val value = "-123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890/98765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432109876543210987654321098765432101"
        val expected = mapOf(0 to 1, 19 to 1, 20 to 1, 59 to 2, 60 to 3, 200 to 10)
        for ((availablePx, expectedCapacity) in expected) {
            val capacity = ResultPresentation.readerCharsPerLine(availablePx, widestGlyphPx = 20)
            assertEquals(expectedCapacity, capacity)
            val slices = ResultPresentation.sliceCanonicalText(value, capacity)
            assertEquals(value, slices.joinToString("") { it.text })
            assertTrue(slices.all { it.text.length <= expectedCapacity })
        }
        assertEquals(1, ResultPresentation.readerCharsPerLine(360, widestGlyphPx = 0))
    }

    @Test
    fun keypadReflowsColumnsAtNarrowWidthsAndHighFontScaleToPreserve48DpTargets() {
        assertEquals(4, ResultPresentation.keypadColumnCount(360, 8, 48))
        assertEquals(4, ResultPresentation.keypadColumnCount(224, 8, 48))
        assertEquals(3, ResultPresentation.keypadColumnCount(200, 8, 48))
        assertEquals(2, ResultPresentation.keypadColumnCount(130, 8, 48))
        assertEquals(1, ResultPresentation.keypadColumnCount(90, 8, 48))
        assertEquals(3, ResultPresentation.keypadColumnCount(220, 8, 60))
        assertEquals(2, ResultPresentation.keypadColumnCount(195, 8, 60))
        assertEquals(3, ResultPresentation.keypadColumnCount(196, 8, 60))
    }

    @Test
    fun deterministicSpeechTokenizationPreservesRawStructureWithoutInferringGroups() {
        val tokens = ResultPresentation.tokenizeExpressionForSpeech("(-2)^3+0.5")
        assertEquals(
            listOf(
                ExpressionSpeechToken(ExpressionSpeechTokenKind.LEFT_PAREN, "("),
                ExpressionSpeechToken(ExpressionSpeechTokenKind.MINUS, "-"),
                ExpressionSpeechToken(ExpressionSpeechTokenKind.NUMBER, "2"),
                ExpressionSpeechToken(ExpressionSpeechTokenKind.RIGHT_PAREN, ")"),
                ExpressionSpeechToken(ExpressionSpeechTokenKind.POWER, "^"),
                ExpressionSpeechToken(ExpressionSpeechTokenKind.NUMBER, "3"),
                ExpressionSpeechToken(ExpressionSpeechTokenKind.PLUS, "+"),
                ExpressionSpeechToken(ExpressionSpeechTokenKind.NUMBER, "0"),
                ExpressionSpeechToken(ExpressionSpeechTokenKind.DECIMAL_POINT, "."),
                ExpressionSpeechToken(ExpressionSpeechTokenKind.NUMBER, "5"),
            ),
            tokens,
        )

        val unclosed = ResultPresentation.tokenizeExpressionForSpeech("(1+2")
        assertEquals(1, unclosed.count { it.kind == ExpressionSpeechTokenKind.LEFT_PAREN })
        assertEquals(0, unclosed.count { it.kind == ExpressionSpeechTokenKind.RIGHT_PAREN })
    }

    @Test
    fun speechNamesOnlyTheExactStandaloneAnsTokenWithoutRewritingInvalidNames() {
        val raw = "Ans×3+Ans2+XAns+ans+_Ans+Ans_+Ans"
        val tokens = ResultPresentation.tokenizeExpressionForSpeech(raw)
        assertEquals(raw, tokens.joinToString("") { it.raw })
        assertEquals(listOf("Ans", "Ans"), tokens.filter {
            it.kind == ExpressionSpeechTokenKind.ANS
        }.map { it.raw })
    }

    /** Rejects speaking Arabic-Indic digits one by one, or reading Ans out of a longer name. */
    @Test
    fun speechKeepsArabicIndicNumbersWholeAndUnrewritten() {
        val raw = "\u0661\u0662.5+Ans\u0662+Ans"
        val tokens = ResultPresentation.tokenizeExpressionForSpeech(raw)
        assertEquals(raw, tokens.joinToString("") { it.raw })
        assertEquals(
            listOf("\u0661\u0662", "5", "\u0662"),
            tokens.filter { it.kind == ExpressionSpeechTokenKind.NUMBER }.map { it.raw },
        )
        assertEquals(1, tokens.count { it.kind == ExpressionSpeechTokenKind.ANS })
    }

    @Test
    fun longValueSpeechSegmentationPreservesAllCharactersAndPositions() {
        val text = "-9876543210/123456789"
        val segments = ResultPresentation.segmentLongValueForSpeech(text, segmentLength = 8)
        assertTrue(segments.size >= 3)
        assertEquals(text, segments.joinToString(separator = "") { it.text })
        assertEquals(1, segments.first().startOffset)
        assertEquals(text.length, segments.last().endOffset)
    }
}
