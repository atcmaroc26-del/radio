package com.egypt.radio.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.egypt.radio.R
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.ui.components.EmptyState
import com.egypt.radio.ui.components.ShimmerItem
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStationClick: (RadioStation) -> Unit,
    onBrowseDirectory: () -> Unit,
    onAddStation: () -> Unit
) {
    val stations by viewModel.allStations.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val resumeStation by viewModel.resumeStation.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl

    val categories = remember(stations, isRtl) {
        stations
            .map { if (isRtl && it.arabicCategory.isNotEmpty()) it.arabicCategory else it.category }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    val filteredStations = remember(stations, searchQuery, selectedCategory, isRtl) {
        stations.filter { station ->
            val categoryName = if (isRtl && station.arabicCategory.isNotEmpty()) {
                station.arabicCategory
            } else {
                station.category
            }
            val categoryMatch = selectedCategory == null || categoryName == selectedCategory
            val queryMatch = searchQuery.isBlank() ||
                station.name.contains(searchQuery, ignoreCase = true) ||
                station.arabicName.contains(searchQuery, ignoreCase = true) ||
                station.category.contains(searchQuery, ignoreCase = true) ||
                station.arabicCategory.contains(searchQuery, ignoreCase = true) ||
                station.tags.contains(searchQuery, ignoreCase = true)
            categoryMatch && queryMatch
        }
    }

    val greeting = greetingForHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY), isRtl)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onAddStation) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.add_station),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(onClick = onBrowseDirectory) {
                        Icon(
                            Icons.Default.TravelExplore,
                            contentDescription = stringResource(R.string.browse_directory),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                SearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onClear = { searchQuery = "" }
                )

                if (categories.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    CategoryChips(
                        categories = categories,
                        selectedCategory = selectedCategory,
                        onCategorySelected = { selectedCategory = it }
                    )
                }
            }
        }
    ) { paddingValues ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (LocalConfiguration.current.screenWidthDp >= 600) 3 else 2),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = 140.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            val isBrowsingEverything = searchQuery.isBlank() && selectedCategory == null

            if (isBrowsingEverything && resumeStation != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ResumeCard(
                        station = resumeStation!!,
                        onPlay = { viewModel.resumeLastStation() },
                        onDismiss = { viewModel.dismissResume() }
                    )
                }
            }

            if (isBrowsingEverything && recentlyPlayed.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionTitle(stringResource(R.string.recently_played))
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentlyPlayed.take(10), key = { "recent_${it.id}" }) { station ->
                            RecentStationChip(
                                station = station,
                                isRtl = isRtl,
                                onClick = { onStationClick(station) }
                            )
                        }
                    }
                }
            }

            if (isBrowsingEverything) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionTitle(stringResource(R.string.all_stations))
                }
            }

            if (filteredStations.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        icon = Icons.Default.Radio,
                        title = stringResource(R.string.no_stations_found),
                        subtitle = stringResource(R.string.no_stations_found_hint)
                    )
                }
            } else {
                items(filteredStations, key = { it.id }) { station ->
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

private fun greetingForHour(hour: Int, isRtl: Boolean): String = when {
    hour < 12 -> if (isRtl) "صباح الخير" else "Good morning"
    hour < 18 -> if (isRtl) "مساء الخير" else "Good afternoon"
    else -> if (isRtl) "مساء الخير" else "Good evening"
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
fun ResumeCard(station: RadioStation, onPlay: () -> Unit, onDismiss: () -> Unit) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val name = if (isRtl && station.arabicName.isNotEmpty()) station.arabicName else station.name
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StationArtwork(station = station, modifier = Modifier.size(48.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.continue_listening),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Default.Clear,
                    contentDescription = stringResource(R.string.dismiss),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            FilledIconButton(onClick = onPlay) {
                Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.cd_play))
            }
        }
    }
}

@Composable
fun RecentStationChip(station: RadioStation, isRtl: Boolean, onClick: () -> Unit) {
    val name = if (isRtl && station.arabicName.isNotEmpty()) station.arabicName else station.name
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StationArtwork(station = station, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

/** Shared artwork loader: consistent placeholder + error behaviour + a11y label. */
@Composable
fun StationArtwork(station: RadioStation, modifier: Modifier = Modifier) {
    val logoDescription = stringResource(R.string.cd_station_logo)
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(station.logoUrl.ifBlank { null })
            .crossfade(true)
            .build(),
        contentDescription = logoDescription,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f)),
        contentScale = ContentScale.Fit,
        loading = { ShimmerItem(modifier = Modifier.fillMaxSize()) },
        error = {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Radio,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    )
}

@Composable
fun SearchBar(query: String, onQueryChange: (String) -> Unit, onClear: () -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.cd_clear_search))
                }
            }
        },
        shape = RoundedCornerShape(16.dp),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryChips(
    categories: List<String>,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) },
                label = { Text(stringResource(R.string.all_stations)) }
            )
        }
        items(categories) { category ->
            FilterChip(
                selected = category == selectedCategory,
                onClick = {
                    onCategorySelected(if (category == selectedCategory) null else category)
                },
                label = { Text(category) }
            )
        }
    }
}

@Composable
fun StationCard(
    station: RadioStation,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val displayName = if (isRtl && station.arabicName.isNotEmpty()) station.arabicName else station.name
    val displayCategory = if (isRtl && station.arabicCategory.isNotEmpty()) {
        station.arabicCategory
    } else {
        station.category
    }
    val favoriteContentDescription = stringResource(
        if (station.isFavorite) R.string.cd_unfavorite else R.string.cd_favorite
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(4.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
        ) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(station.logoUrl.ifBlank { null })
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                contentScale = ContentScale.Fit,
                loading = { ShimmerItem(modifier = Modifier.fillMaxSize()) },
                error = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Radio,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            )

            IconButton(
                onClick = onFavoriteToggle,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(32.dp)
                    .background(Color.Black.copy(alpha = 0.25f), CircleShape)
                    .semantics { contentDescription = favoriteContentDescription }
            ) {
                Icon(
                    imageVector = if (station.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    tint = if (station.isFavorite) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = displayName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        if (displayCategory.isNotBlank()) {
            Text(
                text = displayCategory,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
