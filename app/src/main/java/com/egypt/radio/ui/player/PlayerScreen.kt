package com.egypt.radio.ui.player

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.egypt.radio.BuildConfig
import com.egypt.radio.R
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.player.PlaybackState
import com.egypt.radio.ui.components.EmptyState
import com.egypt.radio.ui.components.ShimmerItem
import com.egypt.radio.ui.home.HomeViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: HomeViewModel,
    onBackClick: () -> Unit
) {
    val stationSnapshot by viewModel.currentStation.collectAsState()
    val allStations by viewModel.allStations.collectAsState()
    val station = remember(stationSnapshot, allStations) {
        allStations.find { it.id == stationSnapshot?.id } ?: stationSnapshot
    }

    val isPlaying by viewModel.isPlaying.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val sleepTimerRemaining by viewModel.sleepTimerRemaining.collectAsState()

    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl

    var showMenu by remember { mutableStateOf(false) }
    var showStationInfo by remember { mutableStateOf(false) }
    var showSleepTimerMenu by remember { mutableStateOf(false) }
    var showPlaylistSelection by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val artworkColor = rememberArtworkColor(station?.logoUrl)
    val primaryColor by animateColorAsState(
        targetValue = if (artworkColor != Color.Transparent) artworkColor else MaterialTheme.colorScheme.primary,
        animationSpec = tween(600),
        label = "player_accent"
    )

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeight = with(density) { configuration.screenHeightDp.dp.toPx() }
    val offsetY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val current = station
    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetY.snapTo((offsetY.value + dragAmount.y).coerceAtLeast(0f))
                        }
                    },
                    onDragEnd = {
                        if (offsetY.value > screenHeight * 0.2f) {
                            scope.launch {
                                offsetY.animateTo(screenHeight, tween(250))
                                onBackClick()
                                offsetY.snapTo(0f)
                            }
                        } else {
                            scope.launch {
                                offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioLowBouncy))
                            }
                        }
                    }
                )
            }
    ) {
        // Ambient gradient derived from artwork (already contrast-safe for text).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            primaryColor.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        if (current == null) {
            EmptyState(
                icon = Icons.Rounded.PlayArrow,
                title = stringResource(R.string.no_station_selected),
                modifier = Modifier.align(Alignment.Center)
            )
            return@Box
        }

        val displayName = if (isRtl && current.arabicName.isNotEmpty()) current.arabicName else current.name
        val displayCategory =
            if (isRtl && current.arabicCategory.isNotEmpty()) current.arabicCategory else current.category

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.now_playing).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (isRtl) 0.sp else 2.sp
                    )
                    sleepTimerRemaining?.let { SleepTimerBadge(remainingMinutes = it, color = primaryColor) }
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.cd_more),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.add_to_playlist)) },
                            onClick = {
                                showMenu = false
                                showPlaylistSelection = true
                            },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.share)) },
                            onClick = {
                                showMenu = false
                                shareStation(context, current)
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.station_info)) },
                            onClick = {
                                showMenu = false
                                showStationInfo = true
                            },
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sleep_timer)) },
                            onClick = {
                                showMenu = false
                                showSleepTimerMenu = true
                            },
                            leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.report_issue)) },
                            onClick = {
                                showMenu = false
                                showReportDialog = true
                            },
                            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) }
                        )
                        if (current.isUserAdded) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete_station)) },
                                onClick = {
                                    showMenu = false
                                    viewModel.deleteCustomStation(current.id)
                                    viewModel.stop()
                                    onBackClick()
                                },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(0.3f))

            // Artwork
            Box(contentAlignment = Alignment.Center) {
                if (isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(280.dp)
                            .background(primaryColor.copy(alpha = 0.18f), CircleShape)
                    )
                }
                Surface(
                    modifier = Modifier
                        .size(250.dp)
                        .shadow(24.dp, RoundedCornerShape(36.dp), spotColor = primaryColor),
                    shape = RoundedCornerShape(36.dp),
                    color = Color.White
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(current.logoUrl.ifBlank { null })
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.cd_station_logo),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentScale = ContentScale.Fit,
                        loading = { ShimmerItem(modifier = Modifier.fillMaxSize()) },
                        error = { StationLogoFallback() }
                    )
                }
            }

            Spacer(Modifier.weight(0.35f))

            Text(
                text = displayName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                letterSpacing = if (isRtl) 0.sp else (-0.5).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (displayCategory.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = primaryColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = displayCategory.uppercase(),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Live status / error surface
            StatusLine(
                playbackState = playbackState,
                isBuffering = isBuffering,
                isPlaying = isPlaying,
                accent = primaryColor,
                onRetry = { viewModel.retry() }
            )

            Spacer(Modifier.weight(0.25f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.toggleFavorite(current) }) {
                    val isFavorite = current.isFavorite
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(
                            if (isFavorite) R.string.cd_unfavorite else R.string.cd_favorite
                        ),
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Hardware-accurate next/previous: these drive the real queue.
                IconButton(onClick = { viewModel.previous() }, modifier = Modifier.size(56.dp)) {
                    Icon(
                        Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous),
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                PlayButton(
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    color = primaryColor,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.cd_pause else R.string.cd_play
                    ),
                    onClick = { viewModel.togglePlayPause() }
                )

                IconButton(onClick = { viewModel.next() }, modifier = Modifier.size(56.dp)) {
                    Icon(
                        Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                IconButton(
                    onClick = { shareStation(context, current) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = stringResource(R.string.share),
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    if (showStationInfo && station != null) {
        val info = station!!
        AlertDialog(
            onDismissRequest = { showStationInfo = false },
            confirmButton = {
                TextButton(onClick = { showStationInfo = false }) {
                    Text(stringResource(R.string.close))
                }
            },
            title = { Text(stringResource(R.string.station_info)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoItem(
                        label = stringResource(R.string.station_name),
                        value = if (isRtl) info.arabicName.ifEmpty { info.name } else info.name
                    )
                    if (info.tags.isNotBlank()) {
                        InfoItem(label = stringResource(R.string.tags), value = info.tags)
                    }
                    InfoItem(label = stringResource(R.string.stream_url), value = info.streamUrl)
                }
            }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(stringResource(R.string.report_issue)) },
            text = {
                Column {
                    Text(stringResource(R.string.report_broken_stream))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = station?.streamUrl.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showReportDialog = false
                    // Opens the user's mail app with the details pre-filled; no
                    // silent telemetry, nothing leaves the device unless sent.
                    sendReport(context, station)
                }) { Text(stringResource(R.string.send_report)) }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showSleepTimerMenu) {
        val options = listOf(5, 15, 30, 45, 60, 90)
        AlertDialog(
            onDismissRequest = { showSleepTimerMenu = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = primaryColor)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.sleep_timer), fontWeight = FontWeight.Black)
                }
            },
            text = {
                Column {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                        items(options) { minutes ->
                            Surface(
                                onClick = {
                                    viewModel.setSleepTimer(minutes)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.timer_activated, minutes),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    showSleepTimerMenu = false
                                },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        stringResource(R.string.minutes, minutes),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                        item {
                            TextButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    viewModel.setSleepTimer(0)
                                    showSleepTimerMenu = false
                                }
                            ) {
                                Text(
                                    stringResource(R.string.cancel_timer),
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showPlaylistSelection && current != null) {
        AlertDialog(
            onDismissRequest = { showPlaylistSelection = false },
            title = {
                Text(stringResource(R.string.add_station_to_playlist, current.name))
            },
            text = {
                if (playlists.isEmpty()) {
                    Text(stringResource(R.string.no_playlists))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                        items(playlists, key = { it.id }) { playlist ->
                            TextButton(
                                onClick = {
                                    viewModel.addStationToPlaylist(playlist.id, current.id) { added ->
                                        Toast.makeText(
                                            context,
                                            context.getString(
                                                if (added) R.string.added_to_playlist
                                                else R.string.already_in_playlist
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    showPlaylistSelection = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    playlist.name,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistSelection = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun StationLogoFallback() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = Color.LightGray
        )
    }
}

@Composable
private fun StatusLine(
    playbackState: PlaybackState,
    isBuffering: Boolean,
    isPlaying: Boolean,
    accent: Color,
    onRetry: () -> Unit
) {
    when (playbackState) {
        is PlaybackState.Error -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.stream_error_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.stream_error_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = onRetry, shape = RoundedCornerShape(12.dp)) {
                    Text(stringResource(R.string.retry))
                }
            }
        }

        is PlaybackState.AutoRetrying -> {
            Text(
                text = stringResource(
                    R.string.reconnecting,
                    playbackState.attempt,
                    playbackState.maxAttempts
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
        }

        else -> {
            if (isBuffering) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = accent
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.buffering),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                }
            } else if (isPlaying) {
                LiveDot(color = accent)
            }
        }
    }
}

@Composable
private fun LiveDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "live")
    val alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "live_alpha"
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .graphicsLayer { this.alpha = alpha }
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "LIVE",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
fun SleepTimerBadge(remainingMinutes: Int, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = CircleShape,
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(12.dp), tint = color)
            Text(
                text = stringResource(R.string.active_timer, remainingMinutes),
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun InfoItem(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PlayButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    color: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.9f else 1f, label = "play_scale")

    Box(contentAlignment = Alignment.Center) {
        if (isBuffering) {
            CircularProgressIndicator(
                modifier = Modifier.size(92.dp),
                color = color,
                strokeWidth = 4.dp
            )
        }
        Surface(
            modifier = Modifier
                .size(80.dp)
                .scale(scale)
                .shadow(16.dp, CircleShape, spotColor = color)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .semantics { this.contentDescription = contentDescription },
            shape = CircleShape,
            color = color,
            contentColor = Color.White
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (androidx.compose.animation.scaleIn(tween(250)) +
                            androidx.compose.animation.fadeIn())
                            .togetherWith(
                                androidx.compose.animation.scaleOut(tween(250)) +
                                    androidx.compose.animation.fadeOut()
                            )
                    },
                    label = "play_pause_anim"
                ) { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
        }
    }
}

fun shareStation(context: android.content.Context, station: RadioStation) {
    val appName = context.getString(R.string.app_name)
    val shareMessage = context.getString(
        R.string.share_message,
        station.name,
        appName,
        "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
    )
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareMessage)
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(sendIntent, null))
}

/** Pre-fills the user's own mail client; no silent network call. */
private fun sendReport(context: android.content.Context, station: RadioStation?) {
    val body = buildString {
        appendLine("Station: ${station?.name.orEmpty()}")
        appendLine("Stream: ${station?.streamUrl.orEmpty()}")
        appendLine("App version: ${BuildConfig.VERSION_NAME}")
        appendLine()
        appendLine("What went wrong?")
    }
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = android.net.Uri.parse("mailto:")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(BuildConfig.SUPPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, "Stream issue: ${station?.name.orEmpty()}")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, R.string.open_link_failed, Toast.LENGTH_SHORT).show() }
}
