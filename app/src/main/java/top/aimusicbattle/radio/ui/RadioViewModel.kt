package top.aimusicbattle.radio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import top.aimusicbattle.radio.data.RadioApi
import top.aimusicbattle.radio.data.Song
import top.aimusicbattle.radio.data.loadAllSongs
import java.io.IOException

sealed class UiState {
    data object Loading : UiState()
    data class Ready(val songs: List<Song>) : UiState()
    data class Error(val message: String) : UiState()
}

class RadioViewModel(application: Application) : AndroidViewModel(application) {
    private val api = RadioApi.create(application)
    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state
    private var loadJob: Job? = null

    init { load() }

    fun load() {
        // A second tap on Retry must not race the first request.
        loadJob?.cancel()
        _state.value = UiState.Loading
        loadJob = viewModelScope.launch {
            try {
                val songs = loadAllSongs { limit, offset ->
                    api.getSongs(sort = "plays", limit = limit, offset = offset)
                }
                if (songs.isEmpty()) {
                    _state.value = UiState.Error("The radio playlist is empty right now.")
                } else {
                    _state.value = UiState.Ready(songs)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UiState.Error(friendlyLoadError(e))
            }
        }
    }

}

internal fun friendlyLoadError(error: Exception): String = when (error) {
    is HttpException ->
        "The radio server returned an error (HTTP ${error.code()}). Please try again later."
    is JsonParseException ->
        "The radio server sent an unexpected response. Please try again later."
    is IOException ->
        "No internet connection. Check your network and try again."
    else ->
        "Couldn't load the playlist. Please try again."
}
