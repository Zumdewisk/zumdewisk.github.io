package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.StorageRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StorageRepositoryTest {

    @Test
    fun uploadMealImage_withoutContext_returnsFailure() = runTest {
        val repo = StorageRepository(context = null)
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        val res = repo.uploadMealImage(bmp, mealId = "no_ctx")
        assertTrue(res.isFailure)
    }

    @Test
    fun uploadMealImage_withRecycledBitmap_returnsFailure() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = StorageRepository(context)
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        bmp.recycle()

        val res = repo.uploadMealImage(bmp, mealId = "recycled_test")
        assertTrue(res.isFailure)
    }

    @Test
    fun uploadDeleteAndCleanupOrphans_manageLocalFilesSafely() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = StorageRepository(context)

        val bmp1 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val bmp2 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)

        val uri1 = repo.uploadMealImage(bmp1, mealId = "meal_active").getOrThrow()
        val uri2 = repo.uploadMealImage(bmp2, mealId = "meal_orphan").getOrThrow()

        assertTrue(StorageRepository.isImageAvailable(uri1))
        assertTrue(StorageRepository.isImageAvailable(uri2))

        val cleaned = repo.cleanupOrphanedImages(activeImageUrls = setOf(uri1))
        assertEquals(1, cleaned)
        assertTrue(StorageRepository.isImageAvailable(uri1))
        assertFalse(StorageRepository.isImageAvailable(uri2))

        val deletedActive = repo.deleteMealImage(uri1)
        assertTrue(deletedActive)
        assertFalse(StorageRepository.isImageAvailable(uri1))
    }

    @Test
    fun isImageAvailable_rejectsMissingFileAndBlankStrings() {
        assertFalse(StorageRepository.isImageAvailable(""))
        assertFalse(StorageRepository.isImageAvailable("   "))
        assertFalse(StorageRepository.isImageAvailable("file:///non/existent/path/photo.jpg"))
        assertTrue(StorageRepository.isImageAvailable("https://example.com/meal.jpg"))
    }
}
