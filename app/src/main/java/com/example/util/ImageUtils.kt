package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import com.example.R
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageUtils {

    const val SAMPLE_LEFT_PATH = "sample://left"
    const val SAMPLE_RIGHT_PATH = "sample://right"

    private fun palmsDir(context: Context): File =
        File(context.filesDir, "palms").apply { mkdirs() }

    fun createTempCaptureFile(context: Context): File {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        return File(dir, "capture_${UUID.randomUUID()}.jpg")
    }

    /**
     * Decodes [uri], applies EXIF rotation into upright pixel coordinates,
     * downscales to max 1600px on longest side, and saves to internal app storage.
     */
    fun saveNormalizedPalmFromUri(context: Context, uri: Uri, tag: String): String {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to read selected image")
        val tempFile = createTempCaptureFile(context)
        tempFile.writeBytes(rawBytes)
        return try {
            saveNormalizedPalmFromFile(context, tempFile, tag)
        } finally {
            tempFile.delete()
        }
    }

    /**
     * Reads [sourceFile], applies EXIF orientation into upright pixels,
     * scales to max 1600px, and stores in filesDir/palms/.
     */
    fun saveNormalizedPalmFromFile(context: Context, sourceFile: File, tag: String): String {
        val orientation = runCatching {
            ExifInterface(sourceFile.absolutePath)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1600, 1600)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts)
            ?: throw IllegalStateException("Unable to decode palm image")

        val rotated = applyExifRotation(decoded, orientation)
        if (rotated !== decoded) decoded.recycle()

        val scaled = scaleDownIfNeeded(rotated, 1600)
        if (scaled !== rotated) rotated.recycle()

        val destFile = File(palmsDir(context), "${tag}_${UUID.randomUUID()}.jpg")
        FileOutputStream(destFile).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        scaled.recycle()
        return destFile.absolutePath
    }

    fun loadBitmapForDisplay(context: Context, path: String, maxDim: Int = 1600): Bitmap? {
        return when (path) {
            SAMPLE_LEFT_PATH -> decodeSampleResource(context, R.drawable.img_sample_palm_left, maxDim)
            SAMPLE_RIGHT_PATH -> decodeSampleResource(context, R.drawable.img_sample_palm_right, maxDim)
            else -> {
                val file = File(path)
                if (!file.exists()) return null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
                }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }
        }
    }

    fun encodeBitmapToBase64Jpeg(bitmap: Bitmap, maxDim: Int = 1024, quality: Int = 85): String {
        val scaled = scaleDownIfNeeded(bitmap, maxDim)
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        if (scaled !== bitmap) scaled.recycle()
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    fun deleteFileIfLocal(path: String) {
        if (path.startsWith("sample://") || path.isBlank()) return
        runCatching { File(path).delete() }
    }

    fun deleteAllPalmFiles(context: Context) {
        runCatching { palmsDir(context).deleteRecursively() }
        runCatching { File(context.cacheDir, "captures").deleteRecursively() }
        runCatching { File(context.cacheDir, "exports").deleteRecursively() }
    }

    private fun decodeSampleResource(context: Context, resId: Int, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
        }
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
