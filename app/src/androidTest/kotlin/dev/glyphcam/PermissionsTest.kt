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
    @Test fun onlyTheCameraIsRequested() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val info = context.packageManager.getPackageInfo(
            context.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
        )
        val requested = info.requestedPermissions.orEmpty().filter { it.startsWith("android.") }
        assertEquals(listOf("android.permission.CAMERA"), requested)
    }
}
