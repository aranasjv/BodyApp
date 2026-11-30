package com.improvement.bodyapp.data.ai

import com.improvement.bodyapp.data.local.UserProfileEntity
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

class WorkoutCoachAnalyzer {

    suspend fun generateInsight(
        apiKey: String,
        preferredModel: String,
        sessions: List<WorkoutSessionWithSets>,
        todaysScheduledDay: WorkoutDayWithExercises?,
        activePlan: WorkoutPlanWithDays?,
        profile: UserProfileEntity,
        todaySteps: Int,
        stepCalories: Int,
        unitSystem: UnitSystem
    ): WorkoutCoachInsight {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return WorkoutCoachParser.buildLocalCoachInsight(
                sessions = sessions,
                todaysScheduledDay = todaysScheduledDay,
                activePlan = activePlan,
                todaySteps = todaySteps,
                stepCalories = stepCalories,
                unitSystem = unitSystem,
                errorNote = "Smart Local Coach active — add a DeepSeek API key in Body → Settings for AI coaching."
            )
        }

        val prompt = buildCoachPrompt(
            sessions = sessions,
            todaysScheduledDay = todaysScheduledDay,
            activePlan = activePlan,
            profile = profile,
            todaySteps = todaySteps,
            stepCalories = stepCalories,
            unitSystem = unitSystem
        )

        val modelsToTry = (listOf("deepseek-chat", preferredModel.trim(), "deepseek-flash")
            .filter { it.isNotBlank() }
            .distinct())

        var lastHttpCode = 0
        for (model in modelsToTry) {
            val payload = buildChatJson(model, prompt)
            val response = executePost(trimmedKey, payload)
            when {
                response.isNetworkError -> {
                    return WorkoutCoachParser.buildLocalCoachInsight(
                        sessions = sessions,
                        todaysScheduledDay = todaysScheduledDay,
                        activePlan = activePlan,
                        todaySteps = todaySteps,
                        stepCalories = stepCalories,
                        unitSystem = unitSystem,
                        errorNote = "Offline mode — showing Smart Local Coach progression."
                    )
                }
                response.code in 200..299 -> {
                    val content = FoodAnalysisParser.extractOpenAiChoiceContent(response.body)
                    val parsed = content?.let { WorkoutCoachParser.parse(it, AnalysisSource.DEEPSEEK) }
                    if (parsed != null) {
                        return parsed
                    }
                    return WorkoutCoachParser.buildLocalCoachInsight(
                        sessions = sessions,
                        todaysScheduledDay = todaysScheduledDay,
                        activePlan = activePlan,
                        todaySteps = todaySteps,
                        stepCalories = stepCalories,
                        unitSystem = unitSystem,
                        errorNote = "AI response formatted unusually — using Smart Local Coach."
                    )
                }
                response.code == 404 -> {
                    lastHttpCode = 404
                    continue
                }
                else -> {
                    return WorkoutCoachParser.buildLocalCoachInsight(
                        sessions = sessions,
                        todaysScheduledDay = todaysScheduledDay,
                        activePlan = activePlan,
                        todaySteps = todaySteps,
                        stepCalories = stepCalories,
                        unitSystem = unitSystem,
                        errorNote = "DeepSeek returned HTTP ${response.code} — showing Smart Local Coach."
                    )
                }
            }
        }

        return WorkoutCoachParser.buildLocalCoachInsight(
            sessions = sessions,
            todaysScheduledDay = todaysScheduledDay,
            activePlan = activePlan,
            todaySteps = todaySteps,
            stepCalories = stepCalories,
            unitSystem = unitSystem,
            errorNote = "DeepSeek unavailable (HTTP $lastHttpCode) — showing Smart Local Coach."
        )
    }

    private fun buildCoachPrompt(
        sessions: List<WorkoutSessionWithSets>,
        todaysScheduledDay: WorkoutDayWithExercises?,
        activePlan: WorkoutPlanWithDays?,
        profile: UserProfileEntity,
        todaySteps: Int,
        stepCalories: Int,
        unitSystem: UnitSystem
    ): String {
        val unit = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
        val recentLines = sessions
            .sortedByDescending { it.session.completedAtMillis }
            .take(6)
            .joinToString("\n") { rel ->
                val exSummary = rel.sets
                    .filter { it.isCompleted }
                    .groupBy { it.exerciseName }
                    .entries
                    .joinToString("; ") { (name, sets) ->
                        val top = sets.maxByOrNull { it.weightKg * it.reps } ?: sets.first()
                        val w = if (unitSystem == UnitSystem.METRIC) top.weightKg else top.weightKg * 2.20462
                        "$name: ${sets.size} sets, top ${((w * 10.0).roundToInt() / 10.0)}$unit x ${top.reps}"
                    }
                val durationMin = ((rel.session.completedAtMillis - rel.session.startedAtMillis) / 60_000L).coerceAtLeast(1L)
                "- ${rel.session.title} (${durationMin}m, ${rel.session.totalVolumeKg.roundToInt()}kg vol): ${exSummary.ifBlank { "no sets" }}"
            }.ifBlank { "None logged yet." }

        val todayPlanLines = todaysScheduledDay?.exercises?.joinToString("\n") { ex ->
            "- ${ex.name} (${ex.targetSets}x${ex.targetReps}, rest ${ex.restSeconds}s)"
        }.orEmpty().ifBlank { "No scheduled workout today." }

        return """
            You are a concise, encouraging strength and fitness coach inside an Android workout app.
            Analyze the athlete's recent workout history and today's plan, then give progressive-overload recommendations (e.g., add weight like "+2.5 kg", add reps like "+1-2 reps", or hold weight / improve tempo).

            ATHLETE CONTEXT:
            - Goal: ${profile.fitnessGoal}, Sex: ${profile.sex}, Unit: $unit
            - Active Split: ${activePlan?.plan?.name ?: "None"}
            - Today's Steps: $todaySteps (~$stepCalories kcal walking burn)

            RECENT WORKOUTS:
            $recentLines

            TODAY'S SCHEDULED ROUTINE (${todaysScheduledDay?.day?.title ?: "Rest / Open"}):
            $todayPlanLines

            Return ONLY valid JSON with this exact shape:
            {
              "headline": "short 5-8 word punchy progress headline",
              "summary": "2 concise sentences summarizing workout progress and walking activity",
              "progress_highlights": ["short pill 1", "short pill 2"],
              "suggestions": [
                {
                  "exercise_name": "exact exercise name",
                  "action_badge": "+2.5 kg",
                  "detail": "1 short actionable sentence explaining rep/weight adjustment"
                }
              ]
            }
        """.trimIndent()
    }

    private fun buildChatJson(model: String, prompt: String): String {
        val msg = JSONObject()
            .put("role", "user")
            .put("content", prompt)
        val messages = org.json.JSONArray().put(msg)
        return JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("temperature", 0.3)
            .put("max_tokens", 500)
            .toString()
    }

    private suspend fun executePost(apiKey: String, body: String): HttpResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(DEEPSEEK_ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 25_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            connection.outputStream.use { os ->
                os.write(body.toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResult(code = code, body = text)
        } catch (e: IOException) {
            HttpResult(code = 0, body = "", isNetworkError = true, networkMessage = e.message)
        } finally {
            connection?.disconnect()
        }
    }

    private data class HttpResult(
        val code: Int,
        val body: String,
        val isNetworkError: Boolean = false,
        val networkMessage: String? = null
    )

    companion object {
        private const val DEEPSEEK_ENDPOINT = "https://api.deepseek.com/chat/completions"
    }
}
