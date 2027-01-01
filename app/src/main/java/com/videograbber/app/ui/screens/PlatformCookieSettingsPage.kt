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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.videograbber.app.R
import com.videograbber.app.data.PlatformCookieHeader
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
    savedFingerprints: Map<PlatformCookieSite, String>,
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
            Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Small)) {
                Text(
                    text = stringResource(R.string.platform_cookie_desc),
                    style = AuroraTypography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.platform_cookie_per_platform_note),
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        for (site in PlatformCookieSite.entries) {
            PlatformCookieCard(
                site = site,
                savedFingerprint = savedFingerprints[site],
                busy = busy,
                onSave = onSave,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun PlatformCookieCard(
    site: PlatformCookieSite,
    savedFingerprint: String?,
    busy: Boolean,
    onSave: (PlatformCookieSite, String) -> Unit,
    onDelete: (PlatformCookieSite) -> Unit,
) {
    var value by remember(site) { mutableStateOf("") }
    val currentFingerprint = remember(value) {
        PlatformCookieHeader.fingerprint(value)
    }
    val saved = savedFingerprint != null
    val invalid = value.isNotBlank() && currentFingerprint == null
    val changed = currentFingerprint != null && currentFingerprint != savedFingerprint

    // Clear the masked input after a successful save. A failed save leaves the
    // value in the field so the user can retry without re-pasting it.
    LaunchedEffect(savedFingerprint, currentFingerprint) {
        if (savedFingerprint != null && savedFingerprint == currentFingerprint) {
            value = ""
        }
    }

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
                singleLine = false,
                minLines = 2,
                maxLines = 6,
                isError = invalid,
                visualTransformation = PasswordVisualTransformation(),
                enabled = !busy,
            )
            if (invalid) {
                Text(
                    text = stringResource(R.string.platform_cookie_invalid),
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AuroraPillButton(
                    text = stringResource(R.string.platform_cookie_save),
                    onClick = { onSave(site, value) },
                    enabled = !busy && changed,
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
