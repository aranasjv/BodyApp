package com.improvement.bodyapp.data.food

import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.MealType
import kotlin.math.abs
import kotlin.math.roundToInt

data class MealIngredient(
    val name: String,
    val amount: String,
    val category: String,
    val qty: Double = 0.0,
    val unit: String = "",
    val isPantryStaple: Boolean = false
)

data class DailyGroceryItem(
    val name: String,
    val requiredAmount: String,
    val category: String,
    val usedInMeals: List<String>,
    val isPantryStaple: Boolean
)

data class PlannedPhMeal(
    val id: String,
    val dayOfWeek: Int,
    val mealType: MealType,
    val suggestedTime: String,
    val title: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val ingredients: List<MealIngredient>,
    val quickPrep: String
)

data class PhDayMealPlan(
    val dayOfWeek: Int,
    val dayLabel: String,
    val shortLabel: String,
    val theme: String,
    val meals: List<PlannedPhMeal>
) {
    val totalCalories: Int get() = meals.sumOf { it.calories }
    val totalProteinG: Double get() = meals.sumOf { it.proteinG }
    val totalCarbsG: Double get() = meals.sumOf { it.carbsG }
    val totalFatG: Double get() = meals.sumOf { it.fatG }
}

object PhMealPlanCatalog {

    private const val CAT_PROTEIN = "Protein"
    private const val CAT_CARBS = "Carbs & Grains"
    private const val CAT_PRODUCE = "Vegetables & Fruits"
    private const val CAT_PANTRY = "Pantry & Condiments"

    private val CATEGORY_ORDER = listOf(CAT_PROTEIN, CAT_CARBS, CAT_PRODUCE, CAT_PANTRY)

    // Core fresh PH ingredients (12 repeating everyday staples across the entire week)
    private fun chicken(grams: Int) =
        MealIngredient("Chicken breast", "$grams g", CAT_PROTEIN, grams.toDouble(), "g", false)

    private fun eggs(pcs: Int) =
        MealIngredient("Whole eggs", "$pcs ${if (pcs == 1) "pc" else "pcs"}", CAT_PROTEIN, pcs.toDouble(), "pcs", false)

    private fun tuna(cans: Double) =
        MealIngredient(
            "Canned tuna in water",
            "${formatNumber(cans)} ${if (cans == 1.0) "can" else "cans"}",
            CAT_PROTEIN,
            cans,
            "cans",
            false
        )

    private fun leanPork(grams: Int) =
        MealIngredient("Lean pork (trimmed)", "$grams g", CAT_PROTEIN, grams.toDouble(), "g", false)

    private fun rice(cups: Double) =
        MealIngredient(
            "Cooked rice",
            "${formatNumber(cups)} ${if (cups == 1.0) "cup" else "cups"}",
            CAT_CARBS,
            cups,
            "cups",
            false
        )

    private fun oats(cups: Double) =
        MealIngredient(
            "Rolled oats",
            "${formatNumber(cups)} ${if (cups == 1.0) "cup" else "cups"}",
            CAT_CARBS,
            cups,
            "cups",
            false
        )

    private fun pandesal(pcs: Int) =
        MealIngredient("Wheat pandesal", "$pcs ${if (pcs == 1) "pc" else "pcs"}", CAT_CARBS, pcs.toDouble(), "pcs", false)

    private fun banana(pcs: Int) =
        MealIngredient("Banana (saba / lakatan)", "$pcs ${if (pcs == 1) "pc" else "pcs"}", CAT_CARBS, pcs.toDouble(), "pcs", false)

    private fun tomato(pcs: Int) =
        MealIngredient("Tomato (kamatis)", "$pcs ${if (pcs == 1) "pc" else "pcs"}", CAT_PRODUCE, pcs.toDouble(), "pcs", false)

    private fun kangkong(bunches: Double) =
        MealIngredient(
            "Kangkong",
            "${formatNumber(bunches)} ${if (bunches == 1.0) "bunch" else "bunches"}",
            CAT_PRODUCE,
            bunches,
            "bunch",
            false
        )

    private fun talong(pcs: Int) =
        MealIngredient("Eggplant (talong)", "$pcs ${if (pcs == 1) "pc" else "pcs"}", CAT_PRODUCE, pcs.toDouble(), "pcs", false)

