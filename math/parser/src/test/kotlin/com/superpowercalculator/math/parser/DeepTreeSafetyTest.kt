package com.superpowercalculator.math.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Long chains must not use call-stack depth, in parsing or in anything a node exposes. */
class DeepTreeSafetyTest {
    private fun chain(terms: Int, operator: String) = List(terms) { "1" }.joinToString(operator)

    @Test
    fun thousandTermSumParsesToADepthOfOneThousand() {
        val result = parsed(chain(1000, "+"))

        assertEquals(1999, result.nodeCount)
        assertEquals(1000, result.root.depth)
    }

    @Test
    fun thousandTermTreeExposesNoRecursiveMembers() {
        val first = parsed(chain(1000, "+")).root
        val second = parsed(chain(1000, "+")).root

        assertNotEquals("identity equality only", first, second)
        assertTrue(first.hashCode() != 0)
        assertEquals("BinaryOp#1998[0,1999)", first.toString())
    }

    @Test
    fun longRightAssociativePowerChainIsParsed() {
        assertEquals(1000, parsed(chain(1000, "^")).root.depth)
    }

    @Test
    fun twoThousandUnarySignsAreParsed() {
        assertEquals(2001, parsed("-".repeat(2000) + "1").root.depth)
    }

    @Test
    fun childrenAlwaysHaveSmallerIndexesThanParents() {
        val pending = ArrayDeque<Expr>()
        pending.add(parsed("-(1+2)*3^4").root)
        var visited = 0
        while (pending.isNotEmpty()) {
            val node = pending.removeLast()
            visited++
            val children = when (node) {
                is Expr.UnaryOp -> listOf(node.operand)
                is Expr.BinaryOp -> listOf(node.left, node.right)
                else -> emptyList()
            }
            assertTrue(children.all { it.index < node.index })
            pending.addAll(children)
        }
        assertEquals(8, visited)
    }
}
