package com.superpowercalculator.app

import com.superpowercalculator.app.ManifestContractTest.Companion.ANDROID_NAMESPACE
import com.superpowercalculator.app.ManifestContractTest.Companion.parseXml
import com.superpowercalculator.app.ui.theme.FoundationPalette
import com.superpowercalculator.app.calculator.AnnouncementKind
import com.superpowercalculator.app.calculator.CalculatorUiText
import com.superpowercalculator.app.calculator.ExactEngineAdapter
import com.superpowercalculator.app.calculator.MemoryStatus
import com.superpowercalculator.app.calculator.MessageKey
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.designsystem.InstrumentPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ResourceAndThemeContractTest {
    @Test
    fun stringsDefineTruthfulCalculatorCopyWithEnglishArabicParity() {
        val enStrings = parseStringResources("src/main/res/values/strings.xml")
        val arStrings = parseStringResources("src/main/res/values-ar/strings.xml")

        assertEquals("SuperPower Calculator", enStrings["app_name"])
        assertEquals("حاسبة سوبر باور", arStrings["app_name"])
        assertEquals("Android foundation", enStrings["foundation_status_label"])
        assertEquals(
            "This first native build verifies the build, launch, and screen foundation only. " +
                "Calculator features are not implemented yet.",
            enStrings["foundation_status_body"],
        )

        // Exact key parity between English and Arabic string and plural tables.
        assertEquals("EN and AR string resource keys must match exactly", enStrings.keys, arStrings.keys)

        val enPlurals = parsePluralResources("src/main/res/values/strings.xml")
        val arPlurals = parsePluralResources("src/main/res/values-ar/strings.xml")
        assertEquals("EN and AR plural resource keys must match exactly", enPlurals.keys, arPlurals.keys)
        assertTrue("Expected at least 4 plural resources", enPlurals.size >= 4)

        val placeholderRegex = Regex("%[0-9]+\\$[ds]")
        for ((key, enValue) in enStrings) {
            val arValue = requireNotNull(arStrings[key])
            assertTrue("English string $key must not be blank", enValue.isNotBlank())
            assertTrue("Arabic string $key must not be blank", arValue.isNotBlank())
            assertEquals(
                "Placeholder mismatch for resource $key",
                placeholderRegex.findAll(enValue).map { it.value }.sorted().toList(),
                placeholderRegex.findAll(arValue).map { it.value }.sorted().toList(),
            )
            // No raw invisible bidi override characters baked into XML resources.
            assertFalse("Unexpected bidi override in EN $key", containsBidiOverride(enValue))
            assertFalse("Unexpected bidi override in AR $key", containsBidiOverride(arValue))
        }

        val expectedArabicQuantities = setOf("zero", "one", "two", "few", "many", "other")
        for ((key, enForms) in enPlurals) {
            val arForms = requireNotNull(arPlurals[key])
            assertEquals("EN plural $key must cover one/other", setOf("one", "other"), enForms.keys)
            assertEquals("AR plural $key must cover all 6 Arabic quantities", expectedArabicQuantities, arForms.keys)
            val expectedPlaceholders = placeholderRegex.findAll(requireNotNull(enForms["other"])).map { it.value }.sorted().toList()
            for ((qty, text) in enForms + arForms) {
                assertTrue("Plural $key/$qty must not be blank", text.isNotBlank())
                assertEquals(
                    "Placeholder mismatch in plural $key/$qty",
                    expectedPlaceholders,
                    placeholderRegex.findAll(text).map { it.value }.sorted().toList(),
                )
                assertFalse("Unexpected bidi override in plural $key/$qty", containsBidiOverride(text))
            }
        }
    }

    @Test
    fun boundDiagnosticMappingsResolveToApprovedEnglishAndArabicResourceText() {
        data class Expected(
            val code: DiagnosticCode,
            val key: MessageKey,
            val resourceId: Int,
            val resourceName: String,
            val english: String,
            val arabic: String,
        )

        // Independent, fixed expectations from the approved bound-diagnostic contract.
        // Do not derive the expected strings from the resources being tested.
        val expected = listOf(
            Expected(
                DiagnosticCode.SEM_UNKNOWN_NAME, MessageKey.SEM_UNKNOWN_NAME,
                R.string.diag_sem_unknown_name, "diag_sem_unknown_name",
                "This name is not supported.",
                "هذا الاسم غير مدعوم.",
            ),
            Expected(
                DiagnosticCode.SEM_MISSING_BINDING, MessageKey.SEM_MISSING_BINDING,
                R.string.diag_sem_missing_binding, "diag_sem_missing_binding",
                "This value has not been set.",
                "لم تُعيَّن قيمة لهذا الاسم.",
            ),
            Expected(
                DiagnosticCode.SEM_BINDING_REFERENCE_REQUIRED, MessageKey.SEM_BINDING_REFERENCE_REQUIRED,
                R.string.diag_sem_binding_reference_required, "diag_sem_binding_reference_required",
                "This calculation requires a named value.",
                "تتطلب هذه العملية قيمة ذات اسم.",
            ),
            Expected(
                DiagnosticCode.TRACE_BINDING_UNAVAILABLE, MessageKey.TRACE_BINDING_UNAVAILABLE,
                R.string.diag_trace_binding_unavailable, "diag_trace_binding_unavailable",
                "Solution steps for named values are not available yet.",
                "خطوات الحل للقيم ذات الأسماء غير متاحة بعد.",
            ),
            Expected(
                DiagnosticCode.TRACE_BINDING_UNSUPPORTED, MessageKey.TRACE_BINDING_UNSUPPORTED,
                R.string.diag_trace_binding_unsupported, "diag_trace_binding_unsupported",
                "Required solution steps for named values are not supported yet.",
                "خطوات الحل المطلوبة للقيم ذات الأسماء غير مدعومة بعد.",
            ),
        )
        val english = parseStringResources("src/main/res/values/strings.xml")
        val arabic = parseStringResources("src/main/res/values-ar/strings.xml")
        for (entry in expected) {
            val key = ExactEngineAdapter.mapDiagnosticCode(entry.code)
            assertEquals(entry.code.name, entry.key, key)
            assertEquals(entry.code.name, entry.resourceId, CalculatorUiText.messageRes(key))
            assertEquals("EN ${entry.resourceName}", entry.english, english[entry.resourceName])
            assertEquals("AR ${entry.resourceName}", entry.arabic, arabic[entry.resourceName])
        }
    }

    @Test
    fun everyMemoryStatusHasItsOwnAnnouncementAndApprovedText() {
        data class Expected(
            val status: MemoryStatus,
            val announcement: AnnouncementKind,
            val resourceId: Int,
            val resourceName: String,
            val english: String,
            val arabic: String,
        )

        val expected = listOf(
            Expected(
                MemoryStatus.MEMORY_STORED, AnnouncementKind.MEMORY_STORED,
                R.string.calc_memory_stored, "calc_memory_stored",
                "Result stored in memory.", "خُزّنت النتيجة في الذاكرة.",
            ),
            Expected(
                MemoryStatus.MEMORY_UPDATED, AnnouncementKind.MEMORY_UPDATED,
                R.string.calc_memory_updated, "calc_memory_updated",
                "Memory updated.", "حُدّثت الذاكرة.",
            ),
            Expected(
                MemoryStatus.MEMORY_CLEARED, AnnouncementKind.MEMORY_CLEARED,
                R.string.calc_memory_cleared, "calc_memory_cleared",
                "Memory cleared.", "مُسحت الذاكرة.",
            ),
            Expected(
                MemoryStatus.VARIABLE_STORED, AnnouncementKind.VARIABLE_STORED,
                R.string.calc_variable_stored, "calc_variable_stored",
                "Result stored in %1\$s.", "خُزّنت النتيجة في %1\$s.",
            ),
            Expected(
                MemoryStatus.VARIABLE_CLEARED, AnnouncementKind.VARIABLE_CLEARED,
                R.string.calc_variable_cleared, "calc_variable_cleared",
                "%1\$s cleared.", "مُسحت قيمة %1\$s.",
            ),
            Expected(
                MemoryStatus.FAILED, AnnouncementKind.MEMORY_FAILED,
                R.string.calc_memory_failed, "calc_memory_failed",
                "%1\$s was not changed.", "لم تتغير قيمة %1\$s.",
            ),
            Expected(
                MemoryStatus.CANCELLED, AnnouncementKind.CANCELLED,
                R.string.calc_memory_action_cancelled, "calc_memory_action_cancelled",
                "Memory update cancelled. Memory and the result are unchanged.",
                "أُلغي تحديث الذاكرة. لم تتغير الذاكرة ولا النتيجة.",
            ),
            Expected(
                MemoryStatus.BUSY, AnnouncementKind.BUSY,
                R.string.calc_memory_action_busy, "calc_memory_action_busy",
                "Calculator is busy. Memory was not changed. Try again shortly.",
                "الحاسبة مشغولة. لم تتغير الذاكرة. حاول مجددًا بعد قليل.",
            ),
        )
        assertEquals(MemoryStatus.entries, expected.map { it.status })
        val english = parseStringResources("src/main/res/values/strings.xml")
        val arabic = parseStringResources("src/main/res/values-ar/strings.xml")
        for (entry in expected) {
            assertEquals(entry.status.name, entry.announcement, entry.status.announcement)
            assertEquals(entry.status.name, entry.resourceId, CalculatorUiText.memoryStatusRes(entry.status))
            assertEquals("EN ${entry.resourceName}", entry.english, english[entry.resourceName])
            assertEquals("AR ${entry.resourceName}", entry.arabic, arabic[entry.resourceName])
        }
    }

    @Test
    fun memoryFailureReasonsNeverBlameTheExpressionOrDenyTheVisibleResult() {
        val replaced = mapOf(
            MessageKey.VERIFY_REQUIRED_INCOMPLETE to R.string.calc_memory_check_incomplete,
            MessageKey.VERIFY_MISMATCH to R.string.calc_memory_check_mismatch,
            MessageKey.LIMIT_DEADLINE to R.string.calc_memory_timed_out,
        )
        for (key in MessageKey.entries) {
            assertEquals(key.name, replaced[key] ?: CalculatorUiText.messageRes(key), CalculatorUiText.memoryFailureRes(key))
        }
        val english = parseStringResources("src/main/res/values/strings.xml")
        val arabic = parseStringResources("src/main/res/values-ar/strings.xml")
        assertEquals("The required independent check could not finish.", english["calc_memory_check_incomplete"])
        assertEquals("لم يكتمل التحقق المستقل المطلوب.", arabic["calc_memory_check_incomplete"])
        assertEquals("Internal checks disagreed.", english["calc_memory_check_mismatch"])
        assertEquals("تعارضت عمليات التحقق الداخلية.", arabic["calc_memory_check_mismatch"])
        assertEquals("The update timed out.", english["calc_memory_timed_out"])
        assertEquals("انتهت مهلة تحديث الذاكرة.", arabic["calc_memory_timed_out"])
    }

    @Test
    fun memoryAndVariableCopyStatesAvailabilityAndSessionScopeTruthfully() {
        val english = parseStringResources("src/main/res/values/strings.xml")
        val arabic = parseStringResources("src/main/res/values-ar/strings.xml")
        assertEquals("Memory is empty.", english["calc_mem_unavailable"])
        assertEquals("الذاكرة فارغة.", arabic["calc_mem_unavailable"])
        assertEquals("%1\$s has not been set.", english["calc_variable_unavailable"])
        assertEquals("لم تُعيَّن قيمة للمتغير %1\$s.", arabic["calc_variable_unavailable"])
        assertEquals("Memory actions need a current result.", english["calc_memory_needs_result"])
        assertEquals("تتطلب إجراءات الذاكرة نتيجة حالية.", arabic["calc_memory_needs_result"])
        assertEquals("Updating memory…", english["calc_memory_action_running"])
        assertEquals("جارٍ تحديث الذاكرة…", arabic["calc_memory_action_running"])
        assertEquals("Variables A to Z", english["calc_open_variables"])
        assertEquals("المتغيرات من A إلى Z", arabic["calc_open_variables"])
        assertEquals(
            "Memory, variables and calculations that use named values stay in this session only; " +
                "they are not saved to disk.",
            english["calc_bound_session_only"],
        )
        assertEquals(
            "تبقى الذاكرة والمتغيرات والحسابات التي تستخدم القيم ذات الأسماء في هذه الجلسة فقط ولا تُحفظ على القرص.",
            arabic["calc_bound_session_only"],
        )
        // The earlier rules text said that memory and variables did not exist yet.
        assertFalse("not available yet" in requireNotNull(english["rules_ans_body"]))
        assertFalse("غير متاحة بعد" in requireNotNull(arabic["rules_ans_body"]))
        assertTrue("A name that has not been set is not zero." in requireNotNull(english["rules_ans_body"]))
        assertTrue("الاسم الذي لم تُعيَّن له قيمة لا يساوي صفرًا." in requireNotNull(arabic["rules_ans_body"]))
    }

    @Test
    fun boundCheckScopeUsesLocalizedQuantitiesWithoutClaimingEarlierDerivation() {
        val en = "src/main/res/values/strings.xml"
        val ar = "src/main/res/values-ar/strings.xml"
        val key = "check_details_scope_bound"
        assertFalse(key in parseStringResources(en))
        assertFalse(key in parseStringResources(ar))
        assertEquals(
            mapOf(
                "one" to "Current expression relative to captured values (%1\$d check)",
                "other" to "Current expression relative to captured values (%1\$d checks)",
            ),
            parsePluralResources(en)[key],
        )
        assertEquals(
            mapOf(
                "zero" to "التعبير الحالي بالنسبة إلى القيم الملتقطة (عدد الفحوص: %1\$d)",
                "one" to "التعبير الحالي بالنسبة إلى القيم الملتقطة (فحص واحد: %1\$d)",
                "two" to "التعبير الحالي بالنسبة إلى القيم الملتقطة (فحصان: %1\$d)",
                "few" to "التعبير الحالي بالنسبة إلى القيم الملتقطة (%1\$d فحوص)",
                "many" to "التعبير الحالي بالنسبة إلى القيم الملتقطة (%1\$d فحصًا)",
                "other" to "التعبير الحالي بالنسبة إلى القيم الملتقطة (%1\$d فحص)",
            ),
            parsePluralResources(ar)[key],
        )
    }

    @Test
    fun savedExpressionRecallAndSessionReplayHaveDistinctTruthfulLabels() {
        val en = parseStringResources("src/main/res/values/strings.xml")
        val ar = parseStringResources("src/main/res/values-ar/strings.xml")
        assertEquals("Recall saved expression for fresh calculation", en["calc_history_recall"])
        assertEquals("Recall for fresh calculation", en["calc_history_replay"])
        assertEquals("استدعِ التعبير المحفوظ لإعادة الحساب", ar["calc_history_recall"])
        assertEquals("استدعِ لإعادة الحساب", ar["calc_history_replay"])
        assertFalse(en["calc_history_recall"] == en["calc_history_replay"])
        assertFalse(ar["calc_history_recall"] == ar["calc_history_replay"])
    }

    /** Rejects an edit label that could be read as a recall, or as changing the past calculation. */
    @Test
    fun editingAPastCalculationIsLabelledAsANewCalculation() {
        val en = parseStringResources("src/main/res/values/strings.xml")
        val ar = parseStringResources("src/main/res/values-ar/strings.xml")
        assertEquals("Edit as a new calculation", en["calc_history_edit"])
        assertEquals("Edit saved expression as a new calculation", en["calc_saved_edit"])
        assertEquals("عدّله كعملية حسابية جديدة", ar["calc_history_edit"])
        assertEquals("عدّل التعبير المحفوظ كعملية حسابية جديدة", ar["calc_saved_edit"])
        val labels = listOf("calc_history_edit", "calc_saved_edit", "calc_history_recall", "calc_history_replay")
        for (strings in listOf(en, ar)) assertEquals(labels.size, labels.map { strings[it] }.toSet().size)
        assertTrue("Edit opens a new draft and leaves the original calculation unchanged." in en.getValue("calc_history_scope"))
        assertTrue("Select Calculate for a new result." in en.getValue("calc_history_scope"))
        assertTrue("اختر «احسب» للحصول على نتيجة جديدة." in ar.getValue("calc_history_scope"))
        for (key in listOf("calc_history_reuse_values", "calc_saved_reuse_values")) {
            assertTrue(key, "Edit uses the current values of Ans, Mem and variables." in en.getValue(key))
            assertTrue(key, en.getValue(key).startsWith("Recall restores"))
            assertTrue(key, ar.getValue(key).startsWith("يعيد الاستدعاء"))
        }
    }

    /** Rejects copy that omits what is stored, what stops working, or that saved values are unproved. */
    @Test
    fun savedHistoryCopyDisclosesStoredValuesIncompatibilityAndUnverifiedOrigins() {
        val en = parseStringResources("src/main/res/values/strings.xml")
        val ar = parseStringResources("src/main/res/values-ar/strings.xml")
        val enable = en.getValue("calc_saved_enable_scope")
        assertTrue("the exact value of any Ans, Mem or variable it used" in enable)
        assertTrue("Older versions of this app cannot read this history." in enable)
        val upgrade = en.getValue("calc_saved_upgrade_scope")
        assertTrue("Upgrading keeps every saved calculation" in upgrade)
        assertTrue("also stores the exact values that later calculations use" in upgrade)
        assertTrue("Older versions of this app will not be able to read it." in upgrade)
        assertEquals(
            "Upgrade the saved history file now? Every saved calculation is kept. This cannot be undone.",
            en["calc_saved_confirm_upgrade"],
        )
        assertEquals(
            "هل تريد ترقية ملف السجل المحفوظ الآن؟ ستبقى كل العمليات المحفوظة. لا يمكن التراجع عن ذلك.",
            ar["calc_saved_confirm_upgrade"],
        )
        assertEquals("Read from saved history. Its origin is not verified.", en["calc_origin_saved_history"])
        assertEquals("قُرئت من السجل المحفوظ. لم يُتحقق من مصدرها.", ar["calc_origin_saved_history"])
        assertEquals("Arithmetic checked · Saved values not verified · Details", en["calc_saved_premises_checked_details"])
    }

    /** Rejects input rules that still refuse the digits, or that promise separators the parser refuses. */
    @Test
    fun digitGuidanceMatchesTheAcceptedInput() {
        for (path in listOf("src/main/res/values/strings.xml", "src/main/res/values-ar/strings.xml")) {
            val strings = parseStringResources(path)
            for (key in listOf("calc_digit_guidance", "diag_lex_unsupported_char", "rules_numbers_body")) {
                val text = strings.getValue(key)
                assertTrue("$path $key", "0–9" in text && '\u0660' in text && '\u0669' in text)
            }
        }
        val rules = parseStringResources("src/main/res/values/strings.xml").getValue("rules_numbers_body")
        assertTrue("One number may mix both kinds of digit. Results always use 0–9." in rules)
        assertTrue("Arabic decimal and thousands separators, Persian digits" in rules)
        assertTrue(rules.endsWith("are not supported in this version."))
    }

    @Test
    fun manifestResourceReferencesResolve() {
        val manifest = parseXml("src/main/AndroidManifest.xml")
        val application = manifest.getElementsByTagName("application").item(0) as Element
        val label = application.getAttributeNS(ANDROID_NAMESPACE, "label")
        val theme = application.getAttributeNS(ANDROID_NAMESPACE, "theme")

        val stringNames = parseStringResources("src/main/res/values/strings.xml").keys
        assertTrue(label.startsWith("@string/"))
        assertTrue("Missing label resource $label", label.removePrefix("@string/") in stringNames)

        assertEquals("@style/Theme.SuperPowerCalculator", theme)
        val styleName = "Theme.SuperPowerCalculator"
        assertTrue(styleName in parseStyleNames("src/main/res/values/themes.xml"))
        assertTrue(styleName in parseStyleNames("src/main/res/values-night/themes.xml"))

        val backupRules = application.getAttributeNS(ANDROID_NAMESPACE, "fullBackupContent")
        val extractionRules = application.getAttributeNS(ANDROID_NAMESPACE, "dataExtractionRules")
        assertEquals("@xml/backup_rules", backupRules)
        assertEquals("@xml/data_extraction_rules", extractionRules)
        assertTrue(java.io.File("src/main/res/xml/backup_rules.xml").isFile)
        assertTrue(java.io.File("src/main/res/xml/data_extraction_rules.xml").isFile)

        val icon = application.getAttributeNS(ANDROID_NAMESPACE, "icon")
        val roundIcon = application.getAttributeNS(ANDROID_NAMESPACE, "roundIcon")
        assertEquals("@mipmap/ic_launcher", icon)
        assertEquals("@mipmap/ic_launcher_round", roundIcon)
        assertTrue(java.io.File("src/main/res/mipmap-anydpi-v26/ic_launcher.xml").isFile)
        assertTrue(java.io.File("src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml").isFile)
    }

    @Test
    fun launchWindowBackgroundMatchesInstrumentCanvasPalette() {
        val lightWindowColor = parseWindowBackgroundColor("src/main/res/values/colors.xml")
        val darkWindowColor = parseWindowBackgroundColor("src/main/res/values-night/colors.xml")
        assertEquals(InstrumentPalette.LIGHT_CANVAS and RGB_MASK, lightWindowColor)
        assertEquals(InstrumentPalette.DARK_CANVAS and RGB_MASK, darkWindowColor)
    }

    @Test
    fun legacyBackupRulesExcludeEveryBackupDomain() {
        val document = parseXml("src/main/res/xml/backup_rules.xml")
        assertEquals("full-backup-content", document.documentElement.tagName)
        assertNoBackupIncludesOrPartialExclusions(document.documentElement)
    }

    @Test
    fun dataExtractionRulesExcludeEveryBackupDomain() {
        val document = parseXml("src/main/res/xml/data_extraction_rules.xml")
        assertEquals("data-extraction-rules", document.documentElement.tagName)

        for (sectionName in listOf("cloud-backup", "device-transfer")) {
            val sections = document.getElementsByTagName(sectionName)
            assertEquals("Expected one $sectionName section", 1, sections.length)
            assertNoBackupIncludesOrPartialExclusions(sections.item(0) as Element)
        }
    }

    private fun assertNoBackupIncludesOrPartialExclusions(section: Element) {
        val sectionName = section.tagName
        assertEquals("Backup includes must not be declared in $sectionName", 0, section.getElementsByTagName("include").length)

        val expectedDomains = setOf(
            "root", "file", "database", "sharedpref", "external",
            "device_root", "device_file", "device_database", "device_sharedpref",
        )
        val excludes = section.getElementsByTagName("exclude")
        val excludedDomains = mutableSetOf<String>()
        for (index in 0 until excludes.length) {
            val exclude = excludes.item(index) as Element
            assertEquals(
                "Every backup exclusion in $sectionName must cover its full domain",
                ".",
                exclude.getAttribute("path"),
            )
            assertTrue(
                "Duplicate exclusion in $sectionName",
                excludedDomains.add(exclude.getAttribute("domain")),
            )
        }
        assertEquals("Unexpected exclusion coverage in $sectionName", expectedDomains, excludedDomains)
    }

    @Test
    fun lightThemeTextPairsMeetWcagAaContrast() {
        assertContrast(FoundationPalette.LIGHT_ON_BACKGROUND, FoundationPalette.LIGHT_BACKGROUND)
        assertContrast(FoundationPalette.LIGHT_ON_SURFACE, FoundationPalette.LIGHT_SURFACE)
        assertContrast(FoundationPalette.LIGHT_ON_SURFACE_VARIANT, FoundationPalette.LIGHT_SURFACE)
        assertContrast(FoundationPalette.LIGHT_PRIMARY, FoundationPalette.LIGHT_SURFACE)
        assertContrast(FoundationPalette.LIGHT_ON_PRIMARY, FoundationPalette.LIGHT_PRIMARY)
    }

    @Test
    fun darkThemeTextPairsMeetWcagAaContrast() {
        assertContrast(FoundationPalette.DARK_ON_BACKGROUND, FoundationPalette.DARK_BACKGROUND)
        assertContrast(FoundationPalette.DARK_ON_SURFACE, FoundationPalette.DARK_SURFACE)
        assertContrast(FoundationPalette.DARK_ON_SURFACE_VARIANT, FoundationPalette.DARK_SURFACE)
        assertContrast(FoundationPalette.DARK_PRIMARY, FoundationPalette.DARK_SURFACE)
        assertContrast(FoundationPalette.DARK_ON_PRIMARY, FoundationPalette.DARK_PRIMARY)
    }

    private fun containsBidiOverride(text: String): Boolean =
        text.any { ch ->
            ch in '\u202A'..'\u202E' || ch in '\u2066'..'\u2069' || ch == '\u200E' || ch == '\u200F' || ch == '\u061C'
        }

    private fun assertContrast(foreground: Long, background: Long) {
        assertEquals("Foreground must be opaque", OPAQUE_ALPHA, foreground and OPAQUE_ALPHA)
        assertEquals("Background must be opaque", OPAQUE_ALPHA, background and OPAQUE_ALPHA)
        val ratio = contrastRatio(foreground, background)
        assertTrue(
            "Expected WCAG AA contrast >= $MINIMUM_TEXT_CONTRAST but was $ratio " +
                "for #${foreground.toString(16)} on #${background.toString(16)}",
            ratio >= MINIMUM_TEXT_CONTRAST,
        )
    }

    private fun contrastRatio(foreground: Long, background: Long): Double {
        val foregroundLuminance = relativeLuminance(foreground)
        val backgroundLuminance = relativeLuminance(background)
        return (max(foregroundLuminance, backgroundLuminance) + 0.05) /
            (min(foregroundLuminance, backgroundLuminance) + 0.05)
    }

    private fun relativeLuminance(argb: Long): Double {
        fun linearChannel(shift: Int): Double {
            val srgb = ((argb shr shift) and 0xFFL) / 255.0
            return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearChannel(16) + 0.7152 * linearChannel(8) + 0.0722 * linearChannel(0)
    }

    private fun parseStringResources(path: String): Map<String, String> {
        val document = parseXml(path)
        val nodes = document.getElementsByTagName("string")
        val resources = mutableMapOf<String, String>()
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            val name = element.getAttribute("name")
            assertTrue("Duplicate string resource $name", resources.put(name, element.textContent) == null)
        }
        return resources
    }

    private fun parsePluralResources(path: String): Map<String, Map<String, String>> {
        val document = parseXml(path)
        val nodes = document.getElementsByTagName("plurals")
        val result = mutableMapOf<String, Map<String, String>>()
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            val name = element.getAttribute("name")
            val items = element.getElementsByTagName("item")
            val forms = mutableMapOf<String, String>()
            for (i in 0 until items.length) {
                val item = items.item(i) as Element
                val qty = item.getAttribute("quantity")
                assertTrue("Duplicate plural quantity $name/$qty", forms.put(qty, item.textContent) == null)
            }
            assertTrue("Duplicate plural resource $name", result.put(name, forms) == null)
        }
        return result
    }

    private fun parseStyleNames(path: String): Set<String> {
        val nodes = parseXml(path).getElementsByTagName("style")
        val names = mutableSetOf<String>()
        for (index in 0 until nodes.length) {
            names += (nodes.item(index) as Element).getAttribute("name")
        }
        return names
    }

    private fun parseWindowBackgroundColor(path: String): Long {
        val nodes = parseXml(path).getElementsByTagName("color")
        var value: String? = null
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            if (element.getAttribute("name") == "window_background") {
                value = element.textContent.trim()
            }
        }
        assertNotNull("window_background color missing in $path", value)
        val hex = value!!.removePrefix("#")
        assertEquals("Expected 6-digit RGB color in $path", 6, hex.length)
        return hex.toLong(16)
    }

    companion object {
        private const val OPAQUE_ALPHA = 0xFF000000L
        private const val RGB_MASK = 0xFFFFFFL
        private const val MINIMUM_TEXT_CONTRAST = 4.5
    }
}
