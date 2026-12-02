package com.improvement.bodyapp.feature.security.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.ui.theme.BodyAppTheme

@Preview(showBackground = true)
@Composable
private fun AppLockScreenLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        AppLockScreen(
            errorMessage = null,
            onUnlockClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AppLockScreenDarkErrorPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        AppLockScreen(
            errorMessage = "Authentication cancelled. Tap below to unlock.",
            onUnlockClick = {}
        )
    }
}
