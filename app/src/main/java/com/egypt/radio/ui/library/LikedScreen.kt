package com.egypt.radio.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.egypt.radio.R
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.ui.components.EmptyState
import com.egypt.radio.ui.components.HeaderCircleButton
import com.egypt.radio.ui.components.ScreenHeader
import com.egypt.radio.ui.home.HomeViewModel
import com.egypt.radio.ui.home.LibrarySort
import com.egypt.radio.ui.home.StationCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LikedScreen(
    viewModel: HomeViewModel,
    onStationClick: (RadioStation) -> Unit,
    contentBottomPadding: androidx.compose.ui.unit.Dp = 96.dp
) {
    val favoriteStations by viewModel.favoriteStations.collectAsState()
    val sort by viewModel.librarySort.collectAsState()
    var showSortMenu by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.favorites),
                subtitle = stringResource(R.string.tab_library)
            ) {
                Box {
                    HeaderCircleButton(
                        icon = Icons.AutoMirrored.Filled.Sort,
                        description = stringResource(R.string.sort_by),
                        onClick = { showSortMenu = true }
                    )
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        LibrarySort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            when (option) {
                                                LibrarySort.A_Z -> R.string.sort_az
                                                LibrarySort.RECENT -> R.string.sort_recent
                                                LibrarySort.MOST_PLAYED -> R.string.sort_most_played
                                            }
                                        )
                                    )
                                },
                                onClick = {
                                    viewModel.setLibrarySort(option)
                                    showSortMenu = false
                                },
                                leadingIcon = {
                                    RadioButton(selected = sort == option, onClick = null)
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        if (favoriteStations.isEmpty()) {
            EmptyState(
                icon = Icons.Default.FavoriteBorder,
                title = stringResource(R.string.no_liked_stations),
                subtitle = stringResource(R.string.no_liked_stations_hint),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (LocalConfiguration.current.screenWidthDp >= 600) 3 else 2),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = contentBottomPadding
                ),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(favoriteStations, key = { it.id }) { station ->
                    StationCard(
                        station = station,
                        onClick = { onStationClick(station) },
                        onFavoriteToggle = { viewModel.toggleFavorite(station) }
                    )
                }
            }
        }
    }
}
