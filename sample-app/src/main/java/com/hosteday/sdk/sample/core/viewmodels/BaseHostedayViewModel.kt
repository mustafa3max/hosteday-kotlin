package com.hosteday.sdk.sample.core.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hosteday.sdk.sample.core.errors.ErrorPresenter
import com.hosteday.sdk.sample.core.localization.AppStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

abstract class BaseHostedayViewModel : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    protected fun setLoading(loading: Boolean) {
        _isLoading.value = loading
    }

    protected fun setErrorMessage(message: String?) {
        _errorMessage.value = message
    }

    protected fun setSuccessMessage(message: String?) {
        _successMessage.value = message
    }

    protected fun executeSafely(
        strings: AppStrings,
        successText: String? = null,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _successMessage.value = null
            try {
                block()
                if (successText != null) {
                    _successMessage.value = successText
                }
            } catch (e: Exception) {
                _errorMessage.value = ErrorPresenter.formatError(e, strings)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
