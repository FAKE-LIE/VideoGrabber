package com.videograbber.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.videograbber.app.R
import com.videograbber.app.i18n.AppLanguageManager
import org.junit.Assert.assertFalse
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
class LogStoreRedactionTest {

    private lateinit var context: Context

    private val classicToken = "ghp_" + "1234567890abcdef".repeat(3)
    private val fineGrainedToken = "github_pat_" + "abcDEF0123456789".repeat(5)
    private val marker = "<redacted>"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        LogStore.clear(context)
    }

    @Test
    fun exceptionMessageAndCauseAreRedactedWhenStored() {
        LogStore.add(
            context = context,
            level = "ERROR",
            category = "Network",
            message = "request failed",
            error = IllegalStateException(
                "Authorization: Bearer $classicToken\n" +
                    "https://example.com/play?token=$fineGrainedToken"
            )
        )

        val stored = LogStore.getAll(context).first().message
        val localizedMarker = AppLanguageManager.localizedContext(context)
            .getString(R.string.log_redacted)

        assertFalse(stored.contains("ghp_"))
        assertFalse(stored.contains("github_pat_"))
        assertTrue(stored.contains("Authorization: $localizedMarker"))
        assertTrue(stored.contains("token=$localizedMarker"))
    }

    @Test
    fun authorizationHeaderIsRedacted() {
        val output = LogStore.redact(
            "Authorization: Bearer $classicToken",
            marker
        )

        assertFalse(output.contains("ghp_"))
        assertTrue(output.contains("Authorization: $marker"))
    }

    @Test
    fun urlParametersAreRedacted() {
        val output = LogStore.redact(
            "https://example.com/play?token=$classicToken&quality=high",
            marker
        )

        assertFalse(output.contains("ghp_"))
        assertTrue(output.contains("token=$marker"))
        assertTrue(output.contains("quality=high"))
    }

    @Test
    fun multipleTokensOnOneLineAreAllRedacted() {
        val output = LogStore.redact(
            "classic=$classicToken fine=$fineGrainedToken",
            marker
        )

        assertFalse(output.contains("ghp_"))
        assertFalse(output.contains("github_pat_"))
        assertTrue(output.contains("classic=$marker"))
        assertTrue(output.contains("fine=$marker"))
    }
}
