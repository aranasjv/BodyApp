package com.improvement.bodyapp.feature.settings.ui

import androidx.compose.runtime.Immutable
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.domain.PhysiqueNudgeSettings
import com.improvement.bodyapp.domain.SavedProfileSlot
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem

@Immutable
data class SettingsData(
    val themeMode: ThemeMode,
    val unitSystem: UnitSystem,
    val activeProfileSlotId: String,
    val savedProfiles: List<SavedProfileSlot>,
    val aiProvider: AiProvider,
    val geminiModel: String,
    val geminiApiKeyInput: String,
    val hasGeminiApiKey: Boolean,
    val deepseekModel: String,
    val deepseekApiKeyInput: String,
    val hasDeepseekApiKey: Boolean,
    val isTestingConnection: Boolean,
    val connectionTestMessage: String?,
    val connectionTestSuccess: Boolean?,
    val nudgeSettings: PhysiqueNudgeSettings,
    val isBackupBusy: Boolean,
    val appLockEnabled: Boolean = false,
    val statusMessage: String? = null
)

@Immutable
sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Success(val data: SettingsData) : SettingsUiState
    data class Error(val message: String) : SettingsUiState
}

sealed interface SettingsUiEvent {
    data class SelectTheme(val mode: ThemeMode) : SettingsUiEvent
    data class SelectUnitSystem(val unitSystem: UnitSystem) : SettingsUiEvent
    data class SwitchProfileSlot(val slotId: String) : SettingsUiEvent
    data class SelectAiProvider(val provider: AiProvider) : SettingsUiEvent
    data class UpdateGeminiKeyInput(val value: String) : SettingsUiEvent
    data class SelectGeminiModel(val model: String) : SettingsUiEvent
    data object SaveGeminiKey : SettingsUiEvent
    data class UpdateDeepseekKeyInput(val value: String) : SettingsUiEvent
    data class SelectDeepseekModel(val model: String) : SettingsUiEvent
    data object SaveDeepseekKey : SettingsUiEvent
    data object TestAiConnection : SettingsUiEvent
    data class ToggleEveningStepNudge(val enabled: Boolean) : SettingsUiEvent
    data class ToggleDinnerProteinAlert(val enabled: Boolean) : SettingsUiEvent
    data class ToggleHydrationPaceCheck(val enabled: Boolean) : SettingsUiEvent
    data class ToggleAppLock(val enabled: Boolean) : SettingsUiEvent
    data class ExportBackup(val destinationUriString: String) : SettingsUiEvent
    data class RestoreBackup(val sourceUriString: String) : SettingsUiEvent
    data object ClearMessage : SettingsUiEvent
    data object Retry : SettingsUiEvent
}
