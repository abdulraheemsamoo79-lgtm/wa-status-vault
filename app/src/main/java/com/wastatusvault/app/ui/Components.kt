package com.wastatusvault.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.wastatusvault.app.data.StatusItem
import com.wastatusvault.app.data.StatusSource
import com.wastatusvault.app.ui.theme.VaultBorder
import com.wastatusvault.app.ui.theme.VaultGreen
import com.wastatusvault.app.ui.theme.VaultGreenBright
import com.wastatusvault.app.ui.theme.VaultSavedRing
import com.wastatusvault.app.ui.theme.VaultSurface
import com.wastatusvault.app.ui.theme.VaultSurfaceVariant
import com.wastatusvault.app.ui.theme.VaultTextMuted
import com.wastatusvault.app.ui.theme.VaultTextPrimary

/**
 * Telegram-style motion: fast, springy, physical. One shared spring spec so
 * every animation in the app has the same feel — never slow, never linear.
 */
val VaultSpringFloat = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMediumLow
)

val VaultSpringSnappy = spring<Float>(
    dampingRatio = 0.85f,
    stiffness = Spring.StiffnessMedium
)

// ----------------------------------------------------------------------
// Tabs
// ----------------------------------------------------------------------

enum class VaultTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    STATUSES("Statuses", Icons.Rounded.GridView, Icons.Filled.GridView),
    SAVED("Saved", Icons.Rounded.PhotoLibrary, Icons.Filled.PhotoLibrary),
    TOOLS("Tools", Icons.Rounded.Build, Icons.Filled.Build)
}

// ----------------------------------------------------------------------
// Small building blocks
// ----------------------------------------------------------------------

/** Staggered fade + rise used when grid content first appears. */
@Composable
fun Modifier.fadeSlideIn(delayMillis: Int = 0): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 300, delayMillis = delayMillis))
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 28f
    }
}

/** Solid green primary action, with a springy press scale. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scaleAnim = remember { Animatable(1f) }
    LaunchedEffect(pressed) {
        scaleAnim.animateTo(if (pressed) 0.96f else 1f, VaultSpringFloat)
    }
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .scale(scaleAnim.value)
            .clip(shape)
            .background(if (enabled) VaultGreen else VaultSurfaceVariant)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
    }
}

/** Filter chip: selected colour animates instead of snapping. */
@Composable
fun VaultChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) VaultGreen else VaultSurfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else VaultTextMuted,
        animationSpec = tween(durationMillis = 200),
        label = "chipFg"
    )
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg
        )
    }
}

/** "Recent" / "All statuses" header with a muted count caption. */
@Composable
fun SectionHeader(
    title: String,
    caption: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = VaultTextPrimary
            )
            if (caption != null) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = VaultTextMuted
                )
            }
        }
        if (trailing != null) trailing()
    }
}

/** Refresh button that spins smoothly through a full turn on every tap. */
@Composable
fun RefreshButton(onRefresh: () -> Unit) {
    val rotation = remember { Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.material3.IconButton(
        onClick = {
            onRefresh()
            scope.launch {
                rotation.animateTo(
                    rotation.value + 360f,
                    tween(durationMillis = 550, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                )
            }
        }
    ) {
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Refresh",
            tint = VaultTextMuted,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = rotation.value }
        )
    }
}

// ----------------------------------------------------------------------
// Story rings + source switch
// ----------------------------------------------------------------------

/**
 * Story ring for the Recent row. Bright green ring = new / not saved yet,
 * grey ring = already saved. Springs back after a press.
 */
