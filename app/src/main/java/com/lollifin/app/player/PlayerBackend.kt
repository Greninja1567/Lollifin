package com.lollifin.app.player

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.lollifin.app.data.network.AppNetworkClient
import com.lollifin.app.data.preferences.AudioEnhancementMode
import com.lollifin.app.data.preferences.AudioOutputProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayerTrackInfo(
    val id: String,
    val index: Int,
    val name: String,
    val language: String?,
    val isSelected: Boolean
)

data class PlayerPlaybackError(
    val errorCode: Int? = null,
    val message: String,
    val technicalDetails: String? = null
)

data class PlayerPlaybackState(
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val audioTracks: List<PlayerTrackInfo> = emptyList(),
    val subtitleTracks: List<PlayerTrackInfo> = emptyList(),
    val error: PlayerPlaybackError? = null,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val videoFrameRate: Float = 0f,
    val videoBitrate: Int = 0,
    val videoMimeType: String? = null,
    val audioMimeType: String? = null,
    val audioChannels: Int = 0,
    val audioSampleRate: Int = 0,
    val selectedResolutionLabel: String = "Automática (Original)"
)

interface PlayerBackend {
    val state: StateFlow<PlayerPlaybackState>
    fun setAuthToken(token: String?, isLiveStream: Boolean = false)
    fun prepare(
        streamUrl: String,
        startPositionMs: Long = 0L,
        preferredAudioIndex: Int? = null,
        preferredAudioLanguage: String? = null,
        preferredSubtitleIndex: Int? = null,
        preferredSubtitleLanguage: String? = null,
        isSubtitleDisabled: Boolean = false,
        mimeType: String? = null,
        authToken: String? = null,
        isLiveStream: Boolean = false
    )
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun setAudioTrack(trackIndex: Int)
    fun setSubtitleTrack(trackIndex: Int?) // null para desactivar
    fun setResolution(maxHeight: Int?, label: String = "Automática (Original)")
    fun configureAudioProfile(
        outputProfile: AudioOutputProfile,
        enhancementMode: AudioEnhancementMode,
        enablePassthrough: Boolean
    )
    fun clearError()
    fun stopImmediate()
    fun resetForNewPlayback(startPositionMs: Long = 0L)
    fun release()
}

@OptIn(UnstableApi::class)
class Media3PlayerBackend(context: Context) : PlayerBackend {

    private val trackSelector = DefaultTrackSelector(context)
    private val renderersFactory = DefaultRenderersFactory(context)
        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        .setEnableDecoderFallback(true)

    private val httpHeaders = mutableMapOf<String, String>()

    private val httpDataSourceFactory = OkHttpDataSource.Factory(AppNetworkClient.streamOkHttpClient)
        .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36 Lollifin/1.0")

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            12_000, // minBufferMs
            40_000, // maxBufferMs
            500,    // bufferForPlaybackMs: zapping y arranque casi instantáneo
            1_400   // bufferForPlaybackAfterRebufferMs
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    override fun setAuthToken(token: String?, isLiveStream: Boolean) {
        httpHeaders.clear()
        if (!token.isNullOrEmpty()) {
            val authVal = "MediaBrowser Client=\"Lollifin\", Device=\"Android\", DeviceId=\"lollifin-android-client\", Version=\"3.2.0\", Token=\"$token\""
            httpHeaders["Authorization"] = authVal
            httpHeaders["X-Emby-Authorization"] = authVal
            httpHeaders["X-Emby-Token"] = token
            httpHeaders["X-MediaBrowser-Token"] = token
        }
        if (isLiveStream) {
            httpHeaders["Cache-Control"] = "no-cache, no-store, must-revalidate"
            httpHeaders["Pragma"] = "no-cache"
        }
        httpDataSourceFactory.setDefaultRequestProperties(httpHeaders)
    }

