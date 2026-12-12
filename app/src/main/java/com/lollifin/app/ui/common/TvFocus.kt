package com.lollifin.app.ui.common

import android.view.KeyEvent as NativeKeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.lollifin.app.theme.LocalLollifinColors

/**
 * Modificador para componentes que YA gestionan su propio click/foco
 * (como Button, OutlinedButton, IconButton, FilterChip).
 * Aplica escalado suave por GPU (sin recomposiciones) y borde de alto contraste.
 */
fun Modifier.tvFocusBorder(
    interactionSource: MutableInteractionSource,
    shape: Shape = RoundedCornerShape(10.dp),
    scaleOnFocus: Float = 1.03f,
    borderWidth: Dp = 2.5.dp,
    focusedBorderColor: Color? = null,
    isPrimaryFilled: Boolean = false
): Modifier = composed {
    val isFocused by interactionSource.collectIsFocusedAsState()
    val extendedColors = LocalLollifinColors.current
    val baseColor = focusedBorderColor ?: extendedColors.focusBorderColor
    val borderColor = if (isPrimaryFilled && focusedBorderColor == null) {
        if (baseColor == Color.White) Color(0xFF0A84FF) else Color.White
    } else {
        baseColor
    }
    val animatedScale by animateFloatAsState(
        targetValue = if (isFocused) scaleOnFocus else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "tvFocusBorderScale"
    )

    this
        .zIndex(if (isFocused) 2f else 0f)
        .graphicsLayer {
            scaleX = animatedScale
            scaleY = animatedScale
        }
        .then(
            if (isFocused) {
                Modifier.border(BorderStroke(borderWidth, borderColor), shape)
            } else Modifier
        )
}

/**
 * Modificador unificado para dar soporte completo a control remoto / mando (D-Pad)
 * en Android TV, Google TV, Chromecast, Fire TV y TV Boxes.
 *
 * Para contenedores o tarjetas que no son Buttons (Card, Box, Column, etc.)
 */
fun Modifier.tvFocusable(
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = RoundedCornerShape(12.dp),
    scaleOnFocus: Float = 1.03f,
    borderWidth: Dp = 2.5.dp,
    focusedBorderColor: Color? = null,
    focusedGlowColor: Color? = null,
    enabled: Boolean = true,
    addFocusable: Boolean = true,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val actualSource = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by actualSource.collectIsFocusedAsState()
    val extendedColors = LocalLollifinColors.current

    val borderColor = focusedBorderColor ?: extendedColors.focusBorderColor
    val animatedScale by animateFloatAsState(
        targetValue = if (isFocused) scaleOnFocus else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "tvFocusScale"
    )

    this
        .zIndex(if (isFocused) 2f else 0f)
        .graphicsLayer {
            scaleX = animatedScale
            scaleY = animatedScale
        }
        .then(
            if (isFocused) {
                Modifier.border(BorderStroke(borderWidth, borderColor), shape)
            } else Modifier
        )
        .clip(shape)
        .then(
            if (!addFocusable) {
                Modifier
            } else if (onClick != null) {
                Modifier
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
                        interactionSource = actualSource,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick
                    )
            } else {
                Modifier.focusable(enabled = enabled, interactionSource = actualSource)
            }
        )
}


