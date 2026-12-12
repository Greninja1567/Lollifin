package com.lollifin.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "lollifin_preferences")

enum class LollifinThemeOption(val displayName: String) {
    NETFLIX("Netflix"),
    PRIME_VIDEO("Prime Video"),
    HBO_MAX("HBO Max"),
    APPLE_TV("Apple TV+"),
    WHOLPHIN_DARK("Wholphin"),
    MOONFINE_AMOLED("Moonfine AMOLED"),
    MATERIAL_YOU("Material You"),
    SUNSET_VIBE("Sunset Vibe")
}

enum class PlayerEngineOption {
    AUTO,
    MPV,
    MEDIA3
}

enum class CarouselStyleOption(val displayName: String, val subtitle: String) {
    HERO_CINEMATIC("Hero Cinemático (Netflix / HBO)", "Pantalla completa inmersiva con degradados profundos y tipografía cinematográfica."),
    FLOATING_PEEK("Tarjetas Flotantes (Apple TV+)", "Tarjetas elevadas con bordes curvos y previsualización lateral de la siguiente película."),
    BANNER_PRIME("Banner Compacto (Prime Video)", "Formato panorámico enmarcado más bajo, ideal para navegación ágil."),
    POSTER_BACKDROP("Póster & Fondo Ambiental (Plex / Emby)", "Póster frontal vertical 2:3 sobre fondo ambiental desenfocado con ficha completa."),
    COVERFLOW_3D("Coverflow 3D Dinámico", "Efecto de profundidad con transición de escala y atenuación fluida en 3D.")
}

enum class LiveTvModeOption(val displayName: String, val subtitle: String) {
    SMART_TV("Modo Smart TV (Directo y Zapping)", "Al seleccionar TV en Vivo reproduce inmediatamente el primer canal en pantalla completa. Desliza hacia arriba o abajo para cambiar de canal y hacia la izquierda para ver la lista."),
    LISTADO("Modo Listado (Guía tradicional)", "Muestra la cuadrícula de canales con su programación actual para explorar y seleccionar manualmente.")
}

enum class EpisodeViewMode {
    CAROUSEL,
    LIST
}

enum class AudioOutputProfile(
    val displayName: String,
    val subtitle: String,
    val maxChannels: Int
) {
    STEREO(
        "Estéreo estándar (2.0)",
        "Salida estándar de 2 canales para bocinas integradas de teléfono o televisor.",
        2
    ),
    STEREO_HIFI(
        "Estéreo de alta calidad (Hi-Fi / Audífonos)",
        "Audio estéreo de rango amplio pensado para audífonos y bocinas estéreo dedicadas.",
        2
    ),
    SURROUND_5_1(
        "Teatro en Casa 5.1 / 5.2 (Dolby / Surround)",
        "Solicita hasta 6 canales (E-AC3, AC3, AAC 5.1) para barras de sonido y teatros 5.1/5.2.",
        6
    ),
    SURROUND_7_1(
        "Teatro en Casa 7.1 (Envolvente completo)",
        "Solicita hasta 8 canales (Dolby/DTS/PCM 7.1) para receptores AV y teatros 7.1.",
        8
    )
}

enum class AudioEnhancementMode(
    val displayName: String,
    val subtitle: String
) {
    OFF(
        "Original (Sin procesamiento)",
        "Reproduce la pista del servidor tal cual, sin ecualización ni realce adicional."
    ),
    CINEMA_HOME_THEATER(
        "Cine / Teatro en Casa",
        "Refuerza subgraves (.1/.2), claridad vocal y rango dinámico en películas aunque vengan en estéreo."
    ),
    CLEAR_DIALOGUE(
        "Voces claras y niveladas",
        "Realza frecuencias de voz y equilibra explosiones para escuchar diálogos bajos con claridad."
    ),
    VIRTUAL_SURROUND(
        "Surround Virtual",
        "Expande la amplitud lateral del sonido estéreo 2.0 en audífonos o barras."
    )
}

@Serializable
data class SavedUserAccount(
    val serverUrl: String,
    val userId: String,
    val userName: String,
    val accessToken: String,
    val primaryImageTag: String? = null,
    val serverName: String? = null
)

