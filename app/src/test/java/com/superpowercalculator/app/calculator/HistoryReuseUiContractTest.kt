package com.superpowercalculator.app.calculator

import com.superpowercalculator.app.R
import com.superpowercalculator.math.contracts.BindingOrigin
import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactBinding
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationScope
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the history screens say and which session action each of their controls reaches. */
class HistoryReuseUiContractTest {
    private val source = "src/main/java/com/superpowercalculator/app/calculator"

    private fun storage(
        mode: HistoryPersistenceMode = HistoryPersistenceMode.ENABLED,
        schema: HistorySchema? = null,
        work: HistoryPersistenceWork? = null,
        operationFailed: Boolean = false,
    ) = HistoryPersistenceUi(mode = mode, work = work, operationFailed = operationFailed, schema = schema)

    /** The body of one function, from its name to the next declaration at the same depth. */
    private fun function(file: String, name: String, end: String): String {
        val text = File("$source/$file").readText()
        val start = text.indexOf("fun $name(")
        assertTrue("$file has no $name", start >= 0)
        return text.substring(start, text.indexOf(end, start).also { assertTrue(it > start) })
    }

    /** Rejects promising to save a calculation that the enabled file cannot hold. */
    @Test
    fun theEditorSaysWhatWillHappenToThisDraft() {
        val exact = listOf(
            storage(schema = HistorySchema.EXACT_VALUES),
            storage(schema = HistorySchema.EXACT_VALUES, work = HistoryPersistenceWork.SAVE),
        )
        val older = listOf(
            storage(schema = HistorySchema.LITERAL),
            storage(schema = HistorySchema.LITERAL, work = HistoryPersistenceWork.SAVE),
        )
        val unavailable = listOf(
            storage(HistoryPersistenceMode.DISABLED),
            storage(HistoryPersistenceMode.UNLOADED),
            storage(HistoryPersistenceMode.BLOCKED),
            storage(schema = HistorySchema.EXACT_VALUES, operationFailed = true),
        ) + HistoryPersistenceWork.entries.filter { it != HistoryPersistenceWork.SAVE }.map {
            storage(schema = HistorySchema.EXACT_VALUES, work = it)
        }
        for (named in listOf(ExactRequestProfile.BOUND, ExactRequestProfile.BOUND_LOCALIZED)) {
            for (eligible in exact) {
                assertEquals(R.string.calc_bound_saved, CalculatorUiText.draftSavingRes(named, eligible))
            }
            for (unsaved in older + unavailable) {
                assertEquals(R.string.calc_bound_session_only, CalculatorUiText.draftSavingRes(named, unsaved))
            }
        }
        val localized = ExactRequestProfile.LITERAL_LOCALIZED
        for (legacy in older) {
            assertEquals(R.string.calc_localized_not_saved, CalculatorUiText.draftSavingRes(localized, legacy))
        }
        for (unsaved in unavailable) {
            assertEquals(R.string.calc_localized_session_only, CalculatorUiText.draftSavingRes(localized, unsaved))
        }
        for (eligible in exact) assertNull(CalculatorUiText.draftSavingRes(localized, eligible))
        for (any in exact + older + unavailable) {
            assertNull(CalculatorUiText.draftSavingRes(ExactRequestProfile.LITERAL, any))
        }
    }

    /** Rejects describing a value from a file as checked, or as merely unchecked in this session. */
    @Test
    fun aValueFromAFileIsNamedAsSuch() {
        fun value(kind: BindingOriginKind, checked: Boolean) = CapturedValue(
            ExactBinding(
                BindingSlot.MEM, Rational.of(2),
                BindingOrigin(
                    kind, "earlier", ContractVersions.BOUND,
                    if (checked) VerificationDisposition.VERIFIED_EXACT else VerificationDisposition.NOT_CHECKED,
                    if (checked) VerificationScope.FULL_EXPRESSION_WITH_BINDINGS else VerificationScope.NONE,
                ),
            ),
            "2",
        )
        assertEquals(
            listOf(R.string.calc_origin_saved_history, R.string.calc_ans_origin_checked, R.string.calc_ans_origin_unchecked),
            listOf(
                value(BindingOriginKind.HISTORICAL_UNTRUSTED, checked = false),
                value(BindingOriginKind.EXPLICIT_STORE_ACTION, checked = true),
                value(BindingOriginKind.EXPLICIT_STORE_ACTION, checked = false),
            ).map(CalculatorUiText::valueOriginRes),
        )
    }

    /** Rejects offering the upgrade when it is unnecessary, impossible or already running. */
    @Test
    fun onlyAnIdleOlderHistoryOffersTheUpgrade() {
        assertTrue(storage(schema = HistorySchema.LITERAL).canUpgrade)
        for (other in listOf(
            storage(HistoryPersistenceMode.UNLOADED),
            storage(HistoryPersistenceMode.DISABLED),
            storage(HistoryPersistenceMode.BLOCKED),
            storage(schema = HistorySchema.EXACT_VALUES),
            storage(schema = HistorySchema.LITERAL, work = HistoryPersistenceWork.SAVE),
            storage(schema = HistorySchema.LITERAL, operationFailed = true),
        )) assertFalse(other.canUpgrade)
    }

    /** Rejects a control that is missing from one history, or wired to the other action. */
    @Test
    fun bothHistoriesOfferRecallAndEditAndEachReachesItsOwnAction() {
        val screen = File("$source/CalculatorScreen.kt").readText()
        for (call in listOf(
            "onRecall(entry.id, HistoryReuse.REPLAY)", "onRecall(entry.id, HistoryReuse.EDIT)",
            "onReuse(HistoryReuse.REPLAY)", "onReuse(HistoryReuse.EDIT)",
        )) assertEquals(call, 2, screen.split(call).size)

        val session = function("CalculatorViewModel.kt", "onRecallHistory", "\n    }\n")
        assertTrue("HistoryReuse.REPLAY -> controller.onRecallHistory(id)" in session)
        assertTrue("HistoryReuse.EDIT -> controller.onEditHistory(id)" in session)
        val saved = function("CalculatorViewModel.kt", "onRecallSavedHistory", "\n    }\n")
        assertTrue("persistence.recall(id, expected) ?: return false" in saved)
        assertTrue("HistoryReuse.REPLAY -> controller.onRecallStoredHistory(record)" in saved)
        assertTrue("HistoryReuse.EDIT -> controller.onEditStoredHistory(record)" in saved)
    }

    /** Rejects a one-tap rewrite of the saved file, and an opt-in without its disclosure. */
    @Test
    fun changingTheSavedFormatIsDisclosedAndConfirmed() {
        val controls = function("CalculatorScreen.kt", "HistoryStorageControls", "\n}\n")
        assertFalse("onAction(HistoryPersistenceAction.UPGRADE" in controls)
        val steps = listOf(
            "R.string.calc_saved_enable_scope", "onAction(HistoryPersistenceAction.ENABLE, storage)",
            "R.string.calc_saved_upgrade_scope", "confirmation = HistoryPersistenceAction.UPGRADE",
            "R.string.calc_saved_confirm_upgrade", "onAction(action, storage)",
        ).map(controls::indexOf)
        assertTrue("$steps", steps.all { it >= 0 } && steps == steps.sorted())
    }
}
