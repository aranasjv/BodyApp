package com.improvement.bodyapp.feature.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.improvement.bodyapp.AppShellViewModel
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.feature.progress.data.ActivityRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppLockPolicyTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var settingsFlow: MutableStateFlow<AppSettingsSnapshot>
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var activityRepository: ActivityRepository
    private lateinit var workoutRepository: WorkoutRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()
        settingsFlow = MutableStateFlow(AppSettingsSnapshot(appLockEnabled = false))
        settingsRepository = mockk(relaxed = true)
        activityRepository = mockk(relaxed = true)
        workoutRepository = mockk(relaxed = true)
        every { settingsRepository.settingsFlow } returns settingsFlow
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        testDispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun createShellViewModel(): AppShellViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AppShellViewModel(
                    settingsRepository = settingsRepository,
                    activityRepository = activityRepository,
                    workoutRepository = workoutRepository
                ) as T
            }
        }
        return ViewModelProvider(viewModelStore, factory)[AppShellViewModel::class.java]
    }

    @Test
    fun coldStart_lockedWhenAppLockEnabled_unlockedWhenDisabled() = runTest(testDispatcher) {
        settingsFlow.value = AppSettingsSnapshot(appLockEnabled = true)
        val lockedVm = createShellViewModel()
        advanceUntilIdle()
        assertTrue(lockedVm.isSettingsLoaded.value)
        assertTrue(lockedVm.isLocked.value)

        viewModelStore.clear()
        viewModelStore = ViewModelStore()
        settingsFlow.value = AppSettingsSnapshot(appLockEnabled = false)
        val unlockedVm = createShellViewModel()
        advanceUntilIdle()
        assertTrue(unlockedVm.isSettingsLoaded.value)
        assertFalse(unlockedVm.isLocked.value)
    }

    @Test
    fun backgroundGracePeriod_keepsUnlockedUnder30s_andRelocksAfter30s() = runTest(testDispatcher) {
        settingsFlow.value = AppSettingsSnapshot(appLockEnabled = true)
        val vm = createShellViewModel()
        advanceUntilIdle()

        assertTrue(vm.isLocked.value)
        vm.onUnlockSucceeded()
        assertFalse(vm.isLocked.value)

        // Short background trip (e.g. Camera / Gallery / Backup picker) stays unlocked
        vm.onAppBackgrounded(nowMillis = 100_000L)
        vm.onAppForegrounded(nowMillis = 120_000L)
        assertFalse(vm.isLocked.value)

        // Longer background trip (>= 30s) re-locks the app
        vm.onAppBackgrounded(nowMillis = 200_000L)
        vm.onAppForegrounded(nowMillis = 230_000L)
        assertTrue(vm.isLocked.value)

        vm.onUnlockError("Authentication cancelled")
        assertEquals("Authentication cancelled", vm.lockErrorMessage.value)

        vm.onUnlockSucceeded()
        assertFalse(vm.isLocked.value)
        assertEquals(null, vm.lockErrorMessage.value)
    }
}
