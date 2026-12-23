package com.superpowercalculator.app.branding

import com.superpowercalculator.app.ManifestContractTest.Companion.ANDROID_NAMESPACE
import com.superpowercalculator.app.ManifestContractTest.Companion.parseXml
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.security.MessageDigest

/**
 * Structural resource, manifest-security, localization, and canonical asset integrity
 * contract tests for the SuperPower Calculator brand identity (falsification matrix B-17..B-20).
 */
class BrandingResourceContractTest {
    @Test
    fun b17_manifestPreservesAllSecurityAttributesAlongsideLauncherIcons() {
        val manifest = parseXml("src/main/AndroidManifest.xml")
        assertEquals(0, manifest.getElementsByTagName("uses-permission").length)
        assertEquals(0, manifest.getElementsByTagName("uses-permission-sdk-23").length)

        val application = manifest.getElementsByTagName("application").item(0) as Element
        assertEquals("false", application.getAttributeNS(ANDROID_NAMESPACE, "allowBackup"))
        assertEquals("false", application.getAttributeNS(ANDROID_NAMESPACE, "usesCleartextTraffic"))
        assertEquals("true", application.getAttributeNS(ANDROID_NAMESPACE, "supportsRtl"))
        assertEquals("@xml/backup_rules", application.getAttributeNS(ANDROID_NAMESPACE, "fullBackupContent"))
        assertEquals("@xml/data_extraction_rules", application.getAttributeNS(ANDROID_NAMESPACE, "dataExtractionRules"))
        assertEquals("@style/Theme.SuperPowerCalculator", application.getAttributeNS(ANDROID_NAMESPACE, "theme"))
        assertEquals("@string/app_name", application.getAttributeNS(ANDROID_NAMESPACE, "label"))
        assertEquals("@mipmap/ic_launcher", application.getAttributeNS(ANDROID_NAMESPACE, "icon"))
        assertEquals("@mipmap/ic_launcher_round", application.getAttributeNS(ANDROID_NAMESPACE, "roundIcon"))

        val activities = manifest.getElementsByTagName("activity")
        assertEquals("Single MainActivity architecture must be preserved", 1, activities.length)
        val mainActivity = activities.item(0) as Element
        assertEquals(".MainActivity", mainActivity.getAttributeNS(ANDROID_NAMESPACE, "name"))
        assertEquals("true", mainActivity.getAttributeNS(ANDROID_NAMESPACE, "exported"))
    }

    @Test
    fun b18_launcherAdaptiveMonochromeAndSplashResourcesResolveStructurally() {
        val densities = listOf("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")
        val mipmapFiles = listOf("ic_launcher.png", "ic_launcher_round.png", "ic_launcher_foreground.png")
        for (density in densities) {
            for (name in mipmapFiles) {
                val file = File("src/main/res/mipmap-$density/$name")
                assertTrue("Missing mipmap asset ${file.path}", file.isFile)
                assertTrue("Empty mipmap asset ${file.path}", file.length() > 0L)
                assertTrue("Expected PNG header for ${file.path}", hasPngMagic(file))
            }
        }

        for (iconName in listOf("ic_launcher.xml", "ic_launcher_round.xml")) {
            val v26 = parseXml("src/main/res/mipmap-anydpi-v26/$iconName").documentElement
            assertEquals("adaptive-icon", v26.tagName)
            assertEquals(
                "@drawable/ic_launcher_background",
                (v26.getElementsByTagName("background").item(0) as Element)
                    .getAttributeNS(ANDROID_NAMESPACE, "drawable"),
            )
            assertEquals(
                "@mipmap/ic_launcher_foreground",
                (v26.getElementsByTagName("foreground").item(0) as Element)
                    .getAttributeNS(ANDROID_NAMESPACE, "drawable"),
            )

            val v33 = parseXml("src/main/res/mipmap-anydpi-v33/$iconName").documentElement
            assertEquals("adaptive-icon", v33.tagName)
            assertEquals(
                "@drawable/ic_launcher_monochrome",
                (v33.getElementsByTagName("monochrome").item(0) as Element)
                    .getAttributeNS(ANDROID_NAMESPACE, "drawable"),
            )
        }

        assertEquals("vector", parseXml("src/main/res/drawable/ic_launcher_background.xml").documentElement.tagName)
        assertEquals("vector", parseXml("src/main/res/drawable/ic_launcher_monochrome.xml").documentElement.tagName)

        val brandColors = parseXml("src/main/res/values/brand_colors.xml").getElementsByTagName("color")
        var brandSurface: String? = null
        for (i in 0 until brandColors.length) {
            val el = brandColors.item(i) as Element
            if (el.getAttribute("name") == "brand_surface") {
                brandSurface = el.textContent.trim()
            }
        }
        assertEquals("#040B1A", brandSurface)

        for (themePath in listOf("src/main/res/values-v31/themes.xml", "src/main/res/values-night-v31/themes.xml")) {
            val doc = parseXml(themePath)
            val items = doc.getElementsByTagName("item")
            val map = mutableMapOf<String, String>()
            for (i in 0 until items.length) {
                val item = items.item(i) as Element
                map[item.getAttribute("name")] = item.textContent.trim()
            }
            assertEquals("@color/window_background", map["android:windowBackground"])
            assertEquals("@color/brand_surface", map["android:windowSplashScreenBackground"])
            assertEquals("@mipmap/ic_launcher", map["android:windowSplashScreenAnimatedIcon"])
        }
    }

