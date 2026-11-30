package com.improvement.bodyapp.ui.body

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.domain.BodyMeasurementEntry
import com.improvement.bodyapp.domain.PhysiqueNudgeSettings
import com.improvement.bodyapp.domain.ProgressPhotoEntry
import com.improvement.bodyapp.domain.ProgressPhotoPose
import com.improvement.bodyapp.domain.RecoveryCheckIn
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.ui.BodyAppUiState
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.theme.fitnessColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun PhysiqueHubContent(
    uiState: BodyAppUiState,
    onLogWeight: (Double) -> Unit,
    onLogMeasurement: (Double?, Double?, Double?, Double?, Double?, Double?) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    onCreateCaptureUri: () -> Uri,
    onAddProgressPhoto: (Uri, ProgressPhotoPose) -> Unit,
    onDeleteProgressPhoto: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MovingAverageWeightTrendCard(
            uiState = uiState,
            onLogWeight = onLogWeight
        )

        TapeMeasurementsBentoCard(
            uiState = uiState,
            onLogMeasurement = onLogMeasurement,
            onDeleteMeasurement = onDeleteMeasurement
        )

        PrivateProgressPhotosCard(
            uiState = uiState,
            onCreateCaptureUri = onCreateCaptureUri,
            onAddPhoto = onAddProgressPhoto,
            onDeletePhoto = onDeleteProgressPhoto
        )
    }
}

