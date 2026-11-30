package com.improvement.bodyapp.domain

data class WorkoutSuggestionItem(
    val exerciseName: String,
    val actionBadge: String,
    val detail: String
)

data class WorkoutCoachInsight(
    val headline: String,
    val summary: String,
    val progressHighlights: List<String>,
    val suggestions: List<WorkoutSuggestionItem>,
    val source: AnalysisSource,
    val generatedAtMillis: Long = System.currentTimeMillis(),
    val errorNote: String? = null
)
