package com.lollifin.app.util

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale

/**
 * Construye peticiones de Coil con tamaño explícito y Precision.INEXACT para iniciar la descarga
 * inmediatamente sin esperar a que Compose mida el layout de cada tarjeta.
 */
@Composable
fun rememberFastImageRequest(
    url: String,
    widthPx: Int,
    heightPx: Int
): ImageRequest {
    val context = LocalContext.current
    return remember(url, widthPx, heightPx) {
        buildFastImageRequest(context, url, widthPx, heightPx)
    }
}

fun buildFastImageRequest(
    context: Context,
    url: String,
    widthPx: Int,
    heightPx: Int
): ImageRequest {
    return ImageRequest.Builder(context)
        .data(url)
        .size(widthPx.coerceAtLeast(64), heightPx.coerceAtLeast(64))
        .precision(Precision.INEXACT)
        .scale(Scale.FILL)
        .allowHardware(true)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
        .build()
}

/**
 * Pre-descarga y decodifica en segundo plano las portadas/miniaturas próximas
 * para que aparezcan listas al navegar o hacer scroll.
 */
fun prefetchImages(
    context: Context,
    urls: List<String>,
    widthPx: Int,
    heightPx: Int
) {
    if (urls.isEmpty()) return
    val loader = context.imageLoader
    urls.forEach { url ->
        if (url.isNotBlank()) {
            loader.enqueue(buildFastImageRequest(context, url, widthPx, heightPx))
        }
    }
}
