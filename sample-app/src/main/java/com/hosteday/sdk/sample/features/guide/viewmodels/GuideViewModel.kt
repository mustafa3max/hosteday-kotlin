package com.hosteday.sdk.sample.features.guide.viewmodels

import androidx.lifecycle.ViewModel
import com.hosteday.sdk.sample.features.guide.data.GuideContent
import com.hosteday.sdk.sample.features.guide.data.GuideSnippet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GuideViewModel : ViewModel() {

    private val _selectedCategory = MutableStateFlow("all")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _snippets = MutableStateFlow(GuideContent.snippets)
    val snippets: StateFlow<List<GuideSnippet>> = _snippets.asStateFlow()

    fun selectCategory(categoryId: String) {
        _selectedCategory.value = categoryId
    }
}
