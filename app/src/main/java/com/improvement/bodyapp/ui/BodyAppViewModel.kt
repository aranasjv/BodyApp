package com.improvement.bodyapp.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.improvement.bodyapp.BodyAppApplication
import com.improvement.bodyapp.data.ai.FoodAnalysisParser
import com.improvement.bodyapp.data.ai.FoodPhotoAnalyzer
import com.improvement.bodyapp.data.ai.WorkoutCoachParser
import com.improvement.bodyapp.data.food.PlannedPhMeal
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.HydrationLogEntity
import com.improvement.bodyapp.data.local.LoggedSetEntity
import com.improvement.bodyapp.data.local.MealLogEntity
import com.improvement.bodyapp.data.local.UserProfileEntity
import com.improvement.bodyapp.data.local.WeightLogEntity
import com.improvement.bodyapp.data.local.WorkoutSessionEntity
import com.improvement.bodyapp.domain.ActiveExerciseUi
import com.improvement.bodyapp.domain.ActiveSetUi
import com.improvement.bodyapp.domain.ActiveWorkoutState
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.DailyNutritionTotals
import com.improvement.bodyapp.domain.DailyTargetEvaluator
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.DayCalendarBadge
import com.improvement.bodyapp.domain.FoodAnalysisResult
import com.improvement.bodyapp.domain.FoodScanUiState
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.NutritionTargetCalculator
import com.improvement.bodyapp.domain.RecommendedTargets
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.StepCalorieCalculator
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCalculator
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class BodyAppUiState(
    val todayEpochDay: Long = CalendarUtils.todayEpochDay(),
    val profile: UserProfileEntity = UserProfileEntity(),
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val recommendedTargets: RecommendedTargets = NutritionTargetCalculator.calculate(UserProfileEntity()),
    val effectiveCalories: Int = 2200,
    val effectiveProteinG: Int = 150,
    val effectiveCarbsG: Int = 220,
    val effectiveFatG: Int = 70,
    val effectiveWaterMl: Int = 2600,
    val todayStatus: DailyTargetStatus = emptyDailyStatus(CalendarUtils.todayEpochDay()),
    val sevenDayStatuses: List<DailyTargetStatus> = emptyList(),
    val currentNutritionStreak: Int = 0,
    val bestNutritionStreak: Int = 0,
    val currentWorkoutStreak: Int = 0,
    val todayHydrationMl: Int = 0,
    val todayWorkouts: List<WorkoutSessionWithSets> = emptyList(),
    val todayMeals: List<MealLogEntity> = emptyList(),
    val plans: List<WorkoutPlanWithDays> = emptyList(),
    val activePlan: WorkoutPlanWithDays? = null,
    val todaysScheduledDay: WorkoutDayWithExercises? = null,
    val activeWorkout: ActiveWorkoutState? = null,
    val selectedCalendarMonth: YearMonth = YearMonth.now(),
    val selectedCalendarDateEpochDay: Long = CalendarUtils.todayEpochDay(),
    val calendarBadges: Map<Long, DayCalendarBadge> = emptyMap(),
    val monthlyWorkoutsCompleted: Int = 0,
    val monthlyTargetHits: Int = 0,
    val monthlyLoggedDays: Int = 0,
    val selectedDateWorkouts: List<WorkoutSessionWithSets> = emptyList(),
    val selectedDateMeals: List<MealLogEntity> = emptyList(),
    val selectedDateStatus: DailyTargetStatus = emptyDailyStatus(CalendarUtils.todayEpochDay()),
    val selectedFoodDateEpochDay: Long = CalendarUtils.todayEpochDay(),
    val foodDateMeals: List<MealLogEntity> = emptyList(),
    val foodDateStatus: DailyTargetStatus = emptyDailyStatus(CalendarUtils.todayEpochDay()),
    val favoriteMeals: List<MealLogEntity> = emptyList(),
    val foodScanState: FoodScanUiState = FoodScanUiState(),
    val weightLogs: List<WeightLogEntity> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val deepseekApiKey: String = "",
    val hasDeepseekApiKey: Boolean = false,
    val deepseekModel: String = FoodPhotoAnalyzer.DEFAULT_MODEL,
    val apiKeyTestMessage: String? = null,
    val isTestingApiKey: Boolean = false,
    val todaySteps: Int = 0,
    val stepGoal: Int = StepCalorieCalculator.DEFAULT_STEP_GOAL,
    val todayStepCalories: Int = 0,
    val todayStepDistanceKm: Double = 0.0,
    val coachInsight: WorkoutCoachInsight? = null,
    val isLoadingCoach: Boolean = false,
    val recentSessions: List<WorkoutSessionWithSets> = emptyList(),
    val snackbarMessage: String? = null
)

private fun emptyDailyStatus(epochDay: Long): DailyTargetStatus {
    return DailyTargetEvaluator.evaluate(
        totals = DailyNutritionTotals(
            dateEpochDay = epochDay,
            calories = 0,
            proteinG = 0.0,
            carbsG = 0.0,
            fatG = 0.0,
            mealCount = 0
        ),
        calorieTarget = 2200,
        proteinTargetG = 150,
        carbsTargetG = 220,
        fatTargetG = 70
    )
}

class BodyAppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as BodyAppApplication).repository

    private val todayEpochDayFlow = MutableStateFlow(CalendarUtils.todayEpochDay())
    private val selectedCalendarMonth = MutableStateFlow(YearMonth.now())
    private val selectedCalendarDateEpochDay = MutableStateFlow(CalendarUtils.todayEpochDay())
    private val selectedFoodDateEpochDay = MutableStateFlow(CalendarUtils.todayEpochDay())
    private val activeWorkoutState = MutableStateFlow<ActiveWorkoutState?>(null)
    private val foodScanState = MutableStateFlow(FoodScanUiState())
    private val apiKeyTestMessage = MutableStateFlow<String?>(null)
    private val isTestingApiKey = MutableStateFlow(false)
    private val snackbarMessage = MutableStateFlow<String?>(null)
    private val coachInsightFlow = MutableStateFlow<WorkoutCoachInsight?>(null)
    private val isLoadingCoachFlow = MutableStateFlow(false)

    private var restTimerJob: Job? = null

    private data class ExtrasSnapshot(
        val dailyStepsByDay: Map<Long, Int>,
        val stepGoal: Int,
        val coachInsight: WorkoutCoachInsight?,
        val isLoadingCoach: Boolean
    )

    private data class DbSnapshot(
        val plans: List<WorkoutPlanWithDays>,
        val sessions: List<WorkoutSessionWithSets>,
        val meals: List<MealLogEntity>,
        val favoriteMeals: List<MealLogEntity>,
        val profile: UserProfileEntity,
        val weightLogs: List<WeightLogEntity>,
        val hydrationLogs: List<HydrationLogEntity>
    )

    private data class NavigationAndPrefsSnapshot(
        val todayEpochDay: Long,
        val calendarMonth: YearMonth,
        val calendarDateEpochDay: Long,
        val foodDateEpochDay: Long,
        val activeWorkout: ActiveWorkoutState?,
        val foodScanState: FoodScanUiState,
        val themeMode: ThemeMode,
        val deepseekApiKey: String,
        val deepseekModel: String,
        val apiKeyTestMessage: String?,
        val isTestingApiKey: Boolean,
        val snackbarMessage: String?
    )

    private val dbSnapshotFlow = combine(
        repository.observePlansWithDays(),
        repository.observeSessionsWithSets(),
        repository.observeAllMeals(),
        repository.observeFavoriteMeals(),
        repository.observeProfile(),
        repository.observeWeightLogs(),
        repository.observeAllHydration()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        DbSnapshot(
            plans = values[0] as List<WorkoutPlanWithDays>,
            sessions = values[1] as List<WorkoutSessionWithSets>,
            meals = values[2] as List<MealLogEntity>,
            favoriteMeals = values[3] as List<MealLogEntity>,
            profile = values[4] as UserProfileEntity,
            weightLogs = values[5] as List<WeightLogEntity>,
            hydrationLogs = values[6] as List<HydrationLogEntity>
        )
    }

    private val navAndPrefsFlow = combine(
        todayEpochDayFlow,
        selectedCalendarMonth,
        selectedCalendarDateEpochDay,
        selectedFoodDateEpochDay,
        activeWorkoutState,
        foodScanState,
        repository.themeMode,
        repository.deepseekApiKey,
        repository.deepseekModel,
        apiKeyTestMessage,
        isTestingApiKey,
        snackbarMessage
    ) { values ->
        NavigationAndPrefsSnapshot(
            todayEpochDay = values[0] as Long,
            calendarMonth = values[1] as YearMonth,
            calendarDateEpochDay = values[2] as Long,
            foodDateEpochDay = values[3] as Long,
            activeWorkout = values[4] as ActiveWorkoutState?,
            foodScanState = values[5] as FoodScanUiState,
            themeMode = values[6] as ThemeMode,
            deepseekApiKey = values[7] as String,
            deepseekModel = values[8] as String,
            apiKeyTestMessage = values[9] as String?,
            isTestingApiKey = values[10] as Boolean,
            snackbarMessage = values[11] as String?
        )
    }

    private val extrasFlow = combine(
        repository.dailyStepsByDay,
        repository.stepGoal,
        coachInsightFlow,
        isLoadingCoachFlow
    ) { stepsMap, stepGoal, coachInsight, isLoadingCoach ->
        ExtrasSnapshot(
            dailyStepsByDay = stepsMap,
            stepGoal = stepGoal,
            coachInsight = coachInsight,
            isLoadingCoach = isLoadingCoach
        )
    }

    val uiState: StateFlow<BodyAppUiState> = combine(dbSnapshotFlow, navAndPrefsFlow, extrasFlow) { db, nav, extras ->
        buildUiState(db, nav, extras)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BodyAppUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private fun buildUiState(
        db: DbSnapshot,
        nav: NavigationAndPrefsSnapshot,
        extras: ExtrasSnapshot
    ): BodyAppUiState {
        val today = CalendarUtils.todayEpochDay()
        if (today != nav.todayEpochDay) {
            todayEpochDayFlow.value = today
        }

        val profile = db.profile
        val unitSystem = runCatching { UnitSystem.valueOf(profile.unitSystem) }
            .getOrDefault(UnitSystem.METRIC)
        val recommended = NutritionTargetCalculator.calculate(profile)

        val effectiveCalories = if (profile.useAutoTargets) recommended.calories else profile.manualCalories
        val effectiveProteinG = if (profile.useAutoTargets) recommended.proteinG else profile.manualProteinG
        val effectiveCarbsG = if (profile.useAutoTargets) recommended.carbsG else profile.manualCarbsG
        val effectiveFatG = if (profile.useAutoTargets) recommended.fatG else profile.manualFatG
        val effectiveWaterMl = if (profile.useAutoTargets) recommended.waterMl else profile.manualWaterMl

        val mealsByDay = db.meals.groupBy { it.dateEpochDay }
        val sessionsByDay = db.sessions.groupBy { it.session.dateEpochDay }
        val hydrationByDay = db.hydrationLogs.associateBy { it.dateEpochDay }

        fun evaluateDay(epochDay: Long): DailyTargetStatus {
            val dayMeals = mealsByDay[epochDay].orEmpty()
            val totals = DailyNutritionTotals(
                dateEpochDay = epochDay,
                calories = dayMeals.sumOf { it.calories },
                proteinG = dayMeals.sumOf { it.proteinG },
                carbsG = dayMeals.sumOf { it.carbsG },
                fatG = dayMeals.sumOf { it.fatG },
                mealCount = dayMeals.size
            )
            return DailyTargetEvaluator.evaluate(
                totals = totals,
                calorieTarget = effectiveCalories,
                proteinTargetG = effectiveProteinG,
                carbsTargetG = effectiveCarbsG,
                fatTargetG = effectiveFatG
            )
        }

        val allMealDays = mealsByDay.keys
        val statusesByDay = allMealDays.associateWith { evaluateDay(it) }

        val todayStatus = statusesByDay[today] ?: evaluateDay(today)
        val sevenDayStatuses = ((today - 6L)..today).map { day ->
            statusesByDay[day] ?: evaluateDay(day)
        }

        val currentNutritionStreak = DailyTargetEvaluator.calculateCurrentStreak(statusesByDay, today)
        val bestNutritionStreak = DailyTargetEvaluator.calculateBestStreak(statusesByDay)
        val currentWorkoutStreak = WorkoutCalculator.calculateWeeklyWorkoutStreak(
            workoutEpochDays = sessionsByDay.keys,
            todayEpochDay = today,
            weeklyTarget = profile.weeklyWorkoutTarget
        )

        val activePlan = db.plans.firstOrNull { it.plan.isActive } ?: db.plans.firstOrNull()
        val todayDow = CalendarUtils.dayOfWeekNumber(today)
        val todaysScheduledDay = activePlan?.days?.firstOrNull { it.day.dayOfWeek == todayDow }
            ?: activePlan?.days?.firstOrNull()

        val monthRange = CalendarUtils.monthEpochDayRange(nav.calendarMonth)
        val calendarBadges = HashMap<Long, DayCalendarBadge>()
        var monthlyWorkoutsCompleted = 0
        var monthlyTargetHits = 0
        var monthlyLoggedDays = 0

        for (day in monthRange) {
            val workoutCount = sessionsByDay[day]?.size ?: 0
            val status = statusesByDay[day]
            val mealCount = status?.totals?.mealCount ?: 0
            val hit = status?.isFullHit == true
            val partial = mealCount > 0 && !hit

            if (workoutCount > 0 || mealCount > 0) {
                calendarBadges[day] = DayCalendarBadge(
                    dateEpochDay = day,
                    workoutCount = workoutCount,
                    mealCount = mealCount,
                    nutritionHit = hit,
                    hasMissedOrPartialMeals = partial
                )
                monthlyLoggedDays++
            }
            monthlyWorkoutsCompleted += workoutCount
            if (hit) monthlyTargetHits++
        }

        val selectedDateStatus = statusesByDay[nav.calendarDateEpochDay]
            ?: evaluateDay(nav.calendarDateEpochDay)
        val foodDateStatus = statusesByDay[nav.foodDateEpochDay]
            ?: evaluateDay(nav.foodDateEpochDay)

        val todaySteps = extras.dailyStepsByDay[today] ?: 0
        val stepSummary = StepCalorieCalculator.calculate(
            steps = todaySteps,
            weightKg = profile.currentWeightKg,
            heightCm = profile.heightCm,
            goalSteps = extras.stepGoal
        )
        val resolvedCoach = extras.coachInsight ?: WorkoutCoachParser.buildLocalCoachInsight(
            sessions = db.sessions,
            todaysScheduledDay = todaysScheduledDay,
            activePlan = activePlan,
            todaySteps = stepSummary.steps,
            stepCalories = stepSummary.caloriesBurned,
            unitSystem = unitSystem
        )
        val recentSessions = db.sessions.sortedByDescending { it.session.completedAtMillis }.take(5)

        return BodyAppUiState(
            todayEpochDay = today,
            profile = profile,
            unitSystem = unitSystem,
            recommendedTargets = recommended,
            effectiveCalories = effectiveCalories,
            effectiveProteinG = effectiveProteinG,
            effectiveCarbsG = effectiveCarbsG,
            effectiveFatG = effectiveFatG,
            effectiveWaterMl = effectiveWaterMl,
            todayStatus = todayStatus,
            sevenDayStatuses = sevenDayStatuses,
            currentNutritionStreak = currentNutritionStreak,
            bestNutritionStreak = bestNutritionStreak,
            currentWorkoutStreak = currentWorkoutStreak,
            todayHydrationMl = hydrationByDay[today]?.amountMl ?: 0,
            todayWorkouts = sessionsByDay[today].orEmpty(),
            todayMeals = mealsByDay[today].orEmpty(),
            plans = db.plans,
            activePlan = activePlan,
            todaysScheduledDay = todaysScheduledDay,
            activeWorkout = nav.activeWorkout,
            selectedCalendarMonth = nav.calendarMonth,
            selectedCalendarDateEpochDay = nav.calendarDateEpochDay,
            calendarBadges = calendarBadges,
            monthlyWorkoutsCompleted = monthlyWorkoutsCompleted,
            monthlyTargetHits = monthlyTargetHits,
            monthlyLoggedDays = monthlyLoggedDays,
            selectedDateWorkouts = sessionsByDay[nav.calendarDateEpochDay].orEmpty(),
            selectedDateMeals = mealsByDay[nav.calendarDateEpochDay].orEmpty(),
            selectedDateStatus = selectedDateStatus,
            selectedFoodDateEpochDay = nav.foodDateEpochDay,
            foodDateMeals = mealsByDay[nav.foodDateEpochDay].orEmpty(),
            foodDateStatus = foodDateStatus,
            favoriteMeals = db.favoriteMeals,
            foodScanState = nav.foodScanState,
            weightLogs = db.weightLogs,
            themeMode = nav.themeMode,
            deepseekApiKey = nav.deepseekApiKey,
            hasDeepseekApiKey = nav.deepseekApiKey.isNotBlank(),
            deepseekModel = nav.deepseekModel,
            apiKeyTestMessage = nav.apiKeyTestMessage,
            isTestingApiKey = nav.isTestingApiKey,
            todaySteps = stepSummary.steps,
            stepGoal = stepSummary.goalSteps,
            todayStepCalories = stepSummary.caloriesBurned,
            todayStepDistanceKm = stepSummary.distanceKm,
            coachInsight = resolvedCoach,
            isLoadingCoach = extras.isLoadingCoach,
            recentSessions = recentSessions,
            snackbarMessage = nav.snackbarMessage
        )
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }

    fun addWaterMl(deltaMl: Int) {
        val today = CalendarUtils.todayEpochDay()
        viewModelScope.launch {
            repository.addWaterMl(today, deltaMl)
        }
    }

    fun setActivePlan(planId: Long) {
        viewModelScope.launch {
            repository.setActivePlan(planId)
            snackbarMessage.value = "Active workout plan updated"
        }
    }

    fun createCustomPlan(name: String, splitType: SplitType, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCustomPlan(name, splitType, description)
            snackbarMessage.value = "Created plan \"$name\""
        }
    }

    fun deletePlan(planId: Long) {
        viewModelScope.launch {
            repository.deletePlan(planId)
            snackbarMessage.value = "Workout plan deleted"
        }
    }

    fun addWorkoutDay(planId: Long, title: String, dayOfWeek: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addWorkoutDay(planId, title, dayOfWeek)
        }
    }

    fun deleteWorkoutDay(dayId: Long) {
        viewModelScope.launch {
            repository.deleteWorkoutDay(dayId)
        }
    }

    fun addExercise(
        dayId: Long,
        name: String,
        muscleGroup: String,
        targetSets: Int,
        targetReps: String,
        restSeconds: Int
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addExercise(dayId, name, muscleGroup, targetSets, targetReps, restSeconds)
        }
    }

    fun updateExercise(exercise: ExerciseTemplateEntity) {
        viewModelScope.launch {
            repository.updateExercise(exercise)
        }
    }

    fun deleteExercise(exerciseId: Long) {
        viewModelScope.launch {
            repository.deleteExercise(exerciseId)
        }
    }

    fun startWorkoutFromDay(
        day: WorkoutDayWithExercises,
        targetDateEpochDay: Long = CalendarUtils.todayEpochDay()
    ) {
        viewModelScope.launch {
            val names = day.exercises.map { it.name }
            val hints = repository.getExerciseHistoryHints(names)

            val activeExercises = day.exercises.map { template ->
                val hint = hints[template.name.trim().lowercase()]
                val defaultReps = hint?.lastReps ?: parseDefaultReps(template.targetReps)
                val defaultWeight = hint?.lastWeightKg ?: 0.0
                val setCount = template.targetSets.coerceAtLeast(1)
                val sets = (1..setCount).map { setNum ->
                    ActiveSetUi(
                        setNumber = setNum,
                        weightKg = defaultWeight,
                        reps = defaultReps,
                        isCompleted = false,
                        isNewPr = false
                    )
                }
                ActiveExerciseUi(
                    exerciseName = template.name,
                    muscleGroup = template.muscleGroup,
                    targetReps = template.targetReps,
                    restSeconds = template.restSeconds,
                    historyHint = hint,
                    sets = sets
                )
            }

            restTimerJob?.cancel()
            activeWorkoutState.value = ActiveWorkoutState(
                workoutDayId = day.day.id,
                title = day.day.title,
                startedAtMillis = System.currentTimeMillis(),
                targetDateEpochDay = targetDateEpochDay,
                exercises = activeExercises
            )
        }
    }

    fun startQuickEmptyWorkout(
        title: String = "Quick Workout",
        targetDateEpochDay: Long = CalendarUtils.todayEpochDay()
    ) {
        restTimerJob?.cancel()
        activeWorkoutState.value = ActiveWorkoutState(
            workoutDayId = null,
            title = title.ifBlank { "Quick Workout" },
            startedAtMillis = System.currentTimeMillis(),
            targetDateEpochDay = targetDateEpochDay,
            exercises = emptyList()
        )
    }

    fun updateActiveSet(exerciseIndex: Int, setIndex: Int, weightKg: Double, reps: Int) {
        activeWorkoutState.update { current ->
            if (current == null) return@update null
            val ex = current.exercises.getOrNull(exerciseIndex) ?: return@update current
            val set = ex.sets.getOrNull(setIndex) ?: return@update current

            val safeWeight = weightKg.coerceAtLeast(0.0)
            val safeReps = reps.coerceAtLeast(0)
            val updatedSet = set.copy(
                weightKg = safeWeight,
                reps = safeReps,
                isNewPr = if (set.isCompleted) {
                    WorkoutCalculator.isNewPr(safeWeight, safeReps, ex.historyHint)
                } else {
                    false
                }
            )
            val updatedExercises = current.exercises.toMutableList().apply {
                this[exerciseIndex] = ex.copy(
                    sets = ex.sets.toMutableList().apply { this[setIndex] = updatedSet }
                )
            }
            current.copy(exercises = updatedExercises)
        }
    }

    fun toggleActiveSetCompleted(exerciseIndex: Int, setIndex: Int) {
        var startTimerSeconds: Int? = null
        activeWorkoutState.update { current ->
            if (current == null) return@update null
            val ex = current.exercises.getOrNull(exerciseIndex) ?: return@update current
            val set = ex.sets.getOrNull(setIndex) ?: return@update current

            val nowCompleted = !set.isCompleted
            val isPr = nowCompleted && WorkoutCalculator.isNewPr(set.weightKg, set.reps, ex.historyHint)
            if (nowCompleted && ex.restSeconds > 0) {
                startTimerSeconds = ex.restSeconds
            }

            val updatedSet = set.copy(isCompleted = nowCompleted, isNewPr = isPr)
            val updatedExercises = current.exercises.toMutableList().apply {
                this[exerciseIndex] = ex.copy(
                    sets = ex.sets.toMutableList().apply { this[setIndex] = updatedSet }
                )
            }
            current.copy(exercises = updatedExercises)
        }
        startTimerSeconds?.let { startRestTimer(it) }
    }

    fun addSetToActiveExercise(exerciseIndex: Int) {
        activeWorkoutState.update { current ->
            if (current == null) return@update null
            val ex = current.exercises.getOrNull(exerciseIndex) ?: return@update current
            val lastSet = ex.sets.lastOrNull()
            val newSet = ActiveSetUi(
                setNumber = ex.sets.size + 1,
                weightKg = lastSet?.weightKg ?: ex.historyHint?.lastWeightKg ?: 0.0,
                reps = lastSet?.reps ?: ex.historyHint?.lastReps ?: parseDefaultReps(ex.targetReps),
                isCompleted = false,
                isNewPr = false
            )
            val updatedExercises = current.exercises.toMutableList().apply {
                this[exerciseIndex] = ex.copy(sets = ex.sets + newSet)
            }
            current.copy(exercises = updatedExercises)
        }
    }

    fun addExerciseToActiveWorkout(name: String, muscleGroup: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val hint = repository.getExerciseHistoryHints(listOf(cleanName))[cleanName.lowercase()]
            val newExercise = ActiveExerciseUi(
                exerciseName = cleanName,
                muscleGroup = muscleGroup.trim().ifEmpty { "General" },
                targetReps = "8-12",
                restSeconds = 90,
                historyHint = hint,
                sets = listOf(
                    ActiveSetUi(
                        setNumber = 1,
                        weightKg = hint?.lastWeightKg ?: 0.0,
                        reps = hint?.lastReps ?: 10,
                        isCompleted = false
                    )
                )
            )
            activeWorkoutState.update { current ->
                current?.copy(exercises = current.exercises + newExercise)
            }
        }
    }

    fun updateActiveWorkoutNotes(notes: String) {
        activeWorkoutState.update { it?.copy(notes = notes) }
    }

    fun startRestTimer(seconds: Int) {
        val safeSeconds = seconds.coerceAtLeast(1)
        restTimerJob?.cancel()
        activeWorkoutState.update { current ->
            current?.copy(
                restRemainingSeconds = safeSeconds,
                restTotalSeconds = safeSeconds,
                isRestRunning = true
            )
        }
        restTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                var shouldContinue = false
                activeWorkoutState.update { current ->
                    if (current == null || !current.isRestRunning || current.restRemainingSeconds <= 1) {
                        current?.copy(restRemainingSeconds = 0, isRestRunning = false)
                    } else {
                        shouldContinue = true
                        current.copy(restRemainingSeconds = current.restRemainingSeconds - 1)
                    }
                }
                if (!shouldContinue) break
            }
        }
    }

    fun addRestSeconds(delta: Int) {
        val current = activeWorkoutState.value ?: return
        val next = (current.restRemainingSeconds + delta).coerceAtLeast(0)
        if (next == 0) {
            skipRestTimer()
        } else {
            val total = max(current.restTotalSeconds, next)
            activeWorkoutState.update {
                it?.copy(
                    restRemainingSeconds = next,
                    restTotalSeconds = total,
                    isRestRunning = true
                )
            }
            if (restTimerJob?.isActive != true) {
                startRestTimer(next)
            }
        }
    }

    fun skipRestTimer() {
        restTimerJob?.cancel()
        activeWorkoutState.update {
            it?.copy(restRemainingSeconds = 0, restTotalSeconds = 0, isRestRunning = false)
        }
    }

    fun finishActiveWorkout() {
        val current = activeWorkoutState.value ?: return
        restTimerJob?.cancel()
        viewModelScope.launch {
            val completedSets = current.exercises.flatMap { exercise ->
                exercise.sets.filter { it.isCompleted }.map { set ->
                    LoggedSetEntity(
                        sessionId = 0,
                        exerciseName = exercise.exerciseName,
                        setNumber = set.setNumber,
                        weightKg = set.weightKg,
                        reps = set.reps,
                        isCompleted = true,
                        isPr = set.isNewPr
                    )
                }
            }

            val totalVolumeKg = WorkoutCalculator.calculateTotalVolumeKg(completedSets)
            val prCount = completedSets.count { it.isPr }
            val session = WorkoutSessionEntity(
                dateEpochDay = current.targetDateEpochDay,
                workoutDayId = current.workoutDayId,
                title = current.title,
                startedAtMillis = current.startedAtMillis,
                completedAtMillis = System.currentTimeMillis(),
                totalVolumeKg = totalVolumeKg,
                prCount = prCount,
                notes = current.notes.trim()
            )
            repository.saveWorkoutSession(session, completedSets)
            coachInsightFlow.value = null
            activeWorkoutState.value = null
            snackbarMessage.value = if (prCount > 0) {
                "Workout saved! $prCount new PR${if (prCount > 1) "s" else ""}!"
            } else {
                "Workout saved (${completedSets.size} sets)"
            }
            if (uiState.value.hasDeepseekApiKey) {
                delay(300L)
                refreshWorkoutCoach(forceRemote = true)
            }
        }
    }

    fun discardActiveWorkout() {
        restTimerJob?.cancel()
        activeWorkoutState.value = null
    }

    fun deleteWorkoutSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteWorkoutSession(sessionId)
            snackbarMessage.value = "Workout session deleted"
        }
    }

    fun changeCalendarMonth(month: YearMonth) {
        selectedCalendarMonth.value = month
    }

    fun selectCalendarDate(epochDay: Long) {
        selectedCalendarDateEpochDay.value = epochDay
    }

    fun selectFoodDate(epochDay: Long) {
        selectedFoodDateEpochDay.value = epochDay
    }

    fun createCameraCaptureUri(): Uri = repository.createCameraCaptureUri()

    fun onPhotoCaptured(uri: Uri, targetDateEpochDay: Long) {
        processPickedOrCapturedPhoto(uri, targetDateEpochDay)
    }

    fun onGalleryPhotoPicked(uri: Uri, targetDateEpochDay: Long) {
        processPickedOrCapturedPhoto(uri, targetDateEpochDay)
    }

    private fun processPickedOrCapturedPhoto(uri: Uri, targetDateEpochDay: Long) {
        val defaultMealType = guessMealTypeForCurrentTime()
        foodScanState.value = FoodScanUiState(
            isOpen = true,
            targetDateEpochDay = targetDateEpochDay,
            photoPath = null,
            isAnalyzing = true,
            mealType = defaultMealType
        )
        viewModelScope.launch {
            val savedPath = repository.persistPhoto(uri)
            if (savedPath == null) {
                foodScanState.update {
                    it.copy(
                        isAnalyzing = false,
                        analysis = FoodAnalysisResult(
                            title = "",
                            calories = 0,
                            proteinG = 0.0,
                            carbsG = 0.0,
                            fatG = 0.0,
                            items = emptyList(),
                            confidenceNote = "Could not load selected image.",
                            source = AnalysisSource.MANUAL,
                            errorMessage = "Could not process photo. Please enter meal macros manually."
                        )
                    )
                }
                return@launch
            }
            foodScanState.update { it.copy(photoPath = savedPath) }
            runPhotoAnalysis(savedPath)
        }
    }

    fun reanalyzeCurrentPhoto() {
        val path = foodScanState.value.photoPath ?: return
        foodScanState.update { it.copy(isAnalyzing = true) }
        viewModelScope.launch {
            runPhotoAnalysis(path)
        }
    }

    private suspend fun runPhotoAnalysis(photoPath: String) {
        val result = repository.analyzeFoodPhoto(photoPath)
        foodScanState.update { current ->
            current.copy(
                isAnalyzing = false,
                analysis = result,
                title = result.title.ifBlank { current.title },
                caloriesText = if (result.calories > 0) result.calories.toString() else current.caloriesText,
                proteinText = if (result.proteinG > 0.0) formatMacro(result.proteinG) else current.proteinText,
                carbsText = if (result.carbsG > 0.0) formatMacro(result.carbsG) else current.carbsText,
                fatText = if (result.fatG > 0.0) formatMacro(result.fatG) else current.fatText
            )
        }
    }

    fun openManualMealEntry(targetDateEpochDay: Long) {
        foodScanState.value = FoodScanUiState(
            isOpen = true,
            targetDateEpochDay = targetDateEpochDay,
            isAnalyzing = false,
            mealType = guessMealTypeForCurrentTime()
        )
    }

    fun openEditMeal(meal: MealLogEntity) {
        val mealType = runCatching { MealType.valueOf(meal.mealType) }.getOrDefault(MealType.LUNCH)
        val source = runCatching { AnalysisSource.valueOf(meal.analysisSource) }
            .getOrDefault(AnalysisSource.MANUAL)
        val decodedItems = FoodAnalysisParser.decodeItemsJson(meal.itemsJson)
        val existingAnalysis = if (decodedItems.isNotEmpty() || source != AnalysisSource.MANUAL) {
            FoodAnalysisResult(
                title = meal.title,
                calories = meal.calories,
                proteinG = meal.proteinG,
                carbsG = meal.carbsG,
                fatG = meal.fatG,
                items = decodedItems,
                confidenceNote = when (source) {
                    AnalysisSource.DEEPSEEK -> "Analyzed with DeepSeek Vision AI"
                    AnalysisSource.GEMINI -> "Analyzed with Gemini AI"
                    AnalysisSource.DEMO -> "Demo estimate"
                    AnalysisSource.MANUAL -> ""
                },
                source = source
            )
        } else {
            null
        }
        foodScanState.value = FoodScanUiState(
            isOpen = true,
            targetDateEpochDay = meal.dateEpochDay,
            photoPath = meal.photoPath,
            isAnalyzing = false,
            analysis = existingAnalysis,
            mealType = mealType,
            title = meal.title,
            caloriesText = meal.calories.toString(),
            proteinText = formatMacro(meal.proteinG),
            carbsText = formatMacro(meal.carbsG),
            fatText = formatMacro(meal.fatG),
            notes = meal.notes,
            editingMealId = meal.id
        )
    }

    fun updateFoodScanFields(
        title: String? = null,
        mealType: MealType? = null,
        caloriesText: String? = null,
        proteinText: String? = null,
        carbsText: String? = null,
        fatText: String? = null,
        notes: String? = null
    ) {
        foodScanState.update { current ->
            current.copy(
                title = title ?: current.title,
                mealType = mealType ?: current.mealType,
                caloriesText = caloriesText ?: current.caloriesText,
                proteinText = proteinText ?: current.proteinText,
                carbsText = carbsText ?: current.carbsText,
                fatText = fatText ?: current.fatText,
                notes = notes ?: current.notes
            )
        }
    }

    fun saveScannedOrEditedMeal() {
        val scan = foodScanState.value
        val calories = scan.caloriesText.trim().toDoubleOrNull()?.roundToInt()?.coerceAtLeast(0) ?: 0
        val protein = scan.proteinText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val carbs = scan.carbsText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val fat = scan.fatText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val title = scan.title.trim().ifEmpty { scan.mealType.label }

        viewModelScope.launch {
            val existing = scan.editingMealId?.let { repository.getMealById(it) }
            val itemsJson = scan.analysis?.items?.let { FoodAnalysisParser.encodeItemsJson(it) }
                ?: existing?.itemsJson
                ?: "[]"
            val source = scan.analysis?.source?.name
                ?: existing?.analysisSource
                ?: AnalysisSource.MANUAL.name

            val entity = MealLogEntity(
                id = scan.editingMealId ?: 0L,
                dateEpochDay = scan.targetDateEpochDay,
                mealType = scan.mealType.name,
                timestampMillis = existing?.timestampMillis ?: System.currentTimeMillis(),
                title = title,
                photoPath = scan.photoPath,
                calories = calories,
                proteinG = protein,
                carbsG = carbs,
                fatG = fat,
                itemsJson = itemsJson,
                analysisSource = source,
                notes = scan.notes.trim(),
                isFavorite = existing?.isFavorite ?: false
            )
            repository.upsertMeal(entity)
            foodScanState.value = FoodScanUiState()
            snackbarMessage.value = if (scan.editingMealId != null) "Meal updated" else "Meal logged"
        }
    }

    fun dismissFoodScanSheet() {
        foodScanState.value = FoodScanUiState()
    }

    fun toggleFavoriteMeal(meal: MealLogEntity) {
        viewModelScope.launch {
            repository.setMealFavorite(meal.id, !meal.isFavorite)
        }
    }

    fun relogMeal(meal: MealLogEntity, targetDateEpochDay: Long) {
        viewModelScope.launch {
            repository.upsertMeal(
                meal.copy(
                    id = 0L,
                    dateEpochDay = targetDateEpochDay,
                    timestampMillis = System.currentTimeMillis(),
                    isFavorite = false
                )
            )
            snackbarMessage.value = "Re-logged \"${meal.title}\""
        }
    }

    fun logPlannedPhMeal(meal: PlannedPhMeal, targetDateEpochDay: Long) {
        val ingredientsSummary = "Ingredients: " +
            meal.ingredients.joinToString(", ") { "${it.name} (${it.amount})" }
        viewModelScope.launch {
            repository.upsertMeal(
                MealLogEntity(
                    id = 0L,
                    dateEpochDay = targetDateEpochDay,
                    mealType = meal.mealType.name,
                    timestampMillis = System.currentTimeMillis(),
                    title = meal.title,
                    photoPath = null,
                    calories = meal.calories,
                    proteinG = meal.proteinG,
                    carbsG = meal.carbsG,
                    fatG = meal.fatG,
                    itemsJson = "[]",
                    analysisSource = AnalysisSource.MANUAL.name,
                    notes = ingredientsSummary,
                    isFavorite = false
                )
            )
            snackbarMessage.value = "Logged \"${meal.title}\""
        }
    }

    fun deleteMeal(mealId: Long) {
        viewModelScope.launch {
            repository.deleteMeal(mealId)
            snackbarMessage.value = "Meal deleted"
        }
    }

    fun updateProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            repository.updateProfile(profile)
            snackbarMessage.value = "Body stats & targets saved"
        }
    }

    fun logBodyWeight(weightKg: Double, notes: String = "") {
        if (weightKg <= 0.0) return
        val today = CalendarUtils.todayEpochDay()
        viewModelScope.launch {
            repository.logBodyWeight(today, weightKg, notes)
            snackbarMessage.value = "Weight logged"
        }
    }

    fun deleteWeightLog(id: Long) {
        viewModelScope.launch {
            repository.deleteWeightLog(id)
        }
    }

    fun setUnitSystem(unitSystem: UnitSystem) {
        viewModelScope.launch {
            val current = uiState.value.profile
            repository.updateProfile(current.copy(unitSystem = unitSystem.name))
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        repository.saveThemeMode(mode)
    }

    fun cycleThemeMode() {
        val next = when (uiState.value.themeMode) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.PINK
            ThemeMode.PINK -> ThemeMode.LIGHT
        }
        repository.saveThemeMode(next)
        val label = when (next) {
            ThemeMode.LIGHT -> "Light Mode"
            ThemeMode.DARK -> "Dark Mode"
            ThemeMode.PINK -> "Cute Pink Mode"
        }
        snackbarMessage.value = "Switched to $label"
    }

    fun onHardwareStepsChanged(sensorTotal: Int) {
        val today = CalendarUtils.todayEpochDay()
        repository.recordHardwareStepTotal(today, sensorTotal)
    }

    fun addManualSteps(delta: Int) {
        val today = CalendarUtils.todayEpochDay()
        repository.addManualSteps(today, delta)
    }

    fun setTodaySteps(steps: Int) {
        val today = CalendarUtils.todayEpochDay()
        repository.setStepsForDay(today, steps)
        snackbarMessage.value = "Updated today's steps"
    }

    fun saveStepGoal(goal: Int) {
        repository.saveStepGoal(goal)
        snackbarMessage.value = "Daily step goal updated"
    }

    fun refreshWorkoutCoach(forceRemote: Boolean = true) {
        if (isLoadingCoachFlow.value) return
        val snapshot = uiState.value
        if (!forceRemote || !snapshot.hasDeepseekApiKey) {
            coachInsightFlow.value = WorkoutCoachParser.buildLocalCoachInsight(
                sessions = snapshot.recentSessions,
                todaysScheduledDay = snapshot.todaysScheduledDay,
                activePlan = snapshot.activePlan,
                todaySteps = snapshot.todaySteps,
                stepCalories = snapshot.todayStepCalories,
                unitSystem = snapshot.unitSystem,
                errorNote = if (forceRemote && !snapshot.hasDeepseekApiKey) {
                    "Smart Local Coach active — add your DeepSeek API key in Body → Settings for AI insights."
                } else {
                    null
                }
            )
            return
        }

        isLoadingCoachFlow.value = true
        viewModelScope.launch {
            val result = repository.generateWorkoutCoachInsight(
                sessions = snapshot.recentSessions,
                todaysScheduledDay = snapshot.todaysScheduledDay,
                activePlan = snapshot.activePlan,
                profile = snapshot.profile,
                todaySteps = snapshot.todaySteps,
                stepCalories = snapshot.todayStepCalories,
                unitSystem = snapshot.unitSystem
            )
            coachInsightFlow.value = result
            isLoadingCoachFlow.value = false
        }
    }

    fun saveDeepseekSettings(apiKey: String, model: String) {
        repository.saveDeepseekSettings(apiKey, model)
        apiKeyTestMessage.value = null
        snackbarMessage.value = if (apiKey.isBlank()) {
            "DeepSeek API key cleared (Demo mode active)"
        } else {
            "DeepSeek settings saved"
        }
    }

    fun testDeepseekApiKey(apiKey: String, model: String) {
        isTestingApiKey.value = true
        apiKeyTestMessage.value = "Testing connection..."
        viewModelScope.launch {
            val result = repository.testDeepseekApiKey(apiKey, model)
            isTestingApiKey.value = false
            apiKeyTestMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "Connection failed" }
            )
        }
    }

    private fun parseDefaultReps(targetReps: String): Int {
        val match = Regex("\\d+").find(targetReps)
        return match?.value?.toIntOrNull()?.coerceIn(1, 100) ?: 10
    }

    private fun guessMealTypeForCurrentTime(): MealType {
        val hour = LocalTime.now().hour
        return when {
            hour < 11 -> MealType.BREAKFAST
            hour < 15 -> MealType.LUNCH
            hour < 21 -> MealType.DINNER
            else -> MealType.SNACK
        }
    }

    private fun formatMacro(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                BodyAppViewModel(app)
            }
        }
    }
}
