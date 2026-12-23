package io.github.shweepsi.heystream.ui.theme

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.shweepsi.heystream.ui.Device
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/**
 * Plein écran au téléphone (`MainActivity`) : seul un téléphone est concerné,
 * ni la tablette ni la TV.
 */
@RunWith(AndroidJUnit4::class)
class PhoneTest {
    /**
     * [leanback] : ce que déclare une vraie TV, et que `isTelevision()` lit
     * déjà ; ainsi le test ne dépend pas de ce que Robolectric déduit du
     * qualificatif `television` pour `UiModeManager`.
     */
    private fun isPhone(device: Device, leanback: Boolean): Boolean {
        RuntimeEnvironment.setQualifiers(device.qualifiers)
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.packageManager).setSystemFeature(PackageManager.FEATURE_LEANBACK, leanback)
        return context.isPhone()
    }

    @Test
    fun phoneIsPhone() {
        assertTrue(isPhone(Device.Phone, leanback = false))
    }

    @Test
    fun tabletIsNotPhone() {
        assertFalse(isPhone(Device.Tablet, leanback = false))
    }

    @Test
    fun tvIsNotPhone() {
        assertFalse(isPhone(Device.Tv, leanback = true))
    }
}
