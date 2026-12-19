package com.superpowercalculator.app

import com.superpowercalculator.app.ManifestContractTest.Companion.ANDROID_NAMESPACE
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.io.ByteArrayInputStream
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Enforces the P02 effective merged-manifest security allowlist.
 *
 * Unlike [ManifestContractTest], which validates `src/main/AndroidManifest.xml`,
 * this contract validates the merged manifest produced by the Android manifest
 * merger so that dependency-contributed permissions, components, and build-type
 * flags (`debuggable`, `testOnly`) cannot drift silently.
 */
object EffectiveManifestSecurityContract {
    private const val EXPECTED_PACKAGE = "com.superpowercalculator.app"
    private const val EXPECTED_MIN_SDK = "24"
    private const val EXPECTED_TARGET_SDK = "35"

    private const val ALLOWED_INTERNAL_PERMISSION =
        "com.superpowercalculator.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
    private const val EXPECTED_APP_COMPONENT_FACTORY = "androidx.core.app.CoreComponentFactory"

    private const val EXPECTED_MAIN_ACTIVITY = "com.superpowercalculator.app.MainActivity"
    private const val EXPECTED_STARTUP_PROVIDER = "androidx.startup.InitializationProvider"
    private const val EXPECTED_STARTUP_AUTHORITY = "com.superpowercalculator.app.androidx-startup"
    private const val EXPECTED_PROFILE_RECEIVER = "androidx.profileinstaller.ProfileInstallReceiver"
    private const val EXPECTED_PROFILE_PERMISSION = "android.permission.DUMP"

    private val ALLOWED_STARTUP_INITIALIZERS = mapOf(
        "androidx.emoji2.text.EmojiCompatInitializer" to "androidx.startup",
        "androidx.lifecycle.ProcessLifecycleInitializer" to "androidx.startup",
        "androidx.profileinstaller.ProfileInstallerInitializer" to "androidx.startup",
    )

    private val ALLOWED_PROFILE_RECEIVER_ACTIONS = setOf(
        "androidx.profileinstaller.action.INSTALL_PROFILE",
        "androidx.profileinstaller.action.SKIP_FILE",
        "androidx.profileinstaller.action.SAVE_PROFILE",
        "androidx.profileinstaller.action.BENCHMARK_OPERATION",
    )

    fun parseXmlFile(file: File): Document =
        createHardenedDocumentBuilder().parse(file)

