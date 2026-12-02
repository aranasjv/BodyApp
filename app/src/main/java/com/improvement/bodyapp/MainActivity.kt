package com.improvement.bodyapp

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.improvement.bodyapp.core.security.BiometricLockManager
import com.improvement.bodyapp.data.sensors.StepCounterTracker
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.feature.dashboard.ui.DashboardRoute
import com.improvement.bodyapp.feature.food.ui.FoodRoute
import com.improvement.bodyapp.feature.food.ui.FoodUiEvent
import com.improvement.bodyapp.feature.food.ui.FoodViewModel
import com.improvement.bodyapp.feature.progress.data.ActivityRepository
import com.improvement.bodyapp.feature.progress.ui.ProgressRoute
import com.improvement.bodyapp.feature.progress.ui.ProgressTab
import com.improvement.bodyapp.feature.progress.ui.ProgressUiEvent
import com.improvement.bodyapp.feature.progress.ui.ProgressViewModel
import com.improvement.bodyapp.feature.security.ui.AppLockScreen
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.settings.ui.SettingsRoute
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import com.improvement.bodyapp.feature.workouts.ui.ActiveWorkoutRoute
import com.improvement.bodyapp.feature.workouts.ui.ActiveWorkoutSessionUi
import com.improvement.bodyapp.feature.workouts.ui.ActiveWorkoutUiEvent
import com.improvement.bodyapp.feature.workouts.ui.ActiveWorkoutUiState
import com.improvement.bodyapp.feature.workouts.ui.ActiveWorkoutViewModel
import com.improvement.bodyapp.feature.workouts.ui.RestTimerState
import com.improvement.bodyapp.feature.workouts.ui.WorkoutsRoute
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.theme.BodyAppTheme
import com.improvement.bodyapp.ui.theme.BodyTokens
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class AppShellViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val activityRepository: ActivityRepository,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsRepository.settingsFlow
        .map { it.themeMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.LIGHT
        )

    val isAppLockEnabled: StateFlow<Boolean> = settingsRepository.settingsFlow
        .map { it.appLockEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _lockErrorMessage = MutableStateFlow<String?>(null)
    val lockErrorMessage: StateFlow<String?> = _lockErrorMessage.asStateFlow()

    private var backgroundedAtMillis: Long? = null

    init {
        viewModelScope.launch {
            val initial = settingsRepository.settingsFlow.first()
            _isLocked.value = initial.appLockEnabled
            _isSettingsLoaded.value = true
        }
    }

    fun onAppBackgrounded(nowMillis: Long = System.currentTimeMillis()) {
        if (isAppLockEnabled.value) {
            backgroundedAtMillis = nowMillis
        } else {
            backgroundedAtMillis = null
        }
    }

    fun onAppForegrounded(nowMillis: Long = System.currentTimeMillis()) {
        val bgAt = backgroundedAtMillis
        backgroundedAtMillis = null
        if (!isAppLockEnabled.value) {
            _isLocked.value = false
            return
        }
        if (bgAt != null && nowMillis - bgAt >= LOCK_GRACE_PERIOD_MS) {
            _lockErrorMessage.value = null
            _isLocked.value = true
        }
    }

    fun onUnlockSucceeded() {
        backgroundedAtMillis = null
        _lockErrorMessage.value = null
        _isLocked.value = false
    }

    fun onUnlockError(message: String) {
        _lockErrorMessage.value = message
    }

    fun onHardwareStepsChanged(totalSinceBoot: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                activityRepository.recordHardwareStepTotal(
                    epochDay = CalendarUtils.todayEpochDay(),
                    sensorTotal = totalSinceBoot
                )
            }
        }
    }

    suspend fun findWorkoutDayById(dayId: Long): WorkoutDayWithExercises? = withContext(Dispatchers.IO) {
        runCatching {
            workoutRepository.observePlansWithDays()
                .first()
                .asSequence()
                .flatMap { it.days.asSequence() }
                .firstOrNull { it.day.id == dayId }
        }.getOrNull()
    }

    companion object {
        const val LOCK_GRACE_PERIOD_MS = 30_000L
    }
}

