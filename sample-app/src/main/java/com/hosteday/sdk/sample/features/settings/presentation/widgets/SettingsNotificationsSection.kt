package com.hosteday.sdk.sample.features.settings.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.compose.FeaturePaywallScreen
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.settings.viewmodels.SettingsViewModel
import com.hosteday.sdk.sample.shared.widgets.HostedayCard
import com.hosteday.sdk.sample.shared.widgets.HostedayPrimaryButton
import com.hosteday.sdk.sample.shared.widgets.HostedaySecondaryButton
import com.hosteday.sdk.sample.shared.widgets.HostedayTextField

@Composable
fun SettingsNotificationsSection(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current

    val fcmToken by viewModel.fcmToken.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val lastNotificationResponse by viewModel.lastNotificationResponse.collectAsState()
    val isSubscribedToAll by viewModel.isSubscribedToAllTopic.collectAsState()
    val currentUser by Hosteday.auth.userChanges.collectAsState()

    FeaturePaywallScreen(featureName = "push_notifications") {
        HostedayCard(modifier = modifier) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsSectionTitle(title = strings.notificationsSectionTitle)

                val accountStatusText = if (!currentUser?.email.isNullOrBlank()) {
                    "${strings.linkedAccountLabel}: ${currentUser?.email}"
                } else {
                    "${strings.linkedAccountLabel}: ${strings.guestAccountLabel}"
                }
                Text(
                    text = accountStatusText,
                    color = if (!currentUser?.email.isNullOrBlank()) colors.accentStrong else colors.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                HostedayTextField(
                    value = fcmToken,
                    onValueChange = { viewModel.updateFcmToken(it) },
                    label = strings.fcmTokenLabel
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HostedayPrimaryButton(
                        text = strings.syncTokenButton,
                        onClick = { viewModel.syncDeviceToken(strings) },
                        isLoading = isLoading,
                        enabled = !isLoading && fcmToken.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    )

                    HostedaySecondaryButton(
                        text = strings.unregisterTokenButton,
                        onClick = { viewModel.unregisterDeviceToken(strings) },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f)
                    )
                }

                HostedaySecondaryButton(
                    text = if (isSubscribedToAll) strings.unsubscribeAllTopicButton else strings.subscribeAllTopicButton,
                    onClick = { viewModel.toggleAllTopicSubscription(strings) },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                )

                HostedaySecondaryButton(
                    text = strings.sendTestNotification,
                    onClick = { viewModel.sendTestNotification(strings) },
                    enabled = !isLoading && fcmToken.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!lastNotificationResponse.isNullOrBlank()) {
                    SelectionContainer {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surfaceMuted)
                                .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = lastNotificationResponse!!,
                                color = colors.textMain,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}
