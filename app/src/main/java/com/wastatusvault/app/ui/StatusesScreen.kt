package com.wastatusvault.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wastatusvault.app.data.StatusItem
import com.wastatusvault.app.data.StatusSource
import com.wastatusvault.app.ui.theme.VaultBorder
import com.wastatusvault.app.ui.theme.VaultGreenBright
import com.wastatusvault.app.ui.theme.VaultSurface
import com.wastatusvault.app.ui.theme.VaultTextMuted
import com.wastatusvault.app.ui.theme.VaultTextPrimary

private enum class StatusFilter { ALL, PHOTOS, VIDEOS }

@Composable
fun StatusesScreen(
    vm: AppViewModel,
    onConnectClick: (StatusSource) -> Unit,
    onOpenPreview: (List<StatusItem>, Int) -> Unit
) {
    val source by vm.source.collectAsState()
    val statuses by vm.statuses.collectAsState()
    val savedNames by vm.savedNames.collectAsState()
    val loading by vm.loading.collectAsState()
    val waConnected by vm.waConnected.collectAsState()
    val wbConnected by vm.wbConnected.collectAsState()

    val currentConnected = if (source == StatusSource.WHATSAPP) waConnected else wbConnected

    var filter by remember { mutableStateOf(StatusFilter.ALL) }
    var query by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(source) {
        selectedIds = emptySet()
        query = ""
        filter = StatusFilter.ALL
    }

    val filtered = statuses.filter { item ->
        val typeOk = when (filter) {
            StatusFilter.ALL -> true
            StatusFilter.PHOTOS -> !item.isVideo
            StatusFilter.VIDEOS -> item.isVideo
        }
        val queryOk = query.isBlank() || item.name.contains(query, ignoreCase = true)
        typeOk && queryOk
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(12.dp))
            SourceSwitch(
                selected = source,
                onSelect = { vm.selectSource(it) }
            )
            Spacer(Modifier.height(12.dp))
            SearchBar(query = query, onQueryChange = { query = it })
            Spacer(Modifier.height(4.dp))
        }

        if (!currentConnected) {
            Column(modifier = Modifier.padding(16.dp)) {
                ConnectCard(
                    source = source,
                    connected = false,
                    optional = source == StatusSource.BUSINESS,
                    onConnectClick = onConnectClick
                )
                EmptyState(
                    icon = Icons.Rounded.Image,
                    title = "No folder connected",
                    caption = "Connect the status folder above to see statuses here."
                )
            }
            return@Column
        }

        if (loading && statuses.isEmpty()) {
            SkeletonGrid()
            return@Column
        }

        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalItemSpacing = 12.dp
        ) {
            if (filter == StatusFilter.ALL && query.isBlank() && statuses.isNotEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    SectionHeader(
                        title = "Recent",
                        caption = "Latest statuses first"
                    )
                }
                item(span = StaggeredGridItemSpan.FullLine) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        items(statuses.take(10), key = { it.id }) { item ->
                            StoryRing(
                                item = item,
                                saved = item.name in savedNames,
                                onClick = {
                                    onOpenPreview(statuses, statuses.indexOf(item))
                                }
                            )
                        }
                    }
                }
            }

            item(span = StaggeredGridItemSpan.FullLine) {
                SectionHeader(
                    title = "All statuses",
                    caption = "${filtered.size} of ${statuses.size}",
                    trailing = { RefreshButton(onRefresh = { vm.refreshStatuses() }) }
                )
            }

            item(span = StaggeredGridItemSpan.FullLine) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 10.dp)
                ) {
                    VaultChip(
                        text = "All",
                        selected = filter == StatusFilter.ALL,
                        onClick = { filter = StatusFilter.ALL }
                    )
                    VaultChip(
                        text = "Photos",
                        selected = filter == StatusFilter.PHOTOS,
                        onClick = { filter = StatusFilter.PHOTOS }
                    )
                    VaultChip(
                        text = "Videos",
                        selected = filter == StatusFilter.VIDEOS,
                        onClick = { filter = StatusFilter.VIDEOS }
                    )
                }
            }

            if (selectedIds.isNotEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    SelectionBar(
                        count = selectedIds.size,
                        onClear = { selectedIds = emptySet() },
                        onSave = {
                            vm.saveSelected(filtered.filter { it.id in selectedIds })
                            selectedIds = emptySet()
                        }
                    )
                }
            }

            if (filtered.isEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    if (loading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = VaultGreenBright)
                        }
                    } else if (statuses.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.Image,
                            title = "No statuses yet",
                            caption = "View a status in WhatsApp first — it will appear here."
                        )
                    } else {
                        EmptyState(
                            icon = Icons.Rounded.Search,
                            title = "Nothing matches",
                            caption = "Try a different search or filter."
                        )
                    }
                }
            }

            itemsIndexed(filtered, key = { _, item -> item.id }) { index, item ->
                StatusCard(
                    item = item,
                    saved = item.name in savedNames,
                    inSelectionMode = selectedIds.isNotEmpty(),
                    selected = item.id in selectedIds,
                    modifier = Modifier
                        .animateItem()
                        .fadeSlideIn(delayMillis = (index % 8) * 40),
                    onClick = {
                        if (selectedIds.isNotEmpty()) {
                            selectedIds = selectedIds.toggle(item.id)
                        } else {
                            onOpenPreview(filtered, index)
                        }
                    },
                    onLongClick = { selectedIds = selectedIds + item.id },
                    onSave = { vm.save(item) }
                )
            }
        }
    }
}

private fun Set<String>.toggle(id: String): Set<String> =
    if (id in this) this - id else this + id

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit) {
    Surface(
        color = VaultSurface,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, VaultBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = VaultTextMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(9.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = VaultTextPrimary),
                cursorBrush = SolidColor(VaultGreenBright),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Search by file name",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VaultTextMuted
                        )
                    }
                    inner()
                }
            )
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = VaultTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionBar(count: Int, onClear: () -> Unit, onSave: () -> Unit) {
    Surface(
        color = VaultSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, VaultBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear selection",
                    tint = VaultTextPrimary
                )
            }
            Text(
                text = "$count selected",
                style = MaterialTheme.typography.titleSmall,
                color = VaultTextPrimary
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onSave) {
                Text(text = "Save selected", color = VaultGreenBright)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StatusCard(
    item: StatusItem,
    saved: Boolean,
    inSelectionMode: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSave: () -> Unit
) {
    Surface(
        color = VaultSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, VaultBorder),
        modifier = modifier
    ) {
        Column {
            Box {
                MediaThumbnail(
                    uri = item.uri,
                    name = item.name,
                    isVideo = item.isVideo,
                    durationMs = item.durationMs,
                    aspectRatio = item.aspectRatio,
                    saved = saved,
                    selected = if (inSelectionMode) selected else null,
                    modifier = Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                )
                if (!inSelectionMode) {
                    SaveIconButton(
                        saved = saved,
                        onClick = onSave,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = VaultTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatRelativeTime(item.lastModified),
                    style = MaterialTheme.typography.labelSmall,
                    color = VaultTextMuted
                )
            }
        }
    }
}
