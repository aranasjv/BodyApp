package com.improvement.bodyapp

import com.improvement.bodyapp.data.food.PhMealPlanCatalog
import com.improvement.bodyapp.domain.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhMealPlanCatalogTest {

    @Test
    fun allSevenDays_haveFourMealsAndCompleteIngredients() {
        val days = PhMealPlanCatalog.allDays()
        assertEquals(7, days.size)

        days.forEachIndexed { index, day ->
            assertEquals(index + 1, day.dayOfWeek)
            assertEquals(4, day.meals.size)
            assertEquals(
                setOf(MealType.BREAKFAST, MealType.LUNCH, MealType.SNACK, MealType.DINNER),
                day.meals.map { it.mealType }.toSet()
            )
            assertTrue("Expected balanced calories on ${day.dayLabel}", day.totalCalories in 1700..2300)
            assertTrue("Expected high protein on ${day.dayLabel}", day.totalProteinG >= 120.0)

            day.meals.forEach { meal ->
                assertTrue("Title blank on ${meal.id}", meal.title.isNotBlank())
                assertTrue("Prep blank on ${meal.id}", meal.quickPrep.isNotBlank())
                assertTrue("Calories <= 0 on ${meal.id}", meal.calories > 0)
                assertTrue("Protein <= 0 on ${meal.id}", meal.proteinG > 0.0)
                assertTrue("No ingredients on ${meal.id}", meal.ingredients.isNotEmpty())
                assertTrue("Too many ingredients on ${meal.id}", meal.ingredients.size <= 5)
                meal.ingredients.forEach { ing ->
                    assertTrue(ing.name.isNotBlank())
                    assertTrue(ing.amount.isNotBlank())
                    assertTrue(ing.category.isNotBlank())
                }
            }
        }
    }

    @Test
    fun perDayGroceryList_hasRequiredAmountsAndSimpleCoreIngredients() {
        for (dow in 1..7) {
            val dayItems = PhMealPlanCatalog.groceryForDay(dow)
            assertTrue("Expected non-empty grocery list for day $dow", dayItems.isNotEmpty())
            val freshItems = dayItems.filter { !it.isPantryStaple }
            assertTrue("Expected fresh items for day $dow", freshItems.isNotEmpty())
            assertTrue("Expected concise daily shopping list for day $dow", freshItems.size <= 10)
            dayItems.forEach { item ->
                assertTrue("Blank requiredAmount on ${item.name}", item.requiredAmount.isNotBlank())
                assertTrue("Expected meal usage on ${item.name}", item.usedInMeals.isNotEmpty())
            }
        }

        val weeklyFreshCount = PhMealPlanCatalog.weeklyGroceryTotals().count { !it.isPantryStaple }
        assertTrue("Expected <= 14 core non-pantry items across week, got $weeklyFreshCount", weeklyFreshCount <= 14)
    }

    @Test
    fun weeklyGroceryList_containsAllCategories() {
        val grocery = PhMealPlanCatalog.weeklyGroceryList()
        assertEquals(
            setOf("Protein", "Carbs & Grains", "Vegetables & Fruits", "Pantry & Condiments"),
            grocery.keys
        )
        grocery.values.forEach { items ->
            assertTrue(items.isNotEmpty())
        }
    }
}
