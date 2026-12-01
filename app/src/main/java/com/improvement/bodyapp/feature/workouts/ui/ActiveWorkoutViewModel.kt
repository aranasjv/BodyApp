package com.improvement.bodyapp.feature.workouts.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.improvement.bodyapp.core.model.ActiveExerciseDraft
import com.improvement.bodyapp.core.model.ActiveSetDraft
import com.improvement.bodyapp.core.model.ActiveWorkoutDraft
import com.improvement.bodyapp.data.local.LoggedSetEntity
import com.improvement.bodyapp.data.local.WorkoutSessionEntity
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.Sex
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCalculator
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import kotlin.math.round

@HiltViewModel
class ActiveWorkoutViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val settingsRepository: SettingsRepository,
    private val physiqueRepository: PhysiqueRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ActiveWorkoutUiState>(ActiveWorkoutUiState.Idle)
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()

    /**
     * Separate 1Hz timer StateFlow so rest-timer ticks ONLY recompose the RestTimerDock
     * and never trigger recomposition or recomputation of the exercise/set list.
     */
    private val _restTimerState = MutableStateFlow(RestTimerState())
    val restTimerState: StateFlow<RestTimerState> = _restTimerState.asStateFlow()

    private val _effects = MutableSharedFlow<ActiveWorkoutEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<ActiveWorkoutEffect> = _effects.asSharedFlow()

    private var restTimerJob: Job? = null
    private var restEndAtMillis: Long = 0L

    private var currentUnitSystem: UnitSystem = UnitSystem.METRIC
    private var currentThemeMode: ThemeMode = ThemeMode.LIGHT
    private var currentPreferFemale: Boolean = false
    private var currentCoachInsight: WorkoutCoachInsight? = null

    init {
        viewModelScope.launch {
            combine(
                settingsRepository.settingsFlow,
                physiqueRepository.observeProfile()
            ) { settings, profile ->
                Triple(settings.unitSystem, settings.themeMode, profile.sex == Sex.FEMALE.name)
            }.collect { (unit, theme, isFemale) ->
                currentUnitSystem = unit
                currentThemeMode = theme
                currentPreferFemale = isFemale
                val current = _uiState.value as? ActiveWorkoutUiState.Active ?: return@collect
                _uiState.value = current.copy(
                    unitSystem = unit,
                    themeMode = theme,
                    preferFemalePhotos = isFemale || current.session.title.contains("Women", ignoreCase = true)
                )
            }
        }

        // Restore any in-progress session draft after OS process death
        viewModelScope.launch {
            val savedDraft = runCatching { workoutRepository.observeActiveWorkoutDraft().first() }.getOrNull()
            if (savedDraft != null && _uiState.value is ActiveWorkoutUiState.Idle) {
                restoreFromDraft(savedDraft)
            }
        }
    }

    fun attachCoachInsight(insight: WorkoutCoachInsight?) {
        currentCoachInsight = insight
        val current = _uiState.value as? ActiveWorkoutUiState.Active ?: return
        _uiState.value = current.copy(coachInsight = insight)
    }

    fun startWorkoutFromDay(
        dayWithExercises: WorkoutDayWithExercises,
        targetDateEpochDay: Long = CalendarUtils.todayEpochDay()
    ) {
        viewModelScope.launch {
            val exerciseNames = dayWithExercises.exercises.map { it.name }
            val hints = workoutRepository.getExerciseHistoryHints(exerciseNames)
            val exercises = dayWithExercises.exercises.map { template ->
                val hint = hints[template.name.trim().lowercase()]
                val defaultWeight = hint?.lastWeightKg ?: 0.0
                val defaultReps = hint?.lastReps ?: parseFirstRepTarget(template.targetReps)
                val sets = (1..template.targetSets.coerceAtLeast(1)).map { num ->
                    ActiveSetItem(
                        id = newId(),
                        setNumber = num,
                        weightKg = defaultWeight,
                        reps = defaultReps,
                        isCompleted = false,
                        isNewPr = false
                    )
                }
                ActiveExerciseItem(
                    id = newId(),
                    exerciseName = template.name,
                    muscleGroup = template.muscleGroup,
                    targetReps = template.targetReps,
                    restSeconds = template.restSeconds,
                    historyHint = hint,
                    sets = sets,
                    effort = null
                )
            }
            val session = buildSessionUi(
                workoutDayId = dayWithExercises.day.id,
                title = dayWithExercises.day.title,
                startedAtMillis = System.currentTimeMillis(),
                targetDateEpochDay = targetDateEpochDay,
                exercises = exercises,
                notes = ""
            )
            stopRestTimerInternal()
            _uiState.value = ActiveWorkoutUiState.Active(
                session = session,
                unitSystem = currentUnitSystem,
                themeMode = currentThemeMode,
                preferFemalePhotos = currentPreferFemale || session.title.contains("Women", ignoreCase = true),
                coachInsight = currentCoachInsight,
                isMinimized = false
            )
            persistDraft(session)
        }
    }

    fun startQuickEmptyWorkout(
        targetDateEpochDay: Long = CalendarUtils.todayEpochDay()
    ) {
        viewModelScope.launch {
            val session = buildSessionUi(
                workoutDayId = null,
                title = "Quick Workout",
                startedAtMillis = System.currentTimeMillis(),
                targetDateEpochDay = targetDateEpochDay,
                exercises = emptyList(),
                notes = ""
            )
            stopRestTimerInternal()
            _uiState.value = ActiveWorkoutUiState.Active(
                session = session,
                unitSystem = currentUnitSystem,
                themeMode = currentThemeMode,
                preferFemalePhotos = currentPreferFemale,
                coachInsight = currentCoachInsight,
                isMinimized = false
            )
            persistDraft(session)
        }
    }

    fun onEvent(event: ActiveWorkoutUiEvent) {
        when (event) {
            is ActiveWorkoutUiEvent.UpdateSet -> updateSet(
                exerciseId = event.exerciseId,
                setId = event.setId,
                weightKg = event.weightKg.coerceAtLeast(0.0),
                reps = event.reps.coerceAtLeast(0)
            )
            is ActiveWorkoutUiEvent.StepSetWeight -> stepSetWeight(
                exerciseId = event.exerciseId,
                setId = event.setId,
                deltaDisplayUnits = event.deltaDisplayUnits
            )
            is ActiveWorkoutUiEvent.ToggleSetCompleted -> toggleSetCompleted(event.exerciseId, event.setId)
            is ActiveWorkoutUiEvent.AddSet -> addSet(event.exerciseId)
            is ActiveWorkoutUiEvent.RemoveSet -> removeSet(event.exerciseId, event.setId)
            is ActiveWorkoutUiEvent.SetEffort -> setEffort(event.exerciseId, event.effort)
            is ActiveWorkoutUiEvent.ApplyAiSuggestion -> applyAiSuggestion(event.exerciseId, event.actionBadge)
            is ActiveWorkoutUiEvent.AddExercise -> addExercise(event.name, event.muscleGroup)
            is ActiveWorkoutUiEvent.RemoveExercise -> removeExercise(event.exerciseId)
            is ActiveWorkoutUiEvent.UpdateNotes -> updateSession { it.copy(notes = event.notes) }
            is ActiveWorkoutUiEvent.AdjustRestTimer -> adjustRestTimer(event.deltaSeconds)
            is ActiveWorkoutUiEvent.StartManualRestTimer -> startRestTimer(event.seconds)
            ActiveWorkoutUiEvent.SkipRestTimer -> {
                stopRestTimerInternal()
                val active = _uiState.value as? ActiveWorkoutUiState.Active ?: return
                persistDraftAsync(active.session)
            }
            ActiveWorkoutUiEvent.Minimize -> setMinimized(true)
            ActiveWorkoutUiEvent.Resume -> setMinimized(false)
            ActiveWorkoutUiEvent.ConfirmFinishWorkout -> finishWorkout()
            ActiveWorkoutUiEvent.ConfirmDiscardWorkout -> discardWorkout()
        }
    }

    private suspend fun restoreFromDraft(draft: ActiveWorkoutDraft) {
        val hints = workoutRepository.getExerciseHistoryHints(draft.exercises.map { it.exerciseName })
        val exercises = draft.exercises.map { exDraft ->
            val hint = hints[exDraft.exerciseName.trim().lowercase()]
            ActiveExerciseItem(
                id = newId(),
                exerciseName = exDraft.exerciseName,
                muscleGroup = exDraft.muscleGroup,
                targetReps = exDraft.targetReps,
                restSeconds = exDraft.restSeconds,
                historyHint = hint,
                sets = exDraft.sets.map { setDraft ->
                    ActiveSetItem(
                        id = newId(),
                        setNumber = setDraft.setNumber,
                        weightKg = setDraft.weightKg,
                        reps = setDraft.reps,
                        isCompleted = setDraft.isCompleted,
                        isNewPr = setDraft.isNewPr
                    )
                },
                effort = exDraft.effort
            )
        }
        val session = buildSessionUi(
            workoutDayId = draft.workoutDayId,
            title = draft.title,
            startedAtMillis = draft.startedAtMillis,
            targetDateEpochDay = draft.targetDateEpochDay,
            exercises = exercises,
            notes = draft.notes
        )
        _uiState.value = ActiveWorkoutUiState.Active(
            session = session,
            unitSystem = currentUnitSystem,
            themeMode = currentThemeMode,
            preferFemalePhotos = currentPreferFemale || session.title.contains("Women", ignoreCase = true),
            coachInsight = currentCoachInsight,
            isMinimized = true
        )
        val remainingSec = ((draft.restEndAtMillis - System.currentTimeMillis()) / 1000L).toInt()
        if (remainingSec > 0 && draft.restTotalSeconds > 0) {
            startRestTimer(remainingSec, totalOverride = draft.restTotalSeconds)
        }
    }

    private fun updateSet(exerciseId: String, setId: String, weightKg: Double, reps: Int) {
        updateSession { session ->
            val updatedExercises = session.exercises.map { ex ->
                if (ex.id != exerciseId) ex
                else ex.copy(
                    sets = ex.sets.map { set ->
                        if (set.id != setId) set
                        else {
                            val isPr = set.isCompleted && WorkoutCalculator.isNewPr(weightKg, reps, ex.historyHint)
                            set.copy(weightKg = weightKg, reps = reps, isNewPr = isPr)
                        }
                    }
                )
            }
            recomputeSessionMetrics(session.copy(exercises = updatedExercises))
        }
    }

    private fun stepSetWeight(exerciseId: String, setId: String, deltaDisplayUnits: Double) {
        val active = _uiState.value as? ActiveWorkoutUiState.Active ?: return
        val exercise = active.session.exercises.firstOrNull { it.id == exerciseId } ?: return
        val set = exercise.sets.firstOrNull { it.id == setId } ?: return
        val currentDisplay = UnitConverter.kgToDisplay(set.weightKg, active.unitSystem)
        val nextDisplay = (round((currentDisplay + deltaDisplayUnits) * 10.0) / 10.0).coerceAtLeast(0.0)
        val nextKg = UnitConverter.displayToKg(nextDisplay, active.unitSystem)
        updateSet(exerciseId, setId, nextKg, set.reps)
    }

    private fun toggleSetCompleted(exerciseId: String, setId: String) {
        var triggerRestSeconds: Int? = null
        updateSession { session ->
            val updatedExercises = session.exercises.map { ex ->
                if (ex.id != exerciseId) ex
                else ex.copy(
                    sets = ex.sets.map { set ->
                        if (set.id != setId) set
                        else {
                            val nowCompleted = !set.isCompleted
                            val isPr = nowCompleted && WorkoutCalculator.isNewPr(set.weightKg, set.reps, ex.historyHint)
                            if (nowCompleted && ex.restSeconds > 0) {
                                triggerRestSeconds = ex.restSeconds
                            }
                            set.copy(isCompleted = nowCompleted, isNewPr = isPr)
                        }
                    }
                )
            }
            recomputeSessionMetrics(session.copy(exercises = updatedExercises))
        }
        triggerRestSeconds?.let { startRestTimer(it) }
    }

    private fun addSet(exerciseId: String) {
        updateSession { session ->
            val updated = session.exercises.map { ex ->
                if (ex.id != exerciseId) ex
                else {
                    val last = ex.sets.lastOrNull()
                    val newSet = ActiveSetItem(
                        id = newId(),
                        setNumber = ex.sets.size + 1,
                        weightKg = last?.weightKg ?: ex.historyHint?.lastWeightKg ?: 0.0,
                        reps = last?.reps ?: ex.historyHint?.lastReps ?: parseFirstRepTarget(ex.targetReps),
                        isCompleted = false,
                        isNewPr = false
                    )
                    ex.copy(sets = ex.sets + newSet)
                }
            }
            recomputeSessionMetrics(session.copy(exercises = updated))
        }
    }

    private fun removeSet(exerciseId: String, setId: String) {
        updateSession { session ->
            val updated = session.exercises.map { ex ->
                if (ex.id != exerciseId || ex.sets.size <= 1) ex
                else {
                    val remaining = ex.sets.filterNot { it.id == setId }
                        .mapIndexed { idx, s -> s.copy(setNumber = idx + 1) }
                    ex.copy(sets = remaining)
                }
            }
            recomputeSessionMetrics(session.copy(exercises = updated))
        }
    }

    private fun setEffort(exerciseId: String, effort: com.improvement.bodyapp.domain.ExerciseEffort) {
        updateSession { session ->
            val updated = session.exercises.map { ex ->
                if (ex.id != exerciseId) ex
                else ex.copy(effort = if (ex.effort == effort) null else effort)
            }
            session.copy(exercises = updated)
        }
    }

    private fun applyAiSuggestion(exerciseId: String, actionBadge: String) {
        val active = _uiState.value as? ActiveWorkoutUiState.Active ?: return
        val normalized = actionBadge.lowercase().trim()
        val numericMatch = Regex("""([+-]?\d+(?:\.\d+)?)""").find(normalized)
        val delta = numericMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()

        val isRepsAdjustment = normalized.contains("rep")
        val isLbs = normalized.contains("lb")
        val isKg = normalized.contains("kg")

        var appliedCount = 0
        updateSession { session ->
            val updated = session.exercises.map { ex ->
                if (ex.id != exerciseId) ex
                else ex.copy(
                    sets = ex.sets.map { set ->
                        if (set.isCompleted) set
                        else {
                            appliedCount++
                            when {
                                isRepsAdjustment && delta != null -> {
                                    set.copy(reps = (set.reps + delta.toInt()).coerceAtLeast(1))
                                }
                                delta != null && (isKg || isLbs || delta != 0.0) -> {
                                    val deltaKg = when {
                                        isLbs -> UnitConverter.displayToKg(delta, UnitSystem.IMPERIAL)
                                        isKg -> delta
                                        else -> UnitConverter.displayToKg(delta, active.unitSystem)
                                    }
                                    val baseKg = if (set.weightKg > 0.0) set.weightKg else (ex.historyHint?.lastWeightKg ?: 0.0)
                                    set.copy(weightKg = (baseKg + deltaKg).coerceAtLeast(0.0))
                                }
                                else -> set
                            }
                        }
                    }
                )
            }
            recomputeSessionMetrics(session.copy(exercises = updated))
        }

        if (appliedCount > 0) {
            _effects.tryEmit(ActiveWorkoutEffect.ShowSnackbar("Applied $actionBadge to $appliedCount set${if (appliedCount == 1) "" else "s"}"))
        } else {
            _effects.tryEmit(ActiveWorkoutEffect.ShowSnackbar("All sets already completed"))
        }
    }

    private fun addExercise(name: String, muscleGroup: String) {
        viewModelScope.launch {
            val cleanName = name.trim()
            if (cleanName.isEmpty()) return@launch
            val hints = workoutRepository.getExerciseHistoryHints(listOf(cleanName))
            val hint = hints[cleanName.lowercase()]
            val newEx = ActiveExerciseItem(
                id = newId(),
                exerciseName = cleanName,
                muscleGroup = muscleGroup.trim().ifEmpty { "General" },
                targetReps = "8-12",
                restSeconds = 90,
                historyHint = hint,
                sets = (1..3).map { num ->
                    ActiveSetItem(
                        id = newId(),
                        setNumber = num,
                        weightKg = hint?.lastWeightKg ?: 0.0,
                        reps = hint?.lastReps ?: 10,
                        isCompleted = false,
                        isNewPr = false
                    )
                },
                effort = null
            )
            updateSession { session ->
                recomputeSessionMetrics(session.copy(exercises = session.exercises + newEx))
            }
        }
    }

    private fun removeExercise(exerciseId: String) {
        updateSession { session ->
            recomputeSessionMetrics(session.copy(exercises = session.exercises.filterNot { it.id == exerciseId }))
        }
    }

    private fun setMinimized(minimized: Boolean) {
        val current = _uiState.value as? ActiveWorkoutUiState.Active ?: return
        _uiState.value = current.copy(isMinimized = minimized)
    }

    private fun startRestTimer(seconds: Int, totalOverride: Int? = null) {
        val safeSec = seconds.coerceIn(5, 600)
        val total = (totalOverride ?: safeSec).coerceAtLeast(safeSec)
        restTimerJob?.cancel()
        restEndAtMillis = System.currentTimeMillis() + safeSec * 1000L
        _restTimerState.value = RestTimerState(
            remainingSeconds = safeSec,
            totalSeconds = total,
            isRunning = true
        )
        (_uiState.value as? ActiveWorkoutUiState.Active)?.let { persistDraftAsync(it.session) }

        restTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val remaining = ((restEndAtMillis - System.currentTimeMillis() + 500L) / 1000L).toInt()
                if (remaining <= 0) {
                    restEndAtMillis = 0L
                    _restTimerState.value = RestTimerState(0, 0, false)
                    break
                } else {
                    _restTimerState.value = _restTimerState.value.copy(
                        remainingSeconds = remaining,
                        isRunning = true
                    )
                }
            }
        }
    }

    private fun adjustRestTimer(deltaSeconds: Int) {
        val current = _restTimerState.value
        val nextRemaining = (current.remainingSeconds + deltaSeconds).coerceIn(0, 600)
        if (nextRemaining <= 0) {
            stopRestTimerInternal()
            (_uiState.value as? ActiveWorkoutUiState.Active)?.let { persistDraftAsync(it.session) }
            return
        }
        val nextTotal = maxOf(current.totalSeconds, nextRemaining)
        startRestTimer(nextRemaining, totalOverride = nextTotal)
    }

    private fun stopRestTimerInternal() {
        restTimerJob?.cancel()
        restTimerJob = null
        restEndAtMillis = 0L
        _restTimerState.value = RestTimerState()
    }

    private fun finishWorkout() {
        val active = _uiState.value as? ActiveWorkoutUiState.Active ?: return
        val session = active.session
        viewModelScope.launch {
            val completedSets = session.exercises.flatMap { ex ->
                ex.sets.filter { it.isCompleted }.map { set ->
                    LoggedSetEntity(
                        sessionId = 0L,
                        exerciseName = ex.exerciseName,
                        setNumber = set.setNumber,
                        weightKg = set.weightKg,
                        reps = set.reps,
                        isCompleted = true,
                        isPr = set.isNewPr
                    )
                }
            }
            val totalVolume = WorkoutCalculator.calculateTotalVolumeKg(completedSets)
            val prCount = completedSets.count { it.isPr }

            val entity = WorkoutSessionEntity(
                dateEpochDay = session.targetDateEpochDay,
                workoutDayId = session.workoutDayId,
                title = session.title,
                startedAtMillis = session.startedAtMillis,
                completedAtMillis = System.currentTimeMillis(),
                totalVolumeKg = totalVolume,
                prCount = prCount,
                notes = session.notes.trim()
            )
            workoutRepository.saveWorkoutSession(entity, completedSets)
            workoutRepository.clearActiveWorkoutDraft()
            stopRestTimerInternal()
            _uiState.value = ActiveWorkoutUiState.Idle

            val volText = UnitConverter.formatWeight(totalVolume, active.unitSystem)
            val prSuffix = if (prCount > 0) " • $prCount PR${if (prCount == 1) "" else "s"}" else ""
            _effects.emit(
                ActiveWorkoutEffect.WorkoutSaved(
                    "Saved ${session.title} • ${completedSets.size} sets • $volText$prSuffix"
                )
            )
        }
    }

    private fun discardWorkout() {
        viewModelScope.launch {
            workoutRepository.clearActiveWorkoutDraft()
            stopRestTimerInternal()
            _uiState.value = ActiveWorkoutUiState.Idle
            _effects.emit(ActiveWorkoutEffect.WorkoutDiscarded)
        }
    }

    private fun updateSession(transform: (ActiveWorkoutSessionUi) -> ActiveWorkoutSessionUi) {
        val current = _uiState.value as? ActiveWorkoutUiState.Active ?: return
        val updated = transform(current.session)
        _uiState.value = current.copy(session = updated)
        persistDraftAsync(updated)
    }

    private fun persistDraftAsync(session: ActiveWorkoutSessionUi) {
        viewModelScope.launch { persistDraft(session) }
    }

    private suspend fun persistDraft(session: ActiveWorkoutSessionUi) {
        val draft = ActiveWorkoutDraft(
            workoutDayId = session.workoutDayId,
            title = session.title,
            startedAtMillis = session.startedAtMillis,
            targetDateEpochDay = session.targetDateEpochDay,
            exercises = session.exercises.map { ex ->
                ActiveExerciseDraft(
                    exerciseName = ex.exerciseName,
                    muscleGroup = ex.muscleGroup,
                    targetReps = ex.targetReps,
                    restSeconds = ex.restSeconds,
                    sets = ex.sets.map { s ->
                        ActiveSetDraft(
                            setNumber = s.setNumber,
                            weightKg = s.weightKg,
                            reps = s.reps,
                            isCompleted = s.isCompleted,
                            isNewPr = s.isNewPr
                        )
                    },
                    effort = ex.effort
                )
            },
            notes = session.notes,
            restEndAtMillis = restEndAtMillis,
            restTotalSeconds = _restTimerState.value.totalSeconds
        )
        runCatching { workoutRepository.saveActiveWorkoutDraft(draft) }
    }

    private fun buildSessionUi(
        workoutDayId: Long?,
        title: String,
        startedAtMillis: Long,
        targetDateEpochDay: Long,
        exercises: List<ActiveExerciseItem>,
        notes: String
    ): ActiveWorkoutSessionUi = recomputeSessionMetrics(
        ActiveWorkoutSessionUi(
            workoutDayId = workoutDayId,
            title = title,
            startedAtMillis = startedAtMillis,
            targetDateEpochDay = targetDateEpochDay,
            exercises = exercises,
            notes = notes
        )
    )

    private fun recomputeSessionMetrics(session: ActiveWorkoutSessionUi): ActiveWorkoutSessionUi {
        var vol = 0.0
        var completed = 0
        var total = 0
        var prs = 0
        for (ex in session.exercises) {
            for (s in ex.sets) {
                total++
                if (s.isCompleted) {
                    completed++
                    vol += s.weightKg.coerceAtLeast(0.0) * s.reps.coerceAtLeast(0)
                    if (s.isNewPr) prs++
                }
            }
        }
        return session.copy(
            completedVolumeKg = vol,
            completedSetCount = completed,
            totalSetCount = total,
            prCount = prs
        )
    }

    private fun parseFirstRepTarget(targetReps: String): Int {
        val match = Regex("""\d+""").find(targetReps)
        return match?.value?.toIntOrNull()?.coerceIn(1, 100) ?: 10
    }

    private fun newId(): String = UUID.randomUUID().toString()
}
