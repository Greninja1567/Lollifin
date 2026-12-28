package com.lollifin.app.data.api

import android.os.Build
import com.lollifin.app.data.model.AuthRequest
import com.lollifin.app.data.model.AuthResponse
import com.lollifin.app.data.model.BrandingConfiguration
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.data.model.JellyfinItemsResponse
import com.lollifin.app.data.model.PlaybackProgressRequest
import com.lollifin.app.data.model.QuickConnectAuthRequest
import com.lollifin.app.data.model.QuickConnectResult
import com.lollifin.app.data.network.AppNetworkClient
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class LibraryItemsPage(
    val items: List<JellyfinItem>,
    val totalRecordCount: Int
)

class JellyfinApiClient {

    private val deviceId = UUID.randomUUID().toString().replace("-", "")
    private val clientName = "Lollifin"
    private val clientVersion = "3.2.0"
    private val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".replace("\"", "")

    private val itemCache = ConcurrentHashMap<String, JellyfinItem>()
    private val seasonsCache = ConcurrentHashMap<String, List<JellyfinItem>>()
    private val episodesCache = ConcurrentHashMap<String, List<JellyfinItem>>()
    private val similarCache = ConcurrentHashMap<String, List<JellyfinItem>>()
    private val liveChannelsCache = ConcurrentHashMap<String, List<JellyfinItem>>()

    fun getCachedItem(serverUrl: String, userId: String, itemId: String): JellyfinItem? =
        itemCache["${serverUrl.trimEnd('/')}|$userId|$itemId"]

    fun seedPreviewItem(serverUrl: String, userId: String, item: JellyfinItem) {
        val key = "${serverUrl.trimEnd('/')}|$userId|${item.id}"
        itemCache.putIfAbsent(key, item)
    }

    fun getCachedSeasons(serverUrl: String, userId: String, seriesId: String): List<JellyfinItem>? =
        seasonsCache["${serverUrl.trimEnd('/')}|$userId|$seriesId"]

    fun getCachedEpisodes(serverUrl: String, userId: String, seriesId: String, seasonId: String?): List<JellyfinItem>? =
        episodesCache["${serverUrl.trimEnd('/')}|$userId|$seriesId|${seasonId.orEmpty()}"]

    fun getCachedSimilarItems(serverUrl: String, userId: String, itemId: String): List<JellyfinItem>? =
        similarCache["${serverUrl.trimEnd('/')}|$userId|$itemId"]

    fun getCachedLiveTvChannels(serverUrl: String, userId: String): List<JellyfinItem>? =
        liveChannelsCache["${serverUrl.trimEnd('/')}|$userId"]

    val client = HttpClient(OkHttp) {
        engine {
            preconfigured = AppNetworkClient.apiOkHttpClient
        }
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
                encodeDefaults = true
            })
        }
    }

    private fun authHeader(token: String? = null): String {
        val base = "MediaBrowser Client=\"$clientName\", App=\"$clientName\", Device=\"$deviceName\", DeviceId=\"$deviceId\", Version=\"$clientVersion\""
        return if (!token.isNullOrEmpty()) "$base, Token=\"$token\"" else base
    }

    private fun HttpRequestBuilder.applyAuthHeaders(token: String? = null) {
        val headerVal = authHeader(token)
        header("Authorization", headerVal)
        header("X-Emby-Authorization", headerVal)
        if (!token.isNullOrEmpty()) {
            header("X-MediaBrowser-Token", token)
            header("X-Emby-Token", token)
        }
    }

    suspend fun authenticate(serverUrl: String, user: String, pass: String): Result<AuthResponse> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/AuthenticateByName"
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders()
                contentType(ContentType.Application.Json)
                setBody(AuthRequest(username = user, pw = pass))
            }

            if (response.status.isSuccess()) {
                response.body<AuthResponse>()
            } else if (response.status.value == 401) {
                throw Exception("Usuario o contraseña incorrectos")
            } else if (response.status.value == 400) {
                throw Exception("Error en la solicitud al servidor (400 Bad Request)")
            } else {
                throw Exception("Error del servidor: ${response.status.value} ${response.status.description}")
            }
        }
    }

    suspend fun getBranding(serverUrl: String): Result<BrandingConfiguration> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Branding/Configuration"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders()
            }
            if (response.status.isSuccess()) {
                response.body<BrandingConfiguration>()
            } else {
                BrandingConfiguration()
            }
        }
    }

    suspend fun getPublicSystemInfo(serverUrl: String): Result<com.lollifin.app.data.model.PublicSystemInfo> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/System/Info/Public"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders()
            }
            if (response.status.isSuccess()) {
                response.body<com.lollifin.app.data.model.PublicSystemInfo>()
            } else {
                com.lollifin.app.data.model.PublicSystemInfo()
            }
        }
    }

    suspend fun validateServer(serverUrl: String): Result<com.lollifin.app.data.model.PublicSystemInfo> {
        return runCatching {
            kotlinx.coroutines.withTimeout(7000L) {
                val cleanUrl = serverUrl.trim().trimEnd('/')
                val url = "$cleanUrl/System/Info/Public"
                val response: HttpResponse = client.get(url) {
                    applyAuthHeaders()
                }
                if (response.status.isSuccess()) {
                    val info = response.body<com.lollifin.app.data.model.PublicSystemInfo>()
                    if (info.id.isNullOrBlank() && info.serverName.isNullOrBlank()) {
                        throw Exception("La dirección no devolvió la respuesta de un servidor Jellyfin válido.")
                    }
                    info
                } else {
                    throw Exception("El servidor respondió con código HTTP ${response.status.value} (${response.status.description}).")
                }
            }
        }
    }

    suspend fun getUser(serverUrl: String, token: String, userId: String): Result<com.lollifin.app.data.model.UserDto> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/$userId"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
            }
            if (response.status.isSuccess()) {
                response.body<com.lollifin.app.data.model.UserDto>()
            } else {
                throw Exception("Error al cargar perfil de usuario: ${response.status}")
            }
        }
    }

    suspend fun getUsers(serverUrl: String, token: String): Result<List<com.lollifin.app.data.model.UserDto>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
            }
            if (response.status.isSuccess()) {
                response.body<List<com.lollifin.app.data.model.UserDto>>()
            } else {
                emptyList()
            }
        }
    }

    suspend fun getSystemInfo(serverUrl: String, token: String): Result<com.lollifin.app.data.model.SystemInfoFull> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/System/Info"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
            }
            if (response.status.isSuccess()) {
                response.body<com.lollifin.app.data.model.SystemInfoFull>()
            } else {
                throw Exception("Error obteniendo estado del sistema: ${response.status}")
            }
        }
    }

    suspend fun getActiveSessions(serverUrl: String, token: String): Result<List<com.lollifin.app.data.model.SessionInfo>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Sessions"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
            }
            if (response.status.isSuccess()) {
                response.body<List<com.lollifin.app.data.model.SessionInfo>>()
            } else {
                emptyList()
            }
        }
    }

    suspend fun restartServer(serverUrl: String, token: String): Result<Unit> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/System/Restart"
            client.post(url) {
                applyAuthHeaders(token)
            }
            Unit
        }
    }

    suspend fun shutdownServer(serverUrl: String, token: String): Result<Unit> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/System/Shutdown"
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders(token)
            }
            if (!response.status.isSuccess()) {
                throw Exception("Error apagando servidor: ${response.status}")
            }
            Unit
        }
    }

    suspend fun refreshLibraries(serverUrl: String, token: String): Result<Unit> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Library/Refresh"
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders(token)
            }
            if (!response.status.isSuccess()) {
                throw Exception("Error iniciando escaneo: ${response.status}")
            }
            Unit
        }
    }

    suspend fun getItemCounts(serverUrl: String, token: String): Result<com.lollifin.app.data.model.ItemCounts> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Items/Counts"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
            }
            if (response.status.isSuccess()) {
                response.body<com.lollifin.app.data.model.ItemCounts>()
            } else {
                com.lollifin.app.data.model.ItemCounts()
            }
        }
    }

    suspend fun sendPlaystateCommand(serverUrl: String, token: String, sessionId: String, command: String): Result<Unit> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Sessions/$sessionId/Playing/$command"
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders(token)
            }
            if (!response.status.isSuccess()) {
                throw Exception("Error enviando comando: ${response.status}")
            }
            Unit
        }
    }

    suspend fun getServerStatistics(serverUrl: String, token: String): Result<com.lollifin.app.data.model.ServerStatistics> {
        return runCatching {
            // 1. Contenido más visto
            val mostPlayedMoviesRes = runCatching {
                val url = "${serverUrl.trimEnd('/')}/Items"
                client.get(url) {
                    applyAuthHeaders(token)
                    parameter("Recursive", true)
                    parameter("IncludeItemTypes", "Movie")
                    parameter("SortBy", "PlayCount")
                    parameter("SortOrder", "Descending")
                    parameter("Limit", 5)
                    parameter("Fields", "Overview,RunTimeTicks,UserData,ProductionYear")
                }.body<com.lollifin.app.data.model.JellyfinItemsResponse>().items
            }.getOrDefault(emptyList())

            val mostPlayedSeriesRes = runCatching {
                val url = "${serverUrl.trimEnd('/')}/Items"
                client.get(url) {
                    applyAuthHeaders(token)
                    parameter("Recursive", true)
                    parameter("IncludeItemTypes", "Series")
                    parameter("SortBy", "PlayCount")
                    parameter("SortOrder", "Descending")
                    parameter("Limit", 5)
                    parameter("Fields", "Overview,RunTimeTicks,UserData,ProductionYear")
                }.body<com.lollifin.app.data.model.JellyfinItemsResponse>().items
            }.getOrDefault(emptyList())

            // 2. Estadísticas de usuarios
            val users = getUsers(serverUrl, token).getOrDefault(emptyList())
            var totalMoviesAllUsers = 0
            var totalEpisodesAllUsers = 0

            val userStatsList = users.map { user ->
                val moviesCount = runCatching {
                    val url = "${serverUrl.trimEnd('/')}/Items"
                    client.get(url) {
                        applyAuthHeaders(token)
                        parameter("UserId", user.id)
                        parameter("Recursive", true)
                        parameter("IncludeItemTypes", "Movie")
                        parameter("IsPlayed", true)
                        parameter("Limit", 0)
                    }.body<com.lollifin.app.data.model.JellyfinItemsResponse>().totalRecordCount
                }.getOrDefault(0)

                val episodesCount = runCatching {
                    val url = "${serverUrl.trimEnd('/')}/Items"
                    client.get(url) {
                        applyAuthHeaders(token)
                        parameter("UserId", user.id)
                        parameter("Recursive", true)
                        parameter("IncludeItemTypes", "Episode")
                        parameter("IsPlayed", true)
                        parameter("Limit", 0)
                    }.body<com.lollifin.app.data.model.JellyfinItemsResponse>().totalRecordCount
                }.getOrDefault(0)

                totalMoviesAllUsers += moviesCount
                totalEpisodesAllUsers += episodesCount

                com.lollifin.app.data.model.UserPlayStats(
                    userId = user.id,
                    userName = user.name,
                    movieCount = moviesCount,
                    episodeCount = episodesCount,
                    totalPlayed = moviesCount + episodesCount
                )
            }.sortedByDescending { it.totalPlayed }

            com.lollifin.app.data.model.ServerStatistics(
                totalMoviesPlayed = totalMoviesAllUsers,
                totalEpisodesPlayed = totalEpisodesAllUsers,
                mostActiveUsers = userStatsList,
                mostPlayedMovies = mostPlayedMoviesRes,
                mostPlayedSeries = mostPlayedSeriesRes
            )
        }
    }

    suspend fun authorizeQuickConnect(serverUrl: String, token: String, code: String, userId: String): Result<Boolean> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/QuickConnect/Authorize"
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders(token)
                parameter("code", code.trim())
                parameter("userId", userId)
            }
            if (response.status.isSuccess()) {
                val authorized = response.body<Boolean>()
                if (!authorized) {
                    throw Exception("El código ingresado no es válido o ha expirado.")
                }
                true
            } else {
                throw Exception("Error al autorizar código: ${response.status.description}")
            }
        }
    }

    suspend fun updateUserPassword(serverUrl: String, token: String, userId: String, currentPw: String, newPw: String): Result<Unit> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/Password"
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders(token)
                parameter("userId", userId)
                contentType(ContentType.Application.Json)
                setBody(com.lollifin.app.data.model.UpdatePasswordRequest(
                    currentPw = currentPw,
                    newPw = newPw,
                    resetPassword = false
                ))
            }
            if (!response.status.isSuccess()) {
                throw Exception("Error al cambiar contraseña: ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun updateUserName(serverUrl: String, token: String, userId: String, newName: String): Result<Unit> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users"
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders(token)
                parameter("userId", userId)
                contentType(ContentType.Application.Json)
                setBody(com.lollifin.app.data.model.UserDto(
                    id = userId,
                    name = newName.trim()
                ))
            }
            if (!response.status.isSuccess()) {
                throw Exception("Error al actualizar nombre: ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun uploadUserImage(serverUrl: String, token: String, userId: String, imageBytes: ByteArray, mimeType: String = "image/jpeg"): Result<Unit> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/UserImage"
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders(token)
                parameter("userId", userId)
                contentType(ContentType.parse(mimeType))
                setBody(imageBytes)
            }
            if (!response.status.isSuccess()) {
                throw Exception("Error al subir imagen: ${response.status.value}")
            }
            Unit
        }
    }

    fun getUserAvatarUrl(serverUrl: String, userId: String, tag: String? = null): String {
        val base = "${serverUrl.trimEnd('/')}/Users/$userId/Images/Primary"
        return if (!tag.isNullOrEmpty()) "$base?tag=$tag&quality=90" else "$base?quality=90"
    }

    suspend fun initiateQuickConnect(serverUrl: String): Result<QuickConnectResult> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/QuickConnect/Initiate"
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders()
            }
            if (response.status.isSuccess()) {
                response.body<QuickConnectResult>()
            } else {
                throw Exception("Quick Connect no disponible en este servidor")
            }
        }
    }

    suspend fun checkQuickConnect(serverUrl: String, secret: String): Result<QuickConnectResult> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/QuickConnect/Connect"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders()
                parameter("secret", secret)
            }
            if (response.status.isSuccess()) {
                response.body<QuickConnectResult>()
            } else {
                throw Exception("No se pudo verificar el estado de Quick Connect")
            }
        }
    }

    suspend fun authenticateWithQuickConnect(serverUrl: String, secret: String): Result<AuthResponse> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/AuthenticateWithQuickConnect"
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders()
                contentType(ContentType.Application.Json)
                setBody(QuickConnectAuthRequest(secret = secret))
            }
            if (response.status.isSuccess()) {
                response.body<AuthResponse>()
            } else {
                throw Exception("No se pudo completar la autenticación por Quick Connect")
            }
        }
    }

    suspend fun getPopularMovies(
        serverUrl: String,
        token: String,
        userId: String,
        limit: Int = 10
    ): Result<List<JellyfinItem>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/$userId/Items"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("IncludeItemTypes", "Movie")
                parameter("Recursive", "true")
                parameter("SortBy", "PlayCount,CommunityRating,DateCreated")
                parameter("SortOrder", "Descending")
                parameter("Limit", limit)
                parameter("Fields", "Overview,BackdropImageTags,PrimaryImageAspectRatio,ProductionYear,CommunityRating,RunTimeTicks,Genres,UserData,ImageTags")
                parameter("EnableImages", "true")
            }
            if (response.status.isSuccess()) {
                val list = response.body<JellyfinItemsResponse>().items
                if (list.isNotEmpty()) {
                    list
                } else {
                    val fallback: HttpResponse = client.get(url) {
                        applyAuthHeaders(token)
                        parameter("IncludeItemTypes", "Movie,Series")
                        parameter("Recursive", "true")
                        parameter("SortBy", "CommunityRating,DateCreated")
                        parameter("SortOrder", "Descending")
                        parameter("Limit", limit)
                        parameter("Fields", "Overview,BackdropImageTags,PrimaryImageAspectRatio,ProductionYear,CommunityRating,RunTimeTicks,Genres,UserData,ImageTags")
                        parameter("EnableImages", "true")
                    }
                    if (fallback.status.isSuccess()) {
                        fallback.body<JellyfinItemsResponse>().items
                    } else {
                        throw Exception("HTTP ${fallback.status.value}")
                    }
                }
            } else {
                throw Exception("HTTP ${response.status.value}")
            }
        }
    }

    suspend fun getResumeItems(serverUrl: String, token: String, userId: String, limit: Int = 12): Result<List<JellyfinItem>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/UserViews/Resume"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("UserId", userId)
                parameter("Limit", limit)
                parameter("Fields", "PrimaryImageAspectRatio,RunTimeTicks,UserData,ProductionYear,ImageTags,BackdropImageTags,SeriesName,SeriesId")
            }
            if (response.status.isSuccess()) {
                response.body<JellyfinItemsResponse>().items
            } else {
                throw Exception("HTTP ${response.status.value}")
            }
        }
    }

    suspend fun getNextUp(serverUrl: String, token: String, userId: String, limit: Int = 12): Result<List<JellyfinItem>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Shows/NextUp"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("UserId", userId)
                parameter("Limit", limit)
                parameter("Fields", "PrimaryImageAspectRatio,RunTimeTicks,UserData,SeriesName,SeasonName,SeriesId,ImageTags,BackdropImageTags")
            }
            if (response.status.isSuccess()) {
                response.body<JellyfinItemsResponse>().items
            } else {
                throw Exception("HTTP ${response.status.value}")
            }
        }
    }

    suspend fun getLatestItems(serverUrl: String, token: String, userId: String, parentId: String? = null, limit: Int = 16): Result<List<JellyfinItem>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/$userId/Items/Latest"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                if (parentId != null) parameter("ParentId", parentId)
                parameter("Limit", limit)
                parameter("Fields", "PrimaryImageAspectRatio,RunTimeTicks,UserData,ProductionYear,ImageTags,BackdropImageTags")
            }
            if (response.status.isSuccess()) {
                response.body<List<JellyfinItem>>()
            } else {
                throw Exception("HTTP ${response.status.value}")
            }
        }
    }

    suspend fun getUserViews(serverUrl: String, token: String, userId: String): Result<List<JellyfinItem>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/$userId/Views"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
            }
            if (response.status.isSuccess()) {
                response.body<JellyfinItemsResponse>().items
            } else {
                throw Exception("HTTP ${response.status.value}")
            }
        }
    }

    suspend fun getLibraryItems(
        serverUrl: String,
        token: String,
        userId: String,
        parentId: String,
        sortBy: String = "SortName",
        sortOrder: String = "Ascending",
        includeItemTypes: String? = null
    ): Result<List<JellyfinItem>> {
        return getLibraryItemsPage(
            serverUrl = serverUrl,
            token = token,
            userId = userId,
            parentId = parentId,
            sortBy = sortBy,
            sortOrder = sortOrder,
            includeItemTypes = includeItemTypes
        ).map { it.items }
    }

    suspend fun getLibraryItemsPage(
        serverUrl: String,
        token: String,
        userId: String,
        parentId: String,
        sortBy: String = "SortName",
        sortOrder: String = "Ascending",
        includeItemTypes: String? = null,
        startIndex: Int? = null,
        limit: Int? = null,
        includeOverview: Boolean = true
    ): Result<LibraryItemsPage> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/$userId/Items"
            val fields = if (includeOverview) {
                "Overview,RunTimeTicks,UserData,ProductionYear,CommunityRating,Genres,ImageTags,BackdropImageTags"
            } else {
                "RunTimeTicks,UserData,ProductionYear,CommunityRating,ImageTags,BackdropImageTags"
            }
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("ParentId", parentId)
                parameter("Recursive", true)
                parameter("SortBy", sortBy)
                parameter("SortOrder", sortOrder)
                if (startIndex != null) parameter("StartIndex", startIndex)
                if (limit != null) parameter("Limit", limit)
                if (!includeItemTypes.isNullOrBlank()) {
                    parameter("IncludeItemTypes", includeItemTypes)
                } else {
                    parameter("ExcludeItemTypes", "Folder,CollectionFolder,UserView,Season,Episode")
                }
                parameter("Fields", fields)
                parameter("EnableImages", true)
                parameter("EnableTotalRecordCount", true)
            }
            if (response.status.isSuccess()) {
                val body = response.body<JellyfinItemsResponse>()
                LibraryItemsPage(
                    items = body.items.filter { it.id != parentId },
                    totalRecordCount = body.totalRecordCount
                )
            } else {
                LibraryItemsPage(emptyList(), 0)
            }
        }
    }

    suspend fun getSeasons(
        serverUrl: String,
        token: String,
        userId: String,
        seriesId: String
    ): Result<List<JellyfinItem>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Shows/$seriesId/Seasons"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("UserId", userId)
                parameter("Fields", "RunTimeTicks,UserData,ProductionYear,ImageTags,ChildCount")
            }
            if (response.status.isSuccess()) {
                val items = response.body<JellyfinItemsResponse>().items
                seasonsCache["${serverUrl.trimEnd('/')}|$userId|$seriesId"] = items
                items
            } else {
                emptyList()
            }
        }
    }

    suspend fun getEpisodes(
        serverUrl: String,
        token: String,
        userId: String,
        seriesId: String,
        seasonId: String? = null
    ): Result<List<JellyfinItem>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Shows/$seriesId/Episodes"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("UserId", userId)
                if (!seasonId.isNullOrEmpty()) parameter("SeasonId", seasonId)
                parameter("Fields", "Overview,RunTimeTicks,UserData,ProductionYear,CommunityRating,ImageTags,IndexNumber,ParentIndexNumber,SeriesId,SeriesName")
            }
            if (response.status.isSuccess()) {
                val items = response.body<JellyfinItemsResponse>().items
                episodesCache["${serverUrl.trimEnd('/')}|$userId|$seriesId|${seasonId.orEmpty()}"] = items
                items
            } else {
                emptyList()
            }
        }
    }

    suspend fun getLiveTvChannels(
        serverUrl: String,
        token: String,
        userId: String
    ): Result<List<JellyfinItem>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/LiveTv/Channels"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("UserId", userId)
                parameter("EnableUserData", false)
                parameter("AddCurrentProgram", true)
                parameter("EnableImageTypes", "Primary")
                parameter("Fields", "PrimaryImageAspectRatio")
            }
            if (response.status.isSuccess()) {
                val items = response.body<JellyfinItemsResponse>().items
                liveChannelsCache["${serverUrl.trimEnd('/')}|$userId"] = items
                items
            } else {
                emptyList()
            }
        }
    }

    suspend fun getLiveTvAiringPrograms(
        serverUrl: String,
        token: String,
        userId: String,
        limit: Int = 150
    ): Result<List<JellyfinItem>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/LiveTv/Programs"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("UserId", userId)
                parameter("IsAiring", true)
                parameter("SortBy", "StartDate")
                parameter("SortOrder", "Ascending")
                parameter("Limit", limit)
                parameter("EnableImages", true)
                parameter("EnableImageTypes", "Primary")
                parameter("EnableUserData", false)
                parameter("EnableTotalRecordCount", false)
                parameter("Fields", "ChannelId,PrimaryImageAspectRatio")
            }
            if (response.status.isSuccess()) {
                response.body<JellyfinItemsResponse>().items
            } else {
                emptyList()
            }
        }
    }

    suspend fun getLiveTvChannelsWithAiringPrograms(
        serverUrl: String,
        token: String,
        userId: String
    ): Result<List<JellyfinItem>> {
        return runCatching {
            val (airingPrograms, channels) = coroutineScope {
                val airingDeferred = async { getLiveTvAiringPrograms(serverUrl, token, userId) }
                val channelsDeferred = async { getLiveTvChannels(serverUrl, token, userId) }
                airingDeferred.await().getOrDefault(emptyList()) to channelsDeferred.await().getOrDefault(emptyList())
            }

            if (airingPrograms.isEmpty() && channels.none { it.currentProgram != null }) {
                // Si la guía no tiene programas en vivo en su timeline a esta hora, la sección no debe mostrarse
                return@runCatching emptyList()
            }

            // Asociar programas a sus respectivos canales
            val programByChannelId = airingPrograms.filter { !it.channelId.isNullOrEmpty() }
                .associateBy { it.channelId!! }

            val activeChannels = channels.mapNotNull { ch ->
                val activeProg = programByChannelId[ch.id] ?: ch.currentProgram
                if (activeProg != null) {
                    ch.copy(currentProgram = activeProg)
                } else null
            }

            if (activeChannels.isNotEmpty()) {
                activeChannels
            } else if (airingPrograms.isNotEmpty()) {
                airingPrograms
            } else {
                emptyList()
            }
        }
    }

    suspend fun getItem(serverUrl: String, token: String, userId: String, itemId: String): Result<JellyfinItem> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/$userId/Items/$itemId"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("Fields", "Overview,MediaSources,RunTimeTicks,UserData,ProductionYear,CommunityRating,CriticRating,OfficialRating,People,ProviderIds,Genres,Taglines,Width,Height,Container")
            }
            if (response.status.isSuccess()) {
                val fetched = response.body<JellyfinItem>()
                itemCache["${serverUrl.trimEnd('/')}|$userId|$itemId"] = fetched
                fetched
            } else {
                throw Exception("No se pudo obtener el elemento: ${response.status}")
            }
        }
    }

    suspend fun markPlayed(serverUrl: String, token: String, userId: String, itemId: String, played: Boolean): Result<com.lollifin.app.data.model.UserData> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/$userId/PlayedItems/$itemId"
            val response: HttpResponse = if (played) {
                client.post(url) { applyAuthHeaders(token) }
            } else {
                client.delete(url) { applyAuthHeaders(token) }
            }
            if (response.status.isSuccess()) {
                response.body<com.lollifin.app.data.model.UserData>()
            } else {
                throw Exception("Error al actualizar visto: ${response.status}")
            }
        }
    }

    suspend fun markFavorite(serverUrl: String, token: String, userId: String, itemId: String, isFavorite: Boolean): Result<com.lollifin.app.data.model.UserData> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Users/$userId/FavoriteItems/$itemId"
            val response: HttpResponse = if (isFavorite) {
                client.post(url) { applyAuthHeaders(token) }
            } else {
                client.delete(url) { applyAuthHeaders(token) }
            }
            if (response.status.isSuccess()) {
                response.body<com.lollifin.app.data.model.UserData>()
            } else {
                throw Exception("Error al actualizar favorito: ${response.status}")
            }
        }
    }

    suspend fun getSimilarItems(serverUrl: String, token: String, userId: String, itemId: String, limit: Int = 12): Result<List<JellyfinItem>> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Items/$itemId/Similar"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("userId", userId)
                parameter("limit", limit)
                parameter("Fields", "ProductionYear,CommunityRating,ImageTags,BackdropImageTags,RunTimeTicks,UserData")
            }
            if (response.status.isSuccess()) {
                val items = response.body<com.lollifin.app.data.model.JellyfinItemsResponse>().items
                similarCache["${serverUrl.trimEnd('/')}|$userId|$itemId"] = items
                items
            } else {
                emptyList()
            }
        }
    }

    suspend fun reportPlaybackProgress(serverUrl: String, token: String, request: PlaybackProgressRequest): Result<Unit> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Sessions/Playing/Progress"
            client.post(url) {
                applyAuthHeaders(token)
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    suspend fun reportPlaybackStopped(serverUrl: String, token: String, request: PlaybackProgressRequest): Result<Unit> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Sessions/Playing/Stopped"
            client.post(url) {
                applyAuthHeaders(token)
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    fun getImageUrl(
        serverUrl: String,
        itemId: String,
        tag: String? = null,
        imageType: String = "Primary",
        maxWidth: Int = 260,
        quality: Int = 74
    ): String {
        val tagQuery = if (!tag.isNullOrEmpty()) "&tag=$tag" else ""
        return "${serverUrl.trimEnd('/')}/Items/$itemId/Images/$imageType?maxWidth=$maxWidth&quality=$quality&format=Webp&EnableImageEnhancers=false$tagQuery"
    }

    fun getSplashscreenUrl(serverUrl: String): String {
        return "${serverUrl.trimEnd('/')}/Branding/Splashscreen"
    }

    fun getPosterUrl(
        serverUrl: String,
        itemId: String,
        tag: String? = null,
        maxWidth: Int = 260,
        quality: Int = 74
    ): String {
        val tagQuery = if (!tag.isNullOrEmpty()) "&tag=$tag" else ""
        return "${serverUrl.trimEnd('/')}/Items/$itemId/Images/Primary?maxWidth=$maxWidth&quality=$quality&format=Webp&EnableImageEnhancers=false$tagQuery"
    }

    fun getBackdropUrl(
        serverUrl: String,
        itemId: String,
        tag: String? = null,
        maxWidth: Int = 720,
        quality: Int = 70
    ): String {
        val tagQuery = if (!tag.isNullOrEmpty()) "&tag=$tag" else ""
        return "${serverUrl.trimEnd('/')}/Items/$itemId/Images/Backdrop/0?maxWidth=$maxWidth&quality=$quality&format=Webp&EnableImageEnhancers=false$tagQuery"
    }

    fun getPersonImageUrl(serverUrl: String, personName: String, maxWidth: Int = 160, imageTag: String? = null): String {
        val encodedName = java.net.URLEncoder.encode(personName, "UTF-8").replace("+", "%20")
        val tagQuery = if (!imageTag.isNullOrEmpty()) "&tag=$imageTag" else ""
        return "${serverUrl.trimEnd('/')}/Persons/$encodedName/Images/Primary?maxWidth=$maxWidth&quality=74&format=Webp&EnableImageEnhancers=false$tagQuery"
    }

    fun getStreamUrl(
        serverUrl: String,
        itemId: String,
        mediaSourceId: String? = null,
        token: String,
        audioStreamIndex: Int? = null,
        subtitleStreamIndex: Int? = null,
        static: Boolean = true
    ): String {
        val base = "${serverUrl.trimEnd('/')}/Videos/$itemId/stream"
        val query = StringBuilder("static=$static&api_key=$token&X-Emby-Token=$token")
        if (!mediaSourceId.isNullOrEmpty()) query.append("&mediaSourceId=$mediaSourceId")
        if (audioStreamIndex != null) query.append("&audioStreamIndex=$audioStreamIndex")
        if (subtitleStreamIndex != null) query.append("&subtitleStreamIndex=$subtitleStreamIndex")
        return "$base?$query"
    }

    /**
     * Genera la URL de lista de reproducción HLS adaptativa (master.m3u8).
     * Ideal para conexiones remotas / fuera de casa o archivos de alto bitrate (HEVC, anime, etc.),
     * ya que Jellyfin fragmenta en paquetes HLS compatibles y adapta el bitrate.
     */
    fun getHlsMasterUrl(
        serverUrl: String,
        itemId: String,
        mediaSourceId: String? = null,
        token: String,
        audioStreamIndex: Int? = null,
        subtitleStreamIndex: Int? = null,
        maxBitrate: Long? = 8_000_000L, // 8 Mbps para estabilidad remota
        maxAudioChannels: Int = 2,
        enableSurroundCodecs: Boolean = false
    ): String {
        val base = "${serverUrl.trimEnd('/')}/Videos/$itemId/master.m3u8"
        val audioCodecs = if (enableSurroundCodecs && maxAudioChannels > 2) {
            "eac3,ac3,dts,aac,mp3"
        } else {
            "aac,mp3"
        }
        val query = StringBuilder("api_key=$token&X-Emby-Token=$token&VideoCodec=h264,hevc&AudioCodec=$audioCodecs&TranscodingMaxAudioChannels=$maxAudioChannels&SegmentContainer=ts&MinSegments=1&BreakOnNonKeyFrames=True")
        if (!mediaSourceId.isNullOrEmpty()) query.append("&MediaSourceId=$mediaSourceId")
        if (audioStreamIndex != null) query.append("&AudioStreamIndex=$audioStreamIndex")
        if (subtitleStreamIndex != null) query.append("&SubtitleStreamIndex=$subtitleStreamIndex")
        if (maxBitrate != null && maxBitrate > 0) query.append("&MaxStreamingBitrate=$maxBitrate")
        return "$base?$query"
    }

    /**
     * Genera la URL oficial de transmisión de TV en Vivo mediante HLS a través del servidor Jellyfin.
     * Funciona tanto dentro como fuera de la red local sin exponer las IPs privadas de sintonizadores o IPTV.
     */
    fun getLiveTvStreamUrl(
        serverUrl: String,
        channelId: String,
        mediaSourceId: String? = null,
        token: String,
        liveStreamId: String? = null,
        playSessionId: String? = null
    ): String {
        val base = "${serverUrl.trimEnd('/')}/Videos/$channelId/live.m3u8"
        val query = StringBuilder("api_key=$token&X-Emby-Token=$token&SegmentContainer=ts&MinSegments=1&BreakOnNonKeyFrames=True&_t=${System.currentTimeMillis()}")
        if (!mediaSourceId.isNullOrEmpty()) query.append("&mediaSourceId=$mediaSourceId")
        if (!liveStreamId.isNullOrEmpty()) query.append("&LiveStreamId=$liveStreamId")
        if (!playSessionId.isNullOrEmpty()) query.append("&PlaySessionId=$playSessionId")
        return "$base?$query"
    }

    /**
     * Solicita a Jellyfin abrir una sesión fresca de TV en Vivo (AutoOpenLiveStream = true)
     * con DeviceProfile compatible, igual que los clientes oficiales de Jellyfin.
     */
    suspend fun openLivePlaybackInfo(
        serverUrl: String,
        token: String,
        userId: String,
        channelId: String,
        playSessionId: String
    ): Result<com.lollifin.app.data.model.PlaybackInfoResponse> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Items/$channelId/PlaybackInfo"
            val bodyJson = buildJsonObject {
                put("UserId", userId)
                put("MaxStreamingBitrate", 25_000_000L)
                put("StartTimeTicks", 0L)
                put("IsPlayback", true)
                put("AutoOpenLiveStream", true)
                put("EnableDirectPlay", true)
                put("EnableDirectStream", true)
                put("EnableTranscoding", true)
                put("AllowVideoStreamCopy", true)
                put("AllowAudioStreamCopy", true)
                put("PlaySessionId", playSessionId)
                putJsonObject("DeviceProfile") {
                    put("MaxStreamingBitrate", 25_000_000L)
                    putJsonArray("DirectPlayProfiles") {
                        addJsonObject {
                            put("Container", "ts,mpegts,mp4,m4s,mkv,webm,hls,m3u8,avi,asf,mov")
                            put("Type", "Video")
                        }
                    }
                    putJsonArray("TranscodingProfiles") {
                        addJsonObject {
                            put("Container", "ts")
                            put("Type", "Video")
                            put("VideoCodec", "h264,hevc")
                            put("AudioCodec", "aac,mp3,ac3,eac3")
                            put("Context", "Streaming")
                            put("Protocol", "hls")
                            put("MaxAudioChannels", "6")
                            put("MinSegments", 1)
                            put("SegmentLength", 1)
                            put("BreakOnNonKeyFrames", true)
                        }
                    }
                }
            }
            val response: HttpResponse = client.post(url) {
                applyAuthHeaders(token)
                parameter("UserId", userId)
                contentType(ContentType.Application.Json)
                setBody(bodyJson)
            }
            if (response.status.isSuccess()) {
                response.body<com.lollifin.app.data.model.PlaybackInfoResponse>()
            } else {
                getPlaybackInfo(serverUrl, token, userId, channelId).getOrDefault(
                    com.lollifin.app.data.model.PlaybackInfoResponse()
                )
            }
        }
    }

    /**
     * Cierra el sintonizador / flujo IPTV abierto en Jellyfin y detiene transcodificación activa
     * al cambiar de canal o salir de TV en Vivo para evitar flujos atascados o ciclados.
     */
    suspend fun closeLiveStream(
        serverUrl: String,
        token: String,
        liveStreamId: String?,
        playSessionId: String?
    ) {
        if (liveStreamId.isNullOrBlank() && playSessionId.isNullOrBlank()) return
        withTimeoutOrNull(450L) {
            coroutineScope {
                if (!liveStreamId.isNullOrBlank()) {
                    launch {
                        runCatching {
                            client.post("${serverUrl.trimEnd('/')}/LiveStreams/Close") {
                                applyAuthHeaders(token)
                                parameter("LiveStreamId", liveStreamId)
                            }
                        }
                    }
                }
                if (!playSessionId.isNullOrBlank()) {
                    launch {
                        runCatching {
                            client.delete("${serverUrl.trimEnd('/')}/Videos/ActiveEncodings") {
                                applyAuthHeaders(token)
                                parameter("DeviceId", deviceId)
                                parameter("PlaySessionId", playSessionId)
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun getPlaybackInfo(
        serverUrl: String,
        token: String,
        userId: String,
        itemId: String
    ): Result<com.lollifin.app.data.model.PlaybackInfoResponse> {
        return runCatching {
            val url = "${serverUrl.trimEnd('/')}/Items/$itemId/PlaybackInfo"
            val response: HttpResponse = client.get(url) {
                applyAuthHeaders(token)
                parameter("UserId", userId)
            }
            if (response.status.isSuccess()) {
                response.body<com.lollifin.app.data.model.PlaybackInfoResponse>()
            } else {
                com.lollifin.app.data.model.PlaybackInfoResponse()
            }
        }
    }
}
