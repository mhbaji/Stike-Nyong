package com.mhbaji.stikenyong.data.profiles

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.InputStream
import java.util.UUID

/**
 * Keeps the background pictures people choose. A picked image is shrunk (longest side about 1920 px)
 * and copied into the app's own folder, so it keeps working if the original is moved or deleted.
 * Call [import] and [load] away from the main thread.
 */
class BackgroundStorage(private val context: Context) {

    private val dir: File
        get() = File(context.filesDir, "backgrounds").also { it.mkdirs() }

    /** The saved image file, or null if the name is blank or the file is gone. */
    fun file(name: String): File? =
        name.takeIf { it.isNotBlank() }?.let { File(dir, it) }?.takeIf { it.isFile }

    /** Copies the picked image into the app. Returns the saved file name, or null if it could not be read. */
    fun import(uri: Uri): String? = runCatching {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // With inJustDecodeBounds the decoder returns null on purpose; the size is in [bounds].
        val opened = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
            true
        } ?: return failed("cannot open $uri")
        check(opened)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return failed("not a readable image: $uri")

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_SIDE)
        }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return failed("cannot decode $uri")

        val rotation = resolver.openInputStream(uri)?.use { rotationDegrees(it) } ?: 0
        val bitmap = if (rotation == 0) {
            decoded
        } else {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        }

        val name = UUID.randomUUID().toString() + ".jpg"
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        name
    }.onFailure { Log.e(TAG, "Import failed", it) }.getOrNull()

    private fun failed(reason: String): String? {
        Log.e(TAG, "Import failed: $reason")
        return null
    }

    fun load(name: String): Bitmap? = file(name)?.let { BitmapFactory.decodeFile(it.path) }

    /** Deletes every saved image that no profile uses any more. */
    fun cleanup(inUse: Set<String>) {
        dir.listFiles()?.filter { it.name !in inUse }?.forEach { it.delete() }
    }

    private fun rotationDegrees(stream: InputStream): Int =
        when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

    companion object {
        const val MAX_SIDE = 1920
        private const val TAG = "BackgroundStorage"

        /** Largest power of two that still leaves the longest side at [maxSide] or more. */
        fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
            var sample = 1
            while (maxOf(width, height) / (sample * 2) >= maxSide) sample *= 2
            return sample
        }
    }
}
