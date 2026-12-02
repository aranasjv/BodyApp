package com.improvement.bodyapp.feature.settings.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.improvement.bodyapp.core.designsystem.EmptyStatePanel
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.core.network.DeepSeekCoachClient
import com.improvement.bodyapp.core.network.GeminiVisionClient
import com.improvement.bodyapp.core.security.BiometricAvailability
import com.improvement.bodyapp.core.security.BiometricLockManager
import com.improvement.bodyapp.core.security.BiometricLockManager.findFragmentActivity
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.ui.components.BodyFilterPill
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.components.BodySegmentedControl
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRoute(
    onDismiss: () -> Unit,
    onShowSnackbar: (String) -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(SettingsUiEvent.ExportBackup(uri.toString()))
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(SettingsUiEvent.RestoreBackup(uri.toString()))
        }
    }

    val statusMessage = (uiState as? SettingsUiState.Success)?.data?.statusMessage
    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            onShowSnackbar(statusMessage)
            viewModel.onEvent(SettingsUiEvent.ClearMessage)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        SettingsSheetContent(
            uiState = uiState,
            onEvent = { event ->
                if (event is SettingsUiEvent.ToggleAppLock && event.enabled) {
                    val activity = context.findFragmentActivity()
                    when {
                        activity == null -> {
                            onShowSnackbar("Unable to verify device credentials from this screen.")
                        }
                        BiometricLockManager.checkAvailability(context) != BiometricAvailability.AVAILABLE -> {
                            onShowSnackbar("Set up a fingerprint, face unlock, or screen PIN in Android Settings first.")
                        }
                        else -> {
                            BiometricLockManager.authenticate(
                                activity = activity,
                                title = "Enable BodyApp Lock",
                                subtitle = "Confirm your fingerprint, face, or device PIN",
                                onSuccess = {
                                    viewModel.onEvent(SettingsUiEvent.ToggleAppLock(true))
                                },
                                onError = { message ->
                                    onShowSnackbar(message)
                                }
                            )
                        }
                    }
                } else {
                    viewModel.onEvent(event)
                }
            },
            onRequestExportBackup = {
                exportLauncher.launch("bodyapp_backup.json")
            },
            onRequestRestoreBackup = {
                restoreLauncher.launch(arrayOf("application/json", "text/plain"))
            },
            onDismiss = onDismiss
        )
    }
}

