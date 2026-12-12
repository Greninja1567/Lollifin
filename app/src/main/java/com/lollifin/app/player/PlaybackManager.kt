package com.lollifin.app.player

import androidx.media3.common.MimeTypes
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.data.model.PlaybackProgressRequest
import com.lollifin.app.data.preferences.AudioOutputProfile
import com.lollifin.app.util.NetworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class StreamMode {
    DIRECT,
    HLS_TRANSCODE
}

class PlaybackManager(
    val player: PlayerBackend,
    private val apiClient: JellyfinApiClient,
    private val serverUrl: String,
    private val token: String,
    private val item: JellyfinItem,
    private val userId: String? = null,
    private val audioOutputProfile: AudioOutputProfile = AudioOutputProfile.STEREO
) {
    private val playSessionId = UUID.randomUUID().toString()
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private var progressReportingJob: Job? = null
    private var errorMonitoringJob: Job? = null

    var isUsingDirectPath: Boolean = false
        private set

    var currentStreamMode: StreamMode = StreamMode.DIRECT
        private set

    private var hasAttemptedTranscodeFallback: Boolean = false

    private var lastStartPositionMs: Long = 0L
    private var lastAudioStreamIndex: Int? = null
    private var lastSubtitleStreamIndex: Int? = null
    private var lastAudioLanguage: String? = null
    private var lastSubtitleLanguage: String? = null
    private var lastIsSubtitleDisabled: Boolean = false

    fun startPlayback(
        startPositionMs: Long = 0L,
        audioStreamIndex: Int? = null,
        subtitleStreamIndex: Int? = null,
        audioLanguage: String? = null,
        subtitleLanguage: String? = null,
        isSubtitleDisabled: Boolean = false
    ) {
        lastStartPositionMs = startPositionMs
        lastAudioStreamIndex = audioStreamIndex
        lastSubtitleStreamIndex = subtitleStreamIndex
        lastAudioLanguage = audioLanguage
        lastSubtitleLanguage = subtitleLanguage
        lastIsSubtitleDisabled = isSubtitleDisabled
        hasAttemptedTranscodeFallback = false
        player.resetForNewPlayback(startPositionMs)

        executePlayback(
            startPositionMs = startPositionMs,
            audioStreamIndex = audioStreamIndex,
            subtitleStreamIndex = subtitleStreamIndex,
            audioLanguage = audioLanguage,
            subtitleLanguage = subtitleLanguage,
            isSubtitleDisabled = isSubtitleDisabled,
            mode = StreamMode.DIRECT
        )
    }

    fun retryPlayback(forceToggleSource: Boolean = false) {
        val targetMode = if (forceToggleSource) {
            if (currentStreamMode == StreamMode.DIRECT) StreamMode.HLS_TRANSCODE else StreamMode.DIRECT
        } else {
            currentStreamMode
        }
        val resumePos = player.state.value.currentPositionMs.takeIf { it > 0 } ?: lastStartPositionMs
        executePlayback(
            startPositionMs = resumePos,
            audioStreamIndex = lastAudioStreamIndex,
            subtitleStreamIndex = lastSubtitleStreamIndex,
            audioLanguage = lastAudioLanguage,
            subtitleLanguage = lastSubtitleLanguage,
            isSubtitleDisabled = lastIsSubtitleDisabled,
            mode = targetMode
        )
    }

    private fun executePlayback(
        startPositionMs: Long,
        audioStreamIndex: Int?,
        subtitleStreamIndex: Int?,
        audioLanguage: String?,
        subtitleLanguage: String?,
        isSubtitleDisabled: Boolean,
        mode: StreamMode
    ) {
        currentStreamMode = mode
        scope.launch {
            val isChannel = item.type == "LiveTvChannel" || item.type == "TvChannel" || item.channelNumber != null
            val isServerRemote = !NetworkUtils.isLocalOrPrivateAddress(serverUrl)

            var streamUrl: String
            var mimeType: String? = null
            var usedDirect = false

            // Evitar ida y vuelta extra de red en reproducción directa si el item ya trae sus MediaSources
            val needsPlaybackInfo = isChannel || mode == StreamMode.HLS_TRANSCODE || item.mediaSources.isNullOrEmpty()
            val pbInfo = if (needsPlaybackInfo && !userId.isNullOrEmpty()) {
                apiClient.getPlaybackInfo(serverUrl, token, userId, item.id).getOrNull()
            } else null
            val mediaSource = pbInfo?.mediaSources?.firstOrNull() ?: item.mediaSources?.firstOrNull()
            val directPath = mediaSource?.path

            if (isChannel) {
                // TV en Vivo: SIEMPRE usar HLS (live.m3u8 o transcodingUrl) para funcionar dentro y fuera de casa
                val serverLiveUrl = when {
                    !mediaSource?.transcodingUrl.isNullOrEmpty() -> {
                        val tUrl = mediaSource!!.transcodingUrl!!
                        val full = if (tUrl.startsWith("http://", true) || tUrl.startsWith("https://", true)) tUrl else "${serverUrl.trimEnd('/')}$tUrl"
                        appendAuth(full, token)
                    }
                    !mediaSource?.directStreamUrl.isNullOrEmpty() -> {
                        val dUrl = mediaSource!!.directStreamUrl!!
                        val full = if (dUrl.startsWith("http://", true) || dUrl.startsWith("https://", true)) dUrl else "${serverUrl.trimEnd('/')}$dUrl"
                        appendAuth(full, token)
                    }
                    else -> {
                        apiClient.getLiveTvStreamUrl(serverUrl, item.id, mediaSource?.id, token)
                    }
                }

                val isDirectPathHttp = !directPath.isNullOrEmpty() && (directPath.startsWith("http://", true) || directPath.startsWith("https://", true))
                val isDirectPathLocal = NetworkUtils.isLocalOrPrivateAddress(directPath)

                // Si estamos en red local y hay path directo no local, se puede usar; de lo contrario siempre el servidor
                streamUrl = if (!isServerRemote && isDirectPathHttp && !isDirectPathLocal) {
                    usedDirect = true
                    directPath!!
                } else {
                    serverLiveUrl
                }
                mimeType = MimeTypes.APPLICATION_M3U8
            } else if (mode == StreamMode.HLS_TRANSCODE) {
                // Modo HLS Transcodificado: Jellyfin empaqueta y transcodifica (H.264 / AAC) en pequeños paquetes HLS
                // Bypasea limitaciones de subida, proxies inversos (Cloudflare) y códecs incompatibles (10-bit HEVC, anime)
                val transcodeUrl = when {
                    !mediaSource?.transcodingUrl.isNullOrEmpty() -> {
                        val tUrl = mediaSource!!.transcodingUrl!!
                        val full = if (tUrl.startsWith("http://", true) || tUrl.startsWith("https://", true)) tUrl else "${serverUrl.trimEnd('/')}$tUrl"
                        appendAuth(full, token)
                    }
                    else -> {
                        apiClient.getHlsMasterUrl(
                            serverUrl = serverUrl,
                            itemId = item.id,
                            mediaSourceId = mediaSource?.id,
                            token = token,
                            audioStreamIndex = audioStreamIndex,
                            subtitleStreamIndex = subtitleStreamIndex,
                            maxBitrate = if (isServerRemote) 6_000_000L else 15_000_000L,
                            maxAudioChannels = audioOutputProfile.maxChannels,
                            enableSurroundCodecs = audioOutputProfile.maxChannels > 2
                        )
                    }
                }
                streamUrl = transcodeUrl
                mimeType = MimeTypes.APPLICATION_M3U8
                usedDirect = false
            } else {
                // Modo Directo: static=true o directPath público
                val isDirectHttp = !directPath.isNullOrEmpty() && (directPath.startsWith("http://", true) || directPath.startsWith("https://", true))
                val isDirectLocal = NetworkUtils.isLocalOrPrivateAddress(directPath)

                if (isDirectHttp && (!isServerRemote || !isDirectLocal)) {
                    streamUrl = directPath!!
                    usedDirect = true
                } else {
                    streamUrl = apiClient.getStreamUrl(
                        serverUrl = serverUrl,
                        itemId = item.id,
                        mediaSourceId = mediaSource?.id,
                        token = token,
                        audioStreamIndex = audioStreamIndex,
                        subtitleStreamIndex = subtitleStreamIndex,
                        static = true
                    )
                    usedDirect = true
                }

                if (streamUrl.contains(".m3u8", ignoreCase = true) || mediaSource?.container.equals("m3u8", ignoreCase = true)) {
                    mimeType = MimeTypes.APPLICATION_M3U8
                }
            }

            isUsingDirectPath = usedDirect

            withContext(Dispatchers.Main) {
                player.prepare(
                    streamUrl = streamUrl,
                    startPositionMs = startPositionMs,
                    preferredAudioIndex = audioStreamIndex,
                    preferredAudioLanguage = audioLanguage,
                    preferredSubtitleIndex = subtitleStreamIndex,
                    preferredSubtitleLanguage = subtitleLanguage,
                    isSubtitleDisabled = isSubtitleDisabled,
                    mimeType = mimeType,
                    authToken = token
                )
            }
            startProgressReporting()
            startErrorMonitoring()
        }
    }

    private fun startErrorMonitoring() {
        errorMonitoringJob?.cancel()
        errorMonitoringJob = scope.launch {
            player.state.collect { state ->
                val err = state.error
                // Si falla en modo DIRECTO (ej: 10-bit HEVC, ancho de banda saturado fuera de casa, proxy timeout),
                // realizar fallback automático a transcodificación HLS universal
                if (err != null && currentStreamMode == StreamMode.DIRECT && !hasAttemptedTranscodeFallback) {
                    hasAttemptedTranscodeFallback = true
                    player.clearError()
                    val resumePos = player.state.value.currentPositionMs.takeIf { it > 0 } ?: lastStartPositionMs
                    executePlayback(
                        startPositionMs = resumePos,
                        audioStreamIndex = lastAudioStreamIndex,
                        subtitleStreamIndex = lastSubtitleStreamIndex,
                        audioLanguage = lastAudioLanguage,
                        subtitleLanguage = lastSubtitleLanguage,
                        isSubtitleDisabled = lastIsSubtitleDisabled,
                        mode = StreamMode.HLS_TRANSCODE
                    )
                }
            }
        }
    }

    private fun startProgressReporting() {
        progressReportingJob?.cancel()
        progressReportingJob = scope.launch {
            while (isActive) {
                delay(10_000) // Reporte cada 10 segundos
                val state = player.state.value
                val positionTicks = state.currentPositionMs * 10_000L

                val request = PlaybackProgressRequest(
                    itemId = item.id,
                    playSessionId = playSessionId,
                    mediaSourceId = item.mediaSources?.firstOrNull()?.id,
                    positionTicks = positionTicks,
                    isPaused = !state.isPlaying
                )
                apiClient.reportPlaybackProgress(serverUrl, token, request)
            }
        }
    }

    fun stopPlayback(releasePlayer: Boolean = true) {
        progressReportingJob?.cancel()
        errorMonitoringJob?.cancel()
        val state = player.state.value
        val positionTicks = state.currentPositionMs * 10_000L

        scope.launch {
            val request = PlaybackProgressRequest(
                itemId = item.id,
                playSessionId = playSessionId,
                mediaSourceId = item.mediaSources?.firstOrNull()?.id,
                positionTicks = positionTicks,
                isPaused = true
            )
            apiClient.reportPlaybackStopped(serverUrl, token, request)
        }

        if (releasePlayer) {
            player.release()
        }
    }

    private fun appendAuth(url: String, token: String): String {
        val sep = if (url.contains("?")) "&" else "?"
        var res = url
        if (!res.contains("api_key=")) res += "${sep}api_key=$token"
        if (!res.contains("X-Emby-Token=")) res += "&X-Emby-Token=$token"
        return res
    }
}

