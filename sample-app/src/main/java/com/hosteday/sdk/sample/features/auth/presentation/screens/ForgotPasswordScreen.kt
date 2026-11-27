package com.hosteday.sdk.sample.features.auth.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.navigation.AuthScreenRoute
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.auth.viewmodels.AuthViewModel
import com.hosteday.sdk.sample.shared.widgets.*

@Composable
fun ForgotPasswordScreen(
    viewModel: AuthViewModel
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var email by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppHeader()

            Spacer(modifier = Modifier.height(24.dp))

            HostedayCard {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = strings.forgotPasswordTitle,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMain
                    )

                    ErrorBox(message = errorMessage)
                    SuccessBox(message = successMessage)

                    HostedayTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = strings.emailLabel
                    )

                    HostedayPrimaryButton(
                        text = strings.sendResetLinkButton,
                        onClick = { viewModel.sendPasswordReset(email, strings) },
                        isLoading = isLoading,
                        enabled = !isLoading && email.isNotBlank()
                    )

                    TextButton(
                        onClick = { viewModel.navigateTo(AuthScreenRoute.LOGIN) },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(text = strings.backToLogin, color = colors.accent, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
