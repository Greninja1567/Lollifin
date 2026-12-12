package com.lollifin.app.ui.common

import android.view.KeyEvent as NativeKeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.theme.LocalLollifinColors
import com.lollifin.app.util.rememberFastImageRequest

enum class CardOrientation {
    POSTER, // 2:3 (Películas / Series)
    THUMB   // 16:9 (Episodios / Continuar viendo)
}

@Composable
fun FocusableItemCard(
    item: JellyfinItem,
    imageUrl: String,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 150.dp,
    orientation: CardOrientation = CardOrientation.POSTER,
    onFocused: () -> Unit = {},
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "cardScale"
    )
    val extendedColors = LocalLollifinColors.current

    val aspectRatio = if (orientation == CardOrientation.POSTER) 2f / 3f else 16f / 9f
    val cornerRadius = 10.dp
    val density = LocalDensity.current
    val reqWidthPx = with(density) { cardWidth.roundToPx().coerceAtLeast(160) }
    val reqHeightPx = (reqWidthPx / aspectRatio).toInt().coerceAtLeast(120)
    val imageRequest = rememberFastImageRequest(imageUrl, reqWidthPx, reqHeightPx)

    Column(
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .width(cardWidth)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focusState ->
                if (focusState.isFocused) onFocused()
            }
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown &&
                    (keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_CENTER ||
                     keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_ENTER ||
                     keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_NUMPAD_ENTER)
                ) {
                    onClick()
                    true
                } else false
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(cornerRadius))
                .background(extendedColors.cardBackground)
                .then(
                    if (isFocused) {
                        Modifier.border(
                            BorderStroke(3.dp, extendedColors.focusBorderColor),
                            RoundedCornerShape(cornerRadius)
                        )
                    } else Modifier
                )
        ) {
            AsyncImage(
                model = imageRequest,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Indicador de barra de progreso de reproducción si el elemento ya comenzó a verse
            val progress = item.playbackPositionPercent
            if (progress > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                            )
                        )
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.3f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.seriesName ?: item.name,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp
            ),
            color = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        val subtext = when {
            item.currentProgram != null -> item.currentProgram.name
            item.channelName != null -> item.channelName
            item.seriesName != null && item.indexNumber != null -> "T${item.parentIndexNumber ?: 1}:E${item.indexNumber} - ${item.name}"
            item.productionYear != null -> "${item.productionYear}"
            else -> null
        }

        if (subtext != null) {
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

