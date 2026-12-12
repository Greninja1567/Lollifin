package com.lollifin.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.util.prefetchImages

@Composable
fun SwimlaneRow(
    title: String,
    items: List<JellyfinItem>,
    serverUrl: String,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 145.dp,
    orientation: CardOrientation = CardOrientation.POSTER,
    horizontalPadding: Dp = 28.dp,
    onItemFocused: (JellyfinItem) -> Unit = {},
    onItemClick: (JellyfinItem) -> Unit,
    getImageUrl: (JellyfinItem) -> String
) {
    if (items.isEmpty()) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val aspectRatio = if (orientation == CardOrientation.POSTER) 2f / 3f else 16f / 9f
    val reqWidthPx = with(density) { cardWidth.roundToPx().coerceAtLeast(160) }
    val reqHeightPx = (reqWidthPx / aspectRatio).toInt().coerceAtLeast(120)

    LaunchedEffect(items, reqWidthPx, reqHeightPx) {
        val urls = items.take(14).map { getImageUrl(it) }
        prefetchImages(context, urls, reqWidthPx, reqHeightPx)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = horizontalPadding, bottom = 10.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                items = items,
                key = { it.id },
                contentType = { orientation }
            ) { item ->
                FocusableItemCard(
                    item = item,
                    imageUrl = getImageUrl(item),
                    cardWidth = cardWidth,
                    orientation = orientation,
                    onFocused = { onItemFocused(item) },
                    onClick = { onItemClick(item) }
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
    }
}

