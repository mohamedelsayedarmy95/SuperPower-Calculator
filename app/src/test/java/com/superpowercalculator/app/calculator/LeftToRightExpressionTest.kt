package com.superpowercalculator.app.calculator

import java.text.Bidi
import org.junit.Assert.assertEquals
import org.junit.Test

/** The platform's own Unicode bidirectional algorithm decides what a reader would see. */
class LeftToRightExpressionTest {
    /** One line of [text] in drawn order, laid out in a left-to-right paragraph. */
    private fun drawnOrder(text: String): String {
        val layout = Bidi(text, Bidi.DIRECTION_LEFT_TO_RIGHT)
        val levels = ByteArray(text.length) { layout.getLevelAt(it).toByte() }
        val characters = Array<Any>(text.length) { text[it] }
        Bidi.reorderVisually(levels, 0, characters, 0, characters.size)
        return characters.joinToString("").replace("\u202D", "")
    }

    /** Rejects drawing the raw text: twelve minus three would read as three minus twelve. */
    @Test
    fun arabicDigitsAreDrawnInCalculationOrder() {
        assertEquals("\u0663\u2212\u0661\u0662", drawnOrder("\u0661\u0662\u2212\u0663"))
        for (operator in listOf("+", "-", "\u2212", "*", "\u00D7", "/", "\u00F7", "^")) {
            val expression = "(\u0661\u0662$operator\u0663.5)${operator}Ans$operator\u0664"
            assertEquals(expression, drawnOrder(LeftToRightExpression(expression).text))
        }
    }

    /** Rejects an override that covers only the first line. */
    @Test
    fun everyLineIsDrawnInOrder() {
        val lines = LeftToRightExpression("\u0661+\u0662\n\u0663\u2212\u0664").text.split('\n')
        assertEquals(listOf("\u0661+\u0662", "\u0663\u2212\u0664"), lines.map(::drawnOrder))
    }

    /** Rejects changing text that is already drawn in order. */
    @Test
    fun ordinaryExpressionsAreUntouched() {
        for (source in listOf("", "12\u22123.5", "Ans\u00D73\n+A")) {
            val expression = LeftToRightExpression(source)
            assertEquals(source, expression.text)
            for (offset in 0..source.length) {
                assertEquals(offset, expression.toDrawn(offset))
                assertEquals(offset, expression.toRaw(offset))
            }
        }
    }

    /** Rejects a cursor, selection or error mark that is off by the characters added for drawing. */
    @Test
    fun rawOffsetsSurviveDrawing() {
        val source = "\u0661\u0662\n\u0663"
        val expression = LeftToRightExpression(source)
        assertEquals("\u202D\u0661\u0662\n\u202D\u0663", expression.text)
        assertEquals(listOf(1, 2, 3, 5, 6), (0..source.length).map(expression::toDrawn))
        assertEquals(listOf(0, 0, 1, 2, 2, 3, 4), (0..expression.text.length).map(expression::toRaw))
    }
}
