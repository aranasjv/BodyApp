package com.improvement.bodyapp.feature.food.ui

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.core.designsystem.LocalSampledPhoto
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.FoodAnalysisResult
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.ui.components.BodyFilterPill
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors
import kotlin.math.roundToInt

private val PORTION_SCALES = listOf(0.5f to "0.5x", 1.0f to "1x", 1.5f to "1.5x", 2.0f to "2x")

/**
 * Stateless Material 3 bottom sheet for AI food photo review, manual meal entry, and meal editing.
 * Features sticky header/footer, keyboard-safe insets, checkable detected items, live portion
 * scaling (0.5x/1x/1.5x/2x), max 2-column macro rows, and draft-preserving Setup Key recovery.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodScanSheet(
    draft: FoodScanDraft,
    hasApiKey: Boolean,
    onEvent: (FoodUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!draft.isOpen) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { onEvent(FoodUiEvent.DismissScanSheet) },
        sheetState = sheetState,
        modifier = modifier
    ) {
        FoodScanSheetContent(
            draft = draft,
            hasApiKey = hasApiKey,
            onEvent = onEvent
        )
    }
}

@VisibleForTesting
@Composable
fun FoodScanSheetContent(
    draft: FoodScanDraft,
    hasApiKey: Boolean,
    onEvent: (FoodUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetTitle = when {
        draft.editingMealId != null -> "Edit Meal"
        draft.photoPath != null -> "Food Photo Analysis"
        else -> "Log Meal"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Sticky header: Title + Retry (when photo attached) + 36dp Close
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sheetTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (draft.photoPath != null) {
                    BodyFilterPill(
                        label = "Retry",
                        selected = false,
                        leadingIcon = Icons.Rounded.Refresh,
                        onClick = {
                            if (!draft.isAnalyzing) {
                                onEvent(FoodUiEvent.RetryPhotoAnalysis)
                            }
                        }
                    )
                }
                BodyHeaderIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close meal sheet",
                    onClick = { onEvent(FoodUiEvent.DismissScanSheet) }
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Scrollable form body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Photo preview + Retake / Add photo actions
            if (draft.photoPath != null) {
                LocalSampledPhoto(
                    photoPath = draft.photoPath,
                    contentDescription = draft.title.ifBlank { "Captured food photo" },
                    maxDimensionPx = 720,
                    placeholderIcon = Icons.Rounded.Restaurant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BodySecondaryTonalButton(
                    onClick = { onEvent(FoodUiEvent.RequestCameraCapture) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (draft.photoPath != null) "Retake Photo" else "Take Photo",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BodySecondaryTonalButton(
                    onClick = { onEvent(FoodUiEvent.RequestGalleryPick) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (draft.photoPath != null) "Change Photo" else "Pick Gallery",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Loading state
            if (draft.isAnalyzing) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "Analyzing food photo with AI...",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Analysis status banner with inline Retry & draft-preserving Setup Key
            val analysis = draft.analysis
            if (analysis != null && !draft.isAnalyzing) {
                ScanAnalysisStatusBanner(
                    analysis = analysis,
                    hasApiKey = hasApiKey,
                    onRetry = { onEvent(FoodUiEvent.RetryPhotoAnalysis) },
                    onSetupKey = { onEvent(FoodUiEvent.OpenSettingsPreservingDraft) }
                )
            }

            // Checkable detected items (flat tonal block, no ElevatedCard)
            if (draft.detectedItems.isNotEmpty() && !draft.isAnalyzing) {
                CheckableDetectedItemsSection(
                    items = draft.detectedItems,
                    portionScale = draft.portionScale,
                    onToggleItem = { idx -> onEvent(FoodUiEvent.ToggleDetectedItem(idx)) }
                )
            }

            // 32dp Portion Scaler (0.5x / 1x / 1.5x / 2x)
            if (!draft.isAnalyzing && (draft.detectedItems.isNotEmpty() || draft.baseCalories > 0)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Portion Scale",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PORTION_SCALES, key = { it.second }) { (scale, label) ->
                            BodyFilterPill(
                                label = label,
                                selected = kotlin.math.abs(draft.portionScale - scale) < 0.05f,
                                onClick = { onEvent(FoodUiEvent.SetPortionScale(scale)) }
                            )
                        }
                    }
                }
            }

            // Meal type pills
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Meal Type",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MealType.entries, key = { it.name }) { mealType ->
                        val selected = draft.mealType == mealType
                        BodyFilterPill(
                            label = mealType.label,
                            selected = selected,
                            leadingIcon = if (selected) Icons.Rounded.Check else null,
                            onClick = { onEvent(FoodUiEvent.UpdateScanFields(mealType = mealType)) }
                        )
                    }
                }
            }

            // Title with inline validation
            OutlinedTextField(
                value = draft.title,
                onValueChange = { onEvent(FoodUiEvent.UpdateScanFields(title = it)) },
                label = { Text("Meal Title") },
                placeholder = { Text("e.g. Grilled Chicken Rice Bowl") },
                singleLine = true,
                isError = draft.titleError != null,
                supportingText = draft.titleError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            // Calories with inline validation + macro recalc shortcut
            OutlinedTextField(
                value = draft.caloriesText,
                onValueChange = { onEvent(FoodUiEvent.UpdateScanFields(caloriesText = it)) },
                label = { Text("Calories (kcal)") },
                singleLine = true,
                isError = draft.caloriesError != null,
                supportingText = draft.caloriesError?.let { msg -> { Text(msg) } },
                trailingIcon = {
                    TextButton(
                        onClick = { onEvent(FoodUiEvent.RecalculateCaloriesFromMacros) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = "Calculate calories from macros",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Calc", style = MaterialTheme.typography.labelSmall)
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            // Max 2-column macro fields (no 3-column cramping!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draft.proteinText,
                    onValueChange = { onEvent(FoodUiEvent.UpdateScanFields(proteinText = it)) },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.carbsText,
                    onValueChange = { onEvent(FoodUiEvent.UpdateScanFields(carbsText = it)) },
                    label = { Text("Carbs (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draft.fatText,
                    onValueChange = { onEvent(FoodUiEvent.UpdateScanFields(fatText = it)) },
                    label = { Text("Fat (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.notes,
                    onValueChange = { onEvent(FoodUiEvent.UpdateScanFields(notes = it)) },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1.3f)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Sticky 44dp Cancel | Save Meal footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BodySecondaryTonalButton(
                onClick = { onEvent(FoodUiEvent.DismissScanSheet) },
                modifier = Modifier
                    .weight(1f)
                    .height(BodyTokens.PrimaryCtaHeight)
            ) {
                Text("Cancel", fontWeight = FontWeight.SemiBold)
            }
            BodyPrimaryButton(
                onClick = { onEvent(FoodUiEvent.SaveScanMeal) },
                enabled = !draft.isAnalyzing,
                modifier = Modifier.weight(1.4f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (draft.editingMealId != null) "Save Changes" else "Save Meal",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ScanAnalysisStatusBanner(
    analysis: FoodAnalysisResult,
    hasApiKey: Boolean,
    onRetry: () -> Unit,
    onSetupKey: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val errorMsg = analysis.errorMessage

    when {
        !errorMsg.isNullOrBlank() -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BodyFilterPill(
                            label = "Retry",
                            selected = true,
                            leadingIcon = Icons.Rounded.Refresh,
                            onClick = onRetry
                        )
                        BodyFilterPill(
                            label = "Setup Key",
                            selected = false,
                            leadingIcon = Icons.Rounded.Key,
                            onClick = onSetupKey
                        )
                    }
                }
            }
        }

        analysis.source == AnalysisSource.DEMO || !hasApiKey -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = fitness.partialAmber.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = fitness.partialAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = analysis.confidenceNote.ifBlank {
                            "Demo estimate — add a DeepSeek (deepseek-flash) or Gemini API key in Settings for real photo scans."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    BodyFilterPill(
                        label = "Setup Key",
                        selected = true,
                        onClick = onSetupKey
                    )
                }
            }
        }

        analysis.source == AnalysisSource.GEMINI || analysis.source == AnalysisSource.DEEPSEEK -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = fitness.hitGreen.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = fitness.hitGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = analysis.confidenceNote.ifBlank { "Analyzed with AI — uncheck any item to adjust." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckableDetectedItemsSection(
    items: List<DetectedFoodItemUi>,
    portionScale: Float,
    onToggleItem: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Detected Items",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${items.count { it.isIncluded }}/${items.size} included",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items.forEachIndexed { idx, item ->
                if (idx > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                }
                val scaledKcal = (item.estimate.calories * portionScale).roundToInt()
                val scaledP = (item.estimate.proteinG * portionScale).roundToInt()
                val scaledC = (item.estimate.carbsG * portionScale).roundToInt()
                val scaledF = (item.estimate.fatG * portionScale).roundToInt()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .toggleable(
                            value = item.isIncluded,
                            role = Role.Checkbox,
                            onValueChange = { onToggleItem(item.index) }
                        )
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.isIncluded,
                        onCheckedChange = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.estimate.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            textDecoration = if (!item.isIncluded) TextDecoration.LineThrough else null,
                            color = if (item.isIncluded) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = item.estimate.portion,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$scaledKcal kcal",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (item.isIncluded) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = "P ${scaledP}g • C ${scaledC}g • F ${scaledF}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
