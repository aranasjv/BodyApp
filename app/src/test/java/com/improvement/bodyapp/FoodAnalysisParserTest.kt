package com.improvement.bodyapp

import com.improvement.bodyapp.data.ai.FoodAnalysisParser
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.FoodItemEstimate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodAnalysisParserTest {

    @Test
    fun parse_cleanJson_parsesAllFieldsAndItems() {
        val raw = """
            {
              "title": "Grilled Chicken Rice Bowl",
              "calories": 640,
              "protein_g": 48.5,
              "carbs_g": 65.2,
              "fat_g": 18.4,
              "confidence_note": "Clear portion sizes visible.",
              "items": [
                {
                  "name": "Grilled Chicken Breast",
                  "portion": "180 g",
                  "calories": 297,
                  "protein_g": 55.8,
                  "carbs_g": 0.0,
                  "fat_g": 6.5
                },
                {
                  "name": "Jasmine Rice",
                  "portion": "1 cup",
                  "calories": 205,
                  "protein_g": 4.3,
                  "carbs_g": 44.5,
                  "fat_g": 0.4
                }
              ]
            }
        """.trimIndent()

        val result = FoodAnalysisParser.parse(raw, AnalysisSource.GEMINI)
        assertNull(result.errorMessage)
        assertEquals(AnalysisSource.GEMINI, result.source)
        assertEquals("Grilled Chicken Rice Bowl", result.title)
        assertEquals(640, result.calories)
        assertEquals(48.5, result.proteinG, 0.01)
        assertEquals(65.2, result.carbsG, 0.01)
        assertEquals(18.4, result.fatG, 0.01)
        assertEquals("Clear portion sizes visible.", result.confidenceNote)
        assertEquals(2, result.items.size)
        assertEquals("Grilled Chicken Breast", result.items[0].name)
        assertEquals("180 g", result.items[0].portion)
    }

    @Test
    fun parse_markdownJsonFenceWithSurroundingProse_extractsValidJson() {
        val raw = """
            Sure! Here is the nutrition breakdown for your meal:
            ```json
            {
              "title": "Salmon Avocado Toast",
              "calories": 520,
              "protein_g": 28.0,
              "carbs_g": 34.0,
              "fat_g": 30.0,
              "items": [
                {
                  "name": "Smoked Salmon",
                  "portion": "100 g",
                  "calories": 180,
                  "protein_g": 22.0,
                  "carbs_g": 0.0,
                  "fat_g": 9.0
                }
              ],
              "confidence_note": "Estimated from single slice."
            }
            ```
            Hope that helps!
        """.trimIndent()

        val result = FoodAnalysisParser.parse(raw, AnalysisSource.GEMINI)
        assertNull(result.errorMessage)
        assertEquals("Salmon Avocado Toast", result.title)
        assertEquals(520, result.calories)
        assertEquals(28.0, result.proteinG, 0.01)
        assertEquals(34.0, result.carbsG, 0.01)
        assertEquals(30.0, result.fatG, 0.01)
        assertEquals(1, result.items.size)
    }

    @Test
    fun parse_missingOptionalFields_usesItemSumsAndSafeDefaults() {
        val raw = """
            {
              "items": [
                {
                  "name": "Greek Yogurt",
                  "calories": 150,
                  "proteinG": 15.0,
                  "carbsG": 8.0,
                  "fatG": 4.0
                },
                {
                  "name": "Blueberries",
                  "portion": "1/2 cup",
                  "kcal": 42,
                  "protein": 0.5,
                  "carbs": 10.5,
                  "fat": 0.2
                }
              ]
            }
        """.trimIndent()

        val result = FoodAnalysisParser.parse(raw, AnalysisSource.DEMO)
        assertNull(result.errorMessage)
        assertEquals(AnalysisSource.DEMO, result.source)
        assertEquals("Greek Yogurt, Blueberries", result.title)
        assertEquals(192, result.calories)
        assertEquals(15.5, result.proteinG, 0.01)
        assertEquals(18.5, result.carbsG, 0.01)
        assertEquals(4.2, result.fatG, 0.01)
        assertEquals("1 serving", result.items[0].portion)
        assertTrue(result.confidenceNote.isNotBlank())
    }

    @Test
    fun parse_malformedOrBlankInput_returnsFallbackWithErrorMessage() {
        val blank = FoodAnalysisParser.parse("   ", AnalysisSource.GEMINI)
        assertNotNull(blank.errorMessage)
        assertEquals("Scanned Meal", blank.title)
        assertEquals(0, blank.calories)
        assertTrue(blank.items.isEmpty())

        val broken = FoodAnalysisParser.parse("{title: unquoted broken json", AnalysisSource.GEMINI)
        assertNotNull(broken.errorMessage)
        assertEquals("Scanned Meal", broken.title)
        assertEquals(0, broken.calories)
        assertTrue(broken.items.isEmpty())
    }

    @Test
    fun encodeAndDecodeItemsJson_roundTripsSpecialCharacters() {
        val items = listOf(
            FoodItemEstimate("Steak \"Ribeye\"", "250 g\nmedium", 620, 52.3, 0.0, 44.1),
            FoodItemEstimate("Sweet Potato", "1 medium", 112, 2.1, 26.2, 0.1)
        )
        val json = FoodAnalysisParser.encodeItemsJson(items)
        val decoded = FoodAnalysisParser.decodeItemsJson(json)
        assertEquals(items, decoded)
        assertTrue(FoodAnalysisParser.decodeItemsJson("not json").isEmpty())
    }

    @Test
    fun extractFirstCandidateText_parsesGeminiResponseEnvelope() {
        val response = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "text": "{\"title\":\"Oatmeal\",\"calories\":300}" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val text = FoodAnalysisParser.extractFirstCandidateText(response)
        assertEquals("{\"title\":\"Oatmeal\",\"calories\":300}", text)
        assertNull(FoodAnalysisParser.extractFirstCandidateText("{}"))
    }

    @Test
    fun extractOpenAiChoiceContent_parsesDeepSeekStringAndArrayFormats() {
        val stringResponse = """
            {
              "choices": [
                {
                  "message": {
                    "role": "assistant",
                    "content": "{\"title\":\"Chicken Adobo & Rice\",\"calories\":610,\"protein_g\":44.0}"
                  }
                }
              ]
            }
        """.trimIndent()

        val extracted = FoodAnalysisParser.extractOpenAiChoiceContent(stringResponse)
        assertNotNull(extracted)
        val parsed = FoodAnalysisParser.parse(extracted!!, AnalysisSource.DEEPSEEK)
        assertEquals(AnalysisSource.DEEPSEEK, parsed.source)
        assertEquals("Chicken Adobo & Rice", parsed.title)
        assertEquals(610, parsed.calories)
        assertEquals(44.0, parsed.proteinG, 0.01)

        val arrayResponse = """
            {
              "choices": [
                {
                  "message": {
                    "content": [
                      { "type": "text", "text": "{\"title\":\"Bangus Silog\",\"calories\":540}" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val arrayText = FoodAnalysisParser.extractOpenAiChoiceContent(arrayResponse)
        assertEquals("{\"title\":\"Bangus Silog\",\"calories\":540}", arrayText)
        assertNull(FoodAnalysisParser.extractOpenAiChoiceContent("{}"))
    }
}
