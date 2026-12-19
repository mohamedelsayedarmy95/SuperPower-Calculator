package com.superpowercalculator.app

import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MergedManifestSecurityContractTest {
    @Test
    fun mergedDebugManifestMatchesAllowlistAndIsDebuggable() {
        val file = resolveManifestFile(
            propertyName = "superpower.mergedDebugManifest",
            fallbackRelativePath = "build/intermediates/packaged_manifests/debug/processDebugManifestForPackage/AndroidManifest.xml",
        )
        assertTrue("Expected merged debug manifest at ${file.absolutePath}", file.isFile)
        val document = EffectiveManifestSecurityContract.parseXmlFile(file)
        EffectiveManifestSecurityContract.assertValid(document, expectedDebuggable = true)
    }

    @Test
    fun mergedReleaseManifestMatchesAllowlistAndIsNotDebuggable() {
        val file = resolveManifestFile(
            propertyName = "superpower.mergedReleaseManifest",
            fallbackRelativePath = "build/intermediates/packaged_manifests/release/processReleaseManifestForPackage/AndroidManifest.xml",
        )
        assertTrue("Expected merged release manifest at ${file.absolutePath}", file.isFile)
        val document = EffectiveManifestSecurityContract.parseXmlFile(file)
        EffectiveManifestSecurityContract.assertValid(document, expectedDebuggable = false)
    }

    @Test
    fun rejectsUnexpectedInternetPermissionFixture() {
        val xml = validReleaseManifestFixture().replace(
            "<application",
            """<uses-permission android:name="android.permission.INTERNET" />
    <application""",
        )
        val document = EffectiveManifestSecurityContract.parseXmlString(xml)
        val violations = EffectiveManifestSecurityContract.validate(document, expectedDebuggable = false)
        assertTrue(
            "Expected INTERNET permission to be rejected, got: $violations",
            violations.any { "INTERNET" in it },
        )
        val error = assertThrows(AssertionError::class.java) {
            EffectiveManifestSecurityContract.assertValid(document, expectedDebuggable = false)
        }
        assertTrue(
            "Expected AssertionError message to cite INTERNET, got: ${error.message}",
            error.message?.contains("INTERNET") == true,
        )
    }

    @Test
    fun rejectsDangerousPermissionFixture() {
        val xml = validReleaseManifestFixture().replace(
            "<application",
            """<uses-permission android:name="android.permission.CAMERA" />
    <application""",
        )
        val violations = EffectiveManifestSecurityContract.validate(
            EffectiveManifestSecurityContract.parseXmlString(xml),
            expectedDebuggable = false,
        )
        assertTrue(
            "Expected CAMERA permission to be rejected, got: $violations",
            violations.any { "CAMERA" in it },
        )
    }

    /** PA-08: Android treats the two SDK-qualified spellings as permission declarations. */
    @Test
    fun rejectsBothSdkQualifiedPermissionTags() {
        for (tag in listOf("uses-permission-sdk-23", "uses-permission-sdk-m")) {
            val xml = validReleaseManifestFixture().replace(
                "<application",
                """<$tag android:name="android.permission.CAMERA" />
    <application""",
            )
            val violations = EffectiveManifestSecurityContract.validate(
                EffectiveManifestSecurityContract.parseXmlString(xml),
                expectedDebuggable = false,
            )
            assertTrue("Expected <$tag> to be rejected, got: $violations", violations.any { "<$tag>" in it })
        }
    }

    @Test
    fun rejectsWeakenedCustomPermissionProtectionLevelFixture() {
        val xml = validReleaseManifestFixture().replace(
            """android:protectionLevel="signature"""",
            """android:protectionLevel="normal"""",
        )
        val violations = EffectiveManifestSecurityContract.validate(
            EffectiveManifestSecurityContract.parseXmlString(xml),
            expectedDebuggable = false,
        )
        assertTrue(
            "Expected weakened protectionLevel to be rejected, got: $violations",
            violations.any { "Declared <permission>" in it && "normal" in it },
        )
    }

    @Test
    fun rejectsUnprotectedExportedReceiverFixture() {
        val xml = validReleaseManifestFixture().replace(
            """android:permission="android.permission.DUMP"""",
            "",
        )
        val violations = EffectiveManifestSecurityContract.validate(
            EffectiveManifestSecurityContract.parseXmlString(xml),
            expectedDebuggable = false,
        )
        assertTrue(
            "Expected receiver without android.permission.DUMP to be rejected, got: $violations",
            violations.any { "android:permission mismatch" in it },
        )
    }

    @Test
    fun rejectsUnexpectedExportedServiceFixture() {
        val xml = validReleaseManifestFixture().replace(
            "</application>",
            """    <service android:name=".UnexpectedService" android:exported="true" />
    </application>""",
        )
        val violations = EffectiveManifestSecurityContract.validate(
            EffectiveManifestSecurityContract.parseXmlString(xml),
            expectedDebuggable = false,
        )
        assertTrue(
            "Expected unexpected <service> to be rejected, got: $violations",
            violations.any { "Unexpected <service>" in it },
        )
    }

    @Test
    fun rejectsExportedOrUriGrantingStartupProviderFixture() {
        val xml = validReleaseManifestFixture().replace(
            """android:authorities="com.superpowercalculator.app.androidx-startup"
            android:exported="false"""",
            """android:authorities="com.superpowercalculator.app.androidx-startup"
            android:exported="true"
            android:grantUriPermissions="true"""",
        )
        val violations = EffectiveManifestSecurityContract.validate(
            EffectiveManifestSecurityContract.parseXmlString(xml),
            expectedDebuggable = false,
        )
        assertTrue(
            "Expected exported provider violation, got: $violations",
            violations.any { "<provider> android:exported mismatch" in it },
        )
        assertTrue(
            "Expected grantUriPermissions violation, got: $violations",
            violations.any { "grant URI permissions" in it },
        )
    }

    @Test
    fun rejectsDebuggableOrTestOnlyReleaseManifestFixture() {
        val xml = validReleaseManifestFixture().replace(
            """android:allowBackup="false"""",
            """android:allowBackup="false"
        android:debuggable="true"
        android:testOnly="true"""",
        )
        val violations = EffectiveManifestSecurityContract.validate(
            EffectiveManifestSecurityContract.parseXmlString(xml),
            expectedDebuggable = false,
        )
        assertTrue(
            "Expected debuggable release manifest violation, got: $violations",
            violations.any { "Release manifest must not be debuggable" in it },
        )
        assertTrue(
            "Expected testOnly manifest violation, got: $violations",
            violations.any { "must not be testOnly" in it },
        )
    }

    @Test
    fun rejectsEnabledBackupCleartextTrafficAndDeepLinkFixture() {
        val xml = validReleaseManifestFixture()
            .replace("""android:allowBackup="false"""", """android:allowBackup="true"""")
            .replace("""android:usesCleartextTraffic="false"""", """android:usesCleartextTraffic="true"""")
            .replace(
                """<category android:name="android.intent.category.LAUNCHER" />""",
                """<category android:name="android.intent.category.LAUNCHER" />
                <data android:scheme="https" />""",
            )
        val violations = EffectiveManifestSecurityContract.validate(
            EffectiveManifestSecurityContract.parseXmlString(xml),
            expectedDebuggable = false,
        )
        assertTrue("Expected allowBackup violation, got: $violations", violations.any { "allowBackup" in it })
        assertTrue("Expected cleartext violation, got: $violations", violations.any { "usesCleartextTraffic" in it })
        assertTrue("Expected deep-link violation, got: $violations", violations.any { "deep-link" in it })
    }

    private fun resolveManifestFile(propertyName: String, fallbackRelativePath: String): File {
        val configured = System.getProperty(propertyName)
        return if (!configured.isNullOrBlank()) File(configured) else File(fallbackRelativePath)
    }

    private fun validReleaseManifestFixture(): String =
        """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.superpowercalculator.app"
    android:versionCode="1"
    android:versionName="0.1.0">
    <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="35" />
    <permission
        android:name="com.superpowercalculator.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
        android:protectionLevel="signature" />
    <uses-permission android:name="com.superpowercalculator.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" />
    <application
        android:allowBackup="false"
        android:appComponentFactory="androidx.core.app.CoreComponentFactory"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:extractNativeLibs="false"
        android:fullBackupContent="@xml/backup_rules"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.SuperPowerCalculator"
        android:usesCleartextTraffic="false">
        <activity
            android:name="com.superpowercalculator.app.MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        <provider
            android:name="androidx.startup.InitializationProvider"
            android:authorities="com.superpowercalculator.app.androidx-startup"
            android:exported="false">
            <meta-data android:name="androidx.emoji2.text.EmojiCompatInitializer" android:value="androidx.startup" />
            <meta-data android:name="androidx.lifecycle.ProcessLifecycleInitializer" android:value="androidx.startup" />
            <meta-data android:name="androidx.profileinstaller.ProfileInstallerInitializer" android:value="androidx.startup" />
        </provider>
        <receiver
            android:name="androidx.profileinstaller.ProfileInstallReceiver"
            android:directBootAware="false"
            android:enabled="true"
            android:exported="true"
            android:permission="android.permission.DUMP">
            <intent-filter><action android:name="androidx.profileinstaller.action.INSTALL_PROFILE" /></intent-filter>
            <intent-filter><action android:name="androidx.profileinstaller.action.SKIP_FILE" /></intent-filter>
            <intent-filter><action android:name="androidx.profileinstaller.action.SAVE_PROFILE" /></intent-filter>
            <intent-filter><action android:name="androidx.profileinstaller.action.BENCHMARK_OPERATION" /></intent-filter>
        </receiver>
    </application>
</manifest>
"""
}