    private fun cucumber(pcs: Double) =
        MealIngredient(
            "Cucumber",
            "${formatNumber(pcs)} ${if (pcs == 1.0) "pc" else "pcs"}",
            CAT_PRODUCE,
            pcs,
            "pcs",
            false
        )

    // Basic home pantry staples (already in most PH kitchens)
    private fun garlic(cloves: Int = 2) =
        MealIngredient("Garlic", "$cloves cloves", CAT_PANTRY, cloves.toDouble(), "cloves", true)

    private fun onion(pcs: Double = 0.5) =
        MealIngredient("Onion", "${formatNumber(pcs)} pc", CAT_PANTRY, pcs, "pcs", true)

    private fun soySauce(tbsp: Int = 1) =
        MealIngredient("Soy sauce", "$tbsp tbsp", CAT_PANTRY, tbsp.toDouble(), "tbsp", true)

    private fun vinegar(tbsp: Int = 1) =
        MealIngredient("Vinegar", "$tbsp tbsp", CAT_PANTRY, tbsp.toDouble(), "tbsp", true)

    private fun calamansi(pcs: Int = 2) =
        MealIngredient("Calamansi", "$pcs pcs", CAT_PANTRY, pcs.toDouble(), "pcs", true)

    private fun oil(tsp: Int = 1) =
        MealIngredient("Cooking oil", "$tsp tsp", CAT_PANTRY, tsp.toDouble(), "tsp", true)

