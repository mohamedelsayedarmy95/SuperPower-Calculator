package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.ExactDecimal
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.math.BigInteger
import java.math.BigDecimal
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.util.Collections
import java.util.UUID

/**
 * Untrusted historical data, never an AcceptedExactResult or a verification certificate.
 * Durable IDs are assigned by a future storage owner, not derived from session request IDs.
 * No formatted result or engine proof is serialized.
 */
internal data class StoredHistoryRecord(
    val id: UUID,
    val expression: String,
    val value: Rational,
    val representation: ExactRepresentation,
    val verificationRequirement: VerificationRequirement,
    val historicalVerification: VerificationDisposition,
    val versions: ContractVersions,
    /** The exact values the expression named, in canonical order. Only [HistorySchema.EXACT_VALUES] has them. */
    val premises: List<StoredPremise> = emptyList(),
)

/** The saved-history formats. [version] is the number inside the file. */
internal enum class HistorySchema(val version: Int, val maxFileBytes: Int) {
    /** ASCII expressions without named values. */
    LITERAL(1, HistoryCodec.MAX_FILE_BYTES),
    EXACT_VALUES(2, ExactHistoryCodec.MAX_FILE_BYTES),
}

internal enum class HistoryDecodeError {
    SIZE, CORRUPT, UNSUPPORTED_SCHEMA, UNSUPPORTED_ENGINE,
}

internal sealed class HistoryDecodeResult {
    data class Loaded(
        val records: List<StoredHistoryRecord>,
        val schema: HistorySchema = HistorySchema.LITERAL,
    ) : HistoryDecodeResult()
    data class Rejected(val reason: HistoryDecodeError) : HistoryDecodeResult()
}

/**
 * Version 1: big-endian magic, schema, count; fixed UUID and three explicit enum codes;
 * six length-prefixed UTF-8 fields (expression, numerator, denominator, contract,
 * grammar, engine); SHA-256 trailer over the body. The digest detects accidental damage,
 * NOT authentication or encryption. A hostile file may recompute it.
 *
 * Pure bounded codec; caller must cap stream reads before constructing a byte array
 * and execute on a background worker. It does not evaluate expressions or prove that a
 * stored rational matches a source. Unknown versions fail without returning partial data.
 *
 * [encode] and [decode] are also the way in to schema 2, whose rules are in [ExactHistoryCodec].
 */
internal object HistoryCodec {
    const val MAGIC = 0x53504348 // SPCH
    private const val SCHEMA = 1
    const val DIGEST_BYTES = 32
    private const val HEADER_BYTES = 12
    const val MAX_EXPRESSION_BYTES = ExpressionEdit.MAX_INPUT_UTF16_UNITS * 3
    private const val MAX_COMPONENT_DIGITS = 2467 // ceil(8192 * log10(2))
    private const val MAX_NUMERATOR_BYTES = MAX_COMPONENT_DIGITS + 1
    private const val MAX_VERSION_BYTES = 64
    private const val RECORD_BYTES = 16 + 3 + 6 * 4 + MAX_EXPRESSION_BYTES +
        MAX_NUMERATOR_BYTES + MAX_COMPONENT_DIGITS + 3 * MAX_VERSION_BYTES
    const val MAX_FILE_BYTES = HEADER_BYTES +
        SessionCalculationHistory.MAX_ENTRIES * RECORD_BYTES + DIGEST_BYTES

    /** Enough of a file to tell its schema. */
    const val SCHEMA_PREFIX_BYTES = 8

    /**
     * How many bytes a file that starts with [prefix] may have. Only a schema-2 header earns the
     * larger limit; anything else, damaged or unknown, keeps the schema-1 limit.
     */
    fun byteLimit(prefix: ByteArray): Int =
        if (declaresExactValues(prefix)) HistorySchema.EXACT_VALUES.maxFileBytes else MAX_FILE_BYTES

    private fun declaresExactValues(bytes: ByteArray): Boolean {
        if (bytes.size < SCHEMA_PREFIX_BYTES) return false
        val header = ByteBuffer.wrap(bytes)
        return header.getInt() == MAGIC && header.getInt() == HistorySchema.EXACT_VALUES.version
    }

    fun encode(records: List<StoredHistoryRecord>, schema: HistorySchema): ByteArray = when (schema) {
        HistorySchema.LITERAL -> encode(records)
        HistorySchema.EXACT_VALUES -> ExactHistoryCodec.encode(records)
    }

