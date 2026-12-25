package com.thorstoll.app.tools

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

data class CropBox(val l: Float, val t: Float, val r: Float, val b: Float) {
    fun moved(dx: Float, dy: Float): CropBox {
        var nl = l + dx
        var nr = r + dx
        var nt = t + dy
        var nb = b + dy
        if (nl < 0f) {
            nr -= nl
            nl = 0f
        }
        if (nr > 1f) {
            nl -= nr - 1f
            nr = 1f
        }
        if (nt < 0f) {
            nb -= nt
            nt = 0f
        }
        if (nb > 1f) {
            nt -= nb - 1f
            nb = 1f
        }
        return CropBox(nl.coerceIn(0f, 0.88f), nt.coerceIn(0f, 0.88f), nr.coerceIn(0.12f, 1f), nb.coerceIn(0.12f, 1f))
    }
}

data class ImageOut(val bytes: ByteArray, val mime: String, val ext: String)

object ImagePipe {
    fun fileSize(resolver: ContentResolver, uri: Uri): Long {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (index >= 0 && cursor.moveToFirst() && !cursor.isNull(index)) {
                return cursor.getLong(index)
            }
        }
        return -1L
    }

    fun decode(resolver: ContentResolver, uri: Uri): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        val cap = 2400
        var width = bounds.outWidth
        var height = bounds.outHeight
        if (width <= 0 || height <= 0) error("decode")
        while (width / sample > cap || height / sample > cap) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: error("decode")
    }

    fun render(src: Bitmap, crop: CropBox, maxEdge: Int, quality: Int, format: String): ImageOut {
        val left = (crop.l * src.width).toInt().coerceIn(0, src.width - 2)
        val top = (crop.t * src.height).toInt().coerceIn(0, src.height - 2)
        val right = (crop.r * src.width).toInt().coerceIn(left + 1, src.width)
        val bottom = (crop.b * src.height).toInt().coerceIn(top + 1, src.height)
        val cropped = Bitmap.createBitmap(src, left, top, right - left, bottom - top)
        val edge = max(cropped.width, cropped.height).toFloat()
        val scale = min(1f, maxEdge / edge)
        val scaled = if (scale < 0.999f) {
            Bitmap.createScaledBitmap(
                cropped,
                (cropped.width * scale).toInt().coerceAtLeast(1),
                (cropped.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            cropped
        }
        val mime: String
        val ext: String
        val compress: Bitmap.CompressFormat
        val q: Int
        when (format) {
            "png" -> {
                mime = "image/png"
                ext = "png"
                compress = Bitmap.CompressFormat.PNG
                q = 100
            }
            "webp" -> {
                mime = "image/webp"
                ext = "webp"
                compress = webp()
                q = quality
            }
            else -> {
                mime = "image/jpeg"
                ext = "jpg"
                compress = Bitmap.CompressFormat.JPEG
                q = quality
            }
        }
        val target = if (compress == Bitmap.CompressFormat.JPEG) flatten(scaled) else scaled
        val bos = ByteArrayOutputStream()
        target.compress(compress, q, bos)
        return ImageOut(bos.toByteArray(), mime, ext)
    }

    private fun flatten(src: Bitmap): Bitmap {
        if (!src.hasAlpha()) return src
        val flat = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(flat)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(src, 0f, 0f, null)
        return flat
    }

    @Suppress("DEPRECATION")
    private fun webp(): Bitmap.CompressFormat {
        return if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
    }
}

fun formatBytes(n: Long): String {
    if (n < 0) return "—"
    if (n < 1024) return "$n B"
    val kb = n / 1024.0
    if (kb < 1024) return String.format(java.util.Locale.US, "%.0f KB", kb)
    return String.format(java.util.Locale.US, "%.2f MB", kb / 1024.0)
}
