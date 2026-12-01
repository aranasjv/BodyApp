package com.improvement.bodyapp.feature.settings.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.domain.PhysiqueNudgeSettings
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.ui.theme.BodyAppTheme

private fun sampleSettingsData(themeMode: ThemeMode = ThemeMode.LIGHT): SettingsData = SettingsData(
    themeMode = themeMode,
    unitSystem = UnitSystem.METRIC,
    activeProfileSlotId = DEFAULT_PROFILE_ID,
    savedProfiles = AppSettingsDataStore.defaultSavedProfiles(),
    aiProvider = AiProvider.HYBRID,
    geminiModel = "gemini-2.5-flash",
    geminiApiKeyInput = "AIza-sample-key",
    hasGeminiApiKey = true,
    deepseekModel = "deepseek-chat",
    deepseekApiKeyInput = "sk-sample-key",
    hasDeepseekApiKey = true,
    isTestingConnection = false,
    connectionTestMessage = "Connected! Gemini gemini-2.5-flash is ready.",
    connectionTestSuccess = true,
    nudgeSettings = PhysiqueNudgeSettings(),
    isBackupBusy = false
)

@Preview(name = "Settings Light", showBackground = true)
@Composable
private fun SettingsLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            SettingsSheetContent(
                uiState = SettingsUiState.Success(sampleSettingsData(ThemeMode.LIGHT)),
                onEvent = {},
                onRequestExportBackup = {},
                onRequestRestoreBackup = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "Settings Dark", showBackground = true)
@Composable
private fun SettingsDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            SettingsSheetContent(
                uiState = SettingsUiState.Success(sampleSettingsData(ThemeMode.DARK)),
                onEvent = {},
                onRequestExportBackup = {},
                onRequestRestoreBackup = {},
                onDismiss = {}
            )
        }
    }
}
