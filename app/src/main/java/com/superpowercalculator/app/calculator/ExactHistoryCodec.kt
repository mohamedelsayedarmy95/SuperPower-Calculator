package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactBindingSnapshot
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.math.BigInteger
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.Collections
import java.util.EnumSet
import java.util.UUID

/**
 * One exact value that a saved expression named. The origin fields only describe what the app
 * recorded at the time. The file is untrusted, so nothing relies on them when a record is replayed.
 */
internal data class StoredPremise(
    val slot: BindingSlot,
    val value: Rational,
    val originKind: BindingOriginKind,
    val originVerification: VerificationDisposition,
    val originVersions: ContractVersions,
)

/**
 * Schema 2: everything schema 1 holds, plus localized digits and the exact values an expression
 * named. All integers are big-endian.
 *
 * ```
 * file     ::= magic:i32 schema:i32 layout:i32 count:i32 record* sha256
 * record   ::= uuid:16 representation:u8 requirement:u8 verification:u8 profile:u8
 *              expression rational premises:u8 premise*
 * premise  ::= slot:u8 origin:u8 originVerification:u8 originProfile:u8 rational
 * rational ::= numerator denominator     each a length:i32 and a minimal two's complement integer
 * expression ::= length:i32 UTF-8
 * ```
 *
 * Every tag is written out below and never taken from an enum's position. The digest detects
 * accidental damage; it is not authentication or encryption, and a hostile file may recompute it.
 * Decoding therefore checks every field again and rejects the whole file rather than repair it.
 *
 * [MAX_FILE_BYTES] bounds the framing conservatively, including space for all referenced slots.
 */
internal object ExactHistoryCodec {
    // A schema-1 count can never have this value, so a relabelled schema-1 body is not read as one.
    private const val LAYOUT = 0x42563031 // BV01
    private const val ANS_TAG = 1
    private const val MEM_TAG = 2
    private const val FIRST_VARIABLE_TAG = 3 // A, then one tag per letter up to 28 for Z
    private const val HEADER_BYTES = 16
    private const val MAX_COMPONENT_BYTES = Rational.MAX_COMPONENT_BITS / 8 + 1
    private const val RATIONAL_BYTES = 2 * (4 + MAX_COMPONENT_BYTES)
    private const val PREMISE_BYTES = 4 + RATIONAL_BYTES
    // Minimum: one byte per signed integer and one UTF-8 byte in the expression.
    private const val MIN_RATIONAL_BYTES = 2 * (Int.SIZE_BYTES + 1)
    private const val MIN_PREMISE_BYTES = 4 + MIN_RATIONAL_BYTES
    private const val MIN_RECORD_BYTES = 16 + 4 + Int.SIZE_BYTES + 1 + MIN_RATIONAL_BYTES + 1
    private const val RECORD_BYTES = 16 + 4 + 4 + HistoryCodec.MAX_EXPRESSION_BYTES + RATIONAL_BYTES +
        1 + ExactBindingSnapshot.CAPACITY * PREMISE_BYTES
    const val MAX_FILE_BYTES = HEADER_BYTES +
        SessionCalculationHistory.MAX_ENTRIES * RECORD_BYTES + HistoryCodec.DIGEST_BYTES

    private class UnknownProfileException : IOException("Unknown calculation profile")

    /** Invalid caller records are rejected with IllegalArgumentException before publication. */
    fun encode(records: List<StoredHistoryRecord>): ByteArray {
        require(records.size <= SessionCalculationHistory.MAX_ENTRIES)
        val ids = HashSet<UUID>()
        val file = ByteArrayOutputStream()
        val digest = MessageDigest.getInstance("SHA-256")
        DataOutputStream(DigestOutputStream(file, digest)).use { output ->
            output.writeInt(HistoryCodec.MAGIC)
            output.writeInt(HistorySchema.EXACT_VALUES.version)
            output.writeInt(LAYOUT)
            output.writeInt(records.size)
            for (record in records) {
                require(isValid(record))
                require(ids.add(record.id))
                output.writeRecord(record)
            }
        }
        file.write(digest.digest())
        require(file.size() <= MAX_FILE_BYTES)
        return file.toByteArray()
    }

