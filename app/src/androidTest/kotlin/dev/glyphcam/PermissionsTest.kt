package dev.glyphcam

import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The app is offline: libraries must not add permissions of their own. */
@RunWith(AndroidJUnit4::class)
class PermissionsTest {
    /** The editor has no room for the picture when the phone is on its side. */
    @Test fun theAppStaysUpright() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val info = context.packageManager.getActivityInfo(
            android.content.ComponentName(context, MainActivity::class.java), PackageManager.ComponentInfoFlags.of(0),
        )
        assertEquals(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, info.screenOrientation)
    }

    @Test fun onlyTheCameraIsRequested() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val info = context.packageManager.getPackageInfo(
            context.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
        )
        val requested = info.requestedPermissions.orEmpty().filter { it.startsWith("android.") }
        assertEquals(listOf("android.permission.CAMERA"), requested)
    }
}
