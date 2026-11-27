package com.hosteday.sdk.compose

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.core.Hosteday

@Composable
fun FeaturePaywallScreen(
    featureName: String,
    title: String = "Feature Locked",
    description: String = "The feature '$featureName' requires an active subscription or feature flag enabled.",
    onUpgradeClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val features = Hosteday.features
    val isEnabled = when (featureName.lowercase()) {
        "push_notifications", "pushnotifications" -> features.pushNotifications
        "realtime_websockets", "realtimewebsockets" -> features.realtimeWebsockets
        "database_management", "databasemanagement" -> features.databaseManagement
        else -> true
    }

    if (isEnabled) {
        content()
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = description,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
                if (onUpgradeClick != null) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = onUpgradeClick) {
                        Text(text = "Upgrade Plan")
                    }
                }
            }
        }
    }
}
