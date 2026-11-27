package com.hosteday.sdk.sample.features.settings.presentation.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.AppThemeMode
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors

@Composable
fun SettingsThemeSection(
    currentTheme: AppThemeMode,
    onThemeSelect: (AppThemeMode) -> Unit,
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
            SettingsSectionTitle(title = strings.themeSectionTitle)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onThemeSelect(AppThemeMode.DARK) }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.themeDark, color = colors.textMain, fontSize = 14.sp)
                RadioButton(
                    selected = currentTheme == AppThemeMode.DARK,
                    onClick = { onThemeSelect(AppThemeMode.DARK) },
                    colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onThemeSelect(AppThemeMode.LIGHT) }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.themeLight, color = colors.textMain, fontSize = 14.sp)
                RadioButton(
                    selected = currentTheme == AppThemeMode.LIGHT,
                    onClick = { onThemeSelect(AppThemeMode.LIGHT) },
                    colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onThemeSelect(AppThemeMode.SYSTEM) }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.themeSystem, color = colors.textMain, fontSize = 14.sp)
                RadioButton(
                    selected = currentTheme == AppThemeMode.SYSTEM,
                    onClick = { onThemeSelect(AppThemeMode.SYSTEM) },
                    colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
                )
            }
        }
    }
}