    @Test
    fun b19_brandingStringsMaintainEnglishArabicParityAndCleanRtlCopy() {
        val en = parseStrings("src/main/res/values/strings.xml")
        val ar = parseStrings("src/main/res/values-ar/strings.xml")

        assertEquals("Skip intro", en["brand_skip_intro"])
        assertEquals("تخطي المقدمة", ar["brand_skip_intro"])
        assertEquals("Skip intro and open calculator", en["brand_skip_intro_description"])
        assertEquals("تخطي المقدمة وفتح الحاسبة", ar["brand_skip_intro_description"])
        assertEquals("SuperPower Calculator intro animation", en["brand_intro_content_description"])
        assertEquals("مقدمة حاسبة سوبر باور المتحركة", ar["brand_intro_content_description"])

        val brandingKeys = listOf(
            "brand_skip_intro",
            "brand_skip_intro_description",
            "brand_intro_content_description",
        )
        for (key in brandingKeys) {
            assertFalse("Unexpected bidi override in EN $key", containsBidiOverride(requireNotNull(en[key])))
            assertFalse("Unexpected bidi override in AR $key", containsBidiOverride(requireNotNull(ar[key])))
        }
    }

    @Test
    fun b20_approvedMotionAndFallbackAssetsMatchCanonicalSha256AndBudget() {
        val portraitVideo = File("src/main/res/raw/superpower_intro.mp4")
        val landscapeVideo = File("src/main/res/raw-land/superpower_intro.mp4")
        val portraitFallback = File("src/main/res/drawable-nodpi/superpower_intro_final.png")
        val landscapeFallback = File("src/main/res/drawable-land-nodpi/superpower_intro_final.png")

        assertEquals(967_582L, portraitVideo.length())
        assertEquals(
            "E246C5F4D67F2541AB6674B6C5225DD46519C569E648DA7730AAE0737D7B6312",
            sha256Hex(portraitVideo),
        )

        assertEquals(870_883L, landscapeVideo.length())
        assertEquals(
            "C0D1E29CA1E3A90BC5D5A62840B842255C0A38556359C6A929296F11B6DB582E",
            sha256Hex(landscapeVideo),
        )

        assertEquals(648_469L, portraitFallback.length())
        assertEquals(
            "69FA6E17706221D81FE7B82DF82B2A761E433621331BAA704D6FC9CAD2506E19",
            sha256Hex(portraitFallback),
        )
        assertTrue(hasPngMagic(portraitFallback))
        assertEquals(1080 to 1920, readPngDimensions(portraitFallback))

        assertTrue(landscapeFallback.isFile)
        assertEquals(421_161L, landscapeFallback.length())
        assertEquals(
            "577B9B9CC0B38E991DA60928BB8490F5816AEC415CBAC5072221A3EEAF7D58C6",
            sha256Hex(landscapeFallback),
        )
        assertTrue(hasPngMagic(landscapeFallback))
        assertEquals(1920 to 1080, readPngDimensions(landscapeFallback))

        val runtimePayloadBytes = computeBrandingRuntimePayloadBytes()
        assertTrue(
            "Runtime branding payload ($runtimePayloadBytes B) must stay within 5 MiB budget",
            runtimePayloadBytes <= 5L * 1024L * 1024L,
        )
    }