    private val days: List<PhDayMealPlan> = listOf(
        // 1 = Monday
        PhDayMealPlan(
            dayOfWeek = 1,
            dayLabel = "Monday",
            shortLabel = "Mon",
            theme = "Silog, Inasal & Chicken Adobo",
            meals = listOf(
                PlannedPhMeal(
                    id = "mon_breakfast",
                    dayOfWeek = 1,
                    mealType = MealType.BREAKFAST,
                    suggestedTime = "7:30 AM",
                    title = "Itlog, Kamatis & Garlic Rice",
                    calories = 460,
                    proteinG = 24.0,
                    carbsG = 48.0,
                    fatG = 18.0,
                    ingredients = listOf(eggs(3), rice(1.0), tomato(1), garlic(2), oil(1)),
                    quickPrep = "Sauté garlic in 1 tsp oil, toss in day-old rice, and serve with 3 eggs and sliced kamatis."
                ),
                PlannedPhMeal(
                    id = "mon_lunch",
                    dayOfWeek = 1,
                    mealType = MealType.LUNCH,
                    suggestedTime = "12:30 PM",
                    title = "Chicken Inasal Breast & Grilled Talong",
                    calories = 600,
                    proteinG = 50.0,
                    carbsG = 72.0,
                    fatG = 11.0,
                    ingredients = listOf(chicken(180), rice(1.5), talong(1), calamansi(2), soySauce(1)),
                    quickPrep = "Marinate chicken breast in calamansi and soy sauce, pan-grill 5 min/side, and pair with grilled talong."
                ),
                PlannedPhMeal(
                    id = "mon_snack",
                    dayOfWeek = 1,
                    mealType = MealType.SNACK,
                    suggestedTime = "4:00 PM",
                    title = "Boiled Saging Saba & Hard-Boiled Eggs",
                    calories = 280,
                    proteinG = 15.0,
                    carbsG = 42.0,
                    fatG = 7.0,
                    ingredients = listOf(banana(2), eggs(2)),
                    quickPrep = "Boil 2 saging saba for 10 min and pair with 2 peeled hard-boiled eggs."
                ),
                PlannedPhMeal(
                    id = "mon_dinner",
                    dayOfWeek = 1,
                    mealType = MealType.DINNER,
                    suggestedTime = "7:30 PM",
                    title = "Low-Oil Chicken Adobo & Steamed Kangkong",
                    calories = 540,
                    proteinG = 46.0,
                    carbsG = 52.0,
                    fatG = 14.0,
                    ingredients = listOf(chicken(170), rice(1.0), kangkong(1.0), soySauce(2), vinegar(2)),
                    quickPrep = "Simmer cubed chicken breast in soy sauce, vinegar, and water for 12–15 min; steam kangkong alongside."
                )
            )
        ),

        // 2 = Tuesday
        PhDayMealPlan(
            dayOfWeek = 2,
            dayLabel = "Tuesday",
            shortLabel = "Tue",
            theme = "Chicken Tapa, Tuna Pandesal & Garlic Pork",
            meals = listOf(
                PlannedPhMeal(
                    id = "tue_breakfast",
                    dayOfWeek = 2,
                    mealType = MealType.BREAKFAST,
                    suggestedTime = "7:30 AM",
                    title = "Homemade Lean Chicken Tapa Silog",
                    calories = 490,
                    proteinG = 36.0,
                    carbsG = 50.0,
                    fatG = 14.0,
                    ingredients = listOf(chicken(120), eggs(1), rice(1.0), cucumber(0.5), soySauce(1)),
                    quickPrep = "Pan-sear sliced chicken breast marinated in soy sauce and garlic; serve with 1 egg, rice, and cucumber."
                ),
                PlannedPhMeal(
                    id = "tue_lunch",
                    dayOfWeek = 2,
                    mealType = MealType.LUNCH,
                    suggestedTime = "12:30 PM",
                    title = "Pan-Grilled Lean Pork & Ensaladang Kamatis",
                    calories = 590,
                    proteinG = 44.0,
                    carbsG = 70.0,
                    fatG = 14.0,
                    ingredients = listOf(leanPork(160), rice(1.5), tomato(1), onion(0.5), calamansi(2)),
                    quickPrep = "Grill seasoned lean pork and pair with diced kamatis, onion, and a squeeze of calamansi."
                ),
                PlannedPhMeal(
                    id = "tue_snack",
                    dayOfWeek = 2,
                    mealType = MealType.SNACK,
                    suggestedTime = "4:00 PM",
                    title = "Tuna Cucumber Wheat Pandesal",
                    calories = 280,
                    proteinG = 26.0,
                    carbsG = 34.0,
                    fatG = 4.0,
                    ingredients = listOf(tuna(1.0), pandesal(2), cucumber(0.5), calamansi(1)),
                    quickPrep = "Drain canned tuna, mix with calamansi and diced cucumber, and stuff into warm wheat pandesal."
                ),
                PlannedPhMeal(
                    id = "tue_dinner",
                    dayOfWeek = 2,
                    mealType = MealType.DINNER,
                    suggestedTime = "7:30 PM",
                    title = "Garlic Soy Chicken Breast & Kangkong",
                    calories = 530,
                    proteinG = 46.0,
                    carbsG = 52.0,
                    fatG = 13.0,
                    ingredients = listOf(chicken(170), rice(1.0), kangkong(1.0), garlic(3), soySauce(1)),
                    quickPrep = "Stir-fry chicken breast strips with minced garlic and soy sauce, then toss in kangkong until wilted."
                )
            )
        ),

        // 3 = Wednesday
        PhDayMealPlan(
            dayOfWeek = 3,
            dayLabel = "Wednesday",
            shortLabel = "Wed",
            theme = "Banana Oats, Pork Kangkong & Tuna Salad",
            meals = listOf(
                PlannedPhMeal(
                    id = "wed_breakfast",
                    dayOfWeek = 3,
                    mealType = MealType.BREAKFAST,
                    suggestedTime = "7:30 AM",
                    title = "Banana Oats & Boiled Eggs",
                    calories = 460,
                    proteinG = 22.0,
                    carbsG = 62.0,
                    fatG = 13.0,
                    ingredients = listOf(oats(0.5), banana(1), eggs(2)),
                    quickPrep = "Simmer rolled oats in water, top with sliced banana, and eat 2 boiled eggs on the side."
                ),
                PlannedPhMeal(
                    id = "wed_lunch",
                    dayOfWeek = 3,
                    mealType = MealType.LUNCH,
                    suggestedTime = "12:30 PM",
                    title = "Pork & Kangkong Calamansi Broth Bowl",
                    calories = 600,
                    proteinG = 42.0,
                    carbsG = 72.0,
                    fatG = 15.0,
                    ingredients = listOf(leanPork(160), rice(1.5), kangkong(1.0), tomato(2), onion(0.5)),
                    quickPrep = "Simmer lean pork with halved tomatoes and onion until tender; finish with kangkong and calamansi."
                ),
                PlannedPhMeal(
                    id = "wed_snack",
                    dayOfWeek = 3,
                    mealType = MealType.SNACK,
                    suggestedTime = "4:00 PM",
                    title = "Tuna & Cucumber Dip with Banana",
                    calories = 270,
                    proteinG = 25.0,
                    carbsG = 34.0,
                    fatG = 3.0,
                    ingredients = listOf(tuna(1.0), cucumber(0.5), banana(1), calamansi(1)),
                    quickPrep = "Toss drained tuna with crunchy cucumber and calamansi; enjoy with 1 banana for pre-workout fuel."
                ),
                PlannedPhMeal(
                    id = "wed_dinner",
                    dayOfWeek = 3,
                    mealType = MealType.DINNER,
                    suggestedTime = "7:30 PM",
                    title = "Pan-Seared Chicken Breast & Steamed Kangkong",
                    calories = 540,
                    proteinG = 46.0,
                    carbsG = 52.0,
                    fatG = 14.0,
                    ingredients = listOf(chicken(170), rice(1.0), kangkong(1.0), garlic(2), oil(1)),
                    quickPrep = "Sear seasoned chicken breast in 1 tsp oil with garlic; serve over steamed rice with blanched kangkong."
                )
            )
        ),

        // 4 = Thursday
        PhDayMealPlan(
            dayOfWeek = 4,
            dayLabel = "Thursday",
            shortLabel = "Thu",
            theme = "Tortang Talong, Chicken Bistek & Kangkong",
            meals = listOf(
                PlannedPhMeal(
                    id = "thu_breakfast",
                    dayOfWeek = 4,
                    mealType = MealType.BREAKFAST,
                    suggestedTime = "7:30 AM",
                    title = "3-Egg Tortang Talong & Steamed Rice",
                    calories = 470,
                    proteinG = 23.0,
                    carbsG = 48.0,
                    fatG = 20.0,
                    ingredients = listOf(eggs(3), talong(1), rice(1.0), oil(1)),
                    quickPrep = "Char and peel talong, flatten on a plate, dip in 3 beaten eggs, and pan-fry in 1 tsp oil."
                ),
                PlannedPhMeal(
                    id = "thu_lunch",
                    dayOfWeek = 4,
                    mealType = MealType.LUNCH,
                    suggestedTime = "12:30 PM",
                    title = "Chicken Breast Bistek Tagalog",
                    calories = 590,
                    proteinG = 48.0,
                    carbsG = 70.0,
                    fatG = 12.0,
                    ingredients = listOf(chicken(180), rice(1.5), onion(1.0), soySauce(2), calamansi(2)),
                    quickPrep = "Marinate chicken in soy sauce and calamansi, sear in a hot pan, and top with sweet onion rings."
                ),
                PlannedPhMeal(
                    id = "thu_snack",
                    dayOfWeek = 4,
                    mealType = MealType.SNACK,
                    suggestedTime = "4:00 PM",
                    title = "Egg & Tomato Wheat Pandesal Sandwich",
                    calories = 290,
                    proteinG = 17.0,
                    carbsG = 34.0,
                    fatG = 10.0,
                    ingredients = listOf(eggs(2), pandesal(2), tomato(1)),
                    quickPrep = "Slice 2 boiled or scrambled eggs with fresh kamatis and tuck inside 2 wheat pandesal."
                ),
                PlannedPhMeal(
                    id = "thu_dinner",
                    dayOfWeek = 4,
                    mealType = MealType.DINNER,
                    suggestedTime = "7:30 PM",
                    title = "Adobo-Style Lean Pork & Garlic Kangkong",
                    calories = 550,
                    proteinG = 42.0,
                    carbsG = 54.0,
                    fatG = 17.0,
                    ingredients = listOf(leanPork(160), rice(1.0), kangkong(1.0), soySauce(2), vinegar(2)),
                    quickPrep = "Braise lean pork cubes in soy sauce, vinegar, and garlic until tender; serve with sautéed kangkong."
                )
            )
        ),

        // 5 = Friday
        PhDayMealPlan(
            dayOfWeek = 5,
            dayLabel = "Friday",
            shortLabel = "Fri",
            theme = "Tuna Scramble, Chicken Paksiw & Cucumber",
            meals = listOf(
                PlannedPhMeal(
                    id = "fri_breakfast",
                    dayOfWeek = 5,
                    mealType = MealType.BREAKFAST,
                    suggestedTime = "7:30 AM",
                    title = "Tuna & Egg Scramble with Wheat Pandesal",
                    calories = 460,
                    proteinG = 36.0,
                    carbsG = 38.0,
                    fatG = 16.0,
                    ingredients = listOf(eggs(2), tuna(0.5), pandesal(2), tomato(1), onion(0.5)),
                    quickPrep = "Sauté tomato and onion, stir in drained tuna and 2 beaten eggs, scramble softly, and serve with pandesal."
                ),
                PlannedPhMeal(
                    id = "fri_lunch",
                    dayOfWeek = 5,
                    mealType = MealType.LUNCH,
                    suggestedTime = "12:30 PM",
                    title = "Garlic Chicken Breast & Cucumber Salad",
                    calories = 590,
                    proteinG = 48.0,
                    carbsG = 72.0,
                    fatG = 11.0,
                    ingredients = listOf(chicken(180), rice(1.5), cucumber(1.0), tomato(1), vinegar(1)),
                    quickPrep = "Pan-grill garlic chicken breast and serve with crunchy cucumber-tomato salad dressed in vinegar."
                ),
                PlannedPhMeal(
                    id = "fri_snack",
                    dayOfWeek = 5,
                    mealType = MealType.SNACK,
                    suggestedTime = "4:00 PM",
                    title = "Banana & Oat Energy Bowl",
                    calories = 260,
                    proteinG = 13.0,
                    carbsG = 44.0,
                    fatG = 5.0,
                    ingredients = listOf(oats(0.5), banana(1), eggs(1)),
                    quickPrep = "Cook oats with sliced banana and pair with 1 boiled egg for steady afternoon training fuel."
                ),
                PlannedPhMeal(
                    id = "fri_dinner",
                    dayOfWeek = 5,
                    mealType = MealType.DINNER,
                    suggestedTime = "7:30 PM",
                    title = "Grilled Lean Pork & Kamatis-Cucumber Salad",
                    calories = 550,
                    proteinG = 42.0,
                    carbsG = 54.0,
                    fatG = 17.0,
                    ingredients = listOf(leanPork(160), rice(1.0), cucumber(0.5), tomato(1), soySauce(1)),
                    quickPrep = "Grill lean pork with soy sauce and calamansi; toss diced kamatis and cucumber on the side."
                )
            )
        ),

        // 6 = Saturday
        PhDayMealPlan(
            dayOfWeek = 6,
            dayLabel = "Saturday",
            shortLabel = "Sat",
            theme = "Chicken Fried Rice, Vinegar Pork & Kangkong",
            meals = listOf(
                PlannedPhMeal(
                    id = "sat_breakfast",
                    dayOfWeek = 6,
                    mealType = MealType.BREAKFAST,
                    suggestedTime = "8:00 AM",
                    title = "Garlic Chicken & Egg Fried Rice",
                    calories = 500,
                    proteinG = 35.0,
                    carbsG = 50.0,
                    fatG = 16.0,
                    ingredients = listOf(chicken(110), eggs(2), rice(1.0), garlic(3), oil(1)),
                    quickPrep = "Sauté garlic in 1 tsp oil, stir-fry diced chicken breast and day-old rice, then fold in scrambled egg."
                ),
                PlannedPhMeal(
                    id = "sat_lunch",
                    dayOfWeek = 6,
                    mealType = MealType.LUNCH,
                    suggestedTime = "12:30 PM",
                    title = "Sweet-Tangy Soy Chicken & Steamed Kangkong",
                    calories = 600,
                    proteinG = 48.0,
                    carbsG = 72.0,
                    fatG = 12.0,
                    ingredients = listOf(chicken(180), rice(1.5), kangkong(1.0), soySauce(2), vinegar(1)),
                    quickPrep = "Simmer chicken breast in soy sauce, vinegar, and garlic until glazed; serve over rice with kangkong."
                ),
                PlannedPhMeal(
                    id = "sat_snack",
                    dayOfWeek = 6,
                    mealType = MealType.SNACK,
                    suggestedTime = "4:00 PM",
                    title = "Tuna & Kamatis Wheat Pandesal",
                    calories = 270,
                    proteinG = 25.0,
                    carbsG = 34.0,
                    fatG = 4.0,
                    ingredients = listOf(tuna(1.0), pandesal(2), tomato(1), calamansi(1)),
                    quickPrep = "Mix drained tuna with chopped kamatis and calamansi; serve inside 2 warm wheat pandesal."
                ),
                PlannedPhMeal(
                    id = "sat_dinner",
                    dayOfWeek = 6,
                    mealType = MealType.DINNER,
                    suggestedTime = "7:30 PM",
                    title = "Pan-Seared Lean Pork & Talong",
                    calories = 540,
                    proteinG = 40.0,
                    carbsG = 52.0,
                    fatG = 17.0,
                    ingredients = listOf(leanPork(150), rice(1.0), talong(1), garlic(2), vinegar(1)),
                    quickPrep = "Pan-sear sliced lean pork and talong with garlic; serve with a spiced vinegar dipping sauce."
                )
            )
        ),

        // 7 = Sunday
        PhDayMealPlan(
            dayOfWeek = 7,
            dayLabel = "Sunday",
            shortLabel = "Sun",
            theme = "Simple Sunday Meal-Prep Staples",
            meals = listOf(
                PlannedPhMeal(
                    id = "sun_breakfast",
                    dayOfWeek = 7,
                    mealType = MealType.BREAKFAST,
                    suggestedTime = "8:00 AM",
                    title = "Warm Banana Oats & Boiled Eggs",
                    calories = 460,
                    proteinG = 22.0,
                    carbsG = 62.0,
                    fatG = 13.0,
                    ingredients = listOf(oats(0.5), banana(1), eggs(2)),
                    quickPrep = "Cook rolled oats in water with sliced banana and eat 2 boiled eggs alongside."
                ),
                PlannedPhMeal(
                    id = "sun_lunch",
                    dayOfWeek = 7,
                    mealType = MealType.LUNCH,
                    suggestedTime = "12:30 PM",
                    title = "Soy-Calamansi Grilled Chicken & Kangkong",
                    calories = 600,
                    proteinG = 48.0,
                    carbsG = 72.0,
                    fatG = 12.0,
                    ingredients = listOf(chicken(180), rice(1.5), kangkong(1.0), calamansi(2), soySauce(1)),
                    quickPrep = "Grill chicken breast brushed with soy sauce and calamansi; pair with steamed kangkong and rice."
                ),
                PlannedPhMeal(
                    id = "sun_snack",
                    dayOfWeek = 7,
                    mealType = MealType.SNACK,
                    suggestedTime = "4:00 PM",
                    title = "Tuna Cucumber Bowl & Boiled Egg",
                    calories = 240,
                    proteinG = 30.0,
                    carbsG = 10.0,
                    fatG = 8.0,
                    ingredients = listOf(tuna(1.0), eggs(1), cucumber(1.0), calamansi(1)),
                    quickPrep = "Toss drained tuna with diced cucumber, calamansi, and a sliced hard-boiled egg."
                ),
                PlannedPhMeal(
                    id = "sun_dinner",
                    dayOfWeek = 7,
                    mealType = MealType.DINNER,
                    suggestedTime = "7:30 PM",
                    title = "Garlic Stir-Fried Chicken, Talong & Kamatis",
                    calories = 540,
                    proteinG = 46.0,
                    carbsG = 54.0,
                    fatG = 14.0,
                    ingredients = listOf(chicken(170), rice(1.0), talong(1), tomato(1), soySauce(1)),
                    quickPrep = "Sauté chicken breast strips with talong, kamatis, and soy sauce for a fast Sunday dinner."
                )
            )
        )
    )

