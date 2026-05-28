package com.rael.pdfreadereditor.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.preferences.AppPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val darkMode: String = "SYSTEM",
    val rememberLastPage: Boolean = true,
    val renderQuality: String = "NORMAL",
    val keepHistory: Boolean = true
)

class SettingsViewModel(private val prefs: AppPreferences) : ViewModel() {

    val state = combine(
        prefs.darkMode,
        prefs.rememberLastPage,
        prefs.renderQuality,
        prefs.keepHistory
    ) { darkMode, rememberLastPage, renderQuality, keepHistory ->
        SettingsUiState(darkMode, rememberLastPage, renderQuality, keepHistory)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setDarkMode(value: String) {
        viewModelScope.launch { prefs.setDarkMode(value) }
    }

    fun setRememberLastPage(value: Boolean) {
        viewModelScope.launch { prefs.setRememberLastPage(value) }
    }

    fun setRenderQuality(value: String) {
        viewModelScope.launch { prefs.setRenderQuality(value) }
    }

    fun setKeepHistory(value: Boolean) {
        viewModelScope.launch { prefs.setKeepHistory(value) }
    }
}
