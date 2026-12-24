package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.math.BigInteger
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.UUID
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Saved-history schema 2 against files written here byte by byte, never by the codec under test.
 * A hostile file can carry a correct digest, so every malformed case below is sealed again.
 */
class ExactHistoryCodecTest {
    private fun bytes(write: DataOutputStream.() -> Unit): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { it.write() }
        return output.toByteArray()
    }

    private fun raw(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    private fun integer(content: ByteArray, length: Int = content.size) = bytes {
        writeInt(length)
        write(content)
    }

    /** By default Ans = 1/3, recorded as an accepted result of the first exact profile. */
    private fun wirePremise(
        slot: Int = 1,
        origin: Int = 1,
        verification: Int = 1,
        profile: Int = 1,
        numerator: ByteArray = integer(raw(1)),
        denominator: ByteArray = integer(raw(3)),
    ) = bytes {
        writeByte(slot)
        writeByte(origin)
        writeByte(verification)
        writeByte(profile)
        write(numerator)
        write(denominator)
    }

    /** By default Ans / (Arabic-Indic two) = 1/6, a fraction with an optional check that passed. */
    private fun wireRecord(
        idHigh: Long = 1,
        idLow: Long = 1,
        representation: Int = 1,
        requirement: Int = 1,
        verification: Int = 1,
        profile: Int = 4,
        expression: ByteArray = "Ans/\u0662".toByteArray(),
        expressionLength: Int = expression.size,
        numerator: ByteArray = integer(raw(1)),
        denominator: ByteArray = integer(raw(6)),
        premises: List<ByteArray> = listOf(wirePremise()),
        premiseCount: Int = premises.size,
    ) = bytes {
        writeLong(idHigh)
        writeLong(idLow)
        writeByte(representation)
        writeByte(requirement)
        writeByte(verification)
        writeByte(profile)
        writeInt(expressionLength)
        write(expression)
        write(numerator)
        write(denominator)
        writeByte(premiseCount)
        for (premise in premises) write(premise)
    }

    private fun wireBody(
        records: List<ByteArray> = listOf(wireRecord()),
        schema: Int = 2,
        layout: Int = 0x42563031,
        count: Int = records.size,
        trailing: ByteArray = raw(),
    ) = bytes {
        writeInt(0x53504348)
        writeInt(schema)
        writeInt(layout)
        writeInt(count)
        for (record in records) write(record)
        write(trailing)
    }

    private fun seal(body: ByteArray) = body + MessageDigest.getInstance("SHA-256").digest(body)

    private fun premise(
        slot: BindingSlot = BindingSlot.ANS,
        value: Rational = Rational.of(1, 3),
        kind: BindingOriginKind = BindingOriginKind.ACCEPTED_RESULT,
        verification: VerificationDisposition = VerificationDisposition.VERIFIED_EXACT,
        versions: ContractVersions = ContractVersions.CURRENT,
    ) = StoredPremise(slot, value, kind, verification, versions)

    private fun record(
        id: Long = 1,
        expression: String = "Ans/\u0662",
        value: Rational = Rational.of(1, 6),
        versions: ContractVersions = ContractVersions.BOUND_LOCALIZED,
        premises: List<StoredPremise> = listOf(premise()),
    ) = StoredHistoryRecord(
        UUID(1, id), expression, value, ExactRepresentation.FRACTION, VerificationRequirement.OPTIONAL,
        VerificationDisposition.VERIFIED_EXACT, versions, premises,
    )

    private fun loaded(file: ByteArray): List<StoredHistoryRecord> {
        val result = HistoryCodec.decode(file)
        val loaded = result as? HistoryDecodeResult.Loaded ?: throw AssertionError("$result")
        assertEquals(HistorySchema.EXACT_VALUES, loaded.schema)
        return loaded.records
    }

    private fun rejected(file: ByteArray, reason: HistoryDecodeError = HistoryDecodeError.CORRUPT, label: String = "") {
        assertEquals(label, HistoryDecodeResult.Rejected(reason), HistoryCodec.decode(file))
    }

    private fun rejectedRecord(record: ByteArray, reason: HistoryDecodeError = HistoryDecodeError.CORRUPT, label: String = "") =
        rejected(seal(wireBody(listOf(record))), reason, label)

    /** Rejects any change of field order, tag, integer format or trailer that keeps a round trip working. */
    @Test
    fun theFormatIsExactlyTheDocumentedBytes() {
        val expected = seal(wireBody())
        assertArrayEquals(expected, HistoryCodec.encode(listOf(record()), HistorySchema.EXACT_VALUES))
        val records = loaded(expected)
        assertEquals(listOf(record()), records)
        assertThrows(UnsupportedOperationException::class.java) { (records as MutableList<StoredHistoryRecord>).clear() }
        assertThrows(UnsupportedOperationException::class.java) {
            (records.single().premises as MutableList<StoredPremise>).clear()
        }
        assertTrue(loaded(seal(wireBody(emptyList()))).isEmpty())
    }

    /** Rejects tags taken from enum positions, and an origin tag that is read as another kind. */
    @Test
    fun recordsOfEveryProfileAndOriginKeepTheirOrderAndMeaning() {
        val file = seal(wireBody(listOf(
            wireRecord(idLow = 4, profile = 1, expression = "1/6".toByteArray(), premises = emptyList()),
            wireRecord(idLow = 3, profile = 3, expression = "1/\u0666".toByteArray(), premises = emptyList()),
            wireRecord(
                idLow = 2, profile = 2, expression = "Z*Mem+Ans-A".toByteArray(),
                premises = listOf(
                    wirePremise(slot = 1, origin = 3, verification = 2, profile = 4),
                    wirePremise(slot = 2, origin = 2, verification = 2, profile = 2),
                    wirePremise(slot = 3, origin = 2, verification = 1, profile = 3),
                    wirePremise(slot = 28, origin = 3, verification = 2, profile = 2),
                ),
            ),
            wireRecord(),
        )))
        val stored = BindingOriginKind.EXPLICIT_STORE_ACTION
        val saved = BindingOriginKind.HISTORICAL_UNTRUSTED
        val unchecked = VerificationDisposition.NOT_CHECKED
        assertEquals(
            listOf(
                record(4, "1/6", versions = ContractVersions.CURRENT, premises = emptyList()),
                record(3, "1/\u0666", versions = ContractVersions.LITERAL_LOCALIZED, premises = emptyList()),
                record(2, "Z*Mem+Ans-A", versions = ContractVersions.BOUND, premises = listOf(
                    premise(kind = saved, verification = unchecked, versions = ContractVersions.BOUND_LOCALIZED),
                    premise(BindingSlot.MEM, kind = stored, verification = unchecked, versions = ContractVersions.BOUND),
                    premise(BindingSlot.A, kind = stored, versions = ContractVersions.LITERAL_LOCALIZED),
                    premise(BindingSlot.Z, kind = saved, verification = unchecked, versions = ContractVersions.BOUND),
                )),
                record(1),
            ),
            loaded(file),
        )
        assertArrayEquals(file, HistoryCodec.encode(loaded(file), HistorySchema.EXACT_VALUES))
    }

    /** Rejects a ceiling that is guessed, unbounded, or too small for a history the app can create. */
    @Test
    fun ceilingsAreDerivedAndTheLargestHistoryFits() {
        // Record: 16 id, 4 tags, 4 + 12,288 expression, 2 * (4 + 1,025) value, 1 count,
        // 28 premises of 4 tags and 2 * (4 + 1,025). File: 16 header, 100 records, 32 digest.
        assertEquals(7_210_748, ExactHistoryCodec.MAX_FILE_BYTES)
        assertEquals(7_210_748, HistorySchema.EXACT_VALUES.maxFileBytes)
        assertTrue(ExactHistoryCodec.MAX_FILE_BYTES <= 20 * 1024 * 1024)
        assertEquals(1_745_844, HistorySchema.LITERAL.maxFileBytes)

        val top = BigInteger.ONE.shiftLeft(8192) - BigInteger.ONE
        val wide = Rational.of(top, top - BigInteger.ONE) // neighbours have no common factor
        val names = BindingSlot.entries.joinToString("+") { it.spelling }
        val expression = names + "\u2212".repeat(4096 - names.length)
        val premises = BindingSlot.entries.map { slot ->
            val kind = if (slot == BindingSlot.ANS) BindingOriginKind.ACCEPTED_RESULT else BindingOriginKind.EXPLICIT_STORE_ACTION
            premise(slot, wide, kind)
        }
        val records = (1L..100L).map { record(it, expression, wide, ContractVersions.BOUND, premises) }
        val file = HistoryCodec.encode(records, HistorySchema.EXACT_VALUES)
        // The 59 characters that spell the names take one byte each instead of three.
        assertEquals(7_198_948, file.size)
        assertEquals(records, loaded(file))
        assertThrows(IllegalArgumentException::class.java) {
            HistoryCodec.encode(records + record(101), HistorySchema.EXACT_VALUES)
        }
    }

    /** Rejects trusting a length or a count from the file before checking it. */
    @Test
    fun hostileLengthsAndCountsAreRejectedBeforeAllocation() {
        for (count in listOf(Int.MIN_VALUE, -1, 0, 2, 101, Int.MAX_VALUE)) {
            rejected(seal(wireBody(count = count)), label = "record count $count")
        }
        for (length in listOf(Int.MIN_VALUE, -1, 0, 5, 7, 12_289, Int.MAX_VALUE)) {
            rejectedRecord(wireRecord(expressionLength = length), label = "expression length $length")
        }
        for (length in listOf(Int.MIN_VALUE, -1, 0, 1_025, 1_026, Int.MAX_VALUE)) {
            val number = integer(raw(1), length)
            rejectedRecord(wireRecord(numerator = number), label = "numerator length $length")
            rejectedRecord(wireRecord(denominator = number), label = "denominator length $length")
            rejectedRecord(wireRecord(premises = listOf(wirePremise(numerator = number))), label = "premise $length")
        }
        for (count in listOf(0, 2, 29, 255)) {
            rejectedRecord(wireRecord(premiseCount = count), label = "premise count $count")
        }
        rejected(seal(wireBody(trailing = raw(0))))

        val header = ByteBuffer.allocate(ExactHistoryCodec.MAX_FILE_BYTES + 1).putInt(0x53504348).putInt(2).array()
        rejected(header, HistoryDecodeError.SIZE)
        rejected(header.copyOf(47), HistoryDecodeError.SIZE)
    }

    /** Rejects a digest that covers only part of the file, and a decoder that relies on the digest alone. */
    @Test
    fun damageIsDetectedAndEveryShorterFileFailsEvenWhenSealedAgain() {
        val body = wireBody()
        val file = seal(body)
        for (position in file.indices) {
            val damaged = file.copyOf().apply { this[position] = (this[position].toInt() xor 1).toByte() }
            assertTrue("byte $position", HistoryCodec.decode(damaged) is HistoryDecodeResult.Rejected)
        }
        for (length in body.indices) {
            val shorter = HistoryCodec.decode(seal(body.copyOf(length)))
            assertTrue("length $length", shorter is HistoryDecodeResult.Rejected)
        }
    }

    /** Rejects a reader that repairs a number instead of refusing the file. */
    @Test
    fun everyNumberHasExactlyOneAcceptedEncoding() {
        val tooWide = ByteArray(1_025).apply { this[0] = 1 } // 2^8192 needs 8,193 bits
        val broken = listOf(
            "padded numerator" to (integer(raw(0, 1)) to integer(raw(6))),
            "padded negative numerator" to (integer(raw(0xFF, 0xFF)) to integer(raw(6))),
            "padded denominator" to (integer(raw(1)) to integer(raw(0, 6))),
            "zero denominator" to (integer(raw(1)) to integer(raw(0))),
            "negative denominator" to (integer(raw(1)) to integer(raw(0xFA))),
            "not in lowest terms" to (integer(raw(2)) to integer(raw(12))),
            "zero over ten" to (integer(raw(0)) to integer(raw(10))),
            "numerator too wide" to (integer(tooWide) to integer(raw(1))),
            "denominator too wide" to (integer(raw(1)) to integer(tooWide)),
        )
        for ((label, pair) in broken) {
            val (numerator, denominator) = pair
            rejectedRecord(wireRecord(numerator = numerator, denominator = denominator), label = label)
            rejectedRecord(
                wireRecord(premises = listOf(wirePremise(numerator = numerator, denominator = denominator))),
                label = "premise: $label",
            )
        }
        fun value(numerator: ByteArray, denominator: ByteArray) =
            loaded(seal(wireBody(listOf(wireRecord(numerator = integer(numerator), denominator = integer(denominator))))))
                .single().value
        assertEquals(Rational.ZERO, value(raw(0), raw(1)))
        assertEquals(Rational.of(-1, 6), value(raw(0xFF), raw(6)))
        assertEquals(Rational.of(128), value(raw(0, 0x80), raw(1))) // the leading zero is the sign here
    }

    /** Rejects saving the whole bank, guessing a missing value, or replaying a name with another's value. */
    @Test
    fun premisesAreExactlyTheNamedValuesOnceEachInOrder() {
        val ans = wirePremise()
        val a = wirePremise(slot = 3, origin = 2)
        val both = "A+Ans".toByteArray()
        fun bound(expression: ByteArray, vararg premises: ByteArray) =
            wireRecord(profile = 2, expression = expression, premises = premises.toList())
        assertEquals(
            listOf(BindingSlot.ANS, BindingSlot.A),
            loaded(seal(wireBody(listOf(bound(both, ans, a))))).single().premises.map { it.slot },
        )
        val broken = mapOf(
            "none" to bound(both),
            "one missing" to bound(both, ans),
            "wrong order" to bound(both, a, ans),
            "repeated" to bound(both, ans, a, a),
            "one extra" to bound("Ans+1".toByteArray(), ans, a),
            "another name" to bound("B+Ans".toByteArray(), ans, a),
            "no name" to bound("1+1".toByteArray()),
            "unknown name" to bound("Ans2".toByteArray(), ans),
            "wrong case" to bound("ans".toByteArray(), ans),
            "literal with a value" to wireRecord(profile = 1, expression = "1+1".toByteArray(), premises = listOf(ans)),
            "unknown localized name" to wireRecord(expression = "Ans\u0662".toByteArray()),
        )
        for ((label, record) in broken) rejectedRecord(record, label = label)
        for (slot in listOf(0, 4, 29, 255)) {
            rejectedRecord(wireRecord(premises = listOf(wirePremise(slot = slot))), label = "slot $slot")
        }
        // The writer follows the same rules, so it cannot create a file that it would refuse.
        for (premises in listOf(emptyList<StoredPremise>(), listOf(premise(), premise()), listOf(premise(BindingSlot.MEM)))) {
            assertThrows(IllegalArgumentException::class.java) { ExactHistoryCodec.encode(listOf(record(premises = premises))) }
        }
    }

    /** Rejects an origin that no live value can have, above all a check claimed for a saved premise. */
    @Test
    fun impossiblePremiseOriginsAreRejected() {
        val broken = listOf(
            wirePremise(origin = 0),
            wirePremise(origin = 4), // the empty-memory zero is never written
            wirePremise(origin = 2), // nothing stores Ans by hand
            wirePremise(origin = 3, verification = 1, profile = 2),
            wirePremise(origin = 3, verification = 2, profile = 1),
            wirePremise(origin = 3, verification = 2, profile = 3),
            wirePremise(verification = 0),
            wirePremise(verification = 3),
        )
        for ((index, premise) in broken.withIndex()) {
            rejectedRecord(wireRecord(premises = listOf(premise)), label = "origin case $index")
        }
        // Only a calculation produces an accepted result, and only Ans holds one.
        rejectedRecord(wireRecord(
            profile = 2, expression = "A".toByteArray(), premises = listOf(wirePremise(slot = 3, origin = 1)),
        ))
        assertThrows(IllegalArgumentException::class.java) {
            ExactHistoryCodec.encode(listOf(record(
                expression = "Mem/\u0662",
                premises = listOf(premise(
                    BindingSlot.MEM, Rational.ZERO, BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE,
                    VerificationDisposition.NOT_CHECKED, ContractVersions.BOUND,
                )),
            )))
        }
    }

    /** Rejects guessing a profile, a layout or a schema that this build does not know. */
    @Test
    fun unknownVersionsAreReportedAndNeverGuessed() {
        for (tag in listOf(0, 5, 255)) {
            rejectedRecord(wireRecord(profile = tag), HistoryDecodeError.UNSUPPORTED_ENGINE)
            rejectedRecord(
                wireRecord(premises = listOf(wirePremise(profile = tag))), HistoryDecodeError.UNSUPPORTED_ENGINE,
            )
        }
        rejected(seal(wireBody(layout = 0x42563032)), HistoryDecodeError.UNSUPPORTED_SCHEMA)
        rejected(seal(wireBody(schema = 3)), HistoryDecodeError.UNSUPPORTED_SCHEMA)
        val older = HistoryCodec.encode(
            listOf(record(expression = "1/6", versions = ContractVersions.CURRENT, premises = emptyList())),
        )
        val relabelled = older.copyOf(older.size - 32).apply { this[7] = 2 }
        rejected(seal(relabelled), HistoryDecodeError.UNSUPPORTED_SCHEMA)
    }

    /** Rejects a tag that relabels an expression as another profile's. */
    @Test
    fun theProfileMustBeTheOneTheExpressionNeeds() {
        for (tag in 1..3) rejectedRecord(wireRecord(profile = tag), label = "tag $tag")
        rejectedRecord(wireRecord(profile = 4, expression = "Ans/2".toByteArray()))
        rejectedRecord(wireRecord(profile = 3, expression = "1/6".toByteArray(), premises = emptyList()))
    }

    /** Rejects storage as a way to put a character in the editor that typing could not calculate. */
    @Test
    fun hostileTextIsRejected() {
        for (character in "\u0000\u202D\u202E\u2066\u200F\u061C\u066B\u066C\u06F1\uFF11\u0967,=") {
            rejectedRecord(
                wireRecord(expression = "Ans/\u0662$character".toByteArray()),
                label = "U+%04X".format(character.code),
            )
        }
        val name = "Ans/".toByteArray()
        rejectedRecord(wireRecord(expression = name + raw(0xD9)), label = "cut sequence")
        rejectedRecord(wireRecord(expression = name + raw(0xC0, 0xB2)), label = "overlong 2")
        rejectedRecord(wireRecord(expression = name + raw(0xED, 0xA0, 0x80)), label = "lone surrogate")
        rejectedRecord(wireRecord(profile = 2, expression = "Ans".toByteArray() + ByteArray(4_094) { '+'.code.toByte() }))
    }

    /** Rejects an outcome the engine cannot produce, a missing identity, or one shared by two records. */
    @Test
    fun impossibleOutcomesAndIdentitiesAreRejected() {
        for (tag in listOf(0, 3, 255)) {
            rejectedRecord(wireRecord(representation = tag))
            rejectedRecord(wireRecord(requirement = tag))
            rejectedRecord(wireRecord(verification = tag))
        }
        rejectedRecord(wireRecord(representation = 2)) // 1/6 has no finite decimal
        rejectedRecord(wireRecord(requirement = 2, verification = 2)) // a required check that did not run
        rejectedRecord(wireRecord(idHigh = 0, idLow = 0))
        rejected(seal(wireBody(listOf(wireRecord(), wireRecord()))))
        assertThrows(IllegalArgumentException::class.java) { ExactHistoryCodec.encode(listOf(record(), record())) }
    }

    /** Rejects writing a named or localized calculation into the format that older versions read. */
    @Test
    fun schemaOneStillHoldsOnlyItsOriginalRecords() {
        val literal = record(expression = "1/6", versions = ContractVersions.CURRENT, premises = emptyList())
        val localized = record(expression = "1/\u0666", versions = ContractVersions.LITERAL_LOCALIZED, premises = emptyList())
        val named = record(expression = "Ans/2", versions = ContractVersions.BOUND)
        for (newer in listOf(record(), localized, named, literal.copy(premises = listOf(premise())))) {
            assertThrows(IllegalArgumentException::class.java) {
                HistoryCodec.encode(listOf(literal.copy(id = UUID(2, 2)), newer), HistorySchema.LITERAL)
            }
        }
        val older = HistoryCodec.encode(listOf(literal), HistorySchema.LITERAL)
        assertArrayEquals(HistoryCodec.encode(listOf(literal)), older)
        assertEquals(HistoryDecodeResult.Loaded(listOf(literal), HistorySchema.LITERAL), HistoryCodec.decode(older))
    }

    /** Counts must fail before a profile tag in an incomplete frame can be interpreted. */
    @Test
    fun impossibleCountsTakePrecedenceOverUnknownProfileTags() {
        val record = wireRecord(profile = 255, expression = "0".toByteArray(), premises = emptyList())
        assertEquals(36, record.size)
        rejected(seal(wireBody(listOf(record), count = 2)))
        rejectedRecord(record, HistoryDecodeError.UNSUPPORTED_ENGINE)

        val premise = wirePremise(profile = 255)
        assertEquals(14, premise.size)
        rejectedRecord(wireRecord(premises = listOf(premise), premiseCount = 2))
        rejectedRecord(wireRecord(premises = listOf(premise)), HistoryDecodeError.UNSUPPORTED_ENGINE)
    }

    /** Rejects an overestimated minimum that would drop the shortest valid records or premises. */
    @Test
    fun minimumFramesCanExactlyFillTheRemainingBytes() {
        val literal = wireRecord(
            profile = 1, expression = "0".toByteArray(), numerator = integer(raw(0)),
            denominator = integer(raw(1)), premises = emptyList(),
        )
        assertEquals(36, literal.size)
        assertEquals(Rational.ZERO, loaded(seal(wireBody(listOf(literal)))).single().value)

        val bound = wireRecord(
            profile = 2, expression = "A".toByteArray(), premises = listOf(wirePremise(slot = 3, origin = 2)),
        )
        assertEquals(36 + 14, bound.size)
        assertEquals(
            Rational.of(1, 3), loaded(seal(wireBody(listOf(bound)))).single().premises.single().value,
        )
    }

    /** Rejects trusting a typed premise merely because its slot and profile are valid. */
    @Test
    fun typedObservationsRejectNonExactPremiseDispositionsBeforeWireProcessing() {
        val observations = listOf(
            record(),
            record(
                expression = "Mem/\u0662",
                premises = listOf(premise(BindingSlot.MEM, kind = BindingOriginKind.EXPLICIT_STORE_ACTION)),
            ),
            record(
                premises = listOf(premise(
                    kind = BindingOriginKind.HISTORICAL_UNTRUSTED,
                    verification = VerificationDisposition.NOT_CHECKED,
                    versions = ContractVersions.BOUND_LOCALIZED,
                )),
            ),
        )
        for (observation in observations) {
            assertTrue(ExactHistoryCodec.isValid(observation))
            for (disposition in VerificationDisposition.entries) {
                val origin = observation.premises.single().copy(originVerification = disposition)
                val accepted = disposition == VerificationDisposition.NOT_CHECKED ||
                    (disposition == VerificationDisposition.VERIFIED_EXACT &&
                        origin.originKind != BindingOriginKind.HISTORICAL_UNTRUSTED)
                assertEquals(
                    "${origin.originKind} with $disposition", accepted,
                    ExactHistoryCodec.isValid(observation.copy(premises = listOf(origin))),
                )
            }
        }
    }
}