    private val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context)
        .setDataSourceFactory(httpDataSourceFactory)

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context, renderersFactory)
        .setMediaSourceFactory(mediaSourceFactory)
        .setTrackSelector(trackSelector)
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .setSpatializationBehavior(C.SPATIALIZATION_BEHAVIOR_AUTO)
                .build(),
            true
        )
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .setSeekBackIncrementMs(10_000)
        .setSeekForwardIncrementMs(10_000)
        .build()

    private val audioEnhancementController = AudioEnhancementController()
    private var audioOutputProfile: AudioOutputProfile = AudioOutputProfile.STEREO
    private var audioEnhancementMode: AudioEnhancementMode = AudioEnhancementMode.OFF
    private var enableAudioPassthrough: Boolean = false

    private val _state = MutableStateFlow(PlayerPlaybackState())
    override val state: StateFlow<PlayerPlaybackState> = _state.asStateFlow()

    private var targetAudioIndex: Int? = null
    private var targetAudioLanguage: String? = null
    private var targetSubtitleIndex: Int? = null
    private var targetSubtitleLanguage: String? = null
    private var isSubtitleDisabledExplicitly: Boolean = false
    private var hasAppliedInitialTracks: Boolean = false
    private var isCurrentMediaLive: Boolean = false
    private var liveResyncAttempts: Int = 0

    private val mainHandler = Handler(exoPlayer.applicationLooper)
    private var isPositionPollingActive = false

    private val positionUpdateRunnable = object : Runnable {
        override fun run() {
            if (!isPositionPollingActive) return
            updatePositionState()
            if (exoPlayer.isPlaying || exoPlayer.playbackState == Player.STATE_BUFFERING) {
                mainHandler.postDelayed(this, 250L)
            } else {
                isPositionPollingActive = false
            }
        }
    }

    private fun startPositionPolling() {
        if (!isPositionPollingActive) {
            isPositionPollingActive = true
            mainHandler.removeCallbacks(positionUpdateRunnable)
            mainHandler.post(positionUpdateRunnable)
        }
    }

    private fun stopPositionPolling() {
        isPositionPollingActive = false
        mainHandler.removeCallbacks(positionUpdateRunnable)
    }

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateState()
                if (isPlaying) {
                    startPositionPolling()
                } else {
                    stopPositionPolling()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    liveResyncAttempts = 0
                } else if (
                    playbackState == Player.STATE_ENDED &&
                    isCurrentMediaLive &&
                    exoPlayer.playWhenReady &&
                    liveResyncAttempts < 2
                ) {
                    liveResyncAttempts++
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    return
                }
                updateState()
                if (exoPlayer.isPlaying || playbackState == Player.STATE_BUFFERING) {
                    startPositionPolling()
                } else {
                    stopPositionPolling()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                updateState()
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                applyCurrentAudioEnhancements(audioSessionId)
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (!hasAppliedInitialTracks) {
                    hasAppliedInitialTracks = true
                    applyInitialTrackSelection(tracks)
                }
                updateTracks(tracks)
                applyCurrentAudioEnhancements(exoPlayer.audioSessionId)
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                if (
                    isCurrentMediaLive &&
                    error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW &&
                    liveResyncAttempts < 3
                ) {
                    liveResyncAttempts++
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                    return
                }

                var httpCode: Int? = null
                var currentCause: Throwable? = error.cause
                while (currentCause != null) {
                    if (currentCause is androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException) {
                        httpCode = currentCause.responseCode
                        break
                    }
                    currentCause = currentCause.cause
                }

                val errorMsg = when {
                    httpCode == 401 ->
                        "Error 401 (No autorizado): El servidor Jellyfin o la fuente remota denegó el acceso. Verifica en los ajustes de Jellyfin que tu usuario tenga activado 'Permitir acceso remoto'."
                    httpCode == 403 ->
                        "Error 403 (Acceso prohibido): Tu usuario no tiene permisos para reproducir este contenido de forma remota o el proveedor IPTV bloqueó la IP externa."
                    httpCode == 404 ->
                        "Error 404: El archivo o flujo no está disponible en la dirección solicitada."
                    error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                        "No se pudo conectar a la fuente del video (tiempo de espera agotado o error de red)."
                    error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                    error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                        "Error de respuesta del servidor (HTTP ${httpCode ?: "desconocido"})."
                    error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                    error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_DECODING_FAILED ->
                        "Error de decodificación: el dispositivo no puede procesar el formato o códec de este video/audio."
                    error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                    error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ->
                        "El formato del contenedor multimedia no es compatible o está dañado."
                    else -> error.localizedMessage ?: "Ocurrió un error inesperado durante la reproducción."
                }
                stopPositionPolling()
                val causeMsg = error.cause?.localizedMessage ?: error.message
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    error = PlayerPlaybackError(
                        errorCode = error.errorCode,
                        message = errorMsg,
                        technicalDetails = causeMsg
                    )
                )
            }
        })
    }

    override fun prepare(
        streamUrl: String,
        startPositionMs: Long,
        preferredAudioIndex: Int?,
        preferredAudioLanguage: String?,
        preferredSubtitleIndex: Int?,
        preferredSubtitleLanguage: String?,
        isSubtitleDisabled: Boolean,
        mimeType: String?,
        authToken: String?,
        isLiveStream: Boolean
    ) {
        isCurrentMediaLive = isLiveStream
        liveResyncAttempts = 0
        if (!authToken.isNullOrEmpty() || isLiveStream) {
            setAuthToken(authToken, isLiveStream = isLiveStream)
        }
        targetAudioIndex = preferredAudioIndex
        targetAudioLanguage = preferredAudioLanguage
        targetSubtitleIndex = preferredSubtitleIndex
        targetSubtitleLanguage = preferredSubtitleLanguage
        isSubtitleDisabledExplicitly = isSubtitleDisabled
        hasAppliedInitialTracks = false
        val effectiveStartMs = if (isLiveStream) C.TIME_UNSET else startPositionMs
        resetForNewPlayback(if (effectiveStartMs == C.TIME_UNSET) 0L else effectiveStartMs)

        // Configuración inicial de selección de pistas
        var paramsBuilder = exoPlayer.trackSelectionParameters.buildUpon()
        if (!preferredAudioLanguage.isNullOrEmpty()) {
            paramsBuilder = paramsBuilder.setPreferredAudioLanguage(preferredAudioLanguage)
        }
        if (isSubtitleDisabled || (preferredSubtitleIndex == null && preferredSubtitleLanguage == null)) {
            paramsBuilder = paramsBuilder.setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, true)
        } else {
            paramsBuilder = paramsBuilder.setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, false)
            if (!preferredSubtitleLanguage.isNullOrEmpty()) {
                paramsBuilder = paramsBuilder.setPreferredTextLanguage(preferredSubtitleLanguage)
            }
        }
        exoPlayer.trackSelectionParameters = paramsBuilder.build()

        val mediaItemBuilder = MediaItem.Builder().setUri(streamUrl)
        val resolvedMimeType = when {
            !mimeType.isNullOrEmpty() -> mimeType
            streamUrl.contains(".m3u8", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
            else -> null
        }
        if (resolvedMimeType != null) {
            mediaItemBuilder.setMimeType(resolvedMimeType)
        }
        if (isLiveStream) {
            mediaItemBuilder.setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setTargetOffsetMs(2_500L)
                    .setMinOffsetMs(1_000L)
                    .setMaxOffsetMs(8_000L)
                    .build()
            )
        }
        val mediaItem = mediaItemBuilder.build()
        if (isLiveStream) {
            // C.TIME_UNSET obliga a Media3 a arrancar en el borde EN VIVO y no al inicio de segmentos viejos
            exoPlayer.setMediaItem(mediaItem, C.TIME_UNSET)
        } else {
            exoPlayer.setMediaItem(mediaItem, startPositionMs)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    private fun applyInitialTrackSelection(tracks: Tracks) {
        var paramsBuilder = exoPlayer.trackSelectionParameters.buildUpon()

        // 1. Pista de Audio (respetando idioma y canales preferidos según perfil Teatro en Casa / Estéreo)
        val targetLang = targetAudioLanguage
        val targetIdx = targetAudioIndex
        val preferMultichannel = audioOutputProfile.maxChannels >= 6
        for (group in tracks.groups) {
            if (group.type == androidx.media3.common.C.TRACK_TYPE_AUDIO) {
                var chosenIndex = -1
                if (!targetLang.isNullOrEmpty()) {
                    val wantLang = targetLang.lowercase()
                    val matchingIndices = (0 until group.length).filter { i ->
                        val fmtLang = group.getTrackFormat(i).language?.lowercase()
                        fmtLang != null && (fmtLang == wantLang || fmtLang.startsWith(wantLang) || wantLang.startsWith(fmtLang))
                    }
                    chosenIndex = if (matchingIndices.isNotEmpty()) {
                        if (preferMultichannel) {
                            matchingIndices.maxByOrNull { group.getTrackFormat(it).channelCount } ?: matchingIndices.first()
                        } else {
                            matchingIndices.firstOrNull { group.getTrackFormat(it).channelCount in 1..2 } ?: matchingIndices.first()
                        }
                    } else -1
                }
                if (chosenIndex == -1 && targetIdx != null && targetIdx in 0 until group.length) {
                    chosenIndex = targetIdx
                }
                if (chosenIndex == -1 && preferMultichannel && group.length > 1) {
                    val multiIdx = (0 until group.length)
                        .filter { group.getTrackFormat(it).channelCount >= 6 }
                        .maxByOrNull { group.getTrackFormat(it).channelCount }
                    if (multiIdx != null) chosenIndex = multiIdx
                }
                if (chosenIndex != -1) {
                    val override = TrackSelectionOverride(group.mediaTrackGroup, chosenIndex)
                    paramsBuilder = paramsBuilder.setOverrideForType(override)
                }
                break
            }
        }
        applyAudioParamsToBuilder(paramsBuilder)

        // 2. Pista de Subtítulos
        if (isSubtitleDisabledExplicitly || (targetSubtitleIndex == null && targetSubtitleLanguage == null)) {
            paramsBuilder = paramsBuilder.setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, true)
        } else {
            val subLang = targetSubtitleLanguage
            val subIdx = targetSubtitleIndex
            paramsBuilder = paramsBuilder.setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, false)
            for (group in tracks.groups) {
                if (group.type == androidx.media3.common.C.TRACK_TYPE_TEXT) {
                    var chosenSubIndex = -1
                    if (!subLang.isNullOrEmpty()) {
                        val wantLang = subLang.lowercase()
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            val fmtLang = fmt.language?.lowercase()
                            if (fmtLang != null && (fmtLang == wantLang || fmtLang.startsWith(wantLang) || wantLang.startsWith(fmtLang))) {
                                chosenSubIndex = i
                                break
                            }
                        }
                    }
                    if (chosenSubIndex == -1 && subIdx != null && subIdx in 0 until group.length) {
                        chosenSubIndex = subIdx
                    }
                    if (chosenSubIndex != -1) {
                        val override = TrackSelectionOverride(group.mediaTrackGroup, chosenSubIndex)
                        paramsBuilder = paramsBuilder.setOverrideForType(override)
                    }
                    break
                }
            }
        }

        exoPlayer.trackSelectionParameters = paramsBuilder.build()
    }

    override fun play() {
        exoPlayer.play()
    }

    override fun pause() {
        exoPlayer.pause()
    }

    override fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(clamped)
        _state.value = _state.value.copy(
            currentPositionMs = clamped,
            bufferedPositionMs = exoPlayer.bufferedPosition.coerceAtLeast(0L),
            isEnded = false
        )
    }

    override fun setAudioTrack(trackIndex: Int) {
        // Selección de pista de audio
        val tracks = exoPlayer.currentTracks
        for (group in tracks.groups) {
            if (group.type == androidx.media3.common.C.TRACK_TYPE_AUDIO) {
                if (trackIndex in 0 until group.length) {
                    val override = TrackSelectionOverride(group.mediaTrackGroup, trackIndex)
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setOverrideForType(override)
                        .build()
                    break
                }
            }
        }
    }

    override fun setSubtitleTrack(trackIndex: Int?) {
        if (trackIndex == null) {
            // Desactivar subtítulos
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, true)
                .build()
        } else {
            val tracks = exoPlayer.currentTracks
            for (group in tracks.groups) {
                if (group.type == androidx.media3.common.C.TRACK_TYPE_TEXT) {
                    if (trackIndex in 0 until group.length) {
                        val override = TrackSelectionOverride(group.mediaTrackGroup, trackIndex)
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(override)
                            .build()
                        break
                    }
                }
            }
        }
    }

    override fun setResolution(maxHeight: Int?, label: String) {
        if (maxHeight == null) {
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .clearVideoSizeConstraints()
                .build()
        } else {
            val maxWidth = when (maxHeight) {
                2160 -> 3840
                1440 -> 2560
                1080 -> 1920
                720 -> 1280
                480 -> 854
                360 -> 640
                else -> maxHeight * 16 / 9
            }
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .setMaxVideoSize(maxWidth, maxHeight)
                .build()
        }
        _state.value = _state.value.copy(selectedResolutionLabel = label)
    }

    override fun configureAudioProfile(
        outputProfile: AudioOutputProfile,
        enhancementMode: AudioEnhancementMode,
        enablePassthrough: Boolean
    ) {
        this.audioOutputProfile = outputProfile
        this.audioEnhancementMode = enhancementMode
        this.enableAudioPassthrough = enablePassthrough

        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        applyAudioParamsToBuilder(builder)
        exoPlayer.trackSelectionParameters = builder.build()
        applyCurrentAudioEnhancements(exoPlayer.audioSessionId)
    }

    private fun applyAudioParamsToBuilder(builder: TrackSelectionParameters.Builder) {
        val offloadMode = when {
            enableAudioPassthrough && audioOutputProfile.maxChannels >= 6 ->
                TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
            audioEnhancementMode != AudioEnhancementMode.OFF ->
                TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
            else ->
                TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
        }
        val offloadPrefs = TrackSelectionParameters.AudioOffloadPreferences.Builder()
            .setAudioOffloadMode(offloadMode)
            .build()
        builder
            .setMaxAudioChannelCount(audioOutputProfile.maxChannels)
            .setAudioOffloadPreferences(offloadPrefs)
    }

    private fun applyCurrentAudioEnhancements(sessionId: Int) {
        audioEnhancementController.apply(
            audioSessionId = sessionId,
            outputProfile = audioOutputProfile,
            enhancementMode = audioEnhancementMode,
            enablePassthrough = enableAudioPassthrough,
            audioMimeType = exoPlayer.audioFormat?.sampleMimeType
        )
    }

    override fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    override fun stopImmediate() {
        stopPositionPolling()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _state.value = _state.value.copy(
            isPlaying = false,
            isBuffering = true,
            isEnded = false,
            error = null
        )
    }

    override fun resetForNewPlayback(startPositionMs: Long) {
        stopPositionPolling()
        _state.value = _state.value.copy(
            isPlaying = false,
            isBuffering = true,
            isEnded = false,
            currentPositionMs = startPositionMs.coerceAtLeast(0L),
            durationMs = 0L,
            bufferedPositionMs = 0L,
            error = null
        )
    }

    private fun updatePositionState() {
        val dur = exoPlayer.duration
        _state.value = _state.value.copy(
            isPlaying = exoPlayer.isPlaying,
            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
            durationMs = if (dur > 0L) dur else _state.value.durationMs,
            bufferedPositionMs = exoPlayer.bufferedPosition.coerceAtLeast(0L),
            isBuffering = exoPlayer.playbackState == Player.STATE_BUFFERING,
            isEnded = exoPlayer.playbackState == Player.STATE_ENDED
        )
    }

    private fun updateState() {
        val vFormat = exoPlayer.videoFormat
        val aFormat = exoPlayer.audioFormat
        val dur = exoPlayer.duration

        _state.value = _state.value.copy(
            isPlaying = exoPlayer.isPlaying,
            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
            durationMs = if (dur > 0L) dur else _state.value.durationMs,
            bufferedPositionMs = exoPlayer.bufferedPosition.coerceAtLeast(0L),
            isBuffering = exoPlayer.playbackState == Player.STATE_BUFFERING,
            isEnded = exoPlayer.playbackState == Player.STATE_ENDED,
            videoWidth = if (vFormat != null && vFormat.width > 0) vFormat.width else _state.value.videoWidth,
            videoHeight = if (vFormat != null && vFormat.height > 0) vFormat.height else _state.value.videoHeight,
            videoFrameRate = if (vFormat != null && vFormat.frameRate > 0) vFormat.frameRate else _state.value.videoFrameRate,
            videoBitrate = if (vFormat != null && vFormat.bitrate > 0) vFormat.bitrate else _state.value.videoBitrate,
            videoMimeType = vFormat?.sampleMimeType ?: _state.value.videoMimeType,
            audioMimeType = aFormat?.sampleMimeType ?: _state.value.audioMimeType,
            audioChannels = if (aFormat != null && aFormat.channelCount > 0) aFormat.channelCount else _state.value.audioChannels,
            audioSampleRate = if (aFormat != null && aFormat.sampleRate > 0) aFormat.sampleRate else _state.value.audioSampleRate,
            error = if (exoPlayer.isPlaying) null else _state.value.error
        )
    }

    private fun updateTracks(tracks: Tracks) {
        val audioList = mutableListOf<PlayerTrackInfo>()
        val subtitleList = mutableListOf<PlayerTrackInfo>()

        var aIdx = 0
        var sIdx = 0

        for (group in tracks.groups) {
            when (group.type) {
                androidx.media3.common.C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        audioList.add(
                            PlayerTrackInfo(
                                id = format.id ?: "audio_$aIdx",
                                index = i,
                                name = format.label ?: format.language ?: "Audio ${aIdx + 1}",
                                language = format.language,
                                isSelected = group.isTrackSelected(i)
                            )
                        )
                        aIdx++
                    }
                }
                androidx.media3.common.C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        subtitleList.add(
                            PlayerTrackInfo(
                                id = format.id ?: "sub_$sIdx",
                                index = i,
                                name = format.label ?: format.language ?: "Subtítulo ${sIdx + 1}",
                                language = format.language,
                                isSelected = group.isTrackSelected(i)
                            )
                        )
                        sIdx++
                    }
                }
            }
        }

        _state.value = _state.value.copy(
            audioTracks = audioList,
            subtitleTracks = subtitleList
        )
    }

    override fun release() {
        stopPositionPolling()
        audioEnhancementController.release()
        exoPlayer.release()
    }
}

