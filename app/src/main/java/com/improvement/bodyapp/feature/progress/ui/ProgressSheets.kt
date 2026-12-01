package com.improvement.bodyapp.feature.progress.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.core.designsystem.EmptyStatePanel
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.ui.components.BodyFilterPill
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.components.BodySegmentedControl
import com.improvement.bodyapp.ui.theme.BodyAppTheme
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
data class TapeMeasurementDraft(
    val waist: String = "",
    val chest: String = "",
    val arms: String = "",
    val thighs: String = "",
    val hips: String = "",
    val neck: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgressModalSheetHost(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        ProgressSheetScaffold(
            title = title,
            subtitle = subtitle,
            onDismiss = onDismiss,
            footer = footer,
            content = content
        )
    }
}

@Composable
private fun ProgressSheetScaffold(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            BodyHeaderIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close",
                onClick = onDismiss
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )

        if (footer != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                footer()
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * Keyboard-safe ModalBottomSheet for logging daily weight with quick increment pills and
 * inline validation.
 */
@Composable
fun LogWeightSheet(
    initialWeightText: String,
    unitLabel: String,
    onSave: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var weightText by remember(initialWeightText) { mutableStateOf(initialWeightText) }
    var showError by remember { mutableStateOf(false) }

    val parsed = weightText.trim().toDoubleOrNull()
    val isValid = parsed != null && parsed in 20.0..500.0

    ProgressModalSheetHost(
        title = "Log Today's Weight",
        subtitle = "Smooths daily fluctuations into your 7-day average",
        onDismiss = onDismiss,
        footer = {
            BodyPrimaryButton(
                onClick = {
                    if (isValid && parsed != null) {
                        onSave(parsed)
                    } else {
                        showError = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Save Weigh-In",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        LogWeightSheetBody(
            weightText = weightText,
            unitLabel = unitLabel,
            isError = showError && !isValid,
            onWeightChange = {
                weightText = it
                if (showError) showError = false
            },
            onDelta = { delta ->
                val base = weightText.trim().toDoubleOrNull() ?: 70.0
                val updated = (base + delta).coerceIn(20.0, 500.0)
                weightText = String.format(Locale.US, "%.1f", updated)
                showError = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogWeightSheetBody(
    weightText: String,
    unitLabel: String,
    isError: Boolean,
    onWeightChange: (String) -> Unit,
    onDelta: (Double) -> Unit
) {
    OutlinedTextField(
        value = weightText,
        onValueChange = onWeightChange,
        label = { Text("Weight ($unitLabel)") },
        singleLine = true,
        isError = isError,
        supportingText = if (isError) {
            { Text("Enter a valid weight between 20 and 500 $unitLabel") }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(-0.5, -0.1, 0.1, 0.5).forEach { delta ->
            val label = if (delta > 0) "+${delta}" else "$delta"
            BodyFilterPill(
                label = "$label $unitLabel",
                selected = false,
                onClick = { onDelta(delta) }
            )
        }
    }
}

/**
 * Keyboard-safe ModalBottomSheet for Morning Recovery Check-In with 36dp steppers and 32dp chips
 * wrapped in 48dp accessibility touch targets.
 */
@Composable
fun RecoveryCheckInSheet(
    initialSleepHours: Double,
    initialEnergy: Int,
    initialSoreness: Int,
    onSave: (sleepHours: Double, energy: Int, soreness: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var sleepHours by remember(initialSleepHours) {
        mutableDoubleStateOf(initialSleepHours.coerceIn(3.0, 12.0))
    }
    var energy by remember(initialEnergy) {
        mutableIntStateOf(initialEnergy.coerceIn(1, 5))
    }
    var soreness by remember(initialSoreness) {
        mutableIntStateOf(initialSoreness.coerceIn(1, 3))
    }

    ProgressModalSheetHost(
        title = "Morning Recovery Check-In",
        subtitle = "5-second readiness score for today's training",
        onDismiss = onDismiss,
        footer = {
            BodyPrimaryButton(
                onClick = { onSave(sleepHours, energy, soreness) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Save Readiness",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        RecoveryCheckInBody(
            sleepHours = sleepHours,
            energy = energy,
            soreness = soreness,
            onSleepChange = { sleepHours = it },
            onEnergyChange = { energy = it },
            onSorenessChange = { soreness = it }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecoveryCheckInBody(
    sleepHours: Double,
    energy: Int,
    soreness: Int,
    onSleepChange: (Double) -> Unit,
    onEnergyChange: (Int) -> Unit,
    onSorenessChange: (Int) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val sleepPoints = ((sleepHours / 8.0) * 45.0).coerceIn(10.0, 45.0)
    val energyPoints = (energy / 5.0) * 35.0
    val sorenessPoints = when (soreness) {
        1 -> 20.0
        2 -> 12.0
        else -> 4.0
    }
    val score = (sleepPoints + energyPoints + sorenessPoints).roundToInt().coerceIn(0, 100)
    val readinessLabel = when {
        score >= 75 -> "Ready to Push"
        score >= 50 -> "Steady Session"
        else -> "Prioritize Recovery"
    }
    val scoreColor = when {
        score >= 75 -> fitness.hitGreen
        score >= 50 -> fitness.workoutBlue
        else -> fitness.partialAmber
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BodyTokens.TonalCornerRadius))
            .background(scoreColor.copy(alpha = 0.14f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = scoreColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = readinessLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scoreColor
            )
        }
        Text(
            text = "$score / 100",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = scoreColor
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Sleep",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BodyHeaderIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Decrease sleep",
                onClick = { onSleepChange((sleepHours - 0.5).coerceAtLeast(3.0)) }
            )
            Text(
                text = "${String.format(Locale.US, "%.1f", sleepHours)} hrs",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            BodyHeaderIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Increase sleep",
                onClick = { onSleepChange((sleepHours + 0.5).coerceAtMost(12.0)) }
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Energy Level",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            (1..5).forEach { level ->
                BodyFilterPill(
                    label = "$level",
                    selected = energy == level,
                    onClick = { onEnergyChange(level) }
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Muscle Soreness",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(1 to "Low", 2 to "Medium", 3 to "High").forEach { (level, label) ->
                BodyFilterPill(
                    label = label,
                    selected = soreness == level,
                    onClick = { onSorenessChange(level) }
                )
            }
        }
    }
}

/**
 * Scrollable, keyboard-safe ModalBottomSheet for logging tape measurements (max 2-column form).
 */
@Composable
fun LogTapeMeasurementsSheet(
    initialValues: TapeMeasurementDraft,
    unitLabel: String,
    onSave: (TapeMeasurementDraft) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(initialValues) { mutableStateOf(initialValues) }
    var showEmptyError by remember { mutableStateOf(false) }

    fun isFieldInvalid(raw: String): Boolean {
        if (raw.isBlank()) return false
        val parsed = raw.trim().toDoubleOrNull() ?: return true
        return parsed <= 0.0 || parsed > 300.0
    }

    val waistInvalid = isFieldInvalid(draft.waist)
    val chestInvalid = isFieldInvalid(draft.chest)
    val armsInvalid = isFieldInvalid(draft.arms)
    val thighsInvalid = isFieldInvalid(draft.thighs)
    val hipsInvalid = isFieldInvalid(draft.hips)
    val neckInvalid = isFieldInvalid(draft.neck)

    val hasAnyValue = listOf(
        draft.waist,
        draft.chest,
        draft.arms,
        draft.thighs,
        draft.hips,
        draft.neck
    ).any { it.isNotBlank() }

    val hasAnyInvalid = waistInvalid || chestInvalid || armsInvalid ||
        thighsInvalid || hipsInvalid || neckInvalid

    ProgressModalSheetHost(
        title = "Tape Measurements ($unitLabel)",
        subtitle = "Fill any sites you measured today",
        onDismiss = onDismiss,
        footer = {
            BodyPrimaryButton(
                onClick = {
                    if (!hasAnyValue) {
                        showEmptyError = true
                    } else if (!hasAnyInvalid) {
                        onSave(draft)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Save Measurements",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        if (showEmptyError && !hasAnyValue) {
            Text(
                text = "Enter at least one body measurement to save.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TapeField(
                value = draft.waist,
                label = "Waist",
                isError = waistInvalid,
                onValueChange = {
                    draft = draft.copy(waist = it)
                    showEmptyError = false
                },
                modifier = Modifier.weight(1f)
            )
            TapeField(
                value = draft.chest,
                label = "Chest",
                isError = chestInvalid,
                onValueChange = {
                    draft = draft.copy(chest = it)
                    showEmptyError = false
                },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TapeField(
                value = draft.arms,
                label = "Arms",
                isError = armsInvalid,
                onValueChange = {
                    draft = draft.copy(arms = it)
                    showEmptyError = false
                },
                modifier = Modifier.weight(1f)
            )
            TapeField(
                value = draft.thighs,
                label = "Thighs",
                isError = thighsInvalid,
                onValueChange = {
                    draft = draft.copy(thighs = it)
                    showEmptyError = false
                },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TapeField(
                value = draft.hips,
                label = "Hips",
                isError = hipsInvalid,
                onValueChange = {
                    draft = draft.copy(hips = it)
                    showEmptyError = false
                },
                modifier = Modifier.weight(1f)
            )
            TapeField(
                value = draft.neck,
                label = "Neck (opt.)",
                isError = neckInvalid,
                onValueChange = {
                    draft = draft.copy(neck = it)
                    showEmptyError = false
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TapeField(
    value: String,
    label: String,
    isError: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        supportingText = if (isError) {
            { Text("Invalid value") }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

/**
 * Unified keyboard-safe ModalBottomSheet replacing both legacy EditStepsDialog and
 * EditStepsNumberDialog. Supports editing today's step count or daily step goal.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditStepsSheet(
    currentSteps: Int,
    currentGoal: Int,
    onSaveSteps: (Int) -> Unit,
    onSaveGoal: (Int) -> Unit,
    onDismiss: () -> Unit,
    initialTab: Int = 0
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var stepsInput by remember(currentSteps) { mutableStateOf(currentSteps.toString()) }
    var goalInput by remember(currentGoal) { mutableStateOf(currentGoal.toString()) }
    var showError by remember { mutableStateOf(false) }

    val parsedSteps = stepsInput.toIntOrNull()
    val parsedGoal = goalInput.toIntOrNull()
    val stepsValid = parsedSteps != null && parsedSteps in 0..200_000
    val goalValid = parsedGoal != null && parsedGoal in 1_000..100_000

    ProgressModalSheetHost(
        title = if (selectedTab == 0) "Update Today's Steps" else "Daily Step Goal",
        subtitle = "Walking calorie burn updates automatically from your profile",
        onDismiss = onDismiss,
        footer = {
            BodyPrimaryButton(
                onClick = {
                    if (selectedTab == 0) {
                        if (stepsValid && parsedSteps != null) {
                            onSaveSteps(parsedSteps)
                        } else {
                            showError = true
                        }
                    } else {
                        if (goalValid && parsedGoal != null) {
                            onSaveGoal(parsedGoal)
                        } else {
                            showError = true
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (selectedTab == 0) "Save Steps" else "Save Step Goal",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        BodySegmentedControl(
            options = listOf("Today's Steps", "Daily Goal"),
            selectedIndex = selectedTab,
            onSelect = {
                selectedTab = it
                showError = false
            }
        )

        if (selectedTab == 0) {
            OutlinedTextField(
                value = stepsInput,
                onValueChange = { raw ->
                    stepsInput = raw.filter { it.isDigit() }
                    showError = false
                },
                label = { Text("Today's steps") },
                singleLine = true,
                isError = showError && !stepsValid,
                supportingText = if (showError && !stepsValid) {
                    { Text("Enter a number between 0 and 200,000") }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(500, 1_000, 2_000).forEach { add ->
                    BodyFilterPill(
                        label = "+${String.format(Locale.getDefault(), "%,d", add)}",
                        selected = false,
                        onClick = {
                            val current = stepsInput.toIntOrNull() ?: 0
                            stepsInput = (current + add).coerceAtMost(200_000).toString()
                            showError = false
                        }
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = goalInput,
                onValueChange = { raw ->
                    goalInput = raw.filter { it.isDigit() }
                    showError = false
                },
                label = { Text("Daily step goal") },
                singleLine = true,
                isError = showError && !goalValid,
                supportingText = if (showError && !goalValid) {
                    { Text("Enter a goal between 1,000 and 100,000 steps") }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(6_000, 8_000, 10_000, 12_000).forEach { preset ->
                    BodyFilterPill(
                        label = String.format(Locale.getDefault(), "%,d", preset),
                        selected = parsedGoal == preset,
                        onClick = {
                            goalInput = preset.toString()
                            showError = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * ModalBottomSheet replacing CalendarMealEntryChoiceDialog for logging a meal on a chosen date.
 */
@Composable
fun MealEntryChoiceSheet(
    dateLabel: String,
    onScanPhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onManualEntry: () -> Unit,
    onDismiss: () -> Unit
) {
    ProgressModalSheetHost(
        title = "Log Meal",
        subtitle = "For $dateLabel — scan with AI or enter nutrition manually",
        onDismiss = onDismiss
    ) {
        BodyPrimaryButton(
            onClick = onScanPhoto,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(BodyTokens.ButtonIconSize)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Take Food Photo",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        BodySecondaryTonalButton(
            onClick = onPickGallery,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                modifier = Modifier.size(BodyTokens.ButtonIconSize)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Choose from Gallery",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        BodySecondaryTonalButton(
            onClick = onManualEntry,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.EditNote,
                contentDescription = null,
                modifier = Modifier.size(BodyTokens.ButtonIconSize)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Manual Entry",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * ModalBottomSheet letting users pick any routine day from their active split when logging a
 * workout on a historical calendar date (or start an open quick workout).
 */
@Composable
fun HistoricalWorkoutPickerSheet(
    dateLabel: String,
    days: List<Pair<Long, String>>,
    onPickDay: (Long) -> Unit,
    onQuickWorkout: () -> Unit,
    onDismiss: () -> Unit
) {
    ProgressModalSheetHost(
        title = "Log Workout",
        subtitle = "Choose a routine for $dateLabel",
        onDismiss = onDismiss,
        footer = {
            BodySecondaryTonalButton(
                onClick = onQuickWorkout,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Quick Empty Workout",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        if (days.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.FitnessCenter,
                title = "No workout days in active plan",
                subtitle = "Start a quick empty session and add exercises as you go.",
                actionLabel = "Start Quick Workout",
                onAction = onQuickWorkout
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                days.forEach { (dayId, dayTitle) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(BodyTokens.TonalCornerRadius))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable { onPickDay(dayId) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = dayTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Recovery Sheet Light", showBackground = true)
@Composable
private fun RecoveryCheckInPreviewLight() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ProgressSheetScaffold(
                title = "Morning Recovery Check-In",
                subtitle = "5-second readiness score for today's training",
                onDismiss = {},
                footer = {
                    BodyPrimaryButton(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                        Text("Save Readiness", fontWeight = FontWeight.Bold)
                    }
                }
            ) {
                RecoveryCheckInBody(
                    sleepHours = 7.5,
                    energy = 4,
                    soreness = 1,
                    onSleepChange = {},
                    onEnergyChange = {},
                    onSorenessChange = {}
                )
            }
        }
    }
}

@Preview(name = "Log Weight Sheet Dark", showBackground = true)
@Composable
private fun LogWeightPreviewDark() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ProgressSheetScaffold(
                title = "Log Today's Weight",
                subtitle = "Smooths daily fluctuations into your 7-day average",
                onDismiss = {},
                footer = {
                    BodyPrimaryButton(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                        Text("Save Weigh-In", fontWeight = FontWeight.Bold)
                    }
                }
            ) {
                LogWeightSheetBody(
                    weightText = "74.2",
                    unitLabel = "kg",
                    isError = false,
                    onWeightChange = {},
                    onDelta = {}
                )
            }
        }
    }
}
