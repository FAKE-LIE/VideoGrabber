package com.videograbber.app.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.videograbber.app.R
import com.videograbber.app.domain.model.AppIconStyle
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.SplashImage
import com.videograbber.app.domain.model.ThemePreset
import com.videograbber.app.domain.model.ThemeMode
import com.videograbber.app.domain.model.WallpaperStyle
import com.videograbber.app.ui.components.AuroraAppIcon
import com.videograbber.app.ui.components.AuroraButtonStyle
import com.videograbber.app.ui.components.AuroraCard
import com.videograbber.app.ui.components.AuroraDialog
import com.videograbber.app.ui.components.AuroraDialogAction
import com.videograbber.app.ui.components.AuroraPillButton
import com.videograbber.app.ui.components.AuroraSectionLabel
import com.videograbber.app.ui.components.AuroraSegmentedControl
import com.videograbber.app.ui.designsystem.AuroraInnerShape
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography
import com.videograbber.app.ui.designsystem.ThemeColorSpec
import com.videograbber.app.ui.designsystem.colorHex
import com.videograbber.app.ui.designsystem.previewThemeSpec

private data class ColorTarget(
    val darkMode: Boolean,
    val background: Boolean,
)

@Composable
internal fun ThemeSettingsPage(
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val startingDark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    var customDarkMode by remember(settings.themeMode, systemDark) {
        mutableStateOf(startingDark)
    }
    var colorTarget by remember { mutableStateOf<ColorTarget?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = AuroraSpacing.Large,
                vertical = AuroraSpacing.Small,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        AuroraSectionLabel(stringResource(R.string.theme_center_colors))
        AuroraSectionLabel(
            title = stringResource(R.string.theme_center_presets),
            modifier = Modifier.padding(top = 2.dp),
        )
        ThemePresetGrid(
            settings = settings,
            onSelect = { preset ->
                onUpdateSettings(
                    if (preset == ThemePreset.CUSTOM) {
                        settings.ensureCustomColors()
                    } else {
                        settings.copy(themePreset = preset)
                    }
                )
            },
        )

        AuroraSectionLabel(stringResource(R.string.theme_center_custom_colors))
        AuroraCard(contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AuroraSegmentedControl(
                    labels = listOf(
                        stringResource(R.string.theme_center_custom_mode_light),
                        stringResource(R.string.theme_center_custom_mode_dark),
                    ),
                    selectedIndex = if (customDarkMode) 1 else 0,
                    onSelect = { customDarkMode = it == 1 },
                    modifier = Modifier.fillMaxWidth(),
                )
                val spec = previewThemeSpec(
                    preset = settings.themePreset,
                    settings = settings,
                    darkTheme = customDarkMode,
                )
                ThemeColorRow(
                    label = stringResource(R.string.theme_center_custom_primary),
                    color = spec.primary,
                    onClick = {
                        colorTarget = ColorTarget(
                            darkMode = customDarkMode,
                            background = false,
                        )
                    },
                )
                ThemeColorRow(
                    label = stringResource(R.string.theme_center_custom_background),
                    color = spec.background,
                    onClick = {
                        colorTarget = ColorTarget(
                            darkMode = customDarkMode,
                            background = true,
                        )
                    },
                )
                Text(
                    text = stringResource(R.string.theme_center_custom_desc),
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (settings.wallpaper != WallpaperStyle.NONE) {
                    Text(
                        text = stringResource(
                            R.string.theme_center_wallpaper_background_note
                        ),
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                AuroraPillButton(
                    text = stringResource(R.string.theme_center_restore_default),
                    onClick = {
                        onUpdateSettings(
                            settings.copy(
                                themePreset = ThemePreset.DEFAULT,
                                customLightPrimary = null,
                                customLightBackground = null,
                                customDarkPrimary = null,
                                customDarkBackground = null,
                            )
                        )
                    },
                    style = AuroraButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        AuroraSectionLabel(stringResource(R.string.theme_center_icon_section))
        AuroraCard(contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.theme_center_icon_desc),
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppIconStyle.entries.forEach { style ->
                        ThemeIconChoice(
                            style = style,
                            selected = settings.appIconStyle == style,
                            onClick = {
                                onUpdateSettings(settings.copy(appIconStyle = style))
                            },
                        )
                    }
                }
            }
        }

        AuroraSectionLabel(stringResource(R.string.theme_center_splash_section))
        AuroraCard(contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.theme_center_splash_desc),
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SplashImage.entries.forEach { image ->
                        ThemeSplashChoice(
                            image = image,
                            iconStyle = settings.appIconStyle,
                            selected = settings.splashImage == image,
                            onClick = {
                                onUpdateSettings(settings.copy(splashImage = image))
                            },
                        )
                    }
                }
            }
        }

        AuroraSectionLabel(stringResource(R.string.theme_center_wallpaper_section))
        AuroraCard(contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.theme_center_wallpaper_desc),
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (settings.wallpaper != WallpaperStyle.NONE) {
                    Text(
                        text = stringResource(
                            R.string.theme_center_wallpaper_background_note
                        ),
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WallpaperStyle.entries.forEach { wallpaper ->
                        ThemeWallpaperChoice(
                            wallpaper = wallpaper,
                            selected = settings.wallpaper == wallpaper,
                            onClick = {
                                onUpdateSettings(settings.copy(wallpaper = wallpaper))
                            },
                        )
                    }
                }
            }
        }
    }

    val target = colorTarget
    if (target != null) {
        val customSettings = settings.ensureCustomColors()
        val spec = previewThemeSpec(
            preset = ThemePreset.CUSTOM,
            settings = customSettings,
            darkTheme = target.darkMode,
        )
        val initialColor = if (target.background) spec.background else spec.primary
        ThemeColorPickerDialog(
            title = stringResource(
                if (target.background) {
                    R.string.theme_center_color_picker_background
                } else {
                    R.string.theme_center_color_picker_primary
                }
            ),
            initialColor = initialColor.toArgb(),
            onConfirm = { color ->
                onUpdateSettings(
                    customSettings.withCustomColor(
                        target = target,
                        color = color,
                    )
                )
                colorTarget = null
            },
            onDismiss = { colorTarget = null },
        )
    }
}