    /** Invalid caller records are rejected with IllegalArgumentException before publication. */
    fun encode(records: List<StoredHistoryRecord>): ByteArray {
        require(records.size <= SessionCalculationHistory.MAX_ENTRIES)
        val ids = HashSet<UUID>()
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { output ->
            output.writeInt(MAGIC)
            output.writeInt(SCHEMA)
            output.writeInt(records.size)
            for (record in records) {
                require(validRecord(record))
                require(ids.add(record.id))
                output.writeLong(record.id.mostSignificantBits)
                output.writeLong(record.id.leastSignificantBits)
                output.writeByte(when (record.representation) {
                    ExactRepresentation.FRACTION -> 1
                    ExactRepresentation.DECIMAL -> 2
                })
                output.writeByte(when (record.verificationRequirement) {
                    VerificationRequirement.OPTIONAL -> 1
                    VerificationRequirement.REQUIRED -> 2
                })
                output.writeByte(when (record.historicalVerification) {
                    VerificationDisposition.VERIFIED_EXACT -> 1
                    VerificationDisposition.NOT_CHECKED -> 2
                    VerificationDisposition.VERIFIED_APPROXIMATE,
                    VerificationDisposition.FAILED,
                    VerificationDisposition.INCONCLUSIVE -> throw IllegalArgumentException("historical verification")
                })
                output.writeText(record.expression, MAX_EXPRESSION_BYTES)
                output.writeText(record.value.numerator.toString(), MAX_NUMERATOR_BYTES)
                output.writeText(record.value.denominator.toString(), MAX_COMPONENT_DIGITS)
                output.writeText(record.versions.contract, MAX_VERSION_BYTES)
                output.writeText(record.versions.grammar, MAX_VERSION_BYTES)
                output.writeText(record.versions.engine, MAX_VERSION_BYTES)
            }
        }
        val body = buffer.toByteArray()
        require(body.size <= MAX_FILE_BYTES - DIGEST_BYTES)
        return body + MessageDigest.getInstance("SHA-256").digest(body)
    }

    fun decode(bytes: ByteArray): HistoryDecodeResult {
        if (declaresExactValues(bytes)) return ExactHistoryCodec.decode(bytes)
        if (bytes.size !in HEADER_BYTES + DIGEST_BYTES..MAX_FILE_BYTES) {
            return HistoryDecodeResult.Rejected(HistoryDecodeError.SIZE)
        }
        if (!hasIntactDigest(bytes)) return HistoryDecodeResult.Rejected(HistoryDecodeError.CORRUPT)
        val bodySize = bytes.size - DIGEST_BYTES
        return try {
            DataInputStream(ByteArrayInputStream(bytes, 0, bodySize)).use { input ->
                require(input.readInt() == MAGIC)
                if (input.readInt() != SCHEMA) {
                    return HistoryDecodeResult.Rejected(HistoryDecodeError.UNSUPPORTED_SCHEMA)
                }
                val count = input.readInt()
                require(count in 0..SessionCalculationHistory.MAX_ENTRIES)
                val records = ArrayList<StoredHistoryRecord>(count)
                val ids = HashSet<UUID>()
                repeat(count) {
                    val id = UUID(input.readLong(), input.readLong())
                    require(ids.add(id))
                    val representation = when (input.readUnsignedByte()) {
                        1 -> ExactRepresentation.FRACTION
                        2 -> ExactRepresentation.DECIMAL
                        else -> throw IllegalArgumentException("representation")
                    }
                    val requirement = when (input.readUnsignedByte()) {
                        1 -> VerificationRequirement.OPTIONAL
                        2 -> VerificationRequirement.REQUIRED
                        else -> throw IllegalArgumentException("verification requirement")
                    }
                    val verification = when (input.readUnsignedByte()) {
                        1 -> VerificationDisposition.VERIFIED_EXACT
                        2 -> VerificationDisposition.NOT_CHECKED
                        else -> throw IllegalArgumentException("historical verification")
                    }
                    val expression = input.readText(MAX_EXPRESSION_BYTES)
                    val numerator = readInteger(input.readText(MAX_NUMERATOR_BYTES), signed = true)
                    val denominator = readInteger(input.readText(MAX_COMPONENT_DIGITS), signed = false)
                    val versions = ContractVersions(
                        contract = input.readText(MAX_VERSION_BYTES),
                        grammar = input.readText(MAX_VERSION_BYTES),
                        engine = input.readText(MAX_VERSION_BYTES),
                    )
                    require(validVersions(versions))
                    if (versions != ContractVersions.CURRENT) {
                        return HistoryDecodeResult.Rejected(HistoryDecodeError.UNSUPPORTED_ENGINE)
                    }
                    require(denominator.signum() > 0)
                    val value = Rational.of(numerator, denominator)
                    // Reject rather than repair noncanonical pairs.
                    require(value.numerator == numerator && value.denominator == denominator)
                    val record = StoredHistoryRecord(id, expression, value, representation, requirement, verification, versions)
                    require(validRecord(record))
                    records.add(record)
                }
                require(input.available() == 0)
                HistoryDecodeResult.Loaded(Collections.unmodifiableList(records))
            }
        } catch (_: IllegalArgumentException) {
            HistoryDecodeResult.Rejected(HistoryDecodeError.CORRUPT)
        } catch (_: IOException) {
            HistoryDecodeResult.Rejected(HistoryDecodeError.CORRUPT)
        }
    }

