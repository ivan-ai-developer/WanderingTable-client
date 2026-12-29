package ru.gohasoft.wanderingtable.core.image

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.MediaStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.Base64
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ImageDataSourceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun pickedImageIsResizedAndConvertedToJpeg() = runBlocking {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        val resolver = context.contentResolver
        // Keep this test-owned item private and never publish it to the gallery.
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "news-cover-test.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
        try {
            val bitmap = Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888)
            checkNotNull(resolver.openOutputStream(uri)).use {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            bitmap.recycle()
            val images = ImageDataSource(context)
            val encoded = images.encode(uri.toString(), maxEdge = 1600, maxBytes = 2 * 1024 * 1024)
            val jpeg = Base64.getDecoder().decode(encoded)
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, options)
            assertEquals("image/jpeg", options.outMimeType)
            assertEquals(1600, options.outWidth)
            assertEquals(800, options.outHeight)
            assertTrue(jpeg.size <= 2 * 1024 * 1024)

            val avatar = Base64.getDecoder().decode(images.encode(uri.toString(), maxEdge = 512, maxBytes = 256 * 1024))
            BitmapFactory.decodeByteArray(avatar, 0, avatar.size, options)
            assertEquals("image/jpeg", options.outMimeType)
            assertEquals(512, options.outWidth)
            assertEquals(256, options.outHeight)
            assertTrue(avatar.size <= 256 * 1024)
        } finally {
            resolver.delete(uri, null, null)
        }
    }
}