    fun decode(bytes: ByteArray): HistoryDecodeResult {
        if (bytes.size !in HEADER_BYTES + HistoryCodec.DIGEST_BYTES..MAX_FILE_BYTES) {
            return HistoryDecodeResult.Rejected(HistoryDecodeError.SIZE)
        }
        if (!HistoryCodec.hasIntactDigest(bytes)) return HistoryDecodeResult.Rejected(HistoryDecodeError.CORRUPT)
        return try {
            val body = ByteArrayInputStream(bytes, 0, bytes.size - HistoryCodec.DIGEST_BYTES)
            DataInputStream(body).use { input ->
                require(input.readInt() == HistoryCodec.MAGIC)
                require(input.readInt() == HistorySchema.EXACT_VALUES.version)
                if (input.readInt() != LAYOUT) {
                    return HistoryDecodeResult.Rejected(HistoryDecodeError.UNSUPPORTED_SCHEMA)
                }
                val count = input.readInt()
                require(
                    count in 0..SessionCalculationHistory.MAX_ENTRIES &&
                        count <= input.available() / MIN_RECORD_BYTES
                )
                val records = ArrayList<StoredHistoryRecord>(count)
                val ids = HashSet<UUID>()
                repeat(count) {
                    val record = input.readRecord()
                    require(ids.add(record.id))
                    require(isValid(record))
                    records.add(record)
                }
                require(input.available() == 0)
                HistoryDecodeResult.Loaded(Collections.unmodifiableList(records), HistorySchema.EXACT_VALUES)
            }
        } catch (_: UnknownProfileException) {
            HistoryDecodeResult.Rejected(HistoryDecodeError.UNSUPPORTED_ENGINE)
        } catch (_: IllegalArgumentException) {
            HistoryDecodeResult.Rejected(HistoryDecodeError.CORRUPT)
        } catch (_: IOException) {
            HistoryDecodeResult.Rejected(HistoryDecodeError.CORRUPT)
        }
    }

    private fun DataOutputStream.writeRecord(record: StoredHistoryRecord) {
        writeLong(record.id.mostSignificantBits)
        writeLong(record.id.leastSignificantBits)
        writeByte(when (record.representation) {
            ExactRepresentation.FRACTION -> 1
            ExactRepresentation.DECIMAL -> 2
        })
        writeByte(when (record.verificationRequirement) {
            VerificationRequirement.OPTIONAL -> 1
            VerificationRequirement.REQUIRED -> 2
        })
        writeVerification(record.historicalVerification)
        writeProfile(record.versions)
        writeText(record.expression, HistoryCodec.MAX_EXPRESSION_BYTES)
        writeRational(record.value)
        writeByte(record.premises.size)
        for (premise in record.premises) {
            writeByte(when (premise.slot) {
                BindingSlot.ANS -> ANS_TAG
                BindingSlot.MEM -> MEM_TAG
                else -> FIRST_VARIABLE_TAG + (premise.slot.spelling.single() - 'A')
            })
            writeByte(when (premise.originKind) {
                BindingOriginKind.ACCEPTED_RESULT -> 1
                BindingOriginKind.EXPLICIT_STORE_ACTION -> 2
                BindingOriginKind.HISTORICAL_UNTRUSTED -> 3
                BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE -> throw IllegalArgumentException("premise origin")
            })
            writeVerification(premise.originVerification)
            writeProfile(premise.originVersions)
            writeRational(premise.value)
        }
    }

    private fun DataInputStream.readRecord(): StoredHistoryRecord {
        val id = UUID(readLong(), readLong())
        val representation = when (readUnsignedByte()) {
            1 -> ExactRepresentation.FRACTION
            2 -> ExactRepresentation.DECIMAL
            else -> throw IllegalArgumentException("representation")
        }
        val requirement = when (readUnsignedByte()) {
            1 -> VerificationRequirement.OPTIONAL
            2 -> VerificationRequirement.REQUIRED
            else -> throw IllegalArgumentException("verification requirement")
        }
        val verification = readVerification()
        val versions = readProfile()
        val expression = readText(HistoryCodec.MAX_EXPRESSION_BYTES)
        val value = readRational()
        val premiseCount = readUnsignedByte()
        require(
            premiseCount <= ExactBindingSnapshot.CAPACITY && premiseCount <= available() / MIN_PREMISE_BYTES
        )
        val premises = ArrayList<StoredPremise>(premiseCount)
        repeat(premiseCount) { premises.add(readPremise()) }
        return StoredHistoryRecord(
            id, expression, value, representation, requirement, verification, versions,
            Collections.unmodifiableList(premises),
        )
    }

    private fun DataInputStream.readPremise(): StoredPremise {
        val slot = when (val tag = readUnsignedByte()) {
            ANS_TAG -> BindingSlot.ANS
            MEM_TAG -> BindingSlot.MEM
            else -> requireNotNull(BindingSlot.fromSpelling(('A' + (tag - FIRST_VARIABLE_TAG)).toString()))
        }
        val originKind = when (readUnsignedByte()) {
            1 -> BindingOriginKind.ACCEPTED_RESULT
            2 -> BindingOriginKind.EXPLICIT_STORE_ACTION
            3 -> BindingOriginKind.HISTORICAL_UNTRUSTED
            else -> throw IllegalArgumentException("premise origin")
        }
        val originVerification = readVerification()
        val originVersions = readProfile()
        return StoredPremise(slot, readRational(), originKind, originVerification, originVersions)
    }

    private fun DataOutputStream.writeVerification(disposition: VerificationDisposition) {
        writeByte(when (disposition) {
            VerificationDisposition.VERIFIED_EXACT -> 1
            VerificationDisposition.NOT_CHECKED -> 2
            VerificationDisposition.VERIFIED_APPROXIMATE,
            VerificationDisposition.FAILED,
            VerificationDisposition.INCONCLUSIVE -> throw IllegalArgumentException("historical verification")
        })
    }

