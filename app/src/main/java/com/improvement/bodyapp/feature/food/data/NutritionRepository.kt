package com.improvement.bodyapp.feature.food.data

import android.net.Uri
import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.HydrationLogModel
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.network.GeminiVisionClient
import com.improvement.bodyapp.data.local.GroceryChecklistDao
import com.improvement.bodyapp.data.local.GroceryChecklistEntity
import com.improvement.bodyapp.data.local.HydrationDao
import com.improvement.bodyapp.data.local.HydrationLogEntity
import com.improvement.bodyapp.data.local.MealLogDao
import com.improvement.bodyapp.data.local.MealLogEntity
import com.improvement.bodyapp.data.local.toEntity
import com.improvement.bodyapp.data.local.toModel
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.domain.FoodAnalysisResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface NutritionRepository {
    fun observeMealsForActiveProfile(): Flow<List<MealLogModel>>
    fun observeMealEntitiesForActiveProfile(): Flow<List<MealLogEntity>>
    fun observeFavoriteMealsForActiveProfile(): Flow<List<MealLogModel>>
    fun observeHydrationForActiveProfile(): Flow<List<HydrationLogModel>>
    fun observeCheckedGroceryKeys(): Flow<Set<String>>

    suspend fun getMealById(mealId: Long): MealLogModel?
    suspend fun upsertMeal(meal: MealLogModel): Long
    suspend fun setMealFavorite(mealId: Long, isFavorite: Boolean)
    suspend fun deleteMeal(mealId: Long)
    suspend fun addWaterMl(epochDay: Long, deltaMl: Int)
    suspend fun toggleGroceryItem(itemKey: String, isChecked: Boolean)
    suspend fun resetGroceryChecklist()

    fun createCameraCaptureUri(): Uri
    suspend fun persistMealPhoto(uri: Uri): String?
    suspend fun deleteOrphanPhoto(photoPath: String?)
    suspend fun analyzeFoodPhoto(photoPath: String): FoodAnalysisResult
}

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class NutritionRepositoryImpl @Inject constructor(
    private val mealLogDao: MealLogDao,
    private val hydrationDao: HydrationDao,
    private val groceryChecklistDao: GroceryChecklistDao,
    private val settingsDataStore: AppSettingsDataStore,
    private val photoStorage: MealPhotoStorage,
    private val geminiVisionClient: GeminiVisionClient
) : NutritionRepository {

    override fun observeMealsForActiveProfile(): Flow<List<MealLogModel>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            mealLogDao.observeMealsByProfile(profileId).map { list -> list.map { it.toModel() } }
        }

    override fun observeMealEntitiesForActiveProfile(): Flow<List<MealLogEntity>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            mealLogDao.observeMealsByProfile(profileId)
        }

    override fun observeFavoriteMealsForActiveProfile(): Flow<List<MealLogModel>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            mealLogDao.observeFavoriteMealsByProfile(profileId).map { list -> list.map { it.toModel() } }
        }

    override fun observeHydrationForActiveProfile(): Flow<List<HydrationLogModel>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            hydrationDao.observeHydrationByProfile(profileId).map { list -> list.map { it.toModel() } }
        }

    override fun observeCheckedGroceryKeys(): Flow<Set<String>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            groceryChecklistDao.observeCheckedItems(profileId).map { list ->
                list.mapTo(LinkedHashSet()) { it.itemKey }
            }
        }

    override suspend fun getMealById(mealId: Long): MealLogModel? = withContext(Dispatchers.IO) {
        mealLogDao.getMealById(mealId)?.toModel()
    }

    override suspend fun upsertMeal(meal: MealLogModel): Long = withContext(Dispatchers.IO) {
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        mealLogDao.upsertMeal(meal.copy(profileId = profileId).toEntity())
    }

    override suspend fun setMealFavorite(mealId: Long, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        mealLogDao.setFavorite(mealId, isFavorite)
    }

    override suspend fun deleteMeal(mealId: Long) = withContext(Dispatchers.IO) {
        val existing = mealLogDao.getMealById(mealId)
        mealLogDao.deleteMeal(mealId)
        val path = existing?.photoPath
        if (!path.isNullOrBlank() && mealLogDao.countByPhotoPath(path) == 0) {
            photoStorage.deletePhotoIfExists(path)
        }
    }

    override suspend fun addWaterMl(epochDay: Long, deltaMl: Int) = withContext(Dispatchers.IO) {
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        val current = hydrationDao.getHydrationForDay(epochDay, profileId)?.amountMl ?: 0
        val updated = (current + deltaMl).coerceAtLeast(0)
        hydrationDao.upsertHydration(
            HydrationLogEntity(
                dateEpochDay = epochDay,
                amountMl = updated,
                profileId = profileId
            )
        )
    }

    override suspend fun toggleGroceryItem(itemKey: String, isChecked: Boolean) = withContext(Dispatchers.IO) {
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        groceryChecklistDao.upsertItem(
            GroceryChecklistEntity(
                itemKey = itemKey,
                profileId = profileId,
                isChecked = isChecked
            )
        )
    }

    override suspend fun resetGroceryChecklist() = withContext(Dispatchers.IO) {
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        groceryChecklistDao.clearForProfile(profileId)
    }

    override fun createCameraCaptureUri(): Uri = photoStorage.createCameraCaptureUri()

    override suspend fun persistMealPhoto(uri: Uri): String? = photoStorage.persistCompressedPhoto(uri)

    override suspend fun deleteOrphanPhoto(photoPath: String?) = withContext(Dispatchers.IO) {
        if (photoPath.isNullOrBlank()) return@withContext
        if (mealLogDao.countByPhotoPath(photoPath) == 0) {
            photoStorage.deletePhotoIfExists(photoPath)
        }
    }

    override suspend fun analyzeFoodPhoto(photoPath: String): FoodAnalysisResult =
        geminiVisionClient.analyzeFoodPhoto(photoPath)
}
