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
    fun oversizedOrHighFontScaleValuesRouteToFullReaderInsteadOfShrinking() {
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
        assertFalse(ResultPresentation.fitsInline(longDisplay, availableWidthDp = 320f, fontScale = 1f, isMediumOrUp = false))

        val mediumInt = longDisplay.copy(canonicalText = "12345678", numeratorText = "12345678", characterCount = 8)
        assertTrue(ResultPresentation.fitsInline(mediumInt, availableWidthDp = 320f, fontScale = 1f, isMediumOrUp = false))
        assertFalse(ResultPresentation.fitsInline(mediumInt, availableWidthDp = 320f, fontScale = 2f, isMediumOrUp = false))
    }

    @Test
    fun keypadReflowsColumnsAtNarrowWidthsAndHighFontScaleToPreserve48DpTargets() {
        assertEquals(4, ResultPresentation.keypadColumnCount(availableWidthDp = 360f, fontScale = 1f))
        assertEquals(4, ResultPresentation.keypadColumnCount(availableWidthDp = 224f, fontScale = 1f))
        assertEquals(3, ResultPresentation.keypadColumnCount(availableWidthDp = 200f, fontScale = 1f))
        assertEquals(2, ResultPresentation.keypadColumnCount(availableWidthDp = 130f, fontScale = 1f))
        assertEquals(1, ResultPresentation.keypadColumnCount(availableWidthDp = 90f, fontScale = 1f))
        assertTrue(ResultPresentation.keypadColumnCount(availableWidthDp = 220f, fontScale = 2f) <= 3)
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
    fun longValueSpeechSegmentationPreservesAllCharactersAndPositions() {
        val text = "-9876543210/123456789"
        val segments = ResultPresentation.segmentLongValueForSpeech(text, segmentLength = 8)
        assertTrue(segments.size >= 3)
        assertEquals(text, segments.joinToString(separator = "") { it.text })
        assertEquals(1, segments.first().startOffset)
        assertEquals(text.length, segments.last().endOffset)
    }
}
