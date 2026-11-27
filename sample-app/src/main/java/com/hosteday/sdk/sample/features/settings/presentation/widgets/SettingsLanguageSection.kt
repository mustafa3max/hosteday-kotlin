package com.hosteday.sdk.sample.features.settings.presentation.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.sample.core.localization.AppLanguage
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors

@Composable
fun SettingsLanguageSection(
    currentLanguage: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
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
            SettingsSectionTitle(title = strings.languageSectionTitle)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLanguageSelect(AppLanguage.AR) }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.languageArabic, color = colors.textMain, fontSize = 14.sp)
                RadioButton(
                    selected = currentLanguage == AppLanguage.AR,
                    onClick = { onLanguageSelect(AppLanguage.AR) },
                    colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLanguageSelect(AppLanguage.EN) }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.languageEnglish, color = colors.textMain, fontSize = 14.sp)
                RadioButton(
                    selected = currentLanguage == AppLanguage.EN,
                    onClick = { onLanguageSelect(AppLanguage.EN) },
                    colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
                )
            }
        }
    }
}
