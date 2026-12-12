package com.egypt.radio.ui.player

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.egypt.radio.ui.components.SignalDots
import com.egypt.radio.ui.components.TuneRuler
import com.egypt.radio.ui.components.pseudoFrequencyFor
import com.egypt.radio.ui.home.HomeViewModel
import com.egypt.radio.ui.theme.EyebrowStyle
import com.egypt.radio.ui.theme.NeedleRed
import com.egypt.radio.ui.theme.Radii
import com.egypt.radio.ui.theme.readoutStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Now-playing screen, built as a physical radio.
 *
 * One white card holds the "display" (scale, giant tabular readout, station
 * name) and a blue control panel holds the tuning ruler and the transport
 * keys. Everything is a rounded rectangle drawn in flat fills; the only
 * saturated colour is the panel blue, plus the red needle.
 *
 * Behaviour (queue, retry, sleep timer, share, report, drag-to-dismiss) is
 * unchanged from the previous iteration.
 */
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

    // The skin keeps one saturated colour. Artwork tinting made the page muddy,
    // so the accent is fixed; the needle carries station identity instead.
    val accent = MaterialTheme.colorScheme.primary
    val panel = MaterialTheme.colorScheme.primary
    val onPanel = MaterialTheme.colorScheme.onPrimary

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeight = with(density) { configuration.screenHeightDp.dp.toPx() }
    val offsetY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val current = station

    // Dial positions: the current station plus its neighbours, so dragging the
    // ruler can hop between them.
    val dialStations = remember(allStations) { allStations.map { pseudoFrequencyFor(it.id) } }
    val currentFrequency = remember(current?.id) {
        current?.let { pseudoFrequencyFor(it.id) } ?: 88.5f
    }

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
        // Desk background - opaque, so nothing behind the overlay can bleed in.
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---------------------------------------------------- top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KeyButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    description = stringResource(R.string.cd_back),
                    onClick = onBackClick
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.now_playing).uppercase(),
                        style = EyebrowStyle,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f)
                    )
                    sleepTimerRemaining?.let {
                        SleepTimerBadge(remainingMinutes = it, color = accent)
                    }
                }

                Box {
                    KeyButton(
                        icon = Icons.Rounded.MoreHoriz,
                        description = stringResource(R.string.cd_more),
                        onClick = { showMenu = true }
                    )
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        shape = RoundedCornerShape(Radii.inner.dp),
                        containerColor = MaterialTheme.colorScheme.surface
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

            // ---------------------------------------------------- the radio
            // Card + blue panel are one unit: the white display sits on top of
            // the blue body, exactly like the reference widget.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(Radii.card.dp),
                        ambientColor = Color.Black.copy(alpha = 0.10f),
                        spotColor = Color.Black.copy(alpha = 0.16f)
                    )
                    .clip(RoundedCornerShape(Radii.card.dp))
                    .background(panel)
            ) {
                // ---------------- white display
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(
                        bottomStart = Radii.card.dp,
                        bottomEnd = Radii.card.dp,
                        topStart = Radii.card.dp,
                        topEnd = Radii.card.dp
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = displayCategory.ifBlank { stringResource(R.string.app_name) }
                                .uppercase(),
                            style = EyebrowStyle,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(Modifier.height(2.dp))

                        // Giant readout with the leading digit dimmed, like a
                        // real tuner that pads to three digits.
                        FrequencyReadout(
                            frequency = currentFrequency,
                            color = MaterialTheme.colorScheme.onSurface,
                            mutedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                        )

                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )

                        Spacer(Modifier.height(10.dp))
                        SignalDots(
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 24.dp),
                            active = isPlaying
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                }

                // ---------------- blue control panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(panel)
                        .padding(top = 6.dp, bottom = 14.dp)
                ) {
                    TuneRuler(
                        stationFrequency = currentFrequency,
                        stations = dialStations,
                        accent = onPanel,
                        tickColor = onPanel.copy(alpha = 0.55f),
                        labelColor = onPanel.copy(alpha = 0.75f),
                        needleColor = NeedleRed,
                        height = 66.dp,
                        onTune = { target ->
                            // Find the station nearest the requested frequency and
                            // jump to it, so the dial is a navigation control.
                            val nearest = allStations.minByOrNull { s ->
                                kotlin.math.abs(pseudoFrequencyFor(s.id) - target)
                            }
                            if (nearest != null && nearest.id != current.id) {
                                viewModel.onStationClick(nearest)
                            }
                        }
                    )

                    Spacer(Modifier.height(4.dp))

                    TransportKeys(
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        panel = panel,
                        onPanel = onPanel,
                        onPrevious = { viewModel.previous() },
                        onPlayPause = { viewModel.togglePlayPause() },
                        onNext = { viewModel.next() }
                    )

                    Spacer(Modifier.height(10.dp))

                    SecondaryKeys(
                        isFavorite = current.isFavorite,
                        onPanel = onPanel,
                        onFavorite = { viewModel.toggleFavorite(current) },
                        onShare = { shareStation(context, current) },
                        onInfo = { showStationInfo = true },
                        onSleep = { showSleepTimerMenu = true }
                    )
                }
            }

            Spacer(Modifier.weight(0.25f))

            StatusLine(
                playbackState = playbackState,
                isBuffering = isBuffering,
                isPlaying = isPlaying,
                accent = accent,
                onRetry = { viewModel.retry() }
            )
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
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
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
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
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
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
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

