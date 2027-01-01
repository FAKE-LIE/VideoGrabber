package com.videograbber.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.videograbber.app.R
import com.videograbber.app.domain.model.AppIconStyle
import com.videograbber.app.ui.designsystem.AuroraRadii

@Composable
fun AuroraAppIcon(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    style: AppIconStyle = AppIconStyle.AURORA,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(AuroraRadii.Medium))
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(style.foregroundRes),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp),
        )
    }
}
