package com.improvement.bodyapp.feature.workouts.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.ExerciseTemplateModel
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.network.DeepSeekCoachClient
import com.improvement.bodyapp.data.local.BodyDatabase
import com.improvement.bodyapp.data.local.DatabaseSeeder
import com.improvement.bodyapp.data.local.toEntity
import com.improvement.bodyapp.data.local.toModel
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.PhysiqueCalculators
import com.improvement.bodyapp.domain.Sex
import com.improvement.bodyapp.domain.StepCalorieCalculator
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import com.improvement.bodyapp.feature.progress.data.ActivityRepository
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class WorkoutsViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val settingsRepository: SettingsRepository,
    private val physiqueRepository: PhysiqueRepository,
    private val activityRepository: ActivityRepository,
    private val coachClient: DeepSeekCoachClient,
    private val database: BodyDatabase
) : ViewModel() {

    private val selectedPlanId = MutableStateFlow<Long?>(null)
    private val selectedDayId = MutableStateFlow<Long?>(null)
    private val coachInsight = MutableStateFlow<WorkoutCoachInsight?>(null)
    private val isLoadingCoach = MutableStateFlow(false)
    private val retryTrigger = MutableStateFlow(0)

    private val _effects = MutableSharedFlow<WorkoutsEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<WorkoutsEffect> = _effects.asSharedFlow()

    private data class RepoSnapshot(
        val plans: List<WorkoutPlanWithDays>,
        val sessions: List<WorkoutSessionWithSets>,
        val hasActiveDraft: Boolean,
        val settings: AppSettingsSnapshot,
        val profile: UserProfileModel
    )

    private data class SelectionSnapshot(
        val planId: Long?,
        val dayId: Long?,
        val coach: WorkoutCoachInsight?,
        val loadingCoach: Boolean,
        val retryCount: Int
    )

    private val repoFlow = combine(
        workoutRepository.observePlansWithDays(),
        workoutRepository.observeSessionsWithSetsForActiveProfile(),
        workoutRepository.observeActiveWorkoutDraft(),
        settingsRepository.settingsFlow,
        physiqueRepository.observeProfile()
    ) { plans, sessions, draft, settings, profile ->
        RepoSnapshot(
            plans = plans,
            sessions = sessions,
            hasActiveDraft = draft != null,
            settings = settings,
            profile = profile
        )
    }

    private val selectionFlow = combine(
        selectedPlanId,
        selectedDayId,
        coachInsight,
        isLoadingCoach,
        retryTrigger
    ) { planId, dayId, coach, loading, retry ->
        SelectionSnapshot(
            planId = planId,
            dayId = dayId,
            coach = coach,
            loadingCoach = loading,
            retryCount = retry
        )
    }

    val uiState: StateFlow<WorkoutsUiState> = combine(repoFlow, selectionFlow) { repo, sel ->
        val todayEpoch = CalendarUtils.todayEpochDay()
        val todayDow = CalendarUtils.dayOfWeekNumber(todayEpoch)

        val activePlan = repo.plans.firstOrNull { it.plan.isActive }
        val displayedPlan = repo.plans.firstOrNull { it.plan.id == sel.planId }
            ?: activePlan
            ?: repo.plans.firstOrNull()

        val days = displayedPlan?.days.orEmpty()
        val displayedDay = days.firstOrNull { it.day.id == sel.dayId }
            ?: days.firstOrNull { it.day.dayOfWeek == todayDow }
            ?: days.firstOrNull()

        val preferFemalePhotos = repo.profile.sex == Sex.FEMALE.name ||
            (displayedPlan?.plan?.name?.contains("Women", ignoreCase = true) == true)

        val weeklyVolume = PhysiqueCalculators.computeWeeklyMuscleVolume(
            sessions = repo.sessions,
            plans = repo.plans,
            todayEpochDay = todayEpoch
        )

        WorkoutsUiState.Success(
            plans = repo.plans,
            selectedPlan = displayedPlan,
            selectedDay = displayedDay,
            todayDayOfWeek = todayDow,
            themeMode = repo.settings.themeMode,
            preferFemalePhotos = preferFemalePhotos,
            coachInsight = sel.coach,
            isLoadingCoach = sel.loadingCoach,
            weeklyMuscleVolume = weeklyVolume,
            hasActiveDraft = repo.hasActiveDraft
        ) as WorkoutsUiState
    }
        .flowOn(Dispatchers.Default)
        .catch { err ->
            emit(WorkoutsUiState.Error(err.message ?: "Unable to load workout plans."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WorkoutsUiState.Loading
        )

    fun onEvent(event: WorkoutsUiEvent) {
        when (event) {
            is WorkoutsUiEvent.SelectPlan -> handleSelectPlan(event.planId)
            is WorkoutsUiEvent.SelectDay -> selectedDayId.value = event.dayId
            is WorkoutsUiEvent.CreatePlan -> handleCreatePlan(event)
            is WorkoutsUiEvent.DeletePlan -> handleDeletePlan(event.planId)
            is WorkoutsUiEvent.AddWorkoutDay -> handleAddDay(event)
            is WorkoutsUiEvent.DeleteWorkoutDay -> handleDeleteDay(event.dayId)
            is WorkoutsUiEvent.AddExercise -> handleAddExercise(event)
            is WorkoutsUiEvent.UpdateExercise -> handleUpdateExercise(event)
            is WorkoutsUiEvent.DeleteExercise -> handleDeleteExercise(event)
            is WorkoutsUiEvent.UndoDeleteExercise -> handleUndoDeleteExercise(event.exercise)
            WorkoutsUiEvent.RefreshCoach -> handleRefreshCoach()
            WorkoutsUiEvent.RestorePresets -> handleRestorePresets()
            is WorkoutsUiEvent.StartRoutine -> _effects.tryEmit(WorkoutsEffect.LaunchRoutineWorkout(event.day))
            WorkoutsUiEvent.StartQuickWorkout -> _effects.tryEmit(WorkoutsEffect.LaunchQuickWorkout)
            WorkoutsUiEvent.ResumeActiveWorkout -> _effects.tryEmit(WorkoutsEffect.ResumeActiveWorkout)
            WorkoutsUiEvent.Retry -> retryTrigger.value++
        }
    }

    private fun handleSelectPlan(planId: Long) {
        selectedPlanId.value = planId
        selectedDayId.value = null
        viewModelScope.launch {
            runCatching { workoutRepository.setActivePlan(planId) }
        }
    }

    private fun handleCreatePlan(event: WorkoutsUiEvent.CreatePlan) {
        viewModelScope.launch {
            runCatching {
                val newId = workoutRepository.createCustomPlan(
                    name = event.name,
                    splitType = event.splitType,
                    description = event.description
                )
                selectedPlanId.value = newId
                selectedDayId.value = null
                _effects.emit(WorkoutsEffect.ShowSnackbar("Created \"${event.name}\""))
            }.onFailure {
                _effects.emit(WorkoutsEffect.ShowSnackbar("Could not create plan"))
            }
        }
    }

    private fun handleDeletePlan(planId: Long) {
        viewModelScope.launch {
            runCatching {
                workoutRepository.deletePlan(planId)
                if (selectedPlanId.value == planId) {
                    selectedPlanId.value = null
                    selectedDayId.value = null
                }
                _effects.emit(WorkoutsEffect.ShowSnackbar("Split deleted"))
            }
        }
    }

    private fun handleAddDay(event: WorkoutsUiEvent.AddWorkoutDay) {
        viewModelScope.launch {
            runCatching {
                val newDayId = workoutRepository.addWorkoutDay(
                    planId = event.planId,
                    title = event.title,
                    dayOfWeek = event.dayOfWeek
                )
                selectedDayId.value = newDayId
                _effects.emit(WorkoutsEffect.ShowSnackbar("Added \"${event.title}\""))
            }
        }
    }

    private fun handleDeleteDay(dayId: Long) {
        viewModelScope.launch {
            runCatching {
                workoutRepository.deleteWorkoutDay(dayId)
                if (selectedDayId.value == dayId) {
                    selectedDayId.value = null
                }
                _effects.emit(WorkoutsEffect.ShowSnackbar("Workout day removed"))
            }
        }
    }

    private fun handleAddExercise(event: WorkoutsUiEvent.AddExercise) {
        viewModelScope.launch {
            runCatching {
                workoutRepository.addExercise(
                    dayId = event.dayId,
                    name = event.name,
                    muscleGroup = event.muscleGroup,
                    targetSets = event.targetSets,
                    targetReps = event.targetReps,
                    restSeconds = event.restSeconds
                )
                _effects.emit(WorkoutsEffect.ShowSnackbar("Added ${event.name}"))
            }
        }
    }

    private fun handleUpdateExercise(event: WorkoutsUiEvent.UpdateExercise) {
        viewModelScope.launch {
            runCatching {
                workoutRepository.updateExercise(event.exercise.toModel())
                _effects.emit(WorkoutsEffect.ShowSnackbar("Updated ${event.exercise.name}"))
            }
        }
    }

    private fun handleDeleteExercise(event: WorkoutsUiEvent.DeleteExercise) {
        val snapshot = event.exercise.toModel()
        viewModelScope.launch {
            runCatching {
                workoutRepository.deleteExercise(event.exercise.id)
                _effects.emit(
                    WorkoutsEffect.ShowSnackbar(
                        message = "Removed ${snapshot.name}",
                        undoExercise = snapshot
                    )
                )
            }
        }
    }

    private fun handleUndoDeleteExercise(exercise: ExerciseTemplateModel) {
        viewModelScope.launch {
            runCatching {
                workoutRepository.addExercise(
                    dayId = exercise.workoutDayId,
                    name = exercise.name,
                    muscleGroup = exercise.muscleGroup,
                    targetSets = exercise.targetSets,
                    targetReps = exercise.targetReps,
                    restSeconds = exercise.restSeconds
                )
                _effects.emit(WorkoutsEffect.ShowSnackbar("Restored ${exercise.name}"))
            }
        }
    }

    private fun handleRefreshCoach() {
        if (isLoadingCoach.value) return
        viewModelScope.launch {
            isLoadingCoach.value = true
            try {
                val current = uiState.value as? WorkoutsUiState.Success ?: return@launch
                val todayEpoch = CalendarUtils.todayEpochDay()
                val sessions = workoutRepository.observeSessionsWithSetsForActiveProfile().first()
                val profile = physiqueRepository.observeProfile().first()
                val settings = settingsRepository.settingsFlow.first()
                val stepsMap = activityRepository.observeDailyStepsMapForActiveProfile().first()
                val todaySteps = stepsMap[todayEpoch] ?: 0
                val stepSummary = StepCalorieCalculator.calculate(
                    steps = todaySteps,
                    weightKg = profile.currentWeightKg,
                    heightCm = profile.heightCm,
                    goalSteps = settings.stepGoal
                )
                val insight = coachClient.generateInsight(
                    sessions = sessions,
                    todaysScheduledDay = current.selectedDay,
                    activePlan = current.selectedPlan,
                    profile = profile.toEntity(),
                    todaySteps = todaySteps,
                    stepCalories = stepSummary.caloriesBurned,
                    unitSystem = settings.unitSystem
                )
                coachInsight.value = insight
            } catch (e: Exception) {
                _effects.emit(
                    WorkoutsEffect.ShowSnackbar(
                        e.message ?: "Unable to refresh AI workout coach right now."
                    )
                )
            } finally {
                isLoadingCoach.value = false
            }
        }
    }

    private fun handleRestorePresets() {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfEmpty(database)
                }
                selectedPlanId.value = null
                selectedDayId.value = null
                _effects.emit(WorkoutsEffect.ShowSnackbar("Preset workout splits restored"))
            }.onFailure {
                _effects.emit(WorkoutsEffect.ShowSnackbar("Could not restore preset splits"))
            }
        }
    }
}