/**
 * Three-digit tuner readout: "088.5". The leading zero is dimmed so the number
 * reads as a mechanical counter rather than a sentence.
 */
@Composable
private fun FrequencyReadout(
    frequency: Float,
    color: Color,
    mutedColor: Color
) {
    val text = formatReadout(frequency)
    val size = 58.sp
    val style = readoutStyle(size)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = text.take(1), style = style, color = mutedColor)
        Text(text = text.drop(1), style = style, color = color)
    }
}

private fun formatReadout(frequency: Float): String {
    val oneDecimal = (frequency * 10).roundToInt() / 10f
    val whole = oneDecimal.toInt()
    val tenth = ((oneDecimal - whole) * 10).roundToInt()
    return "%03d.%d".format(whole, tenth)
}

/** Large square-ish key on the blue panel: previous / play / next. */
@Composable
private fun TransportKeys(
    isPlaying: Boolean,
    isBuffering: Boolean,
    panel: Color,
    onPanel: Color,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PanelKey(
            modifier = Modifier.weight(1f),
            onClick = onPrevious,
            description = stringResource(R.string.cd_previous)
        ) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = null,
                tint = onPanel,
                modifier = Modifier.size(30.dp)
            )
        }

        PanelKey(
            modifier = Modifier.weight(1.55f),
            onClick = onPlayPause,
            description = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
            emphasised = true,
            panel = panel
        ) {
            if (isBuffering) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    strokeWidth = 2.5.dp,
                    color = onPanel
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = onPanel,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        PanelKey(
            modifier = Modifier.weight(1f),
            onClick = onNext,
            description = stringResource(R.string.cd_next)
        ) {
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = null,
                tint = onPanel,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

/**
 * A key on the blue panel. Slightly lighter than the panel, with a subtle
 * press-in scale - the reference's keys read as physical buttons.
 */
@Composable
private fun PanelKey(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    description: String,
    emphasised: Boolean = false,
    panel: Color = Color.Transparent,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "key_scale"
    )

    Box(
        modifier = modifier
            .height(if (emphasised) 78.dp else 68.dp)
            .scale(scale)
            .clip(RoundedCornerShape(Radii.key.dp))
            .background(
                if (emphasised) {
                    // Slightly deeper than the panel so the main key reads as the
                    // centre of the cluster.
                    panel.copy(red = (panel.red * 0.86f), green = (panel.green * 0.86f), blue = (panel.blue * 0.96f))
                } else {
                    Color.White.copy(alpha = 0.16f)
                }
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** Row of small secondary actions below the transport. */
@Composable
private fun SecondaryKeys(
    isFavorite: Boolean,
    onPanel: Color,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    onSleep: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SmallKey(
            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            description = stringResource(
                if (isFavorite) R.string.cd_unfavorite else R.string.cd_favorite
            ),
            tint = onPanel.copy(alpha = if (isFavorite) 1f else 0.75f),
            onClick = onFavorite
        )
        SmallKey(
            icon = Icons.Default.Share,
            description = stringResource(R.string.share),
            tint = onPanel.copy(alpha = 0.75f),
            onClick = onShare
        )
        SmallKey(
            icon = Icons.Default.Info,
            description = stringResource(R.string.station_info),
            tint = onPanel.copy(alpha = 0.75f),
            onClick = onInfo
        )
        SmallKey(
            icon = Icons.Default.Timer,
            description = stringResource(R.string.sleep_timer),
            tint = onPanel.copy(alpha = 0.75f),
            onClick = onSleep
        )
    }
}

@Composable
private fun SmallKey(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
    }
}

/** Circular white key used in the top bar. */
@Composable
private fun KeyButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier.size(44.dp)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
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
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    onClick = onRetry,
                    shape = RoundedCornerShape(Radii.key.dp),
                    color = accent
                ) {
                    Text(
                        text = stringResource(R.string.retry),
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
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
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        strokeWidth = 2.dp,
                        color = accent
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.buffering),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            } else {
                Text(
                    text = if (isPlaying) {
                        stringResource(R.string.playing_live)
                    } else {
                        stringResource(R.string.paused)
                    }.uppercase(),
                    style = EyebrowStyle,
                    color = if (isPlaying) accent else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
fun SleepTimerBadge(remainingMinutes: Int, color: Color) {
    Surface(
        color = color.copy(alpha = 0.10f),
        shape = CircleShape,
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f)),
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
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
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
