package com.improvement.bodyapp.data.ai

import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.FoodAnalysisResult
import com.improvement.bodyapp.domain.FoodItemEstimate
import kotlin.math.roundToInt

object FoodAnalysisParser {

    fun parse(rawText: String, source: AnalysisSource = AnalysisSource.GEMINI): FoodAnalysisResult {
        val jsonSlice = extractJsonObject(rawText)
            ?: return fallbackResult(
                rawText = rawText,
                source = source,
                error = "Could not parse AI nutrition JSON. Please enter or adjust macros manually."
            )

        val root = runCatching { MiniJsonParser(jsonSlice).parseValue() as? Map<*, *> }.getOrNull()
            ?: return fallbackResult(
                rawText = rawText,
                source = source,
                error = "Invalid AI response format. Please review and edit nutrition values."
            )

        val itemsList = parseItems(root["items"])
        val rawTitle = root.stringValue("title", "meal_title", "name")?.trim().orEmpty()
        val title = when {
            rawTitle.isNotEmpty() -> rawTitle
            itemsList.isNotEmpty() -> itemsList.joinToString(", ") { it.name }.take(60)
            else -> "Scanned Meal"
        }

        val parsedCalories = root.doubleValue("calories", "kcal", "total_calories")?.roundToInt()
        val parsedProtein = root.doubleValue("protein_g", "proteinG", "protein")
        val parsedCarbs = root.doubleValue("carbs_g", "carbsG", "carbs", "carbohydrates_g")
        val parsedFat = root.doubleValue("fat_g", "fatG", "fat", "fats_g")

        val calories = (parsedCalories ?: itemsList.sumOf { it.calories }).coerceAtLeast(0)
        val proteinG = round1((parsedProtein ?: itemsList.sumOf { it.proteinG }).coerceAtLeast(0.0))
        val carbsG = round1((parsedCarbs ?: itemsList.sumOf { it.carbsG }).coerceAtLeast(0.0))
        val fatG = round1((parsedFat ?: itemsList.sumOf { it.fatG }).coerceAtLeast(0.0))

        val confidenceNote = root.stringValue("confidence_note", "confidenceNote", "note")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "AI estimate based on visible portions — adjust if needed."

        return FoodAnalysisResult(
            title = title,
            calories = calories,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            items = itemsList,
            confidenceNote = confidenceNote,
            source = source,
            errorMessage = null
        )
    }

    fun encodeItemsJson(items: List<FoodItemEstimate>): String {
        if (items.isEmpty()) return "[]"
        return items.joinToString(prefix = "[", postfix = "]", separator = ",") { item ->
            buildString {
                append("{")
                append("\"name\":").append(escapeJsonString(item.name)).append(",")
                append("\"portion\":").append(escapeJsonString(item.portion)).append(",")
                append("\"calories\":").append(item.calories).append(",")
                append("\"protein_g\":").append(round1(item.proteinG)).append(",")
                append("\"carbs_g\":").append(round1(item.carbsG)).append(",")
                append("\"fat_g\":").append(round1(item.fatG))
                append("}")
            }
        }
    }

    fun decodeItemsJson(json: String): List<FoodItemEstimate> {
        if (json.isBlank()) return emptyList()
        val parsed = runCatching { MiniJsonParser(json).parseValue() }.getOrNull()
        return parseItems(parsed)
    }

    fun extractFirstCandidateText(responseBody: String): String? {
        val root = runCatching { MiniJsonParser(responseBody).parseValue() as? Map<*, *> }.getOrNull()
            ?: return null
        val candidates = root["candidates"] as? List<*> ?: return null
        val first = candidates.firstOrNull() as? Map<*, *> ?: return null
        val content = first["content"] as? Map<*, *> ?: return null
        val parts = content["parts"] as? List<*> ?: return null
        for (part in parts) {
            val map = part as? Map<*, *> ?: continue
            val text = map["text"] as? String
            if (!text.isNullOrBlank()) return text
        }
        return null
    }

    fun extractOpenAiChoiceContent(responseBody: String): String? {
        val root = runCatching { MiniJsonParser(responseBody).parseValue() as? Map<*, *> }.getOrNull()
            ?: return null
        val choices = root["choices"] as? List<*> ?: return null
        val first = choices.firstOrNull() as? Map<*, *> ?: return null
        val message = first["message"] as? Map<*, *> ?: return null
        return when (val content = message["content"]) {
            is String -> content.takeIf { it.isNotBlank() }
            is List<*> -> {
                val joined = content.mapNotNull { part ->
                    val map = part as? Map<*, *> ?: return@mapNotNull null
                    (map["text"] as? String)?.takeIf { it.isNotBlank() }
                }.joinToString("\n")
                joined.takeIf { it.isNotBlank() }
            }
            else -> null
        }
    }

