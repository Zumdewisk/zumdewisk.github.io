package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "StorageRepository"
private const val MEAL_IMAGES_DIR = "meal_images"

class StorageRepository(private val context: Context? = null) {

    /**
     * Resizes and compresses a Bitmap to JPEG byte array.
     * Safely converts hardware bitmaps to software ARGB_8888 if needed and never recycles the caller's bitmap.
     */
    private fun compressBitmapToJpeg(bitmap: Bitmap, maxDimension: Int = 1024, quality: Int = 85): ByteArray {
        require(!bitmap.isRecycled) { "Bilden har redan frigjorts ur minnet." }
        val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            bitmap.config == Bitmap.Config.HARDWARE
        val softwareBitmap = if (isHardware || bitmap.config == null) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
                ?: throw IllegalStateException("Kunde inte kopiera hårdvarubild för lagring.")
        } else {
            bitmap
        }

        val width = softwareBitmap.width
        val height = softwareBitmap.height
        val scaledBitmap = try {
            if (width > maxDimension || height > maxDimension) {
                val scale = maxDimension.toFloat() / maxOf(width, height)
                val matrix = Matrix().apply { postScale(scale, scale) }
                Bitmap.createBitmap(softwareBitmap, 0, 0, width, height, matrix, true)
            } else {
                softwareBitmap
            }
        } catch (t: Throwable) {
            if (softwareBitmap !== bitmap && !softwareBitmap.isRecycled) {
                softwareBitmap.recycle()
            }
            throw t
        }

        val outputStream = ByteArrayOutputStream()
        try {
            val ok = scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            if (!ok) {
                throw IllegalStateException("JPEG-komprimering misslyckades.")
            }
            return outputStream.toByteArray()
        } finally {
            if (scaledBitmap !== softwareBitmap && !scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }
            if (softwareBitmap !== bitmap && !softwareBitmap.isRecycled) {
                softwareBitmap.recycle()
            }
        }
    }

    /**
     * Saves a meal photo to internal app storage and returns a local file URI (`file://...`).
     * Cloud Firebase Storage is not provisioned in this project; failures return Result.failure
     * rather than silently returning success.
     */
    suspend fun uploadMealImage(
        bitmap: Bitmap,
        mealId: String = UUID.randomUUID().toString(),
        userId: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val appContext = context?.applicationContext
                ?: return@withContext Result.failure(IllegalStateException("App-kontext saknas för lokal bildlagring."))
            if (bitmap.isRecycled) {
                return@withContext Result.failure(IllegalStateException("Måltidsbilden är inte längre tillgänglig i minnet."))
            }

            val safeMealId = mealId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .ifBlank { UUID.randomUUID().toString() }
            val imageBytes = compressBitmapToJpeg(bitmap)
            val imagesDir = File(appContext.filesDir, MEAL_IMAGES_DIR).apply {
                if (!exists()) mkdirs()
            }
            val tempFile = File(imagesDir, "$safeMealId.jpg.tmp")
            val imageFile = File(imagesDir, "$safeMealId.jpg")
            FileOutputStream(tempFile).use { fos ->
                fos.write(imageBytes)
                fos.flush()
            }
            if (imageFile.exists()) {
                imageFile.delete()
            }
            if (!tempFile.renameTo(imageFile)) {
                tempFile.copyTo(imageFile, overwrite = true)
                tempFile.delete()
            }

            val localUri = Uri.fromFile(imageFile).toString()
            Log.d(TAG, "Meal photo saved locally (${imageBytes.size} bytes): $localUri")
            Result.success(localUri)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to save meal image locally", t)
            Result.failure(if (t is Exception) t else Exception(t.message ?: "Kunde inte spara måltidsbilden lokalt.", t))
        }
    }

    /**
     * Deletes a locally stored meal image (`file://...`) from app internal storage.
     */
    suspend fun deleteMealImage(imageUrl: String?): Boolean = withContext(Dispatchers.IO) {
        val file = resolveLocalImageFile(imageUrl) ?: return@withContext false
        try {
            if (file.exists()) {
                val deleted = file.delete()
                Log.d(TAG, "Deleted local meal image (${file.name}): $deleted")
                deleted
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to delete local meal image ${file.name}", t)
            false
        }
    }

    /**
     * Removes any local meal images not referenced by active meals so orphaned temporary captures don't accumulate.
     */
    suspend fun cleanupOrphanedImages(activeImageUrls: Set<String>): Int = withContext(Dispatchers.IO) {
        val appContext = context?.applicationContext ?: return@withContext 0
        val imagesDir = File(appContext.filesDir, MEAL_IMAGES_DIR)
        if (!imagesDir.exists() || !imagesDir.isDirectory) return@withContext 0

        val activePaths = activeImageUrls.mapNotNull { resolveLocalImageFile(it)?.canonicalPath }.toSet()
        var deletedCount = 0
        imagesDir.listFiles()?.forEach { file ->
            try {
                if (file.isFile && file.canonicalPath !in activePaths) {
                    if (file.delete()) {
                        deletedCount++
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Error cleaning orphan image ${file.name}", t)
            }
        }
        if (deletedCount > 0) {
            Log.d(TAG, "Cleaned up $deletedCount orphaned local meal images.")
        }
        deletedCount
    }

    private fun resolveLocalImageFile(imageUrl: String?): File? {
        if (imageUrl.isNullOrBlank()) return null
        val appContext = context?.applicationContext ?: return null
        val imagesRoot = File(appContext.filesDir, MEAL_IMAGES_DIR).canonicalFile
        return try {
            val uri = Uri.parse(imageUrl)
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                val target = File(uri.path!!).canonicalFile
                if (target.path.startsWith(imagesRoot.path + File.separator)) target else null
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        fun isImageAvailable(imageUrl: String?): Boolean {
            if (imageUrl.isNullOrBlank()) return false
            return try {
                val uri = Uri.parse(imageUrl)
                when (uri.scheme?.lowercase()) {
                    "file" -> !uri.path.isNullOrBlank() && File(uri.path!!).let { it.exists() && it.length() > 0L }
                    "http", "https", "content" -> true
                    else -> false
                }
            } catch (_: Throwable) {
                false
            }
        }
    }
}
