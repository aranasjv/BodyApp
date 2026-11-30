package com.improvement.bodyapp.data.ai

import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import com.improvement.bodyapp.domain.WorkoutSuggestionItem
import kotlin.math.roundToInt

object WorkoutCoachParser {

    fun parse(
        rawContent: String,
        source: AnalysisSource = AnalysisSource.DEEPSEEK
    ): WorkoutCoachInsight? {
        val jsonText = extractJsonObject(rawContent) ?: return null
        val root = runCatching { MiniJsonParser(jsonText).parseValue() as? Map<*, *> }.getOrNull()
            ?: return null

        val headline = (root["headline"] as? String)?.trim().orEmpty()
        val summary = (root["summary"] as? String)?.trim().orEmpty()
        if (headline.isEmpty() && summary.isEmpty()) return null

        val highlights = (root["progress_highlights"] as? List<*>)
            ?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
            .orEmpty()

        val suggestions = (root["suggestions"] as? List<*>)
            ?.mapNotNull { entry ->
                val map = entry as? Map<*, *> ?: return@mapNotNull null
                val exName = (map["exercise_name"] as? String)?.trim().orEmpty()
                val badge = (map["action_badge"] as? String)?.trim().orEmpty()
                val detail = (map["detail"] as? String)?.trim().orEmpty()
                if (exName.isNotEmpty() && detail.isNotEmpty()) {
                    WorkoutSuggestionItem(
                        exerciseName = exName,
                        actionBadge = badge.ifEmpty { "Progress" },
                        detail = detail
                    )
                } else {
                    null
                }
            }
            .orEmpty()

        return WorkoutCoachInsight(
            headline = headline.ifEmpty { "Workout & Progress Summary" },
            summary = summary.ifEmpty { "Keep progressing gradually with clean form." },
            progressHighlights = highlights.take(4),
            suggestions = suggestions.take(5),
            source = source
        )
    }

    fun buildLocalCoachInsight(
        sessions: List<WorkoutSessionWithSets>,
        todaysScheduledDay: WorkoutDayWithExercises?,
        activePlan: WorkoutPlanWithDays?,
        todaySteps: Int,
        stepCalories: Int,
        unitSystem: UnitSystem,
        errorNote: String? = null
    ): WorkoutCoachInsight {
        val today = CalendarUtils.todayEpochDay()
        val last7DaysSessions = sessions.filter { it.session.dateEpochDay >= today - 6L }
        val totalWeekVolume = last7DaysSessions.sumOf { it.session.totalVolumeKg }
        val weekPrs = last7DaysSessions.sumOf { it.sets.count { s -> s.isPr && s.isCompleted } }

        val headline = when {
            last7DaysSessions.isEmpty() && todaysScheduledDay != null ->
                "Ready for ${todaysScheduledDay.day.title}"
            last7DaysSessions.isNotEmpty() -> {
                val latest = last7DaysSessions.maxByOrNull { it.session.completedAtMillis }
                "${last7DaysSessions.size} Workout${if (last7DaysSessions.size == 1) "" else "s"} This Week • Latest: ${latest?.session?.title ?: "Session"}"
            }
            else -> "Smart Progressive Overload Coach"
        }

        val unitLabel = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
        val volumeText = if (unitSystem == UnitSystem.METRIC) {
            "${totalWeekVolume.roundToInt()} kg"
        } else {
            "${(totalWeekVolume * 2.20462).roundToInt()} lbs"
        }

        val stepNote = if (todaySteps > 0) {
            " Today's $todaySteps steps add ~$stepCalories kcal walking burn."
        } else {
            ""
        }

        val summary = if (last7DaysSessions.isEmpty()) {
            "Start today's ${todaysScheduledDay?.day?.title ?: activePlan?.plan?.name ?: "workout"} session to unlock rep & weight progression targets.$stepNote"
        } else {
            "Completed ${last7DaysSessions.size} session(s) in the last 7 days with $volumeText total volume" +
                (if (weekPrs > 0) " and $weekPrs new PR(s)" else "") +
                ".$stepNote"
        }

        val highlights = buildList {
            if (last7DaysSessions.isNotEmpty()) {
                add("${last7DaysSessions.size} sessions in 7d • $volumeText volume")
            }
            if (weekPrs > 0) {
                add("$weekPrs PR set${if (weekPrs == 1) "" else "s"} achieved")
            }
            if (todaySteps > 0) {
                add("$todaySteps steps (~$stepCalories kcal burned)")
            }
        }

        val completedSetsByExercise = sessions
            .sortedByDescending { it.session.completedAtMillis }
            .flatMap { it.sets }
            .filter { it.isCompleted }
            .groupBy { it.exerciseName.trim().lowercase() }

        val targetExercises = todaysScheduledDay?.exercises.orEmpty()
        val suggestions = if (targetExercises.isNotEmpty()) {
            targetExercises.take(4).map { template ->
                val history = completedSetsByExercise[template.name.trim().lowercase()].orEmpty()
                buildSuggestionForExercise(
                    exerciseName = template.name,
                    targetRepsRaw = template.targetReps,
                    recentCompletedSets = history.take(4),
                    unitSystem = unitSystem,
                    unitLabel = unitLabel
                )
            }
        } else {
            sessions.sortedByDescending { it.session.completedAtMillis }
                .flatMap { it.sets }
                .filter { it.isCompleted }
                .distinctBy { it.exerciseName.trim().lowercase() }
                .take(4)
                .map { set ->
                    buildSuggestionForExercise(
                        exerciseName = set.exerciseName,
                        targetRepsRaw = "${set.reps}",
                        recentCompletedSets = completedSetsByExercise[set.exerciseName.trim().lowercase()].orEmpty().take(4),
                        unitSystem = unitSystem,
                        unitLabel = unitLabel
                    )
                }
        }

        val finalSuggestions = suggestions.ifEmpty {
            listOf(
                WorkoutSuggestionItem(
                    exerciseName = "First Session Baseline",
                    actionBadge = "Log Sets",
                    detail = "Complete and check off your working sets so Coach can suggest exact weight bumps or extra reps."
                )
            )
        }

        return WorkoutCoachInsight(
            headline = headline,
            summary = summary,
            progressHighlights = highlights,
            suggestions = finalSuggestions,
            source = AnalysisSource.DEMO,
            errorNote = errorNote
        )
    }

