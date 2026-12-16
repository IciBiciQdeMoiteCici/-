package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Radius
import com.example.ui.theme.extended
import kotlinx.coroutines.launch

/**
 * Photo picker used by the publish wizard, onboarding and the profile editor.
 * Picking, compression and the [onImagesChanged] contract are unchanged; only the presentation is new.
 * [coverLabel] marks the first photo (the listing cover) when the caller wants that hint.
 */
@Composable
fun PhotoPickerSection(
    images: List<String>,
    onImagesChanged: (List<String>) -> Unit,
    title: String,
    subtitle: String,
    maxPhotos: Int = 4,
    modifier: Modifier = Modifier,
    coverLabel: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isProcessing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }

    val remaining = (maxPhotos - images.size).coerceAtLeast(1)
    val multiplePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = maxPhotos)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessing = true
            errorMsg = null
            val added = mutableListOf<String>()
            for (uri in uris.take(maxPhotos - images.size)) {
                val compressed = compressImageUriToDataUri(context, uri)
                if (compressed != null) {
                    added.add(compressed)
                }
            }
            isProcessing = false
            if (added.isEmpty()) {
                errorMsg = "Не успяхме да обработим избраната снимка. Опитайте с друга."
            } else {
                onImagesChanged((images + added).take(maxPhotos))
            }
        }
    }

    val singlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessing = true
            errorMsg = null
            val compressed = compressImageUriToDataUri(context, uri)
            isProcessing = false
            if (compressed == null) {
                errorMsg = "Не успяхме да обработим снимката."
            } else {
                onImagesChanged((images + compressed).take(maxPhotos))
            }
        }
    }

    val launchPicker: () -> Unit = {
        val req = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        if (remaining > 1) multiplePicker.launch(req) else singlePicker.launch(req)
    }
    val canAddMore = images.size < maxPhotos

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                text = "${images.size}/$maxPhotos",
                tone = if (images.size >= maxPhotos) PillTone.Success else PillTone.Neutral,
                compact = true
            )
        }

        if (images.isEmpty()) {
            EmptyPhotoDropZone(
                isProcessing = isProcessing,
                enabled = !isProcessing,
                onClick = launchPicker,
                modifier = Modifier.testTag("pick_photos_button")
            )
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                itemsIndexed(images) { idx, encoded ->
                    PhotoThumb(
                        encoded = encoded,
                        index = idx,
                        badge = if (idx == 0) coverLabel else null,
                        onOpen = { previewIndex = idx },
                        onRemove = { onImagesChanged(images.filterIndexed { i, _ -> i != idx }) }
                    )
                }
                if (canAddMore) {
                    item {
                        AddPhotoTile(
                            isProcessing = isProcessing,
                            enabled = !isProcessing,
                            onClick = launchPicker,
                            modifier = Modifier.testTag("pick_photos_button")
                        )
                    }
                }
            }
        }

        if (errorMsg != null) {
            InlineMessage(text = errorMsg.orEmpty())
        }
    }

    val openIndex = previewIndex
    if (openIndex != null) {
        PhotoViewerDialog(images = images, startIndex = openIndex, onDismiss = { previewIndex = null })
    }
}

@Composable
private fun EmptyPhotoDropZone(
    isProcessing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.extended.offerContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                contentAlignment = Alignment.Center
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = accent)
                } else {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = accent)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isProcessing) "Обработка на снимка" else "Качи снимки от галерията",
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Ясните снимки на реална работа печелят доверие.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PhotoThumb(
    encoded: String,
    index: Int,
    badge: String?,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(108.dp)
            .clip(RoundedCornerShape(Radius.md))
            .clickable(onClickLabel = "Отвори снимката", role = Role.Image, onClick = onOpen)
    ) {
        Base64Photo(
            encoded = encoded,
            contentDescription = "Снимка ${index + 1}",
            modifier = Modifier.fillMaxSize()
        )
        if (badge != null) {
            StatusPill(
                text = badge,
                tone = PillTone.OnImage,
                compact = true,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            )
        }
        // 44dp hit area around a small visible chip, so the target stays reachable on a 108dp tile.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRemove)
                .semantics { contentDescription = "Премахни снимка ${index + 1}" },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AddPhotoTile(
    isProcessing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(108.dp)
            .clip(RoundedCornerShape(Radius.md))
            .background(MaterialTheme.extended.offerContainer.copy(alpha = 0.45f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(Radius.md))
            .clickable(
                enabled = enabled,
                onClickLabel = "Добави още снимки",
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (isProcessing) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = accent)
            } else {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = accent)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isProcessing) "Обработка" else "Добави",
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
        }
    }
}

/** Kept for existing call sites: a single photo now opens in the shared full-screen viewer. */
@Composable
fun PhotoLightboxDialog(
    encoded: String,
    onDismiss: () -> Unit
) {
    PhotoViewerDialog(images = listOf(encoded), startIndex = 0, onDismiss = onDismiss)
}
