package com.videograbber.app.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private const val BarDragCatchUpNanos = 100_000_000f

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
                val barWidthPx = tabWidthPx * tabs.size
                val inset = AuroraSpacing.XXSmall
                val indicatorHeight =
                    AuroraBottomBarDefaults.Height - inset * 2
                val baseIndicatorWidth = tabWidth - inset * 2
                val baseIndicatorWidthPx = with(density) { baseIndicatorWidth.toPx() }
                val lastIndex = tabs.lastIndex
                val flingThreshold = with(density) { 600.dp.toPx() }
                val catchUpThreshold = with(density) { 16.dp.toPx() }
                val scope = rememberCoroutineScope()
                val currentOnSelect by rememberUpdatedState(onSelect)
                val position = remember(tabWidthPx, tabs.size) {
                    Animatable(tabWidthPx * (selectedIndex + 0.5f))
                }
                val stretch = remember { Animatable(1f) }
                var initialized by remember { mutableStateOf(false) }
                var dragTargetCenter by remember {
                    mutableFloatStateOf(tabWidthPx * (selectedIndex + 0.5f))
                }
                var dragJob by remember { mutableStateOf<Job?>(null) }
                val positionState = position.asState()

                LaunchedEffect(selectedIndex) {
                    if (!initialized) {
                        initialized = true
                        return@LaunchedEffect
                    }
                    dragJob?.cancel()
                    dragJob = null
                    launch {
                        position.animateTo(
                            targetValue = tabWidthPx * (selectedIndex + 0.5f),
                            animationSpec = AuroraMotion.NavPosition,
                        )
                    }
                    stretch.snapTo(1.12f)
                    stretch.animateTo(
                        targetValue = 1f,
                        animationSpec = AuroraMotion.NavStretch,
                    )
                }

                LaunchedEffect(enabled) {
                    if (!enabled) {
                        dragJob?.cancel()
                        dragJob = null
                        dragTargetCenter = tabWidthPx * (selectedIndex + 0.5f)
                    }
                }

                val top = inset

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (enabled) Modifier.systemGestureExclusion() else Modifier)
                        .pointerInput(enabled, selectedIndex, tabWidthPx, barWidthPx) {
                            if (!enabled) return@pointerInput
                            val velocityTracker = VelocityTracker()
                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    dragJob?.cancel()
                                    val target = navDragCenterForX(
                                        x = startOffset.x,
                                        tabWidthPx = tabWidthPx,
                                        barWidthPx = barWidthPx,
                                    )
                                    dragTargetCenter = target
                                    val startCenter = position.value
                                    velocityTracker.resetTracking()
                                    velocityTracker.addPosition(
                                        SystemClock.uptimeMillis(),
                                        startOffset,
                                    )
                                    dragJob = scope.launch {
                                        if (abs(target - startCenter) > catchUpThreshold) {
                                            val startTime = withFrameNanos { it }
                                            var progress = 0f
                                            while (progress < 1f) {
                                                withFrameNanos { now ->
                                                    progress = (
                                                        (now - startTime) /
                                                            BarDragCatchUpNanos
                                                        ).coerceIn(0f, 1f)
                                                }
                                                val eased = 1f -
                                                    (1f - progress) * (1f - progress) * (1f - progress)
                                                val currentTarget = dragTargetCenter
                                                position.snapTo(
                                                    startCenter +
                                                        (currentTarget - startCenter) * eased
                                                )
                                            }
                                            position.snapTo(dragTargetCenter)
                                        } else {
                                            position.snapTo(target)
                                        }
                                        snapshotFlow { dragTargetCenter }.collect { targetCenter ->
                                            position.snapTo(targetCenter)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    val currentPosition =
                                        dragTargetCenter / tabWidthPx - 0.5f
                                    val target = resolveNavDragTarget(
                                        currentPosition = currentPosition,
                                        velocityX = velocityTracker.calculateVelocity().x,
                                        lastIndex = lastIndex,
                                        flingThreshold = flingThreshold,
                                    )
                                    dragJob?.cancel()
                                    dragJob = null
                                    dragTargetCenter = tabWidthPx * (target + 0.5f)
                                    if (target == selectedIndex) {
                                        scope.launch {
                                            launch {
                                                position.animateTo(
                                                    targetValue =
                                                        tabWidthPx * (target + 0.5f),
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
                                    dragJob?.cancel()
                                    dragJob = null
                                    dragTargetCenter =
                                        tabWidthPx * (selectedIndex + 0.5f)
                                    scope.launch {
                                        launch {
                                            position.animateTo(
                                                targetValue =
                                                    tabWidthPx * (selectedIndex + 0.5f),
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
                                    dragTargetCenter = navDragCenterForX(
                                        x = change.position.x,
                                        tabWidthPx = tabWidthPx,
                                        barWidthPx = barWidthPx,
                                    )
                                    change.consume()
                                },
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .offset {
                                val center = positionState.value
                                IntOffset(
                                    x = (center - baseIndicatorWidthPx / 2f).roundToInt(),
                                    y = top.roundToPx(),
                                )
                            }
                            .width(baseIndicatorWidth)
                            .height(indicatorHeight)
                            .clip(AuroraPillShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                            .graphicsLayer {
                                scaleX = stretch.value
                            },
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            AuroraNavBarItem(
                                tab = tab,
                                index = index,
                                selected = selectedIndex == index,
                                positionState = positionState,
                                tabWidthPx = tabWidthPx,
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
    index: Int,
    selected: Boolean,
    positionState: State<Float>,
    tabWidthPx: Float,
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
    val labelColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val neutralColor = MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = MaterialTheme.colorScheme.primary
    val iconPainter = rememberVectorPainter(tab.icon)
    val iconModifier = Modifier
        .size(24.dp)
        .graphicsLayer {
            scaleX = iconScale
            scaleY = iconScale
        }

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
                    AuroraNavIcon(
                        painter = iconPainter,
                        positionState = positionState,
                        tabWidthPx = tabWidthPx,
                        index = index,
                        neutralColor = neutralColor,
                        accentColor = accentColor,
                        modifier = iconModifier,
                    )
                }
            } else {
                AuroraNavIcon(
                    painter = iconPainter,
                    positionState = positionState,
                    tabWidthPx = tabWidthPx,
                    index = index,
                    neutralColor = neutralColor,
                    accentColor = accentColor,
                    modifier = iconModifier,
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

@Composable
private fun AuroraNavIcon(
    painter: Painter,
    positionState: State<Float>,
    tabWidthPx: Float,
    index: Int,
    neutralColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val tabPosition = positionState.value / tabWidthPx - 0.5f
        val selectionFraction = (1f - abs(tabPosition - index)).coerceIn(0f, 1f)
        val tint = lerp(neutralColor, accentColor, selectionFraction)
        val canvasSize = size
        with(painter) {
            draw(
                size = canvasSize,
                colorFilter = ColorFilter.tint(tint),
            )
        }
    }
}

internal fun navDragCenterForX(
    x: Float,
    tabWidthPx: Float,
    barWidthPx: Float,
): Float {
    if (tabWidthPx <= 0f || barWidthPx <= tabWidthPx) return tabWidthPx / 2f
    return x.coerceIn(
        tabWidthPx / 2f,
        barWidthPx - tabWidthPx / 2f,
    )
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
