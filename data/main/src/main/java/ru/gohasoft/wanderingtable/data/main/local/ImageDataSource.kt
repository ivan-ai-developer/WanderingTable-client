package ru.gohasoft.wanderingtable.data.main.local

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.util.Base64
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.gohasoft.wanderingtable.core.domain.exception.AppException
import ru.gohasoft.wanderingtable.core.domain.exception.LocalException
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException

internal class ImageDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun encodeNewsImage(imageUri: String): String =
        encode(imageUri, maxEdge = 1600, maxBytes = 2 * 1024 * 1024)

    suspend fun encodeAvatar(imageUri: String): String =
        encode(imageUri, maxEdge = 512, maxBytes = 256 * 1024)

    private suspend fun encode(imageUri: String, maxEdge: Int, maxBytes: Int) = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(imageUri)
            if (uri.scheme != ContentResolver.SCHEME_CONTENT) throw LocalException.NotFound()
            val bitmap = decode(uri, maxEdge)
            try {
                bitmap.encodeJpeg(maxBytes)
            } finally {
                bitmap.recycle()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AppException) {
            throw e
        } catch (_: FileNotFoundException) {
            throw LocalException.NotFound()
        } catch (_: Exception) {
            throw LocalException.Unknown("Failed to prepare the selected image")
        }
    }

    // ImageDecoder applies EXIF orientation and downsamples before allocating the output bitmap.
    private fun decode(uri: Uri, maxEdge: Int): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val size = info.size
            val longest = maxOf(size.width, size.height)
            if (longest > maxEdge) {
                val scale = maxEdge.toDouble() / longest
                decoder.setTargetSize(
                    (size.width * scale).roundToInt().coerceAtLeast(1),
                    (size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }
    }

    private fun Bitmap.encodeJpeg(maxBytes: Int): String {
        val output = ByteArrayOutputStream()
        for (quality in 85 downTo 55 step 15) {
            output.reset()
            if (!compress(Bitmap.CompressFormat.JPEG, quality, output)) {
                throw LocalException.Unknown("JPEG compression failed")
            }
            if (output.size() <= maxBytes) return Base64.getEncoder().encodeToString(output.toByteArray())
        }
        throw NetworkException.PayloadTooLarge()
    }
}