    fun allDays(): List<PhDayMealPlan> = days

    fun planForDayOfWeek(dayOfWeek: Int): PhDayMealPlan {
        val safeDow = ((dayOfWeek - 1).mod(7)) + 1
        return days.first { it.dayOfWeek == safeDow }
    }

    fun planForEpochDay(epochDay: Long): PhDayMealPlan {
        val dow = CalendarUtils.dayOfWeekNumber(epochDay)
        return planForDayOfWeek(dow)
    }

    fun groceryForDay(dayOfWeek: Int): List<DailyGroceryItem> {
        return aggregateMeals(planForDayOfWeek(dayOfWeek).meals, convertKgOverThousand = false)
    }

    fun weeklyGroceryTotals(): List<DailyGroceryItem> {
        return aggregateMeals(days.flatMap { it.meals }, convertKgOverThousand = true)
    }

    fun weeklyGroceryList(): Map<String, List<String>> {
        val grouped = linkedMapOf(
            CAT_PROTEIN to linkedSetOf<String>(),
            CAT_CARBS to linkedSetOf<String>(),
            CAT_PRODUCE to linkedSetOf<String>(),
            CAT_PANTRY to linkedSetOf<String>()
        )
        for (day in days) {
            for (meal in day.meals) {
                for (ing in meal.ingredients) {
                    grouped.getOrPut(ing.category) { linkedSetOf() }.add(ing.name)
                }
            }
        }
        return grouped.mapValues { (_, items) -> items.sorted() }
    }

