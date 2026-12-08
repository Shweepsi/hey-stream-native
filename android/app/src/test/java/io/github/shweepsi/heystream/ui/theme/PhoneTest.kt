package io.github.shweepsi.heystream.ui.theme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.shweepsi.heystream.ui.Device
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment

/**
 * Plein écran au téléphone (`MainActivity`) : seul un téléphone est concerné,
 * ni la tablette ni la TV.
 */
@RunWith(AndroidJUnit4::class)
class PhoneTest {
    private fun isPhone(device: Device): Boolean {
        RuntimeEnvironment.setQualifiers(device.qualifiers)
        return ApplicationProvider.getApplicationContext<Context>().isPhone()
    }

    @Test
    fun phoneIsPhone() {
        assertTrue(isPhone(Device.Phone))
    }

    @Test
    fun tabletIsNotPhone() {
        assertFalse(isPhone(Device.Tablet))
    }

    @Test
    fun tvIsNotPhone() {
        assertFalse(isPhone(Device.Tv))
    }
}
