package com.improvement.bodyapp.feature.progress.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.improvement.bodyapp.core.designsystem.EmptyStatePanel
import com.improvement.bodyapp.core.designsystem.LocalSampledPhoto
import com.improvement.bodyapp.core.designsystem.UnifiedWeightTrendChart
import com.improvement.bodyapp.core.designsystem.WeeklyStepsBarChart
import com.improvement.bodyapp.core.model.BodyMeasurementModel
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.ProgressPhotoModel
import com.improvement.bodyapp.core.model.WorkoutSessionModel
import com.improvement.bodyapp.domain.ActivityLevel
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.DailyActivityRecord
import com.improvement.bodyapp.domain.DayCalendarBadge
import com.improvement.bodyapp.domain.FitnessGoal
import com.improvement.bodyapp.domain.ProgressPhotoPose
import com.improvement.bodyapp.domain.Sex
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.components.BodyFilterPill
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.components.BodySegmentedControl
import com.improvement.bodyapp.ui.components.HitStatusBadge
import com.improvement.bodyapp.ui.components.SectionHeader
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProgressRoute(
    contentPadding: PaddingValues = PaddingValues(0.dp),
    initialTab: ProgressTab? = null,
    onConsumedInitialTab: () -> Unit = {},
    hasStepSensor: Boolean = false,
    isStepAutoTracking: Boolean = false,
    canRequestStepPermission: Boolean = false,
    onRequestStepPermission: () -> Unit = {},
    onStartWorkoutForDate: (epochDay: Long, dayId: Long?) -> Unit = { _, _ -> },
    onScanMealForDate: (epochDay: Long) -> Unit = {},
    onPickMealGalleryForDate: (epochDay: Long) -> Unit = {},
    onManualMealForDate: (epochDay: Long) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    modifier: Modifier = Modifier,
    viewModel: ProgressViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val localSnackbarHostState = remember { SnackbarHostState() }
    val activeSnackbarHostState = snackbarHostState ?: localSnackbarHostState
    val scope = rememberCoroutineScope()

    var pendingCaptureUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCapturePoseName by rememberSaveable { mutableStateOf(ProgressPhotoPose.FRONT.name) }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uriString = pendingCaptureUriString
        pendingCaptureUriString = null
        if (success && !uriString.isNullOrBlank()) {
            val pose = runCatching { ProgressPhotoPose.valueOf(pendingCapturePoseName) }
                .getOrDefault(ProgressPhotoPose.FRONT)
            viewModel.onEvent(ProgressUiEvent.AddProgressPhoto(uriString, pose))
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val pose = runCatching { ProgressPhotoPose.valueOf(pendingCapturePoseName) }
                .getOrDefault(ProgressPhotoPose.FRONT)
            viewModel.onEvent(ProgressUiEvent.AddProgressPhoto(uri.toString(), pose))
        }
    }

    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            viewModel.selectInitialTab(initialTab)
            onConsumedInitialTab()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ProgressEffect.ShowSnackbar -> {
                    val result = activeSnackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = effect.undoActionLabel,
                        duration = if (effect.undoActionLabel != null) {
                            SnackbarDuration.Long
                        } else {
                            SnackbarDuration.Short
                        }
                    )
                    if (result == SnackbarResult.ActionPerformed && effect.undoActionLabel != null) {
                        viewModel.onEvent(ProgressUiEvent.UndoLastDelete)
                    }
                }
                is ProgressEffect.StartWorkoutForDate -> {
                    onStartWorkoutForDate(effect.epochDay, effect.dayId)
                }
                is ProgressEffect.ScanMealForDate -> onScanMealForDate(effect.epochDay)
                is ProgressEffect.PickMealGalleryForDate -> onPickMealGalleryForDate(effect.epochDay)
                is ProgressEffect.ManualMealForDate -> onManualMealForDate(effect.epochDay)
                ProgressEffect.OpenSettings -> onOpenSettings()
            }
        }
    }

    fun launchProgressCamera(pose: ProgressPhotoPose) {
        pendingCapturePoseName = pose.name
        val captureUri: Uri = viewModel.createCameraCaptureUri()
        pendingCaptureUriString = captureUri.toString()
        try {
            takePhotoLauncher.launch(captureUri)
        } catch (_: ActivityNotFoundException) {
            pendingCaptureUriString = null
            scope.launch {
                activeSnackbarHostState.showSnackbar("Camera unavailable on this device. Use Gallery instead.")
            }
        }
    }

    fun launchProgressGallery(pose: ProgressPhotoPose) {
        pendingCapturePoseName = pose.name
        try {
            pickPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            scope.launch {
                activeSnackbarHostState.showSnackbar("No photo picker available on this device.")
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ProgressScreen(
            uiState = uiState,
            onEvent = viewModel::onEvent,
            contentPadding = contentPadding,
            hasStepSensor = hasStepSensor,
            isStepAutoTracking = isStepAutoTracking,
            canRequestStepPermission = canRequestStepPermission,
            onRequestStepPermission = onRequestStepPermission,
            onLaunchProgressCamera = ::launchProgressCamera,
            onLaunchProgressGallery = ::launchProgressGallery,
            modifier = Modifier.fillMaxSize()
        )

        if (snackbarHostState == null) {
            SnackbarHost(
                hostState = localSnackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp)
            )
        }
    }
}

