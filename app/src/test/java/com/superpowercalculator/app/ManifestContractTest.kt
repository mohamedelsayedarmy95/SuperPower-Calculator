package com.superpowercalculator.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ManifestContractTest {
    private val manifest: Document = parseXml("src/main/AndroidManifest.xml")

    @Test
    fun manifestDeclaresNoPermissions() {
        val forbiddenTags = listOf(
            "uses-permission",
            "uses-permission-sdk-23",
            "uses-permission-sdk-m",
            "permission",
            "permission-group",
            "permission-tree",
        )
        for (tag in forbiddenTags) {
            assertEquals("Manifest must not declare <$tag>", 0, manifest.getElementsByTagName(tag).length)
        }
    }

    @Test
    fun onlyMainActivityIsAnExportedLauncherComponent() {
        assertEquals("manifest", manifest.documentElement.tagName)
        assertEquals(1, manifest.getElementsByTagName("application").length)
        assertEquals(1, manifest.getElementsByTagName("activity").length)

        for (tag in listOf("activity-alias", "service", "receiver", "provider")) {
            assertEquals("Manifest must not declare <$tag>", 0, manifest.getElementsByTagName(tag).length)
        }

        val activity = manifest.getElementsByTagName("activity").item(0) as Element
        val activityName = activity.androidAttribute("name")
        assertNotNull(activityName)
        assertEquals(".MainActivity", activityName)
        assertEquals("true", activity.androidAttribute("exported"))
        assertEquals("com.superpowercalculator.app.MainActivity", resolveClassName(activityName!!))

        val filters = activity.getElementsByTagName("intent-filter")
        assertEquals(1, filters.length)
        val actions = activity.getElementsByTagName("action")
        assertEquals(1, actions.length)
        assertEquals("android.intent.action.MAIN", (actions.item(0) as Element).androidAttribute("name"))
        val categories = activity.getElementsByTagName("category")
        assertEquals(1, categories.length)
        assertEquals("android.intent.category.LAUNCHER", (categories.item(0) as Element).androidAttribute("name"))
        assertEquals("Launcher activity must not declare deep-link data", 0, activity.getElementsByTagName("data").length)
    }

    @Test
    fun applicationUsesConservativePlatformDefaults() {
        assertEquals(1, manifest.getElementsByTagName("application").length)
        val application = manifest.getElementsByTagName("application").item(0) as Element
        assertEquals("false", application.androidAttribute("allowBackup"))
        assertEquals("@xml/data_extraction_rules", application.androidAttribute("dataExtractionRules"))
        assertEquals("@xml/backup_rules", application.androidAttribute("fullBackupContent"))
        assertEquals("false", application.androidAttribute("usesCleartextTraffic"))
        assertEquals("true", application.androidAttribute("supportsRtl"))
        assertEquals("@string/app_name", application.androidAttribute("label"))
        assertEquals("@style/Theme.SuperPowerCalculator", application.androidAttribute("theme"))
        assertNull(application.androidAttribute("networkSecurityConfig"))
        assertNull(application.androidAttribute("debuggable"))
    }

    private fun resolveClassName(name: String): String =
        if (name.startsWith(".")) BuildConfig.APPLICATION_ID + name else name

    private fun Element.androidAttribute(name: String): String? =
        if (hasAttributeNS(ANDROID_NAMESPACE, name)) getAttributeNS(ANDROID_NAMESPACE, name) else null

    companion object {
        const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"

        fun parseXml(path: String): Document {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                isXIncludeAware = false
                isExpandEntityReferences = false
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            }
            return factory.newDocumentBuilder().parse(File(path))
        }
    }
}
