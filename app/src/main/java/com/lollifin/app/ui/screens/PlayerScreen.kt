package com.lollifin.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.Build
import android.view.KeyEvent as NativeKeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.data.preferences.AudioEnhancementMode
import com.lollifin.app.data.preferences.AudioOutputProfile
import com.lollifin.app.data.preferences.LollifinThemeOption
import com.lollifin.app.player.Media3PlayerBackend
import com.lollifin.app.player.PlaybackManager
import com.lollifin.app.theme.LocalLollifinColors
import com.lollifin.app.ui.common.AppBackButton
import com.lollifin.app.ui.common.tvFocusBorder
import com.lollifin.app.ui.common.tvFocusable
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

data class VideoQualityPreset(
    val label: String,
    val description: String,
    val maxHeight: Int?
)

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    item: JellyfinItem,
    startPositionMs: Long,
    serverUrl: String,
    token: String,
    userId: String,
    audioStreamIndex: Int? = null,
    subtitleStreamIndex: Int? = null,
    audioLanguage: String? = null,
    subtitleLanguage: String? = null,
    isSubtitleDisabled: Boolean = false,
    theme: LollifinThemeOption = LollifinThemeOption.NETFLIX,
    playlist: List<JellyfinItem>? = null,
    initialPlaylistIndex: Int = 0,
    autoPlayNextEpisode: Boolean = true,
    nextEpisodeCountdownSeconds: Int = 15,
    audioOutputProfile: AudioOutputProfile = AudioOutputProfile.STEREO,
    audioEnhancementMode: AudioEnhancementMode = AudioEnhancementMode.OFF,
    enableAudioPassthrough: Boolean = false,
    apiClient: JellyfinApiClient,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val coroutineScope = rememberCoroutineScope()
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val extendedColors = LocalLollifinColors.current

    val playerBackend = remember { Media3PlayerBackend(context) }

    LaunchedEffect(audioOutputProfile, audioEnhancementMode, enableAudioPassthrough) {
        playerBackend.configureAudioProfile(
            outputProfile = audioOutputProfile,
            enhancementMode = audioEnhancementMode,
            enablePassthrough = enableAudioPassthrough
        )
    }

    // Playlist y navegación entre episodios
    var currentItem by remember(item.id) { mutableStateOf(item) }
    var currentStartPosMs by remember(item.id) { mutableLongStateOf(startPositionMs) }
    var currentPlaylist by remember(playlist) { mutableStateOf(playlist ?: emptyList()) }
    var currentPlaylistIndex by remember(initialPlaylistIndex) { mutableIntStateOf(initialPlaylistIndex) }
    var isPlaylistLoading by remember(item.id, playlist) {
        mutableStateOf((playlist == null || playlist.isEmpty()) && item.type == "Episode" && !item.seriesId.isNullOrEmpty())
    }

    // Cargar episodios automáticamente si se reproduce un episodio y la lista está vacía
    LaunchedEffect(currentItem.id) {
        if (currentPlaylist.isEmpty() && currentItem.type == "Episode" && !currentItem.seriesId.isNullOrEmpty()) {
            isPlaylistLoading = true
            val result = apiClient.getEpisodes(
                serverUrl = serverUrl,
                token = token,
                userId = userId,
                seriesId = currentItem.seriesId!!,
                seasonId = null
            )
            result.onSuccess { eps ->
                currentPlaylist = eps
                val idx = eps.indexOfFirst { it.id == currentItem.id }
                if (idx >= 0) {
                    currentPlaylistIndex = idx
                }
            }
            isPlaylistLoading = false
        } else {
            isPlaylistLoading = false
        }
    }

    val playbackManager = remember(currentItem.id, audioOutputProfile) {
        PlaybackManager(
            player = playerBackend,
            apiClient = apiClient,
            serverUrl = serverUrl,
            token = token,
            item = currentItem,
            userId = userId,
            audioOutputProfile = audioOutputProfile
        )
    }

    val state by playerBackend.state.collectAsState()
    var isOsdVisible by remember { mutableStateOf(true) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderPosition by remember { mutableFloatStateOf(0f) }

    // Modo pantalla completa sin bordes (deshabilitado por defecto al iniciar cada reproducción)
    var isZoomMode by remember(currentItem.id) { mutableStateOf(false) }

    // Diálogos de configuración
    var showQualityDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

    // Preajustes de calidad / resolución
    val qualityPresets = remember {
        listOf(
            VideoQualityPreset("Automática (Original)", "Sin restricción de resolución (Calidad máxima)", null),
            VideoQualityPreset("1080p Full HD", "Máximo 1920x1080 @ alta tasa de bits", 1080),
            VideoQualityPreset("720p HD", "Máximo 1280x720 @ calidad balanceada", 720),
            VideoQualityPreset("480p SD", "Máximo 854x480 @ bajo consumo", 480),
            VideoQualityPreset("360p Ahorro", "Máximo 640x360 @ ahorro máximo de datos", 360)
        )
    }

    // Estilos visuales personalizados según el tema seleccionado
    val brandLabel = remember(theme) {
        when (theme) {
            LollifinThemeOption.NETFLIX -> "NETFLIX"
            LollifinThemeOption.PRIME_VIDEO -> "PRIME VIDEO"
            LollifinThemeOption.HBO_MAX -> "MAX"
            LollifinThemeOption.APPLE_TV -> " tv+"
            LollifinThemeOption.WHOLPHIN_DARK -> "WHOLPHIN"
            LollifinThemeOption.MOONFINE_AMOLED -> "MOONFINE"
            LollifinThemeOption.SUNSET_VIBE -> "SUNSET"
            LollifinThemeOption.MATERIAL_YOU -> "MATERIAL"
        }
    }

    val brandAccentColor = remember(theme) {
        when (theme) {
            LollifinThemeOption.NETFLIX -> Color(0xFFE50914)
            LollifinThemeOption.PRIME_VIDEO -> Color(0xFF00A8E1)
            LollifinThemeOption.HBO_MAX -> Color(0xFF7928CA)
            LollifinThemeOption.APPLE_TV -> Color(0xFFFFFFFF)
            LollifinThemeOption.WHOLPHIN_DARK -> Color(0xFF00A4DC)
            LollifinThemeOption.MOONFINE_AMOLED -> Color(0xFF10B981)
            LollifinThemeOption.SUNSET_VIBE -> Color(0xFFFF5C8D)
            LollifinThemeOption.MATERIAL_YOU -> Color(0xFF3B82F6)
        }
    }

    val secondaryAccentColor = remember(theme) {
        when (theme) {
            LollifinThemeOption.NETFLIX -> Color(0xFF8B0000)
            LollifinThemeOption.PRIME_VIDEO -> Color(0xFFFF9900)
            LollifinThemeOption.HBO_MAX -> Color(0xFF002BE7)
            LollifinThemeOption.APPLE_TV -> Color(0xFFE5E5EA)
            LollifinThemeOption.WHOLPHIN_DARK -> Color(0xFFA855F7)
            LollifinThemeOption.MOONFINE_AMOLED -> Color(0xFF8B5CF6)
            LollifinThemeOption.SUNSET_VIBE -> Color(0xFF9B51E0)
            LollifinThemeOption.MATERIAL_YOU -> Color(0xFF60A5FA)
        }
    }

    val osdGradient = remember(theme) {
        when (theme) {
            LollifinThemeOption.PRIME_VIDEO -> listOf(
                Color(0xF00E1726),
                Color.Transparent,
                Color(0xF00E1726)
            )
            LollifinThemeOption.HBO_MAX -> listOf(
                Color(0xF208020F),
                Color.Transparent,
                Color(0xF5140826)
            )
            LollifinThemeOption.APPLE_TV -> listOf(
                Color(0xDD000000),
                Color.Transparent,
                Color(0xEE1C1C1E)
            )
            LollifinThemeOption.SUNSET_VIBE -> listOf(
                Color(0xF2100918),
                Color.Transparent,
                Color(0xF51A1126)
            )
            else -> listOf(
                Color.Black.copy(alpha = 0.85f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.90f)
            )
        }
    }

    // Función para reproducir un episodio adyacente
    fun playEpisodeAt(newIndex: Int) {
        if (newIndex in currentPlaylist.indices) {
            playerBackend.resetForNewPlayback(0L)
            currentPlaylistIndex = newIndex
            currentStartPosMs = 0L
            currentItem = currentPlaylist[newIndex]
            isOsdVisible = true
        }
    }

    // Modo Inmersivo de Pantalla Completa, restauración de rotación del sistema y liberación del reproductor al salir
    DisposableEffect(Unit) {
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val window = activity?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        onDispose {
            activity?.requestedOrientation = originalOrientation
            val win = activity?.window
            if (win != null) {
                val insetsController = WindowCompat.getInsetsController(win, win.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
            playerBackend.release()
        }
    }

    // Mantener la pantalla encendida mientras se reproduce o carga contenido
    val shouldKeepScreenOn = state.isPlaying || state.isBuffering
    DisposableEffect(activity, shouldKeepScreenOn) {
        val win = activity?.window
        if (win != null) {
            if (shouldKeepScreenOn) {
                win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Iniciar reproducción del episodio actual y reportar parada sin liberar ExoPlayer al cambiar de capítulo
    DisposableEffect(playbackManager) {
        playbackManager.startPlayback(
            startPositionMs = currentStartPosMs,
            audioStreamIndex = audioStreamIndex,
            subtitleStreamIndex = subtitleStreamIndex,
            audioLanguage = audioLanguage,
            subtitleLanguage = subtitleLanguage,
            isSubtitleDisabled = isSubtitleDisabled
        )
        onDispose {
            playbackManager.stopPlayback(releasePlayer = false)
        }
    }

    val nextEpisode: JellyfinItem? = currentPlaylist.getOrNull(currentPlaylistIndex + 1)
    var handledEndForItemId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.isEnded, currentItem.id, nextEpisode?.id, isPlaylistLoading, autoPlayNextEpisode) {
        if (state.isEnded && !isPlaylistLoading && handledEndForItemId != currentItem.id) {
            if (currentItem.type != "Episode") {
                handledEndForItemId = currentItem.id
                onClose()
            } else if (autoPlayNextEpisode) {
                if (nextEpisode != null) {
                    handledEndForItemId = currentItem.id
                    playEpisodeAt(currentPlaylistIndex + 1)
                } else {
                    handledEndForItemId = currentItem.id
                    onClose()
                }
            }
        }
    }

    val focusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    val playerBackButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(isOsdVisible) {
        if (isOsdVisible && adaptiveProfile.isTv) {
            delay(120)
            try {
                playPauseFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    // Ocultación automática del OSD a los 4 segundos de inactividad (reinicia en cada interacción D-Pad)
    var osdInteractionTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(isOsdVisible, state.isPlaying, osdInteractionTick) {
        if (isOsdVisible && state.isPlaying && !isDraggingSlider &&
            !showQualityDialog && !showAudioDialog && !showSubtitleDialog && !showInfoDialog) {
            delay(4000)
            isOsdVisible = false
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
                    if (isOsdVisible) osdInteractionTick++
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        NativeKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                            if (state.isPlaying) playerBackend.pause() else playerBackend.play()
                            true
                        }
                        NativeKeyEvent.KEYCODE_MEDIA_PLAY -> {
                            playerBackend.play()
                            true
                        }
                        NativeKeyEvent.KEYCODE_MEDIA_PAUSE -> {
                            playerBackend.pause()
                            true
                        }
                        NativeKeyEvent.KEYCODE_MEDIA_REWIND -> {
                            playerBackend.seekTo((state.currentPositionMs - 10_000L).coerceAtLeast(0L))
                            isOsdVisible = true
                            true
                        }
                        NativeKeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                            playerBackend.seekTo((state.currentPositionMs + 10_000L).coerceAtMost(state.durationMs))
                            isOsdVisible = true
                            true
                        }
                        NativeKeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                            if (state.currentPositionMs > 5_000L) {
                                playerBackend.seekTo(0L)
                            } else if (currentPlaylistIndex > 0) {
                                playEpisodeAt(currentPlaylistIndex - 1)
                            }
                            true
                        }
                        NativeKeyEvent.KEYCODE_MEDIA_NEXT -> {
                            if (currentPlaylistIndex < currentPlaylist.size - 1) {
                                playEpisodeAt(currentPlaylistIndex + 1)
                            }
                            true
                        }
                        NativeKeyEvent.KEYCODE_DPAD_CENTER,
                        NativeKeyEvent.KEYCODE_ENTER,
                        NativeKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            if (!isOsdVisible) {
                                isOsdVisible = true
                                true
                            } else {
                                false
                            }
                        }
                        NativeKeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (!isOsdVisible) {
                                playerBackend.seekTo((state.currentPositionMs - 10_000L).coerceAtLeast(0L))
                                isOsdVisible = true
                                true
                            } else false
                        }
                        NativeKeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (!isOsdVisible) {
                                playerBackend.seekTo((state.currentPositionMs + 10_000L).coerceAtMost(state.durationMs))
                                isOsdVisible = true
                                true
                            } else false
                        }
                        NativeKeyEvent.KEYCODE_DPAD_UP,
                        NativeKeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (!isOsdVisible) {
                                isOsdVisible = true
                                true
                            } else false
                        }
                        NativeKeyEvent.KEYCODE_BACK -> {
                            if (showQualityDialog) {
                                showQualityDialog = false
                                true
                            } else if (showAudioDialog) {
                                showAudioDialog = false
                                true
                            } else if (showSubtitleDialog) {
                                showSubtitleDialog = false
                                true
                            } else if (showInfoDialog) {
                                showInfoDialog = false
                                true
                            } else if (isOsdVisible) {
                                isOsdVisible = false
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
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                isOsdVisible = !isOsdVisible
            }
    ) {
        // ==========================================
        // 1. REPRODUCTOR DE VIDEO A PANTALLA COMPLETA SIN BORDES
        // ==========================================
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = playerBackend.exoPlayer
                    useController = false
                    isClickable = false
                    isFocusable = false
                    keepScreenOn = shouldKeepScreenOn
                    resizeMode = if (isZoomMode) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { playerView ->
                playerView.keepScreenOn = shouldKeepScreenOn
                playerView.resizeMode = if (isZoomMode) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            modifier = Modifier.fillMaxSize()
        )

        // Indicador de Carga / Buffering con diseño del tema
        if (state.isBuffering) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.75f)),
                    border = BorderStroke(1.dp, brandAccentColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = brandAccentColor,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Cargando contenido...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // ==========================================
        // 2. INTERFAZ DE CONTROLES (OSD) ADAPTADA AL TEMA SELECCIONADO
        // ==========================================
        val isCompactPhone = adaptiveProfile.isMobile && adaptiveProfile.screenWidthDp < 600.dp
        val isLandscapePhone = adaptiveProfile.isMobile && adaptiveProfile.isLandscape
        val dialogMaxListHeight = if (adaptiveProfile.screenHeightDp < 500.dp) {
            (adaptiveProfile.screenHeightDp * 0.45f).coerceAtLeast(130.dp)
        } else {
            340.dp
        }

        AnimatedVisibility(
            visible = isOsdVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(osdGradient))
            ) {
                val topBarHorizontalPadding = when {
                    isCompactPhone -> 14.dp
                    isLandscapePhone -> 16.dp
                    else -> 20.dp
                }
                val topBarVerticalPadding = when {
                    isLandscapePhone -> 8.dp
                    isCompactPhone -> 10.dp
                    else -> 12.dp
                }
                val topActionButtonSize = when {
                    isLandscapePhone -> 36.dp
                    isCompactPhone -> 38.dp
                    else -> 40.dp
                }
                val topActionIconSize = if (adaptiveProfile.isMobile) 19.dp else 20.dp

                val toggleOrientation = {
                    val current = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    val isCurrentlyLandscape = current == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE ||
                        current == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE ||
                        (current == ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED && adaptiveProfile.isLandscape)
                    activity?.requestedOrientation = if (isCurrentlyLandscape) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                }

                // BARRA SUPERIOR: Volver, Título, Portada y Botones de Configuración
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = topBarHorizontalPadding, vertical = topBarVerticalPadding)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppBackButton(
                            onClick = onClose,
                            contentDescription = "Volver",
                            backgroundColor = Color.Black.copy(alpha = 0.6f),
                            downFocusRequester = playPauseFocusRequester,
                            modifier = Modifier.focusRequester(playerBackButtonFocusRequester)
                        )

                        Spacer(modifier = Modifier.width(if (isCompactPhone) 10.dp else 12.dp))

                        // Portada de la película o serie que se está reproduciendo
                        val coverItemId = remember(currentItem.id) {
                            if (currentItem.type == "Episode" && !currentItem.seriesId.isNullOrEmpty()) {
                                currentItem.seriesId!!
                            } else {
                                currentItem.id
                            }
                        }
                        val coverUrl = remember(coverItemId, currentItem.id) {
                            apiClient.getImageUrl(serverUrl, coverItemId, maxWidth = 200)
                        }

                        if (!isCompactPhone || adaptiveProfile.screenWidthDp >= 340.dp) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, brandAccentColor.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .size(
                                        width = if (isCompactPhone) 30.dp else 38.dp,
                                        height = if (isCompactPhone) 44.dp else 54.dp
                                    )
                                    .shadow(6.dp, RoundedCornerShape(6.dp))
                            ) {
                                AsyncImage(
                                    model = coverUrl,
                                    contentDescription = currentItem.seriesName ?: currentItem.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Spacer(modifier = Modifier.width(if (isCompactPhone) 10.dp else 12.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentItem.seriesName ?: currentItem.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactPhone) 15.sp else 16.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (currentItem.seriesName != null) {
                                Text(
                                    text = "T${currentItem.parentIndexNumber ?: 1}:E${currentItem.indexNumber ?: 1} - ${currentItem.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        if (isCompactPhone) {
                            // En teléfono vertical dejamos rotación en la fila superior para no aplastar el título
                            PlayerOsdActionButton(
                                icon = Icons.Default.ScreenRotation,
                                contentDescription = "Cambiar Orientación",
                                buttonSize = topActionButtonSize,
                                iconSize = topActionIconSize,
                                onClick = toggleOrientation
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(if (isLandscapePhone) 8.dp else 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.onKeyEvent { keyEvent ->
                                    if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_DOWN
                                    ) {
                                        try {
                                            playPauseFocusRequester.requestFocus()
                                            true
                                        } catch (_: Exception) { false }
                                    } else false
                                }
                            ) {
                                if (!adaptiveProfile.isTv) {
                                    PlayerOsdActionButton(
                                        icon = Icons.Default.ScreenRotation,
                                        contentDescription = "Cambiar Orientación",
                                        buttonSize = topActionButtonSize,
                                        iconSize = topActionIconSize,
                                        onClick = toggleOrientation
                                    )
                                }

                                PlayerOsdActionButton(
                                    icon = if (isZoomMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = if (isZoomMode) "Ajustar proporción original" else "Pantalla completa sin bordes",
                                    buttonSize = topActionButtonSize,
                                    iconSize = topActionIconSize + 2.dp,
                                    isActive = isZoomMode,
                                    activeColor = brandAccentColor,
                                    onClick = { isZoomMode = !isZoomMode }
                                )

                                PlayerOsdActionButton(
                                    icon = Icons.Default.HighQuality,
                                    contentDescription = "Resolución",
                                    buttonSize = topActionButtonSize,
                                    iconSize = topActionIconSize,
                                    onClick = { showQualityDialog = true }
                                )

                                PlayerOsdActionButton(
                                    icon = Icons.Default.Audiotrack,
                                    contentDescription = "Idioma y Audio",
                                    buttonSize = topActionButtonSize,
                                    iconSize = topActionIconSize,
                                    onClick = { showAudioDialog = true }
                                )

                                PlayerOsdActionButton(
                                    icon = Icons.Default.ClosedCaption,
                                    contentDescription = "Subtítulos",
                                    buttonSize = topActionButtonSize,
                                    iconSize = topActionIconSize,
                                    onClick = { showSubtitleDialog = true }
                                )

                                PlayerOsdActionButton(
                                    icon = Icons.Default.Info,
                                    contentDescription = "Información de Transmisión",
                                    buttonSize = topActionButtonSize,
                                    iconSize = topActionIconSize,
                                    onClick = { showInfoDialog = true }
                                )
                            }
                        }
                    }

                    // Segunda fila compacta en teléfonos verticales para las herramientas de reproducción
                    if (isCompactPhone) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerOsdActionButton(
                                icon = if (isZoomMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = if (isZoomMode) "Ajustar proporción original" else "Pantalla completa sin bordes",
                                buttonSize = topActionButtonSize,
                                iconSize = topActionIconSize + 2.dp,
                                isActive = isZoomMode,
                                activeColor = brandAccentColor,
                                onClick = { isZoomMode = !isZoomMode }
                            )

                            PlayerOsdActionButton(
                                icon = Icons.Default.HighQuality,
                                contentDescription = "Resolución",
                                buttonSize = topActionButtonSize,
                                iconSize = topActionIconSize,
                                onClick = { showQualityDialog = true }
                            )

                            PlayerOsdActionButton(
                                icon = Icons.Default.Audiotrack,
                                contentDescription = "Idioma y Audio",
                                buttonSize = topActionButtonSize,
                                iconSize = topActionIconSize,
                                onClick = { showAudioDialog = true }
                            )

                            PlayerOsdActionButton(
                                icon = Icons.Default.ClosedCaption,
                                contentDescription = "Subtítulos",
                                buttonSize = topActionButtonSize,
                                iconSize = topActionIconSize,
                                onClick = { showSubtitleDialog = true }
                            )

                            PlayerOsdActionButton(
                                icon = Icons.Default.Info,
                                contentDescription = "Información de Transmisión",
                                buttonSize = topActionButtonSize,
                                iconSize = topActionIconSize,
                                onClick = { showInfoDialog = true }
                            )
                        }
                    }
                }

                // ==========================================
                // 3. BARRA INFERIOR: Línea de Progreso Estilizada y Controles de Reproducción Debajo
                // ==========================================
                val bottomHorizontalPadding = when {
                    isCompactPhone -> 16.dp
                    isLandscapePhone -> 24.dp
                    else -> 32.dp
                }
                val bottomVerticalPadding = when {
                    isLandscapePhone -> 8.dp
                    isCompactPhone -> 12.dp
                    else -> 14.dp
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = bottomHorizontalPadding, vertical = bottomVerticalPadding)
                ) {
                    val duration = state.durationMs.coerceAtLeast(1L)
                    val currentPos = if (isDraggingSlider) (sliderPosition * duration).toLong() else state.currentPositionMs

                    // Tiempos e Indicador de Calidad sobre la Línea de Progreso
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = if (isLandscapePhone) 2.dp else 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = formatTime(currentPos),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactPhone) 12.sp else 14.sp
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = " / ${formatTime(duration)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = if (isCompactPhone) 11.sp else 12.sp
                                ),
                                color = Color.White.copy(alpha = 0.6f),
                                maxLines = 1,
                                modifier = Modifier.padding(start = 3.dp)
                            )
                        }

                        // Indicador de resolución con borde temático
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = brandAccentColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, brandAccentColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (state.videoHeight > 0) "${state.videoHeight}p" else state.selectedResolutionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = brandAccentColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        val remainingMs = (duration - currentPos).coerceAtLeast(0L)
                        Text(
                            text = "-${formatTime(remainingMs)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (isCompactPhone) 11.sp else 12.sp
                            ),
                            color = Color.White.copy(alpha = 0.75f),
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Línea de Progreso Moderna (con búfer, gradiente según tema y thumb luminoso)
                    ModernVideoProgressBar(
                        currentPositionMs = currentPos,
                        bufferedPositionMs = state.bufferedPositionMs,
                        durationMs = duration,
                        brandAccentColor = brandAccentColor,
                        isDragging = isDraggingSlider,
                        onSeekStarted = {
                            isDraggingSlider = true
                        },
                        onSeekProgress = { progressFraction ->
                            sliderPosition = progressFraction
                        },
                        onSeekFinished = { progressFraction ->
                            playerBackend.seekTo((progressFraction * duration).toLong())
                            isDraggingSlider = false
                        }
                    )

                    Spacer(modifier = Modifier.height(if (isLandscapePhone) 6.dp else 12.dp))

                    // CONTROLES DE REPRODUCCIÓN DEBAJO DE LA LÍNEA DE PROGRESO
                    val episodeBtnSize = when {
                        isCompactPhone -> 38.dp
                        isLandscapePhone -> 42.dp
                        else -> 48.dp
                    }
                    val seekBtnSize = when {
                        isCompactPhone -> 44.dp
                        isLandscapePhone -> 46.dp
                        else -> 50.dp
                    }
                    val playPauseBtnSize = when {
                        isCompactPhone -> 54.dp
                        isLandscapePhone -> 56.dp
                        else -> 64.dp
                    }
                    val outerControlGap = when {
                        isCompactPhone -> 12.dp
                        isLandscapePhone -> 18.dp
                        else -> 24.dp
                    }
                    val innerControlGap = when {
                        isCompactPhone -> 14.dp
                        isLandscapePhone -> 20.dp
                        else -> 26.dp
                    }

                    val upToTopBarModifier = Modifier.onKeyEvent { keyEvent ->
                        if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                            keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_UP
                        ) {
                            try {
                                playerBackButtonFocusRequester.requestFocus()
                                true
                            } catch (_: Exception) { false }
                        } else false
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val hasPrevious = (currentPlaylistIndex > 0) || (state.currentPositionMs > 5_000L)
                        val hasNext = currentPlaylistIndex < currentPlaylist.size - 1

                        // Botón Anterior Episodio
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(episodeBtnSize)
                                .then(upToTopBarModifier)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                                .tvFocusable(
                                    shape = CircleShape,
                                    scaleOnFocus = 1.08f,
                                    enabled = hasPrevious || currentItem.type == "Episode",
                                    onClick = {
                                        osdInteractionTick++
                                        if (state.currentPositionMs > 5_000L) {
                                            playerBackend.seekTo(0L)
                                        } else if (currentPlaylistIndex > 0) {
                                            playEpisodeAt(currentPlaylistIndex - 1)
                                        }
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "Anterior episodio",
                                tint = if (hasPrevious) Color.White else Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(if (isCompactPhone) 21.dp else 26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(outerControlGap))

                        // Botón Retroceder 10 Segundos
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(seekBtnSize)
                                .then(upToTopBarModifier)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .tvFocusable(
                                    shape = CircleShape,
                                    scaleOnFocus = 1.08f,
                                    onClick = {
                                        osdInteractionTick++
                                        playerBackend.seekTo((state.currentPositionMs - 10_000L).coerceAtLeast(0L))
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay10,
                                contentDescription = "Rebobinar 10 segundos",
                                tint = Color.White,
                                modifier = Modifier.size(if (isCompactPhone) 24.dp else 28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(innerControlGap))

                        // Botón Central PLAY / PAUSA con Estilo del Tema
                        Surface(
                            shape = CircleShape,
                            color = brandAccentColor,
                            shadowElevation = 14.dp,
                            modifier = Modifier
                                .size(playPauseBtnSize)
                                .focusRequester(playPauseFocusRequester)
                                .then(upToTopBarModifier)
                                .tvFocusable(
                                    shape = CircleShape,
                                    scaleOnFocus = 1.08f,
                                    focusedBorderColor = Color.White,
                                    onClick = {
                                        osdInteractionTick++
                                        if (state.isPlaying) playerBackend.pause() else playerBackend.play()
                                    }
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                                    tint = if (theme == LollifinThemeOption.APPLE_TV) Color.Black else Color.White,
                                    modifier = Modifier.size(if (isCompactPhone) 32.dp else 38.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(innerControlGap))

                        // Botón Avanzar 10 Segundos
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(seekBtnSize)
                                .then(upToTopBarModifier)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .tvFocusable(
                                    shape = CircleShape,
                                    scaleOnFocus = 1.08f,
                                    onClick = {
                                        osdInteractionTick++
                                        playerBackend.seekTo((state.currentPositionMs + 10_000L).coerceAtMost(state.durationMs))
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forward10,
                                contentDescription = "Adelantar 10 segundos",
                                tint = Color.White,
                                modifier = Modifier.size(if (isCompactPhone) 24.dp else 28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(outerControlGap))

                        // Botón Siguiente Episodio
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(episodeBtnSize)
                                .then(upToTopBarModifier)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                                .tvFocusable(
                                    shape = CircleShape,
                                    scaleOnFocus = 1.08f,
                                    enabled = hasNext,
                                    onClick = {
                                        osdInteractionTick++
                                        if (hasNext) {
                                            playEpisodeAt(currentPlaylistIndex + 1)
                                        }
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Siguiente episodio",
                                tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(if (isCompactPhone) 21.dp else 26.dp)
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // 2B. RECUADRO FLOTANTE DE SIGUIENTE EPISODIO (INFERIOR DERECHA SOBRE CONTROLES/STATUS)
        // ==========================================
        val nextCardRightPad = when {
            isCompactPhone -> 14.dp
            isLandscapePhone -> 22.dp
            else -> 30.dp
        }
        val nextCardRestingBottom = when {
            isLandscapePhone -> 10.dp
            isCompactPhone -> 14.dp
            else -> 20.dp
        }
        val osdBottomClearance = when {
            isLandscapePhone -> 124.dp
            isCompactPhone -> 144.dp
            else -> 160.dp
        }
        val nextCardBottomPadding by animateDpAsState(
            targetValue = if (isOsdVisible) osdBottomClearance else nextCardRestingBottom,
            label = "nextEpisodeCardBottomPadding"
        )

        val configuredCountdownSec = nextEpisodeCountdownSeconds.coerceIn(5, 60)
        val remainingToEndMs = (state.durationMs - state.currentPositionMs).coerceAtLeast(0L)
        val countdownThresholdMs = configuredCountdownSec * 1000L
        val showNextEpisodeCard = autoPlayNextEpisode &&
            nextEpisode != null &&
            state.error == null &&
            !state.isEnded &&
            state.durationMs > 5_000L &&
            state.currentPositionMs >= 1_000L &&
            remainingToEndMs <= countdownThresholdMs
        val countdownSecondsLeft = ((remainingToEndMs + 999L) / 1000L)
            .toInt()
            .coerceIn(0, configuredCountdownSec)
        val countdownFraction = if (countdownThresholdMs > 0L) {
            (remainingToEndMs.toFloat() / countdownThresholdMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

        AnimatedVisibility(
            visible = showNextEpisodeCard,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(end = nextCardRightPad, bottom = nextCardBottomPadding)
        ) {
            val ep = nextEpisode
            if (ep != null) {
                NextEpisodeCountdownCard(
                    episode = ep,
                    thumbnailUrl = apiClient.getImageUrl(
                        serverUrl = serverUrl,
                        itemId = ep.id,
                        tag = ep.imageTags?.get("Primary"),
                        imageType = "Primary",
                        maxWidth = 400
                    ),
                    countdownSeconds = countdownSecondsLeft,
                    countdownFraction = countdownFraction,
                    brandAccentColor = brandAccentColor,
                    isCompactPhone = isCompactPhone,
                    onPlayNow = { playEpisodeAt(currentPlaylistIndex + 1) }
                )
            }
        }

        // ==========================================
        // DIÁLOGO 1: CAMBIO DE RESOLUCIÓN / CALIDAD
        // ==========================================
        if (showQualityDialog) {
            AlertDialog(
                onDismissRequest = { showQualityDialog = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = Color(0xFF1E293B),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.HighQuality, contentDescription = null, tint = brandAccentColor)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Resolución de Video", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = dialogMaxListHeight)
                            .verticalScroll(rememberScrollState())
                    ) {
                        qualityPresets.forEach { preset ->
                            val isSelected = state.selectedResolutionLabel == preset.label
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .tvFocusable(
                                        shape = RoundedCornerShape(8.dp),
                                        scaleOnFocus = 1.02f,
                                        focusedBorderColor = brandAccentColor,
                                        onClick = {
                                            playerBackend.setResolution(preset.maxHeight, preset.label)
                                            showQualityDialog = false
                                        }
                                    )
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = brandAccentColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) brandAccentColor else Color.White
                                    )
                                    Text(
                                        text = preset.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showQualityDialog = false }) {
                        Text("Cerrar", color = brandAccentColor)
                    }
                }
            )
        }

        // ==========================================
        // DIÁLOGO 2: SELECCIÓN DE IDIOMA / PISTA DE AUDIO
        // ==========================================
        if (showAudioDialog) {
            AlertDialog(
                onDismissRequest = { showAudioDialog = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = Color(0xFF1E293B),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Audiotrack, contentDescription = null, tint = brandAccentColor)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Idioma y Pistas de Audio", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    if (state.audioTracks.isEmpty()) {
                        Text(
                            text = "No se detectaron pistas adicionales de audio para este contenido.",
                            color = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = dialogMaxListHeight)
                                .verticalScroll(rememberScrollState())
                        ) {
                            state.audioTracks.forEach { track ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .tvFocusable(
                                            shape = RoundedCornerShape(8.dp),
                                            scaleOnFocus = 1.02f,
                                            focusedBorderColor = brandAccentColor,
                                            onClick = {
                                                playerBackend.setAudioTrack(track.index)
                                                showAudioDialog = false
                                            }
                                        )
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = track.isSelected,
                                        onClick = null,
                                        colors = RadioButtonDefaults.colors(selectedColor = brandAccentColor)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = track.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (track.isSelected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (track.isSelected) brandAccentColor else Color.White
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAudioDialog = false }) {
                        Text("Cerrar", color = brandAccentColor)
                    }
                }
            )
        }

        // ==========================================
        // DIÁLOGO 3: SELECCIÓN DE SUBTÍTULOS
        // ==========================================
        if (showSubtitleDialog) {
            AlertDialog(
                onDismissRequest = { showSubtitleDialog = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = Color(0xFF1E293B),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ClosedCaption, contentDescription = null, tint = brandAccentColor)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Subtítulos", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = dialogMaxListHeight)
                            .verticalScroll(rememberScrollState())
                    ) {
                        val noneSelected = state.subtitleTracks.none { it.isSelected }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .tvFocusable(
                                    shape = RoundedCornerShape(8.dp),
                                    scaleOnFocus = 1.02f,
                                    focusedBorderColor = brandAccentColor,
                                    onClick = {
                                        playerBackend.setSubtitleTrack(null)
                                        showSubtitleDialog = false
                                    }
                                )
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = noneSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = brandAccentColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Desactivados",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (noneSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (noneSelected) brandAccentColor else Color.White
                            )
                        }

                        state.subtitleTracks.forEach { track ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .tvFocusable(
                                        shape = RoundedCornerShape(8.dp),
                                        scaleOnFocus = 1.02f,
                                        focusedBorderColor = brandAccentColor,
                                        onClick = {
                                            playerBackend.setSubtitleTrack(track.index)
                                            showSubtitleDialog = false
                                        }
                                    )
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = track.isSelected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = brandAccentColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = track.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (track.isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (track.isSelected) brandAccentColor else Color.White
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSubtitleDialog = false }) {
                        Text("Cerrar", color = brandAccentColor)
                    }
                }
            )
        }

        // ==========================================
        // DIÁLOGO 4: INFORMACIÓN DE TRANSMISIÓN (NERD STATS)
        // ==========================================
        if (showInfoDialog) {
            AlertDialog(
                onDismissRequest = { showInfoDialog = false },
                shape = RoundedCornerShape(18.dp),
                containerColor = Color(0xFF1E293B),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = brandAccentColor)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Información de Transmisión", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = dialogMaxListHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InfoRowItem(label = "Título", value = currentItem.name)
                        if (currentItem.seriesName != null) {
                            InfoRowItem(label = "Serie", value = currentItem.seriesName!!)
                            InfoRowItem(
                                label = "Episodio",
                                value = "T${currentItem.parentIndexNumber ?: 1}:E${currentItem.indexNumber ?: 1}"
                            )
                        }

                        val resolutionStr = if (state.videoWidth > 0 && state.videoHeight > 0) {
                            "${state.videoWidth} x ${state.videoHeight}" +
                                    (if (state.videoFrameRate > 0) " @ ${String.format("%.1f", state.videoFrameRate)} fps" else "")
                        } else "Detectando..."
                        InfoRowItem(label = "Resolución Actual", value = resolutionStr)

                        InfoRowItem(label = "Perfil de Calidad", value = state.selectedResolutionLabel)

                        val videoCodecStr = state.videoMimeType?.substringAfter("video/")?.uppercase() ?: "Direct Play / H.264"
                        InfoRowItem(label = "Códec de Video", value = videoCodecStr)

                        val audioCodecStr = (state.audioMimeType?.substringAfter("audio/")?.uppercase() ?: "Estándar") +
                                (if (state.audioChannels > 0) " (${state.audioChannels} canales)" else "")
                        InfoRowItem(label = "Códec de Audio", value = audioCodecStr)

                        val bitrateStr = if (state.videoBitrate > 0) {
                            "${String.format("%.1f", state.videoBitrate / 1_000_000f)} Mbps"
                        } else "Flujo Adaptativo"
                        InfoRowItem(label = "Tasa de Bits", value = bitrateStr)

                        val transmissionTypeStr = if (playbackManager.isUsingDirectPath) {
                            "Transmisión Directa (Direct Play)"
                        } else {
                            "Servidor Jellyfin (HLS / Transcodificado)"
                        }
                        InfoRowItem(label = "Modo de Transmisión", value = transmissionTypeStr)

                        InfoRowItem(
                            label = "Almacenamiento en Búfer",
                            value = "${formatTime(state.bufferedPositionMs)} / ${formatTime(state.durationMs)}"
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showInfoDialog = false }) {
                        Text("Aceptar", color = brandAccentColor)
                    }
                }
            )
        }

        // ==========================================
        // DIÁLOGO 5: ERROR DE REPRODUCCIÓN CON OPCIONES DE SOLUCIÓN
        // ==========================================
        state.error?.let { playbackError ->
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
                        text = "Problema al reproducir",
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
                            .heightIn(max = dialogMaxListHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = playbackError.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center
                        )

                        if (!playbackError.technicalDetails.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = playbackError.technicalDetails,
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
                            text = "Opciones para solucionarlo:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = brandAccentColor,
                            modifier = Modifier.align(Alignment.Start)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Opción 1: Reintentar reproducción
                        val retryBtnSource = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                playerBackend.clearError()
                                playbackManager.retryPlayback(forceToggleSource = false)
                            },
                            interactionSource = retryBtnSource,
                            colors = ButtonDefaults.buttonColors(containerColor = brandAccentColor),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusBorder(
                                    interactionSource = retryBtnSource,
                                    shape = RoundedCornerShape(10.dp),
                                    scaleOnFocus = 1.02f,
                                    focusedBorderColor = Color.White
                                )
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reintentar reproducción")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Opción 2: Cambiar método de transmisión (Alternar directo / servidor Jellyfin)
                        val toggleSrcSource = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = {
                                playerBackend.clearError()
                                playbackManager.retryPlayback(forceToggleSource = true)
                            },
                            interactionSource = toggleSrcSource,
                            border = BorderStroke(1.dp, brandAccentColor.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusBorder(
                                    interactionSource = toggleSrcSource,
                                    shape = RoundedCornerShape(10.dp),
                                    scaleOnFocus = 1.02f,
                                    focusedBorderColor = brandAccentColor
                                )
                        ) {
                            Icon(
                                Icons.Default.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = brandAccentColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (playbackManager.isUsingDirectPath) "Cambiar a transcodificación HLS (compatible fuera de casa)" else "Cambiar a transmisión directa",
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Opción 3: Cambiar pista de audio (si hay más de 1 pista disponible)
                        if (state.audioTracks.size > 1) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val changeAudioErrSource = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = {
                                    showAudioDialog = true
                                },
                                interactionSource = changeAudioErrSource,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusBorder(
                                        interactionSource = changeAudioErrSource,
                                        shape = RoundedCornerShape(10.dp),
                                        scaleOnFocus = 1.02f,
                                        focusedBorderColor = brandAccentColor
                                    )
                            ) {
                                Icon(Icons.Default.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cambiar pista de audio", color = Color.White)
                            }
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Salir al menú", color = Color.White.copy(alpha = 0.75f))
                    }
                }
            )
        }
    }
}

