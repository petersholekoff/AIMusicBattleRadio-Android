package top.aimusicbattle.radio

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.delay
import top.aimusicbattle.radio.data.Song
import top.aimusicbattle.radio.player.PlaybackService
import top.aimusicbattle.radio.player.friendlyPlaybackError
import top.aimusicbattle.radio.ui.RadioViewModel
import top.aimusicbattle.radio.ui.UiState
import top.aimusicbattle.radio.util.formatMs
import top.aimusicbattle.radio.util.formatPlayCount

class MainActivity : ComponentActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller by mutableStateOf<MediaController?>(null)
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
                    RadioApp(viewModel = viewModel, controller = controller, onExit = { exitApp() })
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
            // Ignore a future that was released by onStop, or a failed connection.
            if (controllerFuture === future && !future.isCancelled) {
                controller = runCatching { future.get() }.getOrNull()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onStop() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        super.onStop()
    }

    /** Stops playback, removes the notification and closes the app's task. */
    private fun exitApp() {
        startService(Intent(this, PlaybackService::class.java).setAction(PlaybackService.ACTION_EXIT))
        finishAndRemoveTask()
    }
}

@Composable
fun RadioApp(viewModel: RadioViewModel, controller: MediaController?, onExit: () -> Unit) {
    val state by viewModel.state.collectAsState()
    when (val s = state) {
        is UiState.Loading -> LoadingScreen()
        is UiState.Error -> ErrorScreen(message = s.message, onRetry = { viewModel.load() })
        is UiState.Ready -> PlayerScreen(songs = s.songs, controller = controller, onExit = onExit)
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
fun PlayerScreen(songs: List<Song>, controller: MediaController?, onExit: () -> Unit) {
    var isPlaying by remember { mutableStateOf(false) }
    var playWhenReady by remember { mutableStateOf(false) }
    var playbackState by remember { mutableIntStateOf(Player.STATE_IDLE) }
    var currentId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showExitDialog by remember { mutableStateOf(false) }

    DisposableEffect(controller, songs) {
        if (controller == null) return@DisposableEffect onDispose {}

        // Load the playlist only if the service has none, so returning to the app
        // or rotating the screen doesn't interrupt what is already playing.
        if (controller.mediaItemCount == 0) {
            controller.setMediaItems(songs.map { it.toMediaItem() })
            controller.prepare()
        }

        fun sync() {
            isPlaying = controller.isPlaying
            playWhenReady = controller.playWhenReady
            playbackState = controller.playbackState
            currentId = controller.currentMediaItem?.mediaId
            // Clear a stale error once playback is actually ready again.
            if (controller.playbackState == Player.STATE_READY) {
                errorMessage = null
            }
        }
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) = sync()

            override fun onPlayerError(error: PlaybackException) {
                // The service skips broken tracks by moving to the next item first,
                // so an error that leaves the player idle is the one worth showing.
                if (controller.playbackState == Player.STATE_IDLE) {
                    errorMessage = friendlyPlaybackError(error.errorCode)
                }
            }
        }
        controller.addListener(listener)
        controller.playerError?.takeIf { controller.playbackState == Player.STATE_IDLE }?.let {
            errorMessage = friendlyPlaybackError(it.errorCode)
        }
        sync()
        onDispose { controller.removeListener(listener) }
    }

    val current = remember(songs, currentId) { songs.find { it.id == currentId } }
    val showPause = playWhenReady && playbackState != Player.STATE_ENDED && playbackState != Player.STATE_IDLE
    val buffering = showPause && playbackState == Player.STATE_BUFFERING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A1025), Color(0xFF0B0D12))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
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
            }
            TextButton(onClick = { showExitDialog = true }) {
                Icon(
                    Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = Color(0xFFB8C0CC),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Exit",
                    color = Color(0xFFB8C0CC),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Text(
            text = "All songs • ranked by plays • ${songs.size} tracks",
            color = Color(0xFFB8C0CC),
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (errorMessage != null) {
            Surface(
                color = Color(0xFF3B1622),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { errorMessage = null }) {
                        Text("Dismiss", color = Color(0xFFFCA5A5), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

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
                        contentDescription = current.displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF222836))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(current.displayTitle, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(current.artist, color = Color(0xFFD0A3F7), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Box(Modifier.size(160.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF222836)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFF6B7280), modifier = Modifier.size(56.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("No track selected", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }

                PlaybackProgress(controller, isPlaying)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(
                        onClick = {
                            val c = controller ?: return@IconButton
                            // Restart the current track when past 3 s, otherwise go to the previous one.
                            c.seekToPrevious()
                            if (c.playbackState == Player.STATE_IDLE) c.prepare()
                        },
                        enabled = controller != null
                    ) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    FilledIconButton(
                        onClick = {
                            val c = controller ?: return@FilledIconButton
                            if (showPause) {
                                c.pause()
                            } else {
                                // play() alone does nothing after an error or at the end of the list.
                                if (c.playbackState == Player.STATE_ENDED) c.seekToDefaultPosition(0)
                                if (c.playbackState == Player.STATE_IDLE) c.prepare()
                                c.play()
                            }
                        },
                        enabled = controller != null,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color(0xFFD946EF),
                            disabledContainerColor = Color(0xFF4A2A55)
                        ),
                        modifier = Modifier
                            .size(56.dp)
                            .semantics { contentDescription = if (showPause) "Pause" else "Play" }
                    ) {
                        when {
                            buffering -> CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            else -> Icon(
                                if (showPause) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val c = controller ?: return@IconButton
                            c.seekToNextMediaItem()
                            if (c.playbackState == Player.STATE_IDLE) c.prepare()
                        },
                        enabled = controller != null
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Playlist", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(6.dp))
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(songs, key = { _, s -> s.id.orEmpty() }) { index, song ->
                val active = song.id == currentId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) Color(0xFF2A1B3D) else Color(0xFF141821))
                        .clickable(enabled = controller != null) {
                            val c = controller ?: return@clickable
                            // The service may still hold an older playlist than the one shown.
                            if (index < c.mediaItemCount && c.getMediaItemAt(index).mediaId == song.id) {
                                c.seekToDefaultPosition(index)
                            } else {
                                c.setMediaItems(songs.map { it.toMediaItem() }, index, 0L)
                            }
                            c.prepare()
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
                        Text(song.displayTitle, color = if (active) Color(0xFFF0D9FF) else Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artist, color = Color(0xFF9CA3AF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    when {
                        active && isPlaying -> Text(
                            "PLAYING",
                            color = Color(0xFFD946EF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        song.playCount > 0 -> Text(
                            "${formatPlayCount(song.playCount)} plays",
                            color = Color(0xFF6B7280),
                            fontSize = 10.sp
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = Color(0xFF171B24),
            title = { Text("Exit radio?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Playback will stop and the media notification will be removed.", color = Color(0xFFB8C0CC)) },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onExit()
                }) {
                    Text("Exit", color = Color(0xFFD946EF), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Cancel", color = Color(0xFFB8C0CC))
                }
            }
        )
    }
}

/** Kept separate so the position ticks don't recompose the whole screen. */
@Composable
private fun PlaybackProgress(controller: MediaController?, isPlaying: Boolean) {
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var dragPosition by remember { mutableStateOf<Float?>(null) }

    fun update() {
        position = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
        duration = controller?.duration?.coerceAtLeast(0L) ?: 0L
    }

    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) = update()
        }
        controller?.addListener(listener)
        update()
        onDispose { controller?.removeListener(listener) }
    }

    // Poll only while audio is actually playing.
    LaunchedEffect(controller, isPlaying) {
        while (isPlaying) {
            update()
            delay(500)
        }
    }

    val max = duration.coerceAtLeast(1L).toFloat()
    val shown = (dragPosition ?: position.toFloat()).coerceIn(0f, max)

    Slider(
        value = shown,
        onValueChange = { dragPosition = it },
        onValueChangeFinished = {
            dragPosition?.let { controller?.seekTo(it.toLong()) }
            dragPosition = null
            update()
        },
        valueRange = 0f..max,
        modifier = Modifier.height(36.dp),
        colors = SliderDefaults.colors(thumbColor = Color(0xFFD946EF), activeTrackColor = Color(0xFFD946EF), inactiveTrackColor = Color(0xFF3A3F4B))
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatMs(shown.toLong()), color = Color(0xFF9CA3AF), fontSize = 12.sp)
        Text(formatMs(duration), color = Color(0xFF9CA3AF), fontSize = 12.sp)
    }
}

private fun Song.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.orEmpty())
        .setUri(audioUrl)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(displayTitle)
                .setArtist(artist)
                .setArtworkUri(Uri.parse(coverUrl))
                .build()
        )
        .build()
