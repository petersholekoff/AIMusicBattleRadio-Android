package top.aimusicbattle.radio.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import top.aimusicbattle.radio.data.RadioApi
import top.aimusicbattle.radio.data.Song

sealed class UiState {
    data object Loading : UiState()
    data class Ready(val songs: List<Song>) : UiState()
    data class Error(val message: String) : UiState()
}

class RadioViewModel : ViewModel() {
    private val api = RadioApi.create()
    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state

    init { load() }

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                val songs = api.getSongs(sort = "plays", limit = 100).songs.filter { it.id.isNotBlank() }
                if (songs.isEmpty()) {
                    _state.value = UiState.Error("The radio playlist is empty right now.")
                } else {
                    _state.value = UiState.Ready(songs)
                }
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "Network error. Check your connection.")
            }
        }
    }
}
