package com.improvement.bodyapp

import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.improvement.bodyapp.domain.ActiveWorkoutState
import com.improvement.bodyapp.ui.BodyAppViewModel
import com.improvement.bodyapp.ui.body.BodyScreen
import com.improvement.bodyapp.ui.calendar.CalendarScreen
import com.improvement.bodyapp.ui.dashboard.DashboardScreen
import com.improvement.bodyapp.ui.food.FoodScanSheet
import com.improvement.bodyapp.ui.food.FoodScreen
import com.improvement.bodyapp.ui.theme.BodyAppTheme
import com.improvement.bodyapp.ui.theme.FitnessColors
import com.improvement.bodyapp.ui.workout.ActiveWorkoutScreen
import com.improvement.bodyapp.ui.workout.WorkoutsScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BodyAppTheme {
                BodyAppShell()
            }
        }
    }
}

enum class AppDestinations(
    val label: String,
    val icon: ImageVector,
) {
    TODAY("Today", Icons.Rounded.Today),
    WORKOUTS("Workouts", Icons.Rounded.FitnessCenter),
    CALENDAR("Calendar", Icons.Rounded.CalendarMonth),
    FOOD("Food", Icons.Rounded.Restaurant),
    BODY("Body", Icons.Rounded.MonitorWeight),
}

