package com.egypt.radio.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.egypt.radio.R
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.ui.components.EmptyState
import com.egypt.radio.ui.home.HomeViewModel

/**
 * Playlist detail with real editing: reorder (up/down), remove and delete —
 * the previous build rendered a delete icon that did nothing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    viewModel: HomeViewModel,
    onBackClick: () -> Unit,
    onStationClick: (RadioStation) -> Unit
) {
    val stations by viewModel.getStationsInPlaylist(playlistId).collectAsState(initial = emptyList())
    val playlist by viewModel.observePlaylist(playlistId).collectAsState(initial = null)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = playlist?.name ?: stringResource(R.string.playlists),
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        if (stations.isEmpty()) {
            EmptyState(
                icon = null,
                title = stringResource(R.string.no_stations_in_playlist),
                subtitle = stringResource(R.string.no_stations_in_playlist_hint),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(stations, key = { _, station -> station.id }) { index, station ->
                    PlaylistRow(
                        station = station,
                        canMoveUp = index > 0,
                        canMoveDown = index < stations.lastIndex,
                        onClick = { onStationClick(station) },
                        onMoveUp = { viewModel.moveStation(playlistId, station.id, -1) },
                        onMoveDown = { viewModel.moveStation(playlistId, station.id, +1) },
                        onRemove = { viewModel.removeStationFromPlaylist(playlistId, station.id) }
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_playlist)) },
            text = { Text(playlist?.name.orEmpty()) },
            confirmButton = {
                Button(onClick = {
                    viewModel.deletePlaylist(playlistId)
                    showDeleteConfirm = false
                    onBackClick()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun PlaylistRow(
    station: RadioStation,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            com.egypt.radio.ui.components.LibraryStationItem(
                station = station,
                onClick = onClick
            )
        }
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_more))
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.move_up)) },
                    enabled = canMoveUp,
                    onClick = {
                        onMoveUp()
                        showMenu = false
                    },
                    leadingIcon = { Icon(Icons.Default.ArrowUpward, contentDescription = null) }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.move_down)) },
                    enabled = canMoveDown,
                    onClick = {
                        onMoveDown()
                        showMenu = false
                    },
                    leadingIcon = { Icon(Icons.Default.ArrowDownward, contentDescription = null) }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.remove_from_playlist)) },
                    onClick = {
                        onRemove()
                        showMenu = false
                    },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) }
                )
            }
        }
    }
}
