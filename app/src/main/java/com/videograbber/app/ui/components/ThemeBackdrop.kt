package com.videograbber.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.videograbber.app.domain.model.WallpaperStyle
import com.videograbber.app.ui.designsystem.LocalWallpaperScrimColor

@Composable
fun ThemeBackdrop(
    wallpaper: WallpaperStyle,
    modifier: Modifier = Modifier,
) {
    if (wallpaper == WallpaperStyle.NONE) return
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(wallpaper.imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LocalWallpaperScrimColor.current),
        )
    }
}
