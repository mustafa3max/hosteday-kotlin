package com.hosteday.sdk.sample.shared.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.sample.R
import com.hosteday.sdk.sample.core.localization.AppLanguage
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SampleAppBar(
    currentLanguage: AppLanguage,
    onLanguageToggle: () -> Unit,
    onThemeToggle: () -> Unit
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current
    val isOnline by Hosteday.connectivity.isOnline.collectAsState()

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.surface,
            titleContentColor = colors.textMain
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_hosteday_logo),
                    contentDescription = "HosteDay",
                    modifier = Modifier.size(32.dp)
                )

                Text(
                    text = strings.appTitle,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain
                )

                // Network Status Indicator Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isOnline) Color(0xFF10B981) else Color(0xFFEF4444))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isOnline) strings.onlineStatus else strings.offlineStatus,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        actions = {
            // Language Switcher Button
            OutlinedButton(
                onClick = onLanguageToggle,
                modifier = Modifier.height(34.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accent)
            ) {
                Text(
                    text = if (currentLanguage == AppLanguage.AR) "EN" else "عربي",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Theme Switcher Button
            IconButton(
                onClick = onThemeToggle,
                modifier = Modifier.size(36.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceMuted),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (colors.isDark) "🌙" else "☀️",
                        fontSize = 14.sp
                    )
                }
            }
        }
    )
}
