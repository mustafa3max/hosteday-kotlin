package com.hosteday.sdk.sample.features.auth.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.sample.core.localization.AppLanguage
import com.hosteday.sdk.sample.core.navigation.AuthScreenRoute
import com.hosteday.sdk.sample.core.theme.AppThemeMode
import com.hosteday.sdk.sample.features.auth.presentation.screens.ForgotPasswordScreen
import com.hosteday.sdk.sample.features.auth.presentation.screens.LoginScreen
import com.hosteday.sdk.sample.features.auth.presentation.screens.RegisterScreen
import com.hosteday.sdk.sample.features.auth.viewmodels.AuthViewModel
import com.hosteday.sdk.sample.features.home.presentation.HomeShell

@Composable
fun AuthGate(
    currentLanguage: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    onLanguageToggle: () -> Unit,
    currentTheme: AppThemeMode,
    onThemeSelect: (AppThemeMode) -> Unit,
    onThemeToggle: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val currentUser by Hosteday.auth.authStateChanges.collectAsState()
    val authRoute by authViewModel.route.collectAsState()

    if (currentUser != null) {
        HomeShell(
            currentLanguage = currentLanguage,
            onLanguageSelect = onLanguageSelect,
            onLanguageToggle = onLanguageToggle,
            currentTheme = currentTheme,
            onThemeSelect = onThemeSelect,
            onThemeToggle = onThemeToggle
        )
    } else {
        when (authRoute) {
            AuthScreenRoute.LOGIN -> LoginScreen(
                viewModel = authViewModel,
                currentLanguage = currentLanguage,
                onLanguageToggle = onLanguageToggle,
                onThemeToggle = onThemeToggle
            )
            AuthScreenRoute.REGISTER -> RegisterScreen(
                viewModel = authViewModel
            )
            AuthScreenRoute.FORGOT_PASSWORD -> ForgotPasswordScreen(
                viewModel = authViewModel
            )
        }
    }
}
