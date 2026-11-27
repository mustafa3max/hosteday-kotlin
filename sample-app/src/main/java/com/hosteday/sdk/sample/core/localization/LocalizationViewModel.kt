package com.hosteday.sdk.sample.core.localization

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModel
import com.hosteday.sdk.sample.core.localization.translations.ArSaTranslations
import com.hosteday.sdk.sample.core.localization.translations.EnUsTranslations
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLanguage {
    AR,
    EN
}

class LocalizationViewModel : ViewModel() {
    private val _language = MutableStateFlow(AppLanguage.AR)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    val currentStrings: AppStrings
        get() = when (_language.value) {
            AppLanguage.AR -> ArSaTranslations
            AppLanguage.EN -> EnUsTranslations
        }

    val layoutDirection: LayoutDirection
        get() = when (_language.value) {
            AppLanguage.AR -> LayoutDirection.Rtl
            AppLanguage.EN -> LayoutDirection.Ltr
        }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
    }

    fun toggleLanguage() {
        _language.value = when (_language.value) {
            AppLanguage.AR -> AppLanguage.EN
            AppLanguage.EN -> AppLanguage.AR
        }
    }
}

val LocalStrings = compositionLocalOf<AppStrings> { ArSaTranslations }
