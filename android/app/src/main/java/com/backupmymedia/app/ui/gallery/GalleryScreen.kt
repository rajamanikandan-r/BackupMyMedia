package com.backupmymedia.app.ui.gallery

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.backupmymedia.app.data.model.Photo
import com.backupmymedia.app.data.model.TagGroups

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    onNavigateToSync: () -> Unit,
    onLogout: () -> Unit,
    viewModel: GalleryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var showTagDrawer by remember { mutableStateOf(false) }

    // Full-screen photo detail — render instead of gallery when a photo is selected
    uiState.selectedPhoto?.let { photo ->
        PhotoDetailScreen(
            photo = photo,
            onDismiss = { viewModel.selectPhoto(null) },
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("📸 My Cloud Gallery") },
                actions = {
                    IconButton(onClick = { showTagDrawer = !showTagDrawer }) {
                        Icon(Icons.Filled.FilterList, contentDescription = "Filter by tag")
                    }
                    IconButton(onClick = onNavigateToSync) {
                        Icon(Icons.Filled.Sync, contentDescription = "Sync photos")
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Filled.Logout, contentDescription = "Logout")
                    }
                },
            )
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            if (showTagDrawer) {
                TagFilterDrawer(
                    tagGroups = uiState.tagGroups,
                    activeTags = uiState.activeTags,
                    onTagToggle = viewModel::toggleTag,
                    onClearAll = viewModel::clearTags,
                    onClose = { showTagDrawer = false },
                    modifier = Modifier
                        .width(220.dp)
                        .fillMaxHeight(),
                )
                VerticalDivider()
            }

            PullToRefreshBox(
                isRefreshing = uiState.isLoadingPhotos,
                onRefresh = viewModel::refresh,
                modifier = Modifier.weight(1f),
            ) {
                when {
                    uiState.errorMessage != null -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    uiState.errorMessage!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Spacer(Modifier.height(16.dp))
                                Button(onClick = viewModel::refresh) { Text("Retry") }
                            }
                        }
                    }

                    uiState.photos.isEmpty() && !uiState.isLoadingPhotos -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Filled.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = MaterialTheme.colorScheme.outlineVariant,
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    if (uiState.activeTags.isEmpty())
                                        "No photos in vault yet.\nUse Sync to upload from your device."
                                    else
                                        "No photos match the selected filters.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (uiState.activeTags.isNotEmpty()) {
                                ActiveTagChips(
                                    activeTags = uiState.activeTags,
                                    onRemoveTag = viewModel::toggleTag,
                                    onClearAll = viewModel::clearTags,
                                )
                            }

                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 150.dp),
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                items(uiState.photos, key = { it.name }) { photo ->
                                    PhotoCard(
                                        photo = photo,
                                        onClick = { viewModel.selectPhoto(photo) },
                                    )
                                }
                            }

                            if (uiState.totalPages > 1) {
                                PaginationBar(
                                    currentPage = uiState.currentPage,
                                    totalPages = uiState.totalPages,
                                    onPrev = viewModel::prevPage,
                                    onNext = viewModel::nextPage,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoCard(photo: Photo, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column {
            AsyncImage(
                model = photo.thumbUrl,
                contentDescription = photo.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = photo.name,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (photo.location != null) {
                    Text(
                        text = "📍 ${photo.location}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveTagChips(
    activeTags: Set<String>,
    onRemoveTag: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        activeTags.forEach { tag ->
            InputChip(
                selected = true,
                onClick = { onRemoveTag(tag) },
                label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                trailingIcon = {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Remove $tag",
                        modifier = Modifier.size(14.dp),
                    )
                },
            )
        }
        TextButton(onClick = onClearAll) {
            Text("Clear all", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PaginationBar(
    currentPage: Int,
    totalPages: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrev, enabled = currentPage > 1) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous page")
        }
        Text(
            "$currentPage / $totalPages",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        IconButton(onClick = onNext, enabled = currentPage < totalPages) {
            Icon(Icons.Filled.ChevronRight, contentDescription = "Next page")
        }
    }
}

@Composable
private fun TagFilterDrawer(
    tagGroups: TagGroups,
    activeTags: Set<String>,
    onTagToggle: (String) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Filters", style = MaterialTheme.typography.titleSmall)
                Row {
                    if (activeTags.isNotEmpty()) {
                        TextButton(onClick = onClearAll) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    IconButton(onClick = onClose) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close filters",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            HorizontalDivider()

            listOf(
                "📍 Location" to tagGroups.locations,
                "📅 Year"     to tagGroups.years,
                "📷 Camera"   to tagGroups.cameras,
                "🏷️ Tags"    to tagGroups.user,
            ).forEach { (groupName, tags) ->
                if (tags.isNotEmpty()) {
                    TagGroup(
                        groupName = groupName,
                        tags = tags,
                        activeTags = activeTags,
                        onTagToggle = onTagToggle,
                    )
                }
            }
        }
    }
}

@Composable
private fun TagGroup(
    groupName: String,
    tags: List<String>,
    activeTags: Set<String>,
    onTagToggle: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(true) }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                groupName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (expanded) {
            tags.forEach { tag ->
                val isActive = tag in activeTags
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTagToggle(tag) }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isActive) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(6.dp))
                    } else {
                        Spacer(Modifier.width(20.dp))
                    }
                    Text(
                        tag,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
    }
}
