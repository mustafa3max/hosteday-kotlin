package com.hosteday.sdk.sample.features.auth.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.navigation.AuthScreenRoute
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.auth.viewmodels.AuthViewModel
import com.hosteday.sdk.sample.shared.widgets.*

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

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
                    // Segmented Tab Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceMuted)
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = { viewModel.navigateTo(AuthScreenRoute.LOGIN) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = strings.signInButton,
                                    color = colors.textMuted,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accent)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.signUpButton,
                                color = colors.textAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = strings.registerSubtitle,
                        fontSize = 13.sp,
                        color = colors.textMuted
                    )

                    ErrorBox(message = localError ?: errorMessage)
                    SuccessBox(message = successMessage)

                    HostedayTextField(
                        value = name,
                        onValueChange = { name = it; localError = null },
                        label = strings.nameLabel
                    )

                    HostedayTextField(
                        value = email,
                        onValueChange = { email = it; localError = null },
                        label = strings.emailLabel
                    )

                    HostedayTextField(
                        value = password,
                        onValueChange = { password = it; localError = null },
                        label = strings.passwordLabel,
                        isPassword = true
                    )

                    HostedayTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; localError = null },
                        label = strings.confirmPasswordLabel,
                        isPassword = true
                    )

                    HostedayPrimaryButton(
                        text = strings.signUpButton,
                        onClick = {
                            if (password != confirmPassword) {
                                localError = strings.passwordsDoNotMatch
                            } else if (password.length < 6) {
                                localError = strings.passwordTooShortError
                            } else {
                                viewModel.signUp(email, password, name, strings)
                            }
                        },
                        isLoading = isLoading,
                        enabled = !isLoading && email.isNotBlank() && password.isNotBlank() && name.isNotBlank()
                    )

                    TextButton(
                        onClick = { viewModel.navigateTo(AuthScreenRoute.LOGIN) },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(text = strings.alreadyHaveAccount, color = colors.accent, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