@Composable
private fun PlayerOsdActionButton(
    icon: ImageVector,
    contentDescription: String,
    buttonSize: Dp,
    iconSize: Dp,
    isActive: Boolean = false,
    activeColor: Color = Color.White,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (isActive) activeColor.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (isActive) activeColor else Color.White.copy(alpha = 0.15f)),
        modifier = Modifier
            .size(buttonSize)
            .tvFocusable(
                shape = CircleShape,
                scaleOnFocus = 1.08f,
                onClick = onClick
            )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) activeColor else Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun InfoRowItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.65f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

/**
 * Barra de progreso interactiva y estilizada tipo streaming moderno
 * (con búfer precargado, gradiente según el tema y thumb luminoso reactivo).
 */
@Composable
private fun ModernVideoProgressBar(
    currentPositionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    brandAccentColor: Color,
    isDragging: Boolean,
    onSeekStarted: () -> Unit,
    onSeekProgress: (Float) -> Unit,
    onSeekFinished: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val duration = durationMs.coerceAtLeast(1L)
    val playedRatio = (currentPositionMs.toFloat() / duration).coerceIn(0f, 1f)
    val bufferRatio = (bufferedPositionMs.toFloat() / duration).coerceIn(0f, 1f)

    val latestOnSeekStarted by rememberUpdatedState(onSeekStarted)
    val latestOnSeekProgress by rememberUpdatedState(onSeekProgress)
    val latestOnSeekFinished by rememberUpdatedState(onSeekFinished)

    val trackHeight = if (isDragging) 7.dp else 5.dp
    val thumbRadius = if (isDragging) 9.dp else 7.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(duration) {
                detectTapGestures(
                    onTap = { offset ->
                        val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        latestOnSeekStarted()
                        latestOnSeekProgress(ratio)
                        latestOnSeekFinished(ratio)
                    }
                )
            }
            .pointerInput(duration) {
                var dragRatio = playedRatio
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        latestOnSeekStarted()
                        dragRatio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        latestOnSeekProgress(dragRatio)
                    },
                    onDragEnd = {
                        latestOnSeekFinished(dragRatio)
                    },
                    onDragCancel = {
                        latestOnSeekFinished(dragRatio)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragRatio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        latestOnSeekProgress(dragRatio)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current

        // 1. Pista de fondo base (translúcida con bordes redondeados)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(trackHeight / 2))
                .background(Color.White.copy(alpha = 0.20f))
        )

        // 2. Barra de búfer (contenido precargado en memoria)
        Box(
            modifier = Modifier
                .fillMaxWidth(bufferRatio)
                .height(trackHeight)
                .clip(RoundedCornerShape(trackHeight / 2))
                .background(Color.White.copy(alpha = 0.40f))
        )

        // 3. Barra de progreso reproducido (gradiente con el color distintivo del tema)
        Box(
            modifier = Modifier
                .fillMaxWidth(playedRatio)
                .height(trackHeight)
                .clip(RoundedCornerShape(trackHeight / 2))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            brandAccentColor.copy(alpha = 0.70f),
                            brandAccentColor
                        )
                    )
                )
        )

        // 4. Indicador deslizador (Thumb) circular luminoso
        val thumbOffsetDp = with(density) {
            val offsetPx = (totalWidthPx * playedRatio) - thumbRadius.toPx()
            offsetPx.coerceIn(0f, (totalWidthPx - (thumbRadius * 2).toPx()).coerceAtLeast(0f)).toDp()
        }

        Box(
            modifier = Modifier
                .padding(start = thumbOffsetDp)
                .size(thumbRadius * 2)
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = brandAccentColor,
                    spotColor = brandAccentColor
                )
                .clip(CircleShape)
                .background(Color.White)
                .border(2.dp, brandAccentColor, CircleShape)
        )
    }
}

