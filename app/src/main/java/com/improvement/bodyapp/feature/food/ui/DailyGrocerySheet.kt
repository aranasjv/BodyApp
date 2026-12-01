package com.improvement.bodyapp.feature.food.ui

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.core.designsystem.EmptyStatePanel
import com.improvement.bodyapp.data.food.DailyGroceryItem
import com.improvement.bodyapp.data.food.MealIngredient
import com.improvement.bodyapp.data.food.PhMealPlanCatalog
import com.improvement.bodyapp.data.food.PlannedPhMeal
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.ui.components.BodyFilterPill
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.components.BodySegmentedControl
import com.improvement.bodyapp.ui.theme.BodyAppTheme
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors
import kotlin.math.roundToInt

/**
 * Deterministic persistence key for a grocery item in [DailyGrocerySheet].
 */
fun groceryItemKey(
    showFullWeek: Boolean,
    dayOfWeek: Int,
    itemName: String
): String {
    val prefix = if (showFullWeek) "week_" else "day_${dayOfWeek.coerceIn(1, 7)}_"
    return "$prefix$itemName"
}

/**
 * Stateless Material 3 bottom sheet for the PH Meal Plan Grocery List.
 * Checklist persistence is owned by the caller via [checkedKeys], [onToggleItem], and [onReset].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyGrocerySheet(
    initialDayOfWeek: Int,
    checkedKeys: Set<String>,
    onToggleItem: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier
    ) {
        DailyGrocerySheetContent(
            initialDayOfWeek = initialDayOfWeek,
            checkedKeys = checkedKeys,
            onToggleItem = onToggleItem,
            onReset = onReset,
            onDismiss = onDismiss
        )
    }
}

@VisibleForTesting
@Composable
fun DailyGrocerySheetContent(
    initialDayOfWeek: Int,
    checkedKeys: Set<String>,
    onToggleItem: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fitness = MaterialTheme.fitnessColors
    val allDays = remember { PhMealPlanCatalog.allDays() }
    var showFullWeek by remember { mutableStateOf(false) }
    var activeDow by remember(initialDayOfWeek) {
        mutableIntStateOf(initialDayOfWeek.coerceIn(1, 7))
    }

    val activeDayPlan = remember(activeDow) { PhMealPlanCatalog.planForDayOfWeek(activeDow) }
    val groceryItems = remember(showFullWeek, activeDow) {
        if (showFullWeek) {
            PhMealPlanCatalog.weeklyGroceryTotals()
        } else {
            PhMealPlanCatalog.groceryForDay(activeDow)
        }
    }
    val freshItems = remember(groceryItems) { groceryItems.filter { !it.isPantryStaple } }
    val pantryItems = remember(groceryItems) { groceryItems.filter { it.isPantryStaple } }
    val freshByCategory = remember(freshItems) { freshItems.groupBy { it.category } }

    val checkedCount = groceryItems.count { item ->
        groceryItemKey(showFullWeek, activeDow, item.name) in checkedKeys
    }
    val totalCount = groceryItems.size
    val progress = if (totalCount > 0) checkedCount.toFloat() / totalCount.toFloat() else 0f
    val allDone = totalCount > 0 && checkedCount == totalCount

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // Sticky header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Grocery List",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Simple PH staples • exact required amounts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (checkedCount > 0) {
                        BodySecondaryTonalButton(
                            onClick = onReset,
                            pillShape = true
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    BodyHeaderIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close grocery list",
                        onClick = onDismiss
                    )
                }
            }

            BodySegmentedControl(
                options = listOf("Per Day", "Week"),
                selectedIndex = if (showFullWeek) 1 else 0,
                onSelect = { showFullWeek = it == 1 }
            )

            if (!showFullWeek) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allDays, key = { it.dayOfWeek }) { day ->
                        BodyFilterPill(
                            label = day.shortLabel,
                            selected = day.dayOfWeek == activeDow,
                            onClick = { activeDow = day.dayOfWeek }
                        )
                    }
                }
            }

            // Progress summary strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showFullWeek) {
                                "Full Week • ${freshItems.size} core items"
                            } else {
                                "${activeDayPlan.dayLabel} • ${freshItems.size} items to buy"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$checkedCount / $totalCount items checked",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (allDone) fitness.hitGreen else MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = if (allDone) fitness.hitGreen else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Scrollable checklist body (flat tonal sections, no ElevatedCards)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (groceryItems.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.ShoppingCart,
                    title = "No grocery items",
                    subtitle = "Select a meal plan day to view required ingredients."
                )
            } else {
                freshByCategory.forEach { (category, items) ->
                    Text(
                        text = category,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                            items.forEachIndexed { idx, item ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    )
                                }
                                val itemKey = groceryItemKey(showFullWeek, activeDow, item.name)
                                GroceryChecklistRow(
                                    item = item,
                                    isChecked = itemKey in checkedKeys,
                                    showMealUsage = !showFullWeek,
                                    onToggle = { onToggleItem(itemKey) }
                                )
                            }
                        }
                    }
                }

                if (pantryItems.isNotEmpty()) {
                    Text(
                        text = "Basic Home Pantry (${pantryItems.size} staples)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                            pantryItems.forEachIndexed { idx, item ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                    )
                                }
                                val itemKey = groceryItemKey(showFullWeek, activeDow, item.name)
                                GroceryChecklistRow(
                                    item = item,
                                    isChecked = itemKey in checkedKeys,
                                    showMealUsage = !showFullWeek,
                                    onToggle = { onToggleItem(itemKey) }
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Sticky footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            BodyPrimaryButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GroceryChecklistRow(
    item: DailyGroceryItem,
    isChecked: Boolean,
    showMealUsage: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .toggleable(
                value = isChecked,
                role = Role.Checkbox,
                onValueChange = { onToggle() }
            )
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isChecked,
            onCheckedChange = null
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                textDecoration = if (isChecked) TextDecoration.LineThrough else null,
                color = if (isChecked) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            if (showMealUsage && item.usedInMeals.isNotEmpty()) {
                Text(
                    text = "For: ${item.usedInMeals.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = CircleShape,
            color = if (isChecked) {
                MaterialTheme.colorScheme.surfaceContainerHighest
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            }
        ) {
            Text(
                text = item.requiredAmount,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isChecked) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

// -----------------------------------------------------------------------------
// MealIngredientsSheet
// -----------------------------------------------------------------------------

/**
 * Stateless Material 3 bottom sheet showing a planned PH meal's macros, ingredient breakdown,
 * quick prep steps, and a sticky Close | + Log Meal footer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealIngredientsSheet(
    meal: PlannedPhMeal,
    isAlreadyLogged: Boolean = false,
    onDismiss: () -> Unit,
    onLogMeal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier
    ) {
        MealIngredientsSheetContent(
            meal = meal,
            isAlreadyLogged = isAlreadyLogged,
            onDismiss = onDismiss,
            onLogMeal = onLogMeal
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@VisibleForTesting
@Composable
fun MealIngredientsSheetContent(
    meal: PlannedPhMeal,
    isAlreadyLogged: Boolean = false,
    onDismiss: () -> Unit,
    onLogMeal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fitness = MaterialTheme.fitnessColors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // Sticky header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${meal.mealType.label} • ${meal.suggestedTime}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            BodyHeaderIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close meal ingredients",
                onClick = onDismiss
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Scrollable content (flat tonal blocks, no ElevatedCards)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IngredientMacroPill("${meal.calories} kcal", MaterialTheme.colorScheme.primary)
                IngredientMacroPill("Protein ${meal.proteinG.roundToInt()}g", fitness.proteinColor)
                IngredientMacroPill("Carbs ${meal.carbsG.roundToInt()}g", fitness.carbsColor)
                IngredientMacroPill("Fat ${meal.fatG.roundToInt()}g", fitness.fatColor)
            }

            Text(
                text = "Ingredients (${meal.ingredients.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    meal.ingredients.forEachIndexed { idx, ing ->
                        if (idx > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ing.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = ing.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = ing.amount,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Text(
                text = "Quick Prep",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = meal.quickPrep,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Sticky footer: Close | + Log Meal
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BodySecondaryTonalButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            ) {
                Text("Close", fontWeight = FontWeight.SemiBold)
            }
            BodyPrimaryButton(
                onClick = onLogMeal,
                modifier = Modifier.weight(1.4f)
            ) {
                Icon(
                    imageVector = if (isAlreadyLogged) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isAlreadyLogged) "Log Again" else "Log Meal",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun IngredientMacroPill(
    text: String,
    accent: Color
) {
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

// -----------------------------------------------------------------------------
// Previews
// -----------------------------------------------------------------------------

private val PREVIEW_MEAL = PlannedPhMeal(
    id = "preview_mon_breakfast",
    dayOfWeek = 1,
    mealType = MealType.BREAKFAST,
    suggestedTime = "7:30 AM",
    title = "Tuna Omelette + Garlic Rice",
    calories = 480,
    proteinG = 38.0,
    carbsG = 46.0,
    fatG = 14.0,
    ingredients = listOf(
        MealIngredient("Canned tuna in water", "1 can", "Protein", 1.0, "cans", false),
        MealIngredient("Whole eggs", "2 pcs", "Protein", 2.0, "pcs", false),
        MealIngredient("Cooked rice", "1 cup", "Carbs & Grains", 1.0, "cups", false)
    ),
    quickPrep = "Drain tuna, beat with 2 eggs and a pinch of salt, pan-sear for 3 minutes, and serve over warm garlic rice."
)

@Preview(name = "DailyGrocerySheet Light", showBackground = true)
@Composable
private fun DailyGrocerySheetLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            DailyGrocerySheetContent(
                initialDayOfWeek = 1,
                checkedKeys = setOf(groceryItemKey(false, 1, "Chicken breast")),
                onToggleItem = {},
                onReset = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "DailyGrocerySheet Dark", showBackground = true)
@Composable
private fun DailyGrocerySheetDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            DailyGrocerySheetContent(
                initialDayOfWeek = 1,
                checkedKeys = emptySet(),
                onToggleItem = {},
                onReset = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "MealIngredientsSheet Light", showBackground = true)
@Composable
private fun MealIngredientsSheetLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            MealIngredientsSheetContent(
                meal = PREVIEW_MEAL,
                isAlreadyLogged = false,
                onDismiss = {},
                onLogMeal = {}
            )
        }
    }
}

@Preview(name = "MealIngredientsSheet Dark", showBackground = true)
@Composable
private fun MealIngredientsSheetDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            MealIngredientsSheetContent(
                meal = PREVIEW_MEAL,
                isAlreadyLogged = true,
                onDismiss = {},
                onLogMeal = {}
            )
        }
    }
}
