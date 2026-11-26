package com.wastatusvault.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wastatusvault.app.data.SavedItem
import com.wastatusvault.app.data.ShareUtils
import com.wastatusvault.app.data.StatusItem
import com.wastatusvault.app.data.toStatusItem
import com.wastatusvault.app.ui.theme.VaultBorder
import com.wastatusvault.app.ui.theme.VaultError
import com.wastatusvault.app.ui.theme.VaultGreenBright
import com.wastatusvault.app.ui.theme.VaultSurface
import com.wastatusvault.app.ui.theme.VaultTextMuted
import com.wastatusvault.app.ui.theme.VaultTextPrimary

@Composable
fun SavedScreen(
    vm: AppViewModel,
    onOpenPreview: (List<StatusItem>, Int) -> Unit
) {
    val savedItems by vm.savedItems.collectAsState()
    val context = LocalContext.current
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalItemSpacing = 12.dp
        ) {
            item(span = StaggeredGridItemSpan.FullLine) {
                SectionHeader(
                    title = "Saved",
                    caption = if (savedItems.isEmpty()) {
                        "Stored in Pictures and Movies under WAStatusVault"
                    } else {
                        "${savedItems.size} ${if (savedItems.size == 1) "item" else "items"} in your gallery"
                    },
                    trailing = { RefreshButton(onRefresh = { vm.refreshSaved() }) }
                )
            }

            if (selectedIds.isNotEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    SavedSelectionBar(
                        count = selectedIds.size,
                        onClear = { selectedIds = emptySet() },
                        onShare = {
                            val chosen = savedItems.filter { it.id in selectedIds }
                            try {
                                ShareUtils.shareMultiple(context, chosen.map { it.uri })
                            } catch (e: Exception) {
                                vm.postMessage("Could not open the share sheet.")
                            }
                            selectedIds = emptySet()
                        },
                        onDelete = {
                            vm.deleteSaved(savedItems.filter { it.id in selectedIds })
                            selectedIds = emptySet()
                        }
                    )
                }
            }

            if (savedItems.isEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    EmptyState(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "Nothing saved yet",
                        caption = "Statuses you save will appear here and in your gallery."
                    )
                }
            }

            itemsIndexed(savedItems, key = { _, item -> item.id }) { index, item ->
                SavedCard(
                    item = item,
                    inSelectionMode = selectedIds.isNotEmpty(),
                    selected = item.id in selectedIds,
                    modifier = Modifier
                        .animateItem()
                        .fadeSlideIn(delayMillis = (index % 8) * 40),
                    onClick = {
                        if (selectedIds.isNotEmpty()) {
                            selectedIds = if (item.id in selectedIds) {
                                selectedIds - item.id
                            } else {
                                selectedIds + item.id
                            }
                        } else {
                            onOpenPreview(savedItems.map { it.toStatusItem() }, index)
                        }
                    },
                    onLongClick = { selectedIds = selectedIds + item.id }
                )
            }
        }
    }
}

@Composable
private fun SavedSelectionBar(
    count: Int,
    onClear: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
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
            TextButton(onClick = onShare) {
                Text(text = "Share", color = VaultGreenBright)
            }
            TextButton(onClick = onDelete) {
                Text(text = "Delete", color = VaultError)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedCard(
    item: SavedItem,
    inSelectionMode: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Surface(
        color = VaultSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, VaultBorder),
        modifier = modifier
    ) {
        Column {
            MediaThumbnail(
                uri = item.uri,
                name = item.name,
                isVideo = item.isVideo,
                durationMs = item.durationMs,
                aspectRatio = item.aspectRatio,
                saved = false,
                selected = if (inSelectionMode) selected else null,
                modifier = Modifier.combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
            )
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
