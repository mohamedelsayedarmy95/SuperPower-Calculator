package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import org.junit.Assert.*
import org.junit.Test
import java.math.BigInteger

class ScientificSourceTest {
    private val clock = MonotonicClock { 0L }

    private fun request(raw: String, budget: ScientificBudget = ScientificBudget(),
        cancellation: CancellationToken = CancellationToken.NEVER) =
        ScientificRequest(raw, "raw-test", ScientificProfile.REAL_LITERAL_V1,
            ScientificPrecision.P34, ScientificExactness.ALLOW_APPROXIMATE,
            ScientificVerification.REQUIRED, budget, cancellation)

    private fun run(raw: String, budget: ScientificBudget = ScientificBudget(),
        block: (ScientificRequest, NumericArena) -> Unit) {
        val req = request(raw, budget)
        val ledger = NumericLedger(budget, req.cancellation, clock)
        val arena = NumericArena(ledger, NumericLane.EVALUATOR)
        try {
            block(req, arena)
        } finally {
            arena.close()
            assertEquals(0L, ledger.heldUnits)
        }
    }

    private inline fun <reified T : Throwable> expect(block: () -> Unit): T {
        try {
            block()
        } catch (failure: Throwable) {
            if (failure is T) return failure
            throw failure
        }
        throw AssertionError("expected " + T::class.java.name)
    }

    private fun parse(req: ScientificRequest, arena: NumericArena): ScientificTree =
        ScientificParser(arena).parse(ScientificLexer(req, arena).scan())

    private fun syntax(raw: String, code: ScientificDiagnosticCode, start: Int, end: Int) =
        run(raw) { req, arena ->
            val diag = expect<ScientificSyntaxFailure> { parse(req, arena) }.diagnostic
            assertEquals(raw, code, diag.code)
            assertEquals(raw, start, diag.span.start)
            assertEquals(raw, end, diag.span.endExclusive)
            assertEquals("raw-test", diag.span.sourceId)
        }

    private fun literal(raw: String, expected: Rational) = run(raw) { req, arena ->
        val tree = parse(req, arena)
        assertEquals(1, tree.nodes.size)
        assertEquals(ScientificNodeKind.LITERAL, tree.nodes[0].kind)
        assertEquals(expected, ScientificLiteral(arena).decode(req.expression, tree.nodes[0].token))
    }

    @Test fun versionTupleAndRequestIdentityAreExplicit() {
        val req = request("1")
        assertEquals("P05-CONTRACT-1", req.profile.contractVersion)
        assertEquals("P05-EBNF-1", req.profile.grammarVersion)
        assertEquals("P05-NUMERIC-1", req.profile.numericVersion)
        assertEquals(34, req.precision.significantDigits)
        assertEquals(ScientificVerification.REQUIRED, req.verification)
        for (id in listOf("", "x".repeat(65))) {
            expect<IllegalArgumentException> {
                ScientificRequest("1", id, req.profile, req.precision, req.exactness, req.verification)
            }
        }
    }

    @Test fun scientificLiteralsAreExactWithArabicExponentAndMinusAlias() {
        literal("1e-3", Rational.of(1, 1000))
        literal("1e−3", Rational.of(1, 1000))
        literal("١e-٣", Rational.of(1, 1000))
        literal("٢.5e+٢", Rational.of(250))
        literal("0١.٢0e−٠٢", Rational.of(3, 250))
    }

    @Test fun trailingDecimalZerosAreCancelledBeforeDenominatorConstruction() {
        literal("000.00123000e+3", Rational.of(123, 100))
        literal("1000.000e-3", Rational.ONE)
        literal("001200e-5", Rational.of(3, 250))
    }

    @Test fun zeroLiteralStillRequiresValidAndBoundedExponent() {
        literal("000.٠٠e−0001000", Rational.ZERO)
        run("0e1001") { req, arena ->
            assertEquals(NumericLimit.EXPONENT,
                expect<NumericLimitReached> { parse(req, arena) }.limit)
        }
    }

    @Test fun leadingExponentZerosDoNotChangeMagnitude() =
        literal("1e0001000", Rational.of(BigInteger.TEN.pow(1000), BigInteger.ONE))

