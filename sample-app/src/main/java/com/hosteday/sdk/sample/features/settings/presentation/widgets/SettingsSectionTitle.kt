package com.hosteday.sdk.sample.features.settings.presentation.widgets

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors

@Composable
fun SettingsSectionTitle(
    title: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalHostedayColors.current
    Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = colors.accent,
        modifier = modifier
    )
}
