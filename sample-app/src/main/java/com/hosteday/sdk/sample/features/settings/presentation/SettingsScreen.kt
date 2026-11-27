package com.hosteday.sdk.sample.features.settings.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.sample.core.localization.AppLanguage
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.AppThemeMode
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.settings.presentation.widgets.*
import com.hosteday.sdk.sample.features.settings.viewmodels.SettingsViewModel
import com.hosteday.sdk.sample.shared.widgets.ErrorBox
import com.hosteday.sdk.sample.shared.widgets.SuccessBox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    currentLanguage: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    currentTheme: AppThemeMode,
    onThemeSelect: (AppThemeMode) -> Unit,
    settingsViewModel: SettingsViewModel = viewModel()
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current

    val errorMessage by settingsViewModel.errorMessage.collectAsState()
    val successMessage by settingsViewModel.successMessage.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.settingsTitle,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textMain
        )

        ErrorBox(message = errorMessage)
        SuccessBox(message = successMessage)

        SettingsLanguageSection(
            currentLanguage = currentLanguage,
            onLanguageSelect = onLanguageSelect
        )

        SettingsThemeSection(
            currentTheme = currentTheme,
            onThemeSelect = onThemeSelect
        )

        SettingsNotificationsSection(
            viewModel = settingsViewModel
        )

        SettingsAboutSection()

        Button(
            onClick = {
                CoroutineScope(Dispatchers.Main).launch {
                    Hosteday.auth.signOut()
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = strings.signOutButton, fontWeight = FontWeight.Bold)
        }
    }
}
