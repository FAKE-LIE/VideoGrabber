package com.videograbber.app.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.videograbber.app.R
import com.videograbber.app.domain.model.AppIconStyle
import com.videograbber.app.domain.model.SplashImage
import com.videograbber.app.ui.designsystem.AuroraTypography
import kotlinx.coroutines.delay

@Composable
fun LaunchSplashOverlay(
    image: SplashImage,
    iconStyle: AppIconStyle,
    backgroundColor: Color,
    onFinished: () -> Unit,
) {
    var visible by remember { mutableStateOf(true) }
    var imageAlpha by remember { mutableFloatStateOf(0f) }
    var overlayAlpha by remember { mutableFloatStateOf(1f) }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(image) {
        animate(
            initialValue = imageAlpha,
            targetValue = 1f,
            animationSpec = tween(durationMillis = 300),
        ) { value, _ ->
            imageAlpha = value
        }
        delay(480)
        animate(
            initialValue = overlayAlpha,
            targetValue = 0f,
            animationSpec = tween(durationMillis = 380),
        ) { value, _ ->
            overlayAlpha = value
        }
        visible = false
        onFinished()
    }

    if (!visible) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(20f)
            .graphicsLayer { alpha = overlayAlpha }
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
            ),
    ) {
        Image(
            painter = painterResource(image.imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = imageAlpha },
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { alpha = imageAlpha },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            AuroraAppIcon(
                style = iconStyle,
                size = 94.dp,
            )
            Text(
                text = stringResource(R.string.app_name),
                style = AuroraTypography.headlineLarge,
                color = if (image.lightContent) {
                    Color.White
                } else {
                    Color(0xFF17181C)
                },
            )
        }
    }
}
