package com.youji.fuellog.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

class ImageException(message: String) : Exception(message)

data class PreparedImage(
    val bytes: ByteArray,
    val width: Int,
    val height: Int,
    val mimeType: String = "image/jpeg"
)

object ImageCompressor {
    const val MAX_FILE_BYTES = 12L * 1024L * 1024L
    private const val MAX_EDGE = 1600
    private const val JPEG_QUALITY = 86

    fun displayName(context: Context, uri: Uri): String {
        var name = "发票.jpg"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index)?.let { name = it }
            }
        }
        return name
    }

    private fun fileSize(context: Context, uri: Uri): Long {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index >= 0 && !cursor.isNull(index)) return cursor.getLong(index)
            }
        }
        return -1L
    }

    fun prepare(context: Context, uri: Uri): PreparedImage {
        val resolver = context.contentResolver
        val type = resolver.getType(uri)?.lowercase().orEmpty()
        if (type.isNotEmpty() && !type.startsWith("image/")) {
            throw ImageException("请选择 JPG、PNG 或 WebP 图片")
        }
        val size = fileSize(context, uri)
        if (size > MAX_FILE_BYTES) {
            throw ImageException("图片不能超过 12 MB，请压缩后重试")
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw ImageException("无法读取这张图片，请换一张 JPG、PNG 或 WebP 图片")
        }

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > 3200) sample *= 2
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        } ?: throw ImageException("无法读取这张图片，请换一张图片")

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }
        val oriented = if (!matrix.isIdentity) {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else decoded

        val scale = min(1f, MAX_EDGE.toFloat() / max(oriented.width, oriented.height))
        val result = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                oriented,
                max(1, (oriented.width * scale).toInt()),
                max(1, (oriented.height * scale).toInt()),
                true
            ).also { if (it != oriented) oriented.recycle() }
        } else oriented

        val output = ByteArrayOutputStream()
        if (!result.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
            result.recycle()
            throw ImageException("图片处理失败，请重试")
        }
        val bytes = output.toByteArray()
        val width = result.width
        val height = result.height
        result.recycle()
        if (bytes.size > MAX_FILE_BYTES) {
            throw ImageException("图片压缩后仍然过大，请换一张图片")
        }
        return PreparedImage(bytes = bytes, width = width, height = height)
    }
}