    @Test fun powerIsRightAssociative() = run("2^3^2") { req, arena ->
        val tree = parse(req, arena)
        val root = tree.nodes[tree.rootIndex]
        assertEquals(ScientificNodeKind.POWER, root.kind)
        assertEquals(0, root.left)
        assertEquals(ScientificNodeKind.POWER, tree.nodes[root.right].kind)
        assertEquals(1, tree.nodes[root.right].left)
        assertEquals(2, tree.nodes[root.right].right)
    }

    @Test fun powerBindsMoreTightlyThanLeadingSign() = run("-2^2") { req, arena ->
        val tree = parse(req, arena)
        val root = tree.nodes[tree.rootIndex]
        assertEquals(ScientificNodeKind.NEGATIVE, root.kind)
        assertEquals(ScientificNodeKind.POWER, tree.nodes[root.left].kind)
        assertEquals(0, root.span.start)
        assertEquals(4, root.span.endExclusive)
    }

    @Test fun groupingMakesNegativeBaseExplicit() = run("(-2)^2") { req, arena ->
        val tree = parse(req, arena)
        val root = tree.nodes[tree.rootIndex]
        assertEquals(ScientificNodeKind.POWER, root.kind)
        val group = tree.nodes[root.left]
        assertEquals(ScientificNodeKind.GROUP, group.kind)
        assertEquals(ScientificNodeKind.NEGATIVE, tree.nodes[group.left].kind)
        assertEquals(0, group.span.start)
        assertEquals(4, group.span.endExclusive)
    }

    @Test fun signedExponentIncludesItsRightAssociativePower() = run("2^-3^2") { req, arena ->
        val tree = parse(req, arena)
        val root = tree.nodes[tree.rootIndex]
        assertEquals(ScientificNodeKind.POWER, root.kind)
        val negative = tree.nodes[root.right]
        assertEquals(ScientificNodeKind.NEGATIVE, negative.kind)
        assertEquals(ScientificNodeKind.POWER, tree.nodes[negative.left].kind)
    }

    @Test fun productAndSumAreLeftAssociativeWithAliasTokens() = run("8÷4×2−1+3") { req, arena ->
        val tree = parse(req, arena)
        val add = tree.nodes[tree.rootIndex]
        val sub = tree.nodes[add.left]
        val mul = tree.nodes[sub.left]
        val div = tree.nodes[mul.left]
        assertEquals(ScientificNodeKind.ADD, add.kind)
        assertEquals(ScientificNodeKind.SUBTRACT, sub.kind)
        assertEquals(ScientificNodeKind.MULTIPLY, mul.kind)
        assertEquals(ScientificNodeKind.DIVIDE, div.kind)
        assertEquals(1, div.token.span.start)
        assertEquals(2, div.token.span.endExclusive)
    }

    @Test fun rootRequiresParenthesesAndPreservesFullCallSpan() = run("sqrt (٨١/١٦)") { req, arena ->
        val tree = parse(req, arena)
        val root = tree.nodes[tree.rootIndex]
        assertEquals(ScientificNodeKind.ROOT, root.kind)
        assertEquals(ScientificNodeKind.DIVIDE, tree.nodes[root.left].kind)
        assertEquals(0, root.span.start)
        assertEquals(req.expression.length, root.span.endExclusive)
        assertEquals(4, root.token.span.endExclusive)
    }

    @Test fun coordinatesKeepCrLfAsOneBreakAndRawArabicUnits() =
        run("1+\r\n\t٢e−٣") { req, arena ->
            val tree = parse(req, arena)
            val literal = tree.nodes[tree.nodes[tree.rootIndex].right].token
            assertEquals(5, literal.span.start)
            assertEquals(9, literal.span.endExclusive)
            assertEquals(2, literal.span.line)
            assertEquals(2, literal.span.column)
            assertEquals(2, literal.span.endLine)
            assertEquals(6, literal.span.endColumn)
        }

    @Test fun malformedExponentAndMantissaAreLexicalErrors() {
        syntax("2e", ScientificDiagnosticCode.MALFORMED_TOKEN, 0, 2)
        syntax("1e+", ScientificDiagnosticCode.MALFORMED_TOKEN, 0, 3)
        syntax("1e--2", ScientificDiagnosticCode.MALFORMED_TOKEN, 0, 3)
        syntax("2exp(1)", ScientificDiagnosticCode.MALFORMED_TOKEN, 0, 2)
        syntax("1.", ScientificDiagnosticCode.MALFORMED_TOKEN, 0, 2)
        syntax(".2", ScientificDiagnosticCode.MALFORMED_TOKEN, 0, 1)
    }

