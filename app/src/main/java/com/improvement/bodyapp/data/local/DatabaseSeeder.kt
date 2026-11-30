package com.improvement.bodyapp.data.local

import androidx.room.withTransaction
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.SplitType

object DatabaseSeeder {

    private data class SeedExercise(
        val name: String,
        val muscleGroup: String,
        val targetSets: Int,
        val targetReps: String,
        val restSeconds: Int
    )

    private data class SeedDay(
        val title: String,
        val dayOfWeek: Int,
        val exercises: List<SeedExercise>
    )

    suspend fun seedIfEmpty(db: BodyDatabase) {
        db.withTransaction {
            val profileDao = db.userProfileDao()
            val profile = profileDao.getProfileOnce() ?: UserProfileEntity(id = 1).also {
                profileDao.upsertProfile(it)
            }

            val weightDao = db.weightLogDao()
            if (weightDao.countWeightLogs() == 0) {
                weightDao.insertWeightLog(
                    WeightLogEntity(
                        dateEpochDay = CalendarUtils.todayEpochDay(),
                        weightKg = profile.currentWeightKg,
                        notes = "Starting weight"
                    )
                )
            }

            val planDao = db.workoutPlanDao()
            if (planDao.countPlans() == 0) {
                seedPresetPlans(planDao)
            }
        }
    }

