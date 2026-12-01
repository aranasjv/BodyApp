package com.improvement.bodyapp.feature.food.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.improvement.bodyapp.core.designsystem.BodyCalorieRing
import com.improvement.bodyapp.core.designsystem.EmptyStatePanel
import com.improvement.bodyapp.core.designsystem.LocalSampledPhoto
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.data.food.PhMealPlanCatalog
import com.improvement.bodyapp.data.food.PlannedPhMeal
import com.improvement.bodyapp.domain.AdaptiveCalorieRecommendation
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.ProteinPacingSummary
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.components.BodyFilterPill
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.components.BodySegmentedControl
import com.improvement.bodyapp.ui.components.HitStatusBadge
import com.improvement.bodyapp.ui.components.MacroProgressBar
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun FoodRoute(
    onNavigateToSettings: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: FoodViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var pendingCaptureUriString by rememberSaveable { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val raw = pendingCaptureUriString
        pendingCaptureUriString = null
        if (success && !raw.isNullOrBlank()) {
            viewModel.onPhotoCaptured(Uri.parse(raw))
        }
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onGalleryPhotoPicked(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshApiKeyStatus()
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is FoodEffect.ShowSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = if (effect.undoMeal != null) "Undo" else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && effect.undoMeal != null) {
                        viewModel.onEvent(FoodUiEvent.UndoDeleteMeal(effect.undoMeal))
                    }
                }
                is FoodEffect.LaunchCamera -> {
                    pendingCaptureUriString = effect.captureUriString
                    try {
                        takePictureLauncher.launch(Uri.parse(effect.captureUriString))
                    } catch (_: ActivityNotFoundException) {
                        pendingCaptureUriString = null
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                "No camera app available. Choose Gallery or Manual Entry."
                            )
                        }
                    }
                }
                FoodEffect.LaunchGallery -> {
                    try {
                        pickGalleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    } catch (_: ActivityNotFoundException) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("No photo picker available on this device.")
                        }
                    }
                }
                FoodEffect.NavigateToSettings -> onNavigateToSettings()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        FoodScreen(
            uiState = uiState,
            onEvent = viewModel::onEvent,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize()
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + BodyTokens.FloatingActionHeight + 16.dp)
                .padding(horizontal = 16.dp)
        )
    }
}

