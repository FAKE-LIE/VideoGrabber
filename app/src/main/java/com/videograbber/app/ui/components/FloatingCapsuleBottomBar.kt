package com.videograbber.app.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.videograbber.app.ui.designsystem.AuroraMotion
import com.videograbber.app.ui.designsystem.AuroraPillShape
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

@Immutable
data class AuroraNavTab(
    val label: String,
    val icon: ImageVector,
)

object AuroraBottomBarDefaults {
    val Height = 68.dp
    val HorizontalMargin = AuroraSpacing.Large
    val BottomMargin = AuroraSpacing.Medium
    val Shape = AuroraPillShape
    val ContentClearance = Height + BottomMargin + 20.dp
}

@Composable
fun FloatingCapsuleBottomBar(
    tabs: List<AuroraNavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    activeDownloadCount: Int,
    hazeState: HazeState,
    blurEnabled: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = AuroraBottomBarDefaults.HorizontalMargin,
                end = AuroraBottomBarDefaults.HorizontalMargin,
                bottom = AuroraBottomBarDefaults.BottomMargin,
            )
    ) {
        GlassSurface(
            hazeState = hazeState,
            blurEnabled = blurEnabled,
            shape = AuroraBottomBarDefaults.Shape,
            modifier = Modifier
                .fillMaxWidth()
                .height(AuroraBottomBarDefaults.Height),
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
            ) {
                val density = LocalDensity.current
                val tabWidth = maxWidth / tabs.size
                val tabWidthPx = with(density) { tabWidth.toPx() }
                val inset = AuroraSpacing.XXSmall
                val indicatorHeight =
                    AuroraBottomBarDefaults.Height - inset * 2
                val baseIndicatorWidth = tabWidth - inset * 2
                val lastIndex = tabs.lastIndex
                val flingThreshold = with(density) { 600.dp.toPx() }
                val scope = rememberCoroutineScope()
                val currentOnSelect by rememberUpdatedState(onSelect)
                val position = remember { Animatable(selectedIndex.toFloat()) }
                val stretch = remember { Animatable(1f) }
                var initialized by remember { mutableStateOf(false) }
                var isDragging by remember { mutableStateOf(false) }
                var dragTarget by remember { mutableFloatStateOf(selectedIndex.toFloat()) }

                LaunchedEffect(selectedIndex) {
                    if (!initialized) {
                        initialized = true
                        return@LaunchedEffect
                    }
                    launch {
                        position.animateTo(
                            targetValue = selectedIndex.toFloat(),
                            animationSpec = AuroraMotion.NavPosition,
                        )
                    }
                    stretch.snapTo(1.12f)
                    stretch.animateTo(
                        targetValue = 1f,
                        animationSpec = AuroraMotion.NavStretch,
                    )
                }

                LaunchedEffect(isDragging) {
                    if (!isDragging) return@LaunchedEffect
                    snapshotFlow { dragTarget }.collectLatest { target ->
                        position.animateTo(
                            targetValue = target,
                            animationSpec = AuroraMotion.NavDrag,
                        )
                    }
                }

                LaunchedEffect(enabled) {
                    if (!enabled) {
                        isDragging = false
                        dragTarget = selectedIndex.toFloat()
                    }
                }

                val currentWidth = baseIndicatorWidth * stretch.value
                val center = tabWidth * (position.value + 0.5f)
                val left = center - currentWidth / 2
                val top = inset

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (enabled) Modifier.systemGestureExclusion() else Modifier)
                        .pointerInput(enabled, selectedIndex, tabWidthPx) {
                            if (!enabled) return@pointerInput
                            val velocityTracker = VelocityTracker()
                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    velocityTracker.resetTracking()
                                    velocityTracker.addPosition(
                                        SystemClock.uptimeMillis(),
                                        startOffset,
                                    )
                                    dragTarget = navDragPositionForX(
                                        x = startOffset.x,
                                        tabWidthPx = tabWidthPx,
                                        lastIndex = lastIndex,
                                    )
                                    isDragging = true
                                },
                                onDragEnd = {
                                    val target = resolveNavDragTarget(
                                        currentPosition = dragTarget,
                                        velocityX = velocityTracker.calculateVelocity().x,
                                        lastIndex = lastIndex,
                                        flingThreshold = flingThreshold,
                                    )
                                    dragTarget = target.toFloat()
                                    isDragging = false
                                    if (target == selectedIndex) {
                                        scope.launch {
                                            launch {
                                                position.animateTo(
                                                    targetValue = target.toFloat(),
                                                    animationSpec = AuroraMotion.NavPosition,
                                                )
                                            }
                                            launch {
                                                stretch.snapTo(1.12f)
                                                stretch.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = AuroraMotion.NavStretch,
                                                )
                                            }
                                        }
                                    } else {
                                        currentOnSelect(target)
                                    }
                                },
                                onDragCancel = {
                                    dragTarget = selectedIndex.toFloat()
                                    isDragging = false
                                    scope.launch {
                                        launch {
                                            position.animateTo(
                                                targetValue = selectedIndex.toFloat(),
                                                animationSpec = AuroraMotion.NavPosition,
                                            )
                                        }
                                        launch {
                                            stretch.snapTo(1.12f)
                                            stretch.animateTo(
                                                targetValue = 1f,
                                                animationSpec = AuroraMotion.NavStretch,
                                            )
                                        }
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    velocityTracker.addPosition(
                                        change.uptimeMillis,
                                        change.position,
                                    )
                                    dragTarget = navDragPositionForX(
                                        x = change.position.x,
                                        tabWidthPx = tabWidthPx,
                                        lastIndex = lastIndex,
                                    )
                                    change.consume()
                                },
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = left.roundToPx(),
                                    y = top.roundToPx(),
                                )
                            }
                            .width(currentWidth)
                            .height(indicatorHeight)
                            .clip(AuroraPillShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val selectionFraction =
                                (1f - abs(position.value - index)).coerceIn(0f, 1f)
                            AuroraNavBarItem(
                                tab = tab,
                                selected = selectedIndex == index,
                                selectionFraction = selectionFraction,
                                onClick = { currentOnSelect(index) },
                                badgeCount = if (index == 1) activeDownloadCount else 0,
                                enabled = enabled,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.AuroraNavBarItem(
    tab: AuroraNavTab,
    selected: Boolean,
    selectionFraction: Float,
    onClick: () -> Unit,
    badgeCount: Int,
    enabled: Boolean,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val iconScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = AuroraMotion.NavPress,
        label = "navIconPress",
    )
    val iconColor = lerp(
        MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.primary,
        selectionFraction,
    )
    val labelColor = iconColor

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(AuroraPillShape)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
                role = Role.Tab,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            if (badgeCount > 0) {
                BadgedBox(
                    badge = { Badge { Text("$badgeCount") } },
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                    )
                }
            } else {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                )
            }
            Spacer(Modifier.size(AuroraSpacing.XXSmall))
            Text(
                text = tab.label,
                color = labelColor,
                style = AuroraTypography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = AuroraSpacing.XXSmall),
            )
        }
    }
}

internal fun navDragPositionForX(
    x: Float,
    tabWidthPx: Float,
    lastIndex: Int,
): Float {
    if (lastIndex <= 0 || tabWidthPx <= 0f) return 0f
    return (x / tabWidthPx - 0.5f).coerceIn(0f, lastIndex.toFloat())
}

internal fun resolveNavDragTarget(
    currentPosition: Float,
    velocityX: Float,
    lastIndex: Int,
    flingThreshold: Float,
): Int {
    if (lastIndex <= 0) return 0
    val position = currentPosition.coerceIn(0f, lastIndex.toFloat())
    return when {
        velocityX > flingThreshold -> minOf(lastIndex, floor(position).toInt() + 1)
        velocityX < -flingThreshold -> maxOf(0, ceil(position).toInt() - 1)
        else -> position.roundToInt().coerceIn(0, lastIndex)
    }
}