    @Test fun unsupportedWellFormedAdjacencyNeverEscapesAsMultiplication() {
        syntax("2E3", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 1, 3)
        syntax("2(3+4)", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 1, 2)
        syntax("6/2(1+2)", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 3, 4)
        syntax("2 3", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 2, 3)
        syntax("1e5e", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 3, 4)
        syntax("(2)3", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 3, 4)
    }

    @Test fun namesUseMaximalRawSpellingWithoutCaseFolding() {
        syntax("sin30", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 0, 5)
        syntax("sin(30)", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 0, 3)
        syntax("2*Ans٢", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 2, 6)
        syntax("SQRT(2)", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 0, 4)
        syntax("π", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 0, 1)
        syntax("2*e", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 2, 3)
    }

    @Test fun widenedPostfixAndEqualityAreClassifiedNotEvaluated() {
        syntax("2^3!+4", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 3, 4)
        syntax("2=3%", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 1, 2)
        syntax("2!^3", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 1, 2)
        syntax("2=3+", ScientificDiagnosticCode.EXPECTED_OPERAND, 4, 4)
    }

    @Test fun lexicalFailureWinsEvenAfterUnsupportedOrStructuralFault() {
        syntax("sin(2)+1e+", ScientificDiagnosticCode.MALFORMED_TOKEN, 7, 10)
        syntax(") + @", ScientificDiagnosticCode.MALFORMED_TOKEN, 4, 5)
        syntax("2π+1e", ScientificDiagnosticCode.MALFORMED_TOKEN, 3, 5)
    }

    @Test fun malformedStructureWinsOverUnsupportedSyntax() {
        syntax("sin()", ScientificDiagnosticCode.EXPECTED_OPERAND, 4, 5)
        syntax("2(3+)", ScientificDiagnosticCode.EXPECTED_OPERAND, 4, 5)
        syntax("sin(2", ScientificDiagnosticCode.UNMATCHED_OPEN_PAREN, 3, 4)
        syntax("sqrt 2", ScientificDiagnosticCode.EXPECTED_OPEN_PAREN, 0, 4)
        syntax("2%", ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 1, 2)
    }

    @Test fun emptyAndUnbalancedInputsDoNotProduceTrees() {
        syntax("", ScientificDiagnosticCode.EXPECTED_OPERAND, 0, 0)
        syntax("()", ScientificDiagnosticCode.EXPECTED_OPERAND, 1, 2)
        syntax("(2", ScientificDiagnosticCode.UNMATCHED_OPEN_PAREN, 0, 1)
        syntax("2)", ScientificDiagnosticCode.UNMATCHED_CLOSE_PAREN, 1, 2)
        syntax("2+", ScientificDiagnosticCode.EXPECTED_OPERAND, 2, 2)
        syntax(")", ScientificDiagnosticCode.UNMATCHED_CLOSE_PAREN, 0, 1)
        syntax("sqrt (", ScientificDiagnosticCode.UNMATCHED_OPEN_PAREN, 5, 6)
    }

    @Test fun forbiddenUnicodeAndSeparatorsRetainTheirRawLocations() {
        for (bad in listOf('\u202e', '\u200d', '\u06f1', '\u066b', '\u066c', '\u00a0', ',', '\u0000')) {
            syntax("1" + bad + "2", ScientificDiagnosticCode.MALFORMED_TOKEN, 1, 2)
        }
    }

    @Test fun rawInputCapPrecedesScanning() =
        run("1+1", ScientificBudget(inputUnits = 2)) { req, arena ->
            val failure = expect<NumericLimitReached> { parse(req, arena) }
            assertEquals(NumericLimit.INPUT, failure.limit)
            assertEquals(0, arena.ledger.iterations(NumericLane.EVALUATOR))
        }

    @Test fun mantissaAndExponentShareLiteralDigitCap() =
        run("1.2e03", ScientificBudget(literalDigits = 3)) { req, arena ->
            assertEquals(NumericLimit.DIGITS, expect<NumericLimitReached> { parse(req, arena) }.limit)
        }

