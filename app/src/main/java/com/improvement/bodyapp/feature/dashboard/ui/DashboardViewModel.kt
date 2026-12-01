package com.improvement.bodyapp.feature.dashboard.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.HydrationLogModel
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.RecoveryCheckInModel
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.model.WorkoutPlanModel
import com.improvement.bodyapp.core.network.DeepSeekCoachClient
import com.improvement.bodyapp.data.ai.WorkoutCoachParser
import com.improvement.bodyapp.data.local.toEntity
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.DailyNutritionTotals
import com.improvement.bodyapp.domain.DailyTargetEvaluator
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.NutritionTargetCalculator
import com.improvement.bodyapp.domain.StepCalorieCalculator
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.WorkoutCalculator
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import com.improvement.bodyapp.feature.food.data.NutritionRepository
import com.improvement.bodyapp.feature.progress.data.ActivityRepository
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val nutritionRepository: NutritionRepository,
    private val activityRepository: ActivityRepository,
    private val physiqueRepository: PhysiqueRepository,
    private val settingsRepository: SettingsRepository,
    private val coachClient: DeepSeekCoachClient
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)
    private val remoteCoachInsight = MutableStateFlow<WorkoutCoachInsight?>(null)
    private val isRefreshingCoach = MutableStateFlow(false)
    private val isCoachSheetOpen = MutableStateFlow(false)
    private val snackbarMessage = MutableStateFlow<String?>(null)

    @Volatile
    private var latestCoachInputs: CoachInputs? = null

    private data class CoachInputs(
        val sessions: List<WorkoutSessionWithSets>,
        val plans: List<WorkoutPlanWithDays>,
        val profile: UserProfileModel,
        val todaySteps: Int,
        val stepCalories: Int
    )

    private data class RepoBundle(
        val plans: List<WorkoutPlanModel>,
        val plansWithDays: List<WorkoutPlanWithDays>,
        val sessions: List<WorkoutSessionWithSets>,
        val meals: List<MealLogModel>,
        val hydration: List<HydrationLogModel>,
        val profile: UserProfileModel,
        val stepsMap: Map<Long, Int>,
        val recoveryByDay: Map<Long, RecoveryCheckInModel>,
        val settings: AppSettingsSnapshot
    )

    private data class EphemeralBundle(
        val remoteCoach: WorkoutCoachInsight?,
        val isRefreshingCoach: Boolean,
        val isCoachSheetOpen: Boolean,
        val snackbarMessage: String?
    )

    private val workoutAndFoodFlow = combine(
        workoutRepository.observePlans(),
        workoutRepository.observePlansWithDays(),
        workoutRepository.observeSessionsWithSetsForActiveProfile(),
        nutritionRepository.observeMealsForActiveProfile(),
        nutritionRepository.observeHydrationForActiveProfile()
    ) { plans, plansWithDays, sessions, meals, hydration ->
        arrayOf<Any>(plans, plansWithDays, sessions, meals, hydration)
    }

    private val profileAndActivityFlow = combine(
        physiqueRepository.observeProfile(),
        activityRepository.observeDailyStepsMapForActiveProfile(),
        physiqueRepository.observeRecoveryByDayForActiveProfile(),
        settingsRepository.settingsFlow
    ) { profile, stepsMap, recoveryByDay, settings ->
        arrayOf<Any>(profile, stepsMap, recoveryByDay, settings)
    }

    private val repoBundleFlow = combine(workoutAndFoodFlow, profileAndActivityFlow) { wf, pa ->
        @Suppress("UNCHECKED_CAST")
        RepoBundle(
            plans = wf[0] as List<WorkoutPlanModel>,
            plansWithDays = wf[1] as List<WorkoutPlanWithDays>,
            sessions = wf[2] as List<WorkoutSessionWithSets>,
            meals = wf[3] as List<MealLogModel>,
            hydration = wf[4] as List<HydrationLogModel>,
            profile = pa[0] as UserProfileModel,
            stepsMap = pa[1] as Map<Long, Int>,
            recoveryByDay = pa[2] as Map<Long, RecoveryCheckInModel>,
            settings = pa[3] as AppSettingsSnapshot
        )
    }

    private val ephemeralFlow = combine(
        remoteCoachInsight,
        isRefreshingCoach,
        isCoachSheetOpen,
        snackbarMessage
    ) { coach, refreshing, sheetOpen, snackbar ->
        EphemeralBundle(coach, refreshing, sheetOpen, snackbar)
    }

    val uiState: StateFlow<DashboardUiState> = retryTrigger
        .flatMapLatest {
            combine<RepoBundle, EphemeralBundle, DashboardUiState>(repoBundleFlow, ephemeralFlow) { repo, ephemeral ->
                buildSuccessState(repo, ephemeral)
            }
                .flowOn(Dispatchers.Default)
                .catch { err ->
                    emit(DashboardUiState.Error(err.message ?: "Unable to load today's summary."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState.Loading
        )

    fun onEvent(event: DashboardUiEvent) {
        when (event) {
            is DashboardUiEvent.AddSteps -> {
                viewModelScope.launch {
                    runCatching {
                        activityRepository.addManualSteps(CalendarUtils.todayEpochDay(), event.delta)
                    }.onFailure {
                        snackbarMessage.value = "Could not update steps"
                    }
                }
            }
            is DashboardUiEvent.AddWater -> {
                viewModelScope.launch {
                    runCatching {
                        nutritionRepository.addWaterMl(CalendarUtils.todayEpochDay(), event.deltaMl)
                    }.onFailure {
                        snackbarMessage.value = "Could not update hydration"
                    }
                }
            }
            DashboardUiEvent.CycleTheme -> {
                val current = (uiState.value as? DashboardUiState.Success)?.data?.themeMode ?: ThemeMode.LIGHT
                val next = when (current) {
                    ThemeMode.LIGHT -> ThemeMode.DARK
                    ThemeMode.DARK -> ThemeMode.PINK
                    ThemeMode.PINK -> ThemeMode.LIGHT
                }
                viewModelScope.launch {
                    settingsRepository.setThemeMode(next)
                    snackbarMessage.value = "Switched to ${next.label} mode"
                }
            }
            DashboardUiEvent.OpenCoachDetail -> isCoachSheetOpen.value = true
            DashboardUiEvent.DismissCoachDetail -> isCoachSheetOpen.value = false
            DashboardUiEvent.RefreshCoach -> refreshCoachInsight()
            DashboardUiEvent.Retry -> retryTrigger.value = retryTrigger.value + 1
            DashboardUiEvent.ClearSnackbar -> snackbarMessage.value = null
            // Navigation & sheet launches handled by DashboardRoute
            is DashboardUiEvent.StartScheduledWorkout,
            DashboardUiEvent.StartQuickWorkout,
            DashboardUiEvent.OpenWorkoutsTab,
            DashboardUiEvent.OpenAiMealScan,
            DashboardUiEvent.OpenManualMeal,
            DashboardUiEvent.OpenSettings,
            DashboardUiEvent.OpenFoodTab,
            is DashboardUiEvent.OpenProgressTab,
            DashboardUiEvent.OpenRecoveryCheckIn -> Unit
        }
    }

    private fun refreshCoachInsight() {
        if (isRefreshingCoach.value) return
        val inputs = latestCoachInputs ?: return
        isRefreshingCoach.value = true
        viewModelScope.launch {
            val todayDow = CalendarUtils.dayOfWeekNumber(CalendarUtils.todayEpochDay())
            val activePlan = inputs.plans.firstOrNull { it.plan.isActive } ?: inputs.plans.firstOrNull()
            val todaysDay = activePlan?.days?.firstOrNull { it.day.dayOfWeek == todayDow }
            val result = coachClient.generateInsight(
                sessions = inputs.sessions,
                todaysScheduledDay = todaysDay,
                activePlan = activePlan,
                profile = inputs.profile.toEntity(),
                todaySteps = inputs.todaySteps,
                stepCalories = inputs.stepCalories,
                unitSystem = inputs.profile.unitSystem
            )
            remoteCoachInsight.value = result
            isRefreshingCoach.value = false
        }
    }

    private fun buildSuccessState(
        repo: RepoBundle,
        ephemeral: EphemeralBundle
    ): DashboardUiState.Success {
        val today = CalendarUtils.todayEpochDay()
        val profile = repo.profile
        val profileEntity = profile.toEntity()
        val recommended = NutritionTargetCalculator.calculate(profileEntity)

        val effectiveCalories = if (profile.useAutoTargets) recommended.calories else profile.manualCalories
        val effectiveProteinG = if (profile.useAutoTargets) recommended.proteinG else profile.manualProteinG
        val effectiveCarbsG = if (profile.useAutoTargets) recommended.carbsG else profile.manualCarbsG
        val effectiveFatG = if (profile.useAutoTargets) recommended.fatG else profile.manualFatG
        val effectiveWaterMl = if (profile.useAutoTargets) recommended.waterMl else profile.manualWaterMl

        val mealsByDay = repo.meals.groupBy { it.dateEpochDay }
        val sessionsByDay = repo.sessions.groupBy { it.session.dateEpochDay }

        fun evaluateDay(epochDay: Long): DailyTargetStatus {
            val dayMeals = mealsByDay[epochDay].orEmpty()
            return DailyTargetEvaluator.evaluate(
                totals = DailyNutritionTotals(
                    dateEpochDay = epochDay,
                    calories = dayMeals.sumOf { it.calories },
                    proteinG = dayMeals.sumOf { it.proteinG },
                    carbsG = dayMeals.sumOf { it.carbsG },
                    fatG = dayMeals.sumOf { it.fatG },
                    mealCount = dayMeals.size
                ),
                calorieTarget = effectiveCalories,
                proteinTargetG = effectiveProteinG,
                carbsTargetG = effectiveCarbsG,
                fatTargetG = effectiveFatG
            )
        }

        val statusesByDay = mealsByDay.keys.associateWith { evaluateDay(it) }
        val todayStatus = statusesByDay[today] ?: evaluateDay(today)
        val sevenDayStatuses = ((today - 6L)..today).map { day ->
            statusesByDay[day] ?: evaluateDay(day)
        }

        val currentNutritionStreak = DailyTargetEvaluator.calculateCurrentStreak(statusesByDay, today)
        val currentWorkoutStreak = WorkoutCalculator.calculateWeeklyWorkoutStreak(
            workoutEpochDays = sessionsByDay.keys,
            todayEpochDay = today,
            weeklyTarget = profile.weeklyWorkoutTarget
        )

        val todayDow = CalendarUtils.dayOfWeekNumber(today)
        val activePlanModel = repo.plans.firstOrNull { it.isActive } ?: repo.plans.firstOrNull()
        val scheduledDayModel = activePlanModel?.days?.firstOrNull { it.dayOfWeek == todayDow }

        val activePlanWithDays = repo.plansWithDays.firstOrNull { it.plan.isActive }
            ?: repo.plansWithDays.firstOrNull()
        val scheduledDayWithExercises = activePlanWithDays?.days?.firstOrNull { it.day.dayOfWeek == todayDow }

        val todaySteps = repo.stepsMap[today] ?: 0
        val stepSummary = StepCalorieCalculator.calculate(
            steps = todaySteps,
            weightKg = profile.currentWeightKg,
            heightCm = profile.heightCm,
            goalSteps = repo.settings.stepGoal
        )

        val todaySessions = sessionsByDay[today].orEmpty()
        val workoutMinutes = todaySessions.sumOf { rel ->
            ((rel.session.completedAtMillis - rel.session.startedAtMillis) / 60_000L)
                .toInt()
                .coerceAtLeast(1)
        }
        val workoutCompletedSets = todaySessions.sumOf { rel -> rel.sets.count { it.isCompleted } }
        val todayWorkoutCalories = if (todaySessions.isEmpty()) {
            0
        } else {
            StepCalorieCalculator.estimateWorkoutCalories(
                durationMinutes = workoutMinutes,
                completedSets = workoutCompletedSets,
                weightKg = profile.currentWeightKg
            )
        }

        latestCoachInputs = CoachInputs(
            sessions = repo.sessions,
            plans = repo.plansWithDays,
            profile = profile,
            todaySteps = stepSummary.steps,
            stepCalories = stepSummary.caloriesBurned
        )

        val coachInsight = ephemeral.remoteCoach ?: WorkoutCoachParser.buildLocalCoachInsight(
            sessions = repo.sessions,
            todaysScheduledDay = scheduledDayWithExercises,
            activePlan = activePlanWithDays,
            todaySteps = stepSummary.steps,
            stepCalories = stepSummary.caloriesBurned,
            unitSystem = profile.unitSystem
        )

        val todayHydrationMl = repo.hydration.firstOrNull { it.dateEpochDay == today }?.amountMl ?: 0
        val todayRecovery = repo.recoveryByDay[today]
        val currentHour = LocalTime.now().hour
        val proteinRemainingG = (effectiveProteinG - todayStatus.totals.proteinG).roundToInt()
        val stepsRemaining = (stepSummary.goalSteps - stepSummary.steps).coerceAtLeast(0)

        val activeNudge = when {
            repo.settings.nudgeSettings.dinnerProteinAlert && currentHour >= 17 && proteinRemainingG >= 30 ->
                "${proteinRemainingG}g protein left to hit today's target"
            repo.settings.nudgeSettings.eveningStepNudge && currentHour >= 18 && stepsRemaining > 0 ->
                "${String.format(Locale.getDefault(), "%,d", stepsRemaining)} steps left to hit your daily goal"
            repo.settings.nudgeSettings.hydrationPaceCheck && currentHour >= 13 && todayHydrationMl < (effectiveWaterMl / 2) ->
                "Hydration is under 50% — grab a glass of water"
            else -> null
        }

        val greeting = when {
            currentHour < 12 -> "Good Morning"
            currentHour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
        val dateSubtitle = LocalDate.ofEpochDay(today)
            .format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))

        return DashboardUiState.Success(
            DashboardData(
                todayEpochDay = today,
                greetingTitle = greeting,
                dateSubtitle = dateSubtitle,
                themeMode = repo.settings.themeMode,
                unitSystem = profile.unitSystem,
                currentNutritionStreak = currentNutritionStreak,
                currentWorkoutStreak = currentWorkoutStreak,
                todayRecovery = todayRecovery,
                activeNudgeMessage = activeNudge,
                scheduledDay = scheduledDayModel,
                activePlanName = activePlanModel?.name,
                todayWorkoutsCompleted = todaySessions.size,
                coachInsight = coachInsight,
                isRefreshingCoach = ephemeral.isRefreshingCoach,
                isCoachSheetOpen = ephemeral.isCoachSheetOpen,
                todayStatus = todayStatus,
                effectiveCalories = effectiveCalories,
                effectiveProteinG = effectiveProteinG,
                effectiveCarbsG = effectiveCarbsG,
                effectiveFatG = effectiveFatG,
                effectiveWaterMl = effectiveWaterMl,
                todaySteps = stepSummary.steps,
                stepGoal = stepSummary.goalSteps,
                todayStepCalories = stepSummary.caloriesBurned,
                todayStepDistanceKm = stepSummary.distanceKm,
                todayWorkoutCalories = todayWorkoutCalories,
                todayTotalActiveBurn = stepSummary.caloriesBurned + todayWorkoutCalories,
                todayHydrationMl = todayHydrationMl,
                sevenDayStatuses = sevenDayStatuses,
                todayMeals = mealsByDay[today].orEmpty(),
                snackbarMessage = ephemeral.snackbarMessage
            )
        )
    }
}
