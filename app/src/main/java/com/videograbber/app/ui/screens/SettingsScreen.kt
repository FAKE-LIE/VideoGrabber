package com.videograbber.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.videograbber.app.BuildConfig
import com.videograbber.app.R
import com.videograbber.app.domain.model.ThemeMode
import com.videograbber.app.domain.model.GlassEffectMode
import com.videograbber.app.domain.model.AppIconStyle
import com.videograbber.app.ui.components.AuroraSegmentedControl
import com.videograbber.app.ui.components.AuroraListGroup
import com.videograbber.app.ui.components.AuroraListRow
import com.videograbber.app.ui.components.AuroraAppIcon
import com.videograbber.app.ui.components.AuroraSectionLabel
import com.videograbber.app.ui.designsystem.AuroraRadii
import com.videograbber.app.ui.designsystem.AuroraPalette
import com.videograbber.app.ui.designsystem.AuroraTypography

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    glassEffect: GlassEffectMode,
    effectiveGlassEffect: GlassEffectMode,
    onSelectGlassEffect: (GlassEffectMode) -> Unit,
    appIconStyle: AppIconStyle,
    onOpenDetail: (SettingsDetail) -> Unit,
    onOpenSniffer: () -> Unit,
    bottomContentPadding: Dp,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 8.dp,
            end = 16.dp,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            SettingsGroup(title = stringResource(R.string.settings_group_appearance)) {
                AuroraListGroup {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 12.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                                .forEach { mode ->
                                    ThemePreviewCard(
                                        mode = mode,
                                        selected = mode == themeMode,
                                        onClick = { onSelectTheme(mode) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    )
                    AuroraListRow(
                        title = stringResource(R.string.settings_theme_center_entry),
                        icon = Icons.Rounded.Palette,
                        onClick = { onOpenDetail(SettingsDetail.THEME) },
                        showDivider = true,
                    )
                    Column(
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 12.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.glass_effect_title),
                            style = AuroraTypography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AuroraSegmentedControl(
                            labels = GlassEffectMode.entries.map {
                                stringResource(it.labelRes)
                            },
                            selectedIndex = glassEffect.ordinal,
                            onSelect = {
                                onSelectGlassEffect(
                                    GlassEffectMode.entries[it]
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(R.string.glass_effect_desc),
                            style = AuroraTypography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (effectiveGlassEffect != glassEffect) {
                            Text(
                                text = stringResource(
                                    R.string.glass_effect_effective,
                                    stringResource(effectiveGlassEffect.labelRes),
                                ),
                                style = AuroraTypography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    )
                    AuroraListRow(
                        title = stringResource(R.string.settings_language_entry),
                        icon = Icons.Rounded.Language,
                        onClick = { onOpenDetail(SettingsDetail.LANGUAGE) },
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.settings_category_download)) {
                AuroraListGroup {
                    AuroraListRow(
                        title = stringResource(R.string.settings_download_settings_title),
                        icon = Icons.Rounded.Download,
                        onClick = { onOpenDetail(SettingsDetail.DOWNLOAD) },
                        showDivider = true,
                    )
                    AuroraListRow(
                        title = stringResource(R.string.settings_extraction_settings_title),
                        icon = Icons.Rounded.Tune,
                        onClick = { onOpenDetail(SettingsDetail.EXTRACTION) },
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.web_sniffer_title)) {
                AuroraListGroup {
                    AuroraListRow(
                        title = stringResource(R.string.settings_web_sniffer_action),
                        icon = Icons.Rounded.TravelExplore,
                        onClick = onOpenSniffer,
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.settings_category_cookie)) {
                AuroraListGroup {
                    AuroraListRow(
                        title = stringResource(R.string.settings_cookie_entry),
                        icon = Icons.Rounded.Cookie,
                        onClick = { onOpenDetail(SettingsDetail.COOKIE) },
                        showDivider = true,
                    )
                    AuroraListRow(
                        title = stringResource(R.string.platform_cookie_entry),
                        icon = Icons.Rounded.Key,
                        onClick = { onOpenDetail(SettingsDetail.PLATFORM_COOKIES) },
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.settings_category_logs)) {
                AuroraListGroup {
                    AuroraListRow(
                        title = stringResource(R.string.settings_logs_entry),
                        icon = Icons.AutoMirrored.Rounded.Article,
                        onClick = { onOpenDetail(SettingsDetail.LOGS) },
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.settings_category_support)) {
                AuroraListGroup {
                    AuroraListRow(
                        title = stringResource(R.string.settings_support_entry),
                        icon = Icons.Rounded.Favorite,
                        onClick = { onOpenDetail(SettingsDetail.DONATE) },
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.settings_group_version)) {
                AuroraListGroup {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AuroraAppIcon(style = appIconStyle)
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = AuroraTypography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(
                                    R.string.settings_about_version,
                                    BuildConfig.VERSION_NAME,
                                    BuildConfig.VERSION_CODE,
                                ),
                                style = AuroraTypography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    )
                    AuroraListRow(
                        title = stringResource(R.string.update_check),
                        icon = Icons.Rounded.SystemUpdate,
                        onClick = { onOpenDetail(SettingsDetail.UPDATE) },
                        showDivider = true,
                    )
                    AuroraListRow(
                        title = stringResource(R.string.settings_about_short),
                        icon = Icons.Rounded.Info,
                        onClick = { onOpenDetail(SettingsDetail.ABOUT) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AuroraSectionLabel(title = title)
        content()
    }
}

@Composable
private fun ThemePreviewCard(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(AuroraRadii.Medium))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ThemeMiniPreview(mode = mode)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(mode.labelRes),
                style = AuroraTypography.labelMedium,
                maxLines = 1,
            )
            if (selected) {
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.theme_selected),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ThemeMiniPreview(mode: ThemeMode) {
    val lightBackground = AuroraPalette.LightSurface
    val darkBackground = AuroraPalette.DarkBackground
    val lightContent = AuroraPalette.LightText
    val darkContent = AuroraPalette.DarkText

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .width(54.dp)
                .height(68.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    when (mode) {
                        ThemeMode.LIGHT -> lightBackground
                        ThemeMode.DARK -> darkBackground
                        ThemeMode.SYSTEM -> lightBackground
                    }
                ),
        ) {
            if (mode == ThemeMode.SYSTEM) {
                MiniPhoneScreen(
                    contentColor = lightContent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                MiniPhoneScreen(
                    contentColor = darkContent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(darkBackground),
                )
            } else {
                MiniPhoneScreen(
                    contentColor = if (mode == ThemeMode.LIGHT) lightContent else darkContent,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun MiniPhoneScreen(
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(5.dp)
                .clip(CircleShape)
                .background(contentColor.copy(alpha = 0.85f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(4.dp)
                .clip(CircleShape)
                .background(contentColor.copy(alpha = 0.35f)),
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(contentColor.copy(alpha = 0.12f)),
        )
    }
}
