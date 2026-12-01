package com.example.photoslideshow

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class Track(val uri: Uri, val title: String, val artist: String)

data class AudioState(
    val index: Int = -1,
    val playing: Boolean = false,
    val shuffle: Boolean = false
)

class SlideshowViewModel(app: Application) : AndroidViewModel(app) {

    private val _images = MutableStateFlow<List<Uri>>(emptyList())
    val images: StateFlow<List<Uri>> = _images.asStateFlow()

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    private val _index = MutableStateFlow(0)
    val index: StateFlow<Int> = _index.asStateFlow()

    private val _playing = MutableStateFlow(true)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    private val _intervalSeconds = MutableStateFlow(5)
    val intervalSeconds: StateFlow<Int> = _intervalSeconds.asStateFlow()

    private val _audioState = MutableStateFlow(AudioState())
    val audioState: StateFlow<AudioState> = _audioState.asStateFlow()

    private val audioPlayer = AudioPlaylistPlayer(app) { playing, index, shuffle ->
        _audioState.value = AudioState(index = index, playing = playing, shuffle = shuffle)
    }

    fun load() {
        if (_images.value.isNotEmpty() || _tracks.value.isNotEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            _images.value = MediaLoader.loadImages(context)
            val tracks = MediaLoader.loadAudio(context)
            _tracks.value = tracks
            audioPlayer.setPlaylist(tracks)
        }
    }

    fun nextImage() {
        val size = _images.value.size
        if (size > 0) _index.value = (_index.value + 1) % size
    }

    fun previousImage() {
        val size = _images.value.size
        if (size > 0) _index.value = (_index.value - 1 + size) % size
    }

    fun toggleSlideshow() {
        _playing.value = !_playing.value
    }

    fun setInterval(seconds: Int) {
        _intervalSeconds.value = seconds.coerceIn(1, 60)
    }

    fun toggleAudio() = viewModelScope.launch(Dispatchers.IO) { audioPlayer.toggle() }

    fun nextTrack() = viewModelScope.launch(Dispatchers.IO) { audioPlayer.next() }

    fun previousTrack() = viewModelScope.launch(Dispatchers.IO) { audioPlayer.previous() }

    fun playTrack(position: Int) = viewModelScope.launch(Dispatchers.IO) { audioPlayer.play(position) }

    fun toggleShuffle() = viewModelScope.launch(Dispatchers.IO) { audioPlayer.toggleShuffle() }

    override fun onCleared() {
        audioPlayer.release()
    }
}
