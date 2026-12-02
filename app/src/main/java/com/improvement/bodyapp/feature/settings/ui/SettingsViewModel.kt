package com.improvement.bodyapp.feature.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.improvement.bodyapp.core.datastore.BackupFileGateway
import com.improvement.bodyapp.core.datastore.EncryptedApiKeyStore
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.network.DeepSeekCoachClient
import com.improvement.bodyapp.core.network.GeminiVisionClient
import com.improvement.bodyapp.domain.usecase.ExportBackupUseCase
import com.improvement.bodyapp.domain.usecase.RestoreBackupUseCase
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val physiqueRepository: PhysiqueRepository,
    private val workoutRepository: WorkoutRepository,
    private val encryptedApiKeyStore: EncryptedApiKeyStore,
    private val geminiVisionClient: GeminiVisionClient,
    private val deepSeekCoachClient: DeepSeekCoachClient,
    private val exportBackupUseCase: ExportBackupUseCase,
    private val restoreBackupUseCase: RestoreBackupUseCase,
    @Suppress("unused") private val backupFileGateway: BackupFileGateway
) : ViewModel() {

    private data class FormDraft(
        val geminiKeyInput: String = "",
        val hasGeminiKey: Boolean = false,
        val deepseekKeyInput: String = "",
        val hasDeepseekKey: Boolean = false,
        val isTestingConnection: Boolean = false,
        val connectionTestMessage: String? = null,
        val connectionTestSuccess: Boolean? = null,
        val isBackupBusy: Boolean = false,
        val statusMessage: String? = null
    )

    private val retryTrigger = MutableStateFlow(0)
    private val draftFlow = MutableStateFlow(FormDraft())

    @Volatile
    private var latestProfile: UserProfileModel = UserProfileModel()

    @Volatile
    private var latestActivePlanName: String = ""

    @Volatile
    private var latestSettings: AppSettingsSnapshot = AppSettingsSnapshot()

    val uiState: StateFlow<SettingsUiState> = retryTrigger
        .flatMapLatest {
            combine(
                settingsRepository.settingsFlow,
                physiqueRepository.observeProfile(),
                workoutRepository.observePlans(),
                draftFlow
            ) { settings, profile, plans, draft ->
                latestProfile = profile
                latestSettings = settings
                latestActivePlanName = plans.firstOrNull { it.isActive }?.name.orEmpty()

                SettingsUiState.Success(
                    SettingsData(
                        themeMode = settings.themeMode,
                        unitSystem = profile.unitSystem,
                        activeProfileSlotId = settings.activeProfileSlotId,
                        savedProfiles = settings.savedProfiles,
                        aiProvider = settings.aiProvider,
                        geminiModel = settings.geminiModel,
                        geminiApiKeyInput = draft.geminiKeyInput,
                        hasGeminiApiKey = draft.hasGeminiKey,
                        deepseekModel = settings.deepseekModel,
                        deepseekApiKeyInput = draft.deepseekKeyInput,
                        hasDeepseekApiKey = draft.hasDeepseekKey,
                        isTestingConnection = draft.isTestingConnection,
                        connectionTestMessage = draft.connectionTestMessage,
                        connectionTestSuccess = draft.connectionTestSuccess,
                        nudgeSettings = settings.nudgeSettings,
                        isBackupBusy = draft.isBackupBusy,
                        appLockEnabled = settings.appLockEnabled,
                        statusMessage = draft.statusMessage
                    )
                ) as SettingsUiState
            }
                .flowOn(Dispatchers.Default)
                .catch { err ->
                    emit(SettingsUiState.Error(err.message ?: "Unable to load settings."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState.Loading
        )

    init {
        loadStoredApiKeys()
    }

    private fun loadStoredApiKeys() {
        viewModelScope.launch {
            val gemini = settingsRepository.getGeminiApiKey()
            val deepseek = settingsRepository.getDeepseekApiKey()
            val hasStoredGemini = gemini.isNotBlank() || encryptedApiKeyStore.hasStoredKey(EncryptedApiKeyStore.KEY_GEMINI_API)
            val hasStoredDeepseek = deepseek.isNotBlank() || encryptedApiKeyStore.hasStoredKey(EncryptedApiKeyStore.KEY_DEEPSEEK_API)
            draftFlow.update {
                it.copy(
                    geminiKeyInput = gemini,
                    hasGeminiKey = gemini.isNotBlank() && hasStoredGemini,
                    deepseekKeyInput = deepseek,
                    hasDeepseekKey = deepseek.isNotBlank() && hasStoredDeepseek
                )
            }
        }
    }

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            is SettingsUiEvent.SelectTheme -> viewModelScope.launch {
                settingsRepository.setThemeMode(event.mode)
            }

            is SettingsUiEvent.SelectUnitSystem -> viewModelScope.launch {
                settingsRepository.setUnitSystem(event.unitSystem)
                draftFlow.update { it.copy(statusMessage = "Units updated to ${event.unitSystem.label}") }
            }

            is SettingsUiEvent.SwitchProfileSlot -> viewModelScope.launch {
                val label = settingsRepository.switchProfileSlot(
                    targetSlotId = event.slotId,
                    currentProfile = latestProfile,
                    currentActivePlanName = latestActivePlanName
                )
                draftFlow.update { it.copy(statusMessage = "Switched to $label") }
            }

            is SettingsUiEvent.SelectAiProvider -> viewModelScope.launch {
                settingsRepository.setAiProvider(event.provider)
                draftFlow.update { it.copy(connectionTestMessage = null, connectionTestSuccess = null) }
            }

            is SettingsUiEvent.UpdateGeminiKeyInput -> {
                draftFlow.update { it.copy(geminiKeyInput = event.value) }
            }

            is SettingsUiEvent.SelectGeminiModel -> viewModelScope.launch {
                settingsRepository.setGeminiSettings(draftFlow.value.geminiKeyInput, event.model)
            }

            SettingsUiEvent.SaveGeminiKey -> viewModelScope.launch {
                val key = draftFlow.value.geminiKeyInput.trim()
                val model = latestSettings.geminiModel
                settingsRepository.setGeminiSettings(key, model)
                draftFlow.update {
                    it.copy(
                        geminiKeyInput = key,
                        hasGeminiKey = key.isNotBlank(),
                        connectionTestMessage = null,
                        connectionTestSuccess = null,
                        statusMessage = if (key.isBlank()) "Gemini API key cleared" else "Gemini key encrypted & saved"
                    )
                }
            }

            is SettingsUiEvent.UpdateDeepseekKeyInput -> {
                draftFlow.update { it.copy(deepseekKeyInput = event.value) }
            }

            is SettingsUiEvent.SelectDeepseekModel -> viewModelScope.launch {
                settingsRepository.setDeepseekSettings(draftFlow.value.deepseekKeyInput, event.model)
            }

            SettingsUiEvent.SaveDeepseekKey -> viewModelScope.launch {
                val key = draftFlow.value.deepseekKeyInput.trim()
                val model = latestSettings.deepseekModel
                settingsRepository.setDeepseekSettings(key, model)
                draftFlow.update {
                    it.copy(
                        deepseekKeyInput = key,
                        hasDeepseekKey = key.isNotBlank(),
                        connectionTestMessage = null,
                        connectionTestSuccess = null,
                        statusMessage = if (key.isBlank()) "DeepSeek API key cleared" else "DeepSeek key encrypted & saved"
                    )
                }
            }

            SettingsUiEvent.TestAiConnection -> runConnectionTest()

            is SettingsUiEvent.ToggleEveningStepNudge -> viewModelScope.launch {
                val current = settingsRepository.settingsFlow.first().nudgeSettings
                settingsRepository.setNudgeSettings(current.copy(eveningStepNudge = event.enabled))
            }

            is SettingsUiEvent.ToggleDinnerProteinAlert -> viewModelScope.launch {
                val current = settingsRepository.settingsFlow.first().nudgeSettings
                settingsRepository.setNudgeSettings(current.copy(dinnerProteinAlert = event.enabled))
            }

            is SettingsUiEvent.ToggleHydrationPaceCheck -> viewModelScope.launch {
                val current = settingsRepository.settingsFlow.first().nudgeSettings
                settingsRepository.setNudgeSettings(current.copy(hydrationPaceCheck = event.enabled))
            }

            is SettingsUiEvent.ToggleAppLock -> viewModelScope.launch {
                settingsRepository.setAppLockEnabled(event.enabled)
                draftFlow.update {
                    it.copy(
                        statusMessage = if (event.enabled) {
                            "Biometric / PIN lock enabled"
                        } else {
                            "Biometric / PIN lock disabled"
                        }
                    )
                }
            }

            is SettingsUiEvent.ExportBackup -> viewModelScope.launch {
                draftFlow.update { it.copy(isBackupBusy = true) }
                val res = exportBackupUseCase(event.destinationUriString)
                draftFlow.update {
                    it.copy(
                        isBackupBusy = false,
                        statusMessage = res.fold(
                            onSuccess = { msg -> msg },
                            onFailure = { err -> "Export failed: ${err.message ?: "unknown error"}" }
                        )
                    )
                }
            }

            is SettingsUiEvent.RestoreBackup -> viewModelScope.launch {
                draftFlow.update { it.copy(isBackupBusy = true) }
                val res = restoreBackupUseCase(event.sourceUriString)
                draftFlow.update {
                    it.copy(
                        isBackupBusy = false,
                        statusMessage = res.fold(
                            onSuccess = { msg -> msg },
                            onFailure = { err -> "Restore failed: ${err.message ?: "invalid backup"}" }
                        )
                    )
                }
            }

            SettingsUiEvent.ClearMessage -> draftFlow.update { it.copy(statusMessage = null) }

            SettingsUiEvent.Retry -> {
                retryTrigger.value = retryTrigger.value + 1
                loadStoredApiKeys()
            }
        }
    }

    private fun runConnectionTest() {
        val draft = draftFlow.value
        val settings = latestSettings
        draftFlow.update {
            it.copy(
                isTestingConnection = true,
                connectionTestMessage = "Testing connection...",
                connectionTestSuccess = null
            )
        }
        viewModelScope.launch {
            val result = when (settings.aiProvider) {
                AiProvider.GEMINI -> geminiVisionClient.testApiKey(
                    apiKey = draft.geminiKeyInput,
                    preferredModel = settings.geminiModel
                )
                AiProvider.DEEPSEEK -> deepSeekCoachClient.testApiKey(
                    apiKey = draft.deepseekKeyInput,
                    preferredModel = settings.deepseekModel
                )
                AiProvider.HYBRID -> {
                    val geminiOk = if (draft.geminiKeyInput.isNotBlank()) {
                        geminiVisionClient.testApiKey(draft.geminiKeyInput, settings.geminiModel)
                    } else null
                    val deepseekOk = if (draft.deepseekKeyInput.isNotBlank()) {
                        deepSeekCoachClient.testApiKey(draft.deepseekKeyInput, settings.deepseekModel)
                    } else null
                    when {
                        geminiOk == null && deepseekOk == null ->
                            Result.failure(IllegalArgumentException("Enter a Gemini or DeepSeek API key first."))
                        geminiOk != null && geminiOk.isFailure -> geminiOk
                        deepseekOk != null && deepseekOk.isFailure -> deepseekOk
                        else -> Result.success(
                            listOfNotNull(geminiOk?.getOrNull(), deepseekOk?.getOrNull()).joinToString(" • ")
                        )
                    }
                }
            }

            draftFlow.update {
                it.copy(
                    isTestingConnection = false,
                    connectionTestMessage = result.fold(
                        onSuccess = { msg -> msg },
                        onFailure = { err -> err.message ?: "Connection failed" }
                    ),
                    connectionTestSuccess = result.isSuccess
                )
            }
        }
    }
}
