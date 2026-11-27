package com.hosteday.sdk.sample.features.home.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hosteday.sdk.compose.HostedayConnectivityBanner
import com.hosteday.sdk.sample.core.localization.AppLanguage
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.navigation.AppTab
import com.hosteday.sdk.sample.core.theme.AppThemeMode
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.guide.presentation.GuideScreen
import com.hosteday.sdk.sample.features.home.viewmodels.HomeViewModel
import com.hosteday.sdk.sample.features.live_bidding.presentation.LiveBiddingScreen
import com.hosteday.sdk.sample.features.settings.presentation.SettingsScreen
import com.hosteday.sdk.sample.features.user.presentation.screens.ProfileScreen
import com.hosteday.sdk.sample.shared.widgets.SampleAppBar

@Composable
fun HomeShell(
    currentLanguage: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    onLanguageToggle: () -> Unit,
    currentTheme: AppThemeMode = AppThemeMode.DARK,
    onThemeSelect: (AppThemeMode) -> Unit = {},
    onThemeToggle: () -> Unit = {},
    homeViewModel: HomeViewModel = viewModel()
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current
    val selectedTab by homeViewModel.selectedTab.collectAsState()

    Scaffold(
        topBar = {
            Column {
                HostedayConnectivityBanner()
                SampleAppBar(
                    currentLanguage = currentLanguage,
                    onLanguageToggle = onLanguageToggle,
                    onThemeToggle = onThemeToggle
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = colors.surface,
                contentColor = colors.textMain
            ) {
                NavigationBarItem(
                    selected = selectedTab == AppTab.LIVE_BIDDING,
                    onClick = { homeViewModel.selectTab(AppTab.LIVE_BIDDING) },
                    icon = { Text(text = "⚡", fontSize = 16.sp) },
                    label = { Text(text = strings.tabLiveBidding, fontSize = 11.sp, fontWeight = if (selectedTab == AppTab.LIVE_BIDDING) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.accent,
                        selectedTextColor = colors.accent,
                        indicatorColor = colors.surfaceMuted,
                        unselectedIconColor = colors.textMuted,
                        unselectedTextColor = colors.textMuted
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == AppTab.GUIDE,
                    onClick = { homeViewModel.selectTab(AppTab.GUIDE) },
                    icon = { Text(text = "📖", fontSize = 16.sp) },
                    label = { Text(text = strings.tabGuide, fontSize = 11.sp, fontWeight = if (selectedTab == AppTab.GUIDE) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.accent,
                        selectedTextColor = colors.accent,
                        indicatorColor = colors.surfaceMuted,
                        unselectedIconColor = colors.textMuted,
                        unselectedTextColor = colors.textMuted
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == AppTab.USER_PROFILE,
                    onClick = { homeViewModel.selectTab(AppTab.USER_PROFILE) },
                    icon = { Text(text = "👤", fontSize = 16.sp) },
                    label = { Text(text = strings.tabUser, fontSize = 11.sp, fontWeight = if (selectedTab == AppTab.USER_PROFILE) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.accent,
                        selectedTextColor = colors.accent,
                        indicatorColor = colors.surfaceMuted,
                        unselectedIconColor = colors.textMuted,
                        unselectedTextColor = colors.textMuted
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == AppTab.SETTINGS,
                    onClick = { homeViewModel.selectTab(AppTab.SETTINGS) },
                    icon = { Text(text = "⚙️", fontSize = 16.sp) },
                    label = { Text(text = strings.tabSettings, fontSize = 11.sp, fontWeight = if (selectedTab == AppTab.SETTINGS) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.accent,
                        selectedTextColor = colors.accent,
                        indicatorColor = colors.surfaceMuted,
                        unselectedIconColor = colors.textMuted,
                        unselectedTextColor = colors.textMuted
                    )
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                AppTab.LIVE_BIDDING -> LiveBiddingScreen()
                AppTab.GUIDE -> GuideScreen()
                AppTab.USER_PROFILE -> ProfileScreen()
                AppTab.SETTINGS -> SettingsScreen(
                    currentLanguage = currentLanguage,
                    onLanguageSelect = onLanguageSelect,
                    currentTheme = currentTheme,
                    onThemeSelect = onThemeSelect
                )
            }
        }
    }
}