@VisibleForTesting
@Composable
fun FoodScreen(
    uiState: FoodUiState,
    onEvent: (FoodUiEvent) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    when (uiState) {
        FoodUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is FoodUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    icon = Icons.Rounded.WarningAmber,
                    title = "Unable to load nutrition",
                    subtitle = uiState.message,
                    actionLabel = "Retry",
                    onAction = { onEvent(FoodUiEvent.Retry) }
                )
            }
        }

        is FoodUiState.Success -> {
            FoodSuccessContent(
                state = uiState,
                onEvent = onEvent,
                contentPadding = contentPadding,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun FoodSuccessContent(
    state: FoodUiState.Success,
    onEvent: (FoodUiEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var selectedPhDow by remember(state.selectedDateEpochDay) {
        mutableIntStateOf(CalendarUtils.dayOfWeekNumber(state.selectedDateEpochDay))
    }
    var inspectingPhMeal by remember { mutableStateOf<PlannedPhMeal?>(null) }
    var showGrocerySheet by remember { mutableStateOf(false) }

    val bottomInset = contentPadding.calculateBottomPadding()
    val floatingBottomPad = bottomInset + BodyTokens.FloatingChromeGap
    val listBottomClearance = if (state.activeTab == FoodTab.DIARY) {
        floatingBottomPad + BodyTokens.FloatingActionHeight + 22.dp
    } else {
        bottomInset + 20.dp
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = listBottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top header with 36dp < Date > stepper
            item {
                FoodDateHeader(
                    selectedEpochDay = state.selectedDateEpochDay,
                    todayEpochDay = state.todayEpochDay,
                    onSelectDate = { onEvent(FoodUiEvent.SelectDate(it)) }
                )
            }

            // 42dp/36dp Segmented control decoupling Daily Diary from PH Meal Plan
            item {
                BodySegmentedControl(
                    options = listOf("Daily Diary", "PH Meal Plan"),
                    selectedIndex = if (state.activeTab == FoodTab.DIARY) 0 else 1,
                    onSelect = { idx ->
                        onEvent(FoodUiEvent.SelectTab(if (idx == 0) FoodTab.DIARY else FoodTab.PH_PLAN))
                    }
                )
            }

            if (state.activeTab == FoodTab.DIARY) {
                if (!state.hasAiKey) {
                    item {
                        CompactDemoAiStrip(
                            onSetup = { onEvent(FoodUiEvent.OpenSettingsPreservingDraft) }
                        )
                    }
                }

                // Hero Summary BodyCard: BodyCalorieRing + Macro bars + flat inline Protein Pacing strip
                item {
                    DailyNutritionHeroCard(
                        state = state
                    )
                }

                // Collapsible Weekly Adaptive Check-In strip
                item {
                    CollapsibleAdaptiveCheckInStrip(
                        recommendation = state.adaptiveCalorie,
                        unitSystem = state.unitSystem,
                        onApplyTarget = { kcal ->
                            onEvent(FoodUiEvent.ApplyAdaptiveCalorieTarget(kcal))
                        }
                    )
                }

                // Horizontal 32dp Quick Re-Log BodyFilterPills
                if (state.yesterdayHighlight != null || state.favoriteMeals.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "QUICK RE-LOG",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.yesterdayHighlight?.let { yesterday ->
                                    item(key = "yesterday_${yesterday.id}") {
                                        BodyFilterPill(
                                            label = "Yesterday: ${yesterday.title}",
                                            selected = true,
                                            leadingIcon = Icons.Rounded.Replay,
                                            onClick = { onEvent(FoodUiEvent.RelogMeal(yesterday)) }
                                        )
                                    }
                                }
                                items(state.favoriteMeals, key = { "fav_${it.id}" }) { fav ->
                                    BodyFilterPill(
                                        label = "${fav.title} • ${fav.calories} kcal",
                                        selected = false,
                                        leadingIcon = Icons.Rounded.Star,
                                        onClick = { onEvent(FoodUiEvent.RelogMeal(fav)) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "LOGGED MEALS (${state.loggedMeals.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.loggedMeals.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Restaurant,
                            title = "No meals logged for this day",
                            subtitle = "Snap a quick photo for AI macro estimates or add a meal manually.",
                            actionLabel = "AI Food Scan",
                            onAction = { onEvent(FoodUiEvent.RequestCameraCapture) },
                            secondaryActionLabel = "Manual",
                            onSecondaryAction = { onEvent(FoodUiEvent.OpenManualEntry) }
                        )
                    }
                } else {
                    items(state.loggedMeals, key = { it.id }) { meal ->
                        FlatMealLogCard(
                            meal = meal,
                            onToggleFavorite = { onEvent(FoodUiEvent.ToggleFavoriteMeal(meal)) },
                            onEdit = { onEvent(FoodUiEvent.OpenEditMeal(meal)) },
                            onDelete = { onEvent(FoodUiEvent.DeleteMeal(meal)) }
                        )
                    }
                }
            } else {
                // PH Meal Plan tab
                val allDays = PhMealPlanCatalog.allDays()
                val dayPlan = PhMealPlanCatalog.planForDayOfWeek(selectedPhDow)

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(allDays, key = { it.dayOfWeek }) { day ->
                            BodyFilterPill(
                                label = day.shortLabel,
                                selected = day.dayOfWeek == selectedPhDow,
                                onClick = { selectedPhDow = day.dayOfWeek }
                            )
                        }
                    }
                }

                // 2-line responsive target summary + 38dp Grocery button
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${dayPlan.dayLabel} • ${dayPlan.theme}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${dayPlan.totalCalories} / ${state.dailyStatus.calorieTarget} kcal • P ${dayPlan.totalProteinG.roundToInt()}g • C ${dayPlan.totalCarbsG.roundToInt()}g • F ${dayPlan.totalFatG.roundToInt()}g",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2
                                )
                            }
                            BodySecondaryTonalButton(
                                onClick = { showGrocerySheet = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingCart,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Grocery", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Flat BodyCard per PH planned meal with Logged ✓ badge & 38dp buttons
                items(dayPlan.meals, key = { it.id }) { plannedMeal ->
                    val isLogged = plannedMeal.title.trim().lowercase() in state.loggedMealTitlesNormalized
                    PhPlannedMealCard(
                        meal = plannedMeal,
                        isLogged = isLogged,
                        onInspectIngredients = { inspectingPhMeal = plannedMeal },
                        onQuickLog = { onEvent(FoodUiEvent.LogPlannedPhMeal(plannedMeal)) }
                    )
                }
            }
        }

        // Slim floating bottom capture bar on Daily Diary (42dp height, 6dp gap above nav pill, no outer card box)
        if (state.activeTab == FoodTab.DIARY) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = floatingBottomPad),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BodyPrimaryButton(
                    onClick = { onEvent(FoodUiEvent.RequestCameraCapture) },
                    height = BodyTokens.FloatingActionHeight,
                    modifier = Modifier.weight(1.35f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(BodyTokens.ButtonIconSize)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AI Food Scan",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BodySecondaryTonalButton(
                    onClick = { onEvent(FoodUiEvent.RequestGalleryPick) },
                    pillShape = true,
                    modifier = Modifier
                        .weight(0.75f)
                        .height(BodyTokens.FloatingActionHeight)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Gallery",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BodySecondaryTonalButton(
                    onClick = { onEvent(FoodUiEvent.OpenManualEntry) },
                    pillShape = true,
                    modifier = Modifier
                        .weight(0.75f)
                        .height(BodyTokens.FloatingActionHeight)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Manual",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Food Scan / Manual / Edit ModalBottomSheet
    if (state.scanDraft.isOpen) {
        FoodScanSheet(
            draft = state.scanDraft,
            hasApiKey = state.hasAiKey,
            onEvent = onEvent
        )
    }

    // PH Meal Ingredients Sheet
    inspectingPhMeal?.let { meal ->
        val alreadyLogged = meal.title.trim().lowercase() in state.loggedMealTitlesNormalized
        MealIngredientsSheet(
            meal = meal,
            isAlreadyLogged = alreadyLogged,
            onDismiss = { inspectingPhMeal = null },
            onLogMeal = {
                onEvent(FoodUiEvent.LogPlannedPhMeal(meal))
                inspectingPhMeal = null
            }
        )
    }

    // Room-persisted PH Grocery Sheet
    if (showGrocerySheet) {
        DailyGrocerySheet(
            initialDayOfWeek = selectedPhDow,
            checkedKeys = state.checkedGroceryKeys,
            onToggleItem = { key -> onEvent(FoodUiEvent.ToggleGroceryItem(key)) },
            onReset = { onEvent(FoodUiEvent.ResetGroceryChecklist) },
            onDismiss = { showGrocerySheet = false }
        )
    }
}

@Composable
private fun FoodDateHeader(
    selectedEpochDay: Long,
    todayEpochDay: Long,
    onSelectDate: (Long) -> Unit
) {
    val date = LocalDate.ofEpochDay(selectedEpochDay)
    val label = when (selectedEpochDay) {
        todayEpochDay -> "Today, ${date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))}"
        todayEpochDay - 1L -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Nutrition",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
            if (selectedEpochDay != todayEpochDay) {
                BodyFilterPill(
                    label = "Today",
                    selected = true,
                    onClick = { onSelectDate(todayEpochDay) }
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BodyHeaderIconButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "Previous day",
                onClick = { onSelectDate(selectedEpochDay - 1L) }
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            BodyHeaderIconButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = "Next day",
                onClick = { onSelectDate(selectedEpochDay + 1L) }
            )
        }
    }
}

@Composable
private fun CompactDemoAiStrip(onSetup: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "AI Food Scan is in Demo Mode. Add a DeepSeek (deepseek-flash) or Gemini key for real scans.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f)
            )
            BodyFilterPill(
                label = "Setup",
                selected = true,
                onClick = onSetup
            )
        }
    }
}

