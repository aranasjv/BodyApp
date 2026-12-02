package com.improvement.bodyapp.feature.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.datastore.BackupFileGateway
import com.improvement.bodyapp.core.datastore.EncryptedApiKeyStore
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.core.model.PARTNER_PROFILE_ID
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.model.WorkoutPlanModel
import com.improvement.bodyapp.core.network.DeepSeekCoachClient
import com.improvement.bodyapp.core.network.GeminiVisionClient
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.usecase.ExportBackupUseCase
import com.improvement.bodyapp.domain.usecase.RestoreBackupUseCase
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModelStore: ViewModelStore

    private lateinit var settingsRepository: SettingsRepository
    private lateinit var physiqueRepository: PhysiqueRepository
    private lateinit var workoutRepository: WorkoutRepository
    private lateinit var encryptedApiKeyStore: EncryptedApiKeyStore
    private lateinit var geminiVisionClient: GeminiVisionClient
    private lateinit var deepSeekCoachClient: DeepSeekCoachClient
    private lateinit var exportBackupUseCase: ExportBackupUseCase
    private lateinit var restoreBackupUseCase: RestoreBackupUseCase
    private lateinit var backupFileGateway: BackupFileGateway

    private lateinit var settingsFlow: MutableStateFlow<AppSettingsSnapshot>

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()
        settingsRepository = mockk(relaxed = true)
        physiqueRepository = mockk(relaxed = true)
        workoutRepository = mockk(relaxed = true)
        encryptedApiKeyStore = mockk(relaxed = true)
        geminiVisionClient = mockk(relaxed = true)
        deepSeekCoachClient = mockk(relaxed = true)
        exportBackupUseCase = mockk(relaxed = true)
        restoreBackupUseCase = mockk(relaxed = true)
        backupFileGateway = mockk(relaxed = true)

        settingsFlow = MutableStateFlow(
            AppSettingsSnapshot(
                themeMode = ThemeMode.LIGHT,
                activeProfileSlotId = DEFAULT_PROFILE_ID,
                aiProvider = AiProvider.HYBRID,
                savedProfiles = AppSettingsDataStore.defaultSavedProfiles()
            )
        )

        every { settingsRepository.settingsFlow } returns settingsFlow
        every { physiqueRepository.observeProfile() } returns flowOf(UserProfileModel())
        every { workoutRepository.observePlans() } returns flowOf(
            listOf(WorkoutPlanModel(id = 1L, name = "Home Gym", isActive = true))
        )
        coEvery { settingsRepository.getGeminiApiKey() } returns ""
        coEvery { settingsRepository.getDeepseekApiKey() } returns ""
        coEvery { encryptedApiKeyStore.hasStoredKey(any()) } returns false
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        testDispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): SettingsViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    settingsRepository = settingsRepository,
                    physiqueRepository = physiqueRepository,
                    workoutRepository = workoutRepository,
                    encryptedApiKeyStore = encryptedApiKeyStore,
                    geminiVisionClient = geminiVisionClient,
                    deepSeekCoachClient = deepSeekCoachClient,
                    exportBackupUseCase = exportBackupUseCase,
                    restoreBackupUseCase = restoreBackupUseCase,
                    backupFileGateway = backupFileGateway
                ) as T
            }
        }
        return ViewModelProvider(viewModelStore, factory)[SettingsViewModel::class.java]
    }

    private suspend fun ReceiveTurbine<SettingsUiState>.awaitSuccessMatching(
        predicate: (SettingsData) -> Boolean
    ): SettingsData {
        while (true) {
            val item = awaitItem()
            if (item is SettingsUiState.Success && predicate(item.data)) {
                return item.data
            }
        }
    }

    @Test
    fun themeUnitProfileAndAiProviderEvents_delegateProperly() = runTest(testDispatcher) {
        coEvery {
            settingsRepository.switchProfileSlot(PARTNER_PROFILE_ID, any(), any())
        } returns "Partner"

        val vm = createViewModel()
        advanceUntilIdle()
        vm.uiState.test {
            awaitSuccessMatching { it.themeMode == ThemeMode.LIGHT }

            vm.onEvent(SettingsUiEvent.SelectTheme(ThemeMode.PINK))
            vm.onEvent(SettingsUiEvent.SelectUnitSystem(UnitSystem.IMPERIAL))
            vm.onEvent(SettingsUiEvent.SelectAiProvider(AiProvider.GEMINI))
            vm.onEvent(SettingsUiEvent.SwitchProfileSlot(PARTNER_PROFILE_ID))
            advanceUntilIdle()

            coVerify(exactly = 1) { settingsRepository.setThemeMode(ThemeMode.PINK) }
            coVerify(exactly = 1) { settingsRepository.setUnitSystem(UnitSystem.IMPERIAL) }
            coVerify(exactly = 1) { settingsRepository.setAiProvider(AiProvider.GEMINI) }
            coVerify(exactly = 1) {
                settingsRepository.switchProfileSlot(PARTNER_PROFILE_ID, any(), "Home Gym")
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun saveGeminiKey_andTestConnection_updatesEncryptedStoreAndStatus() = runTest(testDispatcher) {
        settingsFlow.value = settingsFlow.value.copy(aiProvider = AiProvider.GEMINI)
        coEvery { geminiVisionClient.testApiKey("AIza-test-123", any()) } returns
            Result.success("Connected! Gemini gemini-2.5-flash is ready.")

        val vm = createViewModel()
        advanceUntilIdle()
        vm.uiState.test {
            awaitSuccessMatching { it.aiProvider == AiProvider.GEMINI }

            vm.onEvent(SettingsUiEvent.UpdateGeminiKeyInput("  AIza-test-123  "))
            vm.onEvent(SettingsUiEvent.SaveGeminiKey)
            advanceUntilIdle()

            awaitSuccessMatching { it.hasGeminiApiKey && it.geminiApiKeyInput == "AIza-test-123" }
            coVerify(exactly = 1) { settingsRepository.setGeminiSettings("AIza-test-123", "gemini-2.5-flash") }

            vm.onEvent(SettingsUiEvent.TestAiConnection)
            advanceUntilIdle()

            val tested = awaitSuccessMatching { it.connectionTestSuccess != null }
            assertEquals(true, tested.connectionTestSuccess)
            assertTrue(tested.connectionTestMessage.orEmpty().contains("Connected!"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun exportAndRestoreBackup_invokeUseCasesAndEmitStatusMessages() = runTest(testDispatcher) {
        coEvery { exportBackupUseCase("content://backup/export.json") } returns
            Result.success("Full local JSON backup exported")
        coEvery { restoreBackupUseCase("content://backup/in.json") } returns
            Result.success("Restored 5 plans, 12 workouts, 40 meals, and 10 weigh-ins")

        val vm = createViewModel()
        advanceUntilIdle()
        vm.uiState.test {
            awaitSuccessMatching { !it.isBackupBusy }

            vm.onEvent(SettingsUiEvent.ExportBackup("content://backup/export.json"))
            advanceUntilIdle()
            coVerify(exactly = 1) { exportBackupUseCase("content://backup/export.json") }
            val afterExport = awaitSuccessMatching { it.statusMessage == "Full local JSON backup exported" }
            assertEquals("Full local JSON backup exported", afterExport.statusMessage)

            vm.onEvent(SettingsUiEvent.RestoreBackup("content://backup/in.json"))
            advanceUntilIdle()
            coVerify(exactly = 1) { restoreBackupUseCase("content://backup/in.json") }
            val afterRestore = awaitSuccessMatching { it.statusMessage.orEmpty().contains("Restored 5 plans") }
            assertTrue(afterRestore.statusMessage.orEmpty().contains("Restored 5 plans"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun toggleAppLock_persistsFlagAndUpdatesStatusMessage() = runTest(testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()
        vm.uiState.test {
            val initial = awaitSuccessMatching { !it.appLockEnabled }
            assertEquals(false, initial.appLockEnabled)

            vm.onEvent(SettingsUiEvent.ToggleAppLock(true))
            advanceUntilIdle()
            coVerify(exactly = 1) { settingsRepository.setAppLockEnabled(true) }
            settingsFlow.value = settingsFlow.value.copy(appLockEnabled = true)

            val enabled = awaitSuccessMatching { it.appLockEnabled }
            assertEquals(true, enabled.appLockEnabled)
            assertTrue(enabled.statusMessage.orEmpty().contains("enabled"))

            vm.onEvent(SettingsUiEvent.ToggleAppLock(false))
            advanceUntilIdle()
            coVerify(exactly = 1) { settingsRepository.setAppLockEnabled(false) }
            settingsFlow.value = settingsFlow.value.copy(appLockEnabled = false)

            val disabled = awaitSuccessMatching { !it.appLockEnabled }
            assertEquals(false, disabled.appLockEnabled)
            assertTrue(disabled.statusMessage.orEmpty().contains("disabled"))

            cancelAndIgnoreRemainingEvents()
        }
    }
}
