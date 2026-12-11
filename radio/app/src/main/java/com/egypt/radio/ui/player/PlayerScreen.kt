package com.egypt.radio.ui.player

import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.view.HapticFeedbackConstants
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: HomeViewModel,
    onBackClick: () -> Unit
) {
    val station by viewModel.currentStation.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val allStations by viewModel.allStations.collectAsState()
    val view = LocalView.current
    val context = LocalContext.current

    var dominantColor by remember { mutableStateOf(Color.Gray) }
    var showMenu by remember { mutableStateOf(false) }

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

    station?.let { currentStation ->
        val backgroundColor = MaterialTheme.colorScheme.background
        val primaryColor = animateColorAsState(targetValue = dominantColor, label = "dominant").value

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.5f }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.4f), backgroundColor)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        text = stringResource(R.string.now_playing),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Box {
                        IconButton(
                            onClick = { 
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                showMenu = true
                            },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.add_to_playlist)) },
                                onClick = { showMenu = false },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share)) },
                                onClick = { 
                                    showMenu = false
                                    shareStation(context, currentStation)
                                },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.station_info)) },
                                onClick = { showMenu = false },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.sleep_timer)) },
                                onClick = { showMenu = false },
                                leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null) }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.report_issue)) },
                                onClick = { showMenu = false },
                                leadingIcon = { Icon(Icons.Default.Report, contentDescription = null) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    modifier = Modifier
                        .size(280.dp)
                        .shadow(32.dp, RoundedCornerShape(32.dp), spotColor = primaryColor),
                    shape = RoundedCornerShape(32.dp),
                    color = Color.White
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(currentStation.logoUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentScale = ContentScale.Fit,
                        loading = { ShimmerItem(modifier = Modifier.fillMaxSize()) },
                        error = {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Radio, modifier = Modifier.size(64.dp), tint = Color.Gray, contentDescription = null)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = currentStation.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = primaryColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        val textColor = if (primaryColor.toArgb() == Color.White.toArgb()) Color.Black else primaryColor
                        Text(
                            text = currentStation.category.uppercase(),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = textColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) Color.Red else Color.Gray)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPlaying) "LIVE" else "PAUSED",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isPlaying) Color.Red else Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(20) { index ->
                        WaveBar(isPlaying = isPlaying, index = index, color = primaryColor)
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { 
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            viewModel.toggleFavorite(currentStation.id) 
                        }
                    ) {
                        val tint by animateColorAsState(if (currentStation.isFavorite) Color.Red else MaterialTheme.colorScheme.onSurface, label = "like")
                        Icon(
                            imageVector = if (currentStation.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = tint,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(onClick = { 
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        val currentIndex = allStations.indexOfFirst { it.id == currentStation.id }
                        if (currentIndex > 0) {
                            viewModel.onStationClick(allStations[currentIndex - 1])
                        } else if (allStations.isNotEmpty()) {
                            viewModel.onStationClick(allStations.last())
                        }
                    }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurface)
                    }

                    PlayButton(
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        onClick = { 
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            viewModel.togglePlayPause() 
                        }
                    )

                    IconButton(onClick = { 
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        val currentIndex = allStations.indexOfFirst { it.id == currentStation.id }
                        if (currentIndex != -1 && currentIndex < allStations.size - 1) {
                            viewModel.onStationClick(allStations[currentIndex + 1])
                        } else if (allStations.isNotEmpty()) {
                            viewModel.onStationClick(allStations.first())
                        }
                    }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurface)
                    }

                    IconButton(onClick = { 
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        shareStation(context, currentStation)
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(28.dp))
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }
}

fun shareStation(context: android.content.Context, station: RadioStation) {
    val sendIntent: Intent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, "Listening to \${station.name} on Radio App!\nStream: \${station.streamUrl}")
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, null)
    context.startActivity(shareIntent)
}

@Composable
fun PlayButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.9f else 1f, label = "play_scale")

    Box(contentAlignment = Alignment.Center) {
        if (isBuffering) {
            CircularProgressIndicator(
                modifier = Modifier.size(92.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp
            )
        }
        
        Surface(
            modifier = Modifier
                .size(80.dp)
                .scale(scale)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .shadow(16.dp, CircleShape, ambientColor = MaterialTheme.colorScheme.primary),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        scaleIn(animationSpec = tween(200)) + fadeIn() togetherWith
                        scaleOut(animationSpec = tween(200)) + fadeOut()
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

@Composable
fun WaveBar(isPlaying: Boolean, index: Int, color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val duration = remember(index) { (600..1000).random() }
    val height by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = 32f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_height"
    )

    val animatedHeight by animateFloatAsState(
        targetValue = if (isPlaying) height else 4f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "wave_anim"
    )

    Box(
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .width(4.dp)
            .height(animatedHeight.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(
                if (isPlaying) color
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
            )
    )
}
