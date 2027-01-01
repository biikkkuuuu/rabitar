package com.rabitar.app.ui.viewmodel

import com.rabitar.app.data.repository.JobRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single app-level theme controller synced with persisted user preference.
 */
class ThemeViewModel {
    private val _isDarkTheme = MutableStateFlow(JobRepository.isDarkMode)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    fun setDarkMode(enabled: Boolean) {
        if (_isDarkTheme.value == enabled && JobRepository.isDarkMode == enabled) return
        _isDarkTheme.value = enabled
        JobRepository.updateDarkMode(enabled)
    }

    fun syncFromRepository() {
        _isDarkTheme.value = JobRepository.isDarkMode
    }
}
