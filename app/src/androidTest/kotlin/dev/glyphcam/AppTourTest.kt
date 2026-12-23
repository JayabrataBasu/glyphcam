package dev.glyphcam

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Registry
import dev.glyphcam.photo.CropBox
import dev.glyphcam.ui.EditorViewModel
import dev.glyphcam.ui.Screen
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Walks through the real app with a made-up photo and saves a screenshot of each screen. */
@RunWith(AndroidJUnit4::class)
class AppTourTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val folder = File(context.filesDir, "looks").apply { mkdirs() }

    /** Lets the test run while the phone is locked: the app shows over the lock screen, which stays locked. */
    private val showWhenLocked = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityPreCreated(activity: Activity, state: Bundle?) {
            activity.setShowWhenLocked(true)
            activity.setTurnScreenOn(true)
        }
        override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    @Before fun register() = (context.applicationContext as Application).registerActivityLifecycleCallbacks(showWhenLocked)
    @After fun unregister() = (context.applicationContext as Application).unregisterActivityLifecycleCallbacks(showWhenLocked)

    private fun screenshot(name: String) {
        instrumentation.waitForIdleSync()
        Thread.sleep(400)
        val shot = instrumentation.uiAutomation.takeScreenshot() ?: return
        File(folder, "screen-$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun <T> ActivityScenario<MainActivity>.vm(block: (EditorViewModel) -> T): T {
        var result: T? = null
        onActivity { result = block(ViewModelProvider(it)[EditorViewModel::class.java]) }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    private fun ActivityScenario<MainActivity>.waitFor(what: String, condition: (EditorViewModel) -> Boolean) {
        val end = System.currentTimeMillis() + 5000
        while (!vm(condition)) {
            assertTrue("timed out waiting for $what", System.currentTimeMillis() < end)
            Thread.sleep(20)
        }
    }

    @Test fun startCropEditRotate() {
        val file = File(context.cacheDir, "tour.png")
        file.outputStream().use { testScene().compress(Bitmap.CompressFormat.PNG, 100, it) }
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            screenshot("0-start")
            app.vm { it.open(Uri.fromFile(file)) }
            app.waitFor("the crop screen") { it.screen == Screen.CROP }
            screenshot("1-crop")
            app.vm { it.crop(CropBox(0, 0, 1200, 1500, 0)) }
            app.waitFor("a preview") { it.preview != null }
            app.vm { it.edit("backdrop", "Solid Black"); it.edit("size", 22); it.commit() }
            app.waitFor("a thumbnail of every style") { it.thumbnails.size == Registry.styles.size }
            screenshot("2-editor")
            app.vm { it.chooseStyle("keycap"); it.edit("accentOn", true); it.commit() }
            screenshot("3-keycap")
            app.vm { it.chooseStyle("ledmatrix"); it.edit("size", 24); it.commit() }
            screenshot("4-led")
            app.vm { it.chooseStyle("characters"); it.edit("size", 22); it.commit() }
            app.recreate()
            app.waitFor("the preview after a restart") { it.preview != null && it.screen == Screen.EDIT }
            assertEquals(22, app.vm { it.state.values.int("size") })
        }
    }
}
