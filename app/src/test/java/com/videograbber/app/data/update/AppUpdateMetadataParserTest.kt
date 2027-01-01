package com.videograbber.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class AppUpdateMetadataParserTest {

    @Test
    fun parsesValidMetadata() {
        val result = AppUpdateMetadataParser.parse(
            validJson().toByteArray()
        )
        assertTrue(result is AppUpdateMetadataParser.Result.Valid)
        val metadata = (result as AppUpdateMetadataParser.Result.Valid).metadata
        assertEquals(12, metadata.versionCode)
        assertEquals("2.2.0", metadata.versionName)
        assertEquals("测试说明", metadata.releaseNotesZh)
        assertEquals("Test notes", metadata.releaseNotesEn)
    }

    @Test
    fun rejectsUnknownSchemaVersion() {
        val result = AppUpdateMetadataParser.parse(
            validJson(schemaVersion = 2).toByteArray()
        )
        assertEquals(
            AppUpdateError.UNSUPPORTED_SCHEMA,
            (result as AppUpdateMetadataParser.Result.Failed).error
        )
    }

    @Test
    fun rejectsMissingOrInvalidFields() {
        assertEquals(
            AppUpdateError.INVALID_METADATA,
            (AppUpdateMetadataParser.parse("{}".toByteArray())
                as AppUpdateMetadataParser.Result.Failed).error
        )
        assertEquals(
            AppUpdateError.INVALID_METADATA,
            (AppUpdateMetadataParser.parse(
                validJson(versionCode = 0).toByteArray()
            ) as AppUpdateMetadataParser.Result.Failed).error
        )
        assertEquals(
            AppUpdateError.INVALID_METADATA,
            (AppUpdateMetadataParser.parse(
                validJson(english = " ").toByteArray()
            ) as AppUpdateMetadataParser.Result.Failed).error
        )
    }

    private fun validJson(
        schemaVersion: Int = 1,
        versionCode: Int = 12,
        english: String = "Test notes",
    ): String = """
        {
          "schemaVersion": $schemaVersion,
          "versionCode": $versionCode,
          "versionName": "2.2.0",
          "releaseNotes": {
            "zh-CN": "测试说明",
            "en": "$english"
          }
        }
    """.trimIndent()
}
