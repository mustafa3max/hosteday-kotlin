package com.hosteday.sdk.sample.features.user.presentation.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.sample.R
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.user.viewmodels.UserViewModel
import com.hosteday.sdk.sample.shared.widgets.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: UserViewModel = viewModel()
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current
    val currentUser by Hosteday.auth.authStateChanges.collectAsState()

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showEditBottomSheet by remember { mutableStateOf(false) }
    var nameInput by remember(currentUser) { mutableStateOf(currentUser?.name ?: "") }

    val isVerified = currentUser?.emailVerifiedAt != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.userProfileTitle,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textMain
        )

        ErrorBox(message = errorMessage)
        SuccessBox(message = successMessage)

        // Profile Avatar Header Card
        HostedayCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceMuted)
                            .border(2.dp, colors.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_hosteday_logo),
                            contentDescription = "Avatar",
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    // Camera Edit Badge
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                            .clickable { viewModel.uploadDummyAvatar(strings) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "📷", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = currentUser?.name?.ifBlank { "HosteDay User" } ?: "HosteDay User",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain
                )

                Text(
                    text = currentUser?.email ?: "",
                    fontSize = 13.sp,
                    color = colors.textMuted
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Email Verified Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isVerified) Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFFF59E0B).copy(alpha = 0.15f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isVerified) strings.emailVerified else strings.emailNotVerified,
                        color = if (isVerified) Color(0xFF10B981) else Color(0xFFF59E0B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Quick Feature Flags & Account Details
        HostedayCard {
            Text(
                text = strings.accountDetails,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textMain
            )

            Spacer(modifier = Modifier.height(12.dp))

            InfoTile(label = "User ID", value = currentUser?.id ?: "N/A")
            Spacer(modifier = Modifier.height(8.dp))
            InfoTile(label = "Push Notifications", value = if (Hosteday.features.pushNotifications) "Enabled" else "Disabled")
            Spacer(modifier = Modifier.height(8.dp))
            InfoTile(label = "Realtime WebSockets", value = if (Hosteday.features.realtimeWebsockets) "Active" else "Inactive")
        }

        // Actions Card
        HostedayCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HostedaySecondaryButton(
                    text = strings.editProfileTitle,
                    onClick = { showEditBottomSheet = true },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isVerified) {
                    HostedaySecondaryButton(
                        text = strings.sendVerificationEmailButton,
                        onClick = { viewModel.sendVerificationEmail(strings) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HostedaySecondaryButton(
                    text = strings.sendResetLinkButton,
                    onClick = { viewModel.sendPasswordResetEmail(strings) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Security Actions Section
        HostedayCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HostedayDangerButton(
                    text = strings.signOutButton,
                    confirmMessage = strings.confirmSignOutMessage,
                    onConfirm = {
                        Hosteday.auth.clearSession()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                HostedayDangerButton(
                    text = strings.deleteAccountButton,
                    confirmMessage = strings.confirmDeleteAccountMessage,
                    onConfirm = { viewModel.deleteAccount(strings) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Modal Bottom Sheet for Profile Edit
    if (showEditBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEditBottomSheet = false },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = strings.editProfileTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain
                )

                HostedayTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = strings.nameLabel
                )

                HostedayPrimaryButton(
                    text = strings.updateProfileButton,
                    onClick = {
                        viewModel.updateProfileName(nameInput, strings)
                        showEditBottomSheet = false
                    },
                    isLoading = isLoading,
                    enabled = !isLoading && nameInput.isNotBlank()
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
