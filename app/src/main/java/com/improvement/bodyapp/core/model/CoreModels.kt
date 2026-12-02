package com.improvement.bodyapp.core.model

import androidx.compose.runtime.Immutable
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.ExerciseEffort
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.PhysiqueNudgeSettings
import com.improvement.bodyapp.domain.ProgressPhotoPose
import com.improvement.bodyapp.domain.SavedProfileSlot
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import kotlinx.serialization.Serializable

const val DEFAULT_PROFILE_ID = "you"
const val PARTNER_PROFILE_ID = "partner"

@Serializable
enum class AiProvider(val label: String) {
    GEMINI("Gemini (Vision + Coach)"),
    DEEPSEEK("DeepSeek (Coach)"),
    HYBRID("Hybrid (Gemini Vision + DeepSeek Coach)")
}

@Immutable
@Serializable
data class ExerciseTemplateModel(
    val id: Long = 0L,
    val workoutDayId: Long = 0L,
    val name: String,
    val muscleGroup: String,
    val targetSets: Int,
    val targetReps: String,
    val restSeconds: Int,
    val notes: String = "",
    val sortOrder: Int = 0
)

@Immutable
@Serializable
data class WorkoutDayModel(
    val id: Long = 0L,
    val planId: Long = 0L,
    val title: String,
    val dayOfWeek: Int,
    val sortOrder: Int = 0,
    val exercises: List<ExerciseTemplateModel> = emptyList()
)

@Immutable
@Serializable
data class WorkoutPlanModel(
    val id: Long = 0L,
    val name: String,
    val splitType: SplitType = SplitType.CUSTOM,
    val description: String = "",
    val isPreset: Boolean = false,
    val isActive: Boolean = false,
    val days: List<WorkoutDayModel> = emptyList()
)

@Immutable
@Serializable
data class LoggedSetModel(
    val id: Long = 0L,
    val sessionId: Long = 0L,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isCompleted: Boolean,
    val isPr: Boolean = false
)

@Immutable
@Serializable
data class WorkoutSessionModel(
    val id: Long = 0L,
    val profileId: String = DEFAULT_PROFILE_ID,
    val dateEpochDay: Long,
    val workoutDayId: Long? = null,
    val title: String,
    val startedAtMillis: Long,
    val completedAtMillis: Long,
    val totalVolumeKg: Double,
    val prCount: Int = 0,
    val notes: String = "",
    val sets: List<LoggedSetModel> = emptyList()
)

@Immutable
@Serializable
data class MealLogModel(
    val id: Long = 0L,
    val profileId: String = DEFAULT_PROFILE_ID,
    val dateEpochDay: Long,
    val mealType: MealType = MealType.LUNCH,
    val timestampMillis: Long,
    val title: String,
    val photoPath: String? = null,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val itemsJson: String = "[]",
    val analysisSource: AnalysisSource = AnalysisSource.MANUAL,
    val notes: String = "",
    val isFavorite: Boolean = false
)

@Immutable
@Serializable
data class WeightLogModel(
    val id: Long = 0L,
    val profileId: String = DEFAULT_PROFILE_ID,
    val dateEpochDay: Long,
    val weightKg: Double,
    val notes: String = ""
)

@Immutable
@Serializable
data class HydrationLogModel(
    val dateEpochDay: Long,
    val profileId: String = DEFAULT_PROFILE_ID,
    val amountMl: Int
)

@Immutable
@Serializable
data class DailyStepsModel(
    val dateEpochDay: Long,
    val profileId: String = DEFAULT_PROFILE_ID,
    val steps: Int,
    val goalSteps: Int = 8_000,
    val updatedAtMillis: Long = 0L
)

@Immutable
@Serializable
data class BodyMeasurementModel(
    val id: String,
    val profileId: String = DEFAULT_PROFILE_ID,
    val dateEpochDay: Long,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val armsCm: Double? = null,
    val thighsCm: Double? = null,
    val hipsCm: Double? = null,
    val neckCm: Double? = null
)

@Immutable
@Serializable
data class ProgressPhotoModel(
    val id: String,
    val profileId: String = DEFAULT_PROFILE_ID,
    val dateEpochDay: Long,
    val pose: ProgressPhotoPose = ProgressPhotoPose.FRONT,
    val photoPath: String,
    val weightKg: Double
)

