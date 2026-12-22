package top.aimusicbattle.radio

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import top.aimusicbattle.radio.player.PlaybackService
import top.aimusicbattle.radio.ui.RadioViewModel
import top.aimusicbattle.radio.ui.UiState

class MainActivity : ComponentActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val viewModel: RadioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFD946EF),
                secondary = Color(0xFF8B5CF6),
                background = Color(0xFF0B0D12),
                surface = Color(0xFF141821),
                onBackground = Color(0xFFF3F4F6),
                onSurface = Color(0xFFF3F4F6)
            )) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0B0D12)) {
                    RadioApp(viewModel = viewModel, controllerProvider = { controller })
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            controller = future.get()
        }, MoreExecutors.directExecutor())
    }

    override fun onStop() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        super.onStop()
    }
}

@Composable
fun RadioApp(viewModel: RadioViewModel, controllerProvider: () -> MediaController?) {
    val state by viewModel.state.collectAsState()
    when (val s = state) {
        is UiState.Loading -> LoadingScreen()
        is UiState.Error -> ErrorScreen(message = s.message, onRetry = { viewModel.load() })
        is UiState.Ready -> PlayerScreen(songs = s.songs, controllerProvider = controllerProvider)
    }
}

@Composable
fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color(0xFFD946EF))
            Spacer(Modifier.height(16.dp))
            Text("Loading radio...", color = Color(0xFFB8C0CC))
        }
    }
}

@Composable
fun ErrorScreen(message: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Couldn't load radio", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(message, color = Color(0xFFB8C0CC))
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD946EF))) {
                Text("Retry")
            }
        }
    }
}

@Composable
fun PlayerScreen(songs: List<top.aimusicbattle.radio.data.Song>, controllerProvider: () -> MediaController?) {
    var isPlaying by remember { mutableStateOf(false) }
    var currentIndex by remember { mutableStateOf(0) }
    var position by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var loadedForController by remember { mutableStateOf<MediaController?>(null) }

    fun sync(c: MediaController?) {
        if (c == null) return
        isPlaying = c.isPlaying
        currentIndex = if (c.currentMediaItemIndex >= 0) c.currentMediaItemIndex else 0
        position = c.currentPosition.coerceAtLeast(0L)
        duration = c.duration.coerceAtLeast(0L)
    }

    // Poll player state
    LaunchedEffect(songs) {
        while (true) {
            val c = controllerProvider()
            if (c != null) {
                if (loadedForController !== c) {
                    // Load playlist once per controller
                    val items = songs.map { song ->
                        MediaItem.Builder()
                            .setMediaId(song.id)
                            .setUri(song.audioUrl)
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(song.title)
                                    .setArtist(song.artist)
                                    .setArtworkUri(android.net.Uri.parse(song.coverUrl))
                                    .build()
                            )
                            .build()
                    }
                    c.setMediaItems(items)
                    c.prepare()
                    c.playWhenReady = false
                    c.repeatMode = Player.REPEAT_MODE_OFF
                    c.shuffleModeEnabled = false
                    loadedForController = c
                }
                sync(c)
            }
            delay(500)
        }
    }

    val current = songs.getOrNull(currentIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A1025), Color(0xFF0B0D12))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "AI MUSIC BATTLE",
            color = Color(0xFFD946EF),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )
        Text(
            text = "Radio",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Most listened playlist • ${songs.size} tracks",
            color = Color(0xFFB8C0CC),
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Now playing card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF171B24)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (current != null) {
                    AsyncImage(
                        model = current.coverUrl,
                        contentDescription = current.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF222836))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(current.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(current.artist, color = Color(0xFFD0A3F7), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Box(Modifier.size(160.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF222836)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFF6B7280), modifier = Modifier.size(56.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("No track selected", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }

                val dur = if (duration > 0) duration else 1L
                Slider(
                    value = position.coerceAtMost(dur).toFloat(),
                    onValueChange = { newPos -> controllerProvider()?.seekTo(newPos.toLong()) },
                    valueRange = 0f..dur.toFloat(),
                    modifier = Modifier.height(36.dp),
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFD946EF), activeTrackColor = Color(0xFFD946EF), inactiveTrackColor = Color(0xFF3A3F4B))
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatMs(position), color = Color(0xFF9CA3AF), fontSize = 12.sp)
                    Text(formatMs(duration), color = Color(0xFF9CA3AF), fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(onClick = { controllerProvider()?.seekToPreviousMediaItem() }) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    FilledIconButton(
                        onClick = {
                            val c = controllerProvider() ?: return@FilledIconButton
                            if (c.isPlaying) c.pause() else c.play()
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFD946EF)),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    IconButton(onClick = { controllerProvider()?.seekToNextMediaItem() }) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Playlist", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(6.dp))
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                val active = index == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) Color(0xFF2A1B3D) else Color(0xFF141821))
                        .clickable {
                            val c = controllerProvider() ?: return@clickable
                            c.seekToDefaultPosition(index)
                            c.play()
                        }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${index + 1}",
                        color = if (active) Color(0xFFD946EF) else Color(0xFF8A93A3),
                        fontSize = 12.sp,
                        modifier = Modifier.width(28.dp)
                    )
                    AsyncImage(
                        model = song.coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF222836))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(song.title, color = if (active) Color(0xFFF0D9FF) else Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artist, color = Color(0xFF9CA3AF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (active && isPlaying) {
                        Text("PLAYING", color = Color(0xFFD946EF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

fun formatMs(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}
