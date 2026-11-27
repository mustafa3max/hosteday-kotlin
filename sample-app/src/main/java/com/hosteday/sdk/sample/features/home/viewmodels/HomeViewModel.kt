package com.hosteday.sdk.sample.features.home.viewmodels

import androidx.lifecycle.ViewModel
import com.hosteday.sdk.sample.core.navigation.AppTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.LIVE_BIDDING)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }
}