enum class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    TODAY("today", "Today", Icons.Rounded.Today),
    WORKOUTS("workouts", "Workouts", Icons.Rounded.FitnessCenter),
    FOOD("food", "Food", Icons.Rounded.Restaurant),
    PROGRESS("progress", "Progress", Icons.Rounded.Insights)
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val shellViewModel: AppShellViewModel = hiltViewModel()
            val themeMode by shellViewModel.themeMode.collectAsState()
            val isSettingsLoaded by shellViewModel.isSettingsLoaded.collectAsState()
            val isAppLockEnabled by shellViewModel.isAppLockEnabled.collectAsState()
            val isLocked by shellViewModel.isLocked.collectAsState()
            val lockErrorMessage by shellViewModel.lockErrorMessage.collectAsState()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> shellViewModel.onAppBackgrounded()
                        Lifecycle.Event.ON_START -> shellViewModel.onAppForegrounded()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(isAppLockEnabled) {
                if (isAppLockEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(themeMode) {
                if (themeMode == ThemeMode.DARK) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        )
                    )
                }
            }

            val triggerUnlockPrompt = remember(shellViewModel) {
                {
                    BiometricLockManager.authenticate(
                        activity = this@MainActivity,
                        title = "Unlock BodyApp",
                        subtitle = "Verify with fingerprint, face, or device PIN",
                        onSuccess = { shellViewModel.onUnlockSucceeded() },
                        onError = { message -> shellViewModel.onUnlockError(message) }
                    )
                }
            }

            var hasUnlockedThisSession by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(isSettingsLoaded, isLocked) {
                if (isSettingsLoaded && !isLocked) {
                    hasUnlockedThisSession = true
                }
                if (isSettingsLoaded && isLocked) {
                    triggerUnlockPrompt()
                }
            }

            BodyAppTheme(themeMode = themeMode) {
                if (!isSettingsLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!isLocked || hasUnlockedThisSession) {
                            BodyAppShell(
                                themeMode = themeMode,
                                shellViewModel = shellViewModel
                            )
                        }
                        if (isLocked) {
                            BackHandler {
                                moveTaskToBack(true)
                            }
                            AppLockScreen(
                                errorMessage = lockErrorMessage,
                                onUnlockClick = triggerUnlockPrompt
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BodyAppShell(
    themeMode: ThemeMode,
    shellViewModel: AppShellViewModel = hiltViewModel(),
    activeWorkoutViewModel: ActiveWorkoutViewModel = hiltViewModel(),
    foodViewModel: FoodViewModel = hiltViewModel(),
    progressViewModel: ProgressViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.TODAY.route
    val currentDestination = AppDestination.entries.firstOrNull { it.route == currentRoute }
        ?: AppDestination.TODAY

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var pendingFoodLaunchAction by rememberSaveable { mutableStateOf<String?>(null) }

    // Foreground hardware step counter syncing into ActivityRepository on Dispatchers.IO
    val stepTracker = remember(context) { StepCounterTracker(context) }
    val hasStepSensor = remember(stepTracker) { stepTracker.hasStepSensor }
    var hasActivityPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isStepAutoTracking by remember { mutableStateOf(false) }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasActivityPermission = granted
    }

    DisposableEffect(hasStepSensor, hasActivityPermission) {
        if (hasStepSensor && hasActivityPermission) {
            isStepAutoTracking = stepTracker.start { totalSinceBoot ->
                shellViewModel.onHardwareStepsChanged(totalSinceBoot)
            }
        } else {
            isStepAutoTracking = false
        }
        onDispose {
            stepTracker.stop()
            isStepAutoTracking = false
        }
    }

    val activeWorkoutUiState by activeWorkoutViewModel.uiState.collectAsState()
    val restTimerState by activeWorkoutViewModel.restTimerState.collectAsState()
    val activeWorkout = activeWorkoutUiState as? ActiveWorkoutUiState.Active
    val showFullScreenWorkout = activeWorkout != null && !activeWorkout.isMinimized
    val showMinimizedBanner = activeWorkout != null && activeWorkout.isMinimized

    fun navigateToTab(destination: AppDestination) {
        if (navController.currentDestination?.route == destination.route) return
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun startWorkoutForDate(dayId: Long?, epochDay: Long) {
        coroutineScope.launch {
            val day = dayId?.let { shellViewModel.findWorkoutDayById(it) }
            if (day != null) {
                activeWorkoutViewModel.startWorkoutFromDay(day, targetDateEpochDay = epochDay)
            } else {
                activeWorkoutViewModel.startQuickEmptyWorkout(targetDateEpochDay = epochDay)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                if (!showFullScreenWorkout) {
                    SnackbarHost(hostState = snackbarHostState)
                }
            },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedVisibility(
                        visible = showMinimizedBanner,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                    ) {
                        if (activeWorkout != null) {
                            MinimizedWorkoutBanner(
                                session = activeWorkout.session,
                                restTimer = restTimerState,
                                onResume = {
                                    activeWorkoutViewModel.onEvent(ActiveWorkoutUiEvent.Resume)
                                }
                            )
                        }
                    }

                    ModernBottomNavBar(
                        currentDestination = currentDestination,
                        themeMode = themeMode,
                        onSelectDestination = { navigateToTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                NavHost(
                    navController = navController,
                    startDestination = AppDestination.TODAY.route,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                ) {
                    composable(AppDestination.TODAY.route) {
                        DashboardRoute(
                            onStartScheduledWorkout = { dayId ->
                                startWorkoutForDate(dayId, CalendarUtils.todayEpochDay())
                            },
                            onStartQuickWorkout = {
                                activeWorkoutViewModel.startQuickEmptyWorkout(CalendarUtils.todayEpochDay())
                            },
                            onOpenWorkoutsTab = { navigateToTab(AppDestination.WORKOUTS) },
                            onOpenAiMealScan = {
                                foodViewModel.onEvent(FoodUiEvent.SelectDate(CalendarUtils.todayEpochDay()))
                                pendingFoodLaunchAction = "CAMERA"
                                navigateToTab(AppDestination.FOOD)
                            },
                            onOpenManualMeal = {
                                foodViewModel.onEvent(FoodUiEvent.SelectDate(CalendarUtils.todayEpochDay()))
                                navigateToTab(AppDestination.FOOD)
                                foodViewModel.onEvent(FoodUiEvent.OpenManualEntry)
                            },
                            onOpenSettings = { showSettingsSheet = true },
                            onOpenFoodTab = {
                                foodViewModel.onEvent(FoodUiEvent.SelectDate(CalendarUtils.todayEpochDay()))
                                navigateToTab(AppDestination.FOOD)
                            },
                            onOpenProgressTab = { sectionIndex, epochDay ->
                                val targetTab = when (sectionIndex) {
                                    1 -> ProgressTab.ACTIVITY
                                    2 -> ProgressTab.PHYSIQUE
                                    else -> ProgressTab.CALENDAR
                                }
                                progressViewModel.selectInitialTab(targetTab)
                                if (epochDay != null) {
                                    progressViewModel.onEvent(ProgressUiEvent.SelectCalendarDate(epochDay))
                                }
                                navigateToTab(AppDestination.PROGRESS)
                            },
                            onOpenRecoveryCheckIn = {
                                progressViewModel.selectInitialTab(ProgressTab.PHYSIQUE)
                                navigateToTab(AppDestination.PROGRESS)
                            },
                            onShowSnackbar = { msg ->
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            contentPadding = innerPadding,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    composable(AppDestination.WORKOUTS.route) {
                        WorkoutsRoute(
                            onStartWorkoutFromDay = { day ->
                                activeWorkoutViewModel.startWorkoutFromDay(day, CalendarUtils.todayEpochDay())
                            },
                            onStartQuickWorkout = {
                                activeWorkoutViewModel.startQuickEmptyWorkout(CalendarUtils.todayEpochDay())
                            },
                            onResumeActiveWorkout = {
                                activeWorkoutViewModel.onEvent(ActiveWorkoutUiEvent.Resume)
                            },
                            contentPadding = innerPadding,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    composable(AppDestination.FOOD.route) {
                        FoodRoute(
                            onNavigateToSettings = { showSettingsSheet = true },
                            contentPadding = innerPadding,
                            modifier = Modifier.fillMaxSize(),
                            viewModel = foodViewModel
                        )
                        LaunchedEffect(pendingFoodLaunchAction) {
                            when (pendingFoodLaunchAction) {
                                "CAMERA" -> {
                                    pendingFoodLaunchAction = null
                                    foodViewModel.onEvent(FoodUiEvent.RequestCameraCapture)
                                }
                                "GALLERY" -> {
                                    pendingFoodLaunchAction = null
                                    foodViewModel.onEvent(FoodUiEvent.RequestGalleryPick)
                                }
                            }
                        }
                    }

                    composable(AppDestination.PROGRESS.route) {
                        ProgressRoute(
                            contentPadding = innerPadding,
                            hasStepSensor = hasStepSensor,
                            isStepAutoTracking = isStepAutoTracking,
                            canRequestStepPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                !hasActivityPermission,
                            onRequestStepPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                }
                            },
                            onStartWorkoutForDate = { epochDay, dayId ->
                                startWorkoutForDate(dayId, epochDay)
                            },
                            onScanMealForDate = { epochDay ->
                                foodViewModel.onEvent(FoodUiEvent.SelectDate(epochDay))
                                pendingFoodLaunchAction = "CAMERA"
                                navigateToTab(AppDestination.FOOD)
                            },
                            onPickMealGalleryForDate = { epochDay ->
                                foodViewModel.onEvent(FoodUiEvent.SelectDate(epochDay))
                                pendingFoodLaunchAction = "GALLERY"
                                navigateToTab(AppDestination.FOOD)
                            },
                            onManualMealForDate = { epochDay ->
                                foodViewModel.onEvent(FoodUiEvent.SelectDate(epochDay))
                                navigateToTab(AppDestination.FOOD)
                                foodViewModel.onEvent(FoodUiEvent.OpenManualEntry)
                            },
                            onOpenSettings = { showSettingsSheet = true },
                            snackbarHostState = snackbarHostState,
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                            viewModel = progressViewModel
                        )
                    }
                }
            }
        }

        // Full-screen Active Workout overlay
        AnimatedVisibility(
            visible = showFullScreenWorkout,
            enter = slideInVertically(initialOffsetY = { it / 5 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 5 }) + fadeOut()
        ) {
            if (activeWorkout != null) {
                BackHandler {
                    activeWorkoutViewModel.onEvent(ActiveWorkoutUiEvent.Minimize)
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ActiveWorkoutRoute(
                        onFinishedOrDiscarded = { message ->
                            if (!message.isNullOrBlank()) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        viewModel = activeWorkoutViewModel
                    )
                }
            }
        }

        // Direct Settings ModalBottomSheet (preserves active tab & FoodScanSheet drafts)
        if (showSettingsSheet) {
            SettingsRoute(
                onDismiss = {
                    showSettingsSheet = false
                    foodViewModel.refreshApiKeyStatus()
                },
                onShowSnackbar = { msg ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                }
            )
        }
    }
}

@Composable
private fun ModernBottomNavBar(
    currentDestination: AppDestination,
    themeMode: ThemeMode,
    onSelectDestination: (AppDestination) -> Unit
) {
    val activeBg = when (themeMode) {
        ThemeMode.PINK -> MaterialTheme.colorScheme.primaryContainer
        ThemeMode.DARK -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        ThemeMode.LIGHT -> MaterialTheme.colorScheme.primaryContainer
    }
    val activeTint = MaterialTheme.colorScheme.primary
    val inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppDestination.entries.forEach { destination ->
                    val selected = destination == currentDestination
                    val indicatorFg = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        inactiveTint
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = BodyTokens.MinTouchTarget)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Tab) { onSelectDestination(destination) }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(BodyTokens.NavIndicatorWidth)
                                .height(BodyTokens.NavIndicatorHeight)
                                .clip(CircleShape)
                                .background(if (selected) activeBg else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label,
                                tint = indicatorFg,
                                modifier = Modifier.size(BodyTokens.NavIconSize)
                            )
                        }
                        Text(
                            text = destination.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = BodyTokens.NavLabelSize
                            ),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) activeTint else inactiveTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimizedWorkoutBanner(
    session: ActiveWorkoutSessionUi,
    restTimer: RestTimerState,
    onResume: () -> Unit
) {
    val subtitle = buildString {
        append(session.title)
        if (session.totalSetCount > 0) {
            append(" • ${session.completedSetCount}/${session.totalSetCount} sets")
        }
        if (restTimer.isRunning && restTimer.remainingSeconds > 0) {
            val mins = restTimer.remainingSeconds / 60
            val secs = restTimer.remainingSeconds % 60
            append(" • Rest $mins:${secs.toString().padStart(2, '0')}")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onResume),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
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
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Workout in Progress",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                BodyPrimaryButton(
                    onClick = onResume,
                    height = BodyTokens.SecondaryButtonHeight
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(BodyTokens.ButtonIconSize)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Resume",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
