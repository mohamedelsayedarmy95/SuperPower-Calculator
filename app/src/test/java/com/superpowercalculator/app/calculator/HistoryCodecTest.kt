package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.math.BigInteger
import java.security.MessageDigest
import java.util.UUID
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryCodecTest {
    private fun record(id: Long = 1L) = StoredHistoryRecord(
        UUID(1L, id), "0.1+0.2", Rational.of(3, 10),
        ExactRepresentation.DECIMAL, VerificationRequirement.REQUIRED,
        VerificationDisposition.VERIFIED_EXACT, ContractVersions.CURRENT,
    )

    // Independently constructed schema fixture: not produced by the codec under test.
    private fun fixture(
        magic: Int = 0x53504348,
        schema: Int = 1,
        count: Int = 1,
        representation: Int = 2,
        requirement: Int = 2,
        verification: Int = 1,
        expression: ByteArray = "0.1+0.2".toByteArray(),
        numerator: String = "3",
        denominator: String = "10",
        contract: String = "P03-CONTRACT-4",
        grammar: String = "P03-EBNF-1",
        engine: String = "P03-EXACT-4",
        expressionLength: Int = expression.size,
        trailing: Boolean = false,
        duplicate: Boolean = false,
        idHigh: Long = 1L,
        idLow: Long = 1L,
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(magic)
            out.writeInt(schema)
            out.writeInt(count)
            repeat(if (duplicate) 2 else 1) {
                out.writeLong(idHigh)
                out.writeLong(idLow)
                out.writeByte(representation)
                out.writeByte(requirement)
                out.writeByte(verification)
                out.writeInt(expressionLength)
                out.write(expression)
                for (text in listOf(numerator, denominator, contract, grammar, engine)) {
                    val raw = text.toByteArray(Charsets.UTF_8)
                    out.writeInt(raw.size)
                    out.write(raw)
                }
            }
            if (trailing) out.writeByte(0)
        }
        return seal(bytes.toByteArray())
    }

    private fun seal(body: ByteArray): ByteArray =
        body + MessageDigest.getInstance("SHA-256").digest(body)

    private fun rejected(bytes: ByteArray, reason: HistoryDecodeError = HistoryDecodeError.CORRUPT) {
        assertEquals(HistoryDecodeResult.Rejected(reason), HistoryCodec.decode(bytes))
    }

    @Test
    fun independentWireFixtureAndDeterministicEncoding() {
        val expected = fixture()
        assertArrayEquals(expected, HistoryCodec.encode(listOf(record())))
        assertEquals(listOf(record()), (HistoryCodec.decode(expected) as HistoryDecodeResult.Loaded).records)
        val empty = HistoryCodec.encode(emptyList())
        assertEquals(emptyList<StoredHistoryRecord>(), (HistoryCodec.decode(empty) as HistoryDecodeResult.Loaded).records)
    }

    @Test
    fun capAndLargeExactRationalsRoundTripWithoutDisplayReentry() {
        val n = BigInteger.ONE.shiftLeft(8191).negate()
        val d = BigInteger.ONE.shiftLeft(8191).subtract(BigInteger.ONE)
        val large = record().copy(
            // Synthetic canonical component-boundary fixture, not a computation proof.
            expression = "1/2",
            value = Rational.of(n, d),
            representation = ExactRepresentation.FRACTION,
        )
        val entries = (1L..100L).map { large.copy(id = UUID(1L, it)) }
        val encoded = HistoryCodec.encode(entries)
        assertTrue(encoded.size <= HistoryCodec.MAX_FILE_BYTES)
        val decoded = (HistoryCodec.decode(encoded) as HistoryDecodeResult.Loaded).records
        assertEquals(entries, decoded)
        assertThrows(UnsupportedOperationException::class.java) { (decoded as MutableList<StoredHistoryRecord>).clear() }
        assertThrows(IllegalArgumentException::class.java) { HistoryCodec.encode(entries + record(101)) }
    }

    @Test
    fun malformedAndOversizedLengthsAndCountsAreRejectedBeforeAllocation() {
        rejected(ByteArray(HistoryCodec.MAX_FILE_BYTES + 1), HistoryDecodeError.SIZE)
        rejected(ByteArray(43), HistoryDecodeError.SIZE)
        for (length in listOf(-1, 0, 1000, 12289, Int.MAX_VALUE)) rejected(fixture(expressionLength = length))
        for (count in listOf(-1, 101, Int.MAX_VALUE)) rejected(fixture(count = count))
        rejected(fixture(count = 2))
        rejected(fixture(count = 0))
        rejected(fixture(trailing = true))
        rejected(fixture(count = 2, duplicate = true))
        rejected(fixture(idHigh = 0, idLow = 0))
    }

    @Test
    fun digestDetectsDamageAndResealedInvalidBodiesStillFail() {
        val valid = fixture()
        for (index in valid.indices) {
            val damaged = valid.copyOf()
            damaged[index] = (damaged[index].toInt() xor 1).toByte()
            rejected(damaged)
        }
        val body = valid.copyOf(valid.size - 32)
        for (length in 12 until body.size) rejected(seal(body.copyOf(length)))
        rejected(fixture(magic = 0))
        rejected(fixture(schema = 2), HistoryDecodeError.UNSUPPORTED_SCHEMA)
        rejected(fixture(engine = "P04-EXACT-1"), HistoryDecodeError.UNSUPPORTED_ENGINE)
    }

    @Test
    fun malformedUnicodeAndOutOfGrammarCharactersAreRejected() {
        rejected(fixture(expression = byteArrayOf(0xC0.toByte(), 0xAF.toByte())))
        for (bad in listOf("1\u202E+2", "1\u0000+2", "١٢", "sin(1)", " ", "1".repeat(4097))) {
            rejected(fixture(expression = bad.toByteArray(Charsets.UTF_8)))
        }
        val allowed = record().copy(expression = " \t(1×2)÷3−4\r\n", representation = ExactRepresentation.FRACTION)
        assertEquals(listOf(allowed), (HistoryCodec.decode(HistoryCodec.encode(listOf(allowed))) as HistoryDecodeResult.Loaded).records)
    }

    @Test
    fun rejectsNoncanonicalAndOverBitLimitComponentsWithoutReducingThem() {
        for (bad in listOf("03", "+3", "-0", "3.0", "٣", "", "9".repeat(2468))) {
            rejected(fixture(numerator = bad))
        }
        for (bad in listOf("0", "-10", "010", "+10", "9".repeat(2468))) rejected(fixture(denominator = bad))
        rejected(fixture(numerator = "6", denominator = "20"))
        rejected(fixture(numerator = "0", denominator = "10"))
        rejected(fixture(numerator = BigInteger.ONE.shiftLeft(8192).toString(), denominator = "1", representation = 1))
        rejected(fixture(numerator = "1", denominator = "3"))
    }

    @Test
    fun rejectsImpossibleMetadataAndDoesNotTreatHistoricalCheckAsCurrentAuthority() {
        rejected(fixture(representation = 9))
        rejected(fixture(requirement = 0))
        rejected(fixture(verification = 3))
        rejected(fixture(verification = 2))
        rejected(fixture(contract = "P03\u202E"))
        assertThrows(IllegalArgumentException::class.java) {
            HistoryCodec.encode(listOf(record().copy(historicalVerification = VerificationDisposition.NOT_CHECKED)))
        }
        assertThrows(IllegalArgumentException::class.java) { HistoryCodec.encode(listOf(record(), record())) }
        // A recomputed digest cannot establish source/value correspondence.
        // Structurally valid but false history is still only an untrusted record.
        val result = HistoryCodec.decode(fixture(numerator = "7")) as HistoryDecodeResult.Loaded
        assertEquals(Rational.of(7, 10), result.records.single().value)
        assertEquals("0.1+0.2", result.records.single().expression)
    }

    @Test
    fun finiteDecimalMustAlsoFitTheExistingRepresentationCap() {
        val denominator = BigInteger.ONE.shiftLeft(8191)
        val numerator = denominator.subtract(BigInteger.ONE)
        rejected(fixture(numerator = numerator.toString(), denominator = denominator.toString()))
        val fraction = fixture(numerator = numerator.toString(), denominator = denominator.toString(), representation = 1)
        assertEquals(Rational.of(numerator, denominator), (HistoryCodec.decode(fraction) as HistoryDecodeResult.Loaded).records.single().value)
        val optional = record().copy(
            representation = ExactRepresentation.FRACTION,
            verificationRequirement = VerificationRequirement.OPTIONAL,
            historicalVerification = VerificationDisposition.NOT_CHECKED,
        )
        assertEquals(listOf(optional), (HistoryCodec.decode(HistoryCodec.encode(listOf(optional))) as HistoryDecodeResult.Loaded).records)
    }

    @Test
    fun maximumWidthStructuralRecordsFitConservativeFileCeiling() {
        // Maximum-width character fields; this is a structural fixture, not an
        // assertion that the expression evaluates to the supplied rational.
        val max = BigInteger.ONE.shiftLeft(8192).subtract(BigInteger.ONE)
        val template = record().copy(
            expression = "−".repeat(4095) + "1",
            value = Rational.of(max.negate(), max.subtract(BigInteger.ONE)),
            representation = ExactRepresentation.FRACTION,
        )
        val entries = (1L..100L).map { template.copy(id = UUID(2L, it)) }
        val encoded = HistoryCodec.encode(entries)
        val fixedVersionBytes = "P03-CONTRACT-4".length + "P03-EBNF-1".length + "P03-EXACT-4".length
        val expected = 12 + 100 * (16 + 3 + 24 + 12286 + 2468 + 2467 + fixedVersionBytes) + 32
        assertEquals(expected, encoded.size)
        assertTrue(encoded.size < HistoryCodec.MAX_FILE_BYTES)
        assertEquals(entries, (HistoryCodec.decode(encoded) as HistoryDecodeResult.Loaded).records)
    }
}
