package com.hosteday.sdk.sample.features.guide.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.guide.presentation.widgets.CodeSnippetCard
import com.hosteday.sdk.sample.features.guide.viewmodels.GuideViewModel
import com.hosteday.sdk.sample.shared.widgets.HostedayChipButton

@Composable
fun GuideScreen(
    viewModel: GuideViewModel = viewModel()
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current

    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val snippets by viewModel.snippets.collectAsState()

    val filteredSnippets = if (selectedCategory == "all") {
        snippets
    } else {
        snippets.filter { it.id == selectedCategory }
    }

    val categories = listOf(
        "all" to strings.allCategories,
        "init" to strings.sectionInit,
        "auth" to strings.sectionAuth,
        "http" to strings.sectionHttp,
        "realtime" to strings.sectionRealtime,
        "notifications" to strings.sectionNotifications,
        "jobs" to strings.sectionJobs
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.developerGuideTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain
                )

                Text(
                    text = strings.developerGuideDescription,
                    fontSize = 13.sp,
                    color = colors.textMuted
                )

                // Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { (id, title) ->
                        HostedayChipButton(
                            text = title,
                            isSelected = selectedCategory == id,
                            onClick = { viewModel.selectCategory(id) }
                        )
                    }
                }
            }
        }

        items(filteredSnippets, key = { it.id }) { snippet ->
            CodeSnippetCard(snippet = snippet)
        }
    }
}
