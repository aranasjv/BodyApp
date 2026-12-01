package com.improvement.bodyapp.data.local

import com.improvement.bodyapp.core.model.BodyMeasurementModel
import com.improvement.bodyapp.core.model.DailyStepsModel
import com.improvement.bodyapp.core.model.ExerciseTemplateModel
import com.improvement.bodyapp.core.model.HydrationLogModel
import com.improvement.bodyapp.core.model.LoggedSetModel
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.ProgressPhotoModel
import com.improvement.bodyapp.core.model.RecoveryCheckInModel
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.model.WeightLogModel
import com.improvement.bodyapp.core.model.WorkoutDayModel
import com.improvement.bodyapp.core.model.WorkoutPlanModel
import com.improvement.bodyapp.core.model.WorkoutSessionModel
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.BodyMeasurementEntry
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.ProgressPhotoEntry
import com.improvement.bodyapp.domain.ProgressPhotoPose
import com.improvement.bodyapp.domain.RecoveryCheckIn
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.UnitSystem

fun ExerciseTemplateEntity.toModel(): ExerciseTemplateModel = ExerciseTemplateModel(
    id = id,
    workoutDayId = workoutDayId,
    name = name,
    muscleGroup = muscleGroup,
    targetSets = targetSets,
    targetReps = targetReps,
    restSeconds = restSeconds,
    notes = notes,
    sortOrder = sortOrder
)

fun ExerciseTemplateModel.toEntity(): ExerciseTemplateEntity = ExerciseTemplateEntity(
    id = id,
    workoutDayId = workoutDayId,
    name = name,
    muscleGroup = muscleGroup,
    targetSets = targetSets,
    targetReps = targetReps,
    restSeconds = restSeconds,
    notes = notes,
    sortOrder = sortOrder
)

fun DayWithExercisesRelation.toModel(): WorkoutDayModel = WorkoutDayModel(
    id = day.id,
    planId = day.planId,
    title = day.title,
    dayOfWeek = day.dayOfWeek,
    sortOrder = day.sortOrder,
    exercises = exercises.sortedBy { it.sortOrder }.map { it.toModel() }
)

fun PlanWithDaysRelation.toModel(): WorkoutPlanModel = WorkoutPlanModel(
    id = plan.id,
    name = plan.name,
    splitType = runCatching { SplitType.valueOf(plan.splitType) }.getOrDefault(SplitType.CUSTOM),
    description = plan.description,
    isPreset = plan.isPreset,
    isActive = plan.isActive,
    days = days.sortedBy { it.day.sortOrder }.map { it.toModel() }
)

fun LoggedSetEntity.toModel(): LoggedSetModel = LoggedSetModel(
    id = id,
    sessionId = sessionId,
    exerciseName = exerciseName,
    setNumber = setNumber,
    weightKg = weightKg,
    reps = reps,
    isCompleted = isCompleted,
    isPr = isPr
)

fun LoggedSetModel.toEntity(sessionIdOverride: Long = sessionId): LoggedSetEntity = LoggedSetEntity(
    id = id,
    sessionId = sessionIdOverride,
    exerciseName = exerciseName,
    setNumber = setNumber,
    weightKg = weightKg,
    reps = reps,
    isCompleted = isCompleted,
    isPr = isPr
)

fun SessionWithSetsRelation.toModel(): WorkoutSessionModel = WorkoutSessionModel(
    id = session.id,
    profileId = session.profileId,
    dateEpochDay = session.dateEpochDay,
    workoutDayId = session.workoutDayId,
    title = session.title,
    startedAtMillis = session.startedAtMillis,
    completedAtMillis = session.completedAtMillis,
    totalVolumeKg = session.totalVolumeKg,
    prCount = session.prCount,
    notes = session.notes,
    sets = sets.sortedWith(compareBy({ it.exerciseName }, { it.setNumber })).map { it.toModel() }
)

fun WorkoutSessionModel.toEntity(): WorkoutSessionEntity = WorkoutSessionEntity(
    id = id,
    dateEpochDay = dateEpochDay,
    workoutDayId = workoutDayId,
    title = title,
    startedAtMillis = startedAtMillis,
    completedAtMillis = completedAtMillis,
    totalVolumeKg = totalVolumeKg,
    prCount = prCount,
    notes = notes,
    profileId = profileId
)

fun MealLogEntity.toModel(): MealLogModel = MealLogModel(
    id = id,
    profileId = profileId,
    dateEpochDay = dateEpochDay,
    mealType = runCatching { MealType.valueOf(mealType) }.getOrDefault(MealType.LUNCH),
    timestampMillis = timestampMillis,
    title = title,
    photoPath = photoPath,
    calories = calories,
    proteinG = proteinG,
    carbsG = carbsG,
    fatG = fatG,
    itemsJson = itemsJson,
    analysisSource = runCatching { AnalysisSource.valueOf(analysisSource) }.getOrDefault(AnalysisSource.MANUAL),
    notes = notes,
    isFavorite = isFavorite
)

fun MealLogModel.toEntity(): MealLogEntity = MealLogEntity(
    id = id,
    dateEpochDay = dateEpochDay,
    mealType = mealType.name,
    timestampMillis = timestampMillis,
    title = title,
    photoPath = photoPath,
    calories = calories,
    proteinG = proteinG,
    carbsG = carbsG,
    fatG = fatG,
    itemsJson = itemsJson,
    analysisSource = analysisSource.name,
    notes = notes,
    isFavorite = isFavorite,
    profileId = profileId
)

fun WeightLogEntity.toModel(): WeightLogModel = WeightLogModel(
    id = id,
    profileId = profileId,
    dateEpochDay = dateEpochDay,
    weightKg = weightKg,
    notes = notes
)

