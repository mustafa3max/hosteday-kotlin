package com.hosteday.sdk.sample.core.localization

interface AppStrings {
    val appTitle: String
    val appSubtitle: String
    val sampleAppHeader: String
    val liveCloudConnected: String

    // Navigation Tabs
    val tabLiveBidding: String
    val tabGuide: String
    val tabUser: String
    val tabSettings: String

    // Auth
    val loginTitle: String
    val loginSubtitle: String
    val registerTitle: String
    val registerSubtitle: String
    val forgotPasswordTitle: String
    val emailLabel: String
    val passwordLabel: String
    val confirmPasswordLabel: String
    val nameLabel: String
    val signInButton: String
    val signUpButton: String
    val signOutButton: String
    val forgotPasswordButton: String
    val sendResetLinkButton: String
    val dontHaveAccount: String
    val alreadyHaveAccount: String
    val backToLogin: String
    val signInSuccess: String
    val signUpSuccess: String
    val signOutSuccess: String
    val passwordResetSent: String
    val passwordsDoNotMatch: String
    val invalidEmailError: String
    val passwordTooShortError: String

    // Confirmation Modals
    val confirmDialogTitle: String
    val confirmSignOutMessage: String
    val confirmDeleteAccountMessage: String
    val confirmButton: String
    val cancelButton: String

    // Live Bidding
    val liveBiddingTitle: String
    val liveBiddingDescription: String
    val currentHighBid: String
    val activeBiddersCount: String
    val placeBid10: String
    val placeBid50: String
    val placeBid100: String
    val realTimeLogs: String
    val noEventsYet: String
    val bidPlacedSuccess: String
    val customBidAmount: String
    val placeCustomBid: String
    val featuredItemTitle: String
    val liveBadge: String
    val topBidderLabel: String
    val webSocketStatusConnected: String
    val webSocketStatusConnecting: String

    // Developer Guide
    val developerGuideTitle: String
    val developerGuideDescription: String
    val copyCode: String
    val codeCopied: String
    val allCategories: String
    val sectionInit: String
    val sectionAuth: String
    val sectionHttp: String
    val sectionRealtime: String
    val sectionNotifications: String
    val sectionJobs: String

    // User Profile
    val userProfileTitle: String
    val accountDetails: String
    val emailVerified: String
    val emailNotVerified: String
    val updateProfileButton: String
    val uploadAvatarButton: String
    val sendVerificationEmailButton: String
    val deleteAccountButton: String
    val profileUpdatedSuccess: String
    val avatarUpdatedSuccess: String
    val verificationSentSuccess: String
    val accountDeletedSuccess: String
    val editProfileTitle: String

    // Settings
    val settingsTitle: String
    val languageSectionTitle: String
    val themeSectionTitle: String
    val notificationsSectionTitle: String
    val aboutSectionTitle: String
    val languageArabic: String
    val languageEnglish: String
    val themeDark: String
    val themeLight: String
    val themeSystem: String
    val fcmTokenLabel: String
    val syncTokenButton: String
    val unregisterTokenButton: String
    val tokenSyncedSuccess: String
    val tokenUnregisteredSuccess: String
    val versionLabel: String
    val sdkVersionLabel: String
    val sendTestNotification: String
    val testNotificationSent: String
    val linkedAccountLabel: String
    val guestAccountLabel: String
    val subscribeAllTopicButton: String
    val unsubscribeAllTopicButton: String
    val topicSubscribedSuccess: String
    val topicUnsubscribedSuccess: String
    val testNotification404Hint: String

    // Connectivity & Errors
    val onlineStatus: String
    val offlineStatus: String
    val noInternetConnection: String
    val backOnline: String
    val unknownError: String
    val retryButton: String
    val closeButton: String
}
