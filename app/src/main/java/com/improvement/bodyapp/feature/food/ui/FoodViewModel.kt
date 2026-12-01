package com.improvement.bodyapp.feature.food.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.network.GeminiVisionClient
import com.improvement.bodyapp.data.ai.FoodAnalysisParser
import com.improvement.bodyapp.data.food.PlannedPhMeal
import com.improvement.bodyapp.data.local.WeightLogEntity
import com.improvement.bodyapp.data.local.toEntity
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.DailyActivityRecord
import com.improvement.bodyapp.domain.DailyNutritionTotals
import com.improvement.bodyapp.domain.DailyTargetEvaluator
import com.improvement.bodyapp.domain.FitnessGoal
import com.improvement.bodyapp.domain.FoodAnalysisResult
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.NutritionTargetCalculator
import com.improvement.bodyapp.domain.PhysiqueCalculators
import com.improvement.bodyapp.domain.StepCalorieCalculator
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import com.improvement.bodyapp.feature.food.data.NutritionRepository
import com.improvement.bodyapp.feature.progress.data.ActivityRepository
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.Locale
import javax.inject.Inject
import kotlin.math.round
import kotlin.math.roundToInt

@HiltViewModel
class FoodViewModel @Inject constructor(
    private val nutritionRepository: NutritionRepository,
    private val settingsRepository: SettingsRepository,
    private val physiqueRepository: PhysiqueRepository,
    private val activityRepository: ActivityRepository,
    private val workoutRepository: WorkoutRepository,
    private val geminiVisionClient: GeminiVisionClient,
    private val photoStorage: MealPhotoStorage
) : ViewModel() {

    private val selectedDateEpochDay = MutableStateFlow(CalendarUtils.todayEpochDay())
    private val activeTab = MutableStateFlow(FoodTab.DIARY)
    private val scanDraft = MutableStateFlow(FoodScanDraft())
    private val hasAiKey = MutableStateFlow(false)
    private val retryTrigger = MutableStateFlow(0)

    private val _effects = MutableSharedFlow<FoodEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<FoodEffect> = _effects.asSharedFlow()

    private var analysisJob: Job? = null

    init {
        refreshApiKeyStatus()
    }

    fun refreshApiKeyStatus() {
        viewModelScope.launch {
            hasAiKey.value = runCatching {
                val settings = settingsRepository.settingsFlow.first()
                val hasGemini = settingsRepository.getGeminiApiKey().isNotBlank()
                val hasDeepseek = settingsRepository.getDeepseekApiKey().isNotBlank()
                when (settings.aiProvider) {
                    AiProvider.GEMINI -> hasGemini
                    AiProvider.DEEPSEEK -> hasDeepseek
                    AiProvider.HYBRID -> hasGemini || hasDeepseek
                }
            }.getOrDefault(false)
        }
    }

    private data class NutritionRepoSnapshot(
        val meals: List<MealLogModel>,
        val favorites: List<MealLogModel>,
        val checkedGroceryKeys: Set<String>,
        val profile: UserProfileModel,
        val settings: AppSettingsSnapshot
    )

    private data class ContextRepoSnapshot(
        val weights: List<WeightLogEntity>,
        val stepsByDay: Map<Long, Int>,
        val sessions: List<WorkoutSessionWithSets>
    )

    private data class UiControlSnapshot(
        val selectedDay: Long,
        val tab: FoodTab,
        val draft: FoodScanDraft,
        val hasKey: Boolean,
        val retry: Int
    )

    private val nutritionRepoFlow = combine(
        nutritionRepository.observeMealsForActiveProfile(),
        nutritionRepository.observeFavoriteMealsForActiveProfile(),
        nutritionRepository.observeCheckedGroceryKeys(),
        physiqueRepository.observeProfile(),
        settingsRepository.settingsFlow
    ) { meals, favorites, groceryKeys, profile, settings ->
        NutritionRepoSnapshot(
            meals = meals,
            favorites = favorites,
            checkedGroceryKeys = groceryKeys,
            profile = profile,
            settings = settings
        )
    }

    private val contextRepoFlow = combine(
        physiqueRepository.observeWeightLogEntitiesForActiveProfile(),
        activityRepository.observeDailyStepsMapForActiveProfile(),
        workoutRepository.observeSessionsWithSetsForActiveProfile()
    ) { weights, stepsByDay, sessions ->
        ContextRepoSnapshot(
            weights = weights,
            stepsByDay = stepsByDay,
            sessions = sessions
        )
    }

    private val uiControlsFlow = combine(
        selectedDateEpochDay,
        activeTab,
        scanDraft,
        hasAiKey,
        retryTrigger
    ) { selectedDay, tab, draft, hasKey, retry ->
        UiControlSnapshot(
            selectedDay = selectedDay,
            tab = tab,
            draft = draft,
            hasKey = hasKey,
            retry = retry
        )
    }

    val uiState: StateFlow<FoodUiState> = combine(
        nutritionRepoFlow,
        contextRepoFlow,
        uiControlsFlow
    ) { repo, ctx, ctrl ->
        val today = CalendarUtils.todayEpochDay()
        val profileEntity = repo.profile.toEntity()
        val recommended = NutritionTargetCalculator.calculate(profileEntity)

        val calTarget = if (repo.profile.useAutoTargets) recommended.calories else repo.profile.manualCalories
        val proteinTarget = if (repo.profile.useAutoTargets) recommended.proteinG else repo.profile.manualProteinG
        val carbsTarget = if (repo.profile.useAutoTargets) recommended.carbsG else repo.profile.manualCarbsG
        val fatTarget = if (repo.profile.useAutoTargets) recommended.fatG else repo.profile.manualFatG

        val selectedDayMeals = repo.meals
            .filter { it.dateEpochDay == ctrl.selectedDay }
            .sortedBy { it.timestampMillis }

        val totals = DailyNutritionTotals(
            dateEpochDay = ctrl.selectedDay,
            calories = selectedDayMeals.sumOf { it.calories },
            proteinG = selectedDayMeals.sumOf { it.proteinG },
            carbsG = selectedDayMeals.sumOf { it.carbsG },
            fatG = selectedDayMeals.sumOf { it.fatG },
            mealCount = selectedDayMeals.size
        )

        val dailyStatus = DailyTargetEvaluator.evaluate(
            totals = totals,
            calorieTarget = calTarget,
            proteinTargetG = proteinTarget,
            carbsTargetG = carbsTarget,
            fatTargetG = fatTarget
        )

        val proteinPacing = PhysiqueCalculators.computeProteinPacing(
            meals = selectedDayMeals.map { it.toEntity() },
            targetProteinG = proteinTarget
        )

        val weightTrend = PhysiqueCalculators.computeWeightTrend(
            logs = ctx.weights,
            fallbackWeightKg = repo.profile.currentWeightKg
        )

        val mealsByDay = repo.meals.groupBy { it.dateEpochDay }
        val sessionsByDay = ctx.sessions.groupBy { it.session.dateEpochDay }
        val activity7Days = (0L..6L).map { offset ->
            val day = today - offset
            val steps = ctx.stepsByDay[day] ?: 0
            val stepSummary = StepCalorieCalculator.calculate(
                steps = steps,
                weightKg = repo.profile.currentWeightKg,
                heightCm = repo.profile.heightCm,
                goalSteps = repo.settings.stepGoal
            )
            val daySessions = sessionsByDay[day].orEmpty()
            var workoutMin = 0
            var workoutKcal = 0
            daySessions.forEach { rel ->
                val mins = ((rel.session.completedAtMillis - rel.session.startedAtMillis) / 60_000L)
                    .toInt()
                    .coerceAtLeast(1)
                val completedSets = rel.sets.count { it.isCompleted }
                workoutMin += mins
                workoutKcal += StepCalorieCalculator.estimateWorkoutCalories(
                    durationMinutes = mins,
                    completedSets = completedSets,
                    weightKg = repo.profile.currentWeightKg
                )
            }
            DailyActivityRecord(
                epochDay = day,
                steps = steps,
                goalSteps = repo.settings.stepGoal,
                distanceKm = stepSummary.distanceKm,
                walkingCalories = stepSummary.caloriesBurned,
                workoutCalories = workoutKcal,
                workoutMinutes = workoutMin,
                workoutCount = daySessions.size,
                caloriesEaten = mealsByDay[day].orEmpty().sumOf { it.calories },
                estimatedBmr = recommended.bmr
            )
        }

        val goal = runCatching { FitnessGoal.valueOf(repo.profile.fitnessGoal) }
            .getOrDefault(FitnessGoal.MAINTAIN)
        val adaptiveCalorie = PhysiqueCalculators.computeAdaptiveCalories(
            goal = goal,
            currentCalories = calTarget,
            activity7Days = activity7Days,
            weightTrend = weightTrend
        )

        val yesterdayHighlight = mealsByDay[ctrl.selectedDay - 1L]
            ?.maxByOrNull { it.proteinG }

        val loggedTitles = selectedDayMeals
            .mapTo(HashSet()) { it.title.trim().lowercase() }

        FoodUiState.Success(
            selectedDateEpochDay = ctrl.selectedDay,
            todayEpochDay = today,
            activeTab = ctrl.tab,
            unitSystem = repo.settings.unitSystem,
            hasAiKey = ctrl.hasKey,
            dailyStatus = dailyStatus,
            proteinPacing = proteinPacing,
            adaptiveCalorie = adaptiveCalorie,
            loggedMeals = selectedDayMeals,
            favoriteMeals = repo.favorites,
            yesterdayHighlight = yesterdayHighlight,
            loggedMealTitlesNormalized = loggedTitles,
            checkedGroceryKeys = repo.checkedGroceryKeys,
            scanDraft = ctrl.draft
        ) as FoodUiState
    }
        .flowOn(Dispatchers.Default)
        .catch { err ->
            emit(FoodUiState.Error(err.message ?: "Unable to load nutrition diary."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FoodUiState.Loading
        )

    fun onEvent(event: FoodUiEvent) {
        when (event) {
            is FoodUiEvent.SelectDate -> selectedDateEpochDay.value = event.epochDay
            is FoodUiEvent.SelectTab -> activeTab.value = event.tab
            FoodUiEvent.RequestCameraCapture -> launchCameraCapture()
            FoodUiEvent.RequestGalleryPick -> _effects.tryEmit(FoodEffect.LaunchGallery)
            FoodUiEvent.OpenManualEntry -> openManualEntry(selectedDateEpochDay.value)
            is FoodUiEvent.OpenEditMeal -> openEditMeal(event.meal)
            is FoodUiEvent.UpdateScanFields -> updateScanFields(event)
            is FoodUiEvent.ToggleDetectedItem -> toggleDetectedItem(event.index)
            is FoodUiEvent.SetPortionScale -> setPortionScale(event.scale)
            FoodUiEvent.RecalculateCaloriesFromMacros -> recalculateCaloriesFromMacros()
            FoodUiEvent.RetryPhotoAnalysis -> retryPhotoAnalysis()
            FoodUiEvent.DismissScanSheet -> dismissScanSheet()
            FoodUiEvent.SaveScanMeal -> saveScanMeal()
            is FoodUiEvent.DeleteMeal -> deleteMeal(event.meal)
            is FoodUiEvent.UndoDeleteMeal -> undoDeleteMeal(event.meal)
            is FoodUiEvent.ToggleFavoriteMeal -> toggleFavorite(event.meal)
            is FoodUiEvent.RelogMeal -> relogMeal(event.meal)
            is FoodUiEvent.LogPlannedPhMeal -> logPlannedPhMeal(event.meal)
            is FoodUiEvent.ToggleGroceryItem -> toggleGroceryItem(event.key)
            FoodUiEvent.ResetGroceryChecklist -> resetGroceryChecklist()
            is FoodUiEvent.ApplyAdaptiveCalorieTarget -> applyAdaptiveCalorieTarget(event.calories)
            FoodUiEvent.OpenSettingsPreservingDraft -> {
                // Keep scanDraft open & intact so returning from Settings lets the user tap Retry!
                _effects.tryEmit(FoodEffect.NavigateToSettings)
            }
            FoodUiEvent.Retry -> retryTrigger.value++
        }
    }

    fun onPhotoCaptured(uri: Uri) {
        handleIncomingPhoto(uri, targetEpochDay = selectedDateEpochDay.value)
    }

    fun onGalleryPhotoPicked(uri: Uri) {
        handleIncomingPhoto(uri, targetEpochDay = selectedDateEpochDay.value)
    }

    fun openManualEntryForDate(epochDay: Long) {
        selectedDateEpochDay.value = epochDay
        openManualEntry(epochDay)
    }

    private fun launchCameraCapture() {
        viewModelScope.launch {
            runCatching {
                val uri = photoStorage.createCameraCaptureUri()
                _effects.emit(FoodEffect.LaunchCamera(uri.toString()))
            }.onFailure {
                _effects.emit(FoodEffect.ShowSnackbar("Unable to prepare camera capture."))
            }
        }
    }

    private fun handleIncomingPhoto(uri: Uri, targetEpochDay: Long) {
        analysisJob?.cancel()
        viewModelScope.launch {
            refreshApiKeyStatus()
            val previousDraft = scanDraft.value
            val previousOrphan = if (previousDraft.editingMealId == null) previousDraft.photoPath else null
            val persistedPath = photoStorage.persistCompressedPhoto(uri)
            if (persistedPath == null) {
                _effects.emit(FoodEffect.ShowSnackbar("Could not process photo. Try Gallery or Manual Entry."))
                return@launch
            }
            if (!previousOrphan.isNullOrBlank() && previousOrphan != persistedPath) {
                nutritionRepository.deleteOrphanPhoto(previousOrphan)
            }

            scanDraft.value = previousDraft.copy(
                isOpen = true,
                targetDateEpochDay = if (previousDraft.isOpen) previousDraft.targetDateEpochDay else targetEpochDay,
                photoPath = persistedPath,
                isAnalyzing = true,
                analysis = null,
                detectedItems = emptyList(),
                portionScale = 1.0f,
                mealType = if (previousDraft.isOpen) previousDraft.mealType else defaultMealTypeForNow(),
                titleError = null,
                caloriesError = null
            )

            runAnalysis(persistedPath)
        }
    }

    private fun retryPhotoAnalysis() {
        val photoPath = scanDraft.value.photoPath ?: return
        refreshApiKeyStatus()
        analysisJob?.cancel()
        scanDraft.value = scanDraft.value.copy(
            isAnalyzing = true,
            titleError = null,
            caloriesError = null
        )
        runAnalysis(photoPath)
    }

    private fun runAnalysis(photoPath: String) {
        analysisJob = viewModelScope.launch {
            val result = runCatching { geminiVisionClient.analyzeFoodPhoto(photoPath) }
                .getOrElse { err ->
                    FoodAnalysisResult(
                        title = "",
                        calories = 0,
                        proteinG = 0.0,
                        carbsG = 0.0,
                        fatG = 0.0,
                        items = emptyList(),
                        confidenceNote = err.message ?: "Analysis failed",
                        source = AnalysisSource.MANUAL,
                        errorMessage = err.message ?: "Unable to analyze food photo."
                    )
                }

            val current = scanDraft.value
            val itemsUi = result.items.mapIndexed { index, est ->
                DetectedFoodItemUi(index = index, estimate = est, isIncluded = true)
            }
            val hadError = !result.errorMessage.isNullOrBlank()
            scanDraft.value = current.copy(
                isAnalyzing = false,
                analysis = result,
                detectedItems = itemsUi,
                portionScale = 1.0f,
                baseCalories = result.calories,
                baseProteinG = result.proteinG,
                baseCarbsG = result.carbsG,
                baseFatG = result.fatG,
                title = if (hadError && current.title.isNotBlank()) current.title else result.title,
                caloriesText = if (hadError && current.caloriesText.isNotBlank()) {
                    current.caloriesText
                } else if (result.calories > 0) {
                    result.calories.toString()
                } else {
                    ""
                },
                proteinText = if (hadError && current.proteinText.isNotBlank()) {
                    current.proteinText
                } else {
                    formatMacroInput(result.proteinG)
                },
                carbsText = if (hadError && current.carbsText.isNotBlank()) {
                    current.carbsText
                } else {
                    formatMacroInput(result.carbsG)
                },
                fatText = if (hadError && current.fatText.isNotBlank()) {
                    current.fatText
                } else {
                    formatMacroInput(result.fatG)
                }
            )
        }
    }

    private fun openManualEntry(epochDay: Long) {
        analysisJob?.cancel()
        scanDraft.value = FoodScanDraft(
            isOpen = true,
            targetDateEpochDay = epochDay,
            mealType = defaultMealTypeForNow()
        )
    }

    private fun openEditMeal(meal: MealLogModel) {
        analysisJob?.cancel()
        val decodedItems = FoodAnalysisParser.decodeItemsJson(meal.itemsJson)
            .mapIndexed { idx, est -> DetectedFoodItemUi(idx, est, isIncluded = true) }
        scanDraft.value = FoodScanDraft(
            isOpen = true,
            targetDateEpochDay = meal.dateEpochDay,
            photoPath = meal.photoPath,
            detectedItems = decodedItems,
            portionScale = 1.0f,
            baseCalories = meal.calories,
            baseProteinG = meal.proteinG,
            baseCarbsG = meal.carbsG,
            baseFatG = meal.fatG,
            mealType = meal.mealType,
            title = meal.title,
            caloriesText = meal.calories.toString(),
            proteinText = formatMacroInput(meal.proteinG),
            carbsText = formatMacroInput(meal.carbsG),
            fatText = formatMacroInput(meal.fatG),
            notes = meal.notes,
            editingMealId = meal.id
        )
    }

    private fun updateScanFields(event: FoodUiEvent.UpdateScanFields) {
        val current = scanDraft.value
        val nextTitle = event.title ?: current.title
        val nextCal = event.caloriesText?.filter(Char::isDigit)?.take(5) ?: current.caloriesText
        val nextP = event.proteinText?.let(::sanitizeDecimal) ?: current.proteinText
        val nextC = event.carbsText?.let(::sanitizeDecimal) ?: current.carbsText
        val nextF = event.fatText?.let(::sanitizeDecimal) ?: current.fatText
        scanDraft.value = current.copy(
            title = nextTitle,
            caloriesText = nextCal,
            proteinText = nextP,
            carbsText = nextC,
            fatText = nextF,
            notes = event.notes ?: current.notes,
            mealType = event.mealType ?: current.mealType,
            baseCalories = nextCal.toIntOrNull() ?: current.baseCalories,
            baseProteinG = nextP.toDoubleOrNull() ?: current.baseProteinG,
            baseCarbsG = nextC.toDoubleOrNull() ?: current.baseCarbsG,
            baseFatG = nextF.toDoubleOrNull() ?: current.baseFatG,
            titleError = if (event.title != null) null else current.titleError,
            caloriesError = if (event.caloriesText != null) null else current.caloriesError
        )
    }

    private fun toggleDetectedItem(index: Int) {
        val current = scanDraft.value
        val updatedItems = current.detectedItems.map { item ->
            if (item.index == index) item.copy(isIncluded = !item.isIncluded) else item
        }
        applyScaledTotals(current.copy(detectedItems = updatedItems), current.portionScale)
    }

    private fun setPortionScale(scale: Float) {
        val safeScale = scale.coerceIn(0.25f, 4.0f)
        applyScaledTotals(scanDraft.value, safeScale)
    }

    private fun applyScaledTotals(draft: FoodScanDraft, scale: Float) {
        val baseCal: Int
        val baseP: Double
        val baseC: Double
        val baseF: Double
        if (draft.detectedItems.isNotEmpty()) {
            val included = draft.detectedItems.filter { it.isIncluded }.map { it.estimate }
            baseCal = included.sumOf { it.calories }
            baseP = included.sumOf { it.proteinG }
            baseC = included.sumOf { it.carbsG }
            baseF = included.sumOf { it.fatG }
        } else {
            baseCal = draft.baseCalories
            baseP = draft.baseProteinG
            baseC = draft.baseCarbsG
            baseF = draft.baseFatG
        }
        val scaledCal = (baseCal * scale).roundToInt().coerceAtLeast(0)
        val scaledP = round1(baseP * scale)
        val scaledC = round1(baseC * scale)
        val scaledF = round1(baseF * scale)

        scanDraft.value = draft.copy(
            portionScale = scale,
            caloriesText = if (scaledCal > 0) scaledCal.toString() else "0",
            proteinText = formatMacroInput(scaledP),
            carbsText = formatMacroInput(scaledC),
            fatText = formatMacroInput(scaledF),
            caloriesError = null
        )
    }

    private fun recalculateCaloriesFromMacros() {
        val current = scanDraft.value
        val p = current.proteinText.toDoubleOrNull() ?: 0.0
        val c = current.carbsText.toDoubleOrNull() ?: 0.0
        val f = current.fatText.toDoubleOrNull() ?: 0.0
        val computed = ((p * 4.0) + (c * 4.0) + (f * 9.0)).roundToInt().coerceAtLeast(0)
        scanDraft.value = current.copy(
            caloriesText = computed.toString(),
            baseCalories = computed,
            caloriesError = null
        )
    }

    private fun dismissScanSheet() {
        analysisJob?.cancel()
        val current = scanDraft.value
        val orphanPath = if (current.editingMealId == null) current.photoPath else null
        scanDraft.value = FoodScanDraft()
        if (!orphanPath.isNullOrBlank()) {
            viewModelScope.launch {
                nutritionRepository.deleteOrphanPhoto(orphanPath)
            }
        }
    }

    private fun saveScanMeal() {
        val current = scanDraft.value
        if (current.isAnalyzing) return

        val cleanTitle = current.title.trim()
        val parsedCalories = current.caloriesText.trim().toIntOrNull()
        val titleError = if (cleanTitle.isEmpty()) "Enter a meal name" else null
        val caloriesError = if (parsedCalories == null || parsedCalories < 0) "Enter valid calories" else null

        if (titleError != null || caloriesError != null) {
            scanDraft.value = current.copy(titleError = titleError, caloriesError = caloriesError)
            return
        }

        val protein = (current.proteinText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val carbs = (current.carbsText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val fat = (current.fatText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val includedItems = current.detectedItems.filter { it.isIncluded }.map { it.estimate }
        val itemsJson = FoodAnalysisParser.encodeItemsJson(includedItems)
        val source = current.analysis?.source ?: AnalysisSource.MANUAL

        viewModelScope.launch {
            val existing = current.editingMealId?.let { nutritionRepository.getMealById(it) }
            val model = MealLogModel(
                id = existing?.id ?: 0L,
                dateEpochDay = current.targetDateEpochDay,
                mealType = current.mealType,
                timestampMillis = existing?.timestampMillis ?: System.currentTimeMillis(),
                title = cleanTitle,
                photoPath = current.photoPath,
                calories = parsedCalories!!,
                proteinG = round1(protein),
                carbsG = round1(carbs),
                fatG = round1(fat),
                itemsJson = itemsJson,
                analysisSource = existing?.analysisSource ?: source,
                notes = current.notes.trim(),
                isFavorite = existing?.isFavorite ?: false
            )
            nutritionRepository.upsertMeal(model)
            scanDraft.value = FoodScanDraft()
            _effects.emit(
                FoodEffect.ShowSnackbar(
                    if (existing != null) "Updated \"$cleanTitle\"" else "Logged \"$cleanTitle\" ($parsedCalories kcal)"
                )
            )
        }
    }

    private fun deleteMeal(meal: MealLogModel) {
        viewModelScope.launch {
            nutritionRepository.deleteMeal(meal.id)
            _effects.emit(
                FoodEffect.ShowSnackbar(
                    message = "Deleted \"${meal.title}\"",
                    undoMeal = meal
                )
            )
        }
    }

    private fun undoDeleteMeal(meal: MealLogModel) {
        viewModelScope.launch {
            nutritionRepository.upsertMeal(meal.copy(id = 0L))
            _effects.emit(FoodEffect.ShowSnackbar("Restored \"${meal.title}\""))
        }
    }

    private fun toggleFavorite(meal: MealLogModel) {
        viewModelScope.launch {
            nutritionRepository.setMealFavorite(meal.id, !meal.isFavorite)
        }
    }

    private fun relogMeal(meal: MealLogModel) {
        viewModelScope.launch {
            val copy = meal.copy(
                id = 0L,
                dateEpochDay = selectedDateEpochDay.value,
                timestampMillis = System.currentTimeMillis()
            )
            nutritionRepository.upsertMeal(copy)
            _effects.emit(FoodEffect.ShowSnackbar("Logged \"${meal.title}\" (${meal.calories} kcal)"))
        }
    }

    private fun logPlannedPhMeal(planned: PlannedPhMeal) {
        viewModelScope.launch {
            val model = MealLogModel(
                id = 0L,
                dateEpochDay = selectedDateEpochDay.value,
                mealType = planned.mealType,
                timestampMillis = System.currentTimeMillis(),
                title = planned.title,
                photoPath = null,
                calories = planned.calories,
                proteinG = planned.proteinG,
                carbsG = planned.carbsG,
                fatG = planned.fatG,
                itemsJson = "[]",
                analysisSource = AnalysisSource.MANUAL,
                notes = "PH Meal Plan • ${planned.suggestedTime}",
                isFavorite = false
            )
            nutritionRepository.upsertMeal(model)
            _effects.emit(FoodEffect.ShowSnackbar("Logged \"${planned.title}\" (${planned.calories} kcal)"))
        }
    }

    private fun toggleGroceryItem(key: String) {
        val currentChecked = (uiState.value as? FoodUiState.Success)?.checkedGroceryKeys.orEmpty()
        val nextChecked = key !in currentChecked
        viewModelScope.launch {
            nutritionRepository.toggleGroceryItem(key, nextChecked)
        }
    }

    private fun resetGroceryChecklist() {
        viewModelScope.launch {
            nutritionRepository.resetGroceryChecklist()
            _effects.emit(FoodEffect.ShowSnackbar("Grocery checklist reset"))
        }
    }

    private fun applyAdaptiveCalorieTarget(calories: Int) {
        viewModelScope.launch {
            val profile = physiqueRepository.observeProfile().first()
            val safeCal = calories.coerceIn(1200, 4500)
            val protein = profile.manualProteinG.coerceAtLeast(50)
            val fat = ((safeCal * 0.25) / 9.0).roundToInt().coerceAtLeast(30)
            val carbs = ((safeCal - protein * 4 - fat * 9) / 4.0).roundToInt().coerceAtLeast(50)
            physiqueRepository.updateProfile(
                profile.copy(
                    useAutoTargets = false,
                    manualCalories = safeCal,
                    manualProteinG = protein,
                    manualCarbsG = carbs,
                    manualFatG = fat
                )
            )
            _effects.emit(FoodEffect.ShowSnackbar("Daily calorie target updated to $safeCal kcal"))
        }
    }

    private fun defaultMealTypeForNow(): MealType {
        val hour = LocalTime.now().hour
        return when {
            hour < 11 -> MealType.BREAKFAST
            hour < 15 -> MealType.LUNCH
            hour < 18 -> MealType.SNACK
            else -> MealType.DINNER
        }
    }

    private fun sanitizeDecimal(raw: String): String {
        val sb = StringBuilder()
        var seenDot = false
        for (ch in raw) {
            if (ch.isDigit()) {
                sb.append(ch)
            } else if (ch == '.' && !seenDot) {
                seenDot = true
                sb.append(ch)
            }
            if (sb.length >= 6) break
        }
        return sb.toString()
    }

    private fun formatMacroInput(value: Double): String {
        if (value <= 0.0) return ""
        val r = round1(value)
        return if (r % 1.0 == 0.0) r.toInt().toString() else String.format(Locale.US, "%.1f", r)
    }

    private fun round1(value: Double): Double = round(value * 10.0) / 10.0
}
