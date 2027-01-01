package com.videograbber.app.ui.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object AuroraPalette {
    val LightAccent = Color(0xFF0673DB)
    val LightBackground = Color(0xFFEEEBEF)
    val LightSurface = Color(0xFFFBF8FC)
    val LightInner = Color(0xFFEFECF0)
    val LightText = Color(0xFF1A1A1D)
    val LightTextSecondary = Color(0xFF626168)

    val DarkAccent = Color(0xFFA8C5FF)
    val DarkBackground = Color(0xFF141318)
    val DarkSurface = Color(0xFF222126)
    val DarkInner = Color(0xFF2B2A2F)
    val DarkText = Color(0xFFF2F0F3)
    val DarkTextSecondary = Color(0xFFA7A5AC)
}

object AuroraSpacing {
    val None = 0.dp
    val XXSmall = 2.dp
    val XSmall = 4.dp
    val Small = 8.dp
    val Medium = 12.dp
    val Large = 16.dp
    val XLarge = 24.dp
    val XXLarge = 32.dp
}

object AuroraRadii {
    val ExtraSmall = 8.dp
    val Small = 12.dp
    val Medium = 16.dp
    val Large = 24.dp
    val ExtraLarge = 28.dp
    val Dialog = 32.dp
}

val AuroraCardShape: Shape = RoundedCornerShape(AuroraRadii.ExtraLarge)
val AuroraInnerShape: Shape = RoundedCornerShape(AuroraRadii.Large)
val AuroraIconContainerShape: Shape = RoundedCornerShape(AuroraRadii.Small)
val AuroraDialogShape: Shape = RoundedCornerShape(AuroraRadii.Dialog)
val AuroraPillShape: Shape = CircleShape

val AuroraShapes = Shapes(
    extraSmall = RoundedCornerShape(AuroraRadii.ExtraSmall),
    small = RoundedCornerShape(AuroraRadii.Small),
    medium = RoundedCornerShape(AuroraRadii.Medium),
    large = RoundedCornerShape(AuroraRadii.Large),
    extraLarge = RoundedCornerShape(AuroraRadii.ExtraLarge),
)

object AuroraMotion {
    const val FastMs = 140
    const val StandardMs = 220
    const val PageTransitionMs = 270

    val StandardEasing = FastOutSlowInEasing
    val PageTransition: TweenSpec<Float> = tween(
        durationMillis = PageTransitionMs,
        easing = StandardEasing,
    )
    val NavStretch: SpringSpec<Float> = spring(
        dampingRatio = 0.52f,
        stiffness = 260f,
    )
    val NavPress: SpringSpec<Float> = spring(
        dampingRatio = 0.62f,
        stiffness = 720f,
    )
}

private val baseTypography = Typography()

private fun TextStyle.aurora(
    size: Int,
    lineHeight: Int,
    weight: FontWeight? = null,
): TextStyle = copy(
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight ?: fontWeight,
)

val AuroraTypography = baseTypography.copy(
    displayLarge = baseTypography.displayLarge.aurora(36, 42, FontWeight.Bold),
    displayMedium = baseTypography.displayMedium.aurora(32, 38, FontWeight.Bold),
    displaySmall = baseTypography.displaySmall.aurora(28, 34, FontWeight.Bold),
    headlineLarge = baseTypography.headlineLarge.aurora(30, 36, FontWeight.Bold),
    headlineMedium = baseTypography.headlineMedium.aurora(26, 32, FontWeight.SemiBold),
    headlineSmall = baseTypography.headlineSmall.aurora(22, 28, FontWeight.SemiBold),
    titleLarge = baseTypography.titleLarge.aurora(20, 26, FontWeight.SemiBold),
    titleMedium = baseTypography.titleMedium.aurora(16, 22, FontWeight.SemiBold),
    titleSmall = baseTypography.titleSmall.aurora(14, 20, FontWeight.SemiBold),
    bodyLarge = baseTypography.bodyLarge.aurora(15, 22),
    bodyMedium = baseTypography.bodyMedium.aurora(14, 20),
    bodySmall = baseTypography.bodySmall.aurora(12, 17),
    labelLarge = baseTypography.labelLarge.aurora(13, 18, FontWeight.Medium),
    labelMedium = baseTypography.labelMedium.aurora(12, 16),
    labelSmall = baseTypography.labelSmall.aurora(10, 14),
)
