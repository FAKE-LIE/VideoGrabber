package com.videograbber.app.download

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets

/**
 * Builds Android Motion Photo 1.0 files: a JPEG primary image with XMP
 * container metadata and the MP4 bytes appended after the JPEG EOI.
 */
object MotionPhotoBuilder {

    private const val XMP_NAMESPACE = "http://ns.adobe.com/xap/1.0/\u0000"

    fun compose(
        stillFile: File,
        videoFile: File,
        outputFile: File,
    ) {
        if (!stillFile.isFile || stillFile.length() <= 0L) {
            throw IOException("Missing still image")
        }
        if (!videoFile.isFile || videoFile.length() <= 0L) {
            throw IOException("Missing live video")
        }
        val stillBytes = normalizeToJpeg(stillFile.readBytes())
        val videoBytes = videoFile.readBytes()
        val videoLength = videoBytes.size.toLong()
        val xmp = buildXmp(videoLength).toByteArray(StandardCharsets.UTF_8)
        val namespaceBytes = XMP_NAMESPACE.toByteArray(StandardCharsets.US_ASCII)
        val app1DataLength = 2 + namespaceBytes.size + xmp.size
        if (app1DataLength > 0xFFFF) {
            throw IOException("Motion Photo XMP is too large")
        }
        if (stillBytes.size < 2 || stillBytes[0] != 0xFF.toByte() || stillBytes[1] != 0xD8.toByte()) {
            throw IOException("Still image is not JPEG")
        }

        val output = ByteArrayOutputStream(stillBytes.size + xmp.size + videoBytes.size + 8)
        output.write(0xFF)
        output.write(0xD8)
        output.write(0xFF)
        output.write(0xE1)
        output.write((app1DataLength shr 8) and 0xFF)
        output.write(app1DataLength and 0xFF)
        output.write(namespaceBytes)
        output.write(xmp)
        output.write(stillBytes, 2, stillBytes.size - 2)
        output.write(videoBytes)

        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { stream ->
            stream.write(output.toByteArray())
        }
    }

    private fun normalizeToJpeg(bytes: ByteArray): ByteArray {
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) {
            return bytes
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IOException("Unable to decode still image")
        return try {
            ByteArrayOutputStream().use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)) {
                    throw IOException("Unable to encode still image as JPEG")
                }
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun buildXmp(videoLength: Long): String {
        val timestamp = 0L
        return "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\" x:xmptk=\"Adobe XMP Core\">" +
            "<rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">" +
            "<rdf:Description rdf:about=\"\" " +
            "xmlns:GCamera=\"http://ns.google.com/photos/1.0/camera/\" " +
            "xmlns:Container=\"http://ns.google.com/photos/1.0/container/\" " +
            "xmlns:Item=\"http://ns.google.com/photos/1.0/container/item/\" " +
            "GCamera:MicroVideo=\"1\" " +
            "GCamera:MicroVideoVersion=\"1\" " +
            "GCamera:MicroVideoOffset=\"$videoLength\" " +
            "GCamera:MicroVideoPresentationTimestampUs=\"$timestamp\" " +
            "GCamera:MotionPhoto=\"1\" " +
            "GCamera:MotionPhotoVersion=\"1\" " +
            "GCamera:MotionPhotoPresentationTimestampUs=\"$timestamp\">" +
            "<Container:Directory><rdf:Seq>" +
            "<rdf:li rdf:parseType=\"Resource\">" +
            "<Container:Item Item:Mime=\"image/jpeg\" Item:Semantic=\"Primary\" Item:Length=\"0\" Item:Padding=\"0\"/>" +
            "</rdf:li>" +
            "<rdf:li rdf:parseType=\"Resource\">" +
            "<Container:Item Item:Mime=\"video/mp4\" Item:Semantic=\"MotionPhoto\" Item:Length=\"$videoLength\" Item:Padding=\"0\"/>" +
            "</rdf:li>" +
            "</rdf:Seq></Container:Directory>" +
            "</rdf:Description>" +
            "</rdf:RDF>" +
            "</x:xmpmeta>"
    }
}
