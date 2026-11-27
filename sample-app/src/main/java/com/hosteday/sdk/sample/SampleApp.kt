package com.hosteday.sdk.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hosteday.sdk.sample.core.localization.AppLanguage
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.localization.LocalizationViewModel
import com.hosteday.sdk.sample.core.localization.translations.ArSaTranslations
import com.hosteday.sdk.sample.core.localization.translations.EnUsTranslations
import com.hosteday.sdk.sample.core.theme.HostedayTheme
import com.hosteday.sdk.sample.core.theme.ThemeViewModel
import com.hosteday.sdk.sample.features.auth.presentation.AuthGate

@Composable
fun SampleApp(
    themeViewModel: ThemeViewModel = viewModel(),
    localizationViewModel: LocalizationViewModel = viewModel()
) {
    val themeMode by themeViewModel.themeMode.collectAsState()
    val language by localizationViewModel.language.collectAsState()

    val currentStrings = when (language) {
        AppLanguage.AR -> ArSaTranslations
        AppLanguage.EN -> EnUsTranslations
    }

    val layoutDirection = when (language) {
        AppLanguage.AR -> LayoutDirection.Rtl
        AppLanguage.EN -> LayoutDirection.Ltr
    }

    HostedayTheme(themeMode = themeMode) {
        CompositionLocalProvider(
            LocalStrings provides currentStrings,
            LocalLayoutDirection provides layoutDirection
        ) {
            AuthGate(
                currentLanguage = language,
                onLanguageSelect = { localizationViewModel.setLanguage(it) },
                onLanguageToggle = { localizationViewModel.toggleLanguage() },
                currentTheme = themeMode,
                onThemeSelect = { themeViewModel.setThemeMode(it) },
                onThemeToggle = { themeViewModel.toggleTheme() }
            )
        }
    }
}