    private suspend fun seedPresetPlans(planDao: WorkoutPlanDao) {
        insertPlan(
            planDao = planDao,
            plan = WorkoutPlanEntity(
                name = "Full Body 3-Day",
                splitType = SplitType.FULL_BODY.name,
                description = "Balanced 3-day full-body strength and hypertrophy program.",
                isPreset = true,
                isActive = true
            ),
            days = listOf(
                SeedDay(
                    title = "Full Body A",
                    dayOfWeek = 1,
                    exercises = listOf(
                        SeedExercise("Barbell Squat", "Quads", 4, "6-8", 120),
                        SeedExercise("Barbell Bench Press", "Chest", 4, "6-8", 120),
                        SeedExercise("Bent-Over Barbell Row", "Back", 3, "8-10", 90),
                        SeedExercise("Overhead Press", "Shoulders", 3, "8-10", 90),
                        SeedExercise("Plank", "Core", 3, "45s", 60)
                    )
                ),
                SeedDay(
                    title = "Full Body B",
                    dayOfWeek = 3,
                    exercises = listOf(
                        SeedExercise("Romanian Deadlift", "Hamstrings", 4, "8", 120),
                        SeedExercise("Incline Dumbbell Press", "Chest", 3, "8-10", 90),
                        SeedExercise("Lat Pulldown", "Back", 3, "10-12", 90),
                        SeedExercise("Bulgarian Split Squat", "Quads", 3, "10", 90),
                        SeedExercise("Dumbbell Lateral Raise", "Shoulders", 3, "12-15", 60)
                    )
                ),
                SeedDay(
                    title = "Full Body C",
                    dayOfWeek = 5,
                    exercises = listOf(
                        SeedExercise("Leg Press", "Quads", 3, "10-12", 90),
                        SeedExercise("Dumbbell Bench Press", "Chest", 3, "8-10", 90),
                        SeedExercise("Seated Cable Row", "Back", 3, "10-12", 90),
                        SeedExercise("Face Pull", "Rear Delts", 3, "15", 60),
                        SeedExercise("Hammer Curl", "Biceps", 3, "12", 60)
                    )
                )
            )
        )

        insertPlan(
            planDao = planDao,
            plan = WorkoutPlanEntity(
                name = "Push / Pull / Legs (6-Day)",
                splitType = SplitType.PPL.name,
                description = "High-frequency 6-day push, pull, and legs split.",
                isPreset = true,
                isActive = false
            ),
            days = listOf(
                SeedDay(
                    title = "Push A (Strength)",
                    dayOfWeek = 1,
                    exercises = listOf(
                        SeedExercise("Barbell Bench Press", "Chest", 4, "5-8", 120),
                        SeedExercise("Overhead Press", "Shoulders", 3, "6-8", 120),
                        SeedExercise("Incline Dumbbell Press", "Chest", 3, "8-10", 90),
                        SeedExercise("Dumbbell Lateral Raise", "Shoulders", 3, "12-15", 60),
                        SeedExercise("Triceps Rope Pushdown", "Triceps", 3, "10-12", 60)
                    )
                ),
                SeedDay(
                    title = "Pull A (Strength)",
                    dayOfWeek = 2,
                    exercises = listOf(
                        SeedExercise("Deadlift", "Back", 3, "5", 150),
                        SeedExercise("Lat Pulldown", "Back", 4, "8-10", 90),
                        SeedExercise("Chest-Supported Row", "Back", 3, "8-10", 90),
                        SeedExercise("Face Pull", "Rear Delts", 3, "15", 60),
                        SeedExercise("Barbell Curl", "Biceps", 3, "10-12", 60)
                    )
                ),
                SeedDay(
                    title = "Legs A (Quads)",
                    dayOfWeek = 3,
                    exercises = listOf(
                        SeedExercise("Barbell Squat", "Quads", 4, "6-8", 120),
                        SeedExercise("Leg Press", "Quads", 3, "10-12", 90),
                        SeedExercise("Walking Lunges", "Glutes", 3, "12", 90),
                        SeedExercise("Seated Leg Curl", "Hamstrings", 3, "10-12", 60),
                        SeedExercise("Standing Calf Raise", "Calves", 4, "12-15", 60)
                    )
                ),
                SeedDay(
                    title = "Push B (Hypertrophy)",
                    dayOfWeek = 4,
                    exercises = listOf(
                        SeedExercise("Incline Barbell Press", "Chest", 4, "8-10", 90),
                        SeedExercise("Dumbbell Shoulder Press", "Shoulders", 3, "8-10", 90),
                        SeedExercise("Cable Chest Fly", "Chest", 3, "12-15", 60),
                        SeedExercise("Overhead Triceps Extension", "Triceps", 3, "10-12", 60),
                        SeedExercise("Dumbbell Lateral Raise", "Shoulders", 4, "15", 60)
                    )
                ),
                SeedDay(
                    title = "Pull B (Hypertrophy)",
                    dayOfWeek = 5,
                    exercises = listOf(
                        SeedExercise("Bent-Over Barbell Row", "Back", 4, "8-10", 90),
                        SeedExercise("Single-Arm Dumbbell Row", "Back", 3, "10", 90),
                        SeedExercise("Straight-Arm Pulldown", "Back", 3, "12-15", 60),
                        SeedExercise("Rear Delt Fly", "Rear Delts", 3, "15", 60),
                        SeedExercise("Incline Dumbbell Curl", "Biceps", 3, "10-12", 60)
                    )
                ),
                SeedDay(
                    title = "Legs B (Posterior)",
                    dayOfWeek = 6,
                    exercises = listOf(
                        SeedExercise("Romanian Deadlift", "Hamstrings", 4, "8-10", 120),
                        SeedExercise("Goblet Squat", "Quads", 3, "10-12", 90),
                        SeedExercise("Bulgarian Split Squat", "Glutes", 3, "10", 90),
                        SeedExercise("Lying Leg Curl", "Hamstrings", 3, "10-12", 60),
                        SeedExercise("Seated Calf Raise", "Calves", 4, "15", 60)
                    )
                )
            )
        )

        insertPlan(
            planDao = planDao,
            plan = WorkoutPlanEntity(
                name = "Upper / Lower (4-Day)",
                splitType = SplitType.UPPER_LOWER.name,
                description = "Classic 4-day upper/lower split balancing strength and recovery.",
                isPreset = true,
                isActive = false
            ),
            days = listOf(
                SeedDay(
                    title = "Upper A (Strength)",
                    dayOfWeek = 1,
                    exercises = listOf(
                        SeedExercise("Barbell Bench Press", "Chest", 4, "6-8", 120),
                        SeedExercise("Bent-Over Barbell Row", "Back", 4, "6-8", 120),
                        SeedExercise("Overhead Press", "Shoulders", 3, "8-10", 90),
                        SeedExercise("Lat Pulldown", "Back", 3, "10-12", 90),
                        SeedExercise("Triceps Rope Pushdown", "Triceps", 3, "10-12", 60)
                    )
                ),
                SeedDay(
                    title = "Lower A (Squat Focus)",
                    dayOfWeek = 2,
                    exercises = listOf(
                        SeedExercise("Barbell Squat", "Quads", 4, "6-8", 120),
                        SeedExercise("Romanian Deadlift", "Hamstrings", 3, "8-10", 90),
                        SeedExercise("Leg Extension", "Quads", 3, "12-15", 60),
                        SeedExercise("Seated Leg Curl", "Hamstrings", 3, "10-12", 60),
                        SeedExercise("Standing Calf Raise", "Calves", 4, "12-15", 60)
                    )
                ),
                SeedDay(
                    title = "Upper B (Hypertrophy)",
                    dayOfWeek = 4,
                    exercises = listOf(
                        SeedExercise("Incline Dumbbell Press", "Chest", 4, "8-10", 90),
                        SeedExercise("Seated Cable Row", "Back", 4, "10-12", 90),
                        SeedExercise("Dumbbell Shoulder Press", "Shoulders", 3, "10-12", 90),
                        SeedExercise("Face Pull", "Rear Delts", 3, "15", 60),
                        SeedExercise("Hammer Curl", "Biceps", 3, "12", 60)
                    )
                ),
                SeedDay(
                    title = "Lower B (Hinge Focus)",
                    dayOfWeek = 5,
                    exercises = listOf(
                        SeedExercise("Deadlift", "Back", 3, "5", 150),
                        SeedExercise("Leg Press", "Quads", 3, "10-12", 90),
                        SeedExercise("Bulgarian Split Squat", "Glutes", 3, "10", 90),
                        SeedExercise("Lying Leg Curl", "Hamstrings", 3, "10-12", 60),
                        SeedExercise("Hanging Leg Raise", "Core", 3, "12-15", 60)
                    )
                )
            )
        )
    }

    private suspend fun insertPlan(
        planDao: WorkoutPlanDao,
        plan: WorkoutPlanEntity,
        days: List<SeedDay>
    ) {
        val planId = planDao.insertPlan(plan)
        days.forEachIndexed { dayIndex, seedDay ->
            val dayId = planDao.insertDay(
                WorkoutDayEntity(
                    planId = planId,
                    title = seedDay.title,
                    dayOfWeek = seedDay.dayOfWeek,
                    sortOrder = dayIndex
                )
            )
            val templates = seedDay.exercises.mapIndexed { exIndex, ex ->
                ExerciseTemplateEntity(
                    workoutDayId = dayId,
                    name = ex.name,
                    muscleGroup = ex.muscleGroup,
                    targetSets = ex.targetSets,
                    targetReps = ex.targetReps,
                    restSeconds = ex.restSeconds,
                    sortOrder = exIndex
                )
            }
            planDao.insertExercises(templates)
        }
    }
}
