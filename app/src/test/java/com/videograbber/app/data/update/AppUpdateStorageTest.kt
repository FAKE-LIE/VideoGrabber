package com.videograbber.app.data.update

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class AppUpdateStorageTest {

    private lateinit var context: Context
    private lateinit var storage: AppUpdateStorage

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("app_update_state", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        storage = AppUpdateStorage(context)
    }

    @Test
    fun successAndMetadataMissingCachesAreIndependent24HourCaches() {
        val now = 1_700_000_000_000L
        val hour = 60L * 60L * 1000L

        storage.recordSuccess(now)
        assertEquals(now, storage.lastSuccessAt())
        assertNull(storage.lastMetadataMissingAt())
        assertFalse(storage.shouldAutoCheck(now + 23 * hour))
        assertTrue(storage.shouldAutoCheck(now + 25 * hour))

        storage.recordMetadataMissing(now + 2 * hour)
        assertEquals(now, storage.lastSuccessAt())
        assertEquals(now + 2 * hour, storage.lastMetadataMissingAt())
        assertFalse(storage.shouldAutoCheck(now + 20 * hour))
        assertTrue(storage.shouldAutoCheck(now + 27 * hour))

        storage.recordSuccess(now + 3 * hour)
        assertNull(storage.lastMetadataMissingAt())
        assertEquals(now + 3 * hour, storage.lastSuccessAt())
    }
}