@Composable
private fun NextEpisodeCountdownCard(
    episode: JellyfinItem,
    thumbnailUrl: String,
    countdownSeconds: Int,
    countdownFraction: Float,
    brandAccentColor: Color,
    isCompactPhone: Boolean,
    onPlayNow: () -> Unit
) {
    val cardWidth = if (isCompactPhone) 280.dp else 348.dp
    val thumbWidth = if (isCompactPhone) 94.dp else 116.dp
    val thumbHeight = if (isCompactPhone) 54.dp else 66.dp

    val episodeNumberLabel = when {
        episode.parentIndexNumber != null && episode.indexNumber != null ->
            "T${episode.parentIndexNumber} • Episodio ${episode.indexNumber}"
        episode.indexNumber != null ->
            "Episodio ${episode.indexNumber}"
        else ->
            "Siguiente capítulo"
    }

    val cardInteraction = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xEB10141E),
        border = BorderStroke(1.2.dp, brandAccentColor.copy(alpha = 0.78f)),
        shadowElevation = 14.dp,
        modifier = Modifier
            .width(cardWidth)
            .tvFocusable(
                interactionSource = cardInteraction,
                shape = RoundedCornerShape(14.dp),
                scaleOnFocus = 1.03f,
                focusedBorderColor = Color.White,
                onClick = onPlayNow
            )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Marca de agua numérica con la cuenta regresiva hacia atrás
            Text(
                text = countdownSeconds.toString(),
                fontSize = if (isCompactPhone) 54.sp else 66.sp,
                fontWeight = FontWeight.Black,
                color = Color.White.copy(alpha = 0.14f),
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Miniatura del siguiente capítulo
                    Box(
                        modifier = Modifier
                            .size(width = thumbWidth, height = thumbHeight)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    ) {
                        AsyncImage(
                            model = thumbnailUrl,
                            contentDescription = episode.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SIGUIENTE • ${countdownSeconds}s",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp
                            ),
                            color = brandAccentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = episodeNumberLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (isCompactPhone) 11.sp else 12.sp
                            ),
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = episode.name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompactPhone) 13.sp else 14.sp,
                                lineHeight = if (isCompactPhone) 16.sp else 18.sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Barra fina inferior indicando el avance de la cuenta regresiva
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(countdownFraction)
                            .height(3.dp)
                            .background(brandAccentColor)
                    )
                }
            }
        }
    }
}
