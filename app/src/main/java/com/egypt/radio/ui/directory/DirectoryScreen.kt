package com.egypt.radio.ui.directory

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.egypt.radio.R
import com.egypt.radio.data.model.Station
import com.egypt.radio.ui.components.EmptyState
import com.egypt.radio.ui.home.DirectoryUiState
import com.egypt.radio.ui.home.HomeViewModel

/**
 * Public Radio Browser directory (radio-browser.info).
 * Nothing is requested until the user opens this screen, and the source is
 * credited both here and in NOTICE.md.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryScreen(
    viewModel: HomeViewModel,
    onBackClick: () -> Unit
) {
    val state by viewModel.directory.collectAsState()
    var query by remember { mutableStateOf("") }
    val searchResults by viewModel.searchResults.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadDirectory() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.browse_directory), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.searchDirectory(it)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.search_online)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            val results: List<Station> = if (query.trim().length >= 2) {
                searchResults
            } else {
                (state as? DirectoryUiState.Loaded)?.stations.orEmpty()
            }

            when {
                query.trim().length >= 2 && results.isEmpty() -> {
                    EmptyState(
                        icon = Icons.Default.Radio,
                        title = stringResource(R.string.directory_empty)
                    )
                }
                query.trim().length < 2 && state is DirectoryUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                query.trim().length < 2 && state is DirectoryUiState.Error -> {
                    EmptyState(
                        icon = Icons.Default.CloudOff,
                        title = stringResource(R.string.directory_error),
                        subtitle = (state as DirectoryUiState.Error).message,
                        action = {
                            Button(onClick = { viewModel.loadDirectory(forceRefresh = true) }) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    )
                }
                query.trim().length < 2 && state is DirectoryUiState.Empty -> {
                    EmptyState(icon = Icons.Default.Radio, title = stringResource(R.string.directory_empty))
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(results, key = { it.stationUuid.ifBlank { it.name + it.playableUrl } }) { station ->
                            DirectoryRow(
                                station = station,
                                onClick = { viewModel.onDirectoryStationClick(station) }
                            )
                        }
                        item {
                            Text(
                                text = stringResource(R.string.attribution_radio_browser),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryRow(station: Station, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SubcomposeAsyncImage(
            model = station.favicon.ifBlank { null },
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            contentScale = ContentScale.Fit,
            error = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Radio, contentDescription = null)
                }
            }
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = station.name.ifBlank { "Unknown station" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    station.tags.take(40).takeIf { it.isNotBlank() },
                    station.bitrate.takeIf { it > 0 }?.let { "${it}kbps" }
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }
    }
}