@Composable
private fun MovingAverageWeightTrendCard(
    uiState: BodyAppUiState,
    onLogWeight: (Double) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val unitSystem = uiState.unitSystem
    val trend = uiState.weightTrend
    var showLogWeightDialog by remember { mutableStateOf(false) }

    val paceDisplay = if (unitSystem == UnitSystem.METRIC) trend.weeklyPaceKg else trend.weeklyPaceKg * 2.20462
    val paceUnit = if (unitSystem == UnitSystem.METRIC) "kg/wk" else "lb/wk"
    val paceLabel = when {
        trend.points.size < 2 -> "Baseline"
        paceDisplay < -0.05 -> "↓ ${String.format(Locale.US, "%.1f", abs(paceDisplay))} $paceUnit"
        paceDisplay > 0.05 -> "↑ +${String.format(Locale.US, "%.1f", paceDisplay)} $paceUnit"
        else -> "Steady 0.0 $paceUnit"
    }

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "7-Day Weight Trend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Smooths daily water-weight spikes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = paceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    onClick = { showLogWeightDialog = true },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "+ Weigh",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = UnitConverter.formatWeight(trend.latestKg, unitSystem),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Latest weigh-in",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${UnitConverter.formatWeight(trend.latestMovingAvgKg, unitSystem)} avg",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "7-day moving average",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (trend.points.size < 2) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Log at least 2 weigh-ins to plot your 7-day smoothed trend curve.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            val avgColor = MaterialTheme.colorScheme.primary
            val rawColor = MaterialTheme.colorScheme.secondary
            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            val displayPoints = trend.points.map { p ->
                UnitConverter.kgToDisplay(p.rawKg, unitSystem) to
                    UnitConverter.kgToDisplay(p.movingAvg7dKg, unitSystem)
            }
            val minV = displayPoints.minOf { min(it.first, it.second) }
            val maxV = displayPoints.maxOf { max(it.first, it.second) }
            val pad = max(0.5, (maxV - minV) * 0.22)
            val yMin = minV - pad
            val yMax = maxV + pad
            val ySpan = max(0.5, yMax - yMin)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                    ) {
                        val hPad = 10f
                        val vPad = 10f
                        val usableW = (size.width - hPad * 2f).coerceAtLeast(1f)
                        val usableH = (size.height - vPad * 2f).coerceAtLeast(1f)

                        fun mapY(v: Double): Float {
                            val frac = ((v - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
                            return size.height - vPad - frac * usableH
                        }

                        listOf(0.25f, 0.75f).forEach { g ->
                            val y = vPad + g * usableH
                            drawLine(
                                color = gridColor,
                                start = Offset(hPad, y),
                                end = Offset(size.width - hPad, y),
                                strokeWidth = 1.5f
                            )
                        }

                        val avgPath = Path()
                        displayPoints.forEachIndexed { idx, (_, avg) ->
                            val x = hPad + (idx.toFloat() / (displayPoints.size - 1).toFloat()) * usableW
                            val y = mapY(avg)
                            if (idx == 0) avgPath.moveTo(x, y) else avgPath.lineTo(x, y)
                        }
                        drawPath(
                            path = avgPath,
                            color = avgColor,
                            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        displayPoints.forEachIndexed { idx, (raw, _) ->
                            val x = hPad + (idx.toFloat() / (displayPoints.size - 1).toFloat()) * usableW
                            val y = mapY(raw)
                            drawCircle(color = rawColor, radius = 6.5f, center = Offset(x, y))
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(avgColor)
                            )
                            Text(
                                text = "7-Day Moving Avg",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(fitness.waterCyan)
                            )
                            Text(
                                text = "Daily Weigh-Ins",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLogWeightDialog) {
        var input by remember {
            mutableStateOf(
                String.format(
                    Locale.US,
                    "%.1f",
                    UnitConverter.kgToDisplay(uiState.profile.currentWeightKg, unitSystem)
                )
            )
        }
        val label = if (unitSystem == UnitSystem.METRIC) "Weight (kg)" else "Weight (lbs)"
        AlertDialog(
            onDismissRequest = { showLogWeightDialog = false },
            title = { Text("Log Today's Weight") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(label) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = input.trim().toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            onLogWeight(UnitConverter.displayToKg(parsed, unitSystem))
                            showLogWeightDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogWeightDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TapeMeasurementsBentoCard(
    uiState: BodyAppUiState,
    onLogMeasurement: (Double?, Double?, Double?, Double?, Double?, Double?) -> Unit,
    onDeleteMeasurement: (String) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val unitSystem = uiState.unitSystem
    val sortedDesc = uiState.measurements.sortedByDescending { it.dateEpochDay }
    val latest = sortedDesc.firstOrNull()
    val previous = sortedDesc.getOrNull(1)
    var showTapeDialog by remember { mutableStateOf(false) }

    val neutralColor = MaterialTheme.colorScheme.onSurfaceVariant
    val unitSuffix = if (unitSystem == UnitSystem.METRIC) "cm" else "in"
    fun toDisplay(cm: Double?): Double? = cm?.let {
        if (unitSystem == UnitSystem.METRIC) it else it / 2.54
    }

    fun formatValue(cm: Double?): String {
        val v = toDisplay(cm) ?: return "—"
        return "${String.format(Locale.US, "%.1f", v)} $unitSuffix"
    }

    fun formatDelta(curCm: Double?, prevCm: Double?, downIsPositive: Boolean): Pair<String, Color> {
        val cur = toDisplay(curCm)
        val prev = toDisplay(prevCm)
        if (cur == null || prev == null) return "Latest" to neutralColor
        val diff = cur - prev
        if (abs(diff) < 0.05) return "No change" to neutralColor
        val label = if (diff < 0) {
            "↓ ${String.format(Locale.US, "%.1f", abs(diff))} $unitSuffix"
        } else {
            "+${String.format(Locale.US, "%.1f", diff)} $unitSuffix"
        }
        val good = if (downIsPositive) diff <= 0 else diff >= 0
        return label to if (good) fitness.hitGreen else fitness.partialAmber
    }

    val waistDelta = formatDelta(latest?.waistCm, previous?.waistCm, downIsPositive = true)
    val chestDelta = formatDelta(latest?.chestCm, previous?.chestCm, downIsPositive = false)
    val armsDelta = formatDelta(latest?.armsCm, previous?.armsCm, downIsPositive = false)
    val thighsDelta = formatDelta(latest?.thighsCm, previous?.thighsCm, downIsPositive = false)
    val hipsDelta = formatDelta(latest?.hipsCm, previous?.hipsCm, downIsPositive = true)
    val bfText = uiState.estimatedBodyFatPct?.let { "${String.format(Locale.US, "%.1f", it)}%" } ?: "—"

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Tape Measurements",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Track recomp even when scale pauses",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                onClick = { showTapeDialog = true },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "+ Log Tape",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MeasurementTile(
                    label = "WAIST",
                    value = formatValue(latest?.waistCm),
                    deltaText = waistDelta.first,
                    deltaColor = waistDelta.second,
                    modifier = Modifier.weight(1f)
                )
                MeasurementTile(
                    label = "CHEST",
                    value = formatValue(latest?.chestCm),
                    deltaText = chestDelta.first,
                    deltaColor = chestDelta.second,
                    modifier = Modifier.weight(1f)
                )
                MeasurementTile(
                    label = "ARMS",
                    value = formatValue(latest?.armsCm),
                    deltaText = armsDelta.first,
                    deltaColor = armsDelta.second,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MeasurementTile(
                    label = "THIGHS",
                    value = formatValue(latest?.thighsCm),
                    deltaText = thighsDelta.first,
                    deltaColor = thighsDelta.second,
                    modifier = Modifier.weight(1f)
                )
                MeasurementTile(
                    label = "HIPS",
                    value = formatValue(latest?.hipsCm),
                    deltaText = hipsDelta.first,
                    deltaColor = hipsDelta.second,
                    modifier = Modifier.weight(1f)
                )
                MeasurementTile(
                    label = "EST. BF%",
                    value = bfText,
                    deltaText = if (uiState.estimatedBodyFatPct != null) "US Navy est." else "Log waist",
                    deltaColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (sortedDesc.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Spacer(modifier = Modifier.height(6.dp))
            sortedDesc.take(3).forEach { item ->
                val dateLabel = LocalDate.ofEpochDay(item.dateEpochDay)
                    .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
                val parts = listOfNotNull(
                    item.waistCm?.let { "W ${formatValue(it)}" },
                    item.chestCm?.let { "C ${formatValue(it)}" },
                    item.armsCm?.let { "A ${formatValue(it)}" },
                    item.hipsCm?.let { "H ${formatValue(it)}" }
                ).joinToString(" • ")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$dateLabel — $parts",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onDeleteMeasurement(item.id) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete measurement",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showTapeDialog) {
        LogTapeMeasurementsDialog(
            unitSystem = unitSystem,
            latest = latest,
            onDismiss = { showTapeDialog = false },
            onSave = { w, c, a, t, h, n ->
                onLogMeasurement(w, c, a, t, h, n)
                showTapeDialog = false
            }
        )
    }
}

@Composable
private fun MeasurementTile(
    label: String,
    value: String,
    deltaText: String,
    deltaColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(74.dp),
        shape = RoundedCornerShape(13.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = deltaText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = deltaColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LogTapeMeasurementsDialog(
    unitSystem: UnitSystem,
    latest: BodyMeasurementEntry?,
    onDismiss: () -> Unit,
    onSave: (Double?, Double?, Double?, Double?, Double?, Double?) -> Unit
) {
    val unitSuffix = if (unitSystem == UnitSystem.METRIC) "cm" else "in"
    fun initialText(cm: Double?): String = cm?.let {
        val v = if (unitSystem == UnitSystem.METRIC) it else it / 2.54
        String.format(Locale.US, "%.1f", v)
    }.orEmpty()

    fun parseToCm(raw: String): Double? {
        val v = raw.trim().toDoubleOrNull() ?: return null
        if (v <= 0.0) return null
        return if (unitSystem == UnitSystem.METRIC) v else v * 2.54
    }

    var waist by remember { mutableStateOf(initialText(latest?.waistCm)) }
    var chest by remember { mutableStateOf(initialText(latest?.chestCm)) }
    var arms by remember { mutableStateOf(initialText(latest?.armsCm)) }
    var thighs by remember { mutableStateOf(initialText(latest?.thighsCm)) }
    var hips by remember { mutableStateOf(initialText(latest?.hipsCm)) }
    var neck by remember { mutableStateOf(initialText(latest?.neckCm)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Tape Measurements ($unitSuffix)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = waist,
                        onValueChange = { waist = it },
                        label = { Text("Waist") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = chest,
                        onValueChange = { chest = it },
                        label = { Text("Chest") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = arms,
                        onValueChange = { arms = it },
                        label = { Text("Arms") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = thighs,
                        onValueChange = { thighs = it },
                        label = { Text("Thighs") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hips,
                        onValueChange = { hips = it },
                        label = { Text("Hips") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = neck,
                        onValueChange = { neck = it },
                        label = { Text("Neck (opt.)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        parseToCm(waist),
                        parseToCm(chest),
                        parseToCm(arms),
                        parseToCm(thighs),
                        parseToCm(hips),
                        parseToCm(neck)
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PrivateProgressPhotosCard(
    uiState: BodyAppUiState,
    onCreateCaptureUri: () -> Uri,
    onAddPhoto: (Uri, ProgressPhotoPose) -> Unit,
    onDeletePhoto: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedPose by rememberSaveable { mutableStateOf(ProgressPhotoPose.FRONT) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var pendingCaptureUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) {
            onAddPhoto(uri, selectedPose)
        }
        pendingCaptureUri = null
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAddPhoto(uri, selectedPose)
        }
    }

    fun launchCamera() {
        try {
            val uri = onCreateCaptureUri()
            pendingCaptureUri = uri
            takePhotoLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingCaptureUri = null
            Toast.makeText(context, "Camera unavailable. Use Gallery instead.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchGallery() {
        try {
            pickPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No photo picker available.", Toast.LENGTH_SHORT).show()
        }
    }

    val posePhotos = remember(uiState.progressPhotos, selectedPose) {
        uiState.progressPhotos.filter { it.pose == selectedPose }.sortedBy { it.dateEpochDay }
    }
    val beforePhoto = posePhotos.firstOrNull()
    val afterPhoto = posePhotos.lastOrNull()

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Progress Compare",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "On-device private",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProgressPhotoPose.entries.forEach { pose ->
                FilterChip(
                    selected = selectedPose == pose,
                    onClick = { selectedPose = pose },
                    label = { Text(pose.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            posePhotos.isEmpty() -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonitorWeight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No ${selectedPose.label.lowercase()} check-in photos yet",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Stored only on this device. Add 2 dates to compare side-by-side.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            posePhotos.size == 1 && afterPhoto != null -> {
                val dateStr = LocalDate.ofEpochDay(afterPhoto.dateEpochDay)
                    .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
                val weightStr = UnitConverter.formatWeight(afterPhoto.weightKg, uiState.unitSystem)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    LocalProgressPhotoImage(
                        photoPath = afterPhoto.photoPath,
                        contentDescription = "${selectedPose.label} check-in",
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "$dateStr • $weightStr",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        onClick = { onDeletePhoto(afterPhoto.id) },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete photo",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            beforePhoto != null && afterPhoto != null -> {
                val beforeDate = LocalDate.ofEpochDay(beforePhoto.dateEpochDay)
                    .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
                val afterDate = LocalDate.ofEpochDay(afterPhoto.dateEpochDay)
                    .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
                val beforeW = UnitConverter.formatWeight(beforePhoto.weightKg, uiState.unitSystem)
                val afterW = UnitConverter.formatWeight(afterPhoto.weightKg, uiState.unitSystem)
                val beforeClip = remember(splitFraction) {
                    GenericShape { size, _ ->
                        lineTo(size.width * splitFraction, 0f)
                        lineTo(size.width * splitFraction, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    LocalProgressPhotoImage(
                        photoPath = afterPhoto.photoPath,
                        contentDescription = "Latest progress photo",
                        modifier = Modifier.fillMaxSize()
                    )
                    LocalProgressPhotoImage(
                        photoPath = beforePhoto.photoPath,
                        contentDescription = "Initial progress photo",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(beforeClip)
                    )
                    Box(
                        modifier = Modifier
                            .padding(start = maxWidth * splitFraction)
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Before • $beforeDate • $beforeW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Now • $afterDate • $afterW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Slider(
                    value = splitFraction,
                    onValueChange = { splitFraction = it.coerceIn(0.08f, 0.92f) },
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${posePhotos.size} ${selectedPose.label.lowercase()} photos saved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { onDeletePhoto(afterPhoto.id) }) {
                        Text("Remove Latest", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = ::launchCamera,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Take Photo", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = ::launchGallery,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gallery")
            }
        }
    }
}

@Composable
private fun LocalProgressPhotoImage(
    photoPath: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(photoPath) }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
fun MorningRecoveryCard(
    todayRecovery: RecoveryCheckIn?,
    onSaveRecovery: (Double, Int, Int) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    var sleepHours by remember(todayRecovery) {
        mutableStateOf(todayRecovery?.sleepHours ?: 7.5)
    }
    var energyScore by remember(todayRecovery) {
        mutableIntStateOf(todayRecovery?.energyScore ?: 4)
    }
    var sorenessLevel by remember(todayRecovery) {
        mutableIntStateOf(todayRecovery?.sorenessLevel ?: 1)
    }

    val previewCheckIn = RecoveryCheckIn(
        dateEpochDay = todayRecovery?.dateEpochDay ?: 0L,
        sleepHours = sleepHours,
        energyScore = energyScore,
        sorenessLevel = sorenessLevel
    )
    val scoreColor = when {
        previewCheckIn.readinessScore >= 75 -> fitness.hitGreen
        previewCheckIn.readinessScore >= 50 -> fitness.workoutBlue
        else -> fitness.partialAmber
    }

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Morning Recovery Check-In",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "5-second readiness score for today's training",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = scoreColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "${previewCheckIn.readinessScore} • ${previewCheckIn.readinessLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = scoreColor,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Sleep hours stepper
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { sleepHours = (sleepHours - 0.5).coerceAtLeast(3.0) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Less sleep", modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    text = "${String.format(Locale.US, "%.1f", sleepHours)} hrs",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    onClick = { sleepHours = (sleepHours + 0.5).coerceAtMost(12.0) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "More sleep", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Energy",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                (1..5).forEach { level ->
                    val selected = energyScore == level
                    Surface(
                        onClick = { energyScore = level },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "$level",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Soreness",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to "Low", 2 to "Med", 3 to "High").forEach { (level, label) ->
                    val selected = sorenessLevel == level
                    Surface(
                        onClick = { sorenessLevel = level },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FilledTonalButton(
            onClick = { onSaveRecovery(sleepHours, energyScore, sorenessLevel) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (todayRecovery != null) "Update Today's Readiness" else "Log Today's Readiness",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SmartNudgesCard(
    settings: PhysiqueNudgeSettings,
    onUpdate: (PhysiqueNudgeSettings) -> Unit
) {
    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Smart Physique Nudges",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "In-app reminders shown on Today tab",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        NudgeToggleRow(
            title = "Evening Step Goal Push",
            subtitle = "Nudge after 6 PM when under your step target",
            checked = settings.eveningStepNudge,
            onCheckedChange = { onUpdate(settings.copy(eveningStepNudge = it)) }
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
        NudgeToggleRow(
            title = "Dinner Protein-Gap Alert",
            subtitle = "Nudge after 5 PM when ≥ 30g protein short",
            checked = settings.dinnerProteinAlert,
            onCheckedChange = { onUpdate(settings.copy(dinnerProteinAlert = it)) }
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
        NudgeToggleRow(
            title = "Hydration Pace Check",
            subtitle = "Nudge after 1 PM if water is below 50%",
            checked = settings.hydrationPaceCheck,
            onCheckedChange = { onUpdate(settings.copy(hydrationPaceCheck = it)) }
        )
    }
}

@Composable
private fun NudgeToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun ProfileSwitcherAndBackupCard(
    uiState: BodyAppUiState,
    onSwitchProfile: (String) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit
) {
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreBackup(uri)
    }

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Profile Switcher & Backup",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Switch targets, workout plan & theme in 1 tap",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            uiState.savedProfiles.take(2).forEach { slot ->
                val isActive = slot.slotId == uiState.activeProfileSlotId
                val themeIcon = when (slot.themeMode) {
                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                    ThemeMode.PINK -> Icons.Rounded.Favorite
                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                }
                val accent = when (slot.themeMode) {
                    ThemeMode.PINK -> Color(0xFFF472B6)
                    ThemeMode.DARK -> Color(0xFF38BDF8)
                    ThemeMode.LIGHT -> MaterialTheme.colorScheme.primary
                }
                Surface(
                    onClick = { onSwitchProfile(slot.slotId) },
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isActive) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = if (isActive) BorderStroke(1.5.dp, accent) else null
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(11.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (slot.slotId == "partner") Icons.Rounded.Person else themeIcon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isActive) accent else MaterialTheme.colorScheme.surface
                            ) {
                                Text(
                                    text = if (isActive) "Active" else "Switch",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) Color(0xFF031926) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = slot.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = "${slot.themeMode.label} • ${UnitConverter.formatWeight(slot.currentWeightKg, uiState.unitSystem)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    val dateStamp = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                    exportLauncher.launch("bodyapp-backup-$dateStamp.json")
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Export JSON", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Restore JSON")
            }
        }
    }
}
