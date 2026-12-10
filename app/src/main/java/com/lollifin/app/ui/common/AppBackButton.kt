package com.lollifin.app.ui.common

import android.view.KeyEvent as NativeKeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.lollifin.app.theme.LocalLollifinColors

/**
 * Botón de retroceso universal adaptado para Pantallas Táctiles (móviles y tablets)
 * y Android TV (D-Pad remote), con área táctil accesible mínima de 48dp y borde de alto contraste.
 */
@Composable
fun AppBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    contentDescription: String = "Volver",
    backgroundColor: Color = Color.Black.copy(alpha = 0.55f),
    iconTint: Color = Color.White,
    downFocusRequester: FocusRequester? = null,
    onDpadDown: (() -> Boolean)? = null
) {
    val extendedColors = LocalLollifinColors.current
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1.0f,
        label = "backButtonScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .size(size.coerceAtLeast(48.dp))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                if (isFocused) extendedColors.focusGlowColor.copy(alpha = 0.35f)
                else backgroundColor
            )
            .then(
                if (isFocused) {
                    Modifier.border(BorderStroke(2.5.dp, extendedColors.focusBorderColor), CircleShape)
                } else {
                    Modifier.border(BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)), CircleShape)
                }
            )
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val code = keyEvent.nativeKeyEvent.keyCode
                    if (code == NativeKeyEvent.KEYCODE_DPAD_DOWN) {
                        if (downFocusRequester != null) {
                            try {
                                downFocusRequester.requestFocus()
                                true
                            } catch (_: Exception) { false }
                        } else if (onDpadDown != null) {
                            onDpadDown()
                        } else {
                            focusManager.moveFocus(FocusDirection.Down)
                        }
                    } else if (code == NativeKeyEvent.KEYCODE_DPAD_CENTER ||
                               code == NativeKeyEvent.KEYCODE_ENTER ||
                               code == NativeKeyEvent.KEYCODE_NUMPAD_ENTER
                    ) {
                        onClick()
                        true
                    } else false
                } else false
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = contentDescription,
            tint = if (isFocused) extendedColors.focusBorderColor else iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}


