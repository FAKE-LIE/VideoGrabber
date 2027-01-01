package com.videograbber.app.download

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class MotionPhotoBuilderTest {
    @Test
    fun composesJpegXmpAndAppendedMp4() {
        val dir = Files.createTempDirectory("motion-photo-test").toFile()
        try {
            val jpeg = byteArrayOf(
                0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte(),
            )
            val video = byteArrayOf(
                0x00, 0x00, 0x00, 0x18, 'f'.code.toByte(), 't'.code.toByte(),
                'y'.code.toByte(), 'p'.code.toByte(), 0x69, 0x73, 0x6F, 0x6D,
            )
            val stillFile = dir.resolve("still.jpg").apply { writeBytes(jpeg) }
            val videoFile = dir.resolve("video.mp4").apply { writeBytes(video) }
            val output = dir.resolve("out.MP.jpg")

            MotionPhotoBuilder.compose(stillFile, videoFile, output)

            val bytes = output.readBytes()
            assertArrayEquals(video, bytes.copyOfRange(bytes.size - video.size, bytes.size))
            val text = bytes.toString(Charsets.ISO_8859_1)
            assertTrue(text.contains("GCamera:MotionPhoto=\"1\""))
            assertTrue(text.contains("GCamera:MotionPhotoVersion=\"1\""))
            assertTrue(text.contains("GCamera:MicroVideoOffset=\"${video.size}\""))
            assertTrue(text.contains("Item:Semantic=\"Primary\""))
            assertTrue(text.contains("Item:Semantic=\"MotionPhoto\""))
            assertTrue(text.contains("Item:Length=\"${video.size}\""))
        } finally {
            dir.deleteRecursively()
        }
    }
}
