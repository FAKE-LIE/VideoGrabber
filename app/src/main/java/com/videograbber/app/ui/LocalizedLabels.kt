package com.videograbber.app.ui

import androidx.compose.runtime.Composable
import com.videograbber.app.i18n.asString
import com.videograbber.app.i18n.mediaTitleText
import com.videograbber.app.i18n.qualityLabelText
import com.videograbber.app.i18n.platformUiText
import com.videograbber.app.i18n.sourceTagText

@Composable
fun localizedPlatformName(raw: String): String = platformUiText(raw).asString()

@Composable
fun localizedQualityLabel(raw: String): String = qualityLabelText(raw).asString()

@Composable
fun localizedSourceTag(raw: String): String = sourceTagText(raw).asString()

@Composable
fun localizedMediaTitle(raw: String): String = mediaTitleText(raw).asString()
