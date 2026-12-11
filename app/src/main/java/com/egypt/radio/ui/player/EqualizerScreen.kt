package com.egypt.radio.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.egypt.radio.ui.home.HomeViewModel
import com.egypt.radio.ui.theme.LocalDynamicPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    viewModel: HomeViewModel,
    onBackClick: () -> Unit
) {
    val settings by viewModel.equalizerSettings.collectAsState()
    val dynamicPrimary = LocalDynamicPrimary.current
    // Recomposes once the service attaches (or fails to attach) audio effects.
    val equalizerSupported by produceState(viewModel.equalizerSupported, settings) {
        value = viewModel.equalizerSupported
    }
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = dynamicPrimary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(androidx.compose.ui.res.stringResource(com.egypt.radio.R.string.audio_studio), fontWeight = FontWeight.Black, letterSpacing = 1.sp, fontSize = 18.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = androidx.compose.ui.res.stringResource(com.egypt.radio.R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.resetEqualizer() }) {
                        Icon(Icons.Default.Refresh, contentDescription = androidx.compose.ui.res.stringResource(com.egypt.radio.R.string.reset), tint = dynamicPrimary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Master Control
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = surfaceColor,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Equalizer Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (settings.enabled) "Studio Grade Processing" else "Audio Bypass Mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.enabled) dynamicPrimary else Color.Gray
                        )
                    }
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = { viewModel.setEqEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = dynamicPrimary,
                            uncheckedTrackColor = Color.Gray.copy(alpha = 0.3f)
                        )
                    )
                }
            }

            if (!equalizerSupported) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.egypt.radio.R.string.eq_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Faders Section
            Text(
                "FREQUENCY BANDS",
                modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, bottom = 12.dp),
                style = MaterialTheme.typography.labelLarge,
                color = Color.Gray,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = Color.Black.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp) // Adjusted height
                        .padding(horizontal = 12.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val freqLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
                    settings.bandLevels.forEachIndexed { index, level ->
                        if (index < 5) {
                            BandFader(
                                label = freqLabels[index],
                                level = level,
                                enabled = settings.enabled,
                                color = dynamicPrimary,
                                onLevelChange = { viewModel.setEqBandLevel(index, it) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Presets
            Text(
                "STUDIO PRESETS",
                modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, bottom = 12.dp),
                style = MaterialTheme.typography.labelLarge,
                color = Color.Gray,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            
            val presets = listOf("Flat", "Pop", "Rock", "Jazz", "Classical", "Dance", "Metal")
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                itemsIndexed(presets) { index, name ->
                    val isSelected = settings.preset == index
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewModel.setEqPreset(index) },
                        color = if (isSelected) dynamicPrimary else surfaceColor,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isSelected) Color.White.copy(alpha = 0.2f) else Color.Transparent)
                    ) {
                        Text(
                            text = name,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Audio Enhancement
            Text(
                "AUDIO ENHANCEMENT",
                modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, bottom = 16.dp),
                style = MaterialTheme.typography.labelLarge,
                color = Color.Gray,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                EffectSliderCard(
                    label = "Bass Boost",
                    value = settings.bassBoost,
                    max = 1000,
                    icon = Icons.Rounded.Tune,
                    enabled = settings.enabled,
                    color = dynamicPrimary,
                    onValueChange = { viewModel.setBassBoost(it) }
                )

                EffectSliderCard(
                    label = "Surround Sound",
                    value = settings.virtualizer,
                    max = 1000,
                    icon = Icons.Rounded.SurroundSound,
                    enabled = settings.enabled,
                    color = dynamicPrimary,
                    onValueChange = { viewModel.setVirtualizer(it) }
                )
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun BandFader(
    label: String,
    level: Int,
    enabled: Boolean,
    color: Color,
    onLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnLevelChange by rememberUpdatedState(onLevelChange)
    var localLevel by remember(level) { mutableFloatStateOf(level.toFloat()) }

    val animatedColor by animateColorAsState(
        targetValue = if (enabled) color else Color.Gray.copy(alpha = 0.4f),
        label = "slider_color"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxHeight()
    ) {
        // Value label
        Text(
            text = "${if (localLevel > 0) "+" else ""}${(localLevel / 100).toInt()}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            color = animatedColor,
            fontSize = 11.sp
        )
        
        Spacer(modifier = Modifier.height(8.dp))

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .width(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.5f))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val heightPx = size.height.toFloat()
                        val deltaRatio = dragAmount.y / heightPx
                        val currentRatio = (1500f - localLevel) / 3000f
                        val newRatio = (currentRatio + deltaRatio).coerceIn(0f, 1f)
                        localLevel = 1500f - (newRatio * 3000f)
                        currentOnLevelChange(localLevel.toInt())
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val heightPx = size.height.toFloat()
                        val ratio = (offset.y / heightPx).coerceIn(0f, 1f)
                        localLevel = 1500f - (ratio * 3000f)
                        currentOnLevelChange(localLevel.toInt())
                    }
                },
            contentAlignment = Alignment.TopCenter
        ) {
            val h = maxHeight
            val thumbSize = 32.dp
            
            // Track
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .background(Color.White.copy(alpha = 0.05f))
            )

            // Thumb
            val ratio = (1500f - localLevel) / 3000f
            val thumbOffset = (h - thumbSize) * ratio

            Box(
                modifier = Modifier
                    .offset(y = thumbOffset)
                    .size(thumbSize)
                    .shadow(4.dp, CircleShape)
                    .background(Color.White, CircleShape)
                    .padding(2.dp)
                    .background(animatedColor, CircleShape)
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f) else Color.Gray,
            fontSize = 10.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun EffectSliderCard(
    label: String,
    value: Int,
    max: Int,
    icon: ImageVector,
    enabled: Boolean,
    color: Color,
    onValueChange: (Int) -> Unit
) {
    val animatedColor by animateColorAsState(if (enabled) color else Color.Gray, label = "effect_color")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = animatedColor.copy(alpha = 0.1f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = animatedColor)
                    }
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                
                Text(
                    text = "${(value * 100) / max}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = animatedColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))

            Slider(
                value = value.toFloat(),
                onValueChange = { onValueChange(it.toInt()) },
                valueRange = 0f..max.toFloat(),
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = animatedColor,
                    activeTrackColor = animatedColor,
                    inactiveTrackColor = animatedColor.copy(alpha = 0.1f)
                )
            )
        }
    }
}
