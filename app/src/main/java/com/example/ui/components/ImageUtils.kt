package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

suspend fun compressImageUriToDataUri(
    context: Context,
    uri: Uri,
    maxDimension: Int = 640,
    maxBase64Chars: Int = 160_000
): String? = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val origWidth = boundsOptions.outWidth
        val origHeight = boundsOptions.outHeight
        if (origWidth <= 0 || origHeight <= 0) return@withContext null

        var sampleSize = 1
        while ((origWidth / sampleSize) > maxDimension * 2 || (origHeight / sampleSize) > maxDimension * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return@withContext null

        val scaled = try {
            val w = decoded.width
            val h = decoded.height
            if (w > maxDimension || h > maxDimension) {
                val ratio = minOf(maxDimension.toFloat() / w, maxDimension.toFloat() / h)
                val targetW = (w * ratio).toInt().coerceAtLeast(1)
                val targetH = (h * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
        } catch (e: Exception) {
            decoded.recycle()
            return@withContext null
        }

        try {
            val qualities = intArrayOf(72, 55, 40)
            for (quality in qualities) {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                val dataUri = "data:image/jpeg;base64,$encoded"
                if (dataUri.length <= maxBase64Chars) {
                    return@withContext dataUri
                }
            }
            null
        } finally {
            scaled.recycle()
        }
    } catch (_: Exception) {
        null
    }
}

/**
 * Decoded photos, kept between scrolls so a row that comes back into view shows its photo at
 * once instead of decoding the base64 again. Sized by bitmap bytes; old entries are dropped first.
 */
private object Base64ImageCache {
    private val maxBytes = (Runtime.getRuntime().maxMemory() / 8).coerceAtMost(32L * 1024 * 1024).toInt()

    private val cache = object : LruCache<String, ImageBitmap>(maxBytes) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4).coerceAtLeast(1)
    }

    fun get(encoded: String): ImageBitmap? = cache.get(encoded)

    fun put(encoded: String, bitmap: ImageBitmap) {
        cache.put(encoded, bitmap)
    }
}

/** The app's own photos have at most 640 pixels on a side. */
private const val LARGEST_STORED_SIDE = 4096
private const val LARGEST_SHOWN_SIDE = 1280

/**
 * Photos come from other people's entries. A short text can hold a picture of any size, so its size is
 * read first: one that is far too large is not shown, because it would fill the memory and close the app.
 */
internal fun decodeBase64Image(encoded: String): ImageBitmap? = try {
    val raw = encoded.substringAfter("base64,", encoded)
    val bytes = Base64.decode(raw, Base64.DEFAULT)
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    val side = maxOf(options.outWidth, options.outHeight)
    if (side > LARGEST_STORED_SIDE) {
        null
    } else {
        options.inJustDecodeBounds = false
        options.inSampleSize = 1
        while (side / options.inSampleSize > LARGEST_SHOWN_SIDE) options.inSampleSize *= 2
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
    }
} catch (_: Exception) {
    null
} catch (_: OutOfMemoryError) {
    null
}

@Composable
fun Base64Photo(
    encoded: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val cachedAtStart = remember(encoded) { Base64ImageCache.get(encoded) }
    val imageBitmap by produceState(initialValue = cachedAtStart, key1 = encoded) {
        value = Base64ImageCache.get(encoded) ?: withContext(Dispatchers.Default) {
            decodeBase64Image(encoded)?.also { Base64ImageCache.put(encoded, it) }
        }
    }

    // A photo decoded just now fades in over the placeholder tone; a cached one appears at once.
    val reduced = LocalReducedMotion.current
    val fade = remember(encoded) { Animatable(if (cachedAtStart != null || reduced) 1f else 0f) }
    val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val bmp = imageBitmap
    if (bmp != null) {
        LaunchedEffect(bmp) {
            if (fade.value < 1f) fade.animateTo(1f, tween(Motion.STANDARD, easing = Motion.Standard))
        }
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
                .drawBehind { if (fade.value < 1f) drawRect(placeholderColor) }
                .graphicsLayer { alpha = fade.value }
        )
    } else {
        Box(
            modifier = modifier.background(placeholderColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