    private fun parseItems(rawItems: Any?): List<FoodItemEstimate> {
        val list = rawItems as? List<*> ?: return emptyList()
        return list.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val name = map.stringValue("name", "item", "food")?.trim().orEmpty()
            if (name.isEmpty()) return@mapNotNull null
            val portion = map.stringValue("portion", "serving", "amount")?.trim().orEmpty()
                .ifEmpty { "1 serving" }
            val calories = (map.doubleValue("calories", "kcal")?.roundToInt() ?: 0).coerceAtLeast(0)
            val protein = round1((map.doubleValue("protein_g", "proteinG", "protein") ?: 0.0).coerceAtLeast(0.0))
            val carbs = round1((map.doubleValue("carbs_g", "carbsG", "carbs") ?: 0.0).coerceAtLeast(0.0))
            val fat = round1((map.doubleValue("fat_g", "fatG", "fat") ?: 0.0).coerceAtLeast(0.0))
            FoodItemEstimate(
                name = name,
                portion = portion,
                calories = calories,
                proteinG = protein,
                carbsG = carbs,
                fatG = fat
            )
        }
    }

    private fun extractJsonObject(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val fenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        val unfenced = fenceRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim() ?: trimmed

        val start = unfenced.indexOf('{')
        val end = unfenced.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return unfenced.substring(start, end + 1)
    }

    private fun fallbackResult(
        rawText: String,
        source: AnalysisSource,
        error: String
    ): FoodAnalysisResult {
        return FoodAnalysisResult(
            title = "Scanned Meal",
            calories = 0,
            proteinG = 0.0,
            carbsG = 0.0,
            fatG = 0.0,
            items = emptyList(),
            confidenceNote = rawText.trim().take(120).ifEmpty { error },
            source = source,
            errorMessage = error
        )
    }

    private fun Map<*, *>.stringValue(vararg keys: String): String? {
        for (key in keys) {
            val value = this[key]
            if (value is String) return value
        }
        return null
    }

    private fun Map<*, *>.doubleValue(vararg keys: String): Double? {
        for (key in keys) {
            when (val value = this[key]) {
                is Number -> return value.toDouble()
                is String -> value.trim().toDoubleOrNull()?.let { return it }
            }
        }
        return null
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    private fun escapeJsonString(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch < ' ') {
                    sb.append(String.format("\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }
}

internal class MiniJsonParser(private val input: String) {
    private var pos = 0

    fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= input.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (val ch = input[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> parseLiteral("true", true)
            'f' -> parseLiteral("false", false)
            'n' -> parseLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected char '$ch' at $pos")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // '{'
        val map = LinkedHashMap<String, Any?>()
        skipWhitespace()
        if (pos < input.length && input[pos] == '}') {
            pos++
            return map
        }
        while (pos < input.length) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            expect(':')
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (pos < input.length && input[pos] == ',') {
                pos++
            } else {
                break
            }
        }
        skipWhitespace()
        expect('}')
        return map
    }

    private fun parseArray(): List<Any?> {
        pos++ // '['
        val list = ArrayList<Any?>()
        skipWhitespace()
        if (pos < input.length && input[pos] == ']') {
            pos++
            return list
        }
        while (pos < input.length) {
            list.add(parseValue())
            skipWhitespace()
            if (pos < input.length && input[pos] == ',') {
                pos++
            } else {
                break
            }
        }
        skipWhitespace()
        expect(']')
        return list
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (pos < input.length) {
            val ch = input[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = input[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > input.length) throw IllegalArgumentException("Bad unicode escape")
                            val hex = input.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated string")
    }

    private fun parseNumber(): Double {
        val start = pos
        if (input[pos] == '-') pos++
        while (pos < input.length && input[pos] in '0'..'9') pos++
        if (pos < input.length && input[pos] == '.') {
            pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
            pos++
            if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        return input.substring(start, pos).toDouble()
    }

    private fun parseLiteral(literal: String, value: Any?): Any? {
        if (!input.startsWith(literal, pos)) {
            throw IllegalArgumentException("Expected $literal at $pos")
        }
        pos += literal.length
        return value
    }

    private fun expect(expected: Char) {
        if (pos >= input.length || input[pos] != expected) {
            throw IllegalArgumentException("Expected '$expected' at $pos")
        }
        pos++
    }

    private fun skipWhitespace() {
        while (pos < input.length && input[pos].isWhitespace()) pos++
    }
}
