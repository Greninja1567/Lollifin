package com.lollifin.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.KeyEvent as NativeKeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.hypot
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.util.NetworkUtils
import com.lollifin.app.data.model.PlaybackProgressRequest
import com.lollifin.app.data.preferences.AudioEnhancementMode
import com.lollifin.app.data.preferences.AudioOutputProfile
import com.lollifin.app.player.Media3PlayerBackend
import com.lollifin.app.theme.LocalLollifinColors
import com.lollifin.app.ui.common.AppBackButton
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/**
 * Pantalla completa de TV en Vivo en Modo Smart TV:
 * - Detección de dispositivo móvil: si es móvil, reproduce los canales en modo vertical.
 * - Pantalla completa sin bordes: en cualquier dispositivo, reproducción inmersiva sin barras ni marcos negros.
 * - Soporte Android TV: zapping y visualización de lista de canales con control remoto D-Pad (Up, Down, Left, Right, OK).
 * - Gestos táctiles: deslizar verticalmente (cambiar canal) y horizontalmente (abrir/cerrar lista de canales).
 */
@OptIn(UnstableApi::class)
@Composable
fun LiveTvPlayerScreen(
    serverUrl: String,
    token: String,
    userId: String,
    apiClient: JellyfinApiClient,
    initialChannel: JellyfinItem? = null,
    audioOutputProfile: AudioOutputProfile = AudioOutputProfile.STEREO,
    audioEnhancementMode: AudioEnhancementMode = AudioEnhancementMode.OFF,
    enableAudioPassthrough: Boolean = false,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val coroutineScope = rememberCoroutineScope()
    val extendedColors = LocalLollifinColors.current

    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val isTv = adaptiveProfile.isTv
    val isMobile = adaptiveProfile.isMobile // Dispositivo móvil / smartphone (<600dp)

    // Modo pantalla completa sin bordes (deshabilitado por defecto al iniciar reproducción)
    var isZoomMode by remember { mutableStateOf(false) }

    // Control de visibilidad de toda la interfaz en pantalla (limpiar toda la pantalla con un clic)
    var areControlsVisible by remember { mutableStateOf(true) }

    // 1. Orientación horizontal SIEMPRE en cualquier dispositivo durante la reproducción de TV en Vivo
    DisposableEffect(Unit) {
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = originalOrientation
        }
    }

    // 2. Pantalla completa sin bordes (Ocultar barras del sistema Android en modo inmersivo)
    val window = activity?.window
    DisposableEffect(window) {
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        onDispose {
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    val playerBackend = remember { Media3PlayerBackend(context) }
    val playerState by playerBackend.state.collectAsState()

    LaunchedEffect(audioOutputProfile, audioEnhancementMode, enableAudioPassthrough) {
        playerBackend.configureAudioProfile(
            outputProfile = audioOutputProfile,
            enhancementMode = audioEnhancementMode,
            enablePassthrough = enableAudioPassthrough
        )
    }

    val cachedChannels = remember(serverUrl, userId) {
        apiClient.getCachedLiveTvChannels(serverUrl, userId) ?: emptyList()
    }
    var channels by remember { mutableStateOf(cachedChannels) }
    var currentChannelIndex by remember {
        mutableIntStateOf(
            if (initialChannel != null && cachedChannels.isNotEmpty()) {
                cachedChannels.indexOfFirst { it.id == initialChannel.id }.coerceAtLeast(0)
            } else 0
        )
    }
    var isLoadingChannels by remember { mutableStateOf(cachedChannels.isEmpty()) }

    var isDrawerOpen by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    var activePlaySessionId by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var activeLiveStreamId by remember { mutableStateOf<String?>(null) }
    var activeMediaSourceId by remember { mutableStateOf<String?>(null) }
    var activePlayingChannelId by remember { mutableStateOf<String?>(null) }

    val currentChannel = channels.getOrNull(currentChannelIndex)

    // Requesters de foco para los canales de la pestaña (Android TV D-Pad)
    val drawerFocusRequesters = remember(channels.size) {
        List(channels.size) { FocusRequester() }
    }

    // En Android TV: pasar foco automáticamente a la lista al abrir la pestaña, o al reproductor al cerrar
    LaunchedEffect(isDrawerOpen) {
        if (isDrawerOpen) {
            delay(150)
            val targetIdx = if (currentChannelIndex in drawerFocusRequesters.indices) currentChannelIndex else 0
            try {
                drawerFocusRequesters.getOrNull(targetIdx)?.requestFocus()
            } catch (_: Exception) {}
        } else {
            delay(60)
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    // Cargar canales de TV en Vivo y mantener EPG/canales actualizados cada minuto
    LaunchedEffect(Unit) {
        while (isActive) {
            val result = apiClient.getLiveTvChannels(serverUrl, token, userId)
            val loadedChannels = result.getOrNull()
            if (!loadedChannels.isNullOrEmpty()) {
                val activeChannelId = channels.getOrNull(currentChannelIndex)?.id ?: initialChannel?.id
                channels = loadedChannels
                val resolvedIdx = if (activeChannelId != null) {
                    loadedChannels.indexOfFirst { it.id == activeChannelId }.coerceAtLeast(0)
                } else 0
                currentChannelIndex = resolvedIdx
            }
            isLoadingChannels = false
            delay(60_000L)
        }
    }

    // Cambiar de canal con zapping circular
    fun switchChannel(delta: Int) {
        if (channels.isEmpty()) return
        val count = channels.size
        val nextIdx = (currentChannelIndex + delta) % count
        currentChannelIndex = if (nextIdx < 0) nextIdx + count else nextIdx
        areControlsVisible = true
    }

    data class LiveChannelTuning(
        val streamUrl: String,
        val liveStreamId: String?,
        val playSessionId: String,
        val mediaSourceId: String?
    )

    // Resolver la URL oficial administrada por Jellyfin (DirectStream / Transcoding / LiveStreamId)
    suspend fun resolveChannelUrl(ch: JellyfinItem, nextSessionId: String): LiveChannelTuning {
        val isServerRemote = !NetworkUtils.isLocalOrPrivateAddress(serverUrl)
        val pbInfo = kotlinx.coroutines.withTimeoutOrNull(2500L) {
            apiClient.openLivePlaybackInfo(serverUrl, token, userId, ch.id, nextSessionId).getOrNull()
        }
        val mediaSource = pbInfo?.mediaSources?.firstOrNull() ?: ch.mediaSources?.firstOrNull()
        val liveStreamId = mediaSource?.liveStreamId
        val resolvedSessionId = pbInfo?.playSessionId?.takeIf { it.isNotBlank() } ?: nextSessionId

        fun appendAuthToLiveUrl(url: String): String {
            val sep = if (url.contains("?")) "&" else "?"
            var res = url
            if (!res.contains("api_key=")) res += "${sep}api_key=$token"
            if (!res.contains("X-Emby-Token=")) res += "&X-Emby-Token=$token"
            if (!liveStreamId.isNullOrBlank() && !res.contains("LiveStreamId=", ignoreCase = true)) {
                res += "&LiveStreamId=$liveStreamId"
            }
            if (!res.contains("PlaySessionId=", ignoreCase = true)) {
                res += "&PlaySessionId=$resolvedSessionId"
            }
            return res
        }

        // Priorizar DirectStreamUrl (sin transcodificación pesada) o TranscodingUrl HLS con segmentos de 1s
        val directPath = mediaSource?.path
        val isDirectHttp = !directPath.isNullOrEmpty() && (directPath.startsWith("http://", true) || directPath.startsWith("https://", true))
        val isDirectLocal = NetworkUtils.isLocalOrPrivateAddress(directPath)

        val serverLiveUrl = when {
            !mediaSource?.directStreamUrl.isNullOrEmpty() -> {
                val dUrl = mediaSource!!.directStreamUrl!!
                val full = if (dUrl.startsWith("http://", true) || dUrl.startsWith("https://", true)) dUrl else "${serverUrl.trimEnd('/')}$dUrl"
                appendAuthToLiveUrl(full)
            }
            !mediaSource?.transcodingUrl.isNullOrEmpty() -> {
                val tUrl = mediaSource!!.transcodingUrl!!
                val full = if (tUrl.startsWith("http://", true) || tUrl.startsWith("https://", true)) tUrl else "${serverUrl.trimEnd('/')}$tUrl"
                appendAuthToLiveUrl(full)
            }
            !isServerRemote && isDirectHttp && !isDirectLocal -> directPath!!
            else -> {
                apiClient.getLiveTvStreamUrl(
                    serverUrl = serverUrl,
                    channelId = ch.id,
                    mediaSourceId = mediaSource?.id,
                    token = token,
                    liveStreamId = liveStreamId,
                    playSessionId = resolvedSessionId
                )
            }
        }

        return LiveChannelTuning(
            streamUrl = serverLiveUrl,
            liveStreamId = liveStreamId,
            playSessionId = resolvedSessionId,
            mediaSourceId = mediaSource?.id
        )
    }

    // Cierra sesión viva anterior sin bloquear, detiene el reproductor al instante y sintoniza en el borde EN VIVO
    suspend fun tuneAndPrepareChannel(ch: JellyfinItem) {
        // 1. Detener canal anterior al instante para que nunca siga sonando/reproduciendo mientras sintoniza el nuevo
        playerBackend.stopImmediate()
        areControlsVisible = true

        val prevChannelId = activePlayingChannelId
        val prevStreamId = activeLiveStreamId
        val prevSessionId = activePlaySessionId
        val prevSourceId = activeMediaSourceId
        if (prevChannelId != null) {
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                apiClient.reportPlaybackStopped(
                    serverUrl,
                    token,
                    PlaybackProgressRequest(
                        itemId = prevChannelId,
                        playSessionId = prevSessionId,
                        mediaSourceId = prevSourceId,
                        positionTicks = 0L,
                        isPaused = true
                    )
                )
            }
            if (!prevStreamId.isNullOrBlank()) {
                apiClient.closeLiveStream(serverUrl, token, prevStreamId, prevSessionId)
            } else {
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    apiClient.closeLiveStream(serverUrl, token, null, prevSessionId)
                }
            }
        }

        val freshSessionId = UUID.randomUUID().toString()
        val tuning = resolveChannelUrl(ch, freshSessionId)
        activeLiveStreamId = tuning.liveStreamId
        activePlaySessionId = tuning.playSessionId
        activeMediaSourceId = tuning.mediaSourceId
        activePlayingChannelId = ch.id

        playerBackend.prepare(
            streamUrl = tuning.streamUrl,
            startPositionMs = 0L,
            mimeType = if (tuning.streamUrl.contains(".m3u8", ignoreCase = true)) MimeTypes.APPLICATION_M3U8 else null,
            authToken = token,
            isLiveStream = true
        )
    }

    // Iniciar reproducción del canal activo cerrando cualquier flujo previo en Jellyfin
    LaunchedEffect(currentChannel?.id) {
        val ch = currentChannel ?: return@LaunchedEffect
        tuneAndPrepareChannel(ch)
    }

    // Reporte de reproducción periódico
    LaunchedEffect(currentChannel?.id, activePlaySessionId) {
        val ch = currentChannel ?: return@LaunchedEffect
        val currentSession = activePlaySessionId
        val currentMediaSource = activeMediaSourceId
        while (isActive) {
            delay(12_000)
            val state = playerBackend.state.value
            val request = PlaybackProgressRequest(
                itemId = ch.id,
                playSessionId = currentSession,
                mediaSourceId = currentMediaSource,
                positionTicks = state.currentPositionMs * 10_000L,
                isPaused = !state.isPlaying
            )
            apiClient.reportPlaybackProgress(serverUrl, token, request)
        }
    }

    // Liberar reproductor y cerrar flujo/sintonizador vivo en Jellyfin al salir
    DisposableEffect(Unit) {
        onDispose {
            val closingChannelId = activePlayingChannelId ?: channels.getOrNull(currentChannelIndex)?.id
            val closingStreamId = activeLiveStreamId
            val closingSessionId = activePlaySessionId
            val closingMediaSourceId = activeMediaSourceId
            val posTicks = playerBackend.state.value.currentPositionMs * 10_000L
            playerBackend.release()

            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                if (closingChannelId != null) {
                    val request = PlaybackProgressRequest(
                        itemId = closingChannelId,
                        playSessionId = closingSessionId,
                        mediaSourceId = closingMediaSourceId,
                        positionTicks = posTicks,
                        isPaused = true
                    )
                    apiClient.reportPlaybackStopped(serverUrl, token, request)
                }
                apiClient.closeLiveStream(serverUrl, token, closingStreamId, closingSessionId)
            }
        }
    }

    // Auto-ocultar todos los controles tras 4 segundos para dejar la pantalla limpia
    LaunchedEffect(areControlsVisible, currentChannelIndex) {
        if (areControlsVisible && !isDrawerOpen) {
            delay(4000)
            areControlsVisible = false
        }
    }

    // Solicitar foco al inicio para D-Pad
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // Manejo de tecla volver de Android
    BackHandler {
        if (isDrawerOpen) {
            isDrawerOpen = false
        } else {
            onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        // 1. Zapping de canales con control remoto (equivalente al gesto deslizar vertical)
                        NativeKeyEvent.KEYCODE_DPAD_UP,
                        NativeKeyEvent.KEYCODE_CHANNEL_UP,
                        NativeKeyEvent.KEYCODE_PAGE_UP,
                        NativeKeyEvent.KEYCODE_MEDIA_NEXT -> {
                            if (!isDrawerOpen) {
                                switchChannel(1) // Canal siguiente (deslizar hacia arriba)
                                true
                            } else false
                        }
                        NativeKeyEvent.KEYCODE_DPAD_DOWN,
                        NativeKeyEvent.KEYCODE_CHANNEL_DOWN,
                        NativeKeyEvent.KEYCODE_PAGE_DOWN,
                        NativeKeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                            if (!isDrawerOpen) {
                                switchChannel(-1) // Canal anterior (deslizar hacia abajo)
                                true
                            } else false
                        }

                        // 2. Desplegar pestaña de canales con control remoto (gesto deslizar de derecha a izquierda)
                        NativeKeyEvent.KEYCODE_DPAD_RIGHT,
                        NativeKeyEvent.KEYCODE_GUIDE,
                        NativeKeyEvent.KEYCODE_MENU,
                        NativeKeyEvent.KEYCODE_WINDOW,
                        NativeKeyEvent.KEYCODE_PROG_RED -> {
                            if (!isDrawerOpen) {
                                isDrawerOpen = true
                                areControlsVisible = false
                                true
                            } else false
                        }

                        // 3. Contraer pestaña de canales con control remoto (gesto deslizar de izquierda a derecha)
                        NativeKeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (isDrawerOpen) {
                                isDrawerOpen = false
                                focusRequester.requestFocus()
                                true
                            } else false
                        }

                        // 4. Mostrar / limpiar toda la pantalla con un clic
                        NativeKeyEvent.KEYCODE_DPAD_CENTER,
                        NativeKeyEvent.KEYCODE_ENTER,
                        NativeKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            if (!isDrawerOpen) {
                                areControlsVisible = !areControlsVisible
                                true
                            } else false
                        }

                        // 5. Tecla volver
                        NativeKeyEvent.KEYCODE_BACK -> {
                            if (isDrawerOpen) {
                                isDrawerOpen = false
                                focusRequester.requestFocus()
                                true
                            } else {
                                onClose()
                                true
                            }
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        // ==========================================
        // 1. REPRODUCTOR DE VIDEO A PANTALLA COMPLETA SIN BORDES
        // ==========================================
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    isClickable = false
                    isFocusable = false
                    keepScreenOn = true
                    resizeMode = if (isZoomMode) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    player = (playerBackend as? Media3PlayerBackend)?.exoPlayer
                }
            },
            update = { playerView ->
                playerView.keepScreenOn = true
                playerView.resizeMode = if (isZoomMode) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            modifier = Modifier.fillMaxSize()
        )

        // Capa táctil transparente sobre el reproductor para capturar clics y gestos de forma fiable
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(2f)
                .pointerInput(isDrawerOpen) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break

                            if (change.changedToUp()) {
                                val upPos = change.position
                                val deltaX = upPos.x - downPos.x
                                val deltaY = upPos.y - downPos.y
                                val distance = hypot(deltaX, deltaY)

                                if (distance < 45f) {
                                    // ¡Un solo clic / toque limpia o muestra toda la pantalla inmediatamente!
                                    if (!isDrawerOpen) {
                                        areControlsVisible = !areControlsVisible
                                    }
                                } else {
                                    val absX = abs(deltaX)
                                    val absY = abs(deltaY)
                                    val threshold = 60f

                                    if (absY > absX && absY > threshold) {
                                        // Gesto vertical: Zapping de canales
                                        if (deltaY < 0) {
                                            switchChannel(1) // Deslizar hacia arriba -> Canal siguiente
                                        } else {
                                            switchChannel(-1) // Deslizar hacia abajo -> Canal anterior
                                        }
                                    } else if (absX > absY && absX > threshold) {
                                        // Gesto horizontal: Mostrar / contraer lista de canales
                                        if (deltaX < 0) {
                                            isDrawerOpen = true
                                            areControlsVisible = false
                                        } else {
                                            isDrawerOpen = false
                                        }
                                    }
                                }
                                break
                            }
                        }
                    }
                }
        )

        // Indicador de carga / Buffering
        if (isLoadingChannels || playerState.isBuffering) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.75f)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = if (isLoadingChannels) "Sintonizando guía de canales..." else "Cargando señal en vivo...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // ==========================================
        // 2. BARRA DE ACCIÓN SUPERIOR (Ocultable con un clic para limpiar pantalla)
        // ==========================================
        AnimatedVisibility(
            visible = areControlsVisible && !isDrawerOpen,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = if (isMobile) 14.dp else 20.dp, vertical = if (isMobile) 10.dp else 16.dp)
                .zIndex(15f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Botón de retroceso
                AppBackButton(
                    onClick = onClose,
                    contentDescription = "Salir de TV en Vivo",
                    backgroundColor = Color.Black.copy(alpha = 0.65f)
                )

                // Botones de acción rápida superiores
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Alternar relación de aspecto (Pantalla completa sin bordes / Proporción original)
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (isZoomMode) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        IconButton(
                            onClick = { isZoomMode = !isZoomMode }
                        ) {
                            Icon(
                                imageVector = if (isZoomMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = if (isZoomMode) "Ajustar al tamaño original" else "Pantalla completa sin bordes",
                                tint = if (isZoomMode) MaterialTheme.colorScheme.primary else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Abrir / Cerrar Pestaña de canales
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (isDrawerOpen) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        IconButton(
                            onClick = {
                                isDrawerOpen = !isDrawerOpen
                                if (isDrawerOpen) areControlsVisible = false
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatListBulleted,
                                contentDescription = "Guía de canales",
                                tint = if (isDrawerOpen) MaterialTheme.colorScheme.primary else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // 3. HUD BANNER DEL CANAL (Ocultable con un clic para limpiar pantalla)
        // ==========================================
        AnimatedVisibility(
            visible = areControlsVisible && !isDrawerOpen && currentChannel != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(
                    start = if (isMobile) 16.dp else 24.dp,
                    bottom = if (isMobile) 16.dp else 28.dp,
                    end = if (isMobile) 16.dp else 24.dp
                )
                .zIndex(10f)
        ) {
            val ch = currentChannel ?: return@AnimatedVisibility
            val logoTag = ch.imageTags?.get("Primary")
            val logoUrl = "${serverUrl.trimEnd('/')}/Items/${ch.id}/Images/Primary?maxWidth=180&quality=74&format=Webp&EnableImageEnhancers=false" +
                if (!logoTag.isNullOrEmpty()) "&tag=$logoTag" else ""
            val channelNum = ch.channelNumber ?: "${currentChannelIndex + 1}"

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.85f)
                ),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier.clickable { areControlsVisible = false }
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = if (isMobile) 14.dp else 20.dp, vertical = if (isMobile) 10.dp else 14.dp)
                        .widthIn(
                            min = if (isMobile) 220.dp else 280.dp,
                            max = (adaptiveProfile.screenWidthDp - 40.dp).coerceAtMost(560.dp)
                        )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Badge rojo de "EN VIVO"
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFE50914),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Text(
                                text = "● EN VIVO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }

                        // Logo o icono del canal
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!ch.imageTags.isNullOrEmpty()) {
                                AsyncImage(
                                    model = logoUrl,
                                    contentDescription = ch.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.LiveTv,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "CH $channelNum",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (ch.currentProgram != null) {
                                Text(
                                    text = ch.currentProgram.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isTv) {
                            "▲ ▼ Flechas control: Cambiar canal • ▶ Guía de canales • OK: Info"
                        } else {
                            "↕ Deslizar: Cambiar canal • ◀ Deslizar: Guía de canales"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
            }
        }

        // ==========================================
        // 4. PESTAÑA LATERAL DE LISTA DE CANALES
        // ==========================================
        // Scrim semitransparente al estar abierta la pestaña (cerrar al tocar fuera)
        if (isDrawerOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(18f)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isDrawerOpen = false
                    }
            )
        }

        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .zIndex(20f)
        ) {
            Surface(
                color = Color(0xFF0F172A).copy(alpha = 0.94f),
                shadowElevation = 16.dp,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .width(if (isMobile) (adaptiveProfile.screenWidthDp * 0.72f).coerceIn(250.dp, 320.dp) else 340.dp)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            // Deslizar de izquierda a derecha para contraer
                            if (dragAmount > 15f) {
                                isDrawerOpen = false
                            }
                        }
                    }
            ) {
                val listState = rememberLazyListState()

                // Hacer scroll automático al canal activo al abrir el panel
                LaunchedEffect(isDrawerOpen) {
                    if (isDrawerOpen && currentChannelIndex in channels.indices) {
                        listState.scrollToItem(currentChannelIndex)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    // Cabecera de la pestaña
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "TV en Vivo",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "${channels.size} canales disponibles",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = { isDrawerOpen = false },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Contraer pestaña",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isTv) "◀ Flecha izquierda para contraer" else "▶ Desliza a la derecha para contraer",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Lista de canales
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(channels, key = { _, item -> item.id }) { index, ch ->
                            val isCurrent = index == currentChannelIndex
                            LiveTvDrawerChannelItem(
                                channel = ch,
                                index = index,
                                serverUrl = serverUrl,
                                isCurrent = isCurrent,
                                modifier = if (index in drawerFocusRequesters.indices) {
                                    Modifier.focusRequester(drawerFocusRequesters[index])
                                } else Modifier,
                                onClick = {
                                    currentChannelIndex = index
                                    areControlsVisible = true
                                },
                                onCloseDrawer = {
                                    isDrawerOpen = false
                                    focusRequester.requestFocus()
                                }
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // 5. DIÁLOGO / OVERLAY DE ERROR EN TV EN VIVO
        // ==========================================
        playerState.error?.let { err ->
            AlertDialog(
                onDismissRequest = { /* No descartar tocando fuera */ },
                shape = RoundedCornerShape(20.dp),
                containerColor = Color(0xFF1E293B),
                icon = {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFEF4444).copy(alpha = 0.2f),
                        border = BorderStroke(1.5.dp, Color(0xFFEF4444)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = "Problema al sintonizar canal",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = (adaptiveProfile.screenHeightDp * 0.50f).coerceAtLeast(160.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${currentChannel?.name ?: "Canal actual"}: ${err.message}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center
                        )

                        if (!err.technicalDetails.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err.technicalDetails,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                                    color = Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier.padding(10.dp),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Opciones para continuar:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.Start)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Opción 1: Reintentar
                        Button(
                            onClick = {
                                playerBackend.clearError()
                                val ch = currentChannel
                                if (ch != null) {
                                    coroutineScope.launch {
                                        tuneAndPrepareChannel(ch)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reintentar sintonización")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Opción 2: Cambiar al siguiente canal
                        OutlinedButton(
                            onClick = {
                                playerBackend.clearError()
                                switchChannel(1)
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pasar al siguiente canal", color = Color.White)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Opción 3: Abrir guía de canales
                        OutlinedButton(
                            onClick = {
                                playerBackend.clearError()
                                isDrawerOpen = true
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Elegir otro canal de la lista", color = Color.White)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(
                        onClick = {
                            playerBackend.clearError()
                            onClose()
                        }
                    ) {
                        Text("Salir de TV en Vivo", color = Color.White.copy(alpha = 0.75f))
                    }
                }
            )
        }
    }
}

@Composable
private fun LiveTvDrawerChannelItem(
    channel: JellyfinItem,
    index: Int,
    serverUrl: String,
    isCurrent: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1.0f,
        label = "drawerItemScale"
    )

    val logoTag = channel.imageTags?.get("Primary")
    val logoUrl = "${serverUrl.trimEnd('/')}/Items/${channel.id}/Images/Primary?maxWidth=180&quality=74&format=Webp&EnableImageEnhancers=false" +
        if (!logoTag.isNullOrEmpty()) "&tag=$logoTag" else ""
    val channelNum = channel.channelNumber ?: "${index + 1}"

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isFocused -> extendedColors.cardBackground.copy(alpha = 0.98f)
                isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                else -> Color.White.copy(alpha = 0.05f)
            }
        ),
        border = BorderStroke(
            width = if (isFocused) 2.dp else if (isCurrent) 1.8.dp else 1.dp,
            color = when {
                isFocused -> extendedColors.focusBorderColor
                isCurrent -> MaterialTheme.colorScheme.primary
                else -> Color.White.copy(alpha = 0.08f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        NativeKeyEvent.KEYCODE_DPAD_CENTER,
                        NativeKeyEvent.KEYCODE_ENTER,
                        NativeKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            onClick()
                            true
                        }
                        NativeKeyEvent.KEYCODE_DPAD_LEFT -> {
                            onCloseDrawer()
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .then(
                if (isFocused) {
                    Modifier.shadow(8.dp, RoundedCornerShape(10.dp), ambientColor = extendedColors.focusGlowColor, spotColor = extendedColors.focusGlowColor)
                } else Modifier
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Número de canal
            Text(
                text = channelNum,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f),
                modifier = Modifier.width(36.dp)
            )

            // Logo
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                if (!channel.imageTags.isNullOrEmpty()) {
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.LiveTv,
                        contentDescription = null,
                        tint = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Información del canal y programa
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (channel.currentProgram != null) {
                    Text(
                        text = channel.currentProgram.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Indicador de reproducción activa
            if (isCurrent) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Reproduciendo",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
