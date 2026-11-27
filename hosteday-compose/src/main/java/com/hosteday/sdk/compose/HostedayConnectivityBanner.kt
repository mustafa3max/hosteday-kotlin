package com.hosteday.sdk.compose

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.core.Hosteday
import kotlinx.coroutines.delay

@Composable
fun HostedayConnectivityBanner(
    modifier: Modifier = Modifier
) {
    val isOnline by Hosteday.connectivity.isOnline.collectAsState(initial = true)
    var showBackOnlineBanner by remember { mutableStateOf(false) }
    var wasOfflineBefore by remember { mutableStateOf(false) }

    LaunchedEffect(isOnline) {
        if (!isOnline) {
            wasOfflineBefore = true
            showBackOnlineBanner = false
        } else if (wasOfflineBefore) {
            showBackOnlineBanner = true
            delay(3000)
            showBackOnlineBanner = false
            wasOfflineBefore = false
        }
    }

    AnimatedVisibility(
        visible = !isOnline || showBackOnlineBanner,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val backgroundColor = if (!isOnline) Color(0xFFD32F2F) else Color(0xFF388E3C)
        val bannerText = if (!isOnline) "No Internet Connection" else "Back Online"

        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(backgroundColor)
                .padding(vertical = 8.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = bannerText,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