    private fun buildSuggestionForExercise(
        exerciseName: String,
        targetRepsRaw: String,
        recentCompletedSets: List<com.improvement.bodyapp.data.local.LoggedSetEntity>,
        unitSystem: UnitSystem,
        unitLabel: String
    ): WorkoutSuggestionItem {
        if (recentCompletedSets.isEmpty()) {
            return WorkoutSuggestionItem(
                exerciseName = exerciseName,
                actionBadge = "Target $targetRepsRaw",
                detail = "No sets logged yet — start with a comfortable weight keeping 2 reps in reserve."
            )
        }

        val lastWeightKg = recentCompletedSets.first().weightKg
        val avgReps = recentCompletedSets.map { it.reps }.average()
        val (minTarget, maxTarget) = parseRepRange(targetRepsRaw)

        val lowerName = exerciseName.lowercase()
        if (lowerName.contains("treadmill") || lowerName.contains("walk") || lowerName.contains("jog")) {
            return WorkoutSuggestionItem(
                exerciseName = exerciseName,
                actionBadge = "+1% inc / +3m",
                detail = "Build stamina smoothly by adding +1% incline or 3 extra minutes while keeping nasal breathing comfortable."
            )
        }

        if (lastWeightKg <= 0.1) {
            return WorkoutSuggestionItem(
                exerciseName = exerciseName,
                actionBadge = "+2 reps / +5s",
                detail = "Last avg ${avgReps.roundToInt()} reps bodyweight — push for +2 clean reps or +5s hold today."
            )
        }

        val displayWeight = if (unitSystem == UnitSystem.METRIC) {
            lastWeightKg
        } else {
            lastWeightKg * 2.20462
        }
        val bumpDisplay = if (unitSystem == UnitSystem.METRIC) {
            if (displayWeight < 10.0) "+1–2 kg" else "+2.5 kg"
        } else {
            if (displayWeight < 20.0) "+2.5 lbs" else "+5 lbs"
        }

        return when {
            avgReps >= maxTarget -> WorkoutSuggestionItem(
                exerciseName = exerciseName,
                actionBadge = bumpDisplay,
                detail = "Hit ${avgReps.roundToInt()} reps cleanly at ${formatWeight(displayWeight)} $unitLabel — bump weight and restart near $minTarget reps."
            )
            avgReps >= minTarget -> WorkoutSuggestionItem(
                exerciseName = exerciseName,
                actionBadge = "+1–2 reps",
                detail = "Keep ${formatWeight(displayWeight)} $unitLabel and aim for +1–2 more reps toward $maxTarget before increasing load."
            )
            else -> WorkoutSuggestionItem(
                exerciseName = exerciseName,
                actionBadge = "Hold ${formatWeight(displayWeight)} $unitLabel",
                detail = "Stay at current weight and tighten tempo + rest until all sets reach at least $minTarget clean reps."
            )
        }
    }

    private fun parseRepRange(raw: String): Pair<Int, Int> {
        val nums = Regex("\\d+").findAll(raw).mapNotNull { it.value.toIntOrNull() }.toList()
        return when {
            nums.size >= 2 -> nums[0] to nums[1].coerceAtLeast(nums[0])
            nums.size == 1 -> nums[0] to nums[0]
            else -> 8 to 12
        }
    }

    private fun formatWeight(w: Double): String {
        val rounded = (w * 10.0).roundToInt() / 10.0
        return if (rounded == rounded.roundToInt().toDouble()) {
            rounded.roundToInt().toString()
        } else {
            rounded.toString()
        }
    }

    private fun extractJsonObject(raw: String): String? {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return cleaned.substring(start, end + 1)
    }
}
