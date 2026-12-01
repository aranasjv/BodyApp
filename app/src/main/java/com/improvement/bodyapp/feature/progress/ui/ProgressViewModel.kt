package com.improvement.bodyapp.feature.progress.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.improvement.bodyapp.core.designsystem.StepsBarPoint
import com.improvement.bodyapp.core.designsystem.WeightChartPoint
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.BodyMeasurementModel
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.ProgressPhotoModel
import com.improvement.bodyapp.core.model.RecoveryCheckInModel
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.model.WeightLogModel
import com.improvement.bodyapp.core.model.WorkoutPlanModel
import com.improvement.bodyapp.core.model.WorkoutSessionModel
import com.improvement.bodyapp.data.local.toEntity
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.domain.ActivityLevel
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.DailyActivityRecord
import com.improvement.bodyapp.domain.DailyNutritionTotals
import com.improvement.bodyapp.domain.DailyTargetEvaluator
import com.improvement.bodyapp.domain.DayCalendarBadge
import com.improvement.bodyapp.domain.FitnessGoal
import com.improvement.bodyapp.domain.NutritionTargetCalculator
import com.improvement.bodyapp.domain.PhysiqueCalculators
import com.improvement.bodyapp.domain.ProgressPhotoPose
import com.improvement.bodyapp.domain.Sex
import com.improvement.bodyapp.domain.StepCalorieCalculator
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.feature.food.data.NutritionRepository
import com.improvement.bodyapp.feature.progress.data.ActivityRepository
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val activityRepository: ActivityRepository,
    private val physiqueRepository: PhysiqueRepository,
    private val workoutRepository: WorkoutRepository,
    private val nutritionRepository: NutritionRepository,
    private val settingsRepository: SettingsRepository,
    private val photoStorage: MealPhotoStorage
) : ViewModel() {

    private sealed interface UndoableDeletion {
        data class Meal(val meal: MealLogModel) : UndoableDeletion
        data class Workout(val session: WorkoutSessionModel) : UndoableDeletion
        data class Weight(val weight: WeightLogModel) : UndoableDeletion
        data class Measurement(val entry: BodyMeasurementModel) : UndoableDeletion
    }

    private val _selectedTab = MutableStateFlow(ProgressTab.CALENDAR)
    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    private val _selectedDateEpochDay = MutableStateFlow(CalendarUtils.todayEpochDay())
    private val _showWeeklyActivity = MutableStateFlow(true)
    private val _selectedPose = MutableStateFlow(ProgressPhotoPose.FRONT)
    private val _selectedCompareIds = MutableStateFlow<Pair<String?, String?>>(null to null)
    private val _retryTrigger = MutableStateFlow(0)

    private val _effects = MutableSharedFlow<ProgressEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<ProgressEffect> = _effects.asSharedFlow()

    private var lastUndoableDeletion: UndoableDeletion? = null
    private var latestUnitSystem: UnitSystem = UnitSystem.METRIC
    private var latestProfile: UserProfileModel = UserProfileModel()

    private val coreDataFlow = combine(
        physiqueRepository.observeProfile(),
        settingsRepository.settingsFlow,
        nutritionRepository.observeMealsForActiveProfile(),
        workoutRepository.observeSessionsForActiveProfile(),
        workoutRepository.observePlans()
    ) { profile, settings, meals, sessions, plans ->
        CoreDataBundle(profile, settings, meals, sessions, plans)
    }

    private val trackingDataFlow = combine(
        activityRepository.observeDailyStepsMapForActiveProfile(),
        physiqueRepository.observeWeightLogsForActiveProfile(),
        physiqueRepository.observeMeasurementsForActiveProfile(),
        physiqueRepository.observeProgressPhotosForActiveProfile(),
        physiqueRepository.observeRecoveryByDayForActiveProfile()
    ) { stepsByDay, weightLogs, measurements, progressPhotos, recoveryByDay ->
        TrackingDataBundle(stepsByDay, weightLogs, measurements, progressPhotos, recoveryByDay)
    }

    private val controlsFlow = combine(
        _selectedTab,
        _selectedMonth,
        _selectedDateEpochDay,
        _showWeeklyActivity,
        combine(_selectedPose, _selectedCompareIds) { pose, compare -> pose to compare }
    ) { tab, month, selectedDate, showWeekly, (pose, compare) ->
        ControlsBundle(tab, month, selectedDate, showWeekly, pose, compare.first, compare.second)
    }

    val uiState: StateFlow<ProgressUiState> = _retryTrigger
        .flatMapLatest {
            combine(coreDataFlow, trackingDataFlow, controlsFlow) { core, tracking, controls ->
                buildSuccessState(core, tracking, controls) as ProgressUiState
            }
                .flowOn(Dispatchers.Default)
                .catch { throwable ->
                    emit(ProgressUiState.Error(throwable.message ?: "Unable to load progress data."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProgressUiState.Loading
        )

    fun createCameraCaptureUri(): Uri = photoStorage.createCameraCaptureUri()

    fun selectInitialTab(tab: ProgressTab) {
        _selectedTab.value = tab
    }

    fun onEvent(event: ProgressUiEvent) {
        when (event) {
            is ProgressUiEvent.SelectTab -> _selectedTab.value = event.tab
            ProgressUiEvent.PreviousMonth -> _selectedMonth.value = _selectedMonth.value.minusMonths(1)
            ProgressUiEvent.NextMonth -> _selectedMonth.value = _selectedMonth.value.plusMonths(1)
            ProgressUiEvent.JumpToToday -> {
                val today = CalendarUtils.todayEpochDay()
                _selectedMonth.value = YearMonth.from(LocalDate.ofEpochDay(today))
                _selectedDateEpochDay.value = today
            }
            is ProgressUiEvent.SelectCalendarDate -> {
                _selectedDateEpochDay.value = event.epochDay
                _selectedMonth.value = YearMonth.from(LocalDate.ofEpochDay(event.epochDay))
            }
            is ProgressUiEvent.LogHistoricalWorkout -> {
                _effects.tryEmit(ProgressEffect.StartWorkoutForDate(event.epochDay, event.dayId))
            }
            is ProgressUiEvent.ScanMealPhoto -> {
                _effects.tryEmit(ProgressEffect.ScanMealForDate(event.epochDay))
            }
            is ProgressUiEvent.PickMealGallery -> {
                _effects.tryEmit(ProgressEffect.PickMealGalleryForDate(event.epochDay))
            }
            is ProgressUiEvent.ManualMealEntry -> {
                _effects.tryEmit(ProgressEffect.ManualMealForDate(event.epochDay))
            }
            is ProgressUiEvent.DeleteWorkout -> deleteWorkout(event.session)
            is ProgressUiEvent.DeleteMeal -> deleteMeal(event.meal)
            is ProgressUiEvent.SetActivityWeekly -> _showWeeklyActivity.value = event.showWeekly
            is ProgressUiEvent.AddManualSteps -> addManualSteps(event.delta)
            is ProgressUiEvent.SaveTodaySteps -> saveTodaySteps(event.steps)
            is ProgressUiEvent.SaveStepGoal -> saveStepGoal(event.goal)
            is ProgressUiEvent.LogWeight -> logWeight(event.displayValue)
            is ProgressUiEvent.DeleteWeight -> deleteWeight(event.weight)
            is ProgressUiEvent.SaveRecoveryCheckIn -> saveRecoveryCheckIn(
                sleepHours = event.sleepHours,
                energy = event.energy,
                soreness = event.soreness
            )
            is ProgressUiEvent.LogTapeMeasurements -> logTapeMeasurements(event.draft)
            is ProgressUiEvent.DeleteMeasurement -> deleteMeasurement(event.entry)
            is ProgressUiEvent.SelectPhotoPose -> {
                _selectedPose.value = event.pose
                _selectedCompareIds.value = null to null
            }
            is ProgressUiEvent.SelectComparePhotos -> {
                _selectedCompareIds.value = event.beforeId to event.afterId
            }
            is ProgressUiEvent.AddProgressPhoto -> addProgressPhoto(event.uriString, event.pose)
            is ProgressUiEvent.DeleteProgressPhoto -> deleteProgressPhoto(event.photoId)
            is ProgressUiEvent.SaveBodyProfile -> saveBodyProfile(event.draft)
            ProgressUiEvent.UndoLastDelete -> undoLastDelete()
            ProgressUiEvent.OpenSettings -> _effects.tryEmit(ProgressEffect.OpenSettings)
            ProgressUiEvent.Retry -> _retryTrigger.value += 1
        }
    }

    private fun deleteWorkout(session: WorkoutSessionModel) {
        viewModelScope.launch {
            runCatching {
                workoutRepository.deleteWorkoutSession(session.id)
            }.onSuccess {
                lastUndoableDeletion = UndoableDeletion.Workout(session)
                _effects.tryEmit(
                    ProgressEffect.ShowSnackbar(
                        message = "Deleted \"${session.title}\"",
                        undoActionLabel = "Undo"
                    )
                )
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not delete workout."))
            }
        }
    }

    private fun deleteMeal(meal: MealLogModel) {
        viewModelScope.launch {
            runCatching {
                nutritionRepository.deleteMeal(meal.id)
            }.onSuccess {
                lastUndoableDeletion = UndoableDeletion.Meal(meal)
                _effects.tryEmit(
                    ProgressEffect.ShowSnackbar(
                        message = "Removed \"${meal.title}\"",
                        undoActionLabel = "Undo"
                    )
                )
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not remove meal."))
            }
        }
    }

    private fun addManualSteps(delta: Int) {
        viewModelScope.launch {
            runCatching {
                activityRepository.addManualSteps(CalendarUtils.todayEpochDay(), delta)
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not update steps."))
            }
        }
    }

    private fun saveTodaySteps(steps: Int) {
        viewModelScope.launch {
            runCatching {
                activityRepository.setStepsForDay(CalendarUtils.todayEpochDay(), steps)
            }.onSuccess {
                _effects.tryEmit(
                    ProgressEffect.ShowSnackbar(
                        "Today's steps set to ${String.format(Locale.getDefault(), "%,d", steps)}"
                    )
                )
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not save steps."))
            }
        }
    }

    private fun saveStepGoal(goal: Int) {
        viewModelScope.launch {
            val safeGoal = goal.coerceIn(1_000, 100_000)
            runCatching {
                settingsRepository.setStepGoal(safeGoal)
            }.onSuccess {
                _effects.tryEmit(
                    ProgressEffect.ShowSnackbar(
                        "Daily step goal updated to ${String.format(Locale.getDefault(), "%,d", safeGoal)}"
                    )
                )
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not update step goal."))
            }
        }
    }

    private fun logWeight(displayValue: Double) {
        viewModelScope.launch {
            val weightKg = UnitConverter.displayToKg(displayValue, latestUnitSystem)
                .coerceIn(25.0, 350.0)
            runCatching {
                physiqueRepository.logBodyWeight(
                    epochDay = CalendarUtils.todayEpochDay(),
                    weightKg = weightKg
                )
            }.onSuccess {
                _effects.tryEmit(
                    ProgressEffect.ShowSnackbar(
                        "Logged ${UnitConverter.formatWeight(weightKg, latestUnitSystem)}"
                    )
                )
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not save weight entry."))
            }
        }
    }

    private fun deleteWeight(weight: WeightLogModel) {
        viewModelScope.launch {
            runCatching {
                physiqueRepository.deleteWeightLog(weight.id)
            }.onSuccess {
                lastUndoableDeletion = UndoableDeletion.Weight(weight)
                _effects.tryEmit(
                    ProgressEffect.ShowSnackbar(
                        message = "Deleted weigh-in (${UnitConverter.formatWeight(weight.weightKg, latestUnitSystem)})",
                        undoActionLabel = "Undo"
                    )
                )
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not delete weigh-in."))
            }
        }
    }

    private fun saveRecoveryCheckIn(sleepHours: Double, energy: Int, soreness: Int) {
        viewModelScope.launch {
            val checkIn = RecoveryCheckInModel(
                dateEpochDay = CalendarUtils.todayEpochDay(),
                sleepHours = sleepHours.coerceIn(3.0, 12.0),
                energyScore = energy.coerceIn(1, 5),
                sorenessLevel = soreness.coerceIn(1, 3)
            )
            runCatching {
                physiqueRepository.saveRecoveryCheckIn(checkIn)
            }.onSuccess {
                val score = PhysiqueCalculators.computeReadinessScore(
                    checkIn.sleepHours,
                    checkIn.energyScore,
                    checkIn.sorenessLevel
                )
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Readiness saved ($score/100)"))
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not save readiness check-in."))
            }
        }
    }

    private fun logTapeMeasurements(draft: TapeMeasurementDraft) {
        val unitSystem = latestUnitSystem
        fun parseToCm(raw: String): Double? {
            val v = raw.trim().toDoubleOrNull() ?: return null
            if (v <= 0.0) return null
            return if (unitSystem == UnitSystem.METRIC) v else v * 2.54
        }

        val entry = BodyMeasurementModel(
            id = "meas_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            dateEpochDay = CalendarUtils.todayEpochDay(),
            waistCm = parseToCm(draft.waist),
            chestCm = parseToCm(draft.chest),
            armsCm = parseToCm(draft.arms),
            thighsCm = parseToCm(draft.thighs),
            hipsCm = parseToCm(draft.hips),
            neckCm = parseToCm(draft.neck)
        )

        viewModelScope.launch {
            runCatching {
                physiqueRepository.saveMeasurement(entry)
            }.onSuccess {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Tape measurements saved."))
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not save measurements."))
            }
        }
    }

    private fun deleteMeasurement(entry: BodyMeasurementModel) {
        viewModelScope.launch {
            runCatching {
                physiqueRepository.deleteMeasurement(entry.id)
            }.onSuccess {
                lastUndoableDeletion = UndoableDeletion.Measurement(entry)
                _effects.tryEmit(
                    ProgressEffect.ShowSnackbar(
                        message = "Measurement entry deleted",
                        undoActionLabel = "Undo"
                    )
                )
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not delete measurement."))
            }
        }
    }

    private fun addProgressPhoto(uriString: String, pose: ProgressPhotoPose) {
        viewModelScope.launch {
            val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@launch
            runCatching {
                physiqueRepository.addProgressPhoto(
                    uri = uri,
                    epochDay = CalendarUtils.todayEpochDay(),
                    pose = pose,
                    weightKg = latestProfile.currentWeightKg
                )
            }.onSuccess { saved ->
                if (saved != null) {
                    _effects.tryEmit(ProgressEffect.ShowSnackbar("Saved private ${pose.label.lowercase()} photo."))
                } else {
                    _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not import progress photo."))
                }
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not save progress photo."))
            }
        }
    }

    private fun deleteProgressPhoto(photoId: String) {
        viewModelScope.launch {
            runCatching {
                physiqueRepository.deleteProgressPhoto(photoId)
            }.onSuccess {
                _selectedCompareIds.value = null to null
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Progress photo removed."))
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not remove photo."))
            }
        }
    }

    private fun saveBodyProfile(draft: BodyProfileDraft) {
        viewModelScope.launch {
            val updated = latestProfile.copy(
                sex = draft.sex.name,
                age = draft.age.coerceIn(13, 100),
                heightCm = draft.heightCm.coerceIn(100.0, 250.0),
                currentWeightKg = draft.currentWeightKg.coerceIn(30.0, 300.0),
                goalWeightKg = draft.goalWeightKg.coerceIn(30.0, 300.0),
                activityLevel = draft.activityLevel.name,
                fitnessGoal = draft.fitnessGoal.name,
                weeklyWorkoutTarget = draft.weeklyWorkoutTarget.coerceIn(1, 7),
                useAutoTargets = draft.useAutoTargets,
                manualCalories = draft.manualCalories.coerceAtLeast(800),
                manualProteinG = draft.manualProteinG.coerceAtLeast(20),
                manualCarbsG = draft.manualCarbsG.coerceAtLeast(20),
                manualFatG = draft.manualFatG.coerceAtLeast(15),
                manualWaterMl = draft.manualWaterMl.coerceAtLeast(500),
                unitSystem = latestUnitSystem
            )
            runCatching {
                physiqueRepository.updateProfile(updated)
            }.onSuccess {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Body stats & targets updated."))
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not save body stats."))
            }
        }
    }

    private fun undoLastDelete() {
        val pending = lastUndoableDeletion ?: return
        lastUndoableDeletion = null
        viewModelScope.launch {
            runCatching {
                when (pending) {
                    is UndoableDeletion.Meal -> {
                        nutritionRepository.upsertMeal(pending.meal.copy(id = 0L))
                    }
                    is UndoableDeletion.Workout -> {
                        val session = pending.session
                        workoutRepository.saveWorkoutSession(
                            session = session.copy(id = 0L).toEntity(),
                            sets = session.sets.map { it.copy(id = 0L).toEntity(0L) }
                        )
                    }
                    is UndoableDeletion.Weight -> {
                        physiqueRepository.logBodyWeight(
                            epochDay = pending.weight.dateEpochDay,
                            weightKg = pending.weight.weightKg,
                            notes = pending.weight.notes
                        )
                    }
                    is UndoableDeletion.Measurement -> {
                        physiqueRepository.saveMeasurement(pending.entry)
                    }
                }
            }.onSuccess {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Restored deleted item."))
            }.onFailure {
                _effects.tryEmit(ProgressEffect.ShowSnackbar("Could not restore item."))
            }
        }
    }

    private fun buildSuccessState(
        core: CoreDataBundle,
        tracking: TrackingDataBundle,
        controls: ControlsBundle
    ): ProgressUiState.Success {
        val today = CalendarUtils.todayEpochDay()
        val profile = core.profile
        val unitSystem = core.settings.unitSystem
        latestUnitSystem = unitSystem
        latestProfile = profile

        val recommended = NutritionTargetCalculator.calculate(profile.toEntity())
        val effectiveCalories = if (profile.useAutoTargets) recommended.calories else profile.manualCalories
        val effectiveProteinG = if (profile.useAutoTargets) recommended.proteinG else profile.manualProteinG
        val effectiveCarbsG = if (profile.useAutoTargets) recommended.carbsG else profile.manualCarbsG
        val effectiveFatG = if (profile.useAutoTargets) recommended.fatG else profile.manualFatG
        val effectiveWaterMl = if (profile.useAutoTargets) recommended.waterMl else profile.manualWaterMl

        // Group meals & workouts by epoch day
        val mealsByDay = core.meals.groupBy { it.dateEpochDay }
        val sessionsByDay = core.sessions.groupBy { it.dateEpochDay }

        val statusesByDay = mealsByDay.mapValues { (day, dayMeals) ->
            val totals = DailyNutritionTotals(
                dateEpochDay = day,
                calories = dayMeals.sumOf { it.calories },
                proteinG = dayMeals.sumOf { it.proteinG },
                carbsG = dayMeals.sumOf { it.carbsG },
                fatG = dayMeals.sumOf { it.fatG },
                mealCount = dayMeals.size
            )
            DailyTargetEvaluator.evaluate(
                totals = totals,
                calorieTarget = effectiveCalories,
                proteinTargetG = effectiveProteinG,
                carbsTargetG = effectiveCarbsG,
                fatTargetG = effectiveFatG
            )
        }

        val currentNutritionStreak = DailyTargetEvaluator.calculateCurrentStreak(statusesByDay, today)

        // Calendar section
        val monthRange = CalendarUtils.monthEpochDayRange(controls.selectedMonth)
        val badges = HashMap<Long, DayCalendarBadge>()
        var monthlyWorkouts = 0
        var monthlyTargetHits = 0
        var monthlyLoggedDays = 0

        for (epochDay in monthRange) {
            val daySessions = sessionsByDay[epochDay].orEmpty()
            val dayStatus = statusesByDay[epochDay]
            val mealCount = dayStatus?.totals?.mealCount ?: 0
            val hit = dayStatus?.isFullHit == true
            val missedOrPartial = mealCount > 0 && !hit
            if (daySessions.isNotEmpty() || mealCount > 0) {
                badges[epochDay] = DayCalendarBadge(
                    dateEpochDay = epochDay,
                    workoutCount = daySessions.size,
                    mealCount = mealCount,
                    nutritionHit = hit,
                    hasMissedOrPartialMeals = missedOrPartial
                )
            }
            monthlyWorkouts += daySessions.size
            if (mealCount > 0) {
                monthlyLoggedDays += 1
                if (hit) monthlyTargetHits += 1
            }
        }

        val selectedDate = controls.selectedDateEpochDay
        val selectedDateStatus = statusesByDay[selectedDate] ?: DailyTargetEvaluator.evaluate(
            totals = DailyNutritionTotals(selectedDate, 0, 0.0, 0.0, 0.0, 0),
            calorieTarget = effectiveCalories,
            proteinTargetG = effectiveProteinG,
            carbsTargetG = effectiveCarbsG,
            fatTargetG = effectiveFatG
        )

        val calendarState = CalendarSectionState(
            selectedMonth = controls.selectedMonth,
            selectedDateEpochDay = selectedDate,
            badges = badges,
            monthlyWorkoutsCompleted = monthlyWorkouts,
            monthlyTargetHits = monthlyTargetHits,
            monthlyLoggedDays = monthlyLoggedDays,
            currentNutritionStreak = currentNutritionStreak,
            selectedDateStatus = selectedDateStatus,
            selectedDateWorkouts = sessionsByDay[selectedDate].orEmpty()
                .sortedByDescending { it.completedAtMillis },
            selectedDateMeals = mealsByDay[selectedDate].orEmpty()
                .sortedByDescending { it.timestampMillis }
        )

        // Activity 14-day history & 7-day summary
        val stepGoal = core.settings.stepGoal.coerceAtLeast(1_000)
        val history14 = (13 downTo 0).map { offset ->
            val day = today - offset.toLong()
            val daySteps = tracking.stepsByDay[day] ?: 0
            val stepSummary = StepCalorieCalculator.calculate(
                steps = daySteps,
                weightKg = profile.currentWeightKg,
                heightCm = profile.heightCm,
                goalSteps = stepGoal
            )
            val daySessions = sessionsByDay[day].orEmpty()
            val workoutMinutes = daySessions.sumOf { sess ->
                val rawMin = ((sess.completedAtMillis - sess.startedAtMillis) / 60_000L).toInt()
                rawMin.coerceAtLeast(0)
            }
            val workoutSets = daySessions.sumOf { sess -> sess.sets.count { it.isCompleted } }
            val workoutCalories = StepCalorieCalculator.estimateWorkoutCalories(
                durationMinutes = workoutMinutes,
                completedSets = workoutSets,
                weightKg = profile.currentWeightKg
            )
            val eaten = mealsByDay[day].orEmpty().sumOf { it.calories }
            DailyActivityRecord(
                epochDay = day,
                steps = daySteps,
                goalSteps = stepGoal,
                distanceKm = stepSummary.distanceKm,
                walkingCalories = stepSummary.caloriesBurned,
                workoutCalories = workoutCalories,
                workoutMinutes = workoutMinutes,
                workoutCount = daySessions.size,
                caloriesEaten = eaten,
                estimatedBmr = recommended.bmr
            )
        }
        val weeklyRecords = history14.takeLast(7)
        val weeklySummary = StepCalorieCalculator.summarizeWeek(weeklyRecords)
        val todayRecord = history14.lastOrNull()

        val dateRangeSubtitle = if (controls.showWeekly) {
            val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
            val first = weeklyRecords.firstOrNull()?.let { LocalDate.ofEpochDay(it.epochDay) }
            val last = weeklyRecords.lastOrNull()?.let { LocalDate.ofEpochDay(it.epochDay) }
            if (first != null && last != null) {
                "${first.format(fmt)} – ${last.format(fmt)} • 7-Day Summary"
            } else {
                "7-Day Summary"
            }
        } else {
            LocalDate.ofEpochDay(today)
                .format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))
        }

        val weeklyBarPoints = weeklyRecords.map { rec ->
            val dowShort = LocalDate.ofEpochDay(rec.epochDay)
                .dayOfWeek
                .getDisplayName(TextStyle.NARROW, Locale.getDefault())
            StepsBarPoint(
                dayShort = dowShort,
                steps = rec.steps,
                activeBurnKcal = rec.totalActiveBurn,
                goalHit = rec.stepGoalHit
            )
        }

        val isMetric = unitSystem == UnitSystem.METRIC
        val distSuffix = if (isMetric) "km" else "mi"
        val distFactor = if (isMetric) 1.0 else 0.621371

        val insightTiles = if (controls.showWeekly) {
            val wkDist = String.format(Locale.US, "%.1f %s", weeklySummary.totalDistanceKm * distFactor, distSuffix)
            val paceDisplay = if (weeklySummary.projectedWeeklyWeightChangeKg == 0.0) {
                "—"
            } else {
                val kg = weeklySummary.projectedWeeklyWeightChangeKg
                val converted = if (isMetric) kg else kg * 2.20462
                val unit = if (isMetric) "kg" else "lbs"
                val sign = if (converted > 0.0) "+" else ""
                "$sign${String.format(Locale.US, "%.2f", converted)} $unit"
            }
            val hours = weeklySummary.totalActiveMinutes / 60
            val mins = weeklySummary.totalActiveMinutes % 60
            val activeTimeLabel = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
            listOf(
                ActivityInsightTile(
                    tag = "STEPS",
                    value = String.format(Locale.getDefault(), "%,d", weeklySummary.totalSteps),
                    subtitle = "${weeklySummary.stepGoalHitDays}/7 days hit goal",
                    accent = InsightAccent.WORKOUT_BLUE
                ),
                ActivityInsightTile(
                    tag = "DISTANCE",
                    value = wkDist,
                    subtitle = "Avg ${String.format(Locale.getDefault(), "%,d", weeklySummary.averageSteps)}/day",
                    accent = InsightAccent.WATER_CYAN
                ),
                ActivityInsightTile(
                    tag = "ACTIVE TIME",
                    value = activeTimeLabel,
                    subtitle = "${weeklySummary.totalWorkouts} workout${if (weeklySummary.totalWorkouts == 1) "" else "s"}",
                    accent = InsightAccent.HIT_GREEN
                ),
                ActivityInsightTile(
                    tag = "WEEKLY PACE",
                    value = paceDisplay,
                    subtitle = if (weeklySummary.projectedWeeklyWeightChangeKg == 0.0) "Log meals to estimate" else "Projected net balance",
                    accent = InsightAccent.PARTIAL_AMBER
                )
            )
        } else {
            val steps = todayRecord?.steps ?: 0
            val remaining = (stepGoal - steps).coerceAtLeast(0)
            val dayDist = String.format(Locale.US, "%.2f %s", (todayRecord?.distanceKm ?: 0.0) * distFactor, distSuffix)
            val totalTdee = todayRecord?.totalEstimatedExpenditure ?: recommended.bmr
            val net = todayRecord?.netBalance ?: -totalTdee
            val netLabel = if (todayRecord != null && todayRecord.caloriesEaten > 0) {
                "${if (net > 0) "+" else ""}$net kcal"
            } else {
                "—"
            }
            val netSub = if (todayRecord != null && todayRecord.caloriesEaten > 0) {
                "${todayRecord.caloriesEaten} in vs $totalTdee out"
            } else {
                "Log meals to see net"
            }
            listOf(
                ActivityInsightTile(
                    tag = "TODAY STEPS",
                    value = String.format(Locale.getDefault(), "%,d", steps),
                    subtitle = if (remaining == 0) "Daily goal hit" else "${String.format(Locale.getDefault(), "%,d", remaining)} left",
                    accent = InsightAccent.WORKOUT_BLUE
                ),
                ActivityInsightTile(
                    tag = "DISTANCE",
                    value = dayDist,
                    subtitle = "${todayRecord?.walkingCalories ?: 0} kcal walking",
                    accent = InsightAccent.WATER_CYAN
                ),
                ActivityInsightTile(
                    tag = "TOTAL BURN",
                    value = "${String.format(Locale.getDefault(), "%,d", totalTdee)} kcal",
                    subtitle = "BMR ${todayRecord?.estimatedBmr ?: 0} + active ${todayRecord?.totalActiveBurn ?: 0}",
                    accent = InsightAccent.HIT_GREEN
                ),
                ActivityInsightTile(
                    tag = "NET BALANCE",
                    value = netLabel,
                    subtitle = netSub,
                    accent = InsightAccent.PARTIAL_AMBER
                )
            )
        }

        val activityState = ActivitySectionState(
            showWeekly = controls.showWeekly,
            dateRangeSubtitle = dateRangeSubtitle,
            todaySteps = todayRecord?.steps ?: 0,
            stepGoal = stepGoal,
            activeBurnKcal = if (controls.showWeekly) weeklySummary.totalActiveBurn else (todayRecord?.totalActiveBurn ?: 0),
            walkingBurnKcal = if (controls.showWeekly) weeklySummary.totalWalkingBurn else (todayRecord?.walkingCalories ?: 0),
            workoutBurnKcal = if (controls.showWeekly) weeklySummary.totalWorkoutBurn else (todayRecord?.workoutCalories ?: 0),
            stepsDisplayCount = if (controls.showWeekly) weeklySummary.totalSteps else (todayRecord?.steps ?: 0),
            weeklyBarPoints = weeklyBarPoints,
            insightTiles = insightTiles,
            history14Days = history14.asReversed()
        )

        // Physique section (Unified Weight + Readiness + Tape Measurements + Progress Photos + Body Profile)
        val weightEntities = tracking.weightLogs.map { it.toEntity() }
        val weightTrend = PhysiqueCalculators.computeWeightTrend(weightEntities, profile.currentWeightKg)
        val chartDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
        val rawPoints = weightTrend.points.map { pt ->
            WeightChartPoint(
                label = LocalDate.ofEpochDay(pt.epochDay).format(chartDateFmt),
                value = UnitConverter.kgToDisplay(pt.rawKg, unitSystem).toFloat()
            )
        }
        val avgPoints = weightTrend.points.map { pt ->
            WeightChartPoint(
                label = LocalDate.ofEpochDay(pt.epochDay).format(chartDateFmt),
                value = UnitConverter.kgToDisplay(pt.movingAvg7dKg, unitSystem).toFloat()
            )
        }
        val paceDisplay = if (isMetric) weightTrend.weeklyPaceKg else weightTrend.weeklyPaceKg * 2.20462
        val paceUnit = if (isMetric) "kg/wk" else "lb/wk"
        val paceLabel = when {
            weightTrend.points.size < 2 -> "Baseline"
            paceDisplay < -0.05 -> "-${String.format(Locale.US, "%.1f", abs(paceDisplay))} $paceUnit"
            paceDisplay > 0.05 -> "+${String.format(Locale.US, "%.1f", paceDisplay)} $paceUnit"
            else -> "Steady 0.0 $paceUnit"
        }

        val recentWeights = tracking.weightLogs
            .sortedWith(compareByDescending<WeightLogModel> { it.dateEpochDay }.thenByDescending { it.id })
            .take(10)

        val todayRecovery = tracking.recoveryByDay[today]
        val todayReadinessScore = todayRecovery?.let {
            PhysiqueCalculators.computeReadinessScore(it.sleepHours, it.energyScore, it.sorenessLevel)
        }
        val todayReadinessLabel = todayReadinessScore?.let { score ->
            when {
                score >= 75 -> "Ready to Push"
                score >= 50 -> "Train Smart"
                else -> "Active Recovery"
            }
        }

        val sortedMeasurementsDesc = tracking.measurements.sortedByDescending { it.dateEpochDay }
        val latestMeas = sortedMeasurementsDesc.firstOrNull()
        val prevMeas = sortedMeasurementsDesc.getOrNull(1)
        val unitSuffix = if (isMetric) "cm" else "in"

        fun toDisplayLen(cm: Double?): Double? = cm?.let { if (isMetric) it else it / 2.54 }
        fun formatLen(cm: Double?): String {
            val v = toDisplayLen(cm) ?: return "—"
            return "${String.format(Locale.US, "%.1f", v)} $unitSuffix"
        }
        fun formatLenInput(cm: Double?): String = toDisplayLen(cm)?.let {
            String.format(Locale.US, "%.1f", it)
        }.orEmpty()
        fun formatMeasDelta(curCm: Double?, prevCm: Double?, downIsGood: Boolean): Pair<String, MeasurementDeltaTone> {
            val cur = toDisplayLen(curCm)
            val prev = toDisplayLen(prevCm)
            if (cur == null || prev == null) return "Latest" to MeasurementDeltaTone.NEUTRAL
            val diff = cur - prev
            if (abs(diff) < 0.05) return "No change" to MeasurementDeltaTone.NEUTRAL
            val label = if (diff < 0) {
                "-${String.format(Locale.US, "%.1f", abs(diff))} $unitSuffix"
            } else {
                "+${String.format(Locale.US, "%.1f", diff)} $unitSuffix"
            }
            val good = if (downIsGood) diff <= 0 else diff >= 0
            return label to if (good) MeasurementDeltaTone.POSITIVE else MeasurementDeltaTone.WARNING
        }

        val sexEnum = runCatching { Sex.valueOf(profile.sex) }.getOrDefault(Sex.MALE)
        val estimatedBf = PhysiqueCalculators.estimateBodyFatPercent(
            sex = sexEnum,
            heightCm = profile.heightCm,
            waistCm = latestMeas?.waistCm,
            neckCm = latestMeas?.neckCm,
            hipsCm = latestMeas?.hipsCm
        )

        val waistDelta = formatMeasDelta(latestMeas?.waistCm, prevMeas?.waistCm, downIsGood = true)
        val chestDelta = formatMeasDelta(latestMeas?.chestCm, prevMeas?.chestCm, downIsGood = false)
        val armsDelta = formatMeasDelta(latestMeas?.armsCm, prevMeas?.armsCm, downIsGood = false)
        val thighsDelta = formatMeasDelta(latestMeas?.thighsCm, prevMeas?.thighsCm, downIsGood = false)
        val hipsDelta = formatMeasDelta(latestMeas?.hipsCm, prevMeas?.hipsCm, downIsGood = true)

        val measurementTiles = listOf(
            MeasurementDisplayTile("WAIST", formatLen(latestMeas?.waistCm), waistDelta.first, waistDelta.second),
            MeasurementDisplayTile("CHEST", formatLen(latestMeas?.chestCm), chestDelta.first, chestDelta.second),
            MeasurementDisplayTile("ARMS", formatLen(latestMeas?.armsCm), armsDelta.first, armsDelta.second),
            MeasurementDisplayTile("THIGHS", formatLen(latestMeas?.thighsCm), thighsDelta.first, thighsDelta.second),
            MeasurementDisplayTile("HIPS", formatLen(latestMeas?.hipsCm), hipsDelta.first, hipsDelta.second),
            MeasurementDisplayTile(
                label = "EST. BF%",
                value = estimatedBf?.let { "${String.format(Locale.US, "%.1f", it)}%" } ?: "—",
                deltaText = if (estimatedBf != null) "US Navy est." else "Log waist",
                deltaTone = MeasurementDeltaTone.PRIMARY
            )
        )

        val latestTapeDraft = TapeMeasurementDraft(
            waist = formatLenInput(latestMeas?.waistCm),
            chest = formatLenInput(latestMeas?.chestCm),
            arms = formatLenInput(latestMeas?.armsCm),
            thighs = formatLenInput(latestMeas?.thighsCm),
            hips = formatLenInput(latestMeas?.hipsCm),
            neck = formatLenInput(latestMeas?.neckCm)
        )

        val posePhotos = tracking.progressPhotos
            .filter { it.pose == controls.selectedPose }
            .sortedBy { it.dateEpochDay }

        val validBeforeId = controls.beforePhotoId?.takeIf { id -> posePhotos.any { it.id == id } }
            ?: posePhotos.firstOrNull()?.id
        val validAfterId = controls.afterPhotoId?.takeIf { id -> posePhotos.any { it.id == id } }
            ?: posePhotos.lastOrNull()?.id

        val bodyProfileDraft = BodyProfileDraft(
            sex = sexEnum,
            age = profile.age,
            heightCm = profile.heightCm,
            currentWeightKg = profile.currentWeightKg,
            goalWeightKg = profile.goalWeightKg,
            activityLevel = runCatching { ActivityLevel.valueOf(profile.activityLevel) }
                .getOrDefault(ActivityLevel.MODERATE),
            fitnessGoal = runCatching { FitnessGoal.valueOf(profile.fitnessGoal) }
                .getOrDefault(FitnessGoal.LOSE_FAT),
            weeklyWorkoutTarget = profile.weeklyWorkoutTarget,
            useAutoTargets = profile.useAutoTargets,
            manualCalories = profile.manualCalories,
            manualProteinG = profile.manualProteinG,
            manualCarbsG = profile.manualCarbsG,
            manualFatG = profile.manualFatG,
            manualWaterMl = profile.manualWaterMl,
            recommendedTargets = recommended,
            effectiveCalories = effectiveCalories,
            effectiveProteinG = effectiveProteinG,
            effectiveCarbsG = effectiveCarbsG,
            effectiveFatG = effectiveFatG,
            effectiveWaterMl = effectiveWaterMl
        )

        val physiqueState = PhysiqueSectionState(
            latestWeightKg = weightTrend.latestKg,
            latestMovingAvgKg = weightTrend.latestMovingAvgKg,
            goalWeightKg = profile.goalWeightKg,
            weeklyPaceLabel = paceLabel,
            chartRawPoints = rawPoints,
            chartAvgPoints = avgPoints,
            recentWeightLogs = recentWeights,
            todayRecovery = todayRecovery,
            todayReadinessScore = todayReadinessScore,
            todayReadinessLabel = todayReadinessLabel,
            measurementTiles = measurementTiles,
            recentMeasurements = sortedMeasurementsDesc.take(5),
            latestTapeDraft = latestTapeDraft,
            selectedPose = controls.selectedPose,
            progressPhotosForPose = posePhotos,
            beforePhotoId = validBeforeId,
            afterPhotoId = validAfterId,
            bodyProfileDraft = bodyProfileDraft
        )

        val activePlan = core.plans.firstOrNull { it.isActive } ?: core.plans.firstOrNull()
        val activePlanDays = activePlan?.days
            ?.sortedBy { it.sortOrder }
            ?.map { it.id to it.title }
            .orEmpty()

        return ProgressUiState.Success(
            selectedTab = controls.selectedTab,
            todayEpochDay = today,
            unitSystem = unitSystem,
            calendar = calendarState,
            activity = activityState,
            physique = physiqueState,
            activePlanDays = activePlanDays
        )
    }

    private data class CoreDataBundle(
        val profile: UserProfileModel,
        val settings: AppSettingsSnapshot,
        val meals: List<MealLogModel>,
        val sessions: List<WorkoutSessionModel>,
        val plans: List<WorkoutPlanModel>
    )

    private data class TrackingDataBundle(
        val stepsByDay: Map<Long, Int>,
        val weightLogs: List<WeightLogModel>,
        val measurements: List<BodyMeasurementModel>,
        val progressPhotos: List<ProgressPhotoModel>,
        val recoveryByDay: Map<Long, RecoveryCheckInModel>
    )

    private data class ControlsBundle(
        val selectedTab: ProgressTab,
        val selectedMonth: YearMonth,
        val selectedDateEpochDay: Long,
        val showWeekly: Boolean,
        val selectedPose: ProgressPhotoPose,
        val beforePhotoId: String?,
        val afterPhotoId: String?
    )
}