@VisibleForTesting
@Composable
fun ProgressScreen(
    uiState: ProgressUiState,
    onEvent: (ProgressUiEvent) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    hasStepSensor: Boolean = false,
    isStepAutoTracking: Boolean = false,
    canRequestStepPermission: Boolean = false,
    onRequestStepPermission: () -> Unit = {},
    onLaunchProgressCamera: (ProgressPhotoPose) -> Unit = {},
    onLaunchProgressGallery: (ProgressPhotoPose) -> Unit = {}
) {
    when (uiState) {
        ProgressUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "Loading progress...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is ProgressUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    icon = Icons.Rounded.ErrorOutline,
                    title = "Couldn't load progress",
                    subtitle = uiState.message,
                    actionLabel = "Retry",
                    onAction = { onEvent(ProgressUiEvent.Retry) }
                )
            }
        }

        is ProgressUiState.Success -> {
            ProgressSuccessContent(
                state = uiState,
                onEvent = onEvent,
                contentPadding = contentPadding,
                hasStepSensor = hasStepSensor,
                isStepAutoTracking = isStepAutoTracking,
                canRequestStepPermission = canRequestStepPermission,
                onRequestStepPermission = onRequestStepPermission,
                onLaunchProgressCamera = onLaunchProgressCamera,
                onLaunchProgressGallery = onLaunchProgressGallery,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun ProgressSuccessContent(
    state: ProgressUiState.Success,
    onEvent: (ProgressUiEvent) -> Unit,
    contentPadding: PaddingValues,
    hasStepSensor: Boolean,
    isStepAutoTracking: Boolean,
    canRequestStepPermission: Boolean,
    onRequestStepPermission: () -> Unit,
    onLaunchProgressCamera: (ProgressPhotoPose) -> Unit,
    onLaunchProgressGallery: (ProgressPhotoPose) -> Unit,
    modifier: Modifier = Modifier
) {
    var showHistoricalWorkoutSheet by remember { mutableStateOf(false) }
    var showMealChoiceSheet by remember { mutableStateOf(false) }
    var editStepsSheetTab by remember { mutableStateOf<Int?>(null) }
    var showLogWeightSheet by remember { mutableStateOf(false) }
    var showRecoverySheet by remember { mutableStateOf(false) }
    var showTapeSheet by remember { mutableStateOf(false) }
    var showBodyProfileSheet by remember { mutableStateOf(false) }
    var photoToDelete by remember { mutableStateOf<ProgressPhotoModel?>(null) }

    val selectedDateFormatter = remember {
        DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())
    }
    val selectedDateLabel = remember(state.calendar.selectedDateEpochDay) {
        LocalDate.ofEpochDay(state.calendar.selectedDateEpochDay).format(selectedDateFormatter)
    }

    val listPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = contentPadding.calculateTopPadding() + 12.dp,
        bottom = contentPadding.calculateBottomPadding() + 16.dp
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = listPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "progress_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Progress",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (state.selectedTab) {
                                ProgressTab.CALENDAR -> "Monthly workouts & nutrition consistency"
                                ProgressTab.ACTIVITY -> state.activity.dateRangeSubtitle
                                ProgressTab.PHYSIQUE -> "Weight trend, readiness, tape & photos"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BodyHeaderIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Open settings",
                        onClick = { onEvent(ProgressUiEvent.OpenSettings) }
                    )
                }

                BodySegmentedControl(
                    options = ProgressTab.entries.map { it.label },
                    selectedIndex = state.selectedTab.ordinal,
                    onSelect = { idx ->
                        val tab = ProgressTab.entries.getOrElse(idx) { ProgressTab.CALENDAR }
                        onEvent(ProgressUiEvent.SelectTab(tab))
                    }
                )
            }
        }

        when (state.selectedTab) {
            ProgressTab.CALENDAR -> {
                item(key = "cal_month_bar") {
                    CalendarMonthHeaderBar(
                        month = state.calendar.selectedMonth,
                        onPrevious = { onEvent(ProgressUiEvent.PreviousMonth) },
                        onNext = { onEvent(ProgressUiEvent.NextMonth) },
                        onJumpToday = { onEvent(ProgressUiEvent.JumpToToday) }
                    )
                }

                item(key = "cal_summary_strip") {
                    CalendarMonthlyMetricStrip(
                        workouts = state.calendar.monthlyWorkoutsCompleted,
                        targetHits = state.calendar.monthlyTargetHits,
                        loggedDays = state.calendar.monthlyLoggedDays,
                        streakDays = state.calendar.currentNutritionStreak
                    )
                }

                item(key = "cal_grid") {
                    CalendarMonthGridCard(
                        calendar = state.calendar,
                        todayEpochDay = state.todayEpochDay,
                        onSelectDate = { onEvent(ProgressUiEvent.SelectCalendarDate(it)) }
                    )
                }

                item(key = "cal_selected_day") {
                    CalendarSelectedDayCard(
                        dateLabel = selectedDateLabel,
                        calendar = state.calendar,
                        onLogWorkout = { showHistoricalWorkoutSheet = true },
                        onLogMeal = { showMealChoiceSheet = true }
                    )
                }

                item(key = "cal_workouts_header") {
                    SectionHeader(title = "Workouts (${state.calendar.selectedDateWorkouts.size})")
                }

                if (state.calendar.selectedDateWorkouts.isEmpty()) {
                    item(key = "cal_workouts_empty") {
                        EmptyStatePanel(
                            icon = Icons.Rounded.FitnessCenter,
                            title = "No workouts logged",
                            subtitle = "Record a planned split day or quick session for $selectedDateLabel.",
                            actionLabel = "Log Workout",
                            onAction = { showHistoricalWorkoutSheet = true }
                        )
                    }
                } else {
                    items(
                        items = state.calendar.selectedDateWorkouts,
                        key = { "cal_w_${it.id}" }
                    ) { session ->
                        ProgressWorkoutRowCard(
                            session = session,
                            unitSystem = state.unitSystem,
                            onDelete = { onEvent(ProgressUiEvent.DeleteWorkout(session)) }
                        )
                    }
                }

                item(key = "cal_meals_header") {
                    SectionHeader(title = "Meals (${state.calendar.selectedDateMeals.size})")
                }

                if (state.calendar.selectedDateMeals.isEmpty()) {
                    item(key = "cal_meals_empty") {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Restaurant,
                            title = "No meals logged",
                            subtitle = "Snap a meal photo for AI macro estimates or log manually.",
                            actionLabel = "Log Meal",
                            onAction = { showMealChoiceSheet = true }
                        )
                    }
                } else {
                    items(
                        items = state.calendar.selectedDateMeals,
                        key = { "cal_m_${it.id}" }
                    ) { meal ->
                        ProgressMealRowCard(
                            meal = meal,
                            onDelete = { onEvent(ProgressUiEvent.DeleteMeal(meal)) }
                        )
                    }
                }
            }

            ProgressTab.ACTIVITY -> {
                item(key = "act_filter_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BodyFilterPill(
                            label = "Today",
                            selected = !state.activity.showWeekly,
                            onClick = { onEvent(ProgressUiEvent.SetActivityWeekly(false)) }
                        )
                        BodyFilterPill(
                            label = "7-Day",
                            selected = state.activity.showWeekly,
                            onClick = { onEvent(ProgressUiEvent.SetActivityWeekly(true)) }
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        BodyFilterPill(
                            label = "Goal: ${String.format(Locale.getDefault(), "%,d", state.activity.stepGoal)}",
                            selected = false,
                            onClick = { editStepsSheetTab = 1 }
                        )
                    }
                }

                item(key = "act_burn_hero") {
                    ActiveBurnHeroCard(activity = state.activity)
                }

                item(key = "act_chart_or_controls") {
                    if (state.activity.showWeekly) {
                        BodyCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "7-Day Steps & Burn",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                BodyFilterPill(
                                    label = "Edit Goal",
                                    selected = false,
                                    onClick = { editStepsSheetTab = 1 }
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            WeeklyStepsBarChart(
                                days = state.activity.weeklyBarPoints,
                                goalSteps = state.activity.stepGoal
                            )
                        }
                    } else {
                        TodayStepsControlCard(
                            todaySteps = state.activity.todaySteps,
                            hasStepSensor = hasStepSensor,
                            isStepAutoTracking = isStepAutoTracking,
                            canRequestStepPermission = canRequestStepPermission,
                            onRequestStepPermission = onRequestStepPermission,
                            onEditSteps = { editStepsSheetTab = 0 },
                            onAddSteps = { onEvent(ProgressUiEvent.AddManualSteps(it)) }
                        )
                    }
                }

                item(key = "act_insights_strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(title = "Key Insights")
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(
                                items = state.activity.insightTiles,
                                key = { it.tag }
                            ) { tile ->
                                ActivityInsightRowCard(tile = tile)
                            }
                        }
                    }
                }

                item(key = "act_history_header") {
                    SectionHeader(title = "Daily History (Last 14 Days)")
                }

                item(key = "act_history_list") {
                    if (state.activity.history14Days.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            title = "No activity history yet",
                            subtitle = "Log steps or finish a workout to populate your 14-day burn log.",
                            actionLabel = "Add Steps",
                            onAction = { editStepsSheetTab = 0 }
                        )
                    } else {
                        BodyCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                            state.activity.history14Days.forEachIndexed { idx, record ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                                ActivityHistoryDayRow(
                                    record = record,
                                    todayEpochDay = state.todayEpochDay,
                                    unitSystem = state.unitSystem
                                )
                            }
                        }
                    }
                }
            }

            ProgressTab.PHYSIQUE -> {
                item(key = "phys_weight_card") {
                    UnifiedWeightTrendCard(
                        physique = state.physique,
                        unitSystem = state.unitSystem,
                        onOpenLogWeight = { showLogWeightSheet = true },
                        onDeleteWeight = { onEvent(ProgressUiEvent.DeleteWeight(it)) }
                    )
                }

                item(key = "phys_readiness_card") {
                    CompactReadinessCard(
                        physique = state.physique,
                        onOpenCheckIn = { showRecoverySheet = true }
                    )
                }

                item(key = "phys_tape_card") {
                    TapeMeasurementsCard(
                        physique = state.physique,
                        unitSystem = state.unitSystem,
                        onOpenLogTape = { showTapeSheet = true },
                        onDeleteMeasurement = { onEvent(ProgressUiEvent.DeleteMeasurement(it)) }
                    )
                }

                item(key = "phys_photos_card") {
                    ProgressPhotosCard(
                        physique = state.physique,
                        unitSystem = state.unitSystem,
                        onSelectPose = { onEvent(ProgressUiEvent.SelectPhotoPose(it)) },
                        onSelectCompare = { beforeId, afterId ->
                            onEvent(ProgressUiEvent.SelectComparePhotos(beforeId, afterId))
                        },
                        onTakePhoto = { onLaunchProgressCamera(state.physique.selectedPose) },
                        onPickGallery = { onLaunchProgressGallery(state.physique.selectedPose) },
                        onRequestDeletePhoto = { photoToDelete = it }
                    )
                }

                item(key = "phys_profile_row") {
                    BodyProfileTargetsSummaryRow(
                        draft = state.physique.bodyProfileDraft,
                        unitSystem = state.unitSystem,
                        onClick = { showBodyProfileSheet = true }
                    )
                }
            }
        }
    }

    if (showHistoricalWorkoutSheet) {
        HistoricalWorkoutPickerSheet(
            dateLabel = selectedDateLabel,
            days = state.activePlanDays,
            onPickDay = { dayId ->
                showHistoricalWorkoutSheet = false
                onEvent(ProgressUiEvent.LogHistoricalWorkout(state.calendar.selectedDateEpochDay, dayId))
            },
            onQuickWorkout = {
                showHistoricalWorkoutSheet = false
                onEvent(ProgressUiEvent.LogHistoricalWorkout(state.calendar.selectedDateEpochDay, null))
            },
            onDismiss = { showHistoricalWorkoutSheet = false }
        )
    }

    if (showMealChoiceSheet) {
        MealEntryChoiceSheet(
            dateLabel = selectedDateLabel,
            onScanPhoto = {
                showMealChoiceSheet = false
                onEvent(ProgressUiEvent.ScanMealPhoto(state.calendar.selectedDateEpochDay))
            },
            onPickGallery = {
                showMealChoiceSheet = false
                onEvent(ProgressUiEvent.PickMealGallery(state.calendar.selectedDateEpochDay))
            },
            onManualEntry = {
                showMealChoiceSheet = false
                onEvent(ProgressUiEvent.ManualMealEntry(state.calendar.selectedDateEpochDay))
            },
            onDismiss = { showMealChoiceSheet = false }
        )
    }

    editStepsSheetTab?.let { initialTab ->
        EditStepsSheet(
            currentSteps = state.activity.todaySteps,
            currentGoal = state.activity.stepGoal,
            initialTab = initialTab,
            onSaveSteps = { steps ->
                editStepsSheetTab = null
                onEvent(ProgressUiEvent.SaveTodaySteps(steps))
            },
            onSaveGoal = { goal ->
                editStepsSheetTab = null
                onEvent(ProgressUiEvent.SaveStepGoal(goal))
            },
            onDismiss = { editStepsSheetTab = null }
        )
    }

    if (showLogWeightSheet) {
        val unitLabel = if (state.unitSystem == UnitSystem.METRIC) "kg" else "lbs"
        val initialDisplay = String.format(
            Locale.US,
            "%.1f",
            UnitConverter.kgToDisplay(state.physique.latestWeightKg, state.unitSystem)
        )
        LogWeightSheet(
            initialWeightText = initialDisplay,
            unitLabel = unitLabel,
            onSave = { value ->
                showLogWeightSheet = false
                onEvent(ProgressUiEvent.LogWeight(value))
            },
            onDismiss = { showLogWeightSheet = false }
        )
    }

    if (showRecoverySheet) {
        val existing = state.physique.todayRecovery
        RecoveryCheckInSheet(
            initialSleepHours = existing?.sleepHours ?: 7.5,
            initialEnergy = existing?.energyScore ?: 4,
            initialSoreness = existing?.sorenessLevel ?: 1,
            onSave = { sleep, energy, soreness ->
                showRecoverySheet = false
                onEvent(ProgressUiEvent.SaveRecoveryCheckIn(sleep, energy, soreness))
            },
            onDismiss = { showRecoverySheet = false }
        )
    }

    if (showTapeSheet) {
        val unitLabel = if (state.unitSystem == UnitSystem.METRIC) "cm" else "in"
        LogTapeMeasurementsSheet(
            initialValues = state.physique.latestTapeDraft,
            unitLabel = unitLabel,
            onSave = { draft ->
                showTapeSheet = false
                onEvent(ProgressUiEvent.LogTapeMeasurements(draft))
            },
            onDismiss = { showTapeSheet = false }
        )
    }

    if (showBodyProfileSheet) {
        BodyProfileTargetsSheet(
            initialDraft = state.physique.bodyProfileDraft,
            unitSystem = state.unitSystem,
            onSave = { updated ->
                showBodyProfileSheet = false
                onEvent(ProgressUiEvent.SaveBodyProfile(updated))
            },
            onDismiss = { showBodyProfileSheet = false }
        )
    }

    photoToDelete?.let { photo ->
        AlertDialog(
            onDismissRequest = { photoToDelete = null },
            title = { Text("Delete Progress Photo?") },
            text = {
                Text("This permanently removes the private ${photo.pose.label.lowercase()} check-in photo from your device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEvent(ProgressUiEvent.DeleteProgressPhoto(photo.id))
                        photoToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { photoToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/* =========================== CALENDAR SECTION =========================== */

@Composable
private fun CalendarMonthHeaderBar(
    month: java.time.YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onJumpToday: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            BodyHeaderIconButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "Previous month",
                onClick = onPrevious
            )
            Text(
                text = month.format(formatter),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            BodyHeaderIconButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = "Next month",
                onClick = onNext
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        BodySecondaryTonalButton(onClick = onJumpToday) {
            Text(
                text = "Today",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun CalendarMonthlyMetricStrip(
    workouts: Int,
    targetHits: Int,
    loggedDays: Int,
    streakDays: Int
) {
    val fitness = MaterialTheme.fitnessColors
    BodyCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlatMetricColumn(
                value = workouts.toString(),
                label = "Workouts",
                accent = fitness.workoutBlue,
                modifier = Modifier.weight(1f)
            )
            VerticalDivider(
                modifier = Modifier.height(34.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
            FlatMetricColumn(
                value = "$targetHits / $loggedDays",
                label = "Nutrition Hit",
                accent = fitness.hitGreen,
                modifier = Modifier.weight(1f)
            )
            VerticalDivider(
                modifier = Modifier.height(34.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
            FlatMetricColumn(
                value = "${streakDays}d",
                label = "Hit Streak",
                accent = fitness.partialAmber,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FlatMetricColumn(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CalendarMonthGridCard(
    calendar: CalendarSectionState,
    todayEpochDay: Long,
    onSelectDate: (Long) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val weeks = remember(calendar.selectedMonth) {
        CalendarUtils.buildMonthGridCells(calendar.selectedMonth, mondayFirst = true).chunked(7)
    }

    BodyCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val dayHeaders = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            weeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    week.forEach { date ->
                        if (date == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            )
                        } else {
                            val epochDay = date.toEpochDay()
                            CalendarDayCellItem(
                                dayNumber = date.dayOfMonth,
                                isSelected = epochDay == calendar.selectedDateEpochDay,
                                isToday = epochDay == todayEpochDay,
                                badge = calendar.badges[epochDay],
                                onClick = { onSelectDate(epochDay) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarLegendDot(color = fitness.hitGreen, label = "Target Hit")
                CalendarLegendDot(color = fitness.partialAmber, label = "Partial")
                CalendarLegendDot(color = fitness.workoutBlue, label = "Workout")
            }
        }
    }
}

@Composable
private fun CalendarDayCellItem(
    dayNumber: Int,
    isSelected: Boolean,
    isToday: Boolean,
    badge: DayCalendarBadge?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fitness = MaterialTheme.fitnessColors
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val borderStroke = when {
        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        isToday -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        else -> null
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(shape)
            .background(containerColor)
            .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(6.dp)
            ) {
                if (badge?.nutritionHit == true) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(fitness.hitGreen)
                    )
                } else if (badge?.hasMissedOrPartialMeals == true) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(fitness.partialAmber)
                    )
                }
                if ((badge?.workoutCount ?: 0) > 0) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(fitness.workoutBlue)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalendarSelectedDayCard(
    dateLabel: String,
    calendar: CalendarSectionState,
    onLogWorkout: () -> Unit,
    onLogMeal: () -> Unit
) {
    val status = calendar.selectedDateStatus
    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${status.totals.calories} / ${status.calorieTarget} kcal • " +
                        "${status.totals.proteinG.roundToInt()} / ${status.proteinTargetG}g protein",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            HitStatusBadge(state = status.state)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BodyPrimaryButton(
                onClick = onLogWorkout,
                height = BodyTokens.SecondaryButtonHeight,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Log Workout",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BodySecondaryTonalButton(
                onClick = onLogMeal,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restaurant,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Log Meal",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProgressWorkoutRowCard(
    session: WorkoutSessionModel,
    unitSystem: UnitSystem,
    onDelete: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val completedSets = session.sets.filter { it.isCompleted }
    val exerciseSummary = completedSets
        .groupBy { it.exerciseName }
        .entries
        .joinToString(" • ") { (name, sets) -> "$name (${sets.size})" }

    BodyCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (session.prCount > 0) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(fitness.prGold.copy(alpha = 0.18f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = fitness.prGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${session.prCount} PR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = fitness.prGold
                            )
                        }
                    }
                }
                Text(
                    text = "${completedSets.size} sets • Volume ${UnitConverter.formatWeight(session.totalVolumeKg, unitSystem)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = fitness.workoutBlue,
                    fontWeight = FontWeight.SemiBold
                )
                if (exerciseSummary.isNotBlank()) {
                    Text(
                        text = exerciseSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete workout",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProgressMealRowCard(
    meal: MealLogModel,
    onDelete: () -> Unit
) {
    BodyCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LocalSampledPhoto(
                photoPath = meal.photoPath,
                contentDescription = meal.title,
                maxDimensionPx = 256,
                placeholderIcon = Icons.Rounded.Restaurant,
                modifier = Modifier.size(52.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = meal.mealType.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${meal.calories} kcal • P ${meal.proteinG.roundToInt()}g • " +
                        "C ${meal.carbsG.roundToInt()}g • F ${meal.fatG.roundToInt()}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete meal",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/* =========================== ACTIVITY SECTION =========================== */

@Composable
private fun ActiveBurnHeroCard(activity: ActivitySectionState) {
    val fitness = MaterialTheme.fitnessColors
    val totalSum = (activity.walkingBurnKcal + activity.workoutBurnKcal).coerceAtLeast(1)
    val walkShare = activity.walkingBurnKcal.toFloat() / totalSum.toFloat()
    val workoutShare = activity.workoutBurnKcal.toFloat() / totalSum.toFloat()

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = fitness.partialAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (activity.showWeekly) "WEEKLY ACTIVE BURN" else "TODAY ACTIVE BURN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fitness.partialAmber
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = String.format(Locale.getDefault(), "%,d", activity.activeBurnKcal),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "kcal",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }

            Text(
                text = "${String.format(Locale.getDefault(), "%,d", activity.stepsDisplayCount)} steps",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            if (activity.walkingBurnKcal + activity.workoutBurnKcal > 0) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (activity.walkingBurnKcal > 0) {
                        Box(
                            modifier = Modifier
                                .weight(walkShare.coerceAtLeast(0.05f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(fitness.workoutBlue)
                        )
                    }
                    if (activity.workoutBurnKcal > 0) {
                        Box(
                            modifier = Modifier
                                .weight(workoutShare.coerceAtLeast(0.05f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(fitness.partialAmber)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(fitness.workoutBlue)
                )
                Text(
                    text = "Walking ${String.format(Locale.getDefault(), "%,d", activity.walkingBurnKcal)} kcal",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = fitness.workoutBlue
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(fitness.partialAmber)
                )
                Text(
                    text = "Workouts ${String.format(Locale.getDefault(), "%,d", activity.workoutBurnKcal)} kcal",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = fitness.partialAmber
                )
            }
        }
    }
}

@Composable
private fun TodayStepsControlCard(
    todaySteps: Int,
    hasStepSensor: Boolean,
    isStepAutoTracking: Boolean,
    canRequestStepPermission: Boolean,
    onRequestStepPermission: () -> Unit,
    onEditSteps: () -> Unit,
    onAddSteps: (Int) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                contentDescription = null,
                tint = fitness.workoutBlue,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Today's Step Tracker",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        isStepAutoTracking -> "Hardware step sensor active"
                        canRequestStepPermission && hasStepSensor -> "Enable automatic step counting or log manually"
                        else -> "Quick-add or set exact daily steps"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (canRequestStepPermission && hasStepSensor) {
                BodyPrimaryButton(
                    onClick = onRequestStepPermission,
                    height = BodyTokens.SecondaryButtonHeight,
                    modifier = Modifier.weight(1.1f)
                ) {
                    Text("Enable Auto", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            } else {
                BodySecondaryTonalButton(
                    onClick = onEditSteps,
                    modifier = Modifier.weight(1.1f)
                ) {
                    Text(
                        text = "Set (${String.format(Locale.getDefault(), "%,d", todaySteps)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            BodySecondaryTonalButton(
                onClick = { onAddSteps(500) },
                modifier = Modifier.weight(0.75f)
            ) {
                Text("+500", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            BodySecondaryTonalButton(
                onClick = { onAddSteps(2_000) },
                modifier = Modifier.weight(0.85f)
            ) {
                Text("+2,000", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ActivityInsightRowCard(tile: ActivityInsightTile) {
    val fitness = MaterialTheme.fitnessColors
    val accentColor = when (tile.accent) {
        InsightAccent.WORKOUT_BLUE -> fitness.workoutBlue
        InsightAccent.WATER_CYAN -> fitness.waterCyan
        InsightAccent.HIT_GREEN -> fitness.hitGreen
        InsightAccent.PARTIAL_AMBER -> fitness.partialAmber
    }

    BodyCard(
        modifier = Modifier.width(156.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = tile.tag,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = tile.value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = tile.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActivityHistoryDayRow(
    record: DailyActivityRecord,
    todayEpochDay: Long,
    unitSystem: UnitSystem
) {
    val fitness = MaterialTheme.fitnessColors
    val date = LocalDate.ofEpochDay(record.epochDay)
    val dayLabel = when (record.epochDay) {
        todayEpochDay -> "Today"
        todayEpochDay - 1L -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    }
    val distStr = if (unitSystem == UnitSystem.METRIC) {
        String.format(Locale.US, "%.1f km", record.distanceKm)
    } else {
        String.format(Locale.US, "%.1f mi", record.distanceKm * 0.621371)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${String.format(Locale.getDefault(), "%,d", record.steps)} steps • $distStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${record.totalActiveBurn} kcal burn",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (record.stepGoalHit) fitness.hitGreen else fitness.partialAmber
                )
                if (record.stepGoalHit) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Step goal reached",
                        tint = fitness.hitGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = "Walk ${record.walkingCalories} + Lift ${record.workoutCalories}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/* =========================== PHYSIQUE SECTION =========================== */

@Composable
private fun UnifiedWeightTrendCard(
    physique: PhysiqueSectionState,
    unitSystem: UnitSystem,
    onOpenLogWeight: () -> Unit,
    onDeleteWeight: (com.improvement.bodyapp.core.model.WeightLogModel) -> Unit
) {
    var showHistory by rememberSaveable { mutableStateOf(false) }
    val unitLabel = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
    val goalDisplay = UnitConverter.kgToDisplay(physique.goalWeightKg, unitSystem).toFloat()

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonitorWeight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Weight & 7-Day Trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Goal ${UnitConverter.formatWeight(physique.goalWeightKg, unitSystem)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = physique.weeklyPaceLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = UnitConverter.formatWeight(physique.latestWeightKg, unitSystem),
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
                    text = "${UnitConverter.formatWeight(physique.latestMovingAvgKg, unitSystem)} avg",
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

        Spacer(modifier = Modifier.height(12.dp))

        UnifiedWeightTrendChart(
            points = physique.chartRawPoints,
            movingAvgPoints = physique.chartAvgPoints,
            goalWeight = goalDisplay,
            unitLabel = unitLabel
        )

        Spacer(modifier = Modifier.height(12.dp))

        BodySecondaryTonalButton(
            onClick = onOpenLogWeight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(BodyTokens.ButtonIconSize)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Log Today's Weight",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (physique.recentWeightLogs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showHistory = !showHistory }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Weigh-Ins (${physique.recentWeightLogs.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = if (showHistory) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showHistory) "Collapse weigh-ins" else "Expand weigh-ins",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (showHistory) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                val fmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }
                physique.recentWeightLogs.forEach { log ->
                    val dateStr = LocalDate.ofEpochDay(log.dateEpochDay).format(fmt)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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
                        IconButton(onClick = { onDeleteWeight(log) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete weigh-in",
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
private fun CompactReadinessCard(
    physique: PhysiqueSectionState,
    onOpenCheckIn: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val recovery = physique.todayRecovery
    val score = physique.todayReadinessScore
    val label = physique.todayReadinessLabel
    val scoreColor = when {
        score == null -> MaterialTheme.colorScheme.primary
        score >= 75 -> fitness.hitGreen
        score >= 50 -> fitness.workoutBlue
        else -> fitness.partialAmber
    }

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = scoreColor,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Morning Readiness",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (recovery != null) {
                            val sorenessText = when (recovery.sorenessLevel) {
                                1 -> "Low"
                                2 -> "Med"
                                else -> "High"
                            }
                            "Sleep ${String.format(Locale.US, "%.1f", recovery.sleepHours)}h • " +
                                "Energy ${recovery.energyScore}/5 • Soreness $sorenessText"
                        } else {
                            "5-second sleep, energy & soreness check-in"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (score != null && label != null) {
                Text(
                    text = "$score • $label",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = scoreColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(scoreColor.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        BodySecondaryTonalButton(
            onClick = onOpenCheckIn,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (recovery != null) "Update Today's Readiness" else "Check In Now",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TapeMeasurementsCard(
    physique: PhysiqueSectionState,
    unitSystem: UnitSystem,
    onOpenLogTape: () -> Unit,
    onDeleteMeasurement: (BodyMeasurementModel) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val unitSuffix = if (unitSystem == UnitSystem.METRIC) "cm" else "in"
    fun formatValue(cm: Double?): String? {
        cm ?: return null
        val display = if (unitSystem == UnitSystem.METRIC) cm else cm / 2.54
        return "${String.format(Locale.US, "%.1f", display)} $unitSuffix"
    }

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Straighten,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tape Measurements",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Track body recomposition beyond scale weight",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Unidirectional horizontal LazyRow (replaces cramped 3x2 grid)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(
                items = physique.measurementTiles,
                key = { it.label }
            ) { tile ->
                val deltaColor = when (tile.deltaTone) {
                    MeasurementDeltaTone.POSITIVE -> fitness.hitGreen
                    MeasurementDeltaTone.WARNING -> fitness.partialAmber
                    MeasurementDeltaTone.PRIMARY -> MaterialTheme.colorScheme.primary
                    MeasurementDeltaTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Column(
                    modifier = Modifier
                        .width(116.dp)
                        .clip(RoundedCornerShape(BodyTokens.TonalCornerRadius))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = tile.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = tile.value,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tile.deltaText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = deltaColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (physique.recentMeasurements.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Spacer(modifier = Modifier.height(4.dp))
            val fmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }
            physique.recentMeasurements.take(3).forEach { entry ->
                val dateLabel = LocalDate.ofEpochDay(entry.dateEpochDay).format(fmt)
                val summary = listOfNotNull(
                    formatValue(entry.waistCm)?.let { "W $it" },
                    formatValue(entry.chestCm)?.let { "C $it" },
                    formatValue(entry.armsCm)?.let { "A $it" },
                    formatValue(entry.hipsCm)?.let { "H $it" }
                ).joinToString(" • ")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$dateLabel — $summary",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onDeleteMeasurement(entry) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete measurement",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        BodySecondaryTonalButton(
            onClick = onOpenLogTape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(BodyTokens.ButtonIconSize)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Log Tape Measurements",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ProgressPhotosCard(
    physique: PhysiqueSectionState,
    unitSystem: UnitSystem,
    onSelectPose: (ProgressPhotoPose) -> Unit,
    onSelectCompare: (beforeId: String, afterId: String) -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onRequestDeletePhoto: (ProgressPhotoModel) -> Unit
) {
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    val photos = physique.progressPhotosForPose
    val beforePhoto = photos.firstOrNull { it.id == physique.beforePhotoId } ?: photos.firstOrNull()
    val afterPhoto = photos.firstOrNull { it.id == physique.afterPhotoId } ?: photos.lastOrNull()
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Private Progress Photos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "On-device only",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProgressPhotoPose.entries.forEach { pose ->
                BodyFilterPill(
                    label = pose.label,
                    selected = physique.selectedPose == pose,
                    onClick = { onSelectPose(pose) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            photos.isEmpty() -> {
                EmptyStatePanel(
                    icon = Icons.Rounded.PhotoCamera,
                    title = "No ${physique.selectedPose.label.lowercase()} photos yet",
                    subtitle = "Stored privately on this device. Add 2 dates to compare side-by-side."
                )
            }

            photos.size == 1 && afterPhoto != null -> {
                val dateStr = LocalDate.ofEpochDay(afterPhoto.dateEpochDay).format(dateFmt)
                val weightStr = UnitConverter.formatWeight(afterPhoto.weightKg, unitSystem)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(BodyTokens.TonalCornerRadius))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    LocalSampledPhoto(
                        photoPath = afterPhoto.photoPath,
                        contentDescription = "${physique.selectedPose.label} check-in",
                        maxDimensionPx = 1024,
                        cornerRadius = BodyTokens.TonalCornerRadius,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = "$dateStr • $weightStr",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                    BodyHeaderIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete photo",
                        onClick = { onRequestDeletePhoto(afterPhoto) },
                        containerColor = Color.Black.copy(alpha = 0.65f),
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    )
                }
            }

            beforePhoto != null && afterPhoto != null -> {
                val beforeDate = LocalDate.ofEpochDay(beforePhoto.dateEpochDay).format(dateFmt)
                val afterDate = LocalDate.ofEpochDay(afterPhoto.dateEpochDay).format(dateFmt)
                val beforeW = UnitConverter.formatWeight(beforePhoto.weightKg, unitSystem)
                val afterW = UnitConverter.formatWeight(afterPhoto.weightKg, unitSystem)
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
                        .height(230.dp)
                        .clip(RoundedCornerShape(BodyTokens.TonalCornerRadius))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    LocalSampledPhoto(
                        photoPath = afterPhoto.photoPath,
                        contentDescription = "After progress photo",
                        maxDimensionPx = 1024,
                        cornerRadius = BodyTokens.TonalCornerRadius,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    LocalSampledPhoto(
                        photoPath = beforePhoto.photoPath,
                        contentDescription = "Before progress photo",
                        maxDimensionPx = 1024,
                        cornerRadius = BodyTokens.TonalCornerRadius,
                        contentScale = ContentScale.Crop,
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
                    Text(
                        text = "Before • $beforeDate • $beforeW",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Text(
                        text = "Now • $afterDate • $afterW",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Slider(
                    value = splitFraction,
                    onValueChange = { splitFraction = it.coerceIn(0.08f, 0.92f) },
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )

                // Date-pair comparison selector when >= 2 photos exist
                if (photos.size > 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val beforeIndex = photos.indexOfFirst { it.id == beforePhoto.id }.coerceAtLeast(0)
                        val afterIndex = photos.indexOfFirst { it.id == afterPhoto.id }.coerceAtLeast(0)
                        BodyFilterPill(
                            label = "Before: $beforeDate",
                            selected = false,
                            onClick = {
                                val nextIdx = (beforeIndex + 1) % photos.size
                                val candidate = photos[nextIdx]
                                val targetAfter = if (candidate.id == afterPhoto.id) {
                                    photos[(nextIdx + 1) % photos.size]
                                } else {
                                    afterPhoto
                                }
                                onSelectCompare(candidate.id, targetAfter.id)
                            }
                        )
                        BodyFilterPill(
                            label = "Now: $afterDate",
                            selected = true,
                            onClick = {
                                val nextIdx = (afterIndex + 1) % photos.size
                                val candidate = photos[nextIdx]
                                val targetBefore = if (candidate.id == beforePhoto.id) {
                                    photos[(nextIdx + 1) % photos.size]
                                } else {
                                    beforePhoto
                                }
                                onSelectCompare(targetBefore.id, candidate.id)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${photos.size} ${physique.selectedPose.label.lowercase()} photos saved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { onRequestDeletePhoto(afterPhoto) }) {
                        Text("Remove Shown", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BodySecondaryTonalButton(
                onClick = onTakePhoto,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Take Photo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            BodySecondaryTonalButton(
                onClick = onPickGallery,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gallery", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun BodyProfileTargetsSummaryRow(
    draft: BodyProfileDraft,
    unitSystem: UnitSystem,
    onClick: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val bmiColor = when (draft.recommendedTargets.bmiCategory) {
        "Normal" -> fitness.hitGreen
        "Underweight", "Overweight" -> fitness.partialAmber
        else -> fitness.overRed
    }

    BodyCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Body Profile & Daily Targets",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "BMI ${draft.recommendedTargets.bmi}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = bmiColor,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bmiColor.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "${UnitConverter.formatWeight(draft.currentWeightKg, unitSystem)} → " +
                        "${UnitConverter.formatWeight(draft.goalWeightKg, unitSystem)} • " +
                        "${draft.effectiveCalories} kcal (${if (draft.useAutoTargets) "Auto" else "Manual"})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Edit body profile and targets",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/* ==================== BODY PROFILE & TARGETS SHEET ==================== */

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BodyProfileTargetsSheet(
    initialDraft: BodyProfileDraft,
    unitSystem: UnitSystem,
    onSave: (BodyProfileDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val weightUnit = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
    val (initFt, initIn) = remember(initialDraft.heightCm) {
        UnitConverter.cmToFeetInches(initialDraft.heightCm)
    }

    var selectedSex by remember(initialDraft) { mutableStateOf(initialDraft.sex) }
    var ageText by remember(initialDraft) { mutableStateOf(initialDraft.age.toString()) }
    var heightCmText by remember(initialDraft) { mutableStateOf(initialDraft.heightCm.roundToInt().toString()) }
    var heightFtText by remember(initialDraft) { mutableStateOf(initFt.toString()) }
    var heightInText by remember(initialDraft) { mutableStateOf(initIn.toString()) }
    var currentWeightText by remember(initialDraft, unitSystem) {
        mutableStateOf(
            String.format(Locale.US, "%.1f", UnitConverter.kgToDisplay(initialDraft.currentWeightKg, unitSystem))
        )
    }
    var goalWeightText by remember(initialDraft, unitSystem) {
        mutableStateOf(
            String.format(Locale.US, "%.1f", UnitConverter.kgToDisplay(initialDraft.goalWeightKg, unitSystem))
        )
    }
    var selectedActivity by remember(initialDraft) { mutableStateOf(initialDraft.activityLevel) }
    var activityExpanded by remember { mutableStateOf(false) }
    var selectedGoal by remember(initialDraft) { mutableStateOf(initialDraft.fitnessGoal) }
    var weeklyTarget by remember(initialDraft) { mutableIntStateOf(initialDraft.weeklyWorkoutTarget.coerceIn(1, 7)) }

    var useAutoTargets by remember(initialDraft) { mutableStateOf(initialDraft.useAutoTargets) }
    var manualCalText by remember(initialDraft) { mutableStateOf(initialDraft.manualCalories.toString()) }
    var manualProteinText by remember(initialDraft) { mutableStateOf(initialDraft.manualProteinG.toString()) }
    var manualCarbsText by remember(initialDraft) { mutableStateOf(initialDraft.manualCarbsG.toString()) }
    var manualFatText by remember(initialDraft) { mutableStateOf(initialDraft.manualFatG.toString()) }
    var manualWaterText by remember(initialDraft, unitSystem) {
        mutableStateOf(
            if (unitSystem == UnitSystem.METRIC) {
                initialDraft.manualWaterMl.toString()
            } else {
                UnitConverter.mlToOz(initialDraft.manualWaterMl).roundToInt().toString()
            }
        )
    }
    var attemptedSave by remember { mutableStateOf(false) }

    val parsedAge = ageText.trim().toIntOrNull()
    val ageError = attemptedSave && (parsedAge == null || parsedAge !in 13..100)

    val parsedHeightCm = if (unitSystem == UnitSystem.METRIC) {
        heightCmText.trim().toDoubleOrNull()
    } else {
        val ft = heightFtText.trim().toIntOrNull()
        val inch = heightInText.trim().toIntOrNull()
        if (ft != null && inch != null && ft in 3..8 && inch in 0..11) {
            UnitConverter.feetInchesToCm(ft, inch)
        } else {
            null
        }
    }
    val heightError = attemptedSave && (parsedHeightCm == null || parsedHeightCm !in 100.0..250.0)

    val parsedCurKg = currentWeightText.trim().toDoubleOrNull()?.let {
        UnitConverter.displayToKg(it, unitSystem)
    }
    val curWeightError = attemptedSave && (parsedCurKg == null || parsedCurKg !in 30.0..300.0)

    val parsedGoalKg = goalWeightText.trim().toDoubleOrNull()?.let {
        UnitConverter.displayToKg(it, unitSystem)
    }
    val goalWeightError = attemptedSave && (parsedGoalKg == null || parsedGoalKg !in 30.0..300.0)

    val parsedManualCal = manualCalText.trim().toIntOrNull()
    val calError = attemptedSave && !useAutoTargets && (parsedManualCal == null || parsedManualCal < 800)

    val parsedManualProt = manualProteinText.trim().toIntOrNull()
    val protError = attemptedSave && !useAutoTargets && (parsedManualProt == null || parsedManualProt < 20)

    val parsedManualCarbs = manualCarbsText.trim().toIntOrNull()
    val carbsError = attemptedSave && !useAutoTargets && (parsedManualCarbs == null || parsedManualCarbs < 20)

    val parsedManualFat = manualFatText.trim().toIntOrNull()
    val fatError = attemptedSave && !useAutoTargets && (parsedManualFat == null || parsedManualFat < 15)

    val parsedManualWaterMl = manualWaterText.trim().toDoubleOrNull()?.let { raw ->
        if (unitSystem == UnitSystem.METRIC) raw.roundToInt() else UnitConverter.ozToMl(raw)
    }
    val waterError = attemptedSave && !useAutoTargets && (parsedManualWaterMl == null || parsedManualWaterMl < 500)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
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
                        text = "Body Profile & Targets",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "BMR ${initialDraft.recommendedTargets.bmr} • TDEE ${initialDraft.recommendedTargets.tdee} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Sex",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Sex.entries.forEach { sex ->
                        BodyFilterPill(
                            label = sex.label,
                            selected = selectedSex == sex,
                            onClick = { selectedSex = sex }
                        )
                    }
                }

                // Max 2-column inputs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Age") },
                        singleLine = true,
                        isError = ageError,
                        supportingText = if (ageError) {
                            { Text("13–100 yrs") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    if (unitSystem == UnitSystem.METRIC) {
                        OutlinedTextField(
                            value = heightCmText,
                            onValueChange = { heightCmText = it },
                            label = { Text("Height (cm)") },
                            singleLine = true,
                            isError = heightError,
                            supportingText = if (heightError) {
                                { Text("100–250 cm") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                if (unitSystem == UnitSystem.IMPERIAL) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = heightFtText,
                            onValueChange = { heightFtText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Height (ft)") },
                            singleLine = true,
                            isError = heightError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightInText,
                            onValueChange = { heightInText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Inches") },
                            singleLine = true,
                            isError = heightError,
                            supportingText = if (heightError) {
                                { Text("Valid ft/in") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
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
                        singleLine = true,
                        isError = curWeightError,
                        supportingText = if (curWeightError) {
                            { Text("Invalid weight") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = goalWeightText,
                        onValueChange = { goalWeightText = it },
                        label = { Text("Goal ($weightUnit)") },
                        singleLine = true,
                        isError = goalWeightError,
                        supportingText = if (goalWeightError) {
                            { Text("Invalid goal") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = activityExpanded,
                    onExpandedChange = { activityExpanded = !activityExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedActivity.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Activity Level") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = activityExpanded,
                        onDismissRequest = { activityExpanded = false }
                    ) {
                        ActivityLevel.entries.forEach { level ->
                            DropdownMenuItem(
                                text = { Text(level.label) },
                                onClick = {
                                    selectedActivity = level
                                    activityExpanded = false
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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FitnessGoal.entries.forEach { goal ->
                        BodyFilterPill(
                            label = goal.label,
                            selected = selectedGoal == goal,
                            onClick = { selectedGoal = goal }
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
                        BodyHeaderIconButton(
                            icon = Icons.Rounded.Remove,
                            contentDescription = "Decrease weekly workout target",
                            onClick = { if (weeklyTarget > 1) weeklyTarget-- }
                        )
                        Text(
                            text = "$weeklyTarget d/wk",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        BodyHeaderIconButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Increase weekly workout target",
                            onClick = { if (weeklyTarget < 7) weeklyTarget++ }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Calculate Daily Targets",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Turn off to override calories, macros & water manually",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = useAutoTargets,
                        onCheckedChange = { useAutoTargets = it }
                    )
                }

                if (!useAutoTargets) {
                    // Max 2 columns per row (fixes 3-column macro cramping)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = manualCalText,
                            onValueChange = { manualCalText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Calories") },
                            singleLine = true,
                            isError = calError,
                            supportingText = if (calError) {
                                { Text("Min 800") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = manualWaterText,
                            onValueChange = { manualWaterText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(if (unitSystem == UnitSystem.METRIC) "Water (ml)" else "Water (oz)") },
                            singleLine = true,
                            isError = waterError,
                            supportingText = if (waterError) {
                                { Text("Min 500ml") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = manualProteinText,
                            onValueChange = { manualProteinText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Protein (g)") },
                            singleLine = true,
                            isError = protError,
                            supportingText = if (protError) {
                                { Text("Min 20g") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = manualCarbsText,
                            onValueChange = { manualCarbsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Carbs (g)") },
                            singleLine = true,
                            isError = carbsError,
                            supportingText = if (carbsError) {
                                { Text("Min 20g") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = manualFatText,
                        onValueChange = { manualFatText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Fat (g)") },
                        singleLine = true,
                        isError = fatError,
                        supportingText = if (fatError) {
                            { Text("Min 15g") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                BodyPrimaryButton(
                    onClick = {
                        attemptedSave = true
                        val validCore = parsedAge != null && parsedAge in 13..100 &&
                            parsedHeightCm != null && parsedHeightCm in 100.0..250.0 &&
                            parsedCurKg != null && parsedCurKg in 30.0..300.0 &&
                            parsedGoalKg != null && parsedGoalKg in 30.0..300.0
                        val validManual = useAutoTargets || (
                            parsedManualCal != null && parsedManualCal >= 800 &&
                                parsedManualProt != null && parsedManualProt >= 20 &&
                                parsedManualCarbs != null && parsedManualCarbs >= 20 &&
                                parsedManualFat != null && parsedManualFat >= 15 &&
                                parsedManualWaterMl != null && parsedManualWaterMl >= 500
                            )
                        if (validCore && validManual &&
                            parsedAge != null && parsedHeightCm != null &&
                            parsedCurKg != null && parsedGoalKg != null
                        ) {
                            onSave(
                                initialDraft.copy(
                                    sex = selectedSex,
                                    age = parsedAge,
                                    heightCm = parsedHeightCm,
                                    currentWeightKg = parsedCurKg,
                                    goalWeightKg = parsedGoalKg,
                                    activityLevel = selectedActivity,
                                    fitnessGoal = selectedGoal,
                                    weeklyWorkoutTarget = weeklyTarget,
                                    useAutoTargets = useAutoTargets,
                                    manualCalories = parsedManualCal ?: initialDraft.manualCalories,
                                    manualProteinG = parsedManualProt ?: initialDraft.manualProteinG,
                                    manualCarbsG = parsedManualCarbs ?: initialDraft.manualCarbsG,
                                    manualFatG = parsedManualFat ?: initialDraft.manualFatG,
                                    manualWaterMl = parsedManualWaterMl ?: initialDraft.manualWaterMl
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Save Changes",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