@Composable
private fun DailyNutritionHeroCard(
    state: FoodUiState.Success
) {
    val fitness = MaterialTheme.fitnessColors
    val status = state.dailyStatus
    val totals = status.totals

    BodyCard {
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
            HitStatusBadge(state = status.state)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BodyCalorieRing(
                consumed = totals.calories,
                target = status.calorieTarget,
                modifier = Modifier.size(132.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MacroProgressBar(
                    label = "Protein",
                    current = totals.proteinG,
                    target = status.proteinTargetG,
                    color = fitness.proteinColor
                )
                MacroProgressBar(
                    label = "Carbs",
                    current = totals.carbsG,
                    target = status.carbsTargetG,
                    color = fitness.carbsColor
                )
                MacroProgressBar(
                    label = "Fat",
                    current = totals.fatG,
                    target = status.fatTargetG,
                    color = fitness.fatColor
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Spacer(modifier = Modifier.height(10.dp))

        // Flat inline Protein Pacing strip (zero nested bordered mini-cards!)
        InlineProteinPacingStrip(pacing = state.proteinPacing)
    }
}

@Composable
private fun InlineProteinPacingStrip(pacing: ProteinPacingSummary) {
    val fitness = MaterialTheme.fitnessColors

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Protein Pacing",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${pacing.totalProteinG.roundToInt()} / ${pacing.targetProteinG}g",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            pacing.slots.forEach { slot ->
                val shortLabel = when (slot.mealType) {
                    MealType.BREAKFAST -> "Bfast"
                    MealType.LUNCH -> "Lunch"
                    MealType.SNACK -> "Snack"
                    MealType.DINNER -> "Dinner"
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${slot.currentG.roundToInt()}g",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (slot.isHit) fitness.hitGreen else MaterialTheme.colorScheme.onSurface
                        )
                        if (slot.isHit) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Target hit",
                                tint = fitness.hitGreen,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Text(
                        text = "/ ${slot.targetG}g",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsibleAdaptiveCheckInStrip(
    recommendation: AdaptiveCalorieRecommendation,
    unitSystem: UnitSystem,
    onApplyTarget: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val fitness = MaterialTheme.fitnessColors
    val paceDisplay = if (unitSystem == UnitSystem.METRIC) {
        recommendation.weeklyWeightPaceKg
    } else {
        recommendation.weeklyWeightPaceKg * 2.20462
    }
    val paceUnit = if (unitSystem == UnitSystem.METRIC) "kg" else "lb"
    val paceText = when {
        abs(paceDisplay) < 0.05 -> "0.0 $paceUnit/wk"
        paceDisplay < 0 -> "-${String.format(Locale.US, "%.2f", abs(paceDisplay))} $paceUnit/wk"
        else -> "+${String.format(Locale.US, "%.2f", paceDisplay)} $paceUnit/wk"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BodyTokens.TonalCornerRadius))
            .clickable { expanded = !expanded }
            .minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Weekly Adaptive Check-In",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = recommendation.headline,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (recommendation.deltaCalories != 0) {
                                fitness.partialAmber
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse check-in" else "Expand check-in",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AdaptiveInlineStat(
                            label = "7d Intake",
                            value = if (recommendation.avg7dIntake > 0) "${recommendation.avg7dIntake} kcal" else "--",
                            modifier = Modifier.weight(1f)
                        )
                        AdaptiveInlineStat(
                            label = "7d Burn",
                            value = "${recommendation.avg7dActiveBurn} kcal",
                            modifier = Modifier.weight(1f)
                        )
                        AdaptiveInlineStat(
                            label = "Pace",
                            value = paceText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = recommendation.guidance,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (recommendation.deltaCalories != 0) {
                        BodyPrimaryButton(
                            onClick = { onApplyTarget(recommendation.recommendedCalories) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Update Target to ${recommendation.recommendedCalories} kcal",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdaptiveInlineStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FlatMealLogCard(
    meal: MealLogModel,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    var menuExpanded by remember { mutableStateOf(false) }

    val timeLabel = Instant.ofEpochMilli(meal.timestampMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))

    val sourceLabel = when (meal.analysisSource) {
        AnalysisSource.GEMINI, AnalysisSource.DEEPSEEK -> "AI Scan"
        AnalysisSource.DEMO -> "Demo"
        AnalysisSource.MANUAL -> "Manual"
    }

    BodyCard(
        onClick = onEdit,
        contentPadding = PaddingValues(12.dp)
    ) {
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
                modifier = Modifier.size(56.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${meal.mealType.label} • $sourceLabel • $timeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${meal.calories} kcal",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "P ${meal.proteinG.roundToInt()}g",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fitness.proteinColor
                    )
                    Text(
                        text = "C ${meal.carbsG.roundToInt()}g",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fitness.carbsColor
                    )
                    Text(
                        text = "F ${meal.fatG.roundToInt()}g",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fitness.fatColor
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BodyHeaderIconButton(
                    icon = if (meal.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (meal.isFavorite) "Remove favorite" else "Favorite meal",
                    onClick = onToggleFavorite,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (meal.isFavorite) fitness.prGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box {
                    BodyHeaderIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "Meal options",
                        onClick = { menuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Meal") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Delete Meal",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhPlannedMealCard(
    meal: PlannedPhMeal,
    isLogged: Boolean,
    onInspectIngredients: () -> Unit,
    onQuickLog: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors

    BodyCard(
        onClick = onInspectIngredients,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${meal.mealType.label} • ${meal.suggestedTime}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (isLogged) {
                        Surface(
                            shape = CircleShape,
                            color = fitness.hitGreen.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Logged",
                                    tint = fitness.hitGreen,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Logged",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = fitness.hitGreen
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "${meal.calories} kcal • ${meal.proteinG.roundToInt()}g P",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = fitness.hitGreen
                )
            }

            Text(
                text = meal.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Ingredients: " + meal.ingredients.joinToString(", ") { "${it.name} (${it.amount})" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BodySecondaryTonalButton(
                    onClick = onInspectIngredients,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ListAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Ingredients (${meal.ingredients.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BodySecondaryTonalButton(
                    onClick = onQuickLog,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(0.9f)
                ) {
                    Icon(
                        imageVector = if (isLogged) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isLogged) "Log Again" else "Log Meal",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
