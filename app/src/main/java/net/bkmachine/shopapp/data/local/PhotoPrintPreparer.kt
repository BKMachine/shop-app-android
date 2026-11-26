package net.bkmachine.shopapp.data.local

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Gets a photo ready to send to the server for printing: turned upright from its
 * EXIF orientation (the PDF on the server ignores EXIF), scaled down so the upload
 * stays small, and re-encoded as JPEG. Also works out when the photo was taken.
 */
object PhotoPrintPreparer {
    /** Long side in pixels; about 240 dpi across a letter page. */
    private const val MAX_LONG_SIDE = 2400
    private const val JPEG_QUALITY = 90

    private val exifDateFormat = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
    private val printDateFormat = SimpleDateFormat("yyyy-MM-dd h:mm a", Locale.US)

    class PreparedPhoto(val jpeg: ByteArray, val timestamp: String)

    fun prepare(file: File): PreparedPhoto {
        val exif = runCatching { ExifInterface(file.absolutePath) }.getOrNull()

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val longSide = max(bounds.outWidth, bounds.outHeight)
        require(longSide > 0) { "This image can't be read." }

        // Decode at a power-of-two reduction first to keep memory low on the scanners.
        var sampleSize = 1
        while (longSide / (sampleSize * 2) >= MAX_LONG_SIDE * 0.8) sampleSize *= 2
        val decoded = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: throw IllegalArgumentException("This image can't be read.")

        val matrix = orientationMatrix(exif)
        val scale = min(1f, MAX_LONG_SIDE.toFloat() / max(decoded.width, decoded.height))
        if (scale < 1f) matrix.postScale(scale, scale)

        val upright = if (matrix.isIdentity) {
            decoded
        } else {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        }

        val jpeg = ByteArrayOutputStream().use { out ->
            upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        }
        if (upright !== decoded) upright.recycle()
        decoded.recycle()

        return PreparedPhoto(jpeg, printDateFormat.format(takenAt(exif, file)))
    }

    private fun orientationMatrix(exif: ExifInterface?): Matrix {
        val matrix = Matrix()
        when (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }
        return matrix
    }

    /** EXIF capture time (camera's local time), else the file's time, else now. */
    private fun takenAt(exif: ExifInterface?, file: File): Date {
        val exifTime = exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?: exif?.getAttribute(ExifInterface.TAG_DATETIME)
        exifTime?.let { value ->
            runCatching { exifDateFormat.parse(value) }.getOrNull()?.let { return it }
        }
        return if (file.lastModified() > 0) Date(file.lastModified()) else Date()
    }
}
