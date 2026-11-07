package dev.namnv.rexc.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlin.math.roundToInt

/** The longest side of an image sent to a server; agents scale bigger ones down anyway. */
private const val MAX_EDGE = 2048
private const val JPEG_QUALITY = 90

/** Turns a picked or pasted image into the JPEG that goes to the server. */
class ImageEncoder @Inject constructor(@ApplicationContext private val context: Context) {
  /**
   * [uri] as a JPEG whose long side is at most [MAX_EDGE] px, upright as the photo's EXIF says.
   * Blocking: call it off the main thread. Throws IOException when the image can't be read.
   */
  fun jpeg(uri: Uri): ByteArray {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
      val w = info.size.width
      val h = info.size.height
      val scale = MAX_EDGE.toFloat() / maxOf(w, h)
      if (scale < 1f) {
        decoder.setTargetSize((w * scale).roundToInt().coerceAtLeast(1), (h * scale).roundToInt().coerceAtLeast(1))
      }
      // A hardware bitmap can't be compressed.
      decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
    return try {
      ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }.toByteArray()
    } finally {
      bitmap.recycle()
    }
  }
}