fun WeightLogModel.toEntity(): WeightLogEntity = WeightLogEntity(
    id = id,
    dateEpochDay = dateEpochDay,
    weightKg = weightKg,
    notes = notes,
    profileId = profileId
)

fun HydrationLogEntity.toModel(): HydrationLogModel = HydrationLogModel(
    dateEpochDay = dateEpochDay,
    profileId = profileId,
    amountMl = amountMl
)

fun HydrationLogModel.toEntity(): HydrationLogEntity = HydrationLogEntity(
    dateEpochDay = dateEpochDay,
    amountMl = amountMl,
    profileId = profileId
)

fun DailyStepsEntity.toModel(): DailyStepsModel = DailyStepsModel(
    dateEpochDay = dateEpochDay,
    profileId = profileId,
    steps = steps,
    goalSteps = goalSteps,
    updatedAtMillis = updatedAtMillis
)

fun DailyStepsModel.toEntity(): DailyStepsEntity = DailyStepsEntity(
    dateEpochDay = dateEpochDay,
    profileId = profileId,
    steps = steps,
    goalSteps = goalSteps,
    updatedAtMillis = updatedAtMillis
)

fun BodyMeasurementEntity.toModel(): BodyMeasurementModel = BodyMeasurementModel(
    id = id,
    profileId = profileId,
    dateEpochDay = dateEpochDay,
    waistCm = waistCm,
    chestCm = chestCm,
    armsCm = armsCm,
    thighsCm = thighsCm,
    hipsCm = hipsCm,
    neckCm = neckCm
)

fun BodyMeasurementModel.toEntity(): BodyMeasurementEntity = BodyMeasurementEntity(
    id = id,
    profileId = profileId,
    dateEpochDay = dateEpochDay,
    waistCm = waistCm,
    chestCm = chestCm,
    armsCm = armsCm,
    thighsCm = thighsCm,
    hipsCm = hipsCm,
    neckCm = neckCm
)

fun BodyMeasurementModel.toLegacyEntry(): BodyMeasurementEntry = BodyMeasurementEntry(
    id = id,
    dateEpochDay = dateEpochDay,
    waistCm = waistCm,
    chestCm = chestCm,
    armsCm = armsCm,
    thighsCm = thighsCm,
    hipsCm = hipsCm,
    neckCm = neckCm
)

fun ProgressPhotoEntity.toModel(): ProgressPhotoModel = ProgressPhotoModel(
    id = id,
    profileId = profileId,
    dateEpochDay = dateEpochDay,
    pose = runCatching { ProgressPhotoPose.valueOf(pose) }.getOrDefault(ProgressPhotoPose.FRONT),
    photoPath = photoPath,
    weightKg = weightKg
)

fun ProgressPhotoModel.toEntity(): ProgressPhotoEntity = ProgressPhotoEntity(
    id = id,
    profileId = profileId,
    dateEpochDay = dateEpochDay,
    pose = pose.name,
    photoPath = photoPath,
    weightKg = weightKg
)

fun ProgressPhotoModel.toLegacyEntry(): ProgressPhotoEntry = ProgressPhotoEntry(
    id = id,
    dateEpochDay = dateEpochDay,
    pose = pose,
    photoPath = photoPath,
    weightKg = weightKg
)

fun RecoveryCheckInEntity.toModel(): RecoveryCheckInModel = RecoveryCheckInModel(
    dateEpochDay = dateEpochDay,
    profileId = profileId,
    sleepHours = sleepHours,
    energyScore = energyScore,
    sorenessLevel = sorenessLevel
)

fun RecoveryCheckInModel.toEntity(): RecoveryCheckInEntity = RecoveryCheckInEntity(
    dateEpochDay = dateEpochDay,
    profileId = profileId,
    sleepHours = sleepHours,
    energyScore = energyScore,
    sorenessLevel = sorenessLevel
)

fun RecoveryCheckInModel.toLegacyEntry(): RecoveryCheckIn = RecoveryCheckIn(
    dateEpochDay = dateEpochDay,
    sleepHours = sleepHours,
    energyScore = energyScore,
    sorenessLevel = sorenessLevel
)

fun UserProfileEntity.toModel(): UserProfileModel = UserProfileModel(
    id = id,
    sex = sex,
    age = age,
    heightCm = heightCm,
    currentWeightKg = currentWeightKg,
    goalWeightKg = goalWeightKg,
    activityLevel = activityLevel,
    fitnessGoal = fitnessGoal,
    useAutoTargets = useAutoTargets,
    manualCalories = manualCalories,
    manualProteinG = manualProteinG,
    manualCarbsG = manualCarbsG,
    manualFatG = manualFatG,
    manualWaterMl = manualWaterMl,
    weeklyWorkoutTarget = weeklyWorkoutTarget,
    unitSystem = runCatching { UnitSystem.valueOf(unitSystem) }.getOrDefault(UnitSystem.METRIC)
)

fun UserProfileModel.toEntity(): UserProfileEntity = UserProfileEntity(
    id = id,
    sex = sex,
    age = age,
    heightCm = heightCm,
    currentWeightKg = currentWeightKg,
    goalWeightKg = goalWeightKg,
    activityLevel = activityLevel,
    fitnessGoal = fitnessGoal,
    useAutoTargets = useAutoTargets,
    manualCalories = manualCalories,
    manualProteinG = manualProteinG,
    manualCarbsG = manualCarbsG,
    manualFatG = manualFatG,
    manualWaterMl = manualWaterMl,
    weeklyWorkoutTarget = weeklyWorkoutTarget,
    unitSystem = unitSystem.name
)