    /** Compares the trailer with the rest of [bytes], which must be longer than the trailer. */
    fun hasIntactDigest(bytes: ByteArray): Boolean {
        val bodySize = bytes.size - DIGEST_BYTES
        val digest = MessageDigest.getInstance("SHA-256").apply { update(bytes, 0, bodySize) }.digest()
        return MessageDigest.isEqual(digest, bytes.copyOfRange(bodySize, bytes.size))
    }

    private fun validRecord(record: StoredHistoryRecord): Boolean {
        if (record.versions != ContractVersions.CURRENT || !validVersions(record.versions)) return false
        if (record.premises.isNotEmpty() || !validObservation(record)) return false
        val expression = record.expression
        // Character boundary for the CURRENT grammar only; not a second parser.
        // Actual syntax and semantic validity remain the engine's responsibility on recall.
        return expression.length in 1..ExpressionEdit.MAX_INPUT_UTF16_UNITS &&
            expression.any { it in '0'..'9' } &&
            expression.all(::isLiteralCharacter)
    }

    fun isLiteralCharacter(character: Char): Boolean = character in '0'..'9' ||
        character in "+-*/^().−×÷" || character == ' ' || character in '\t'..'\r'

    /** The rules every schema shares: a usable ID and an outcome the engine could have accepted. */
    fun validObservation(record: StoredHistoryRecord): Boolean {
        if (record.id == UUID(0L, 0L)) return false
        if (record.historicalVerification != VerificationDisposition.VERIFIED_EXACT &&
            record.historicalVerification != VerificationDisposition.NOT_CHECKED
        ) return false
        if (record.verificationRequirement == VerificationRequirement.REQUIRED &&
            record.historicalVerification != VerificationDisposition.VERIFIED_EXACT
        ) return false
        // A decimal request can only succeed with a finite decimal representation.
        return record.representation != ExactRepresentation.DECIMAL || hasSupportedDecimal(record.value)
    }

    private fun hasSupportedDecimal(value: Rational): Boolean {
        var denominator = value.denominator
        val twos = denominator.lowestSetBit
        denominator = denominator.shiftRight(twos)
        val five = BigInteger.valueOf(5L)
        while (denominator.mod(five).signum() == 0) denominator = denominator.divide(five)
        if (denominator != BigInteger.ONE) return false
        // Exact formatting only, not expression evaluation. The bounded components
        // imply at most 8191 fractional places and 2467 integral digits.
        val text = BigDecimal(value.numerator).divide(BigDecimal(value.denominator))
            .stripTrailingZeros().toPlainString()
        return text.length <= ExactDecimal.MAX_LENGTH
    }

    private fun validVersions(versions: ContractVersions): Boolean =
        listOf(versions.contract, versions.grammar, versions.engine).all { version ->
            version.length in 1..MAX_VERSION_BYTES &&
                version.all { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it in "-_." }
        }

    private fun readInteger(text: String, signed: Boolean): BigInteger {
        val digits = if (signed && text.startsWith("-")) text.substring(1) else text
        require(digits.length in 1..MAX_COMPONENT_DIGITS)
        require(digits.all { it in '0'..'9' })
        require(digits == "0" || digits[0] != '0')
        require(text != "-0")
        val value = BigInteger(text)
        require(value.abs().bitLength() <= Rational.MAX_COMPONENT_BITS)
        return value
    }
}

/** Length-prefixed UTF-8. The length is checked before anything is written. */
internal fun DataOutputStream.writeText(text: String, maxBytes: Int) {
    val encoded = text.toByteArray(Charsets.UTF_8)
    require(encoded.size in 1..maxBytes)
    writeInt(encoded.size)
    write(encoded)
}

/** Strict UTF-8. The length is checked against [maxBytes] and the remaining input before allocation. */
internal fun DataInputStream.readText(maxBytes: Int): String {
    val length = readInt()
    require(length in 1..maxBytes && length <= available())
    val encoded = ByteArray(length)
    readFully(encoded)
    return Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
        .decode(ByteBuffer.wrap(encoded)).toString()
}
