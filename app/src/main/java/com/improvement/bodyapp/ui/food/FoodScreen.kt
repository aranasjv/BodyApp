package com.improvement.bodyapp.ui.food

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.data.local.MealLogEntity
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.ui.BodyAppUiState
import com.improvement.bodyapp.ui.BodyAppViewModel
import com.improvement.bodyapp.ui.components.CalorieRingProgress
import com.improvement.bodyapp.ui.components.HitStatusBadge
import com.improvement.bodyapp.ui.components.LocalMealPhoto
import com.improvement.bodyapp.ui.components.MacroProgressBar
import com.improvement.bodyapp.ui.components.SectionHeader
import com.improvement.bodyapp.ui.theme.FitnessColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FoodScreen(
    uiState: BodyAppUiState,
    viewModel: BodyAppViewModel,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.onPhotoCaptured(uri, uiState.selectedFoodDateEpochDay)
        }
        pendingCameraUri = null
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onGalleryPhotoPicked(uri, uiState.selectedFoodDateEpochDay)
        }
    }

    fun launchCamera() {
        try {
            val uri = viewModel.createCameraCaptureUri()
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingCameraUri = null
            Toast.makeText(
                context,
                "No camera app available. Choose from Gallery or enter manually.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun launchGallery() {
        try {
            pickGalleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "No photo picker available on this device.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val sortedMeals = uiState.foodDateMeals.sortedBy { it.timestampMillis }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FoodDateSwitcher(
                selectedEpochDay = uiState.selectedFoodDateEpochDay,
                todayEpochDay = uiState.todayEpochDay,
                onSelectDate = viewModel::selectFoodDate
            )
        }

        if (!uiState.hasGeminiApiKey) {
            item {
                GeminiSetupBanner(onNavigateToSettings = onNavigateToSettings)
            }
        }

        item {
            FoodDailySummaryCard(uiState = uiState)
        }

        item {
            FoodActionBar(
                onTakePhoto = ::launchCamera,
                onPickGallery = ::launchGallery,
                onManualEntry = {
                    viewModel.openManualMealEntry(uiState.selectedFoodDateEpochDay)
                }
            )
        }

        if (uiState.favoriteMeals.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Favorites • Quick Re-log")
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.favoriteMeals, key = { "fav_${it.id}" }) { favMeal ->
                            FavoriteMealCard(
                                meal = favMeal,
                                onRelog = {
                                    viewModel.relogMeal(favMeal, uiState.selectedFoodDateEpochDay)
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Logged Meals (${sortedMeals.size})"
            )
        }

        if (sortedMeals.isEmpty()) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No meals logged for this day",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Use Take Food Photo, Gallery, or Manual to log your nutrition.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(sortedMeals, key = { it.id }) { meal ->
                MealLogCard(
                    meal = meal,
                    onToggleFavorite = { viewModel.toggleFavoriteMeal(meal) },
                    onEdit = { viewModel.openEditMeal(meal) },
                    onDelete = { viewModel.deleteMeal(meal.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun FoodDateSwitcher(
    selectedEpochDay: Long,
    todayEpochDay: Long,
    onSelectDate: (Long) -> Unit
) {
    val date = LocalDate.ofEpochDay(selectedEpochDay)
    val label = when (selectedEpochDay) {
        todayEpochDay -> "Today • ${date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))}"
        todayEpochDay - 1L -> "Yesterday • ${date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))}"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = { onSelectDate(selectedEpochDay - 1L) }) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (selectedEpochDay != todayEpochDay) {
                TextButton(
                    onClick = { onSelectDate(todayEpochDay) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Text("Jump to Today", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        IconButton(onClick = { onSelectDate(selectedEpochDay + 1L) }) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
        }
    }
}

@Composable
private fun GeminiSetupBanner(onNavigateToSettings: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI Food Photo Analysis (Demo Mode)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = "Add a free Gemini API key (no credit card needed at aistudio.google.com) for real food macro scans.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            TextButton(onClick = onNavigateToSettings) {
                Text("Setup")
            }
        }
    }
}

@Composable
private fun FoodDailySummaryCard(uiState: BodyAppUiState) {
    val status = uiState.foodDateStatus
    val totals = status.totals

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Day Summary",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                HitStatusBadge(state = status.state)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CalorieRingProgress(
                    consumed = totals.calories,
                    target = uiState.effectiveCalories,
                    modifier = Modifier.size(130.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MacroProgressBar(
                        label = "Protein",
                        current = totals.proteinG,
                        target = uiState.effectiveProteinG,
                        color = FitnessColors.ProteinColor
                    )
                    MacroProgressBar(
                        label = "Carbs",
                        current = totals.carbsG,
                        target = uiState.effectiveCarbsG,
                        color = FitnessColors.CarbsColor
                    )
                    MacroProgressBar(
                        label = "Fat",
                        current = totals.fatG,
                        target = uiState.effectiveFatG,
                        color = FitnessColors.FatColor
                    )
                }
            }
        }
    }
}

@Composable
private fun FoodActionBar(
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onManualEntry: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onTakePhoto,
            modifier = Modifier.weight(1.25f),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Take Food Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
            onClick = onPickGallery,
            modifier = Modifier.weight(0.95f),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Gallery", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onManualEntry,
            modifier = Modifier.weight(0.9f),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Manual", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun FavoriteMealCard(
    meal: MealLogEntity,
    onRelog: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.width(210.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LocalMealPhoto(
                    photoPath = meal.photoPath,
                    contentDescription = meal.title,
                    modifier = Modifier.size(44.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${meal.calories} kcal • ${meal.proteinG.roundToInt()}g P",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            FilledTonalButton(
                onClick = onRelog,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Log Again", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealLogCard(
    meal: MealLogEntity,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val mealTypeLabel = runCatching { MealType.valueOf(meal.mealType).label }.getOrDefault(meal.mealType)
    val source = runCatching { AnalysisSource.valueOf(meal.analysisSource) }.getOrDefault(AnalysisSource.MANUAL)
    val timeLabel = Instant.ofEpochMilli(meal.timestampMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))

    val (sourceLabel, sourceColor) = when (source) {
        AnalysisSource.GEMINI -> "Gemini AI" to MaterialTheme.colorScheme.primary
        AnalysisSource.DEMO -> "Demo" to FitnessColors.PartialAmber
        AnalysisSource.MANUAL -> "Manual" to MaterialTheme.colorScheme.secondary
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LocalMealPhoto(
                    photoPath = meal.photoPath,
                    contentDescription = meal.title,
                    modifier = Modifier.size(64.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmallPill(
                            text = mealTypeLabel,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        SmallPill(
                            text = sourceLabel,
                            containerColor = sourceColor.copy(alpha = 0.14f),
                            contentColor = sourceColor
                        )
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MacroChip(label = "${meal.calories} kcal", color = MaterialTheme.colorScheme.primary)
                MacroChip(label = "P ${meal.proteinG.roundToInt()}g", color = FitnessColors.ProteinColor)
                MacroChip(label = "C ${meal.carbsG.roundToInt()}g", color = FitnessColors.CarbsColor)
                MacroChip(label = "F ${meal.fatG.roundToInt()}g", color = FitnessColors.FatColor)
            }

            if (meal.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = meal.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (meal.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (meal.isFavorite) "Remove favorite" else "Favorite meal",
                        tint = if (meal.isFavorite) FitnessColors.PrGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit meal",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete meal",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallPill(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun MacroChip(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
