package com.egypt.radio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.egypt.radio.ui.components.MiniPlayer
import com.egypt.radio.ui.home.HomeScreen
import com.egypt.radio.ui.home.HomeViewModel
import com.egypt.radio.ui.library.LibraryScreen
import com.egypt.radio.ui.library.LikedScreen
import com.egypt.radio.ui.library.PlaylistDetailScreen
import com.egypt.radio.ui.player.PlayerScreen
import com.egypt.radio.ui.settings.SettingsScreen
import com.egypt.radio.ui.theme.RadioTheme
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        setContent {
            val viewModel: HomeViewModel = hiltViewModel()
            val themeState by viewModel.themeState.collectAsState()
            val languageCode by viewModel.languageCode.collectAsState()
            val context = LocalContext.current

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

            RadioTheme(themeState = themeState) {
                val navController = rememberNavController()
                val currentStation by viewModel.currentStation.collectAsState()
                val isPlaying by viewModel.isPlaying.collectAsState()
                val isBuffering by viewModel.isBuffering.collectAsState()

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        val showBottomBar = currentDestination?.route in listOf("home", "liked", "playlists", "settings")
                        if (showBottomBar) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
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
                                    }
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
                                    }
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
                                    }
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
                                    }
                                )
                            }
                        }
                    }
                ) { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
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
                                        navController.navigate("player")
                                    }
                                )
                            }
                            composable("liked") {
                                LikedScreen(
                                    viewModel = viewModel,
                                    onStationClick = { station ->
                                        viewModel.onStationClick(station)
                                        navController.navigate("player")
                                    }
                                )
                            }
                            composable("playlists") {
                                LibraryScreen(
                                    viewModel = viewModel,
                                    onStationClick = { station ->
                                        viewModel.onStationClick(station)
                                        navController.navigate("player")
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
                                        navController.navigate("player")
                                    }
                                )
                            }
                            composable("settings") {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    onBackClick = { navController.popBackStack() }
                                )
                            }
                            composable("player") {
                                PlayerScreen(
                                    viewModel = viewModel,
                                    onBackClick = { navController.popBackStack() }
                                )
                            }
                        }

                        if (currentStation != null && currentDestination?.route in listOf("home", "liked", "playlists", "settings")) {
                            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                                MiniPlayer(
                                    station = currentStation!!,
                                    isPlaying = isPlaying,
                                    isBuffering = isBuffering,
                                    onTogglePlay = { viewModel.togglePlayPause() },
                                    onClick = { navController.navigate("player") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
