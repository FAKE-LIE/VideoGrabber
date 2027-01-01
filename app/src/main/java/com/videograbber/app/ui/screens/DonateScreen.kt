package com.videograbber.app.ui.screens

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.videograbber.app.R
import com.videograbber.app.data.DonationImageStore
import com.videograbber.app.ui.components.AuroraButtonStyle
import com.videograbber.app.ui.components.AuroraCard
import com.videograbber.app.ui.components.AuroraPillButton
import com.videograbber.app.ui.components.AuroraSectionLabel
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun DonateScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val image by produceState<ImageBitmap?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(DonationImageStore.ASSET_NAME).use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    var saving by remember { mutableStateOf(false) }
    val savedMessage = stringResource(R.string.donate_saved)
    val failedMessage = stringResource(R.string.donate_save_failed)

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
        AuroraSectionLabel(stringResource(R.string.donate_section))
        AuroraCard {
            Text(
                text = stringResource(R.string.donate_message),
                style = AuroraTypography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Keep the whole image visible and do not clip, tint, or recolor it.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        ) {
            image?.let {
                Image(
                    bitmap = it,
                    contentDescription = stringResource(R.string.donate_image_desc),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }

        Text(
            text = stringResource(R.string.donate_note),
            style = AuroraTypography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AuroraPillButton(
            text = stringResource(
                if (saving) R.string.donate_saving else R.string.donate_save
            ),
            onClick = {
                if (saving) return@AuroraPillButton
                saving = true
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        runCatching {
                            DonationImageStore.saveOriginalToGallery(context)
                        }.isSuccess
                    }
                    saving = false
                    Toast.makeText(
                        context,
                        if (saved) savedMessage else failedMessage,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            enabled = !saving,
            style = AuroraButtonStyle.Primary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
