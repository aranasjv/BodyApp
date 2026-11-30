package com.improvement.bodyapp.ui.body

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.data.ai.FoodPhotoAnalyzer
import com.improvement.bodyapp.data.local.WeightLogEntity
import com.improvement.bodyapp.domain.ActivityLevel
import com.improvement.bodyapp.domain.FitnessGoal
import com.improvement.bodyapp.domain.Sex
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.ui.BodyAppUiState
import com.improvement.bodyapp.ui.BodyAppViewModel
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.theme.EmeraldPrimaryLight
import com.improvement.bodyapp.ui.theme.FitnessColors
import com.improvement.bodyapp.ui.theme.RosePinkPrimary
import com.improvement.bodyapp.ui.theme.SurfaceContainerLowDark
import com.improvement.bodyapp.ui.theme.fitnessColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun BodyScreen(
    uiState: BodyAppUiState,
    viewModel: BodyAppViewModel,
    modifier: Modifier = Modifier
) {
    var selectedSection by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = "Body & Physique",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Recovery, measurements, private photos, targets, and settings",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                BodySectionSwitcher(
                    selectedIndex = selectedSection,
                    onSelect = { selectedSection = it }
                )
            }
        }

        when (selectedSection) {
            0 -> {
                item {
                    MorningRecoveryCard(
                        todayRecovery = uiState.todayRecovery,
                        onSaveRecovery = viewModel::saveTodayRecovery
                    )
                }
                item {
                    BodyStatsFormCard(
                        uiState = uiState,
                        onSaveProfile = viewModel::updateProfile
                    )
                }
                item {
                    AutoTargetsCard(
                        uiState = uiState,
                        onUpdateProfile = viewModel::updateProfile
                    )
                }
            }

            1 -> {
                item {
                    PhysiqueHubContent(
                        uiState = uiState,
                        onLogWeight = { kg -> viewModel.logBodyWeight(kg) },
                        onLogMeasurement = viewModel::logBodyMeasurement,
                        onDeleteMeasurement = viewModel::deleteBodyMeasurement,
                        onCreateCaptureUri = viewModel::createCameraCaptureUri,
                        onAddProgressPhoto = viewModel::addProgressPhoto,
                        onDeleteProgressPhoto = viewModel::deleteProgressPhoto
                    )
                }
                item {
                    WeightCheckInAndChartCard(
                        uiState = uiState,
                        onLogWeight = { kg -> viewModel.logBodyWeight(kg) },
                        onDeleteWeight = viewModel::deleteWeightLog
                    )
                }
            }

            else -> {
                item {
                    ProfileSwitcherAndBackupCard(
                        uiState = uiState,
                        onSwitchProfile = viewModel::switchProfileSlot,
                        onExportBackup = viewModel::exportBackupToUri,
                        onRestoreBackup = viewModel::restoreBackupFromUri
                    )
                }
                item {
                    SmartNudgesCard(
                        settings = uiState.nudgeSettings,
                        onUpdate = viewModel::updateNudgeSettings
                    )
                }
                item {
                    AppSettingsCard(
                        uiState = uiState,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetUnitSystem = viewModel::setUnitSystem,
                        onSaveDeepseekSettings = viewModel::saveDeepseekSettings,
                        onTestDeepseekApiKey = viewModel::testDeepseekApiKey
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun BodySectionSwitcher(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val titles = listOf("Overview", "Physique", "Settings")
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            titles.forEachIndexed { idx, label ->
                val selected = selectedIndex == idx
                Surface(
                    onClick = { onSelect(idx) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun BodyStatsFormCard(
    uiState: BodyAppUiState,
    onSaveProfile: (com.improvement.bodyapp.data.local.UserProfileEntity) -> Unit
) {
    val profile = uiState.profile
    val unitSystem = uiState.unitSystem

    var selectedSex by remember { mutableStateOf(Sex.MALE) }
    var ageText by remember { mutableStateOf("26") }
    var heightCmText by remember { mutableStateOf("175") }
    var heightFtText by remember { mutableStateOf("5") }
    var heightInText by remember { mutableStateOf("9") }
    var currentWeightText by remember { mutableStateOf("75.0") }
    var goalWeightText by remember { mutableStateOf("72.0") }
    var selectedActivity by remember { mutableStateOf(ActivityLevel.MODERATE) }
    var selectedGoal by remember { mutableStateOf(FitnessGoal.LOSE_FAT) }
    var weeklyWorkoutTarget by remember { mutableIntStateOf(4) }
    var activityMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(profile, unitSystem) {
        selectedSex = runCatching { Sex.valueOf(profile.sex) }.getOrDefault(Sex.MALE)
        ageText = profile.age.toString()
        heightCmText = profile.heightCm.roundToInt().toString()
        val (ft, inches) = UnitConverter.cmToFeetInches(profile.heightCm)
        heightFtText = ft.toString()
        heightInText = inches.toString()
        currentWeightText = formatOneDecimal(UnitConverter.kgToDisplay(profile.currentWeightKg, unitSystem))
        goalWeightText = formatOneDecimal(UnitConverter.kgToDisplay(profile.goalWeightKg, unitSystem))
        selectedActivity = runCatching { ActivityLevel.valueOf(profile.activityLevel) }
            .getOrDefault(ActivityLevel.MODERATE)
        selectedGoal = runCatching { FitnessGoal.valueOf(profile.fitnessGoal) }
            .getOrDefault(FitnessGoal.LOSE_FAT)
        weeklyWorkoutTarget = profile.weeklyWorkoutTarget.coerceIn(1, 7)
    }

    val weightUnit = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"

    BodyCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Body Stats",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Sex",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Sex.entries.forEach { sex ->
                    FilterChip(
                        selected = selectedSex == sex,
                        onClick = { selectedSex = sex },
                        label = { Text(sex.label) },
                        leadingIcon = if (selectedSex == sex) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it },
                    label = { Text("Age") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )

                if (unitSystem == UnitSystem.METRIC) {
                    OutlinedTextField(
                        value = heightCmText,
                        onValueChange = { heightCmText = it },
                        label = { Text("Height (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                } else {
                    OutlinedTextField(
                        value = heightFtText,
                        onValueChange = { heightFtText = it },
                        label = { Text("Height (ft)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                    OutlinedTextField(
                        value = heightInText,
                        onValueChange = { heightInText = it },
                        label = { Text("in") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = currentWeightText,
                    onValueChange = { currentWeightText = it },
                    label = { Text("Current ($weightUnit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = goalWeightText,
                    onValueChange = { goalWeightText = it },
                    label = { Text("Goal ($weightUnit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            ExposedDropdownMenuBox(
                expanded = activityMenuExpanded,
                onExpandedChange = { activityMenuExpanded = !activityMenuExpanded }
            ) {
                OutlinedTextField(
                    value = selectedActivity.label,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Activity Level") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityMenuExpanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = activityMenuExpanded,
                    onDismissRequest = { activityMenuExpanded = false }
                ) {
                    ActivityLevel.entries.forEach { level ->
                        DropdownMenuItem(
                            text = { Text(level.label) },
                            onClick = {
                                selectedActivity = level
                                activityMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Text(
                text = "Fitness Goal",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FitnessGoal.entries.forEach { goal ->
                    FilterChip(
                        selected = selectedGoal == goal,
                        onClick = { selectedGoal = goal },
                        label = { Text(goal.label) },
                        leadingIcon = if (selectedGoal == goal) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Weekly Workout Target",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (weeklyWorkoutTarget > 1) weeklyWorkoutTarget-- },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "$weeklyWorkoutTarget d/wk",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { if (weeklyWorkoutTarget < 7) weeklyWorkoutTarget++ },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                    }
                }
            }

            Button(
                onClick = {
                    val age = ageText.trim().toIntOrNull()?.coerceIn(13, 100) ?: profile.age
                    val heightCm = if (unitSystem == UnitSystem.METRIC) {
                        heightCmText.trim().toDoubleOrNull()?.coerceIn(100.0, 250.0) ?: profile.heightCm
                    } else {
                        val ft = heightFtText.trim().toIntOrNull() ?: 5
                        val inches = heightInText.trim().toIntOrNull() ?: 9
                        UnitConverter.feetInchesToCm(ft, inches).coerceIn(100.0, 250.0)
                    }
                    val currentKg = currentWeightText.trim().toDoubleOrNull()?.let {
                        UnitConverter.displayToKg(it, unitSystem)
                    }?.coerceIn(30.0, 300.0) ?: profile.currentWeightKg
                    val goalKg = goalWeightText.trim().toDoubleOrNull()?.let {
                        UnitConverter.displayToKg(it, unitSystem)
                    }?.coerceIn(30.0, 300.0) ?: profile.goalWeightKg

                    onSaveProfile(
                        profile.copy(
                            sex = selectedSex.name,
                            age = age,
                            heightCm = heightCm,
                            currentWeightKg = currentKg,
                            goalWeightKg = goalKg,
                            activityLevel = selectedActivity.name,
                            fitnessGoal = selectedGoal.name,
                            weeklyWorkoutTarget = weeklyWorkoutTarget
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Stats")
            }
        }
    }
}

@Composable
private fun AutoTargetsCard(
    uiState: BodyAppUiState,
    onUpdateProfile: (com.improvement.bodyapp.data.local.UserProfileEntity) -> Unit
) {
    val profile = uiState.profile
    val rec = uiState.recommendedTargets
    val unitSystem = uiState.unitSystem

    var manualCalText by remember { mutableStateOf(profile.manualCalories.toString()) }
    var manualProteinText by remember { mutableStateOf(profile.manualProteinG.toString()) }
    var manualCarbsText by remember { mutableStateOf(profile.manualCarbsG.toString()) }
    var manualFatText by remember { mutableStateOf(profile.manualFatG.toString()) }
    var manualWaterText by remember { mutableStateOf(profile.manualWaterMl.toString()) }

    LaunchedEffect(profile, unitSystem) {
        manualCalText = profile.manualCalories.toString()
        manualProteinText = profile.manualProteinG.toString()
        manualCarbsText = profile.manualCarbsG.toString()
        manualFatText = profile.manualFatG.toString()
        manualWaterText = if (unitSystem == UnitSystem.METRIC) {
            profile.manualWaterMl.toString()
        } else {
            UnitConverter.mlToOz(profile.manualWaterMl).roundToInt().toString()
        }
    }

    val bmiColor = when (rec.bmiCategory) {
        "Normal" -> FitnessColors.HitGreen
        "Underweight", "Overweight" -> FitnessColors.PartialAmber
        else -> FitnessColors.OverRed
    }

    BodyCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Targets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = bmiColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "BMI ${rec.bmi} • ${rec.bmiCategory}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = bmiColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "BMR",
                    value = "${rec.bmr} kcal",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "TDEE",
                    value = "${rec.tdee} kcal",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Water",
                    value = UnitConverter.formatWater(uiState.effectiveWaterMl, unitSystem),
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = if (profile.useAutoTargets) {
                            "Recommended Active Targets"
                        } else {
                            "Active Targets (Manual Override)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${uiState.effectiveCalories} kcal  •  P ${uiState.effectiveProteinG}g  •  C ${uiState.effectiveCarbsG}g  •  F ${uiState.effectiveFatG}g",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (profile.useAutoTargets) {
                            "Auto-Calculate from Body Stats"
                        } else {
                            "Manual Override"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Turn off to customize daily calorie and macro goals",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = profile.useAutoTargets,
                    onCheckedChange = { useAuto ->
                        onUpdateProfile(profile.copy(useAutoTargets = useAuto))
                    }
                )
            }

            if (!profile.useAutoTargets) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualCalText,
                        onValueChange = { manualCalText = it },
                        label = { Text("Calories") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = manualWaterText,
                        onValueChange = { manualWaterText = it },
                        label = {
                            Text(if (unitSystem == UnitSystem.METRIC) "Water (ml)" else "Water (oz)")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualProteinText,
                        onValueChange = { manualProteinText = it },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = manualCarbsText,
                        onValueChange = { manualCarbsText = it },
                        label = { Text("Carbs (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = manualFatText,
                        onValueChange = { manualFatText = it },
                        label = { Text("Fat (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                FilledTonalButton(
                    onClick = {
                        val cals = manualCalText.trim().toIntOrNull()?.coerceAtLeast(800) ?: profile.manualCalories
                        val prot = manualProteinText.trim().toIntOrNull()?.coerceAtLeast(20) ?: profile.manualProteinG
                        val carbs = manualCarbsText.trim().toIntOrNull()?.coerceAtLeast(20) ?: profile.manualCarbsG
                        val fat = manualFatText.trim().toIntOrNull()?.coerceAtLeast(15) ?: profile.manualFatG
                        val waterMl = manualWaterText.trim().toDoubleOrNull()?.let { raw ->
                            if (unitSystem == UnitSystem.METRIC) raw.roundToInt() else UnitConverter.ozToMl(raw)
                        }?.coerceAtLeast(500) ?: profile.manualWaterMl

                        onUpdateProfile(
                            profile.copy(
                                useAutoTargets = false,
                                manualCalories = cals,
                                manualProteinG = prot,
                                manualCarbsG = carbs,
                                manualFatG = fat,
                                manualWaterMl = waterMl
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Manual Targets")
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun WeightCheckInAndChartCard(
    uiState: BodyAppUiState,
    onLogWeight: (Double) -> Unit,
    onDeleteWeight: (Long) -> Unit
) {
    val unitSystem = uiState.unitSystem
    val unitLabel = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
    var weightInput by remember {
        mutableStateOf(formatOneDecimal(UnitConverter.kgToDisplay(uiState.profile.currentWeightKg, unitSystem)))
    }

    LaunchedEffect(uiState.profile.currentWeightKg, unitSystem) {
        weightInput = formatOneDecimal(UnitConverter.kgToDisplay(uiState.profile.currentWeightKg, unitSystem))
    }

    val sortedAsc = remember(uiState.weightLogs) {
        uiState.weightLogs.sortedWith(compareBy<WeightLogEntity> { it.dateEpochDay }.thenBy { it.id })
    }
    val recentDesc = remember(sortedAsc) { sortedAsc.asReversed().take(6) }

    BodyCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonitorWeight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Weight Check-In & Trend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it },
                    label = { Text("Weight ($unitLabel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val entered = weightInput.trim().toDoubleOrNull()
                        if (entered != null && entered > 0.0) {
                            onLogWeight(UnitConverter.displayToKg(entered, unitSystem))
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text("Log Today's Weight")
                }
            }

            WeightTrendChart(
                logs = sortedAsc,
                goalWeightKg = uiState.profile.goalWeightKg,
                unitSystem = unitSystem
            )

            if (recentDesc.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Recent Entries",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                recentDesc.forEach { log ->
                    val dateStr = LocalDate.ofEpochDay(log.dateEpochDay)
                        .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = UnitConverter.formatWeight(log.weightKg, unitSystem),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (log.notes.isNotBlank()) "$dateStr • ${log.notes}" else dateStr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteWeight(log.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete weight entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightTrendChart(
    logs: List<WeightLogEntity>,
    goalWeightKg: Double,
    unitSystem: UnitSystem
) {
    val unitLabel = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
    if (logs.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = "Log your weight to visualize your progress against your goal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val displayValues = logs.map { UnitConverter.kgToDisplay(it.weightKg, unitSystem) }
    val goalDisplay = UnitConverter.kgToDisplay(goalWeightKg, unitSystem)
    val rawMin = min(displayValues.min(), goalDisplay)
    val rawMax = max(displayValues.max(), goalDisplay)
    val padding = max(1.0, (rawMax - rawMin) * 0.2)
    val yMin = rawMin - padding
    val yMax = rawMax + padding
    val ySpan = max(0.5, yMax - yMin)

    val lineColor = MaterialTheme.colorScheme.primary
    val goalColor = MaterialTheme.fitnessColors.hitGreen
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val dotCenterColor = MaterialTheme.colorScheme.surface

    val firstDate = LocalDate.ofEpochDay(logs.first().dateEpochDay)
        .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    val lastDate = LocalDate.ofEpochDay(logs.last().dateEpochDay)
        .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Max ${formatOneDecimal(yMax)} $unitLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Goal ${formatOneDecimal(goalDisplay)} $unitLabel",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = goalColor
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 12.dp.toPx()
                val padY = 10.dp.toPx()
                val chartW = (size.width - padX * 2).coerceAtLeast(1f)
                val chartH = (size.height - padY * 2).coerceAtLeast(1f)

                fun yFor(value: Double): Float {
                    val norm = ((value - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
                    return padY + chartH * (1f - norm)
                }

                // Subtle horizontal baseline & top guide
                drawLine(
                    color = gridColor,
                    start = Offset(padX, padY),
                    end = Offset(padX + chartW, padY),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = gridColor,
                    start = Offset(padX, padY + chartH),
                    end = Offset(padX + chartW, padY + chartH),
                    strokeWidth = 1.dp.toPx()
                )

                // Dashed goal weight reference line
                val goalY = yFor(goalDisplay)
                drawLine(
                    color = goalColor,
                    start = Offset(padX, goalY),
                    end = Offset(padX + chartW, goalY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )

                val points = displayValues.mapIndexed { idx, value ->
                    val x = if (displayValues.size == 1) {
                        padX + chartW / 2f
                    } else {
                        padX + chartW * (idx.toFloat() / (displayValues.size - 1).toFloat())
                    }
                    Offset(x, yFor(value))
                }

                if (points.size >= 2) {
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                points.forEach { pt ->
                    drawCircle(
                        color = lineColor,
                        radius = 5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = dotCenterColor,
                        radius = 2.5.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Min ${formatOneDecimal(yMin)} $unitLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (firstDate == lastDate) firstDate else "$firstDate → $lastDate",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppSettingsCard(
    uiState: BodyAppUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetUnitSystem: (UnitSystem) -> Unit,
    onSaveDeepseekSettings: (String, String) -> Unit,
    onTestDeepseekApiKey: (String, String) -> Unit
) {
    var apiKeyInput by rememberSaveable { mutableStateOf(uiState.deepseekApiKey) }
    var selectedModel by rememberSaveable { mutableStateOf(uiState.deepseekModel) }
    var showApiKey by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.deepseekApiKey, uiState.deepseekModel) {
        apiKeyInput = uiState.deepseekApiKey
        selectedModel = uiState.deepseekModel
    }

    BodyCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "App Settings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Appearance Theme",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = uiState.themeMode == mode
                    val swatchColor = when (mode) {
                        ThemeMode.LIGHT -> EmeraldPrimaryLight
                        ThemeMode.DARK -> SurfaceContainerLowDark
                        ThemeMode.PINK -> RosePinkPrimary
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onSetThemeMode(mode) },
                        label = { Text("${mode.label} Mode") },
                        leadingIcon = {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(swatchColor, CircleShape)
                                )
                            }
                        }
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = "Unit System",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                UnitSystem.entries.forEach { system ->
                    val selected = uiState.unitSystem == system
                    FilterChip(
                        selected = selected,
                        onClick = { onSetUnitSystem(system) },
                        label = { Text(system.label) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }

            HorizontalDivider()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "DeepSeek Vision API Key Setup",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "Create an API key at platform.deepseek.com. Your key is stored only on this device and sent directly to DeepSeek's vision endpoint to analyze meal photos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text("DeepSeek API Key") },
                placeholder = { Text("sk-...") },
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(
                            imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showApiKey) "Hide key" else "Show key"
                        )
                    }
                },
                visualTransformation = if (showApiKey) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Vision Model",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FoodPhotoAnalyzer.SUPPORTED_MODELS.forEach { model ->
                    val selected = selectedModel == model
                    FilterChip(
                        selected = selected,
                        onClick = { selectedModel = model },
                        label = { Text(model) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onSaveDeepseekSettings(apiKeyInput, selectedModel) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save Key")
                }
                OutlinedButton(
                    onClick = { onTestDeepseekApiKey(apiKeyInput, selectedModel) },
                    enabled = !uiState.isTestingApiKey,
                    modifier = Modifier.weight(1f)
                ) {
                    if (uiState.isTestingApiKey) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Test Key")
                }
            }

            val testMessage = uiState.apiKeyTestMessage
            if (!testMessage.isNullOrBlank()) {
                val isSuccess = testMessage.startsWith("Connected!", ignoreCase = true) ||
                    testMessage.contains("is ready", ignoreCase = true)
                val msgColor: Color = if (isSuccess) {
                    FitnessColors.HitGreen
                } else if (uiState.isTestingApiKey) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                }
                Text(
                    text = testMessage,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = msgColor
                )
            }
        }
    }
}

private fun formatOneDecimal(value: Double): String {
    return String.format(Locale.US, "%.1f", value)
}