@Composable
private fun ThemePresetGrid(
    settings: AppSettings,
    onSelect: (ThemePreset) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemePreset.entries.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { preset ->
                    ThemePresetTile(
                        preset = preset,
                        settings = settings,
                        selected = settings.themePreset == preset,
                        onClick = { onSelect(preset) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ThemePresetTile(
    preset: ThemePreset,
    settings: AppSettings,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val light = previewThemeSpec(preset, settings, darkTheme = false)
    val dark = previewThemeSpec(preset, settings, darkTheme = true)
    AuroraCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(preset.labelRes),
                style = AuroraTypography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ThemeSwatch(spec = light, modifier = Modifier.weight(1f))
            ThemeSwatch(spec = dark, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ThemeSwatch(
    spec: ThemeColorSpec,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(spec.background)
            .padding(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .align(Alignment.CenterStart)
                .clip(CircleShape)
                .background(spec.surface),
        )
        Box(
            modifier = Modifier
                .size(12.dp)
                .align(Alignment.CenterEnd)
                .clip(CircleShape)
                .background(spec.primary),
        )
    }
}

@Composable
private fun ThemeColorRow(
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AuroraInnerShape)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = AuroraTypography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = colorHex(color.toArgb()),
            style = AuroraTypography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ThemeIconChoice(
    style: AppIconStyle,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .border(
                    width = if (selected) 2.dp else 0.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    },
                    shape = RoundedCornerShape(16.dp),
                )
                .padding(if (selected) 3.dp else 5.dp),
        ) {
            AuroraAppIcon(style = style, size = 52.dp)
        }
        Text(
            text = stringResource(style.labelRes),
            style = AuroraTypography.labelSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun ThemeSplashChoice(
    image: SplashImage,
    iconStyle: AppIconStyle,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(92.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(82.dp)
                .height(154.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    },
                    shape = RoundedCornerShape(14.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (image == SplashImage.NONE) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            } else {
                Image(
                    painter = painterResource(image.imageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            AuroraAppIcon(style = iconStyle, size = 30.dp)
        }
        Text(
            text = stringResource(image.labelRes),
            style = AuroraTypography.labelSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun ThemeWallpaperChoice(
    wallpaper: WallpaperStyle,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(92.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(82.dp)
                .height(154.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    },
                    shape = RoundedCornerShape(14.dp),
                ),
        ) {
            if (wallpaper == WallpaperStyle.NONE) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                )
                            )
                        ),
                )
            } else {
                Image(
                    painter = painterResource(wallpaper.imageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            text = stringResource(wallpaper.labelRes),
            style = AuroraTypography.labelSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun ThemeColorPickerDialog(
    title: String,
    initialColor: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialHsv = remember(initialColor) { initialColor.toHsv() }
    var hue by remember(initialColor) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialColor) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialColor) { mutableFloatStateOf(initialHsv[2]) }
    val color = hsvColor(hue, saturation, value)

    AuroraDialog(
        title = title,
        onDismissRequest = onDismiss,
        actions = listOf(
            AuroraDialogAction(
                label = stringResource(R.string.action_save),
                onClick = { onConfirm(color.toArgb()) },
                style = AuroraButtonStyle.Primary,
            ),
            AuroraDialogAction(
                label = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                style = AuroraButtonStyle.Secondary,
            ),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
            Text(
                text = colorHex(color.toArgb()),
                style = AuroraTypography.titleMedium,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.theme_center_color_picker_saturation_value),
            style = AuroraTypography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SaturationValuePicker(
            hue = hue,
            saturation = saturation,
            value = value,
            onChange = { newSaturation, newValue ->
                saturation = newSaturation
                value = newValue
            },
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.theme_center_color_picker_hue),
            style = AuroraTypography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HuePicker(
            hue = hue,
            onChange = { hue = it },
        )
    }
}

@Composable
private fun SaturationValuePicker(
    hue: Float,
    saturation: Float,
    value: Float,
    onChange: (Float, Float) -> Unit,
) {
    val hueColor = hsvColor(hue, 1f, 1f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2.2f)
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(hue) {
                val area = size
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun update(position: Offset) {
                        onChange(
                            (position.x / area.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                            (1f - position.y / area.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                        )
                    }
                    update(down.position)
                    drag(down.id) { change ->
                        update(change.position)
                        change.consume()
                    }
                }
            },
    ) {
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.White, hueColor)),
        )
        drawRect(
            brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)),
        )
        val thumb = Offset(
            x = saturation * size.width,
            y = (1f - value) * size.height,
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.35f),
            radius = 12.dp.toPx(),
            center = thumb,
            style = Stroke(width = 1.dp.toPx()),
        )
        drawCircle(
            color = Color.White,
            radius = 10.dp.toPx(),
            center = thumb,
            style = Stroke(width = 3.dp.toPx()),
        )
    }
}

@Composable
private fun HuePicker(
    hue: Float,
    onChange: (Float) -> Unit,
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(11.dp))
            .pointerInput(Unit) {
                val width = size.width.toFloat()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun update(position: Offset) {
                        onChange((position.x / width.coerceAtLeast(1f) * 360f).coerceIn(0f, 360f))
                    }
                    update(down.position)
                    drag(down.id) { change ->
                        update(change.position)
                        change.consume()
                    }
                }
            },
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Red,
                    Color.Yellow,
                    Color.Green,
                    Color.Cyan,
                    Color.Blue,
                    Color.Magenta,
                    Color.Red,
                )
            )
        )
        val x = hue / 360f * size.width
        drawCircle(
            color = Color.White,
            radius = 9.dp.toPx(),
            center = Offset(x, size.height / 2f),
            style = Stroke(width = 3.dp.toPx()),
        )
    }
}

