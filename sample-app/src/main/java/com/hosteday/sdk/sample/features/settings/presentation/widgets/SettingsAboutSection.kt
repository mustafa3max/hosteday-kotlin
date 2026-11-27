package com.hosteday.sdk.sample.features.settings.presentation.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.sample.HostedaySampleConfig
import com.hosteday.sdk.sample.R
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.shared.widgets.InfoTile

@Composable
fun SettingsAboutSection(
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current

    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsSectionTitle(title = strings.aboutSectionTitle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_hosteday_logo),
                    contentDescription = "HosteDay Logo",
                    modifier = Modifier.size(40.dp)
                )

                Column {
                    Text(
                        text = strings.appTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMain
                    )
                    Text(
                        text = strings.appSubtitle,
                        fontSize = 12.sp,
                        color = colors.textMuted
                    )
                }
            }

            InfoTile(label = strings.versionLabel, value = HostedaySampleConfig.APP_VERSION)
            InfoTile(label = strings.sdkVersionLabel, value = "2.4.0")
            InfoTile(label = "Environment", value = "Production / Sandbox")
        }
    }
}
