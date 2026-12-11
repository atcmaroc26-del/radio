package com.egypt.radio.ui.player

import android.content.Intent
import android.widget.Toast
import android.view.HapticFeedbackConstants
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.compose.SubcomposeAsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.egypt.radio.R
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.ui.home.HomeViewModel
import com.egypt.radio.ui.components.ShimmerItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: HomeViewModel,
    onBackClick: () -> Unit
) {
    val stationSnapshot by viewModel.currentStation.collectAsState()
    val allStations by viewModel.allStations.collectAsState()
    
    // Always get the latest favorite status from the source of truth
    val station = remember(stationSnapshot, allStations) {
        allStations.find { it.id == stationSnapshot?.id } ?: stationSnapshot
    }

    val isPlaying by viewModel.isPlaying.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val sleepTimerRemaining by viewModel.sleepTimerRemaining.collectAsState()
    val view = LocalView.current
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl

    var dominantColor by remember { mutableStateOf(Color.Gray) }
    var showMenu by remember { mutableStateOf(false) }
    var showStationInfo by remember { mutableStateOf(false) }
    var showSleepTimerMenu by remember { mutableStateOf(false) }
    var showPlaylistSelection by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeight = with(density) { configuration.screenHeightDp.dp.toPx() }
    val offsetY = remember { Animatable(0f) }

    LaunchedEffect(station?.logoUrl) {
        station?.logoUrl?.let { url ->
            val loader = context.imageLoader
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .build()
            
            val result = loader.execute(request)
            if (result is SuccessResult) {
                val bitmap = result.drawable.toBitmap()
                withContext(Dispatchers.Default) {
                    val palette = Palette.from(bitmap).generate()
                    dominantColor = Color(palette.getDominantColor(Color.Gray.toArgb()))
                }
            }
        }
    }

    val primaryColor by animateColorAsState(
        targetValue = dominantColor, 
        animationSpec = tween(1000),
        label = "dominant"
    )

    station?.let { currentStation ->
        val backgroundColor = MaterialTheme.colorScheme.background

        val displayName = if (isRtl && currentStation.arabicName.isNotEmpty()) currentStation.arabicName else currentStation.name
        val displayCategory = if (isRtl && currentStation.arabicCategory.isNotEmpty()) currentStation.arabicCategory else currentStation.category

        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .background(backgroundColor)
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
                                    offsetY.animateTo(screenHeight, tween(300))
                                    onBackClick()
                                    delay(300)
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
            // Animated Gradient Background
            val infiniteTransition = rememberInfiniteTransition(label = "bg_anim")
            val bgOffset by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1000f,
                animationSpec = infiniteRepeatable(
                    animation = tween(20000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bg_offset"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.6f }
                    .background(
                        Brush.linearGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.3f), backgroundColor, primaryColor.copy(alpha = 0.1f)),
                            start = Offset(bgOffset, bgOffset),
                            end = Offset(bgOffset + 1000f, bgOffset + 1000f)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                )
                
                Spacer(modifier = Modifier.height(16.dp))

                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { 
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            onBackClick() 
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.3f), CircleShape)
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
                    }
                    
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.now_playing).uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if(isRtl) 0.sp else 2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        
                        AnimatedVisibility(
                            visible = sleepTimerRemaining != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            sleepTimerRemaining?.let { remaining ->
                                SleepTimerBadge(remainingMinutes = remaining, color = primaryColor)
                            }
                        }
                    }
                    
                    Box {
                        IconButton(
                            onClick = { 
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                showMenu = true
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.3f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surface)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.add_to_playlist), fontWeight = FontWeight.Medium) },
                                onClick = { 
                                    showMenu = false
                                    showPlaylistSelection = true
                                },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = primaryColor) }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share), fontWeight = FontWeight.Medium) },
                                onClick = { 
                                    showMenu = false
                                    shareStation(context, currentStation)
                                },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = primaryColor) }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.station_info), fontWeight = FontWeight.Medium) },
                                onClick = { 
                                    showMenu = false
                                    showStationInfo = true
                                },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = primaryColor) }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.sleep_timer), fontWeight = FontWeight.Medium) },
                                onClick = { 
                                    showMenu = false
                                    showSleepTimerMenu = true
                                },
                                leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null, tint = primaryColor) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(0.8f))

                // Artwork with pulsing animation when playing
                val pulseScale by animateFloatAsState(
                    targetValue = if (isPlaying) 1.04f else 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulse"
                )

                Box(contentAlignment = Alignment.Center) {
                    // Outer glowing ring
                    Box(
                        modifier = Modifier
                            .size(300.dp)
                            .graphicsLayer {
                                scaleX = if (isPlaying) pulseScale else 1f
                                scaleY = if (isPlaying) pulseScale else 1f
                                alpha = if (isPlaying) 0.25f else 0f
                            }
                            .background(primaryColor, CircleShape)
                    )

                    Surface(
                        modifier = Modifier
                            .size(260.dp)
                            .shadow(
                                elevation = 32.dp,
                                shape = RoundedCornerShape(40.dp),
                                spotColor = primaryColor.copy(alpha = 0.4f)
                            ),
                        shape = RoundedCornerShape(40.dp),
                        color = Color.White
                    ) {
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(currentStation.logoUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().padding(28.dp),
                            contentScale = ContentScale.Fit,
                            loading = { ShimmerItem(modifier = Modifier.fillMaxSize()) },
                            error = {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Radio, modifier = Modifier.size(80.dp), tint = Color.LightGray, contentDescription = null)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Station Info
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        letterSpacing = if(isRtl) 0.sp else (-0.5).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 28.sp
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Surface(
                        color = primaryColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, primaryColor.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = displayCategory.uppercase(),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if(isRtl) 0.sp else 1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                // Visualizer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlaying) {
                        Visualizer(color = primaryColor)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(15) {
                                Box(modifier = Modifier.size(5.dp).background(Color.Gray.copy(alpha = 0.2f), CircleShape))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                // Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { 
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            viewModel.toggleFavorite(currentStation.id) 
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        val isFavorite = currentStation.isFavorite
                        val tint by animateColorAsState(
                            targetValue = if (isFavorite) Color.Red else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            label = "like_color"
                        )
                        
                        // Heart pop animation
                        val scale = remember { Animatable(1f) }
                        LaunchedEffect(isFavorite) {
                            scale.animateTo(1.4f, spring(dampingRatio = Spring.DampingRatioHighBouncy))
                            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy))
                        }

                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = tint,
                            modifier = Modifier.size(28.dp).graphicsLayer {
                                scaleX = scale.value
                                scaleY = scale.value
                            }
                        )
                    }

                    IconButton(
                        onClick = { 
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            val currentIndex = allStations.indexOfFirst { it.id == currentStation.id }
                            if (currentIndex > 0) {
                                viewModel.onStationClick(allStations[currentIndex - 1])
                            } else if (allStations.isNotEmpty()) {
                                viewModel.onStationClick(allStations.last())
                            }
                        },
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = if(isRtl) Icons.Rounded.SkipNext else Icons.Rounded.SkipPrevious, 
                            contentDescription = "Previous", 
                            modifier = Modifier.size(44.dp), 
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    PlayButton(
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        color = primaryColor,
                        onClick = { 
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            viewModel.togglePlayPause() 
                        }
                    )

                    IconButton(
                        onClick = { 
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            val currentIndex = allStations.indexOfFirst { it.id == currentStation.id }
                            if (currentIndex != -1 && currentIndex < allStations.size - 1) {
                                viewModel.onStationClick(allStations[currentIndex + 1])
                            } else if (allStations.isNotEmpty()) {
                                viewModel.onStationClick(allStations.first())
                            }
                        },
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = if(isRtl) Icons.Rounded.SkipPrevious else Icons.Rounded.SkipNext, 
                            contentDescription = "Next", 
                            modifier = Modifier.size(44.dp), 
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { 
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            shareStation(context, currentStation)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), modifier = Modifier.size(26.dp))
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))
            }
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
                    InfoItem(label = stringResource(R.string.home), value = if(isRtl) info.arabicName else info.name)
                    InfoItem(label = stringResource(R.string.country), value = if(isRtl) "مصر" else "Egypt")
                    InfoItem(label = stringResource(R.string.language), value = if(isRtl) "العربية" else "Arabic")
                    InfoItem(label = stringResource(R.string.tags), value = if(isRtl) info.arabicCategory else info.category)
                }
            }
        )
    }

    if (showSleepTimerMenu) {
        val options = listOf(5, 15, 30, 45, 60)
        AlertDialog(
            onDismissRequest = { showSleepTimerMenu = false },
            title = { 
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = primaryColor)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(stringResource(R.string.sleep_timer), fontWeight = FontWeight.Black)
                }
            },
            text = {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    options.forEach { minutes ->
                        Surface(
                            onClick = {
                                viewModel.setSleepTimer(minutes)
                                Toast.makeText(context, context.getString(R.string.timer_activated, minutes), Toast.LENGTH_SHORT).show()
                                showSleepTimerMenu = false
                            },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.minutes, minutes), fontWeight = FontWeight.Bold)
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            viewModel.setSleepTimer(0)
                            Toast.makeText(context, context.getString(R.string.timer_cancelled), Toast.LENGTH_SHORT).show()
                            showSleepTimerMenu = false
                        }
                    ) {
                        Text(stringResource(R.string.cancel_timer), color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {},
            shape = RoundedCornerShape(28.dp)
        )
    }

    if (showPlaylistSelection && stationSnapshot != null) {
        val s = stationSnapshot!!
        AlertDialog(
            onDismissRequest = { showPlaylistSelection = false },
            title = { Text(stringResource(R.string.add_station_to_playlist, if(isRtl) s.arabicName else s.name)) },
            text = {
                if (playlists.isEmpty()) {
                    Text(stringResource(R.string.no_playlists))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                        items(playlists) { playlist ->
                            TextButton(
                                onClick = {
                                    viewModel.addStationToPlaylist(playlist.id, s.id)
                                    Toast.makeText(context, context.getString(R.string.added_to_playlist), Toast.LENGTH_SHORT).show()
                                    showPlaylistSelection = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(playlist.name, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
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
fun SleepTimerBadge(remainingMinutes: Int, color: Color) {
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = CircleShape,
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f)),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Rounded.Timer,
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
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Visualizer(color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(0.75f),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(15) { index ->
            WaveBar(index = index, color = color)
        }
    }
}

@Composable
fun RowScope.WaveBar(index: Int, color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val duration = remember(index) { (400..800).random() }
    val heightScale by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_height"
    )

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(heightScale)
            .clip(RoundedCornerShape(4.dp))
            .background(color)
    )
}

@Composable
fun PlayButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.88f else 1f, label = "play_scale")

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
                .shadow(20.dp, CircleShape, spotColor = color)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            shape = CircleShape,
            color = color,
            contentColor = Color.White
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (scaleIn(tween(300)) + fadeIn()).togetherWith(scaleOut(tween(300)) + fadeOut())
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
    val shareMessage = "Listen to ${station.name} on $appName right now!!\n\nDownload the app: https://play.google.com/store/apps/details?id=com.egypt.radio&pcampaignid=web_share"
    
    val sendIntent: Intent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareMessage)
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, null)
    context.startActivity(shareIntent)
}