private fun AppSettings.ensureCustomColors(): AppSettings {
    val light = previewThemeSpec(themePreset, this, darkTheme = false)
    val dark = previewThemeSpec(themePreset, this, darkTheme = true)
    return copy(
        themePreset = ThemePreset.CUSTOM,
        customLightPrimary = customLightPrimary ?: light.primary.toArgb(),
        customLightBackground = customLightBackground ?: light.background.toArgb(),
        customDarkPrimary = customDarkPrimary ?: dark.primary.toArgb(),
        customDarkBackground = customDarkBackground ?: dark.background.toArgb(),
    )
}

private fun AppSettings.withCustomColor(
    target: ColorTarget,
    color: Int,
): AppSettings {
    return if (target.darkMode) {
        if (target.background) {
            copy(customDarkBackground = color)
        } else {
            copy(customDarkPrimary = color)
        }
    } else {
        if (target.background) {
            copy(customLightBackground = color)
        } else {
            copy(customLightPrimary = color)
        }
    }
}

private fun Int.toHsv(): FloatArray {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(this, hsv)
    return hsv
}

private fun hsvColor(hue: Float, saturation: Float, value: Float): Color {
    return Color(
        AndroidColor.HSVToColor(
            floatArrayOf(
                hue.coerceIn(0f, 360f),
                saturation.coerceIn(0f, 1f),
                value.coerceIn(0f, 1f),
            )
        )
    )
}
