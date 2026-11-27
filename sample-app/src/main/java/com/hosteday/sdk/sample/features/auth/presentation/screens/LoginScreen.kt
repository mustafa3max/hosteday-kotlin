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
import com.hosteday.sdk.sample.core.localization.AppLanguage
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.navigation.AuthScreenRoute
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.auth.viewmodels.AuthViewModel
import com.hosteday.sdk.sample.shared.widgets.*

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    currentLanguage: AppLanguage,
    onLanguageToggle: () -> Unit,
    onThemeToggle: () -> Unit
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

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

            // Live Cloud Status Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.accent.copy(alpha = 0.15f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.accentStrong)
                    )
                    Text(
                        text = strings.liveCloudConnected,
                        color = colors.accentStrong,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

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
                                .background(colors.accent)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.signInButton,
                                color = colors.textAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = { viewModel.navigateTo(AuthScreenRoute.REGISTER) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = strings.signUpButton,
                                    color = colors.textMuted,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Text(
                        text = strings.loginSubtitle,
                        fontSize = 13.sp,
                        color = colors.textMuted
                    )

                    ErrorBox(message = errorMessage)
                    SuccessBox(message = successMessage)

                    HostedayTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = strings.emailLabel
                    )

                    HostedayTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = strings.passwordLabel,
                        isPassword = true
                    )

                    HostedayPrimaryButton(
                        text = strings.signInButton,
                        onClick = { viewModel.signIn(email, password, strings) },
                        isLoading = isLoading,
                        enabled = !isLoading && email.isNotBlank() && password.isNotBlank()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { viewModel.navigateTo(AuthScreenRoute.FORGOT_PASSWORD) }) {
                            Text(text = strings.forgotPasswordButton, color = colors.accent, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Quick Language and Theme Switches
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HostedaySecondaryButton(
                    text = if (currentLanguage == AppLanguage.AR) "English" else "العربية",
                    onClick = onLanguageToggle,
                    modifier = Modifier.width(130.dp)
                )

                HostedaySecondaryButton(
                    text = if (colors.isDark) "☀️ Light" else "🌙 Dark",
                    onClick = onThemeToggle,
                    modifier = Modifier.width(130.dp)
                )
            }
        }
    }
}
