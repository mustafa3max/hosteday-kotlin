package com.hosteday.sdk.sample.core.theme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hosteday.sdk.sample.core.localization.LocalStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
    currentTheme: AppThemeMode,
    onThemeSelect: (AppThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = strings.themeSectionTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textMain
            )

            ThemeOptionRow(
                title = strings.themeDark,
                isSelected = currentTheme == AppThemeMode.DARK,
                onClick = { onThemeSelect(AppThemeMode.DARK); onDismiss() }
            )

            ThemeOptionRow(
                title = strings.themeLight,
                isSelected = currentTheme == AppThemeMode.LIGHT,
                onClick = { onThemeSelect(AppThemeMode.LIGHT); onDismiss() }
            )

            ThemeOptionRow(
                title = strings.themeSystem,
                isSelected = currentTheme == AppThemeMode.SYSTEM,
                onClick = { onThemeSelect(AppThemeMode.SYSTEM); onDismiss() }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ThemeOptionRow(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalHostedayColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isSelected) colors.accent else colors.textMain
        )
        RadioButton(
            selected = isSelected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
        )
    }
}
