package com.example.photoslideshow

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlin.random.Random

class AudioPlaylistPlayer(
    context: Context,
    private val onStateChange: (playing: Boolean, index: Int, shuffle: Boolean) -> Unit
) {
    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null
    private var playlist: List<Track> = emptyList()
    private var currentIndex = -1
    private var isPlaying = false
    private var shuffle = false

    fun setPlaylist(tracks: List<Track>) {
        playlist = tracks
        if (currentIndex >= tracks.size) {
            release()
            currentIndex = -1
            emit()
        }
    }

    fun play(index: Int) {
        if (playlist.isEmpty()) return
        currentIndex = ((index % playlist.size) + playlist.size) % playlist.size
        startCurrent()
    }

    fun toggle() {
        val current = player
        when {
            current == null -> if (playlist.isNotEmpty()) play(if (currentIndex < 0) 0 else currentIndex)
            current.isPlaying -> {
                current.pause()
                isPlaying = false
                emit()
            }
            else -> {
                current.start()
                isPlaying = true
                emit()
            }
        }
    }

    fun next() {
        if (playlist.isEmpty()) return
        val target = if (shuffle && playlist.size > 1) {
            var candidate = currentIndex
            while (candidate == currentIndex) {
                candidate = Random.nextInt(playlist.size)
            }
            candidate
        } else {
            currentIndex + 1
        }
        play(target)
    }

    fun previous() {
        if (playlist.isEmpty()) return
        play(if (currentIndex <= 0) playlist.size - 1 else currentIndex - 1)
    }

    fun toggleShuffle() {
        shuffle = !shuffle
        emit()
    }

    fun release() {
        player?.release()
        player = null
        isPlaying = false
    }

    private fun startCurrent() {
        player?.release()
        isPlaying = false
        val mediaPlayer = MediaPlayer()
        player = mediaPlayer
        mediaPlayer.apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setDataSource(appContext, playlist[currentIndex].uri)
            setOnPreparedListener { prepared ->
                if (prepared === player) {
                    prepared.start()
                    isPlaying = true
                    emit()
                }
            }
            setOnCompletionListener { completed ->
                if (completed === player) next()
            }
            setOnErrorListener { errored, _, _ ->
                if (errored === player) {
                    isPlaying = false
                    emit()
                }
                true
            }
            prepareAsync()
        }
        emit()
    }

    private fun emit() = onStateChange(isPlaying, currentIndex, shuffle)
}
