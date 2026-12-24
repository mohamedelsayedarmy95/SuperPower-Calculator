package com.superpowercalculator.app.branding

import android.view.ActionMode
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.SearchEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.superpowercalculator.app.IntroWindowCallbackAdapter
import com.superpowercalculator.app.IntroWindowCallbackController
import com.superpowercalculator.app.ManifestContractTest.Companion.ANDROID_NAMESPACE
import com.superpowercalculator.app.ManifestContractTest.Companion.parseXml
import com.superpowercalculator.app.mapAndroidKeyActionToIntroKeyEdge
import com.superpowercalculator.app.mapAndroidKeyCodeToIntroKeyType
import com.superpowercalculator.app.resolveIntroAndroidKeyAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.lang.reflect.Proxy
import java.security.MessageDigest

/**
 * The value of the platform's deprecated `KeyEvent.ACTION_MULTIPLE`, which older devices can still
 * deliver. Written out here so that these tests keep covering that action without referring to the
 * deprecated symbol.
 */
private const val LEGACY_KEY_EVENT_ACTION_MULTIPLE = 2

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
            for (qualifier in listOf("mipmap-anydpi-v26", "mipmap-anydpi-v33")) {
                val adaptiveIcon = parseXml("src/main/res/$qualifier/$iconName").documentElement
                assertEquals("adaptive-icon", adaptiveIcon.tagName)
                assertSingleAdaptiveLayer(adaptiveIcon, "background", "@drawable/ic_launcher_background", "$qualifier/$iconName")
                assertSingleAdaptiveLayer(adaptiveIcon, "foreground", "@mipmap/ic_launcher_foreground", "$qualifier/$iconName")
                assertSingleAdaptiveLayer(adaptiveIcon, "monochrome", "@drawable/ic_launcher_monochrome", "$qualifier/$iconName")
            }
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
        val activityStart = mainActivity.indexOf("class MainActivity : ComponentActivity()")
        val activityEnd = mainActivity.indexOf("internal fun mapAndroidKeyCodeToIntroKeyType(")
        val adapterStart = mainActivity.indexOf("internal class IntroWindowCallbackAdapter(")

        assertTrue(activityStart >= 0 && activityEnd > activityStart && adapterStart > activityEnd)

        val activityBody = mainActivity.substring(activityStart, activityEnd)
        val adapterBody = mainActivity.substring(adapterStart)

        assertTrue(mainActivity.contains("blocksCalculatorInteraction"))
        assertTrue(mainActivity.contains("clearAndSetSemantics"))
        assertTrue(mainActivity.contains("onPreviewKeyEvent"))
        assertTrue(mainActivity.contains("PointerEventPass.Initial"))
        assertTrue(mainActivity.contains("focusManager.clearFocus(force = true)"))
        assertTrue(mainActivity.contains("coordinator.dispatchCalculatorAction"))
        assertTrue(mainActivity.contains("coordinator.dispatchCalculatorActionOrDefault"))
        assertTrue(mainActivity.contains("coordinator::onHandoffCompleted"))
        assertTrue(mainActivity.contains("viewModel.onHostStoppedOrReplaced()"))
        assertTrue(mainActivity.contains("IntroWindowCallbackController"))
        assertTrue(mainActivity.contains("IntroWindowCallbackAdapter"))
        assertTrue(mainActivity.contains("window.callback"))
        assertTrue(mainActivity.contains("if (!coordinator.isCalculatorInteractionAllowed)"))
        assertTrue(mainActivity.contains("callbackController.installIfObstructed()"))
        assertTrue(mainActivity.contains("if (!updated.blocksCalculatorInteraction)"))
        assertEquals(3, activityBody.split("windowCallbackController?.detach()").size - 1)
        assertTrue(mainActivity.contains("adapter.deactivate()"))
        assertTrue(mainActivity.contains("getWindowCallback() === adapter"))
        assertTrue(mainActivity.contains("setWindowCallback(adapter.originalCallback)"))
        assertTrue(adapterBody.contains("Build.VERSION.SDK_INT >= Build.VERSION_CODES.O"))
        assertTrue(mainActivity.contains("resolveIntroAndroidKeyAction("))
        assertTrue(mainActivity.contains("resolveIntroKeyAction("))
        assertFalse(activityBody.contains("override fun dispatchKeyEvent("))
        assertTrue(adapterBody.contains("override fun dispatchKeyEvent(event: KeyEvent?): Boolean"))
        assertFalse(mainActivity.contains("super.dispatchKeyEvent("))
        assertFalse(mainActivity.contains("SuppressLint"))
        assertFalse(mainActivity.contains("@Suppress("))
        assertFalse(mainActivity.contains("@file:Suppress"))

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

    @Test
    fun f01_windowCallbackControllerInstallsConditionallyRefusesDuplicatesAndFailsOpenWhenSlotUnavailable() {
        val original = FakeWindowCallback()
        var slot: Window.Callback? = original
        var setCalls = 0
        var allowed = true
        var skipCalls = 0

        val unobstructedController = IntroWindowCallbackController(
            getWindowCallback = { slot },
            setWindowCallback = { cb ->
                setCalls += 1
                slot = cb
            },
            isCalculatorInteractionAllowed = { allowed },
            resolveKeyAction = { _, _, _ -> IntroKeyAction.PASS_THROUGH },
            onSkip = { skipCalls += 1 },
        )

        // When calculator interaction is already allowed (warm return, savedState, reduced motion),
        // no Window.Callback wrapper is installed.
        assertFalse(unobstructedController.installIfObstructed())
        assertEquals(0, setCalls)
        assertSame(original, slot)
        assertFalse(unobstructedController.hasActiveAdapter)
        assertEquals(0, skipCalls)

        // When obstructed, the public Window.Callback slot is wrapped exactly once.
        allowed = false
        assertTrue(unobstructedController.installIfObstructed())
        assertEquals(1, setCalls)
        assertTrue(unobstructedController.hasActiveAdapter)
        val installed = slot as? IntroWindowCallbackAdapter
        assertNotNull(installed)
        assertSame(original, installed!!.originalCallback)
        assertTrue(installed.isActive)

        // Duplicate installation on the same controller or a second controller is refused without nesting.
        assertFalse(unobstructedController.installIfObstructed())
        assertEquals(1, setCalls)
        assertSame(installed, slot)

        var nestedSetCalls = 0
        val secondController = IntroWindowCallbackController(
            getWindowCallback = { slot },
            setWindowCallback = { cb ->
                nestedSetCalls += 1
                slot = cb
            },
            isCalculatorInteractionAllowed = { false },
            resolveKeyAction = { _, _, _ -> IntroKeyAction.CONSUME_ONLY },
            onSkip = { skipCalls += 1 },
        )
        assertFalse(secondController.installIfObstructed())
        assertEquals(0, nestedSetCalls)
        assertSame(installed, slot)
        assertEquals(0, skipCalls)

        // Stale inactive adapter occupying the slot is unwrapped to the real original callback.
        installed.deactivate()
        var unwrapSets = 0
        val unwrapController = IntroWindowCallbackController(
            getWindowCallback = { slot },
            setWindowCallback = { cb ->
                unwrapSets += 1
                slot = cb
            },
            isCalculatorInteractionAllowed = { false },
            resolveKeyAction = { _, _, _ -> IntroKeyAction.CONSUME_ONLY },
            onSkip = { skipCalls += 1 },
        )
        assertTrue(unwrapController.installIfObstructed())
        assertEquals(1, unwrapSets)
        val unwrappedInstalled = slot as IntroWindowCallbackAdapter
        assertSame(original, unwrappedInstalled.originalCallback)
        assertEquals(0, skipCalls)

        // Null Window.Callback slot fails open immediately by calling onSkip.
        var nullSlotSkipCalls = 0
        val nullSlotController = IntroWindowCallbackController(
            getWindowCallback = { null },
            setWindowCallback = { _ -> },
            isCalculatorInteractionAllowed = { false },
            resolveKeyAction = { _, _, _ -> IntroKeyAction.CONSUME_ONLY },
            onSkip = { nullSlotSkipCalls += 1 },
        )
        assertFalse(nullSlotController.installIfObstructed())
        assertEquals(1, nullSlotSkipCalls)
        assertFalse(nullSlotController.hasActiveAdapter)

        // Rejected slot assignment deactivates the transient adapter and fails open via onSkip.
        var rejectedSkipCalls = 0
        var capturedTransient: IntroWindowCallbackAdapter? = null
        val rejectedController = IntroWindowCallbackController(
            getWindowCallback = { original },
            setWindowCallback = { cb -> capturedTransient = cb as? IntroWindowCallbackAdapter },
            isCalculatorInteractionAllowed = { false },
            resolveKeyAction = { _, _, _ -> IntroKeyAction.CONSUME_ONLY },
            onSkip = { rejectedSkipCalls += 1 },
        )
        assertFalse(rejectedController.installIfObstructed())
        assertNotNull(capturedTransient)
        assertFalse(capturedTransient!!.isActive)
        assertEquals(1, rejectedSkipCalls)
        assertFalse(rejectedController.hasActiveAdapter)
    }

    @Test
    fun f01_windowCallbackControllerDetachesSafelyAndNeverClobbersExternalReplacement() {
        // 1. Settlement via IntroSessionStateMachine detaches and restores original callback cleanly.
        val original = FakeWindowCallback()
        var slot: Window.Callback? = original
        var setCalls = 0
        var controller: IntroWindowCallbackController? = null
        var currentTimeMs = 0L
        val machine = IntroSessionStateMachine(
            monotonicNowMs = { currentTimeMs },
            scheduler = IntroDeadlineScheduler { _, _ -> IntroCancellable {} },
            onStateChanged = { updated ->
                if (!updated.blocksCalculatorInteraction) {
                    controller?.detach()
                }
            },
        )
        assertNotNull(machine.admit())
        val host = StartupInteractionHost(machine)
        controller = IntroWindowCallbackController(
            getWindowCallback = { slot },
            setWindowCallback = { cb ->
                setCalls += 1
                slot = cb
            },
            isCalculatorInteractionAllowed = { host.isCalculatorInteractionAllowed },
            resolveKeyAction = { keyCode, action, isCanceled ->
                resolveIntroAndroidKeyAction(!host.isCalculatorInteractionAllowed, keyCode, action, isCanceled)
            },
            onSkip = host::onUserSkip,
        )
        assertTrue(controller.installIfObstructed())
        val adapter = slot as IntroWindowCallbackAdapter
        assertTrue(adapter.isActive)

        host.onUserSkip()
        assertFalse(controller.hasActiveAdapter)
        assertFalse(adapter.isActive)
        assertSame(original, slot)
        assertEquals(2, setCalls)

        // Idempotent extra detach does not re-write the slot.
        controller.detach()
        assertEquals(2, setCalls)

        // 2. Host stop and host destroy both retire active controller ownership cleanly.
        for (destroyPath in listOf(false, true)) {
            val lifecycleOriginal = FakeWindowCallback()
            var lifecycleSlot: Window.Callback? = lifecycleOriginal
            var lifecycleController: IntroWindowCallbackController? = null
            val lifecycleMachine = IntroSessionStateMachine(
                monotonicNowMs = { 0L },
                scheduler = IntroDeadlineScheduler { _, _ -> IntroCancellable {} },
                onStateChanged = { updated ->
                    if (!updated.blocksCalculatorInteraction) {
                        lifecycleController?.detach()
                    }
                },
            )
            requireNotNull(lifecycleMachine.admit())
            val lifecycleHost = StartupInteractionHost(lifecycleMachine)
            lifecycleController = IntroWindowCallbackController(
                getWindowCallback = { lifecycleSlot },
                setWindowCallback = { cb -> lifecycleSlot = cb },
                isCalculatorInteractionAllowed = { lifecycleHost.isCalculatorInteractionAllowed },
                resolveKeyAction = { keyCode, action, isCanceled ->
                    resolveIntroAndroidKeyAction(!lifecycleHost.isCalculatorInteractionAllowed, keyCode, action, isCanceled)
                },
                onSkip = lifecycleHost::onUserSkip,
            )
            assertTrue(lifecycleController.installIfObstructed())
            val installed = lifecycleSlot as IntroWindowCallbackAdapter
            if (destroyPath) {
                lifecycleHost.onHostDestroyed()
            } else {
                lifecycleHost.onHostStopped()
            }
            lifecycleController.detach()
            assertFalse(lifecycleController.hasActiveAdapter)
            assertFalse(installed.isActive)
            assertSame(lifecycleOriginal, lifecycleSlot)
        }

        // 3. External wrapper replacing the slot is never clobbered, while retained adapter is deactivated.
        val externalBase = FakeWindowCallback(dispatchKeyEventResult = true)
        var externalSlot: Window.Callback? = externalBase
        var externalSetCalls = 0
        var wrappedMachineController: IntroWindowCallbackController? = null
        val externalMachine = IntroSessionStateMachine(
            monotonicNowMs = { 0L },
            scheduler = IntroDeadlineScheduler { _, _ -> IntroCancellable {} },
            onStateChanged = { updated ->
                if (!updated.blocksCalculatorInteraction) {
                    wrappedMachineController?.detach()
                }
            },
        )
        requireNotNull(externalMachine.admit())
        val externalHost = StartupInteractionHost(externalMachine)
        wrappedMachineController = IntroWindowCallbackController(
            getWindowCallback = { externalSlot },
            setWindowCallback = { cb ->
                externalSetCalls += 1
                externalSlot = cb
            },
            isCalculatorInteractionAllowed = { externalHost.isCalculatorInteractionAllowed },
            resolveKeyAction = { keyCode, action, isCanceled ->
                resolveIntroAndroidKeyAction(!externalHost.isCalculatorInteractionAllowed, keyCode, action, isCanceled)
            },
            onSkip = externalHost::onUserSkip,
        )
        assertTrue(wrappedMachineController.installIfObstructed())
        val innerAdapter = externalSlot as IntroWindowCallbackAdapter
        val thirdPartyWrapper = FakeWindowCallback(delegate = innerAdapter)
        externalSlot = thirdPartyWrapper

        externalHost.onUserSkip()
        assertFalse(wrappedMachineController.hasActiveAdapter)
        assertFalse(innerAdapter.isActive)
        assertSame(thirdPartyWrapper, externalSlot)
        assertEquals(1, externalSetCalls)

        // Even when called through the third-party wrapper after settlement, deactivated adapter
        // delegates straight to externalBase without intercepting or invoking skip.
        assertTrue(innerAdapter.dispatchKeyEventDescriptor(KeyEvent.KEYCODE_ENTER, KeyEvent.ACTION_UP, false))
        assertEquals(1, externalBase.dispatchKeyEventCalls)

        // 4. Synchronous dismissal triggered during setWindowCallback cleans up once without duplicate skip.
        val syncOriginal = FakeWindowCallback()
        var syncSlot: Window.Callback? = syncOriginal
        var syncSetCalls = 0
        var syncSkipNotifications = 0
        lateinit var syncController: IntroWindowCallbackController
        val syncMachine = IntroSessionStateMachine(
            monotonicNowMs = { 0L },
            scheduler = IntroDeadlineScheduler { _, _ -> IntroCancellable {} },
            onStateChanged = { updated ->
                if (!updated.blocksCalculatorInteraction) {
                    syncSkipNotifications += 1
                    syncController.detach()
                }
            },
        )
        requireNotNull(syncMachine.admit())
        val syncHost = StartupInteractionHost(syncMachine)
        var capturedAdapterDuringInstall: IntroWindowCallbackAdapter? = null
        syncController = IntroWindowCallbackController(
            getWindowCallback = { syncSlot },
            setWindowCallback = { cb ->
                syncSetCalls += 1
                syncSlot = cb
                if (cb is IntroWindowCallbackAdapter) {
                    capturedAdapterDuringInstall = cb
                    syncHost.onUserSkip()
                }
            },
            isCalculatorInteractionAllowed = { syncHost.isCalculatorInteractionAllowed },
            resolveKeyAction = { keyCode, action, isCanceled ->
                resolveIntroAndroidKeyAction(!syncHost.isCalculatorInteractionAllowed, keyCode, action, isCanceled)
            },
            onSkip = syncHost::onUserSkip,
        )
        assertFalse(syncController.installIfObstructed())
        assertEquals(1, syncSkipNotifications)
        assertEquals(2, syncSetCalls)
        assertSame(syncOriginal, syncSlot)
        assertFalse(syncController.hasActiveAdapter)
        assertNotNull(capturedAdapterDuringInstall)
        assertFalse(capturedAdapterDuringInstall!!.isActive)
        assertEquals(IntroStage.SETTLED, syncHost.currentSnapshot.stage)

        // 5. Reentrant detach() while setWindowCallback is restoring the slot executes restore exactly once.
        val reentrantOriginal = FakeWindowCallback()
        var reentrantSlot: Window.Callback? = reentrantOriginal
        var reentrantRestoreCalls = 0
        lateinit var reentrantController: IntroWindowCallbackController
        reentrantController = IntroWindowCallbackController(
            getWindowCallback = { reentrantSlot },
            setWindowCallback = { cb ->
                reentrantSlot = cb
                if (cb === reentrantOriginal) {
                    reentrantRestoreCalls += 1
                    reentrantController.detach()
                }
            },
            isCalculatorInteractionAllowed = { false },
            resolveKeyAction = { _, _, _ -> IntroKeyAction.CONSUME_ONLY },
            onSkip = {},
        )
        assertTrue(reentrantController.installIfObstructed())
        reentrantController.detach()
        assertEquals(1, reentrantRestoreCalls)
        assertSame(reentrantOriginal, reentrantSlot)
        assertFalse(reentrantController.hasActiveAdapter)
    }

    @Test
    fun f01_windowCallbackAdapterForwardsAllPlatformCallbacksAndGuardsApi26PointerCapture() {
        val original = FakeWindowCallback(
            dispatchKeyEventResult = true,
            dispatchKeyShortcutResult = true,
            dispatchTouchResult = false,
            dispatchTrackballResult = true,
            dispatchGenericMotionResult = false,
            dispatchPopulateAccessibilityResult = true,
            onCreatePanelMenuResult = true,
            onPreparePanelResult = false,
            onMenuOpenedResult = true,
            onMenuItemSelectedResult = true,
            onSearchRequestedNoArgsResult = false,
            onSearchRequestedWithEventResult = true,
        )
        val adapter = IntroWindowCallbackAdapter(
            originalCallback = original,
            shouldInterceptKey = { false },
            resolveKeyAction = { _, _, _ -> IntroKeyAction.PASS_THROUGH },
            onSkip = {},
        )
        val fakeMenu = stubInterface<Menu>()
        val fakeMenuItem = stubInterface<MenuItem>()
        val fakeActionModeCallback = stubInterface<ActionMode.Callback>()
        val shortcutList = mutableListOf<KeyboardShortcutGroup>()

        assertTrue(adapter.dispatchKeyEvent(null))
        assertNull(original.lastNullKeyEventForwarded)
        assertEquals(1, original.dispatchKeyEventCalls)

        assertTrue(adapter.dispatchKeyShortcutEvent(null))
        assertFalse(adapter.dispatchTouchEvent(null))
        assertTrue(adapter.dispatchTrackballEvent(null))
        assertFalse(adapter.dispatchGenericMotionEvent(null))
        assertTrue(adapter.dispatchPopulateAccessibilityEvent(null))

        assertNull(adapter.onCreatePanelView(3))
        assertEquals(3, original.lastPanelFeatureId)

        assertTrue(adapter.onCreatePanelMenu(4, fakeMenu))
        assertSame(fakeMenu, original.lastMenu)

        assertFalse(adapter.onPreparePanel(5, null, fakeMenu))
        assertSame(fakeMenu, original.lastMenu)

        assertTrue(adapter.onMenuOpened(6, fakeMenu))
        assertSame(fakeMenu, original.lastMenu)

        assertTrue(adapter.onMenuItemSelected(7, fakeMenuItem))
        assertSame(fakeMenuItem, original.lastMenuItem)

        adapter.onWindowAttributesChanged(null)
        adapter.onContentChanged()
        adapter.onWindowFocusChanged(true)
        assertEquals(true, original.lastWindowFocus)
        adapter.onAttachedToWindow()
        adapter.onDetachedFromWindow()
        adapter.onPanelClosed(8, fakeMenu)
        assertEquals(8, original.lastClosedPanelFeatureId)

        assertFalse(adapter.onSearchRequested())
        assertTrue(adapter.onSearchRequested(null))

        assertNull(adapter.onWindowStartingActionMode(null))
        assertNull(adapter.onWindowStartingActionMode(fakeActionModeCallback, 2))
        assertSame(fakeActionModeCallback, original.lastActionModeCallback)
        assertEquals(2, original.lastActionModeType)

        adapter.onActionModeStarted(null)
        adapter.onActionModeFinished(null)

        // API 24 method must forward exact list, nullable/non-null Menu?, and deviceId unconditionally.
        adapter.onProvideKeyboardShortcuts(shortcutList, null, 9)
        assertSame(shortcutList, original.lastKeyboardShortcutList)
        assertNull(original.lastKeyboardShortcutMenu)
        assertEquals(9, original.lastKeyboardShortcutDeviceId)

        adapter.onProvideKeyboardShortcuts(shortcutList, fakeMenu, 12)
        assertSame(fakeMenu, original.lastKeyboardShortcutMenu)
        assertEquals(12, original.lastKeyboardShortcutDeviceId)

        // API 26 method must be guarded at runtime when SDK_INT < 26 (host-JVM Android stub SDK_INT == 0).
        adapter.onPointerCaptureChanged(true)
        adapter.onPointerCaptureChanged(false)
        assertEquals(0, original.pointerCaptureChangedCalls)

        // Original callback exceptions propagate directly rather than being swallowed.
        original.throwOnContentChanged = IllegalStateException("panel observer failure")
        try {
            adapter.onContentChanged()
            fail("Expected exception from original callback to propagate")
        } catch (expected: IllegalStateException) {
            assertEquals("panel observer failure", expected.message)
        }

        assertEquals(1, original.dispatchKeyShortcutCalls)
        assertEquals(1, original.dispatchTouchCalls)
        assertEquals(1, original.dispatchTrackballCalls)
        assertEquals(1, original.dispatchGenericMotionCalls)
        assertEquals(1, original.dispatchPopulateAccessibilityCalls)
        assertEquals(1, original.createPanelViewCalls)
        assertEquals(1, original.createPanelMenuCalls)
        assertEquals(1, original.preparePanelCalls)
        assertEquals(1, original.menuOpenedCalls)
        assertEquals(1, original.menuItemSelectedCalls)
        assertEquals(1, original.windowAttributesChangedCalls)
        assertEquals(2, original.contentChangedCalls)
        assertEquals(1, original.windowFocusChangedCalls)
        assertEquals(1, original.attachedToWindowCalls)
        assertEquals(1, original.detachedFromWindowCalls)
        assertEquals(1, original.panelClosedCalls)
        assertEquals(1, original.searchRequestedNoArgsCalls)
        assertEquals(1, original.searchRequestedWithEventCalls)
        assertEquals(1, original.startingActionModeCalls)
        assertEquals(1, original.startingActionModeWithTypeCalls)
        assertEquals(1, original.actionModeStartedCalls)
        assertEquals(1, original.actionModeFinishedCalls)
        assertEquals(2, original.provideKeyboardShortcutsCalls)

        // Verify opposite Boolean return values on all 12 Boolean-returning callbacks so hardcoded
        // return literals cannot pass.
        val inverted = FakeWindowCallback(
            dispatchKeyEventResult = false,
            dispatchKeyShortcutResult = false,
            dispatchTouchResult = true,
            dispatchTrackballResult = false,
            dispatchGenericMotionResult = true,
            dispatchPopulateAccessibilityResult = false,
            onCreatePanelMenuResult = false,
            onPreparePanelResult = true,
            onMenuOpenedResult = false,
            onMenuItemSelectedResult = false,
            onSearchRequestedNoArgsResult = true,
            onSearchRequestedWithEventResult = false,
        )
        val invertedAdapter = IntroWindowCallbackAdapter(
            originalCallback = inverted,
            shouldInterceptKey = { false },
            resolveKeyAction = { _, _, _ -> IntroKeyAction.PASS_THROUGH },
            onSkip = {},
        )
        assertFalse(invertedAdapter.dispatchKeyEvent(null))
        assertFalse(invertedAdapter.dispatchKeyShortcutEvent(null))
        assertTrue(invertedAdapter.dispatchTouchEvent(null))
        assertFalse(invertedAdapter.dispatchTrackballEvent(null))
        assertTrue(invertedAdapter.dispatchGenericMotionEvent(null))
        assertFalse(invertedAdapter.dispatchPopulateAccessibilityEvent(null))
        assertFalse(invertedAdapter.onCreatePanelMenu(1, fakeMenu))
        assertTrue(invertedAdapter.onPreparePanel(1, null, fakeMenu))
        assertFalse(invertedAdapter.onMenuOpened(1, fakeMenu))
        assertFalse(invertedAdapter.onMenuItemSelected(1, fakeMenuItem))
        assertTrue(invertedAdapter.onSearchRequested())
        assertFalse(invertedAdapter.onSearchRequested(null))
    }

    @Test
    fun f01_windowCallbackAdapterAndAndroidKeyMappersPreserveProductionKeyPolicyAndPostTeardownRouting() {
        val dismissalKeyCodes = listOf(
            KeyEvent.KEYCODE_ENTER to IntroKeyType.ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER to IntroKeyType.NUMPAD_ENTER,
            KeyEvent.KEYCODE_SPACE to IntroKeyType.SPACE,
            KeyEvent.KEYCODE_DPAD_CENTER to IntroKeyType.DPAD_CENTER,
            KeyEvent.KEYCODE_ESCAPE to IntroKeyType.ESCAPE,
        )
        val passThroughKeyCodes = listOf(
            KeyEvent.KEYCODE_BACK to IntroKeyType.BACK,
            KeyEvent.KEYCODE_VOLUME_UP to IntroKeyType.SYSTEM_VOLUME,
            KeyEvent.KEYCODE_VOLUME_DOWN to IntroKeyType.SYSTEM_VOLUME,
            KeyEvent.KEYCODE_VOLUME_MUTE to IntroKeyType.SYSTEM_VOLUME,
        )

        for ((keyCode, expectedType) in dismissalKeyCodes + passThroughKeyCodes) {
            assertEquals(expectedType, mapAndroidKeyCodeToIntroKeyType(keyCode))
        }
        assertEquals(IntroKeyType.OTHER, mapAndroidKeyCodeToIntroKeyType(KeyEvent.KEYCODE_1))
        assertEquals(IntroKeyType.OTHER, mapAndroidKeyCodeToIntroKeyType(KeyEvent.KEYCODE_PLUS))

        assertEquals(IntroKeyEdge.KEY_DOWN, mapAndroidKeyActionToIntroKeyEdge(KeyEvent.ACTION_DOWN, isCanceled = false))
        assertEquals(IntroKeyEdge.KEY_UP, mapAndroidKeyActionToIntroKeyEdge(KeyEvent.ACTION_UP, isCanceled = false))
        assertEquals(IntroKeyEdge.OTHER, mapAndroidKeyActionToIntroKeyEdge(KeyEvent.ACTION_UP, isCanceled = true))
        assertEquals(IntroKeyEdge.OTHER, mapAndroidKeyActionToIntroKeyEdge(LEGACY_KEY_EVENT_ACTION_MULTIPLE, isCanceled = false))

        for ((keyCode, _) in dismissalKeyCodes) {
            assertEquals(
                IntroKeyAction.CONSUME_ONLY,
                resolveIntroAndroidKeyAction(true, keyCode, KeyEvent.ACTION_DOWN, isCanceled = false),
            )
            assertEquals(
                IntroKeyAction.CONSUME_ONLY,
                resolveIntroAndroidKeyAction(true, keyCode, KeyEvent.ACTION_UP, isCanceled = true),
            )
            assertEquals(
                IntroKeyAction.DISMISS_SKIP,
                resolveIntroAndroidKeyAction(true, keyCode, KeyEvent.ACTION_UP, isCanceled = false),
            )
            assertEquals(
                IntroKeyAction.PASS_THROUGH,
                resolveIntroAndroidKeyAction(false, keyCode, KeyEvent.ACTION_UP, isCanceled = false),
            )
        }

        // Exercise full controller + adapter + state machine across PREPARING, PLAYING, and HANDING_OFF.
        val stages = listOf(IntroStage.PREPARING, IntroStage.PLAYING, IntroStage.HANDING_OFF)
        for (stage in stages) {
            for ((keyCode, _) in dismissalKeyCodes) {
                val original = FakeWindowCallback(dispatchKeyEventResult = false)
                var slot: Window.Callback? = original
                var controller: IntroWindowCallbackController? = null
                var nowMs = 0L
                val snapshots = mutableListOf<IntroUiSnapshot>()
                val machine = IntroSessionStateMachine(
                    monotonicNowMs = { nowMs },
                    scheduler = IntroDeadlineScheduler { _, _ -> IntroCancellable {} },
                    onStateChanged = { updated ->
                        snapshots += updated
                        if (!updated.blocksCalculatorInteraction) {
                            controller?.detach()
                        }
                    },
                )
                val token = requireNotNull(machine.admit())
                if (stage == IntroStage.PLAYING || stage == IntroStage.HANDING_OFF) {
                    nowMs = 100L
                    assertTrue(machine.onPrepared(token))
                    machine.onFirstFrameRendered(token)
                }
                if (stage == IntroStage.HANDING_OFF) {
                    nowMs = 3_500L
                    machine.onPlaybackCompleted(token)
                }
                assertEquals(stage, machine.currentSnapshot().stage)
                val host = StartupInteractionHost(machine)
                controller = IntroWindowCallbackController(
                    getWindowCallback = { slot },
                    setWindowCallback = { cb -> slot = cb },
                    isCalculatorInteractionAllowed = { host.isCalculatorInteractionAllowed },
                    resolveKeyAction = { code, action, canceled ->
                        resolveIntroAndroidKeyAction(!host.isCalculatorInteractionAllowed, code, action, canceled)
                    },
                    onSkip = host::onUserSkip,
                )
                assertTrue(controller.installIfObstructed())
                val adapter = slot as IntroWindowCallbackAdapter

                // Key down, repeat/multiple, canceled up, and calculator keys are consumed without forwarding.
                assertTrue(adapter.dispatchKeyEventDescriptor(keyCode, KeyEvent.ACTION_DOWN, false))
                assertTrue(adapter.dispatchKeyEventDescriptor(keyCode, LEGACY_KEY_EVENT_ACTION_MULTIPLE, false))
                assertTrue(adapter.dispatchKeyEventDescriptor(keyCode, KeyEvent.ACTION_UP, true))
                assertTrue(adapter.dispatchKeyEventDescriptor(KeyEvent.KEYCODE_1, KeyEvent.ACTION_DOWN, false))
                assertTrue(adapter.dispatchKeyEventDescriptor(KeyEvent.KEYCODE_1, KeyEvent.ACTION_UP, false))
                assertEquals(0, original.dispatchKeyEventCalls)
                assertEquals(stage, host.currentSnapshot.stage)

                // Back and volume keys pass through exactly once while preserving return values.
                original.dispatchKeyEventResult = true
                assertTrue(adapter.dispatchKeyEventDescriptor(KeyEvent.KEYCODE_BACK, KeyEvent.ACTION_DOWN, false))
                original.dispatchKeyEventResult = false
                assertFalse(adapter.dispatchKeyEventDescriptor(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.ACTION_DOWN, false))
                assertEquals(2, original.dispatchKeyEventCalls)
                assertEquals(stage, host.currentSnapshot.stage)

                // Intended non-canceled key-up dismisses once, detaches/restores slot, and is consumed.
                assertTrue(adapter.dispatchKeyEventDescriptor(keyCode, KeyEvent.ACTION_UP, false))
                val settledSnapshots = snapshots.size
                assertEquals(IntroStage.SETTLED, host.currentSnapshot.stage)
                assertEquals(IntroSettlementReason.USER_SKIP, host.currentSnapshot.settlementReason)
                assertSame(original, slot)
                assertFalse(adapter.isActive)
                assertEquals(2, original.dispatchKeyEventCalls)

                // Post-settlement forwarding through any retained adapter passes through once with no duplicate skip.
                original.dispatchKeyEventResult = true
                assertTrue(adapter.dispatchKeyEventDescriptor(keyCode, KeyEvent.ACTION_DOWN, false))
                assertTrue(adapter.dispatchKeyEventDescriptor(keyCode, KeyEvent.ACTION_UP, false))
                assertEquals(4, original.dispatchKeyEventCalls)
                assertEquals(settledSnapshots, snapshots.size)
            }
        }

        // Dismissal occurring between key-down and key-up releases subsequent key-up cleanly to original.
        val original = FakeWindowCallback(dispatchKeyEventResult = false)
        var slot: Window.Callback? = original
        var controller: IntroWindowCallbackController? = null
        val machine = IntroSessionStateMachine(
            monotonicNowMs = { 0L },
            scheduler = IntroDeadlineScheduler { _, _ -> IntroCancellable {} },
            onStateChanged = { updated ->
                if (!updated.blocksCalculatorInteraction) {
                    controller?.detach()
                }
            },
        )
        requireNotNull(machine.admit())
        val host = StartupInteractionHost(machine)
        controller = IntroWindowCallbackController(
            getWindowCallback = { slot },
            setWindowCallback = { cb -> slot = cb },
            isCalculatorInteractionAllowed = { host.isCalculatorInteractionAllowed },
            resolveKeyAction = { code, action, canceled ->
                resolveIntroAndroidKeyAction(!host.isCalculatorInteractionAllowed, code, action, canceled)
            },
            onSkip = host::onUserSkip,
        )
        assertTrue(controller.installIfObstructed())
        val adapter = slot as IntroWindowCallbackAdapter

        assertTrue(adapter.dispatchKeyEventDescriptor(KeyEvent.KEYCODE_ENTER, KeyEvent.ACTION_DOWN, false))
        assertEquals(0, original.dispatchKeyEventCalls)
        host.onUserSkip()
        assertSame(original, slot)
        assertFalse(adapter.isActive)

        original.dispatchKeyEventResult = true
        assertTrue(adapter.dispatchKeyEventDescriptor(KeyEvent.KEYCODE_ENTER, KeyEvent.ACTION_UP, false))
        assertEquals(1, original.dispatchKeyEventCalls)
    }

    private fun assertSingleAdaptiveLayer(
        adaptiveIconRoot: Element,
        tagName: String,
        expectedDrawable: String,
        resourceLabel: String,
    ) {
        val nodes = adaptiveIconRoot.getElementsByTagName(tagName)
        assertEquals("Expected exactly one <$tagName> element in $resourceLabel", 1, nodes.length)
        val layer = nodes.item(0) as Element
        assertEquals(
            "Unexpected android:drawable on <$tagName> in $resourceLabel",
            expectedDrawable,
            layer.getAttributeNS(ANDROID_NAMESPACE, "drawable"),
        )
    }

    private inline fun <reified T : Any> stubInterface(): T {
        val clazz = T::class.java
        return clazz.cast(
            Proxy.newProxyInstance(clazz.classLoader, arrayOf(clazz)) { proxy, method, args ->
                when (method.name) {
                    "equals" -> proxy === args?.firstOrNull()
                    "hashCode" -> System.identityHashCode(proxy)
                    "toString" -> "${clazz.simpleName}@${System.identityHashCode(proxy)}"
                    else -> when (method.returnType) {
                        java.lang.Boolean.TYPE -> false
                        java.lang.Integer.TYPE -> 0
                        java.lang.Long.TYPE -> 0L
                        java.lang.Float.TYPE -> 0f
                        java.lang.Double.TYPE -> 0.0
                        java.lang.Short.TYPE -> 0.toShort()
                        java.lang.Byte.TYPE -> 0.toByte()
                        java.lang.Character.TYPE -> '\u0000'
                        Void.TYPE -> Unit
                        else -> null
                    }
                }
            },
        )
    }

    private class FakeWindowCallback(
        var dispatchKeyEventResult: Boolean = false,
        private val dispatchKeyShortcutResult: Boolean = false,
        private val dispatchTouchResult: Boolean = false,
        private val dispatchTrackballResult: Boolean = false,
        private val dispatchGenericMotionResult: Boolean = false,
        private val dispatchPopulateAccessibilityResult: Boolean = false,
        private val onCreatePanelMenuResult: Boolean = false,
        private val onPreparePanelResult: Boolean = false,
        private val onMenuOpenedResult: Boolean = false,
        private val onMenuItemSelectedResult: Boolean = false,
        private val onSearchRequestedNoArgsResult: Boolean = false,
        private val onSearchRequestedWithEventResult: Boolean = false,
        private val delegate: Window.Callback? = null,
    ) : Window.Callback {
        var dispatchKeyEventCalls: Int = 0
        var lastNullKeyEventForwarded: KeyEvent? = null
        var dispatchKeyShortcutCalls: Int = 0
        var dispatchTouchCalls: Int = 0
        var dispatchTrackballCalls: Int = 0
        var dispatchGenericMotionCalls: Int = 0
        var dispatchPopulateAccessibilityCalls: Int = 0
        var createPanelViewCalls: Int = 0
        var createPanelMenuCalls: Int = 0
        var preparePanelCalls: Int = 0
        var menuOpenedCalls: Int = 0
        var menuItemSelectedCalls: Int = 0
        var windowAttributesChangedCalls: Int = 0
        var contentChangedCalls: Int = 0
        var windowFocusChangedCalls: Int = 0
        var attachedToWindowCalls: Int = 0
        var detachedFromWindowCalls: Int = 0
        var panelClosedCalls: Int = 0
        var searchRequestedNoArgsCalls: Int = 0
        var searchRequestedWithEventCalls: Int = 0
        var startingActionModeCalls: Int = 0
        var startingActionModeWithTypeCalls: Int = 0
        var actionModeStartedCalls: Int = 0
        var actionModeFinishedCalls: Int = 0
        var provideKeyboardShortcutsCalls: Int = 0
        var pointerCaptureChangedCalls: Int = 0

        var lastPanelFeatureId: Int = -1
        var lastClosedPanelFeatureId: Int = -1
        var lastMenu: Menu? = null
        var lastMenuItem: MenuItem? = null
        var lastWindowFocus: Boolean? = null
        var lastActionModeCallback: ActionMode.Callback? = null
        var lastActionModeType: Int = -1
        var lastKeyboardShortcutList: MutableList<KeyboardShortcutGroup>? = null
        var lastKeyboardShortcutMenu: Menu? = null
        var lastKeyboardShortcutDeviceId: Int = -1
        var throwOnContentChanged: RuntimeException? = null

        override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
            dispatchKeyEventCalls += 1
            lastNullKeyEventForwarded = event
            return delegate?.dispatchKeyEvent(event) ?: dispatchKeyEventResult
        }

        override fun dispatchKeyShortcutEvent(event: KeyEvent?): Boolean {
            dispatchKeyShortcutCalls += 1
            return delegate?.dispatchKeyShortcutEvent(event) ?: dispatchKeyShortcutResult
        }

        override fun dispatchTouchEvent(event: MotionEvent?): Boolean {
            dispatchTouchCalls += 1
            return delegate?.dispatchTouchEvent(event) ?: dispatchTouchResult
        }

        override fun dispatchTrackballEvent(event: MotionEvent?): Boolean {
            dispatchTrackballCalls += 1
            return delegate?.dispatchTrackballEvent(event) ?: dispatchTrackballResult
        }

        override fun dispatchGenericMotionEvent(event: MotionEvent?): Boolean {
            dispatchGenericMotionCalls += 1
            return delegate?.dispatchGenericMotionEvent(event) ?: dispatchGenericMotionResult
        }

        override fun dispatchPopulateAccessibilityEvent(event: AccessibilityEvent?): Boolean {
            dispatchPopulateAccessibilityCalls += 1
            return delegate?.dispatchPopulateAccessibilityEvent(event) ?: dispatchPopulateAccessibilityResult
        }

        override fun onCreatePanelView(featureId: Int): View? {
            createPanelViewCalls += 1
            lastPanelFeatureId = featureId
            return delegate?.onCreatePanelView(featureId)
        }

        override fun onCreatePanelMenu(featureId: Int, menu: Menu): Boolean {
            createPanelMenuCalls += 1
            lastMenu = menu
            return delegate?.onCreatePanelMenu(featureId, menu) ?: onCreatePanelMenuResult
        }

        override fun onPreparePanel(featureId: Int, view: View?, menu: Menu): Boolean {
            preparePanelCalls += 1
            lastMenu = menu
            return delegate?.onPreparePanel(featureId, view, menu) ?: onPreparePanelResult
        }

        override fun onMenuOpened(featureId: Int, menu: Menu): Boolean {
            menuOpenedCalls += 1
            lastMenu = menu
            return delegate?.onMenuOpened(featureId, menu) ?: onMenuOpenedResult
        }

        override fun onMenuItemSelected(featureId: Int, item: MenuItem): Boolean {
            menuItemSelectedCalls += 1
            lastMenuItem = item
            return delegate?.onMenuItemSelected(featureId, item) ?: onMenuItemSelectedResult
        }

        override fun onWindowAttributesChanged(attrs: WindowManager.LayoutParams?) {
            windowAttributesChangedCalls += 1
            delegate?.onWindowAttributesChanged(attrs)
        }

        override fun onContentChanged() {
            contentChangedCalls += 1
            throwOnContentChanged?.let { throw it }
            delegate?.onContentChanged()
        }

        override fun onWindowFocusChanged(hasFocus: Boolean) {
            windowFocusChangedCalls += 1
            lastWindowFocus = hasFocus
            delegate?.onWindowFocusChanged(hasFocus)
        }

        override fun onAttachedToWindow() {
            attachedToWindowCalls += 1
            delegate?.onAttachedToWindow()
        }

        override fun onDetachedFromWindow() {
            detachedFromWindowCalls += 1
            delegate?.onDetachedFromWindow()
        }

        override fun onPanelClosed(featureId: Int, menu: Menu) {
            panelClosedCalls += 1
            lastClosedPanelFeatureId = featureId
            lastMenu = menu
            delegate?.onPanelClosed(featureId, menu)
        }

        override fun onSearchRequested(): Boolean {
            searchRequestedNoArgsCalls += 1
            return delegate?.onSearchRequested() ?: onSearchRequestedNoArgsResult
        }

        override fun onSearchRequested(searchEvent: SearchEvent?): Boolean {
            searchRequestedWithEventCalls += 1
            return delegate?.onSearchRequested(searchEvent) ?: onSearchRequestedWithEventResult
        }

        override fun onWindowStartingActionMode(callback: ActionMode.Callback?): ActionMode? {
            startingActionModeCalls += 1
            lastActionModeCallback = callback
            return delegate?.onWindowStartingActionMode(callback)
        }

        override fun onWindowStartingActionMode(callback: ActionMode.Callback?, type: Int): ActionMode? {
            startingActionModeWithTypeCalls += 1
            lastActionModeCallback = callback
            lastActionModeType = type
            return delegate?.onWindowStartingActionMode(callback, type)
        }

        override fun onActionModeStarted(mode: ActionMode?) {
            actionModeStartedCalls += 1
            delegate?.onActionModeStarted(mode)
        }

        override fun onActionModeFinished(mode: ActionMode?) {
            actionModeFinishedCalls += 1
            delegate?.onActionModeFinished(mode)
        }

        override fun onProvideKeyboardShortcuts(
            data: MutableList<KeyboardShortcutGroup>?,
            menu: Menu?,
            deviceId: Int,
        ) {
            provideKeyboardShortcutsCalls += 1
            lastKeyboardShortcutList = data
            lastKeyboardShortcutMenu = menu
            lastKeyboardShortcutDeviceId = deviceId
            delegate?.onProvideKeyboardShortcuts(data, menu, deviceId)
        }

        override fun onPointerCaptureChanged(hasCapture: Boolean) {
            pointerCaptureChangedCalls += 1
            delegate?.onPointerCaptureChanged(hasCapture)
        }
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
