package com.videograbber.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState

@Immutable
data class FloatingGlassTab(
    val label: String,
    val icon: ImageVector,
)

object FloatingGlassBottomBarDefaults {
    val Height = 68.dp
    val HorizontalMargin = 16.dp
    val BottomMargin = 12.dp
    val Shape = RoundedCornerShape(28.dp)

    /**
     * Extra room above the floating bar. Callers add the navigation-bar inset
     * on top of this value before using it as bottom content padding.
     */
    val ContentClearance = Height + BottomMargin + 20.dp
}

@Composable
fun FloatingGlassBottomBar(
    tabs: List<FloatingGlassTab>,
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
                start = FloatingGlassBottomBarDefaults.HorizontalMargin,
                end = FloatingGlassBottomBarDefaults.HorizontalMargin,
                bottom = FloatingGlassBottomBarDefaults.BottomMargin,
            )
    ) {
        GlassSurface(
            hazeState = hazeState,
            blurEnabled = blurEnabled,
            shape = FloatingGlassBottomBarDefaults.Shape,
            modifier = Modifier
                .fillMaxWidth()
                .height(FloatingGlassBottomBarDefaults.Height),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    FloatingGlassTabItem(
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

@Composable
private fun RowScope.FloatingGlassTabItem(
    tab: FloatingGlassTab,
    selected: Boolean,
    onClick: () -> Unit,
    badgeCount: Int,
) {
    val colors = NavigationBarItemDefaults.colors()
    val iconColor by animateColorAsState(
        targetValue = if (selected) colors.selectedIconColor else colors.unselectedIconColor,
        animationSpec = tween(150),
        label = "navIconColor",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) colors.selectedTextColor else colors.unselectedTextColor,
        animationSpec = tween(150),
        label = "navLabelColor",
    )
    val indicatorColor by animateColorAsState(
        targetValue = if (selected) colors.selectedIndicatorColor else Color.Transparent,
        animationSpec = tween(150),
        label = "navIndicatorColor",
    )

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(horizontal = 2.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(indicatorColor),
                contentAlignment = Alignment.Center,
            ) {
                if (badgeCount > 0) {
                    BadgedBox(
                        badge = {
                            Badge {
                                Text("$badgeCount")
                            }
                        }
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = iconColor,
                        )
                    }
                } else {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = iconColor,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = tab.label,
                color = labelColor,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
            )
        }
    }
}
