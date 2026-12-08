package org.latinteacher.app

import android.app.Application
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ManifestTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    /**
     * Offline only (decision 8): the app as it is built, with what its libraries bring into the manifest, asks
     * Android for nothing. The one permission it names is its own, which androidx adds and which opens nothing.
     * The smoke test of the verify skill reads the same from the built package.
     */
    @Test
    fun theBuiltAppAsksForNoPermission() {
        val asked = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toList()
        assertEquals(listOf("${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"), asked)
    }
}
