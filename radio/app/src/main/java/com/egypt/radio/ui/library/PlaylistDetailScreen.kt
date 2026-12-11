package com.egypt.radio.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.egypt.radio.R
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.ui.home.HomeViewModel
import com.egypt.radio.ui.components.LibraryStationItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    viewModel: HomeViewModel,
    onBackClick: () -> Unit,
    onStationClick: (RadioStation) -> Unit
) {
    val stations by viewModel.getStationsInPlaylist(playlistId).collectAsState(initial = emptyList())
    var playlistName by remember { mutableStateOf("") }

    LaunchedEffect(playlistId) {
        viewModel.getPlaylistById(playlistId)?.let {
            playlistName = it.name
        }
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text(playlistName.ifEmpty { stringResource(R.string.playlists) }, fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { 
                        // Optional: Add delete playlist functionality
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (stations.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_stations_in_playlist), color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(stations, key = { it.id }) { station ->
                    LibraryStationItem(station = station, onClick = { onStationClick(station) })
                }
            }
        }
    }
}
