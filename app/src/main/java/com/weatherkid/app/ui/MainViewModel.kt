package com.weatherkid.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.weatherkid.app.domain.model.AppSettings
import com.weatherkid.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(settingsRepository: SettingsRepository) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _deepLinks = Channel<String>(Channel.BUFFERED)
    /** Куда перейти по нажатию на уведомление: today / tomorrow / feedback / outfit. */
    val deepLinks = _deepLinks.receiveAsFlow()

    fun openFromNotification(destination: String) {
        _deepLinks.trySend(destination)
    }
}