@Immutable
@Serializable
data class RecoveryCheckInModel(
    val dateEpochDay: Long,
    val profileId: String = DEFAULT_PROFILE_ID,
    val sleepHours: Double,
    val energyScore: Int,
    val sorenessLevel: Int
)

@Immutable
@Serializable
data class ActiveSetDraft(
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isCompleted: Boolean,
    val isNewPr: Boolean = false
)

@Immutable
@Serializable
data class ActiveExerciseDraft(
    val exerciseName: String,
    val muscleGroup: String,
    val targetReps: String,
    val restSeconds: Int,
    val sets: List<ActiveSetDraft>,
    val effort: ExerciseEffort? = null
)

@Immutable
@Serializable
data class ActiveWorkoutDraft(
    val profileId: String = DEFAULT_PROFILE_ID,
    val workoutDayId: Long? = null,
    val title: String,
    val startedAtMillis: Long,
    val targetDateEpochDay: Long,
    val exercises: List<ActiveExerciseDraft>,
    val notes: String = "",
    val restEndAtMillis: Long = 0L,
    val restTotalSeconds: Int = 0
)

@Immutable
@Serializable
data class UserProfileModel(
    val id: Int = 1,
    val sex: String = "MALE",
    val age: Int = 26,
    val heightCm: Double = 175.0,
    val currentWeightKg: Double = 75.0,
    val goalWeightKg: Double = 72.0,
    val activityLevel: String = "MODERATE",
    val fitnessGoal: String = "LOSE_FAT",
    val useAutoTargets: Boolean = true,
    val manualCalories: Int = 2200,
    val manualProteinG: Int = 150,
    val manualCarbsG: Int = 220,
    val manualFatG: Int = 70,
    val manualWaterMl: Int = 2600,
    val weeklyWorkoutTarget: Int = 4,
    val unitSystem: UnitSystem = UnitSystem.METRIC
)

@Immutable
@Serializable
data class GroceryCheckItemModel(
    val itemKey: String,
    val profileId: String = DEFAULT_PROFILE_ID,
    val isChecked: Boolean
)

@Immutable
@Serializable
data class BackupSettingsPayload(
    val themeMode: String = ThemeMode.LIGHT.name,
    val stepGoal: Int = 8_000,
    val activeProfileSlotId: String = DEFAULT_PROFILE_ID,
    val aiProvider: String = AiProvider.HYBRID.name,
    val geminiModel: String = "gemini-2.5-flash",
    val deepseekModel: String = "deepseek-chat",
    val eveningStepNudge: Boolean = true,
    val dinnerProteinAlert: Boolean = true,
    val hydrationPaceCheck: Boolean = false
)

@Immutable
@Serializable
data class BackupPayload(
    val version: Int = 2,
    val exportedAtMillis: Long,
    val settings: BackupSettingsPayload = BackupSettingsPayload(),
    val profile: UserProfileModel = UserProfileModel(),
    val workoutPlans: List<WorkoutPlanModel> = emptyList(),
    val workoutSessions: List<WorkoutSessionModel> = emptyList(),
    val meals: List<MealLogModel> = emptyList(),
    val weightLogs: List<WeightLogModel> = emptyList(),
    val hydrationLogs: List<HydrationLogModel> = emptyList(),
    val dailySteps: List<DailyStepsModel> = emptyList(),
    val measurements: List<BodyMeasurementModel> = emptyList(),
    val progressPhotos: List<ProgressPhotoModel> = emptyList(),
    val recoveryCheckIns: List<RecoveryCheckInModel> = emptyList()
)

@Immutable
data class AppSettingsSnapshot(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val stepGoal: Int = 8_000,
    val activeProfileSlotId: String = DEFAULT_PROFILE_ID,
    val aiProvider: AiProvider = AiProvider.HYBRID,
    val geminiModel: String = "gemini-2.5-flash",
    val deepseekModel: String = "deepseek-chat",
    val nudgeSettings: PhysiqueNudgeSettings = PhysiqueNudgeSettings(),
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val savedProfiles: List<SavedProfileSlot> = emptyList(),
    val appLockEnabled: Boolean = false
)
