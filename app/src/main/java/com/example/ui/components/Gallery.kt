package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.ServiceCategory
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import kotlinx.coroutines.launch

/**
 * Swipeable photo header for a listing. Listings without photos get the category cover, so
 * the page never shows an empty grey box.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoGalleryHeader(
    images: List<String>,
    category: ServiceCategory,
    onOpen: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    seedKey: String = "",
    textHint: String = "",
    isBusiness: Boolean = false
) {
    val photos = images.filter { it.isNotBlank() }
    if (photos.isEmpty()) {
        CategoryCover(
            category = category,
            modifier = modifier,
            seedKey = seedKey,
            textHint = textHint,
            isBusiness = isBusiness
        )
        return
    }
    val pagerState = rememberPagerState(pageCount = { photos.size })
    Box(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("detail_gallery_pager")
        ) { page ->
            Base64Photo(
                encoded = photos[page],
                contentDescription = "Снимка ${page + 1} от ${photos.size}",
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClickLabel = "Отвори снимката на цял екран") { onOpen(page) }
            )
        }
        if (photos.size > 1) {
            if (photos.size <= 8) {
                PagerDots(
                    count = photos.size,
                    current = pagerState.currentPage,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                )
            }
            StatusPill(
                text = "${pagerState.currentPage + 1} / ${photos.size}",
                tone = PillTone.OnImage,
                compact = true,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
            )
        }
    }
}

@Composable
private fun PagerDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    Row(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.32f), RoundedCornerShape(Radius.pill))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .semantics { contentDescription = "Снимка ${current + 1} от $count" },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            val selected = index == current
            val width by animateDpAsState(
                targetValue = if (selected) 16.dp else 6.dp,
                animationSpec = tween(if (reduced) 0 else Motion.STANDARD, easing = Motion.Standard),
                label = "pager_dot_$index"
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(6.dp)
                    .background(
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(Radius.pill)
                    )
            )
        }
    }
}

/** Full-screen, swipeable photo viewer on black. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoViewerDialog(
    images: List<String>,
    startIndex: Int,
    onDismiss: () -> Unit
) {
    val photos = images.filter { it.isNotBlank() }
    if (photos.isEmpty()) return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val pagerState = rememberPagerState(
            initialPage = startIndex.coerceIn(0, photos.lastIndex),
            pageCount = { photos.size }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("photo_viewer")
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                Base64Photo(
                    encoded = photos[page],
                    contentDescription = "Снимка ${page + 1} от ${photos.size}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (photos.size > 1) "${pagerState.currentPage + 1} / ${photos.size}" else "Снимка",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("photo_viewer_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Затвори",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Swiping is not the only way through the photos: buttons do the same for taps,
            // keyboards and switch access.
            if (photos.size > 1) {
                val scope = rememberCoroutineScope()
                val reduced = LocalReducedMotion.current
                val current = pagerState.currentPage
                val goTo: (Int) -> Unit = { page ->
                    scope.launch {
                        if (reduced) pagerState.scrollToPage(page) else pagerState.animateScrollToPage(page)
                    }
                }
                val stepColors = IconButtonDefaults.iconButtonColors(
                    contentColor = Color.White,
                    disabledContentColor = Color.White.copy(alpha = 0.3f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { goTo(current - 1) },
                        enabled = current > 0,
                        colors = stepColors,
                        modifier = Modifier.testTag("photo_viewer_prev")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Предишна снимка",
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(
                        onClick = { goTo(current + 1) },
                        enabled = current < photos.lastIndex,
                        colors = stepColors,
                        modifier = Modifier.testTag("photo_viewer_next")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Следваща снимка",
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}