@VisibleForTesting
@Composable
fun SettingsSheetContent(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    onRequestExportBackup: () -> Unit,
    onRequestRestoreBackup: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Sticky Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            BodyHeaderIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close Settings",
                onClick = onDismiss
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (uiState) {
            SettingsUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is SettingsUiState.Error -> {
                Box(modifier = Modifier.padding(20.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.ErrorOutline,
                        title = "Unable to load settings",
                        subtitle = uiState.message,
                        actionLabel = "Retry",
                        onAction = { onEvent(SettingsUiEvent.Retry) }
                    )
                }
            }

            is SettingsUiState.Success -> {
                val data = uiState.data
                var showGeminiKey by rememberSaveable { mutableStateOf(false) }
                var showDeepseekKey by rememberSaveable { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // 1. Appearance & Units
                    SettingsSectionBlock(title = "Appearance & Units") {
                        BodySegmentedControl(
                            options = ThemeMode.entries.map { it.label },
                            selectedIndex = ThemeMode.entries.indexOf(data.themeMode).coerceAtLeast(0),
                            onSelect = { idx ->
                                onEvent(SettingsUiEvent.SelectTheme(ThemeMode.entries[idx]))
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        BodySegmentedControl(
                            options = listOf("Metric (kg, cm)", "Imperial (lbs, in)"),
                            selectedIndex = if (data.unitSystem == UnitSystem.METRIC) 0 else 1,
                            onSelect = { idx ->
                                val unit = if (idx == 0) UnitSystem.METRIC else UnitSystem.IMPERIAL
                                onEvent(SettingsUiEvent.SelectUnitSystem(unit))
                            }
                        )
                    }

                    // 2. Profile Slot Switcher (Isolated per profileId)
                    SettingsSectionBlock(
                        title = "Active Profile",
                        subtitle = "Each profile keeps its own workouts, meals, steps, weigh-ins & private progress photos."
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(items = data.savedProfiles, key = { it.slotId }) { slot ->
                                BodyFilterPill(
                                    label = slot.displayName,
                                    selected = slot.slotId == data.activeProfileSlotId,
                                    onClick = { onEvent(SettingsUiEvent.SwitchProfileSlot(slot.slotId)) },
                                    leadingIcon = Icons.Rounded.Person
                                )
                            }
                        }
                    }

                    // 3. AI Provider & Encrypted Keys
                    SettingsSectionBlock(
                        title = "AI Vision & Workout Coach",
                        subtitle = "API keys are encrypted in Android Keystore and excluded from cloud backups."
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(items = AiProvider.entries, key = { it.name }) { provider ->
                                val shortLabel = when (provider) {
                                    AiProvider.HYBRID -> "Hybrid (Recommended)"
                                    AiProvider.GEMINI -> "Gemini Only"
                                    AiProvider.DEEPSEEK -> "DeepSeek Only"
                                }
                                BodyFilterPill(
                                    label = shortLabel,
                                    selected = provider == data.aiProvider,
                                    onClick = { onEvent(SettingsUiEvent.SelectAiProvider(provider)) },
                                    leadingIcon = Icons.Rounded.AutoAwesome
                                )
                            }
                        }

                        if (data.aiProvider == AiProvider.GEMINI || data.aiProvider == AiProvider.HYBRID) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Gemini Vision Key (Food Photo Scan)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = data.geminiApiKeyInput,
                                onValueChange = { onEvent(SettingsUiEvent.UpdateGeminiKeyInput(it)) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Gemini API Key") },
                                placeholder = { Text("AIza...") },
                                visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                                        Icon(
                                            imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showGeminiKey) "Hide key" else "Show key"
                                        )
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(GeminiVisionClient.SUPPORTED_MODELS) { model ->
                                    BodyFilterPill(
                                        label = model,
                                        selected = data.geminiModel == model,
                                        onClick = { onEvent(SettingsUiEvent.SelectGeminiModel(model)) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            BodySecondaryTonalButton(
                                onClick = { onEvent(SettingsUiEvent.SaveGeminiKey) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Gemini Key", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (data.aiProvider == AiProvider.DEEPSEEK || data.aiProvider == AiProvider.HYBRID) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "DeepSeek API Key (deepseek-flash Vision & Workout Coach)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = data.deepseekApiKeyInput,
                                onValueChange = { onEvent(SettingsUiEvent.UpdateDeepseekKeyInput(it)) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("DeepSeek API Key") },
                                placeholder = { Text("sk-...") },
                                visualTransformation = if (showDeepseekKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showDeepseekKey = !showDeepseekKey }) {
                                        Icon(
                                            imageVector = if (showDeepseekKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showDeepseekKey) "Hide key" else "Show key"
                                        )
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(DeepSeekCoachClient.SUPPORTED_MODELS) { model ->
                                    BodyFilterPill(
                                        label = model,
                                        selected = data.deepseekModel == model,
                                        onClick = { onEvent(SettingsUiEvent.SelectDeepseekModel(model)) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            BodySecondaryTonalButton(
                                onClick = { onEvent(SettingsUiEvent.SaveDeepseekKey) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save DeepSeek Key", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        BodySecondaryTonalButton(
                            onClick = { onEvent(SettingsUiEvent.TestAiConnection) },
                            enabled = !data.isTestingConnection,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (data.isTestingConnection) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Testing Connection...")
                            } else {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test AI Connection", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (!data.connectionTestMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val fitness = MaterialTheme.fitnessColors
                            val tint = when (data.connectionTestSuccess) {
                                true -> fitness.hitGreen
                                false -> fitness.overRed
                                null -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Text(
                                text = data.connectionTestMessage,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tint
                            )
                        }
                    }

                    // 4. Privacy & Security
                    SettingsSectionBlock(
                        title = "Privacy & Security",
                        subtitle = "Protect workouts, meals, and private progress photos."
                    ) {
                        NudgeToggleRow(
                            label = "Biometric / PIN Lock",
                            subtitle = "Require fingerprint, face unlock, or device PIN to open BodyApp and hide app switcher previews",
                            checked = data.appLockEnabled,
                            onCheckedChange = { onEvent(SettingsUiEvent.ToggleAppLock(it)) }
                        )
                    }

                    // 5. Smart Nudges
                    SettingsSectionBlock(title = "Daily Nudges") {
                        NudgeToggleRow(
                            label = "Dinner Protein Alert",
                            subtitle = "Notify after 5 PM when ≥30g protein remains",
                            checked = data.nudgeSettings.dinnerProteinAlert,
                            onCheckedChange = { onEvent(SettingsUiEvent.ToggleDinnerProteinAlert(it)) }
                        )
                        NudgeToggleRow(
                            label = "Evening Step Nudge",
                            subtitle = "Gentle reminder after 6 PM if below daily step goal",
                            checked = data.nudgeSettings.eveningStepNudge,
                            onCheckedChange = { onEvent(SettingsUiEvent.ToggleEveningStepNudge(it)) }
                        )
                        NudgeToggleRow(
                            label = "Hydration Pace Check",
                            subtitle = "Reminder after 1 PM if water intake is under 50%",
                            checked = data.nudgeSettings.hydrationPaceCheck,
                            onCheckedChange = { onEvent(SettingsUiEvent.ToggleHydrationPaceCheck(it)) }
                        )
                    }

                    // 5. Full Local JSON Backup & Restore
                    SettingsSectionBlock(
                        title = "Local Backup & Restore",
                        subtitle = "Includes workout plans, logged sessions, meals, weigh-ins, steps, measurements & recovery."
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BodySecondaryTonalButton(
                                onClick = onRequestExportBackup,
                                enabled = !data.isBackupBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export JSON", fontWeight = FontWeight.SemiBold)
                            }
                            BodySecondaryTonalButton(
                                onClick = onRequestRestoreBackup,
                                enabled = !data.isBackupBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore JSON", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Sticky Done Footer
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            BodyPrimaryButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Done", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingsSectionBlock(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun NudgeToggleRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
