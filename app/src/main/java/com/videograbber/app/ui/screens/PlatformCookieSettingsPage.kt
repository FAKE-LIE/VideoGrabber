package com.videograbber.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.videograbber.app.R
import com.videograbber.app.domain.model.PlatformCookieSite
import com.videograbber.app.ui.components.AuroraButtonStyle
import com.videograbber.app.ui.components.AuroraCard
import com.videograbber.app.ui.components.AuroraPillButton
import com.videograbber.app.ui.components.AuroraSectionLabel
import com.videograbber.app.ui.designsystem.AuroraInnerShape
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography

@Composable
internal fun PlatformCookieSettingsPage(
    xhsSaved: Boolean,
    douyinSaved: Boolean,
    busy: Boolean,
    onSave: (PlatformCookieSite, String) -> Unit,
    onDelete: (PlatformCookieSite) -> Unit,
) {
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
        AuroraSectionLabel(stringResource(R.string.platform_cookie_title))
        AuroraCard {
            Text(
                text = stringResource(R.string.platform_cookie_desc),
                style = AuroraTypography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PlatformCookieCard(
            site = PlatformCookieSite.XHS,
            saved = xhsSaved,
            busy = busy,
            onSave = onSave,
            onDelete = onDelete,
        )
        PlatformCookieCard(
            site = PlatformCookieSite.DOUYIN,
            saved = douyinSaved,
            busy = busy,
            onSave = onSave,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun PlatformCookieCard(
    site: PlatformCookieSite,
    saved: Boolean,
    busy: Boolean,
    onSave: (PlatformCookieSite, String) -> Unit,
    onDelete: (PlatformCookieSite) -> Unit,
) {
    var value by remember(site) { mutableStateOf("") }

    AuroraSectionLabel(stringResource(site.labelRes))
    AuroraCard {
        Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Medium)) {
            Text(
                text = stringResource(
                    if (saved) {
                        R.string.platform_cookie_saved_status
                    } else {
                        R.string.platform_cookie_not_saved
                    }
                ),
                style = AuroraTypography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                shape = AuroraInnerShape,
                label = { Text(stringResource(R.string.platform_cookie_field_label)) },
                placeholder = { Text(stringResource(R.string.platform_cookie_placeholder)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                enabled = !busy,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AuroraPillButton(
                    text = stringResource(R.string.platform_cookie_save),
                    onClick = {
                        onSave(site, value)
                        value = ""
                    },
                    enabled = !busy && value.isNotBlank(),
                    style = AuroraButtonStyle.Primary,
                    modifier = Modifier.weight(1f),
                )
                if (saved) {
                    AuroraPillButton(
                        text = stringResource(R.string.platform_cookie_delete),
                        onClick = { onDelete(site) },
                        enabled = !busy,
                        style = AuroraButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