    @Test
    fun bf01_bf04_mainActivityAndOverlayWireExclusiveIsolationWithoutMutatingCalculator() {
        val mainActivity = File("src/main/java/com/superpowercalculator/app/MainActivity.kt").readText()
        assertTrue(mainActivity.contains("blocksCalculatorInteraction"))
        assertTrue(mainActivity.contains("clearAndSetSemantics"))
        assertTrue(mainActivity.contains("onPreviewKeyEvent"))
        assertTrue(mainActivity.contains("PointerEventPass.Initial"))
        assertTrue(mainActivity.contains("focusManager.clearFocus(force = true)"))
        assertTrue(mainActivity.contains("coordinator.dispatchCalculatorAction"))
        assertTrue(mainActivity.contains("coordinator.dispatchCalculatorActionOrDefault"))
        assertTrue(mainActivity.contains("coordinator::onHandoffCompleted"))
        assertTrue(mainActivity.contains("viewModel.onHostStoppedOrReplaced()"))
        assertTrue(mainActivity.contains("override fun dispatchKeyEvent(event: KeyEvent): Boolean"))
        assertTrue(mainActivity.contains("!coordinator.isCalculatorInteractionAllowed"))
        assertTrue(mainActivity.contains("resolveIntroKeyAction("))

        val brandIntro = File("src/main/java/com/superpowercalculator/app/branding/BrandIntro.kt").readText()
        assertTrue(brandIntro.contains("snapshot.blocksCalculatorInteraction"))
        assertTrue(brandIntro.contains("if (snapshot.skipControlVisible)"))
        assertTrue(brandIntro.contains("FocusRequester"))
        assertTrue(brandIntro.contains("onFocusChanged"))
        assertTrue(brandIntro.contains(".focusable()"))
        assertTrue(brandIntro.contains("resolveIntroFocusAcquisitionDisposition("))
        assertTrue(brandIntro.contains("resolveIntroKeyAction("))
        assertTrue(brandIntro.contains("Key.DirectionCenter"))
        assertTrue(brandIntro.contains("Key.Spacebar"))
        assertTrue(brandIntro.contains("Key.Back"))
        assertTrue(brandIntro.contains("onPreviewKeyEvent"))
        assertTrue(brandIntro.contains("BackHandler"))
        assertTrue(brandIntro.contains("onHandoffCompleted"))
        assertFalse(brandIntro.contains("CalculatorViewModel"))
        assertFalse(brandIntro.contains("CalculationSessionController"))
    }

    @Test
    fun fc03_mainActivityRecallCallbacksPreserveReturnedBooleanContract() {
        val mainActivity = File("src/main/java/com/superpowercalculator/app/MainActivity.kt").readText()

        val onRecallHistoryBlock = extractCallbackLambdaBlock(mainActivity, "onRecallHistory")
        assertTrue(
            "MainActivity onRecallHistory must route through dispatchCalculatorActionOrDefault(defaultValue = false)",
            onRecallHistoryBlock.contains("coordinator.dispatchCalculatorActionOrDefault(defaultValue = false)"),
        )
        assertTrue(
            "MainActivity onRecallHistory must invoke viewModel.onRecallHistory",
            onRecallHistoryBlock.contains("viewModel.onRecallHistory("),
        )
        assertFalse(
            "MainActivity onRecallHistory must not discard Boolean via dispatchCalculatorAction",
            onRecallHistoryBlock.contains("coordinator.dispatchCalculatorAction {") ||
                onRecallHistoryBlock.contains("coordinator.dispatchCalculatorAction{"),
        )

        val onRecallSavedHistoryBlock = extractCallbackLambdaBlock(mainActivity, "onRecallSavedHistory")
        assertTrue(
            "MainActivity onRecallSavedHistory must route through dispatchCalculatorActionOrDefault(defaultValue = false)",
            onRecallSavedHistoryBlock.contains("coordinator.dispatchCalculatorActionOrDefault(defaultValue = false)"),
        )
        assertTrue(
            "MainActivity onRecallSavedHistory must invoke viewModel.onRecallSavedHistory",
            onRecallSavedHistoryBlock.contains("viewModel.onRecallSavedHistory("),
        )
        assertFalse(
            "MainActivity onRecallSavedHistory must not discard Boolean via dispatchCalculatorAction",
            onRecallSavedHistoryBlock.contains("coordinator.dispatchCalculatorAction {") ||
                onRecallSavedHistoryBlock.contains("coordinator.dispatchCalculatorAction{"),
        )

        // Verify CalculatorRoute defines only these two Boolean-returning callbacks so no other
        // wrapped callback in MainActivity suffers return-value loss.
        val calculatorScreen = File(
            "src/main/java/com/superpowercalculator/app/calculator/CalculatorScreen.kt",
        ).readText()
        val routeSignature = extractFunctionParameterList(calculatorScreen, "internal fun CalculatorRoute(")
        val booleanCallbackNames = Regex("""(\w+)\s*:\s*\([^)]*\)\s*->\s*Boolean""")
            .findAll(routeSignature)
            .map { it.groupValues[1] }
            .toSet()
        assertEquals(setOf("onRecallHistory", "onRecallSavedHistory"), booleanCallbackNames)
    }

