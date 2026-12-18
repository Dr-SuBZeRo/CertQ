package com.certq.core.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID

enum class InstituteAssetKind(
    val filePrefix: String,
    val maxWidthPx: Int,
    val maxHeightPx: Int,
) {
    LOGO("logo", 1024, 1024),
    CUSTOM_HEADER("header", 1600, 600),
}

object InstituteMediaAssetManager {
    const val MAX_INPUT_BYTES = 5 * 1024 * 1024 // 5 MB
    const val MAX_DIMENSION_PX = 4096
    const val MIN_DIMENSION_PX = 32

    private val PNG_MAGIC = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
    )

    fun isPngBytes(bytes: ByteArray): Boolean =
        bytes.size >= PNG_MAGIC.size && PNG_MAGIC.indices.all { bytes[it] == PNG_MAGIC[it] }

    fun isJpegBytes(bytes: ByteArray): Boolean =
        bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()

    fun importFromUri(
        context: Context,
        uri: Uri,
        kind: InstituteAssetKind,
    ): Result<String> = runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { readBounded(it) }
            ?: throw IllegalArgumentException("Unable to read selected image file.")
        importFromBytes(context, rawBytes, kind).getOrThrow()
    }

    fun importFromBytes(
        context: Context,
        rawBytes: ByteArray,
        kind: InstituteAssetKind,
    ): Result<String> = runCatching {
        require(rawBytes.isNotEmpty()) { "Selected image file is empty." }
        require(rawBytes.size <= MAX_INPUT_BYTES) {
            "Image exceeds maximum allowed size of 5 MB."
        }
        val isPng = isPngBytes(rawBytes)
        val isJpeg = isJpegBytes(rawBytes)
        require(isPng || isJpeg) {
            "Only PNG and JPEG images are supported."
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        require(srcW >= MIN_DIMENSION_PX && srcH >= MIN_DIMENSION_PX) {
            "Image is too small or corrupted (minimum ${MIN_DIMENSION_PX}×${MIN_DIMENSION_PX} px)."
        }
        require(srcW <= MAX_DIMENSION_PX && srcH <= MAX_DIMENSION_PX) {
            "Image dimensions exceed ${MAX_DIMENSION_PX}×${MAX_DIMENSION_PX} px."
        }

        val sampleSize = calculateInSampleSize(srcW, srcH, kind.maxWidthPx, kind.maxHeightPx)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw IllegalStateException("Unable to decode selected image.")

        val scaled = scaleToFit(decoded, kind.maxWidthPx, kind.maxHeightPx)
        if (scaled !== decoded) decoded.recycle()

        val dir = File(context.filesDir, "institute_assets").apply { mkdirs() }
        val ext = if (isPng) "png" else "jpg"
        val target = File(dir, "${kind.filePrefix}_${UUID.randomUUID()}.$ext")
        try {
            // Re-encoding strips all EXIF/metadata from the original image.
            target.outputStream().use { out ->
                val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val ok = scaled.compress(format, 92, out)
                check(ok) { "Failed to write processed image." }
            }
        } finally {
            scaled.recycle()
        }
        target.absolutePath
    }

    fun decodeThumbnail(path: String?, maxDim: Int = 240): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    private fun readBounded(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            require(total <= MAX_INPUT_BYTES) { "Image exceeds maximum allowed size of 5 MB." }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleToFit(bitmap: Bitmap, maxW: Int, maxH: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxW && h <= maxH) return bitmap
        val ratio = minOf(maxW.toFloat() / w.toFloat(), maxH.toFloat() / h.toFloat())
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
