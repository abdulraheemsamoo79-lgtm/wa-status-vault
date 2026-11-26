package com.wastatusvault.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.wastatusvault.app.data.ShareUtils
import com.wastatusvault.app.data.StatusItem
import com.wastatusvault.app.ui.theme.VaultError
import com.wastatusvault.app.ui.theme.VaultGreen
import com.wastatusvault.app.ui.theme.VaultSurfaceVariant
import com.wastatusvault.app.ui.theme.VaultTextPrimary

/**
 * Full-screen swipe preview. Images render with Coil, videos with
 * ExoPlayer. The pager flings with a spring, Telegram-style.
 */
@Composable
fun PreviewScreen(
    items: List<StatusItem>,
    initialIndex: Int,
    savedNames: Set<String>,
    savedMode: Boolean,
    onClose: () -> Unit,
    onSave: (StatusItem) -> Unit,
    onDelete: (StatusItem) -> Unit
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    ) { items.size }

    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = VaultSpringSnappy
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            flingBehavior = flingBehavior,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = items[page]
            if (item.isVideo) {
                VideoPlayer(
                    uri = item.uri,
                    active = pagerState.currentPage == page
                )
            } else {
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top bar: back + file name + position.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                    )
                )
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = items.getOrNull(pagerState.currentPage)?.name ?: "",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${pagerState.currentPage + 1} of ${items.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        }

        // Bottom actions.
        val current = items.getOrNull(pagerState.currentPage)
        if (current != null) {
            val alreadySaved = current.name in savedNames
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (savedMode) {
                    PreviewActionButton(
                        icon = Icons.Rounded.Delete,
                        label = "Delete",
                        container = VaultSurfaceVariant,
                        tint = VaultError,
                        modifier = Modifier.weight(1f)
                    ) {
                        onDelete(current)
                        onClose()
                    }
                } else {
                    PrimaryButton(
                        text = if (alreadySaved) "Saved" else "Save",
                        icon = null,
                        enabled = !alreadySaved,
                        modifier = Modifier.weight(1f)
                    ) { onSave(current) }
                }
                PreviewActionButton(
                    icon = Icons.Rounded.Repeat,
                    label = "Repost",
                    container = VaultSurfaceVariant,
                    tint = VaultTextPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    try {
                        ShareUtils.repost(context, current.uri, current.mimeType)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Could not open WhatsApp.", Toast.LENGTH_SHORT).show()
                    }
                }
                PreviewActionButton(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    container = VaultSurfaceVariant,
                    tint = VaultTextPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    try {
                        ShareUtils.share(context, current.uri, current.mimeType)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Could not open the share sheet.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewActionButton(
    icon: ImageVector,
    label: String,
    container: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tint
            )
        }
    }
}

@Composable
private fun VideoPlayer(uri: android.net.Uri, active: Boolean) {
    val context = LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
        }
    }
    LaunchedEffect(active, player) {
        player.playWhenReady = active
        if (!active) player.pause()
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = true
                setBackgroundColor(android.graphics.Color.BLACK)
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
