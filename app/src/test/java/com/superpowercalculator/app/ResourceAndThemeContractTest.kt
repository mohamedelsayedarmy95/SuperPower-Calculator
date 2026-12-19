package com.superpowercalculator.app

import com.superpowercalculator.app.ManifestContractTest.Companion.ANDROID_NAMESPACE
import com.superpowercalculator.app.ManifestContractTest.Companion.parseXml
import com.superpowercalculator.app.ui.theme.FoundationPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ResourceAndThemeContractTest {
    @Test
    fun stringsDefineTruthfulFoundationCopy() {
        val strings = parseStringResources("src/main/res/values/strings.xml")
        assertEquals(
            mapOf(
                "app_name" to "SuperPower Calculator",
                "foundation_status_label" to "Android foundation",
                "foundation_status_body" to
                    "This first native build verifies the build, launch, and screen foundation only. " +
                    "Calculator features are not implemented yet.",
            ),
            strings,
        )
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
    }

    @Test
    fun launchWindowBackgroundMatchesComposePalette() {
        val lightWindowColor = parseWindowBackgroundColor("src/main/res/values/colors.xml")
        val darkWindowColor = parseWindowBackgroundColor("src/main/res/values-night/colors.xml")
        assertEquals(FoundationPalette.LIGHT_BACKGROUND and RGB_MASK, lightWindowColor)
        assertEquals(FoundationPalette.DARK_BACKGROUND and RGB_MASK, darkWindowColor)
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