    private fun extractCallbackLambdaBlock(source: String, parameterName: String): String {
        val anchor = "$parameterName = {"
        val start = source.indexOf(anchor)
        assertTrue("Expected callback assignment '$anchor' in MainActivity.kt", start >= 0)
        val braceStart = source.indexOf('{', start)
        var depth = 0
        for (i in braceStart until source.length) {
            when (source[i]) {
                '{' -> depth += 1
                '}' -> {
                    depth -= 1
                    if (depth == 0) {
                        return source.substring(start, i + 1)
                    }
                }
            }
        }
        throw AssertionError("Unclosed lambda block for $parameterName")
    }

    private fun extractFunctionParameterList(source: String, signaturePrefix: String): String {
        val start = source.indexOf(signaturePrefix)
        assertTrue("Expected function signature '$signaturePrefix'", start >= 0)
        val parenStart = source.indexOf('(', start)
        var depth = 0
        for (i in parenStart until source.length) {
            when (source[i]) {
                '(' -> depth += 1
                ')' -> {
                    depth -= 1
                    if (depth == 0) {
                        return source.substring(parenStart, i + 1)
                    }
                }
            }
        }
        throw AssertionError("Unclosed parameter list for $signaturePrefix")
    }

    private fun computeBrandingRuntimePayloadBytes(): Long {
        val targets = mutableListOf(
            File("src/main/res/raw/superpower_intro.mp4"),
            File("src/main/res/raw-land/superpower_intro.mp4"),
            File("src/main/res/drawable-nodpi/superpower_intro_final.png"),
            File("src/main/res/drawable-land-nodpi/superpower_intro_final.png"),
            File("src/main/res/drawable/ic_launcher_background.xml"),
            File("src/main/res/drawable/ic_launcher_monochrome.xml"),
            File("src/main/res/mipmap-anydpi-v26/ic_launcher.xml"),
            File("src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml"),
            File("src/main/res/mipmap-anydpi-v33/ic_launcher.xml"),
            File("src/main/res/mipmap-anydpi-v33/ic_launcher_round.xml"),
            File("src/main/res/values/brand_colors.xml"),
            File("src/main/res/values-v31/themes.xml"),
            File("src/main/res/values-night-v31/themes.xml"),
        )
        for (density in listOf("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")) {
            for (name in listOf("ic_launcher.png", "ic_launcher_round.png", "ic_launcher_foreground.png")) {
                targets.add(File("src/main/res/mipmap-$density/$name"))
            }
        }
        return targets.sumOf { it.length() }
    }

    private fun parseStrings(path: String): Map<String, String> {
        val nodes = parseXml(path).getElementsByTagName("string")
        val map = mutableMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            map[el.getAttribute("name")] = el.textContent
        }
        return map
    }

    private fun containsBidiOverride(text: String): Boolean =
        text.any { ch ->
            ch in '\u202A'..'\u202E' || ch in '\u2066'..'\u2069' || ch == '\u200E' || ch == '\u200F' || ch == '\u061C'
        }

    private fun hasPngMagic(file: File): Boolean {
        val header = ByteArray(8)
        file.inputStream().use { input ->
            if (input.read(header) != 8) return false
        }
        val expected = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        return header.contentEquals(expected)
    }

    private fun readPngDimensions(file: File): Pair<Int, Int> {
        val header = ByteArray(24)
        file.inputStream().use { input ->
            assertEquals("PNG file too short for IHDR header: ${file.path}", 24, input.read(header))
        }
        assertEquals('I'.code.toByte(), header[12])
        assertEquals('H'.code.toByte(), header[13])
        assertEquals('D'.code.toByte(), header[14])
        assertEquals('R'.code.toByte(), header[15])
        fun u32(offset: Int): Int =
            ((header[offset].toInt() and 0xFF) shl 24) or
                ((header[offset + 1].toInt() and 0xFF) shl 16) or
                ((header[offset + 2].toInt() and 0xFF) shl 8) or
                (header[offset + 3].toInt() and 0xFF)
        return u32(16) to u32(20)
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(65_536)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02X".format(byte) }
    }
}
