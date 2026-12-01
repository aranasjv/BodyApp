package com.improvement.bodyapp.feature.food.data

import app.cash.turbine.test
import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.core.network.GeminiVisionClient
import com.improvement.bodyapp.data.local.GroceryChecklistDao
import com.improvement.bodyapp.data.local.GroceryChecklistEntity
import com.improvement.bodyapp.data.local.HydrationDao
import com.improvement.bodyapp.data.local.MealLogDao
import com.improvement.bodyapp.data.local.MealLogEntity
import com.improvement.bodyapp.data.media.MealPhotoStorage
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class NutritionRepositoryTest {

    private lateinit var mealLogDao: MealLogDao
    private lateinit var hydrationDao: HydrationDao
    private lateinit var groceryChecklistDao: GroceryChecklistDao
    private lateinit var settingsDataStore: AppSettingsDataStore
    private lateinit var photoStorage: MealPhotoStorage
    private lateinit var geminiVisionClient: GeminiVisionClient
    private lateinit var repository: NutritionRepositoryImpl

    @Before
    fun setUp() {
        mealLogDao = mockk(relaxed = true)
        hydrationDao = mockk(relaxed = true)
        groceryChecklistDao = mockk(relaxed = true)
        settingsDataStore = mockk(relaxed = true)
        photoStorage = mockk(relaxed = true)
        geminiVisionClient = mockk(relaxed = true)

        every { settingsDataStore.activeProfileIdFlow } returns flowOf(DEFAULT_PROFILE_ID)

        repository = NutritionRepositoryImpl(
            mealLogDao = mealLogDao,
            hydrationDao = hydrationDao,
            groceryChecklistDao = groceryChecklistDao,
            settingsDataStore = settingsDataStore,
            photoStorage = photoStorage,
            geminiVisionClient = geminiVisionClient
        )
    }

    @Test
    fun deleteMeal_deletesPhotoFileOnlyWhenCountByPhotoPathIsZero() = runTest {
        val mealWithUniquePhoto = MealLogEntity(
            id = 10L,
            dateEpochDay = 20_400L,
            mealType = "LUNCH",
            timestampMillis = 1L,
            title = "Adobo",
            photoPath = "/data/meal_photos/unique.jpg",
            calories = 540,
            proteinG = 46.0,
            carbsG = 52.0,
            fatG = 14.0,
            analysisSource = "GEMINI"
        )
        coEvery { mealLogDao.getMealById(10L) } returns mealWithUniquePhoto
        coEvery { mealLogDao.countByPhotoPath("/data/meal_photos/unique.jpg") } returns 0

        repository.deleteMeal(10L)

        coVerify(exactly = 1) { mealLogDao.deleteMeal(10L) }
        coVerify(exactly = 1) { mealLogDao.countByPhotoPath("/data/meal_photos/unique.jpg") }
        coVerify(exactly = 1) { photoStorage.deletePhotoIfExists("/data/meal_photos/unique.jpg") }

        val mealWithSharedPhoto = mealWithUniquePhoto.copy(id = 11L, photoPath = "/data/meal_photos/shared.jpg")
        coEvery { mealLogDao.getMealById(11L) } returns mealWithSharedPhoto
        coEvery { mealLogDao.countByPhotoPath("/data/meal_photos/shared.jpg") } returns 1

        repository.deleteMeal(11L)

        coVerify(exactly = 1) { mealLogDao.deleteMeal(11L) }
        coVerify(exactly = 1) { mealLogDao.countByPhotoPath("/data/meal_photos/shared.jpg") }
        coVerify(exactly = 0) { photoStorage.deletePhotoIfExists("/data/meal_photos/shared.jpg") }
    }

    @Test
    fun groceryChecklist_toggleObserveAndReset_persistsPerProfile() = runTest {
        val checkedFlow = MutableStateFlow<List<GroceryChecklistEntity>>(emptyList())
        every { groceryChecklistDao.observeCheckedItems(DEFAULT_PROFILE_ID) } returns checkedFlow
        coEvery { groceryChecklistDao.upsertItem(any()) } answers {
            val item = firstArg<GroceryChecklistEntity>()
            checkedFlow.value = if (item.isChecked) {
                checkedFlow.value.filterNot { it.itemKey == item.itemKey } + item
            } else {
                checkedFlow.value.filterNot { it.itemKey == item.itemKey }
            }
        }
        coEvery { groceryChecklistDao.clearForProfile(DEFAULT_PROFILE_ID) } answers {
            checkedFlow.value = emptyList()
        }

        repository.observeCheckedGroceryKeys().test {
            assertEquals(emptySet<String>(), awaitItem())

            repository.toggleGroceryItem("day_1_Chicken breast", true)
            assertEquals(setOf("day_1_Chicken breast"), awaitItem())

            repository.toggleGroceryItem("day_1_Whole eggs", true)
            assertEquals(setOf("day_1_Chicken breast", "day_1_Whole eggs"), awaitItem())

            repository.resetGroceryChecklist()
            assertEquals(emptySet<String>(), awaitItem())
            coVerify(exactly = 1) { groceryChecklistDao.clearForProfile(DEFAULT_PROFILE_ID) }
            cancelAndIgnoreRemainingEvents()
        }
    }
}
