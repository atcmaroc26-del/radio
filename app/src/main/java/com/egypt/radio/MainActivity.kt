package com.egypt.radio

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.egypt.radio.ui.components.MiniPlayer
import com.egypt.radio.ui.home.HomeScreen
import com.egypt.radio.ui.home.HomeViewModel
import com.egypt.radio.ui.library.LibraryScreen
import com.egypt.radio.ui.library.LikedScreen
import com.egypt.radio.ui.library.PlaylistDetailScreen
import com.egypt.radio.ui.player.EqualizerScreen
import com.egypt.radio.ui.player.PlayerScreen
import com.egypt.radio.ui.settings.SettingsScreen
import com.egypt.radio.ui.theme.RadioTheme
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        
        setContent {
            val viewModel: HomeViewModel = hiltViewModel()
            val themeState by viewModel.themeState.collectAsStateWithLifecycle()
            val languageCode by viewModel.languageCode.collectAsStateWithLifecycle()
            val usageCount by viewModel.usageCount.collectAsStateWithLifecycle()
            val hasReviewed by viewModel.hasReviewed.collectAsStateWithLifecycle()
            val context = LocalContext.current
            
            val currentStation by viewModel.currentStation.collectAsStateWithLifecycle()
            val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
            val isBuffering by viewModel.isBuffering.collectAsStateWithLifecycle()
            
            var dynamicColor by remember { mutableStateOf<Color?>(null) }
            var isPlayerVisible by remember { mutableStateOf(false) }
            var showRateDialog by remember { mutableStateOf(false) }

            // Increment usage count on launch
            LaunchedEffect(Unit) {
                viewModel.incrementUsageCount()
            }

            // Show rate dialog after 5 usages
            LaunchedEffect(usageCount, hasReviewed) {
                if (usageCount >= 5 && !hasReviewed) {
                    showRateDialog = true
                }
            }

            // Extract dynamic color from station logo
            LaunchedEffect(currentStation?.logoUrl) {
                currentStation?.logoUrl?.let { url ->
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
                            val color = palette.getVibrantColor(
                                palette.getLightVibrantColor(
                                    palette.getDarkVibrantColor(
                                        palette.getDominantColor(Color.Gray.toArgb())
                                    )
                                )
                            )
                            dynamicColor = Color(color)
                        }
                    }
                } ?: run {
                    dynamicColor = null
                }
            }

            // Stabilized language application
            LaunchedEffect(languageCode) {
                val locale = Locale(languageCode)
                if (Locale.getDefault().language != languageCode) {
                    Locale.setDefault(locale)
                    val resources = context.resources
                    val config = resources.configuration
                    config.setLocale(locale)
                    resources.updateConfiguration(config, resources.displayMetrics)
                    (context as? android.app.Activity)?.recreate()
                }
            }

            RadioTheme(themeState = themeState, dynamicColor = dynamicColor) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                BackHandler(enabled = isPlayerVisible) {
                    isPlayerVisible = false
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        modifier = Modifier.weight(1f),
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            val showBottomBar = currentDestination?.route in listOf("home", "liked", "playlists", "settings") && !isPlayerVisible
                            if (showBottomBar) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    NavigationBarItem(
                                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                        label = { Text(stringResource(R.string.home)) },
                                        selected = currentDestination?.hierarchy?.any { it.route == "home" } == true,
                                        onClick = {
                                            navController.navigate("home") {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                          )
                                    )
                                    NavigationBarItem(
                                        icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                                        label = { Text(stringResource(R.string.favorites)) },
                                        selected = currentDestination?.hierarchy?.any { it.route == "liked" } == true,
                                        onClick = {
                                            navController.navigate("liked") {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                        )
                                    )
                                    NavigationBarItem(
                                        icon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
                                        label = { Text(stringResource(R.string.playlists)) },
                                        selected = currentDestination?.hierarchy?.any { it.route == "playlists" } == true,
                                        onClick = {
                                            navController.navigate("playlists") {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                        )
                                    )
                                    NavigationBarItem(
                                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                        label = { Text(stringResource(R.string.settings)) },
                                        selected = currentDestination?.hierarchy?.any { it.route == "settings" } == true,
                                        onClick = {
                                            navController.navigate("settings") {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                        )
                                    )
                                }
                            }
                        }
                    ) { paddingValues ->
                        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                            NavHost(
                                navController = navController, 
                                startDestination = "home",
                                enterTransition = { fadeIn(tween(300)) },
                                exitTransition = { fadeOut(tween(300)) }
                            ) {
                                composable("home") {
                                    HomeScreen(
                                        viewModel = viewModel,
                                        onStationClick = { station ->
                                            viewModel.onStationClick(station)
                                            isPlayerVisible = true
                                        }
                                    )
                                }
                                composable("liked") {
                                    LikedScreen(
                                        viewModel = viewModel,
                                        onStationClick = { station ->
                                            viewModel.onStationClick(station)
                                            isPlayerVisible = true
                                        }
                                    )
                                }
                                composable("playlists") {
                                    LibraryScreen(
                                        viewModel = viewModel,
                                        onStationClick = { station ->
                                            viewModel.onStationClick(station)
                                            isPlayerVisible = true
                                        },
                                        onPlaylistClick = { playlist ->
                                            navController.navigate("playlist_detail/${playlist.id}")
                                        }
                                    )
                                }
                                composable("playlist_detail/{playlistId}") { backStackEntry ->
                                    val playlistId = backStackEntry.arguments?.getString("playlistId") ?: ""
                                    PlaylistDetailScreen(
                                        playlistId = playlistId,
                                        viewModel = viewModel,
                                        onBackClick = { navController.popBackStack() },
                                        onStationClick = { station ->
                                            viewModel.onStationClick(station)
                                            isPlayerVisible = true
                                        }
                                    )
                                }
                                composable("settings") {
                                    SettingsScreen(
                                        viewModel = viewModel,
                                        onBackClick = { navController.popBackStack() },
                                        onEqualizerClick = { navController.navigate("equalizer") }
                                    )
                                }
                                composable("equalizer") {
                                    EqualizerScreen(
                                        viewModel = viewModel,
                                        onBackClick = { navController.popBackStack() }
                                    )
                                }
                            }

                            if (currentStation != null) {
                                if (!isPlayerVisible && currentDestination?.route in listOf("home", "liked", "playlists", "settings")) {
                                    Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                                        MiniPlayer(
                                            station = currentStation!!,
                                            isPlaying = isPlaying,
                                            isBuffering = isBuffering,
                                            onTogglePlay = { viewModel.togglePlayPause() },
                                            onClick = { isPlayerVisible = true }
                                        )
                                    }
                                }

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isPlayerVisible,
                                    enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(400, easing = FastOutSlowInEasing)),
                                    exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(400, easing = FastOutSlowInEasing))
                                ) {
                                    PlayerScreen(
                                        viewModel = viewModel,
                                        onBackClick = { isPlayerVisible = false }
                                    )
                                }
                            }
                        }
                    }

                    // Banner Ad at the very bottom
                    if (!isPlayerVisible) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding(),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            BannerAdView(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                if (showRateDialog) {
                    AlertDialog(
                        onDismissRequest = { showRateDialog = false },
                        icon = {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        title = {
                            Text(
                                text = stringResource(R.string.rate_app_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.rate_app_message),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.setHasReviewed(true)
                                    showRateDialog = false
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        data = Uri.parse("market://details?id=${context.packageName}")
                                        setPackage("com.android.vending")
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text(stringResource(R.string.rate_now))
                            }
                        },
                        dismissButton = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                TextButton(
                                    onClick = { showRateDialog = false },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.later))
                                }
                                TextButton(
                                    onClick = {
                                        viewModel.setHasReviewed(true)
                                        showRateDialog = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        stringResource(R.string.no_thanks),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        },
                        shape = MaterialTheme.shapes.extraLarge,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    )
                }
            }
        }
    }
}

@Composable
fun BannerAdView(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = "ca-app-pub-6898456940932840/1505890728"
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}
