package com.example.photoslideshow

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                SlideshowApp()
            }
        }
    }
}

private fun requiredPermissions(): List<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_AUDIO)
    } else {
        listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

@Composable
private fun SlideshowApp(vm: SlideshowViewModel = viewModel()) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            requiredPermissions().all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasPermission = grants.values.all { it }
    }

    if (!hasPermission) {
        PermissionScreen { permissionLauncher.launch(requiredPermissions().toTypedArray()) }
        return
    }

    SlideshowScreen(vm)
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                "Photo Slideshow needs access to your photos and music to get started.",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onRequest) {
                Text("Grant access")
            }
        }
    }
}

@Composable
private fun SlideshowScreen(vm: SlideshowViewModel) {
    val images by vm.images.collectAsState()
    val index by vm.index.collectAsState()
    val playing by vm.playing.collectAsState()
    val interval by vm.intervalSeconds.collectAsState()
    val tracks by vm.tracks.collectAsState()
    val audioState by vm.audioState.collectAsState()

    var controlsVisible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) { vm.load() }

    LaunchedEffect(playing, index, interval, images.size) {
        if (playing && images.size > 1) {
            delay(interval * 1000L)
            vm.nextImage()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures { controlsVisible = !controlsVisible }
            }
    ) {
        if (images.isEmpty()) {
            Text(
                "No photos found on this device",
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            Crossfade(
                targetState = index % images.size,
                animationSpec = tween(800),
                label = "slideshow"
            ) { slideIndex ->
                AsyncImage(
                    model = images[slideIndex],
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ControlsOverlay(
                imageCount = images.size,
                index = index,
                playing = playing,
                interval = interval,
                tracks = tracks,
                audioState = audioState,
                onPrevious = vm::previousImage,
                onToggle = vm::toggleSlideshow,
                onNext = vm::nextImage,
                onIntervalChange = vm::setInterval,
                onToggleAudio = vm::toggleAudio,
                onNextTrack = vm::nextTrack,
                onPreviousTrack = vm::previousTrack,
                onToggleShuffle = vm::toggleShuffle,
                onPlayTrack = vm::playTrack
            )
        }
    }
}

@Composable
private fun ControlsOverlay(
    imageCount: Int,
    index: Int,
    playing: Boolean,
    interval: Int,
    tracks: List<Track>,
    audioState: AudioState,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onIntervalChange: (Int) -> Unit,
    onToggleAudio: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPlayTrack: (Int) -> Unit
) {
    Surface(
        color = Color.Black.copy(alpha = 0.65f),
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Photo ${if (imageCount == 0) 0 else (index % imageCount) + 1}/$imageCount",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge
                )
                IconButton(onClick = onPrevious, enabled = imageCount > 0) {
                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Previous photo")
                }
                IconButton(onClick = onToggle, enabled = imageCount > 0) {
                    Icon(
                        if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play or pause slideshow"
                    )
                }
                IconButton(onClick = onNext, enabled = imageCount > 0) {
                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Next photo")
                }
            }

            Text("$interval s per photo", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = interval.toFloat(),
                onValueChange = { onIntervalChange(it.toInt().coerceIn(1, 60)) },
                valueRange = 1f..60f,
                steps = 58,
                enabled = imageCount > 0
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.3f))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MusicNote, contentDescription = null)
                Text(
                    "Playlist (${tracks.size})",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge
                )
                IconButton(onClick = onToggleShuffle, enabled = tracks.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (audioState.shuffle) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                IconButton(onClick = onPreviousTrack, enabled = tracks.isNotEmpty()) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous track")
                }
                IconButton(onClick = onToggleAudio, enabled = tracks.isNotEmpty()) {
                    Icon(
                        if (audioState.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play or pause music"
                    )
                }
                IconButton(onClick = onNextTrack, enabled = tracks.isNotEmpty()) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next track")
                }
            }

            if (tracks.isNotEmpty()) {
                LazyColumn(Modifier.heightIn(max = 180.dp)) {
                    itemsIndexed(tracks) { position, track ->
                        val isCurrent = position == audioState.index
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onPlayTrack(position) }
                                .padding(vertical = 6.dp)
                        ) {
                            Text(
                                track.title,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                track.artist,
                                color = Color.White.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else {
                Text(
                    "No audio files found",
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