@Composable
fun StoryRing(
    item: StatusItem,
    saved: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scaleAnim = remember { Animatable(1f) }
    LaunchedEffect(pressed) {
        scaleAnim.animateTo(if (pressed) 0.9f else 1f, VaultSpringFloat)
    }
    // Subtle scale-in on first appearance.
    val appear = remember { Animatable(0.8f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, VaultSpringFloat) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(68.dp)
    ) {
        Box(
            modifier = Modifier
                .scale(scaleAnim.value * appear.value)
                .size(62.dp)
                .border(
                    width = 2.dp,
                    color = if (saved) VaultSavedRing else VaultGreenBright,
                    shape = CircleShape
                )
                .padding(3.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(bounded = false),
                    onClick = onClick
                )
        ) {
            AsyncImage(
                model = item.uri,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
            if (item.isVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(VaultGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = formatRelativeTime(item.lastModified),
            style = MaterialTheme.typography.labelSmall,
            color = VaultTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** WhatsApp / WA Business switch with a sliding spring indicator. */
@Composable
fun SourceSwitch(
    selected: StatusSource,
    onSelect: (StatusSource) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(StatusSource.WHATSAPP, StatusSource.BUSINESS)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(VaultSurface)
            .border(1.dp, VaultBorder, RoundedCornerShape(999.dp))
            .padding(4.dp)
    ) {
        val segmentWidth = (maxWidth - 8.dp) / 2
        val targetIndex = options.indexOf(selected)
        val offsetX = remember { Animatable(0f) }
        LaunchedEffect(targetIndex) {
            offsetX.animateTo(targetIndex.toFloat(), VaultSpringFloat)
        }
        Box(
            modifier = Modifier
                .offset(x = segmentWidth * offsetX.value)
                .width(segmentWidth)
                .height(36.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(VaultGreen.copy(alpha = 0.22f))
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEach { option ->
                val isSelected = option == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) VaultGreenBright else VaultTextMuted,
                    animationSpec = tween(durationMillis = 180),
                    label = "switchText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelect(option) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (option == StatusSource.WHATSAPP) "WhatsApp" else "WA Business",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// Grid media cards
// ----------------------------------------------------------------------

/**
 * Circular quick-save button. When a save completes, the download icon
 * morphs into a green check with a small spring bounce.
 */
@Composable
fun SaveIconButton(
    saved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(saved) {
        if (saved) {
            bounce.snapTo(0.65f)
            bounce.animateTo(1f, VaultSpringFloat)
        }
    }
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(VaultSurface.copy(alpha = 0.92f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = saved,
            transitionSpec = {
                (fadeIn(tween(140)) + scaleIn(initialScale = 0.6f, animationSpec = VaultSpringFloat))
                    .togetherWith(fadeOut(tween(90)))
            },
            label = "saveIcon"
        ) { isSaved ->
            Icon(
                imageVector = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Download,
                contentDescription = if (isSaved) "Saved" else "Save",
                tint = if (isSaved) VaultGreenBright else VaultTextPrimary,
                modifier = Modifier
                    .size(19.dp)
                    .scale(bounce.value)
            )
        }
    }
}

/**
 * The media area of a grid card: real thumbnail, a soft black scrim at the
 * bottom for legibility, a duration pill for videos, a Saved tick badge,
 * and a selection check overlay when multi-select is active.
 */
@Composable
fun MediaThumbnail(
    uri: Any,
    name: String,
    isVideo: Boolean,
    durationMs: Long,
    aspectRatio: Float,
    saved: Boolean,
    selected: Boolean?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .background(VaultSurfaceVariant)
    ) {
        AsyncImage(
            model = uri,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Soft scrim, only at the bottom, only for legibility.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(44.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                    )
                )
        )

        if (isVideo) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = formatDuration(durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }

        if (saved) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = VaultGreenBright,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "Saved",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }

        if (selected != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) VaultGreen else Color.Black.copy(alpha = 0.45f))
                    .border(
                        width = 1.5.dp,
                        color = if (selected) VaultGreen else Color.White.copy(alpha = 0.8f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/** One muted icon + one line of text. Nothing else. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = VaultTextMuted,
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = VaultTextPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = caption,
            style = MaterialTheme.typography.bodyMedium,
            color = VaultTextMuted
        )
    }
}

/** Shared bordered card container used by onboarding / tools screens. */
@Composable
fun VaultCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = VaultSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, VaultBorder)
    ) {
        content()
    }
}

// ----------------------------------------------------------------------
// Bottom navigation — WhatsApp-style bar, sliding green pill
// ----------------------------------------------------------------------

@Composable
fun VaultBottomBar(
    tab: VaultTab,
    onTabChange: (VaultTab) -> Unit
) {
    Surface(
        color = VaultSurface,
        border = BorderStroke(1.dp, VaultBorder)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val tabs = VaultTab.entries
            val itemWidth = maxWidth / tabs.size
            val pillWidth = 62.dp
            val targetIndex = tabs.indexOf(tab)
            val pillOffset = remember { Animatable(targetIndex.toFloat()) }
            LaunchedEffect(targetIndex) {
                pillOffset.animateTo(targetIndex.toFloat(), VaultSpringFloat)
            }
            // Sliding selected pill behind the icons.
            Box(
                modifier = Modifier
                    .offset(
                        x = itemWidth * pillOffset.value + (itemWidth - pillWidth) / 2,
                        y = 9.dp
                    )
                    .width(pillWidth)
                    .height(32.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(VaultGreen.copy(alpha = 0.22f))
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                tabs.forEach { item ->
                    val isSelected = item == tab
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) VaultGreenBright else VaultTextMuted,
                        animationSpec = tween(durationMillis = 180),
                        label = "navTint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onTabChange(item) }
                            .padding(top = 13.dp, bottom = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) VaultTextPrimary else VaultTextMuted
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// Loading skeletons (shimmer only while loading)
// ----------------------------------------------------------------------

@Composable
fun SkeletonGrid() {
    val pulse = remember { Animatable(0.35f) }
    LaunchedEffect(Unit) {
        while (true) {
            pulse.animateTo(0.75f, tween(durationMillis = 650))
            pulse.animateTo(0.35f, tween(durationMillis = 650))
        }
    }
    val ratios = listOf(0.75f, 1.2f, 0.6f, 1.0f, 0.8f, 0.55f)
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalItemSpacing = 12.dp
    ) {
        items(ratios.size) { index ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratios[index])
                    .clip(RoundedCornerShape(18.dp))
                    .background(VaultSurfaceVariant.copy(alpha = pulse.value))
            )
        }
    }
}
