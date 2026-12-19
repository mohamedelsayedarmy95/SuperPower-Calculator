package com.superpowercalculator.math.parser;

import com.superpowercalculator.math.contracts.Rational;
import com.superpowercalculator.math.contracts.SourceSpan;
import org.junit.Test;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

/** PA-01: Kotlin internal constructors are callable from Java. */
public class ExprJavaContractTest {
    @Test
    public void allConstructorsSnapshotJavaLists() {
        SourceSpan inner = new SourceSpan(2, 3, 1, 3, "test");
        SourceSpan group = new SourceSpan(1, 4, 1, 2, "test");
        List<SourceSpan> original = new ArrayList<>(Collections.singletonList(group));
        Expr integer = new Expr.IntegerLiteral(0, "1", BigInteger.ONE, inner, original);
        Expr decimal = new Expr.DecimalLiteral(1, "1.0", Rational.Companion.getONE(), inner, original);
        Expr unary = new Expr.UnaryOp(2, UnaryOperator.MINUS, integer, inner, original);
        Expr binary = new Expr.BinaryOp(3, BinaryOperator.ADD, unary, decimal, inner, original);
        original.clear();

        for (Expr node : new Expr[] {integer, decimal, unary, binary}) {
            assertEquals(Collections.singletonList(group), node.getGroupingSpans());
            assertEquals(group, node.getExtent());
            assertThrows(UnsupportedOperationException.class, () -> node.getGroupingSpans().clear());
        }
    }
}