@Composable
fun BodyAppShell(
    viewModel: BodyAppViewModel = viewModel(factory = BodyAppViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.TODAY) }
    var isWorkoutMinimized by rememberSaveable { mutableStateOf(false) }

    val activeWorkout = uiState.activeWorkout
    LaunchedEffect(activeWorkout?.startedAtMillis) {
        if (activeWorkout != null) {
            isWorkoutMinimized = false
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    var pendingCaptureUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingFoodDateEpochDay by rememberSaveable { mutableLongStateOf(uiState.todayEpochDay) }
    var calendarMealChoiceEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }

    val pickVisualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onGalleryPhotoPicked(uri, pendingFoodDateEpochDay)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCaptureUriString?.let(Uri::parse)
        pendingCaptureUriString = null
        if (success && capturedUri != null) {
            viewModel.onPhotoCaptured(capturedUri, pendingFoodDateEpochDay)
        }
    }

    fun launchGallery(targetDateEpochDay: Long) {
        pendingFoodDateEpochDay = targetDateEpochDay
        pickVisualMediaLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun launchCamera(targetDateEpochDay: Long) {
        pendingFoodDateEpochDay = targetDateEpochDay
        val captureUri = viewModel.createCameraCaptureUri()
        pendingCaptureUriString = captureUri.toString()
        try {
            takePictureLauncher.launch(captureUri)
        } catch (_: ActivityNotFoundException) {
            pendingCaptureUriString = null
            coroutineScope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "No camera app found on this device.",
                    actionLabel = "Gallery"
                )
                if (result == SnackbarResult.ActionPerformed) {
                    launchGallery(targetDateEpochDay)
                }
            }
        }
    }

    val showFullScreenWorkout = activeWorkout != null && !isWorkoutMinimized

    Box(modifier = Modifier.fillMaxSize()) {
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                AppDestinations.entries.forEach { destination ->
                    item(
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label
                            )
                        },
                        label = {
                            Text(
                                text = destination.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = destination == currentDestination,
                        onClick = { currentDestination = destination }
                    )
                }
            }
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = {
                    if (!showFullScreenWorkout) {
                        SnackbarHost(hostState = snackbarHostState)
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (activeWorkout != null && isWorkoutMinimized) {
                        MinimizedWorkoutBanner(
                            activeWorkout = activeWorkout,
                            onResume = { isWorkoutMinimized = false }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when (currentDestination) {
                            AppDestinations.TODAY -> DashboardScreen(
                                uiState = uiState,
                                onStartWorkout = { day ->
                                    viewModel.startWorkoutFromDay(day, uiState.todayEpochDay)
                                },
                                onQuickWorkout = {
                                    viewModel.startQuickEmptyWorkout(
                                        targetDateEpochDay = uiState.todayEpochDay
                                    )
                                },
                                onSnapFood = {
                                    launchCamera(uiState.todayEpochDay)
                                },
                                onManualMeal = {
                                    viewModel.openManualMealEntry(uiState.todayEpochDay)
                                },
                                onAddWater = { deltaMl ->
                                    viewModel.addWaterMl(deltaMl)
                                },
                                onOpenBodySettings = {
                                    currentDestination = AppDestinations.BODY
                                },
                                onOpenFoodTab = {
                                    viewModel.selectFoodDate(uiState.todayEpochDay)
                                    currentDestination = AppDestinations.FOOD
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            AppDestinations.WORKOUTS -> WorkoutsScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxSize()
                            )

                            AppDestinations.CALENDAR -> CalendarScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenFoodScanForDate = { epochDay ->
                                    calendarMealChoiceEpochDay = epochDay
                                },
                                onStartWorkoutForDate = { epochDay ->
                                    val scheduled = uiState.todaysScheduledDay
                                    if (scheduled != null) {
                                        viewModel.startWorkoutFromDay(scheduled, epochDay)
                                    } else {
                                        viewModel.startQuickEmptyWorkout(targetDateEpochDay = epochDay)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            AppDestinations.FOOD -> FoodScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onNavigateToSettings = {
                                    currentDestination = AppDestinations.BODY
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            AppDestinations.BODY -> BodyScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showFullScreenWorkout,
            enter = slideInVertically(initialOffsetY = { it / 5 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 5 }) + fadeOut()
        ) {
            if (activeWorkout != null) {
                BackHandler {
                    isWorkoutMinimized = true
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        ActiveWorkoutScreen(
                            activeWorkout = activeWorkout,
                            unitSystem = uiState.unitSystem,
                            viewModel = viewModel,
                            onMinimize = { isWorkoutMinimized = true },
                            modifier = Modifier.fillMaxSize()
                        )
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                        )
                    }
                }
            }
        }

        if (uiState.foodScanState.isOpen) {
            FoodScanSheet(
                scanState = uiState.foodScanState,
                hasApiKey = uiState.hasGeminiApiKey,
                viewModel = viewModel,
                onOpenSettings = {
                    viewModel.dismissFoodScanSheet()
                    currentDestination = AppDestinations.BODY
                }
            )
        }

        val choiceDate = calendarMealChoiceEpochDay
        if (choiceDate != null) {
            CalendarMealEntryChoiceDialog(
                onDismiss = { calendarMealChoiceEpochDay = null },
                onCamera = {
                    calendarMealChoiceEpochDay = null
                    launchCamera(choiceDate)
                },
                onGallery = {
                    calendarMealChoiceEpochDay = null
                    launchGallery(choiceDate)
                },
                onManual = {
                    calendarMealChoiceEpochDay = null
                    viewModel.openManualMealEntry(choiceDate)
                }
            )
        }
    }
}

@Composable
private fun MinimizedWorkoutBanner(
    activeWorkout: ActiveWorkoutState,
    onResume: () -> Unit
) {
    val completedSets = activeWorkout.exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }
    val totalSets = activeWorkout.exercises.sumOf { it.sets.size }
    val subtitle = buildString {
        append(activeWorkout.title)
        if (totalSets > 0) {
            append(" • $completedSets/$totalSets sets")
        }
        if (activeWorkout.isRestRunning && activeWorkout.restRemainingSeconds > 0) {
            val mins = activeWorkout.restRemainingSeconds / 60
            val secs = activeWorkout.restRemainingSeconds % 60
            append(" • Rest ${mins}:${secs.toString().padStart(2, '0')}")
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable(onClick = onResume),
        shape = RoundedCornerShape(14.dp),
        color = FitnessColors.WorkoutBlue.copy(alpha = 0.14f),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    tint = FitnessColors.WorkoutBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Workout in Progress",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = FitnessColors.WorkoutBlue
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(onClick = onResume) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Resume")
            }
        }
    }
}

@Composable
private fun CalendarMealEntryChoiceDialog(
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onManual: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Log Meal",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Scan a food photo with Gemini AI or enter nutrition details manually.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onCamera,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Take Food Photo")
                }
                OutlinedButton(
                    onClick = onGallery,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose from Gallery")
                }
                OutlinedButton(
                    onClick = onManual,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Manual Entry")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
