package com.videograbber.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlinx.coroutines.launch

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
                val tabWidth = maxWidth / tabs.size
                val indicatorHeight = 52.dp
                val baseIndicatorWidth = tabWidth - AuroraSpacing.Small
                val position = remember { Animatable(selectedIndex.toFloat()) }
                val stretch = remember { Animatable(1f) }
                var initialized by remember { mutableStateOf(false) }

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
                    stretch.snapTo(1.16f)
                    stretch.animateTo(
                        targetValue = 1f,
                        animationSpec = AuroraMotion.NavStretch,
                    )
                }

                val currentWidth = baseIndicatorWidth * stretch.value
                val center = tabWidth * (position.value + 0.5f)
                val left = center - currentWidth / 2
                val top = (AuroraBottomBarDefaults.Height - indicatorHeight) / 2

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
                        AuroraNavBarItem(
                            tab = tab,
                            selected = selectedIndex == index,
                            onClick = { onSelect(index) },
                            badgeCount = if (index == 1) activeDownloadCount else 0,
                        )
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
    onClick: () -> Unit,
    badgeCount: Int,
) {
    val iconColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(
            durationMillis = AuroraMotion.StandardMs,
            easing = AuroraMotion.StandardEasing,
        ),
        label = "navIconColor",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(
            durationMillis = AuroraMotion.StandardMs,
            easing = AuroraMotion.StandardEasing,
        ),
        label = "navLabelColor",
    )

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(
                selected = selected,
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
                        modifier = Modifier.size(24.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp),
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
