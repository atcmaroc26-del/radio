package com.egypt.radio

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.egypt.radio.ads.AdsManager
import com.egypt.radio.ads.GoogleConsentManager
import com.egypt.radio.ads.BannerAd
import com.egypt.radio.ui.directory.DirectoryScreen
import com.egypt.radio.ui.home.HomeScreen
import com.egypt.radio.ui.home.HomeViewModel
import com.egypt.radio.ui.library.AddStationDialog
import com.egypt.radio.ui.library.LibraryScreen
import com.egypt.radio.ui.library.LikedScreen
import com.egypt.radio.ui.library.PlaylistDetailScreen
import com.egypt.radio.ui.player.EqualizerScreen
import com.egypt.radio.ui.player.PlayerScreen
import com.egypt.radio.ui.settings.SettingsScreen
import com.egypt.radio.ui.theme.RadioTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var consentManager: GoogleConsentManager

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            val viewModel: HomeViewModel = hiltViewModel()
            val themeState by viewModel.themeState.collectAsStateWithLifecycle()
            val usageCount by viewModel.usageCount.collectAsStateWithLifecycle()
            val hasReviewed by viewModel.hasReviewed.collectAsStateWithLifecycle()
            // Collected so the consent result recomposes the ad surface once the
            // UMP form has been answered.
            viewModel.personalizedAdsAllowed.collectAsStateWithLifecycle()

            val currentStation by viewModel.currentStation.collectAsStateWithLifecycle()
            val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
            val isBuffering by viewModel.isBuffering.collectAsStateWithLifecycle()

            val context = LocalContext.current
            var isPlayerVisible by rememberSaveable { mutableStateOf(false) }
            var showRateDialog by rememberSaveable { mutableStateOf(false) }
            var showAddStation by rememberSaveable { mutableStateOf(false) }

            // ---- Runtime permissions (was completely missing before) ----------
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* Denial is fine: playback still works, the media
                 notification is just less visible. We never block the user. */ }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            // ---- Ad consent (UMP): only once, never blocking playback -------
            LaunchedEffect(Unit) {
                consentManager.gatherConsent(context) { personalized ->
                    AdsManager.applyConsent(personalized)
                }
            }

            // ---- Rate prompt after 5 launches, dismissible -------------------
            LaunchedEffect(usageCount, hasReviewed) {
                if (usageCount >= 5 && !hasReviewed) showRateDialog = true
            }

            RadioTheme(themeState = themeState) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                val mainRoutes = listOf("home", "liked", "playlists", "settings")
                val onMainRoute = currentDestination?.route in mainRoutes

                BackHandler(enabled = isPlayerVisible) { isPlayerVisible = false }

                Column(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        modifier = Modifier.weight(1f),
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (onMainRoute && !isPlayerVisible) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    NavigationBarItem(
                                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                        label = { Text(stringResource(R.string.home)) },
                                        selected = currentDestination?.hierarchy?.any { it.route == "home" } == true,
                                        onClick = { navController.navigateTopLevel("home") },
                                        colors = navItemColors()
                                    )
                                    NavigationBarItem(
                                        icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                                        label = { Text(stringResource(R.string.favorites)) },
                                        selected = currentDestination?.hierarchy?.any { it.route == "liked" } == true,
                                        onClick = { navController.navigateTopLevel("liked") },
                                        colors = navItemColors()
                                    )
                                    NavigationBarItem(
                                        icon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
                                        label = { Text(stringResource(R.string.playlists)) },
                                        selected = currentDestination?.hierarchy?.any { it.route == "playlists" } == true,
                                        onClick = { navController.navigateTopLevel("playlists") },
                                        colors = navItemColors()
                                    )
                                    NavigationBarItem(
                                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                        label = { Text(stringResource(R.string.settings)) },
                                        selected = currentDestination?.hierarchy?.any { it.route == "settings" } == true,
                                        onClick = { navController.navigateTopLevel("settings") },
                                        colors = navItemColors()
                                    )
                                }
                            }
                        }
                    ) { paddingValues ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = "home",
                                enterTransition = { fadeIn(tween(250)) },
                                exitTransition = { fadeOut(tween(250)) }
                            ) {
                                composable("home") {
                                    HomeScreen(
                                        viewModel = viewModel,
                                        onStationClick = { station ->
                                            viewModel.onStationClick(station)
                                            isPlayerVisible = true
                                        },
                                        onBrowseDirectory = { navController.navigate("directory") },
                                        onAddStation = { showAddStation = true }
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
                                composable("directory") {
                                    DirectoryScreen(
                                        viewModel = viewModel,
                                        onBackClick = { navController.popBackStack() }
                                    )
                                }
                                composable("settings") {
                                    SettingsScreen(
                                        viewModel = viewModel,
                                        consentManager = consentManager,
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

                            if (currentStation != null && onMainRoute && !isPlayerVisible) {
                                Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                                    com.egypt.radio.ui.components.MiniPlayer(
                                        station = currentStation!!,
                                        isPlaying = isPlaying,
                                        isBuffering = isBuffering,
                                        onTogglePlay = { viewModel.togglePlayPause() },
                                        onClick = { isPlayerVisible = true }
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = isPlayerVisible && currentStation != null,
                                enter = slideInVertically(
                                    initialOffsetY = { it },
                                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                                ),
                                exit = slideOutVertically(
                                    targetOffsetY = { it },
                                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                                )
                            ) {
                                PlayerScreen(
                                    viewModel = viewModel,
                                    onBackClick = { isPlayerVisible = false }
                                )
                            }
                        }
                    }

                    // Banner ad: never shown while the full player is open, and
                    // never overlaying transport controls. Bottom inset applied
                    // as padding (the modifier is not in an insets-consuming scope).
                    if (!isPlayerVisible) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            BannerAd(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(WindowInsets.navigationBars.asPaddingValues())
                            )
                        }
                    }
                }

                if (showAddStation) {
                    val context2 = LocalContext.current
                    AddStationDialog(
                        onDismiss = { showAddStation = false },
                        onAdd = { name, url ->
                            viewModel.addCustomStation(name, url, "My Stations") { ok ->
                                Toast.makeText(
                                    context2,
                                    if (ok) context2.getString(R.string.station_added)
                                    else context2.getString(R.string.invalid_url),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            showAddStation = false
                        }
                    )
                }

                if (showRateDialog) {
                    AlertDialog(
                        onDismissRequest = { showRateDialog = false },
                        icon = {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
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
                                    openPlayListing(context)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.rate_now)) }
                        },
                        dismissButton = {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    onClick = { showRateDialog = false },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(stringResource(R.string.later)) }
                                TextButton(
                                    onClick = {
                                        viewModel.setHasReviewed(true)
                                        showRateDialog = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(stringResource(R.string.no_thanks)) }
                            }
                        }
                    )
                }
            }
        }
    }
}

private fun androidx.navigation.NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun navItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.primary,
    selectedTextColor = MaterialTheme.colorScheme.primary,
    unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
    unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
)

private fun openPlayListing(context: android.content.Context) {
    val market = Intent(Intent.ACTION_VIEW).apply {
        data = Uri.parse("market://details?id=${context.packageName}")
        setPackage("com.android.vending")
    }
    runCatching { context.startActivity(market) }
        .onFailure {
            runCatching {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
                    )
                )
            }
        }
}
