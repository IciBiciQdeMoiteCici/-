package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Base64
import androidx.compose.ui.graphics.asAndroidBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream

/** Anybody can save a listing with a photo, so the app must be able to show a list with any photo in it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImageUtilsTest {

    private fun stored(picture: ByteArray) = "data:image/jpeg;base64," + Base64.encodeToString(picture, Base64.NO_WRAP)

    private fun photo(width: Int, height: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        for (x in 0 until width) bitmap.setPixel(x, height / 2, Color.rgb(x % 256, 90, 200))
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 72, it) }.toByteArray()
    }

    /** One colour, written without holding the picture in memory. However large it is, the text stays short. */
    private fun emptyPicture(side: Int): ByteArray {
        val out = ByteArrayOutputStream()
        fun part(name: String, content: ByteArray) = DataOutputStream(out).run {
            val named = name.toByteArray() + content
            writeInt(content.size)
            write(named)
            writeInt(CRC32().apply { update(named) }.value.toInt())
        }
        out.write(byteArrayOf(137.toByte(), 80, 78, 71, 13, 10, 26, 10))
        val header = ByteArrayOutputStream()
        DataOutputStream(header).run { writeInt(side); writeInt(side); write(byteArrayOf(1, 0, 0, 0, 0)) }
        part("IHDR", header.toByteArray())
        val rows = ByteArrayOutputStream()
        DeflaterOutputStream(rows).use { row -> repeat(side) { row.write(ByteArray(1 + (side + 7) / 8)) } }
        part("IDAT", rows.toByteArray())
        part("IEND", ByteArray(0))
        return out.toByteArray()
    }

    @Test
    fun `a photo of the app is shown exactly as it is stored`() {
        val bytes = photo(640, 480)
        val expected = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        val shown = decodeBase64Image(stored(bytes))!!.asAndroidBitmap()
        assertEquals(640 to 480, shown.width to shown.height)
        assertTrue(expected.sameAs(shown))
        // Also without the words in front of it.
        assertTrue(expected.sameAs(decodeBase64Image(Base64.encodeToString(bytes, Base64.DEFAULT))!!.asAndroidBitmap()))
    }

    @Test
    fun `a large photo becomes smaller while it is read`() {
        val shown = decodeBase64Image(stored(photo(4000, 1000)))!!
        assertEquals(1000 to 250, shown.width to shown.height)
    }

    @Test
    fun `a picture that would fill the memory is not shown`() {
        val bomb = stored(emptyPicture(20_000))
        assertTrue("${bomb.length} characters", bomb.length < 200_000)
        assertNull(decodeBase64Image(bomb))
        assertNull(decodeBase64Image(stored(emptyPicture(4_097))))
        // The picture itself is a correct one: a smaller one of the same kind is shown.
        assertEquals(1024, decodeBase64Image(stored(emptyPicture(4_096)))!!.width)
    }

    @Test
    fun `a text that is no photo is not shown`() {
        for (text in listOf("", "data:image/jpeg;base64,", "Това не е снимка", "data:image/png;base64,AAAA", "https://example.com/a.jpg")) assertNull(decodeBase64Image(text))
    }
}