    fun parseXmlString(xml: String): Document =
        createHardenedDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))

    fun validate(manifest: Document, expectedDebuggable: Boolean): List<String> {
        val violations = mutableListOf<String>()

        val root = manifest.documentElement
        if (root.tagName != "manifest") {
            violations += "Root element must be <manifest>, found <${root.tagName}>"
            return violations
        }
        if (root.getAttribute("package") != EXPECTED_PACKAGE) {
            violations += "Unexpected package '${root.getAttribute("package")}', expected '$EXPECTED_PACKAGE'"
        }

        validateSdkVersions(manifest, violations)
        validatePermissions(manifest, violations)

        val applications = manifest.elements("application")
        if (applications.size != 1) {
            violations += "Expected exactly 1 <application> element, found ${applications.size}"
            return violations
        }
        val application = applications.single()
        validateApplicationAttributes(application, expectedDebuggable, violations)
        validateActivities(application, violations)
        validateForbiddenComponents(application, violations)
        validateProviders(application, violations)
        validateReceivers(application, violations)

        return violations
    }

    fun assertValid(manifest: Document, expectedDebuggable: Boolean) {
        val violations = validate(manifest, expectedDebuggable)
        if (violations.isNotEmpty()) {
            throw AssertionError(
                "Effective manifest security contract failed (${violations.size} violation(s)):\n" +
                    violations.joinToString(separator = "\n") { " - $it" },
            )
        }
    }

    private fun validateSdkVersions(manifest: Document, violations: MutableList<String>) {
        val usesSdk = manifest.elements("uses-sdk")
        if (usesSdk.size != 1) {
            violations += "Expected exactly 1 <uses-sdk>, found ${usesSdk.size}"
            return
        }
        val sdk = usesSdk.single()
        if (sdk.androidAttr("minSdkVersion") != EXPECTED_MIN_SDK) {
            violations += "Expected minSdkVersion=$EXPECTED_MIN_SDK, found ${sdk.androidAttr("minSdkVersion")}"
        }
        if (sdk.androidAttr("targetSdkVersion") != EXPECTED_TARGET_SDK) {
            violations += "Expected targetSdkVersion=$EXPECTED_TARGET_SDK, found ${sdk.androidAttr("targetSdkVersion")}"
        }
    }

    private fun validatePermissions(manifest: Document, violations: MutableList<String>) {
        for (forbiddenTag in listOf("uses-permission-sdk-23", "uses-permission-sdk-m", "permission-group", "permission-tree")) {
            val found = manifest.elements(forbiddenTag)
            if (found.isNotEmpty()) {
                violations += "Forbidden <$forbiddenTag> element(s) present: ${found.size}"
            }
        }

        val declared = manifest.elements("permission")
        val expectedDeclared = listOf(ALLOWED_INTERNAL_PERMISSION to "signature")
        val actualDeclared = declared.map { it.androidAttr("name") to it.androidAttr("protectionLevel") }
        if (actualDeclared != expectedDeclared) {
            violations += "Declared <permission> set mismatch: actual=$actualDeclared, allowed=$expectedDeclared"
        }

        val requested = manifest.elements("uses-permission").map { it.androidAttr("name") }
        val expectedRequested = listOf(ALLOWED_INTERNAL_PERMISSION)
        if (requested != expectedRequested) {
            violations += "Requested <uses-permission> set mismatch: actual=$requested, allowed=$expectedRequested"
        }
    }

    private fun validateApplicationAttributes(
        application: Element,
        expectedDebuggable: Boolean,
        violations: MutableList<String>,
    ) {
        checkAttr(application, "allowBackup", "false", violations)
        checkAttr(application, "usesCleartextTraffic", "false", violations)
        checkAttr(application, "dataExtractionRules", "@xml/data_extraction_rules", violations)
        checkAttr(application, "fullBackupContent", "@xml/backup_rules", violations)
        checkAttr(application, "supportsRtl", "true", violations)
        checkAttr(application, "label", "@string/app_name", violations)
        checkAttr(application, "theme", "@style/Theme.SuperPowerCalculator", violations)
        checkAttr(application, "appComponentFactory", EXPECTED_APP_COMPONENT_FACTORY, violations)

        val networkSecurityConfig = application.androidAttr("networkSecurityConfig")
        if (networkSecurityConfig != null) {
            violations += "Unexpected android:networkSecurityConfig='$networkSecurityConfig'"
        }

        val testOnly = application.androidAttr("testOnly")
        if (testOnly != null && testOnly != "false") {
            violations += "Manifest must not be testOnly (found android:testOnly='$testOnly')"
        }

        val debuggable = application.androidAttr("debuggable")
        if (expectedDebuggable) {
            if (debuggable != "true") {
                violations += "Expected debug manifest android:debuggable='true', found '$debuggable'"
            }
        } else {
            if (debuggable != null && debuggable != "false") {
                violations += "Release manifest must not be debuggable (found android:debuggable='$debuggable')"
            }
        }
    }

    private fun validateActivities(application: Element, violations: MutableList<String>) {
        val activities = application.childElements("activity")
        if (activities.size != 1) {
            violations += "Expected exactly 1 <activity>, found ${activities.map { it.androidAttr("name") }}"
            return
        }
        val main = activities.single()
        checkAttr(main, "name", EXPECTED_MAIN_ACTIVITY, violations)
        checkAttr(main, "exported", "true", violations)
        if (main.androidAttr("permission") != null) {
            violations += "Launcher activity should not require a custom permission"
        }

        val filters = main.childElements("intent-filter")
        if (filters.size != 1) {
            violations += "MainActivity must declare exactly 1 <intent-filter>, found ${filters.size}"
            return
        }
        val filter = filters.single()
        val actions = filter.childElements("action").map { it.androidAttr("name") }
        val categories = filter.childElements("category").map { it.androidAttr("name") }
        val dataNodes = filter.childElements("data")
        if (actions != listOf("android.intent.action.MAIN")) {
            violations += "Unexpected MainActivity actions: $actions"
        }
        if (categories != listOf("android.intent.category.LAUNCHER")) {
            violations += "Unexpected MainActivity categories: $categories"
        }
        if (dataNodes.isNotEmpty()) {
            violations += "MainActivity must not declare deep-link <data> elements (found ${dataNodes.size})"
        }
    }

    private fun validateForbiddenComponents(application: Element, violations: MutableList<String>) {
        for (tag in listOf("activity-alias", "service")) {
            val found = application.childElements(tag)
            if (found.isNotEmpty()) {
                violations += "Unexpected <$tag> component(s): ${found.map { it.androidAttr("name") }}"
            }
        }
    }

    private fun validateProviders(application: Element, violations: MutableList<String>) {
        val providers = application.childElements("provider")
        if (providers.size != 1) {
            violations += "Expected exactly 1 <provider>, found ${providers.map { it.androidAttr("name") }}"
            return
        }
        val startup = providers.single()
        checkAttr(startup, "name", EXPECTED_STARTUP_PROVIDER, violations)
        checkAttr(startup, "authorities", EXPECTED_STARTUP_AUTHORITY, violations)
        checkAttr(startup, "exported", "false", violations)

        val grantUri = startup.androidAttr("grantUriPermissions")
        if (grantUri != null && grantUri != "false") {
            violations += "InitializationProvider must not grant URI permissions (found '$grantUri')"
        }
        if (startup.childElements("grant-uri-permission").isNotEmpty() ||
            startup.childElements("path-permission").isNotEmpty()
        ) {
            violations += "InitializationProvider must not declare URI/path permission grants"
        }

        val metaData = startup.childElements("meta-data").associate {
            (it.androidAttr("name") ?: "") to (it.androidAttr("value") ?: "")
        }
        if (metaData != ALLOWED_STARTUP_INITIALIZERS) {
            violations += "InitializationProvider initializers mismatch: actual=$metaData, allowed=$ALLOWED_STARTUP_INITIALIZERS"
        }
    }

    private fun validateReceivers(application: Element, violations: MutableList<String>) {
        val receivers = application.childElements("receiver")
        if (receivers.size != 1) {
            violations += "Expected exactly 1 <receiver>, found ${receivers.map { it.androidAttr("name") }}"
            return
        }
        val profileReceiver = receivers.single()
        checkAttr(profileReceiver, "name", EXPECTED_PROFILE_RECEIVER, violations)
        checkAttr(profileReceiver, "exported", "true", violations)
        checkAttr(profileReceiver, "enabled", "true", violations)
        checkAttr(profileReceiver, "directBootAware", "false", violations)
        checkAttr(profileReceiver, "permission", EXPECTED_PROFILE_PERMISSION, violations)

        val filters = profileReceiver.childElements("intent-filter")
        val actions = mutableSetOf<String>()
        for (filter in filters) {
            if (filter.childElements("data").isNotEmpty()) {
                violations += "ProfileInstallReceiver must not declare <data> elements"
            }
            for (action in filter.childElements("action")) {
                val actionName = action.androidAttr("name")
                if (actionName == null || !actions.add(actionName)) {
                    violations += "Invalid or duplicate ProfileInstallReceiver action '$actionName'"
                }
            }
        }
        if (actions != ALLOWED_PROFILE_RECEIVER_ACTIONS) {
            violations += "ProfileInstallReceiver actions mismatch: actual=$actions, allowed=$ALLOWED_PROFILE_RECEIVER_ACTIONS"
        }
    }

    private fun checkAttr(element: Element, attr: String, expected: String, violations: MutableList<String>) {
        val actual = element.androidAttr(attr)
        if (actual != expected) {
            violations += "<${element.tagName}> android:$attr mismatch: expected='$expected', actual='$actual'"
        }
    }

    private fun Document.elements(tagName: String): List<Element> = getElementsByTagName(tagName).toElementList()

    private fun Element.childElements(tagName: String): List<Element> {
        val result = mutableListOf<Element>()
        val children = childNodes
        for (index in 0 until children.length) {
            val node = children.item(index)
            if (node is Element && node.tagName == tagName) {
                result += node
            }
        }
        return result
    }

    private fun NodeList.toElementList(): List<Element> {
        val result = mutableListOf<Element>()
        for (index in 0 until length) {
            val node = item(index)
            if (node is Element) {
                result += node
            }
        }
        return result
    }

    private fun Element.androidAttr(name: String): String? =
        if (hasAttributeNS(ANDROID_NAMESPACE, name)) getAttributeNS(ANDROID_NAMESPACE, name) else null

    private fun createHardenedDocumentBuilder() =
        DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isXIncludeAware = false
            isExpandEntityReferences = false
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
        }.newDocumentBuilder()
}