    private data class GroceryAccumulator(
        val name: String,
        val category: String,
        val isPantryStaple: Boolean,
        var totalQty: Double = 0.0,
        var unit: String = "",
        val usedInMeals: LinkedHashSet<String> = linkedSetOf(),
        val fallbackAmounts: LinkedHashSet<String> = linkedSetOf()
    )

    private fun aggregateMeals(
        meals: List<PlannedPhMeal>,
        convertKgOverThousand: Boolean
    ): List<DailyGroceryItem> {
        val map = linkedMapOf<String, GroceryAccumulator>()
        for (meal in meals) {
            for (ing in meal.ingredients) {
                val acc = map.getOrPut(ing.name) {
                    GroceryAccumulator(
                        name = ing.name,
                        category = ing.category,
                        isPantryStaple = ing.isPantryStaple,
                        unit = ing.unit
                    )
                }
                acc.usedInMeals.add(meal.mealType.label)
                acc.fallbackAmounts.add(ing.amount)
                if (ing.qty > 0.0 && (acc.unit.isEmpty() || acc.unit == ing.unit)) {
                    acc.unit = ing.unit
                    acc.totalQty += ing.qty
                }
            }
        }

        return map.values
            .map { acc ->
                val requiredAmount = if (acc.totalQty > 0.0 && acc.unit.isNotBlank()) {
                    formatCombinedAmount(acc.totalQty, acc.unit, convertKgOverThousand)
                } else {
                    acc.fallbackAmounts.joinToString(" + ").ifBlank { "as needed" }
                }
                DailyGroceryItem(
                    name = acc.name,
                    requiredAmount = requiredAmount,
                    category = acc.category,
                    usedInMeals = acc.usedInMeals.toList(),
                    isPantryStaple = acc.isPantryStaple
                )
            }
            .sortedWith(
                compareBy<DailyGroceryItem>(
                    { CATEGORY_ORDER.indexOf(it.category).let { idx -> if (idx < 0) 99 else idx } },
                    { it.name }
                )
            )
    }

    private fun formatCombinedAmount(
        qty: Double,
        unit: String,
        convertKgOverThousand: Boolean
    ): String {
        if (convertKgOverThousand && unit == "g" && qty >= 1000.0) {
            val kg = qty / 1000.0
            return "${formatNumber(kg)} kg"
        }
        val roundedNum = formatNumber(qty)
        val unitLabel = when (unit) {
            "pcs" -> if (abs(qty - 1.0) < 0.05) "pc" else "pcs"
            "cans" -> if (abs(qty - 1.0) < 0.05) "can" else "cans"
            "cups" -> if (abs(qty - 1.0) < 0.05) "cup" else "cups"
            "bunch" -> if (abs(qty - 1.0) < 0.05) "bunch" else "bunches"
            "cloves" -> if (abs(qty - 1.0) < 0.05) "clove" else "cloves"
            else -> unit
        }
        return "$roundedNum $unitLabel".trim()
    }

    private fun formatNumber(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (abs(rounded - rounded.roundToInt()) < 0.05) {
            rounded.roundToInt().toString()
        } else {
            rounded.toString()
        }
    }
}