    private fun DataInputStream.readVerification(): VerificationDisposition = when (readUnsignedByte()) {
        1 -> VerificationDisposition.VERIFIED_EXACT
        2 -> VerificationDisposition.NOT_CHECKED
        else -> throw IllegalArgumentException("historical verification")
    }

    /** One tag stands for a whole version tuple, so a file cannot mix parts of two profiles. */
    private fun DataOutputStream.writeProfile(versions: ContractVersions) {
        writeByte(when (requireNotNull(ExactRequestProfile.of(versions))) {
            ExactRequestProfile.LITERAL -> 1
            ExactRequestProfile.BOUND -> 2
            ExactRequestProfile.LITERAL_LOCALIZED -> 3
            ExactRequestProfile.BOUND_LOCALIZED -> 4
        })
    }

    private fun DataInputStream.readProfile(): ContractVersions = when (readUnsignedByte()) {
        1 -> ContractVersions.CURRENT
        2 -> ContractVersions.BOUND
        3 -> ContractVersions.LITERAL_LOCALIZED
        4 -> ContractVersions.BOUND_LOCALIZED
        else -> throw UnknownProfileException()
    }

    private fun DataOutputStream.writeRational(value: Rational) {
        for (component in arrayOf(value.numerator, value.denominator)) {
            val encoded = component.toByteArray()
            require(encoded.size <= MAX_COMPONENT_BYTES)
            writeInt(encoded.size)
            write(encoded)
        }
    }

    private fun DataInputStream.readRational(): Rational {
        val numerator = readInteger()
        val denominator = readInteger()
        require(denominator.signum() > 0)
        val value = Rational.of(numerator, denominator)
        // Reject rather than repair a pair that is not in lowest terms.
        require(value.numerator == numerator && value.denominator == denominator)
        return value
    }

    private fun DataInputStream.readInteger(): BigInteger {
        val length = readInt()
        require(length in 1..MAX_COMPONENT_BYTES && length <= available())
        val encoded = ByteArray(length)
        readFully(encoded)
        val value = BigInteger(encoded)
        require(value.abs().bitLength() <= Rational.MAX_COMPONENT_BITS)
        // Each value has one encoding, so padded bytes are rejected.
        require(value.toByteArray().contentEquals(encoded))
        return value
    }

    /** Every rule that spans more than one field. Replay checks it again before using a record. */
    fun isValid(record: StoredHistoryRecord): Boolean {
        val profile = ExactRequestProfile.of(record.versions) ?: return false
        return HistoryCodec.validObservation(record) &&
            validExpression(record.expression, profile) &&
            record.premises.all(::validPremise) &&
            // Exactly the named values, once each and in canonical order: none missing, none extra.
            referencedSlots(record.expression) == record.premises.map { it.slot }
    }

    /** The same origin rules a live premise obeys; a zero baseline is never a stored value. */
    private fun validPremise(premise: StoredPremise): Boolean {
        if (ExactRequestProfile.of(premise.originVersions) == null) return false
        if (premise.originVerification != VerificationDisposition.VERIFIED_EXACT &&
            premise.originVerification != VerificationDisposition.NOT_CHECKED
        ) return false
        return when (premise.originKind) {
            BindingOriginKind.ACCEPTED_RESULT -> premise.slot == BindingSlot.ANS
            BindingOriginKind.EXPLICIT_STORE_ACTION -> premise.slot != BindingSlot.ANS
            BindingOriginKind.HISTORICAL_UNTRUSTED -> premise.originVersions.acceptsBindings &&
                premise.originVerification == VerificationDisposition.NOT_CHECKED
            BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE -> false
        }
    }

    /** Character and profile boundary only. Syntax stays the engine's responsibility on replay. */
    private fun validExpression(expression: String, profile: ExactRequestProfile): Boolean =
        expression.length in 1..ExpressionEdit.MAX_INPUT_UTF16_UNITS &&
            requestProfileFor(expression) == profile &&
            (profile.acceptsBindings || expression.any(::isDigit)) &&
            expression.all { isNameCharacter(it) || HistoryCodec.isLiteralCharacter(it) }

    /** The values [expression] names in canonical order, or null if any name is not one of them. */
    private fun referencedSlots(expression: String): List<BindingSlot>? {
        val named = EnumSet.noneOf(BindingSlot::class.java)
        var position = 0
        while (position < expression.length) {
            if (!isNameCharacter(expression[position]) || isDigit(expression[position])) {
                position++
                continue
            }
            val start = position
            while (position < expression.length && isNameCharacter(expression[position])) position++
            named.add(BindingSlot.fromSpelling(expression.substring(start, position)) ?: return null)
        }
        return named.toList()
    }

    /** Digits of either kind belong to a name run, so `Ans2` is an unknown name rather than Ans. */
    private fun isNameCharacter(character: Char): Boolean =
        character in 'A'..'Z' || character in 'a'..'z' || character == '_' || isDigit(character)

    private fun isDigit(character: Char): Boolean = character in '0'..'9' || character in '\u0660'..'\u0669'
}
