package com.egypt.radio.ui.player

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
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
import com.egypt.radio.ui.components.ArtworkBackdrop
import com.egypt.radio.ui.components.artworkUrlFor
import com.egypt.radio.ui.components.EmptyState
import com.egypt.radio.ui.components.GlassSurface
import com.egypt.radio.ui.components.Waveform
import com.egypt.radio.ui.player.rememberArtworkColor
import com.egypt.radio.ui.home.HomeViewModel
import com.egypt.radio.ui.theme.deepTone
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Now-playing screen.
 *
 * Visual language: full-bleed artwork-tinted gradient, an artwork card that
 * rises on play, glass transport controls docked at the bottom, and a live
 * waveform instead of a decorative spinner. Behaviour (queue, retry,
 * sleep timer, share, report) is unchanged.
 */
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
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var showMenu by remember { mutableStateOf(false) }
    var showStationInfo by remember { mutableStateOf(false) }
    var showSleepTimerMenu by remember { mutableStateOf(false) }
    var showPlaylistSelection by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val artworkColor = rememberArtworkColor(station?.logoUrl)
    val accent by animateColorAsState(
        targetValue = if (artworkColor != Color.Transparent) {
            artworkColor
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(700),
        label = "accent"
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
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetY.snapTo((offsetY.value + dragAmount.y).coerceAtLeast(0f))
                        }
                    },
                    onDragEnd = {
                        if (offsetY.value > screenHeight * 0.18f) {
                            scope.launch {
                                offsetY.animateTo(screenHeight, tween(220))
                                onBackClick()
                                offsetY.snapTo(0f)
                            }
                        } else {
                            scope.launch {
                                offsetY.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioLowBouncy)
                                )
                            }
                        }
                    }
                )
            }
    ) {
        // ------------------------------------------------ background
        val background = MaterialTheme.colorScheme.background
        // Opaque base first: the player is an overlay, so any transparency here
        // would let the screen behind it show through.
        Box(
            Modifier
                .fillMaxSize()
                .background(background)
        )

        // Blurred artwork backdrop. Blurred copy of the station's own image,
        // with a scrim so the glass panels and text stay legible.
        ArtworkBackdrop(
            logoUrl = current?.let { artworkUrlFor(it) },
            fallbackColors = listOf(
                accent.deepTone(0.45f),
                background,
                background
            ),
            blurRadius = if (isPlaying) 46.dp else 34.dp
        )

        if (current == null) {
            EmptyState(
                icon = Icons.Rounded.PlayArrow,
                title = stringResource(R.string.no_station_selected),
                modifier = Modifier.align(Alignment.Center)
            )
            return@Box
        }

        val displayName =
            if (isRtl && current.arabicName.isNotEmpty()) current.arabicName else current.name
        val displayCategory =
            if (isRtl && current.arabicCategory.isNotEmpty()) current.arabicCategory else current.category

        // ------------------------------------------------ foreground
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(onClick = onBackClick) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.now_playing),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                        letterSpacing = if (isRtl) 0.sp else 2.sp
                    )
                    sleepTimerRemaining?.let {
                        SleepTimerBadge(remainingMinutes = it, color = accent)
                    }
                }

                Box {
                    GlassIconButton(onClick = { showMenu = true }) {
                        Icon(
                            Icons.Rounded.MoreHoriz,
                            contentDescription = stringResource(R.string.cd_more),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.add_to_playlist)) },
                            onClick = { showMenu = false; showPlaylistSelection = true },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null) }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.share)) },
                            onClick = { showMenu = false; shareStation(context, current) },
                            leadingIcon = { Icon(Icons.Default.Share, null) }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.station_info)) },
                            onClick = { showMenu = false; showStationInfo = true },
                            leadingIcon = { Icon(Icons.Default.Info, null) }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sleep_timer)) },
                            onClick = { showMenu = false; showSleepTimerMenu = true },
                            leadingIcon = { Icon(Icons.Default.Timer, null) }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.report_issue)) },
                            onClick = { showMenu = false; showReportDialog = true },
                            leadingIcon = { Icon(Icons.Default.Refresh, null) }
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
                                leadingIcon = { Icon(Icons.Default.Delete, null) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(0.55f))

            // Artwork card
            ArtworkCard(
                logoUrl = artworkUrlFor(current).orEmpty(),
                accent = accent,
                isPlaying = isPlaying,
                accentAlpha = accent.copy(alpha = 1f),
                modifier = Modifier.fillMaxWidth(0.74f)
            )

            Spacer(Modifier.weight(0.5f))

            // Title block
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                if (displayCategory.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    StatusPill(text = displayCategory.uppercase(), accent = accent)
                }
            }

            Spacer(Modifier.height(18.dp))

            Waveform(
                isPlaying = isPlaying && playbackState !is PlaybackState.Error,
                color = accent,
                height = 56.dp
            )

            StatusLine(
                playbackState = playbackState,
                isBuffering = isBuffering,
                isPlaying = isPlaying,
                accent = accent,
                onRetry = { viewModel.retry() }
            )

            Spacer(Modifier.weight(0.4f))

            // Transport dock
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(34.dp),
                tint = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(Modifier.padding(vertical = 16.dp, horizontal = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GhostAction(
                            icon = if (current.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            description = stringResource(
                                if (current.isFavorite) R.string.cd_unfavorite else R.string.cd_favorite
                            ),
                            tint = if (current.isFavorite) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            },
                            onClick = { viewModel.toggleFavorite(current) }
                        )

                        SkipButton(
                            icon = Icons.Rounded.SkipPrevious,
                            description = stringResource(R.string.cd_previous),
                            onClick = { viewModel.previous() }
                        )

                        BigPlayButton(
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            accent = accent,
                            description = stringResource(
                                if (isPlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            onClick = { viewModel.togglePlayPause() }
                        )

                        SkipButton(
                            icon = Icons.Rounded.SkipNext,
                            description = stringResource(R.string.cd_next),
                            onClick = { viewModel.next() }
                        )

                        GhostAction(
                            icon = Icons.Default.Share,
                            description = stringResource(R.string.share),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            onClick = { shareStation(context, current) }
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiveDot(color = accent, active = isPlaying)
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- dialogs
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
                    Icon(Icons.Default.Timer, contentDescription = null, tint = accent)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.sleep_timer), fontWeight = FontWeight.Bold)
                }
            },
            text = {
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
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.minutes, minutes),
                                    fontWeight = FontWeight.SemiBold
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
            },
            confirmButton = {}
        )
    }

    if (showPlaylistSelection && current != null) {
        AlertDialog(
            onDismissRequest = { showPlaylistSelection = false },
            title = { Text(stringResource(R.string.add_station_to_playlist, current.name)) },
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

// ---------------------------------------------------------------------------
// Pieces
// ---------------------------------------------------------------------------

@Composable
private fun ArtworkCard(
    logoUrl: String,
    accent: Color,
    isPlaying: Boolean,
    accentAlpha: Color,
    modifier: Modifier = Modifier
) {
    // No hard-coded dp here: the card is a square sized from the width the
    // caller gives it, so narrow and short screens both fit.
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val side = maxWidth.coerceAtLeast(120.dp)
        val corner = side * 0.14f
        val glowAlpha = if (isPlaying) 0.55f else 0.30f

        Box(
            modifier = Modifier
                .size(side * 1.16f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentAlpha.copy(alpha = 0.32f * glowAlpha),
                            accentAlpha.copy(alpha = 0.10f * glowAlpha),
                            Color.Transparent
                        )
                    )
                )
        )

        val spin by rememberInfiniteTransition(label = "ring").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring_spin"
        )

        Canvas(
            modifier = Modifier
                .size(side * 1.10f)
                .rotate(if (isPlaying) spin else 0f)
        ) {
            val stroke = 2.5.dp.toPx()
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        accent.copy(alpha = 0f),
                        accent.copy(alpha = 0.55f),
                        accent.copy(alpha = 0f),
                        accent.copy(alpha = 0.35f),
                        accent.copy(alpha = 0f)
                    )
                ),
                radius = size.minDimension / 2f - stroke,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
            )
        }

        Surface(
            modifier = Modifier
                .size(side)
                .shadow(
                    elevation = if (isPlaying) 30.dp else 16.dp,
                    shape = RoundedCornerShape(corner),
                    spotColor = accent.copy(alpha = 0.75f)
                ),
            shape = RoundedCornerShape(corner),
            color = Color(0xFFFCFBF9)
        ) {
            Box(Modifier.fillMaxSize()) {
                // Artwork fills the card. Logos are usually square with
                // transparent padding, so the image is inset rather than
                // cropped - cropping would cut the wordmark.
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(logoUrl.ifBlank { null })
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.cd_station_logo),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(side * 0.09f),
                    contentScale = ContentScale.Fit,
                    loading = { LogoPlaceholder(accent = accent, side = side) },
                    // Broken/hotlink-protected artwork falls back to a branded
                    // tile rather than an empty white card.
                    error = { LogoPlaceholder(accent = accent, side = side) }
                )

                // A whisper of the accent across the bottom edge ties the card
                // to the blurred backdrop behind it.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.75f to Color.Transparent,
                                1f to accent.copy(alpha = 0.10f)
                            )
                        )
                )
            }
        }
    }
}
@Composable
private fun StatusPill(text: String, accent: Color) {
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun GlassIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    GlassSurface(
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        tint = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun SkipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.85f else 1f, label = "skip_scale")

    Box(
        modifier = Modifier
            .size(52.dp)
            .scale(scale)
            .clip(CircleShape)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            modifier = Modifier.size(34.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun GhostAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun BigPlayButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    accent: Color,
    description: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "play_scale"
    )
    val pulse = rememberInfiniteTransition(label = "pulse")
    val glow by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "glow"
    )

    Box(contentAlignment = Alignment.Center) {
        if (isPlaying) {
            Box(
                Modifier
                    .size(92.dp)
                    .graphicsLayer { scaleX = glow; scaleY = glow; alpha = 0.35f }
                    .background(accent, CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .size(72.dp)
                .scale(scale)
                .shadow(18.dp, CircleShape, spotColor = accent)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(accent, accent.deepTone(0.72f))
                    )
                )
                .semantics { contentDescription = description }
                .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
            contentAlignment = Alignment.Center
        ) {
            if (isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(30.dp),
                    color = Color.White,
                    strokeWidth = 3.dp
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
    }
}

/**
 * Shown while the favicon loads and whenever it fails. Stations whose logo URL
 * is dead used to render a blank white card in the middle of the player, which
 * read as a rendering bug; this keeps the artwork slot intentional.
 */
@Composable
private fun LogoPlaceholder(accent: Color, side: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.22f),
                        accent.copy(alpha = 0.06f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Radio,
            contentDescription = null,
            modifier = Modifier.size(side * 0.28f),
            tint = accent.copy(alpha = 0.65f)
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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 10.dp)
            ) {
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
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(onClick = onRetry, shape = RoundedCornerShape(50)) {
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
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        else -> {
            if (isBuffering) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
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
                Box(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun LiveDot(color: Color, active: Boolean) {
    val transition = rememberInfiniteTransition(label = "live")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "live_alpha"
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(7.dp)
                .graphicsLayer { this.alpha = if (active) alpha else 0.4f }
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = "LIVE",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color.copy(alpha = if (active) 1f else 0.5f)
        )
    }
}

@Composable
fun SleepTimerBadge(remainingMinutes: Int, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f)),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.Timer,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = color
            )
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
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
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