data class UserSettings(
    val serverUrl: String = "",
    val accessToken: String = "",
    val userId: String = "",
    val userName: String = "",
    val theme: LollifinThemeOption = LollifinThemeOption.NETFLIX,
    val playerEngine: PlayerEngineOption = PlayerEngineOption.AUTO,
    val carouselStyle: CarouselStyleOption = CarouselStyleOption.HERO_CINEMATIC,
    val liveTvMode: LiveTvModeOption = LiveTvModeOption.SMART_TV,
    val directPlaySubtitles: Boolean = true,
    val episodeViewMode: EpisodeViewMode = EpisodeViewMode.CAROUSEL,
    val autoPlayNextEpisode: Boolean = true,
    val nextEpisodeCountdownSeconds: Int = 15,
    val audioOutputProfile: AudioOutputProfile = AudioOutputProfile.STEREO,
    val audioEnhancementMode: AudioEnhancementMode = AudioEnhancementMode.OFF,
    val enableAudioPassthrough: Boolean = false,
    val autoCheckUpdatesDaily: Boolean = true,
    val lastUpdateCheckTimestampMs: Long = 0L,
    val lastNotifiedUpdateVersion: String = "",
    val lastDismissedUpdateVersion: String = "",
    val savedAccounts: List<SavedUserAccount> = emptyList(),
    val lastActiveTimestampMs: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {
    companion object {
        const val INACTIVITY_TIMEOUT_MS: Long = 60L * 60L * 1000L // 1 hora

        fun normalizeServerUrl(url: String): String {
            val trimmed = url.trim().trimEnd('/')
            if (trimmed.isEmpty()) return ""
            return try {
                val uri = java.net.URI(trimmed)
                val scheme = uri.scheme?.lowercase()
                val host = uri.host?.lowercase()
                if (scheme != null && host != null) {
                    val port = uri.port
                    val effectivePort = when {
                        scheme == "http" && port == 80 -> -1
                        scheme == "https" && port == 443 -> -1
                        else -> port
                    }
                    val portPart = if (effectivePort != -1) ":$effectivePort" else ""
                    val path = uri.rawPath?.trimEnd('/') ?: ""
                    "$scheme://$host$portPart$path"
                } else {
                    trimmed.lowercase()
                }
            } catch (_: Exception) {
                trimmed.lowercase()
            }
        }

        fun accountsForServer(
            accounts: List<SavedUserAccount>,
            serverUrl: String
        ): List<SavedUserAccount> {
            val targetNorm = normalizeServerUrl(serverUrl)
            if (targetNorm.isEmpty()) return emptyList()
            return accounts.filter { normalizeServerUrl(it.serverUrl) == targetNorm }
        }
    }

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME = stringPreferencesKey("theme")
        val PLAYER_ENGINE = stringPreferencesKey("player_engine")
        val CAROUSEL_STYLE = stringPreferencesKey("carousel_style")
        val LIVE_TV_MODE = stringPreferencesKey("live_tv_mode")
        val DIRECT_PLAY_SUBTITLES = booleanPreferencesKey("direct_play_subtitles")
        val EPISODE_VIEW_MODE = stringPreferencesKey("episode_view_mode")
        val AUTO_PLAY_NEXT_EPISODE = booleanPreferencesKey("auto_play_next_episode")
        val NEXT_EPISODE_COUNTDOWN_SECONDS = intPreferencesKey("next_episode_countdown_seconds")
        val AUDIO_OUTPUT_PROFILE = stringPreferencesKey("audio_output_profile")
        val AUDIO_ENHANCEMENT_MODE = stringPreferencesKey("audio_enhancement_mode")
        val ENABLE_AUDIO_PASSTHROUGH = booleanPreferencesKey("enable_audio_passthrough")
        val AUTO_CHECK_UPDATES_DAILY = booleanPreferencesKey("auto_check_updates_daily")
        val LAST_UPDATE_CHECK_TIMESTAMP_MS = longPreferencesKey("last_update_check_timestamp_ms")
        val LAST_NOTIFIED_UPDATE_VERSION = stringPreferencesKey("last_notified_update_version")
        val LAST_DISMISSED_UPDATE_VERSION = stringPreferencesKey("last_dismissed_update_version")
        val SAVED_ACCOUNTS = stringPreferencesKey("saved_accounts_json")
        val LAST_ACTIVE_TIMESTAMP_MS = longPreferencesKey("last_active_timestamp_ms")
    }

    private fun decodeAccounts(raw: String?): List<SavedUserAccount> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<SavedUserAccount>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    val userSettingsFlow: Flow<UserSettings> = context.dataStore.data.map { preferences ->
        val themeString = preferences[Keys.THEME] ?: LollifinThemeOption.NETFLIX.name
        val engineString = preferences[Keys.PLAYER_ENGINE] ?: PlayerEngineOption.AUTO.name
        val carouselString = preferences[Keys.CAROUSEL_STYLE] ?: CarouselStyleOption.HERO_CINEMATIC.name
        val liveTvString = preferences[Keys.LIVE_TV_MODE] ?: LiveTvModeOption.SMART_TV.name
        val episodeViewString = preferences[Keys.EPISODE_VIEW_MODE] ?: EpisodeViewMode.CAROUSEL.name
        val audioProfileString = preferences[Keys.AUDIO_OUTPUT_PROFILE] ?: AudioOutputProfile.STEREO.name
        val audioEnhancementString = preferences[Keys.AUDIO_ENHANCEMENT_MODE] ?: AudioEnhancementMode.OFF.name
        val serverUrl = (preferences[Keys.SERVER_URL] ?: "").trimEnd('/')
        val accessToken = preferences[Keys.ACCESS_TOKEN] ?: ""
        val userId = preferences[Keys.USER_ID] ?: ""
        val userName = preferences[Keys.USER_NAME] ?: ""

        val decodedAccounts = decodeAccounts(preferences[Keys.SAVED_ACCOUNTS])
        val normalizedServerUrl = normalizeServerUrl(serverUrl)
        val syncedAccounts = if (
            serverUrl.isNotEmpty() &&
            accessToken.isNotEmpty() &&
            userId.isNotEmpty() &&
            decodedAccounts.none { normalizeServerUrl(it.serverUrl) == normalizedServerUrl && it.userId == userId }
        ) {
            decodedAccounts + SavedUserAccount(
                serverUrl = serverUrl,
                userId = userId,
                userName = userName.ifBlank { "Usuario" },
                accessToken = accessToken
            )
        } else {
            decodedAccounts
        }

        UserSettings(
            serverUrl = serverUrl,
            accessToken = accessToken,
            userId = userId,
            userName = userName,
            theme = try { LollifinThemeOption.valueOf(themeString) } catch (e: Exception) { LollifinThemeOption.NETFLIX },
            playerEngine = try { PlayerEngineOption.valueOf(engineString) } catch (e: Exception) { PlayerEngineOption.AUTO },
            carouselStyle = try { CarouselStyleOption.valueOf(carouselString) } catch (e: Exception) { CarouselStyleOption.HERO_CINEMATIC },
            liveTvMode = try { LiveTvModeOption.valueOf(liveTvString) } catch (e: Exception) { LiveTvModeOption.SMART_TV },
            directPlaySubtitles = preferences[Keys.DIRECT_PLAY_SUBTITLES] ?: true,
            episodeViewMode = try { EpisodeViewMode.valueOf(episodeViewString) } catch (e: Exception) { EpisodeViewMode.CAROUSEL },
            autoPlayNextEpisode = preferences[Keys.AUTO_PLAY_NEXT_EPISODE] ?: true,
            nextEpisodeCountdownSeconds = (preferences[Keys.NEXT_EPISODE_COUNTDOWN_SECONDS] ?: 15).coerceIn(5, 60),
            audioOutputProfile = try { AudioOutputProfile.valueOf(audioProfileString) } catch (_: Exception) { AudioOutputProfile.STEREO },
            audioEnhancementMode = try { AudioEnhancementMode.valueOf(audioEnhancementString) } catch (_: Exception) { AudioEnhancementMode.OFF },
            enableAudioPassthrough = preferences[Keys.ENABLE_AUDIO_PASSTHROUGH] ?: false,
            autoCheckUpdatesDaily = preferences[Keys.AUTO_CHECK_UPDATES_DAILY] ?: true,
            lastUpdateCheckTimestampMs = preferences[Keys.LAST_UPDATE_CHECK_TIMESTAMP_MS] ?: 0L,
            lastNotifiedUpdateVersion = preferences[Keys.LAST_NOTIFIED_UPDATE_VERSION] ?: "",
            lastDismissedUpdateVersion = preferences[Keys.LAST_DISMISSED_UPDATE_VERSION] ?: "",
            savedAccounts = syncedAccounts,
            lastActiveTimestampMs = preferences[Keys.LAST_ACTIVE_TIMESTAMP_MS] ?: 0L
        )
    }

    suspend fun saveAuth(
        serverUrl: String,
        accessToken: String,
        userId: String,
        userName: String,
        primaryImageTag: String? = null,
        serverName: String? = null
    ) {
        val cleanUrl = serverUrl.trim().trimEnd('/')
        val normUrl = normalizeServerUrl(cleanUrl)
        context.dataStore.edit { preferences ->
            preferences[Keys.SERVER_URL] = cleanUrl
            preferences[Keys.ACCESS_TOKEN] = accessToken
            preferences[Keys.USER_ID] = userId
            preferences[Keys.USER_NAME] = userName
            preferences[Keys.LAST_ACTIVE_TIMESTAMP_MS] = System.currentTimeMillis()

            val existing = decodeAccounts(preferences[Keys.SAVED_ACCOUNTS]).toMutableList()
            val idx = existing.indexOfFirst { normalizeServerUrl(it.serverUrl) == normUrl && it.userId == userId }
            val previous = if (idx >= 0) existing[idx] else null
            val updated = SavedUserAccount(
                serverUrl = cleanUrl,
                userId = userId,
                userName = userName.ifBlank { previous?.userName ?: "Usuario" },
                accessToken = accessToken,
                primaryImageTag = primaryImageTag ?: previous?.primaryImageTag,
                serverName = serverName ?: previous?.serverName
            )
            if (idx >= 0) {
                existing[idx] = updated
            } else {
                existing.add(updated)
            }
            preferences[Keys.SAVED_ACCOUNTS] = json.encodeToString(existing)
        }
    }

    suspend fun updateSavedAccountMeta(
        serverUrl: String,
        userId: String,
        userName: String? = null,
        primaryImageTag: String? = null,
        serverName: String? = null
    ) {
        val cleanUrl = serverUrl.trim().trimEnd('/')
        val normUrl = normalizeServerUrl(cleanUrl)
        context.dataStore.edit { preferences ->
            val currentToken = preferences[Keys.ACCESS_TOKEN] ?: ""
            val currentUserId = preferences[Keys.USER_ID] ?: ""
            val currentServerNorm = normalizeServerUrl(preferences[Keys.SERVER_URL] ?: "")
            val existing = decodeAccounts(preferences[Keys.SAVED_ACCOUNTS]).toMutableList()
            val idx = existing.indexOfFirst { normalizeServerUrl(it.serverUrl) == normUrl && it.userId == userId }
            if (idx >= 0) {
                val prev = existing[idx]
                existing[idx] = prev.copy(
                    userName = userName?.takeIf { it.isNotBlank() } ?: prev.userName,
                    primaryImageTag = primaryImageTag ?: prev.primaryImageTag,
                    serverName = serverName ?: prev.serverName
                )
                preferences[Keys.SAVED_ACCOUNTS] = json.encodeToString(existing)
            } else if (currentServerNorm == normUrl && currentUserId == userId && currentToken.isNotEmpty()) {
                existing.add(
                    SavedUserAccount(
                        serverUrl = cleanUrl,
                        userId = userId,
                        userName = userName?.takeIf { it.isNotBlank() } ?: (preferences[Keys.USER_NAME] ?: "Usuario"),
                        accessToken = currentToken,
                        primaryImageTag = primaryImageTag,
                        serverName = serverName
                    )
                )
                preferences[Keys.SAVED_ACCOUNTS] = json.encodeToString(existing)
            }
            if (currentServerNorm == normUrl && currentUserId == userId && !userName.isNullOrBlank()) {
                preferences[Keys.USER_NAME] = userName
            }
        }
    }

    suspend fun updateLastActiveTimestamp(timestampMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit { preferences ->
            preferences[Keys.LAST_ACTIVE_TIMESTAMP_MS] = timestampMs
        }
    }

    suspend fun setTheme(theme: LollifinThemeOption) {
        context.dataStore.edit { preferences ->
            preferences[Keys.THEME] = theme.name
        }
    }

    suspend fun setPlayerEngine(engine: PlayerEngineOption) {
        context.dataStore.edit { preferences ->
            preferences[Keys.PLAYER_ENGINE] = engine.name
        }
    }

    suspend fun setCarouselStyle(style: CarouselStyleOption) {
        context.dataStore.edit { preferences ->
            preferences[Keys.CAROUSEL_STYLE] = style.name
        }
    }

    suspend fun setLiveTvMode(mode: LiveTvModeOption) {
        context.dataStore.edit { preferences ->
            preferences[Keys.LIVE_TV_MODE] = mode.name
        }
    }

    suspend fun setEpisodeViewMode(mode: EpisodeViewMode) {
        context.dataStore.edit { preferences ->
            preferences[Keys.EPISODE_VIEW_MODE] = mode.name
        }
    }

    suspend fun setAutoPlayNextEpisode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[Keys.AUTO_PLAY_NEXT_EPISODE] = enabled
        }
    }

    suspend fun setNextEpisodeCountdownSeconds(seconds: Int) {
        context.dataStore.edit { preferences ->
            preferences[Keys.NEXT_EPISODE_COUNTDOWN_SECONDS] = seconds.coerceIn(5, 60)
        }
    }

    suspend fun setAudioOutputProfile(profile: AudioOutputProfile) {
        context.dataStore.edit { preferences ->
            preferences[Keys.AUDIO_OUTPUT_PROFILE] = profile.name
        }
    }

    suspend fun setAudioEnhancementMode(mode: AudioEnhancementMode) {
        context.dataStore.edit { preferences ->
            preferences[Keys.AUDIO_ENHANCEMENT_MODE] = mode.name
        }
    }

    suspend fun setEnableAudioPassthrough(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[Keys.ENABLE_AUDIO_PASSTHROUGH] = enabled
        }
    }

    suspend fun setAutoCheckUpdatesDaily(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[Keys.AUTO_CHECK_UPDATES_DAILY] = enabled
        }
    }

    suspend fun recordUpdateCheck(timestampMs: Long) {
        context.dataStore.edit { preferences ->
            preferences[Keys.LAST_UPDATE_CHECK_TIMESTAMP_MS] = timestampMs
        }
    }

    suspend fun setLastNotifiedUpdateVersion(version: String) {
        context.dataStore.edit { preferences ->
            preferences[Keys.LAST_NOTIFIED_UPDATE_VERSION] = version
        }
    }

    suspend fun setLastDismissedUpdateVersion(version: String) {
        context.dataStore.edit { preferences ->
            preferences[Keys.LAST_DISMISSED_UPDATE_VERSION] = version
        }
    }

    suspend fun clearAuth(removeActiveFromSaved: Boolean = true) {
        context.dataStore.edit { preferences ->
            if (removeActiveFromSaved) {
                val activeServerNorm = normalizeServerUrl(preferences[Keys.SERVER_URL] ?: "")
                val activeUser = preferences[Keys.USER_ID] ?: ""
                if (activeServerNorm.isNotEmpty() && activeUser.isNotEmpty()) {
                    val remaining = decodeAccounts(preferences[Keys.SAVED_ACCOUNTS])
                        .filterNot { normalizeServerUrl(it.serverUrl) == activeServerNorm && it.userId == activeUser }
                    preferences[Keys.SAVED_ACCOUNTS] = json.encodeToString(remaining)
                }
            }
            preferences.remove(Keys.ACCESS_TOKEN)
            preferences.remove(Keys.USER_ID)
            preferences.remove(Keys.USER_NAME)
        }
    }

    suspend fun removeSavedAccount(serverUrl: String, userId: String) {
        val normUrl = normalizeServerUrl(serverUrl)
        context.dataStore.edit { preferences ->
            val remaining = decodeAccounts(preferences[Keys.SAVED_ACCOUNTS])
                .filterNot { normalizeServerUrl(it.serverUrl) == normUrl && it.userId == userId }
            preferences[Keys.SAVED_ACCOUNTS] = json.encodeToString(remaining)
        }
    }
}