    @Test fun hardLimitWinsOverPreviouslyObservedMalformedToken() =
        run("@1e1001") { req, arena ->
            assertEquals(NumericLimit.EXPONENT, expect<NumericLimitReached> { parse(req, arena) }.limit)
        }

    @Test fun endTokenDoesNotConsumeNonEndTokenQuota() =
        run("1", ScientificBudget(tokens = 1)) { req, arena ->
            assertEquals(1, parse(req, arena).nodes.size)
        }

    @Test fun tokenCapAlsoBoundsWidenedSyntax() =
        run("1 2", ScientificBudget(tokens = 1)) { req, arena ->
            assertEquals(NumericLimit.TOKENS, expect<NumericLimitReached> { parse(req, arena) }.limit)
        }

    @Test fun groupingAndAstLimitsAreDistinct() {
        run("((1))", ScientificBudget(groupingDepth = 1)) { req, arena ->
            assertEquals(NumericLimit.GROUPING, expect<NumericLimitReached> { parse(req, arena) }.limit)
        }
        run("---1", ScientificBudget(astDepth = 3)) { req, arena ->
            assertEquals(NumericLimit.AST_DEPTH, expect<NumericLimitReached> { parse(req, arena) }.limit)
        }
        run("1+2", ScientificBudget(astNodes = 2)) { req, arena ->
            assertEquals(NumericLimit.AST_NODES, expect<NumericLimitReached> { parse(req, arena) }.limit)
        }
    }

    @Test fun longPrefixAndPowerChainsAreIterative() {
        run("-".repeat(1500) + "1") { req, arena ->
            val tree = parse(req, arena)
            assertEquals(1501, tree.nodes.size)
            assertEquals(1501, tree.nodes[tree.rootIndex].depth)
        }
        run("1^".repeat(1000) + "1") { req, arena ->
            val tree = parse(req, arena)
            assertEquals(2001, tree.nodes.size)
            assertEquals(1001, tree.nodes[tree.rootIndex].depth)
        }
    }

    @Test fun lexerAndParserShareIterationAndWorkspaceLedger() {
        run("1+2", ScientificBudget(evaluatorIterations = 4)) { req, arena ->
            assertEquals(NumericLimit.ITERATIONS, expect<NumericLimitReached> { parse(req, arena) }.limit)
        }
        run("1", ScientificBudget(workspaceUnits = 1)) { req, arena ->
            assertEquals(NumericLimit.WORKSPACE, expect<NumericLimitReached> { parse(req, arena) }.limit)
        }
    }

    @Test fun cancellationPrecedesMalformedSyntaxAndInputLimit() {
        val req = request("@", ScientificBudget(inputUnits = 0), CancellationToken { true })
        val ledger = NumericLedger(req.budget, req.cancellation, clock)
        val arena = NumericArena(ledger, NumericLane.EVALUATOR)
        try {
            expect<NumericCancelled> { parse(req, arena) }
        } finally {
            arena.close()
            assertEquals(0L, ledger.heldUnits)
        }
    }

    @Test fun sourceInterpretationObjectsAreSingleUse() = run("1") { req, arena ->
        val lexer = ScientificLexer(req, arena)
        val tokens = lexer.scan()
        expect<IllegalStateException> { lexer.scan() }
        val parser = ScientificParser(arena)
        assertEquals(1, parser.parse(tokens).nodes.size)
        expect<IllegalStateException> { parser.parse(tokens) }
    }

    // Finding N12 in docs/reports/CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02.md: no test used
    // a unary plus.
    @Test fun unaryPlusIsKeptAsItsOwnNode() = run("+2^+3") { req, arena ->
        val tree = parse(req, arena)
        assertEquals(listOf(ScientificNodeKind.LITERAL, ScientificNodeKind.LITERAL, ScientificNodeKind.POSITIVE,
            ScientificNodeKind.POWER, ScientificNodeKind.POSITIVE), tree.nodes.map { it.kind })
        val root = tree.nodes[tree.rootIndex]
        assertEquals(0, root.span.start)
        assertEquals(5, root.span.endExclusive)
        assertEquals(1, root.token.span.endExclusive)
    }

