package com.pouchly.app

import com.pouchly.app.core.util.AppError
import com.pouchly.app.core.util.FileUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class FileUtilsTest {

    @Test
    fun normalizeImageMimeType_infersFromNameAndMime() {
        assertEquals("image/jpeg", FileUtils.normalizeImageMimeType("photo.jpg", "image/jpg"))
        assertEquals("image/png", FileUtils.normalizeImageMimeType("diagram.png", "application/octet-stream"))
        assertEquals("image/webp", FileUtils.normalizeImageMimeType("pic.webp", "image/webp"))
        assertEquals("image/gif", FileUtils.normalizeImageMimeType("anim.gif", "image/gif"))
    }

    @Test
    fun hasValidGifHeader_detectsValidAndInvalidHeaders() {
        assertTrue(FileUtils.hasValidGifHeader("GIF89a...".toByteArray(Charsets.US_ASCII)))
        assertTrue(FileUtils.hasValidGifHeader("GIF87a...".toByteArray(Charsets.US_ASCII)))
        assertFalse(FileUtils.hasValidGifHeader("NOTGIF...".toByteArray(Charsets.US_ASCII)))
        assertFalse(FileUtils.hasValidGifHeader(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun readBytesBounded_readsWithinLimit() {
        val data = ByteArray(1024) { 42 }
        val result = FileUtils.readBytesBounded(ByteArrayInputStream(data), 2048)
        assertEquals(1024, result.size)
    }

    @Test(expected = AppError.Validation::class)
    fun readBytesBounded_rejectsOversizedStream() {
        val data = ByteArray(2048) { 1 }
        FileUtils.readBytesBounded(ByteArrayInputStream(data), 1024)
    }

    @Test
    fun readTextBounded_truncatesAtMaxChars() {
        val input = "a".repeat(500)
        val (text, truncated) = FileUtils.readTextBounded(ByteArrayInputStream(input.toByteArray()), 100)
        assertTrue(truncated)
        assertEquals(100, text.length)
    }

    @Test
    fun extractFirstCodeBlock_detectsLanguageAndFilename() {
        val md = """
            Berikut contohnya:
            ```kotlin
            fun greet() = println("Halo")
            ```
        """.trimIndent()
        val result = FileUtils.extractFirstCodeBlock(md)
        assertNotNull(result)
        assertEquals("artefak.kotlin", result!!.first)
        assertEquals("fun greet() = println(\"Halo\")", result.second)
    }
}
