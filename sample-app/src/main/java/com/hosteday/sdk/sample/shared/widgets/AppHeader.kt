package com.hosteday.sdk.sample.shared.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.sample.R
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors

@Composable
fun AppHeader(
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_hosteday_logo),
            contentDescription = "HosteDay Logo",
            modifier = Modifier.size(64.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = strings.appTitle,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = colors.accent,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = strings.appSubtitle,
            fontSize = 13.sp,
            color = colors.textMuted,
            textAlign = TextAlign.Center
        )
    }
}