    // Finding N12, continued: only CR LF was tested. Here LF CR is two line breaks.
    @Test fun loneCarriageReturnAndLineFeedAreLineBreaks() = run("1\r+\n2\n\r+\r\n3") { req, arena ->
        val tokens = ScientificLexer(req, arena).scan().dropLast(1)
        assertEquals(listOf(1, 2, 3, 5, 6), tokens.map { it.span.line })
        assertEquals(listOf(1, 1, 1, 1, 1), tokens.map { it.span.column })
    }

    // Finding N12, continued.
    @Test fun firstMalformedTokenInRawOrderIsReported() {
        syntax("1e+@", ScientificDiagnosticCode.MALFORMED_TOKEN, 0, 3)
        syntax("@ 1e", ScientificDiagnosticCode.MALFORMED_TOKEN, 0, 1)
    }

    // Finding N12, continued: the last characters inside each range and the first ones outside.
    @Test fun nameAndDigitRangesEndWhereTheGrammarSays() {
        for (c in "azAZ_") syntax(c.toString(), ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, 0, 1)
        for (c in "`{@[:\u065f\u066a") syntax(c.toString(), ScientificDiagnosticCode.MALFORMED_TOKEN, 0, 1)
    }

    private fun coordinates(s: ScientificSpan) =
        listOf(s.start, s.endExclusive, s.line, s.column, s.endLine, s.endColumn)

    /** The nodes that the evaluator's parser builds, or null if it refuses the source. */
    private fun evaluatorNodes(raw: String): List<List<Any>>? {
        var nodes: List<List<Any>>? = null
        run(raw) { req, arena ->
            nodes = try {
                parse(req, arena).nodes.map {
                    listOf(it.kind, coordinates(it.span), coordinates(it.token.span), it.left, it.right, it.depth)
                }
            } catch (_: ScientificSyntaxFailure) {
                null
            }
        }
        return nodes
    }

    /** The same for the checker's own parser. */
    private fun checkerNodes(raw: String): List<List<Any>>? {
        val req = request(raw)
        val arena = NumericArena(NumericLedger(req.budget, req.cancellation, clock), NumericLane.VERIFIER)
        return try {
            IndependentSource(req, arena).reconstruct().map {
                listOf(it.kind, coordinates(it.span), coordinates(it.operator), it.left, it.right, it.depth)
            }
        } catch (_: ScientificVerificationMismatch) {
            null
        } finally {
            arena.close()
        }
    }

    // Finding N12, continued: the evaluator and the checker parse a source independently.
    @Test fun bothParsersAgreeOnEveryShortTokenSequence() {
        val alphabet = listOf("1", "+", "-", "*", "/", "^", "(", ")", "sqrt")
        var sources = listOf("")
        var expressions = 0
        repeat(4) {
            sources = sources.flatMap { start -> alphabet.map { token -> "$start $token" } }
            for (raw in sources) {
                val nodes = evaluatorNodes(raw)
                assertEquals(raw, nodes, checkerNodes(raw))
                if (nodes != null) expressions++
            }
        }
        // Counted from the grammar: 1, 2, 10 and 33 expressions of one, two, three and four tokens.
        assertEquals(46, expressions)
    }

    // Finding N12, continued.
    @Test fun bothParsersAgreeOnMalformedUnsupportedAndMixedSources() {
        for (raw in listOf("", "1.", "1e", "1e+", ".1", "sqr(4)", "sqrx(4)", "sqrt4", "sqrt*4)", "1%", "1!", "1=1",
            "π", "x", "2(3)", "@", "1,2")) {
            assertNull(raw, evaluatorNodes(raw))
            assertNull(raw, checkerNodes(raw))
        }
        for (raw in listOf("-(+2^-3)^2*(1/3+sqrt(2))-4/(5*6)^7", "1\r+\n2\n\r+\r\n3", "٢.٥e−٣ × sqrt (٤)")) {
            val nodes = evaluatorNodes(raw)
            assertNotNull(raw, nodes)
            assertEquals(raw, nodes, checkerNodes(raw))
        }
    }

    @Test fun literalPreallocationRejectsOversizedCoefficientPrediction() =
        run("123456789", ScientificBudget(temporaryBits = 16)) { req, arena ->
            val tree = parse(req, arena)
            val failure = expect<NumericLimitReached> {
                ScientificLiteral(arena).decode(req.expression, tree.nodes[0].token)
            }
            assertEquals(NumericLimit.TEMPORARY_BITS, failure.limit)
            assertTrue(failure.predicted)
        }
}
