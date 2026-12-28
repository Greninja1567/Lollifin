package com.lollifin.app.ui.screens

import android.view.KeyEvent as NativeKeyEvent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.absoluteValue
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lollifin.app.R
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.cache.AppDiskCache
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.data.model.PublicSystemInfo
import com.lollifin.app.data.model.QuickConnectResult
import com.lollifin.app.data.model.UserDto
import com.lollifin.app.data.preferences.CarouselStyleOption
import com.lollifin.app.data.preferences.LollifinThemeOption
import com.lollifin.app.theme.LocalLollifinColors
import com.lollifin.app.ui.common.CardOrientation
import com.lollifin.app.ui.common.FocusableItemCard
import com.lollifin.app.ui.common.SwimlaneRow
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.lollifin.app.ui.common.tvFocusable
import com.lollifin.app.ui.common.tvFocusBorder
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import com.lollifin.app.util.prefetchImages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
private data class CachedLibrarySection(
    val library: JellyfinItem,
    val items: List<JellyfinItem>
)

@Serializable
private data class HomeSessionCacheEntry(
    val popularMovies: List<JellyfinItem> = emptyList(),
    val libraries: List<JellyfinItem> = emptyList(),
    val liveTvChannels: List<JellyfinItem> = emptyList(),
    val resumeItems: List<JellyfinItem> = emptyList(),
    val nextUpItems: List<JellyfinItem> = emptyList(),
    val librarySections: List<CachedLibrarySection> = emptyList(),
    val userProfile: UserDto? = null,
    val serverInfo: PublicSystemInfo? = null
) {
    val hasContent: Boolean
        get() = popularMovies.isNotEmpty() ||
            libraries.isNotEmpty() ||
            liveTvChannels.isNotEmpty() ||
            resumeItems.isNotEmpty() ||
            nextUpItems.isNotEmpty() ||
            librarySections.isNotEmpty()
}

private val homeSessionCache = mutableMapOf<String, HomeSessionCacheEntry>()

private suspend fun <T> fetchWithRetry(
    maxAttempts: Int = 2,
    retryDelayMs: Long = 350L,
    block: suspend () -> Result<T>
): Result<T> {
    var lastResult = block()
    var attempt = 1
    while (lastResult.isFailure && attempt < maxAttempts) {
        delay(retryDelayMs)
        lastResult = block()
        attempt++
    }
    return lastResult
}

@Composable
fun HomeScreen(
    serverUrl: String,
    token: String,
    userId: String,
    theme: LollifinThemeOption = LollifinThemeOption.NETFLIX,
    carouselStyle: CarouselStyleOption = CarouselStyleOption.HERO_CINEMATIC,
    apiClient: JellyfinApiClient,
    onItemClick: (JellyfinItem) -> Unit,
    onPlay: ((JellyfinItem, Long) -> Unit)? = null,
    onOpenLibrary: (JellyfinItem) -> Unit,
    onOpenProfile: (UserDto?) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQuickConnect: (UserDto?) -> Unit,
    onOpenDashboard: () -> Unit,
    onSwitchProfile: (() -> Unit)? = null,
    onUserMetadataLoaded: ((userName: String?, primaryImageTag: String?, serverName: String?) -> Unit)? = null,
    onLogout: () -> Unit
) {
    val cacheKey = remember(serverUrl, userId, token) {
        "${serverUrl.trimEnd('/')}|$userId|$token"
    }
    val initialCached = remember(cacheKey) { homeSessionCache[cacheKey] }

    var popularMovies by remember(cacheKey) { mutableStateOf(initialCached?.popularMovies ?: emptyList()) }
    var libraries by remember(cacheKey) { mutableStateOf(initialCached?.libraries ?: emptyList()) }
    var liveTvChannels by remember(cacheKey) { mutableStateOf(initialCached?.liveTvChannels ?: emptyList()) }
    var resumeItems by remember(cacheKey) { mutableStateOf(initialCached?.resumeItems ?: emptyList()) }
    var nextUpItems by remember(cacheKey) { mutableStateOf(initialCached?.nextUpItems ?: emptyList()) }
    var librarySections by remember(cacheKey) { mutableStateOf(initialCached?.librarySections ?: emptyList()) }
    var isLoading by remember(cacheKey) { mutableStateOf(initialCached?.hasContent != true) }
    var loadError by remember(cacheKey) { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    var userProfile by remember(cacheKey) { mutableStateOf(initialCached?.userProfile) }
    var serverInfo by remember(cacheKey) { mutableStateOf(initialCached?.serverInfo) }
    var showUserMenu by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val extendedColors = LocalLollifinColors.current
    val adaptiveProfile = rememberWindowAdaptiveProfile()

    LaunchedEffect(cacheKey, refreshTrigger) {
        if (initialCached == null) {
            AppDiskCache.read<HomeSessionCacheEntry>("home|$cacheKey")?.let { diskEntry ->
                if (diskEntry.hasContent) {
                    homeSessionCache[cacheKey] = diskEntry
                    if (popularMovies.isEmpty()) popularMovies = diskEntry.popularMovies
                    if (libraries.isEmpty()) libraries = diskEntry.libraries
                    if (liveTvChannels.isEmpty()) liveTvChannels = diskEntry.liveTvChannels
                    if (resumeItems.isEmpty()) resumeItems = diskEntry.resumeItems
                    if (nextUpItems.isEmpty()) nextUpItems = diskEntry.nextUpItems
                    if (librarySections.isEmpty()) librarySections = diskEntry.librarySections
                    if (userProfile == null) userProfile = diskEntry.userProfile
                    if (serverInfo == null) serverInfo = diskEntry.serverInfo
                    isLoading = false
                }
            }
        }
        val hadWarmContent = initialCached?.hasContent == true ||
            popularMovies.isNotEmpty() || libraries.isNotEmpty() || librarySections.isNotEmpty()
        if (!hadWarmContent) {
            isLoading = true
        }
        loadError = null

        coroutineScope {
            val userDef = async { fetchWithRetry { apiClient.getUser(serverUrl, token, userId) } }
            val sysDef = async { fetchWithRetry { apiClient.getPublicSystemInfo(serverUrl) } }
            val popularDef = async { fetchWithRetry { apiClient.getPopularMovies(serverUrl, token, userId, limit = 8) } }
            val viewsDef = async { fetchWithRetry { apiClient.getUserViews(serverUrl, token, userId) } }
            val liveDef = async { fetchWithRetry { apiClient.getLiveTvChannelsWithAiringPrograms(serverUrl, token, userId) } }
            val resumeDef = async { fetchWithRetry { apiClient.getResumeItems(serverUrl, token, userId) } }
            val nextUpDef = async { fetchWithRetry { apiClient.getNextUp(serverUrl, token, userId) } }

            fun revealIfReady() {
                if (isLoading && (popularMovies.isNotEmpty() || libraries.isNotEmpty() || resumeItems.isNotEmpty() || nextUpItems.isNotEmpty() || librarySections.isNotEmpty())) {
                    isLoading = false
                }
            }

            launch {
                userDef.await().onSuccess { loadedUser ->
                    userProfile = loadedUser
                    onUserMetadataLoaded?.invoke(loadedUser.name, loadedUser.primaryImageTag, serverInfo?.serverName)
                }
            }

            launch {
                sysDef.await().onSuccess { loadedSys ->
                    serverInfo = loadedSys
                    if (loadedSys.serverName != null) {
                        onUserMetadataLoaded?.invoke(userProfile?.name, userProfile?.primaryImageTag, loadedSys.serverName)
                    }
                }
            }

            val viewsJob = launch {
                val viewsRes = viewsDef.await()
                val libs = viewsRes.getOrNull()
                if (libs != null) {
                    libraries = libs
                    revealIfReady()
                    val existingByLibId = librarySections.associate { it.library.id to it.items }
                    val targetLibs = libs.filter { it.collectionType != "livetv" }
                    val fetchedByLibId = java.util.concurrent.ConcurrentHashMap<String, List<JellyfinItem>>()
                    targetLibs.forEach { lib ->
                        existingByLibId[lib.id]?.let { if (it.isNotEmpty()) fetchedByLibId[lib.id] = it }
                    }

                    targetLibs.map { lib ->
                        async {
                            val res = fetchWithRetry {
                                apiClient.getLatestItems(serverUrl, token, userId, parentId = lib.id, limit = 14)
                            }
                            val items = res.getOrNull() ?: existingByLibId[lib.id] ?: emptyList()
                            if (items.isNotEmpty()) {
                                fetchedByLibId[lib.id] = items
                                val ordered = targetLibs.mapNotNull { l ->
                                    fetchedByLibId[l.id]?.takeIf { it.isNotEmpty() }?.let { CachedLibrarySection(l, it) }
                                }
                                if (ordered.isNotEmpty()) {
                                    librarySections = ordered
                                    revealIfReady()
                                }
                            }
                        }
                    }.awaitAll()

                    val finalOrdered = targetLibs.mapNotNull { l ->
                        fetchedByLibId[l.id]?.takeIf { it.isNotEmpty() }?.let { CachedLibrarySection(l, it) }
                    }
                    if (finalOrdered.isNotEmpty() || librarySections.isEmpty()) {
                        librarySections = finalOrdered
                    }
                }
            }

            val popJob = launch {
                popularDef.await().onSuccess { list ->
                    if (list.isNotEmpty() || popularMovies.isEmpty()) {
                        popularMovies = list
                        revealIfReady()
                        prefetchImages(
                            context,
                            list.take(5).map { movie ->
                                val bTag = movie.backdropImageTags?.firstOrNull() ?: movie.imageTags?.get("Backdrop")
                                if (!bTag.isNullOrEmpty()) apiClient.getBackdropUrl(serverUrl, movie.seriesId ?: movie.id, bTag)
                                else apiClient.getImageUrl(serverUrl, movie.id, movie.imageTags?.get("Primary"), maxWidth = 720, quality = 70)
                            },
                            720,
                            405
                        )
                    }
                }
            }

            val liveJob = launch {
                liveDef.await().onSuccess { list ->
                    liveTvChannels = list
                    revealIfReady()
                }
            }

            val resumeJob = launch {
                resumeDef.await().onSuccess { list ->
                    resumeItems = list
                    revealIfReady()
                }
            }

            val nextUpJob = launch {
                nextUpDef.await().onSuccess { list ->
                    nextUpItems = list
                    revealIfReady()
                }
            }

            listOf(viewsJob, popJob, liveJob, resumeJob, nextUpJob).forEach { it.join() }

            // Guardar estado exitoso en caché para regreso instantáneo tras reproducción
            val updatedCache = HomeSessionCacheEntry(
                popularMovies = popularMovies,
                libraries = libraries,
                liveTvChannels = liveTvChannels,
                resumeItems = resumeItems,
                nextUpItems = nextUpItems,
                librarySections = librarySections,
                userProfile = userProfile,
                serverInfo = serverInfo
            )
            if (updatedCache.hasContent) {
                homeSessionCache[cacheKey] = updatedCache
                launch { AppDiskCache.write("home|$cacheKey", updatedCache) }
                loadError = null
            } else {
                loadError = "No se pudo cargar el contenido del servidor. Verifica tu conexión."
            }

            isLoading = false

            // Si había caché previa (ej. regresando del reproductor), sincronizar Seguir Viendo / Siguiente
            // tras dar margen a que Jellyfin procese el reporte de fin de reproducción.
            if (hadWarmContent) {
                launch {
                    delay(900L)
                    val freshResume = async { apiClient.getResumeItems(serverUrl, token, userId) }
                    val freshNextUp = async { apiClient.getNextUp(serverUrl, token, userId) }
                    val freshLive = async { apiClient.getLiveTvChannelsWithAiringPrograms(serverUrl, token, userId) }
                    freshResume.await().onSuccess { resumeItems = it }
                    freshNextUp.await().onSuccess { nextUpItems = it }
                    freshLive.await().onSuccess { liveTvChannels = it }
                    val updatedWarm = (homeSessionCache[cacheKey] ?: HomeSessionCacheEntry()).copy(
                        resumeItems = resumeItems,
                        nextUpItems = nextUpItems,
                        liveTvChannels = liveTvChannels
                    )
                    homeSessionCache[cacheKey] = updatedWarm
                    AppDiskCache.write("home|$cacheKey", updatedWarm)
                }
            }
        }
    }

    val listState = rememberLazyListState()
    val primaryPlayFocusRequester = remember { FocusRequester() }
    val avatarFocusRequester = remember { FocusRequester() }
    var hasRequestedInitialFocus by remember(cacheKey) { mutableStateOf(false) }

    LaunchedEffect(isLoading, adaptiveProfile.isTv, carouselStyle, popularMovies.isNotEmpty()) {
        if (!isLoading && adaptiveProfile.isTv && !hasRequestedInitialFocus) {
            hasRequestedInitialFocus = true
            kotlinx.coroutines.delay(200L)
            try {
                listState.scrollToItem(0, 0)
                primaryPlayFocusRequester.requestFocus()
                withFrameNanos { }
                if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset > 0) {
                    listState.scrollToItem(0, 0)
                }
            } catch (_: Exception) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (loadError != null && popularMovies.isEmpty() && libraries.isEmpty() && librarySections.isEmpty() && resumeItems.isEmpty() && nextUpItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = loadError!!,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(onClick = { refreshTrigger++ }) {
                        Text("Reintentar")
                    }
                }
            }
        } else {
            val carouselItems = when {
                popularMovies.isNotEmpty() -> popularMovies
                resumeItems.isNotEmpty() -> resumeItems
                nextUpItems.isNotEmpty() -> nextUpItems
                else -> librarySections.firstOrNull()?.items ?: emptyList()
            }

            @OptIn(ExperimentalFoundationApi::class)
            val heroFriendlyBringIntoViewSpec = remember {
                object : BringIntoViewSpec {
                    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                        if (offset >= 0f && offset + size <= containerSize) return 0f
                        val margin = 56f
                        return if (offset < 0f) {
                            (offset - margin).coerceAtLeast(offset)
                        } else {
                            offset + size - containerSize + margin
                        }
                    }
                }
            }

            @OptIn(ExperimentalFoundationApi::class)
            CompositionLocalProvider(LocalBringIntoViewSpec provides heroFriendlyBringIntoViewSpec) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 70.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // ==========================================
                // SECCIÓN 1: CARRUSEL SUPERIOR DE PELÍCULAS MÁS VISTAS
                // ==========================================
                if (carouselItems.isNotEmpty()) {
                    item {
                        MovieHeroCarousel(
                            items = carouselItems,
                            serverUrl = serverUrl,
                            apiClient = apiClient,
                            carouselStyle = carouselStyle,
                            height = adaptiveProfile.heroCarouselHeight,
                            onItemClick = onItemClick,
                            onPlay = { item, pos ->
                                if (onPlay != null) onPlay(item, pos)
                                else onItemClick(item)
                            },
                            playFocusRequester = primaryPlayFocusRequester,
                            avatarFocusRequester = avatarFocusRequester,
                            modifier = Modifier.onFocusChanged { focusState ->
                                if (adaptiveProfile.isTv && focusState.hasFocus &&
                                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset > 0
                                ) {
                                    scope.launch {
                                        listState.animateScrollToItem(0, 0)
                                    }
                                }
                            }
                        )
                    }
                }

                // ==========================================
                // SECCIÓN 2: BIBLIOTECA (Siempre debajo del carrusel)
                // ==========================================
                if (libraries.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(18.dp))
                        SwimlaneRow(
                            title = "Tu Biblioteca",
                            items = libraries,
                            serverUrl = serverUrl,
                            cardWidth = (adaptiveProfile.thumbCardWidth - 25.dp).coerceAtLeast(150.dp),
                            orientation = CardOrientation.THUMB,
                            horizontalPadding = adaptiveProfile.horizontalPadding,
                            onItemClick = onOpenLibrary,
                            getImageUrl = { lib ->
                                apiClient.getImageUrl(serverUrl, lib.id, lib.imageTags?.get("Primary"), maxWidth = 320)
                            }
                        )
                    }
                }

                // ==========================================
                // SECCIÓN 3: CANALES EN VIVO AHORA
                // ==========================================
                if (liveTvChannels.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(26.dp))
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = adaptiveProfile.horizontalPadding, bottom = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE50914))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Canales en Vivo Ahora",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.2.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = adaptiveProfile.horizontalPadding),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(liveTvChannels, key = { it.id }) { channel ->
                                    FocusableItemCard(
                                        item = channel,
                                        imageUrl = apiClient.getImageUrl(serverUrl, channel.id, channel.imageTags?.get("Primary"), maxWidth = 320),
                                        cardWidth = adaptiveProfile.thumbCardWidth,
                                        orientation = CardOrientation.THUMB,
                                        onClick = {
                                            if (onPlay != null) {
                                                onPlay(channel, 0L)
                                            } else {
                                                onItemClick(channel)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // SECCIÓN 4: SEGUIR VIENDO
                // ==========================================
                if (resumeItems.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(26.dp))
                        SwimlaneRow(
                            title = "Seguir Viendo",
                            items = resumeItems,
                            serverUrl = serverUrl,
                            cardWidth = adaptiveProfile.thumbCardWidth,
                            orientation = CardOrientation.THUMB,
                            horizontalPadding = adaptiveProfile.horizontalPadding,
                            onItemClick = { item ->
                                val startPos = item.userData?.playbackPositionTicks?.div(10000) ?: 0L
                                if (onPlay != null) {
                                    onPlay(item, startPos)
                                } else {
                                    onItemClick(item)
                                }
                            },
                            getImageUrl = { item ->
                                apiClient.getImageUrl(serverUrl, item.id, item.imageTags?.get("Primary"), maxWidth = 360)
                            }
                        )
                    }
                }

                if (nextUpItems.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(26.dp))
                        SwimlaneRow(
                            title = "Siguiente en tus series",
                            items = nextUpItems,
                            serverUrl = serverUrl,
                            cardWidth = adaptiveProfile.thumbCardWidth,
                            orientation = CardOrientation.THUMB,
                            horizontalPadding = adaptiveProfile.horizontalPadding,
                            onItemClick = { item ->
                                if (onPlay != null) {
                                    onPlay(item, 0L)
                                } else {
                                    onItemClick(item)
                                }
                            },
                            getImageUrl = { item ->
                                apiClient.getImageUrl(serverUrl, item.id, item.imageTags?.get("Primary"), maxWidth = 360)
                            }
                        )
                    }
                }

                // ==========================================
                // SECCIÓN 5: SECCIONES DINÁMICAS POR BIBLIOTECA
                // ==========================================
                items(
                    items = librarySections,
                    key = { it.library.id },
                    contentType = { "swimlane" }
                ) { section ->
                    val library = section.library
                    val items = section.items
                    val isMovieOrShow = library.collectionType == "movies" || library.collectionType == "tvshows"
                    val orientation = if (isMovieOrShow) CardOrientation.POSTER else CardOrientation.THUMB
                    val width = if (isMovieOrShow) adaptiveProfile.posterCardWidth else adaptiveProfile.thumbCardWidth
                    val sectionTitle = if (library.collectionType == "music") {
                        "${library.name} agregada recientemente"
                    } else {
                        "${library.name} agregadas recientemente"
                    }

                    Spacer(modifier = Modifier.height(26.dp))
                    SwimlaneRow(
                        title = sectionTitle,
                        items = items,
                        serverUrl = serverUrl,
                        cardWidth = width,
                        orientation = orientation,
                        horizontalPadding = adaptiveProfile.horizontalPadding,
                        onItemClick = onItemClick,
                        getImageUrl = { item ->
                            apiClient.getImageUrl(serverUrl, item.id, item.imageTags?.get("Primary"), maxWidth = 240)
                        }
                    )
                }
            }
            }

            // ==========================================
            // BARRA SUPERIOR FLOTANTE (Encima de la cabecera, se oculta suavemente al hacer scroll)
            // ==========================================
            val isHeaderVisible by remember {
                derivedStateOf {
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 40
                }
            }
            val headerAlpha by animateFloatAsState(
                targetValue = if (isHeaderVisible) 1f else 0f,
                label = "homeHeaderAlpha"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = headerAlpha
                        translationY = -18f * (1f - headerAlpha)
                    }
                    .padding(
                        start = adaptiveProfile.horizontalPadding,
                        top = if (adaptiveProfile.isTv) adaptiveProfile.tvSafeTopPadding else 20.dp,
                        end = adaptiveProfile.horizontalPadding
                    )
            ) {
                // Izquierda: Icono oficial de Lollifin y Nombre del Servidor estilizado
                Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.lollifin_icon),
                            contentDescription = "Lollifin Icon",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        StylizedServerHeaderTitle(
                            serverName = serverInfo?.serverName ?: "Familia Corona",
                            theme = theme
                        )
                    }
                }

                // A la mitad (Centro): Hora actual (Para Tablets, Android TV / Smart TV o pantallas grandes)
                if (adaptiveProfile.isTablet || adaptiveProfile.isTv || adaptiveProfile.screenWidthDp >= 600.dp) {
                    HeaderClockBadge(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Derecha: Avatar del Usuario con menú desplegable
                Box(
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    val avatarUrl = apiClient.getUserAvatarUrl(serverUrl, userId, userProfile?.primaryImageTag)
                    val userName = userProfile?.name ?: "U"

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .focusRequester(avatarFocusRequester)
                            .onFocusChanged { focusState ->
                                if (adaptiveProfile.isTv && focusState.isFocused &&
                                    (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)
                                ) {
                                    scope.launch {
                                        listState.animateScrollToItem(0, 0)
                                    }
                                }
                            }
                            .onKeyEvent { keyEvent ->
                                if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown) {
                                    val code = keyEvent.nativeKeyEvent.keyCode
                                    if (code == NativeKeyEvent.KEYCODE_DPAD_DOWN ||
                                        code == NativeKeyEvent.KEYCODE_DPAD_LEFT
                                    ) {
                                        try {
                                            primaryPlayFocusRequester.requestFocus()
                                            true
                                        } catch (_: Exception) { false }
                                    } else false
                                } else false
                            }
                            .tvFocusable(
                                shape = CircleShape,
                                scaleOnFocus = 1.15f,
                                onClick = { showUserMenu = true }
                            )
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Foto de perfil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (userProfile?.primaryImageTag.isNullOrEmpty()) {
                            Text(
                                text = userName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showUserMenu,
                        onDismissRequest = { showUserMenu = false },
                        modifier = Modifier
                            .background(Color(0xFF1E1E1E))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)), RoundedCornerShape(8.dp))
                    ) {
                        // Nombre y rol del usuario
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = userProfile?.name ?: "Usuario",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (userProfile?.policy?.isAdministrator == true) "Administrador" else "Miembro",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            onClick = { },
                            enabled = false
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.15f))

                        // Opción 1: Perfil
                        DropdownMenuItem(
                            text = { Text("Perfil", color = Color.White) },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                showUserMenu = false
                                onOpenProfile(userProfile)
                            }
                        )

                        // Opción 2: Ajustes
                        DropdownMenuItem(
                            text = { Text("Ajustes", color = Color.White) },
                            leadingIcon = {
                                Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                showUserMenu = false
                                onOpenSettings()
                            }
                        )

                        // Opción 3: Conexión Rápida
                        DropdownMenuItem(
                            text = { Text("Conexión Rápida", color = Color.White) },
                            leadingIcon = {
                                Icon(Icons.Default.QrCode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                showUserMenu = false
                                onOpenQuickConnect(userProfile)
                            }
                        )

                        // Opción 4: Panel de Control (solo si es administrador)
                        if (userProfile?.policy?.isAdministrator == true) {
                            DropdownMenuItem(
                                text = { Text("Panel de control", color = Color.White) },
                                leadingIcon = {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    showUserMenu = false
                                    onOpenDashboard()
                                }
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.15f))

                        if (onSwitchProfile != null) {
                            DropdownMenuItem(
                                text = { Text("Cambiar de perfil", color = Color.White) },
                                leadingIcon = {
                                    Icon(Icons.Default.SwitchAccount, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    showUserMenu = false
                                    onSwitchProfile()
                                }
                            )
                        }

                        // Opción 5: Cerrar Sesión
                        DropdownMenuItem(
                            text = { Text("Cerrar Sesión", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(Icons.Default.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                showUserMenu = false
                                onLogout()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderClockBadge(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentTimeString by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (isActive) {
            val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
            val pattern = if (is24Hour) "HH:mm" else "h:mm a"
            val formatter = java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault())
            currentTimeString = formatter.format(java.util.Date())
            delay(1000L)
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = "Hora actual",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = currentTimeString.ifEmpty { "--:--" },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 0.5.sp
                ),
                color = Color.White
            )
        }
    }
}

private class CarouselTvController(
    val pagerState: PagerState,
    val itemCount: Int,
    val playFocusRequester: FocusRequester?,
    val avatarFocusRequester: FocusRequester?,
    val isTv: Boolean,
    val coroutineScope: CoroutineScope
) {
    val transitionFocusRequester = FocusRequester()
    val playRequesters = List(itemCount) { FocusRequester() }
    val detailsRequesters = List(itemCount) { FocusRequester() }
    var activePage by mutableIntStateOf(pagerState.currentPage.coerceIn(0, (itemCount - 1).coerceAtLeast(0)))
    var pendingFocus by mutableStateOf<Pair<Int, Boolean>?>(null)
    var isTransitioning by mutableStateOf(false)

    fun navigateHorizontal(delta: Int, toDetailsOnTarget: Boolean): Boolean {
        if (!isTv || itemCount <= 1 || isTransitioning) return false
        val current = activePage
        val target = ((current + delta) % itemCount + itemCount) % itemCount
        isTransitioning = true
        pendingFocus = target to toDetailsOnTarget
        return true
    }

    fun navigateUpToAvatar(): Boolean {
        if (!isTv || avatarFocusRequester == null) return false
        return try {
            avatarFocusRequester.requestFocus()
            true
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
private fun rememberCarouselTvController(
    pagerState: PagerState,
    itemCount: Int,
    playFocusRequester: FocusRequester?,
    avatarFocusRequester: FocusRequester?,
    isTv: Boolean
): CarouselTvController {
    val coroutineScope = rememberCoroutineScope()
    val controller = remember(pagerState, itemCount, playFocusRequester, avatarFocusRequester, isTv) {
        CarouselTvController(pagerState, itemCount, playFocusRequester, avatarFocusRequester, isTv, coroutineScope)
    }

    LaunchedEffect(pagerState, controller) {
        snapshotFlow { pagerState.settledPage }.collect { settled ->
            if (!controller.isTransitioning && !pagerState.isScrollInProgress) {
                controller.activePage = settled.coerceIn(0, (itemCount - 1).coerceAtLeast(0))
            }
        }
    }

    LaunchedEffect(controller.pendingFocus) {
        val (targetPage, focusDetails) = controller.pendingFocus ?: return@LaunchedEffect
        try {
            // Wait a frame so transitionFocusRequester and target page focusProperties(canFocus=true) compose
            withFrameNanos { }
            try { controller.transitionFocusRequester.requestFocus() } catch (_: Exception) {}

            val distance = (targetPage - controller.activePage).absoluteValue
            controller.activePage = targetPage
            if (distance <= 1) {
                pagerState.animateScrollToPage(targetPage)
            } else {
                pagerState.scrollToPage(targetPage)
            }
            withFrameNanos { }
            val targetRequester = if (focusDetails) {
                controller.detailsRequesters[targetPage]
            } else {
                controller.playRequesters[targetPage]
            }
            try { targetRequester.requestFocus() } catch (_: Exception) {}
        } finally {
            controller.isTransitioning = false
            controller.pendingFocus = null
        }
    }

    return controller
}

private fun Modifier.carouselPagerTransitionAnchor(
    controller: CarouselTvController
): Modifier = this
    .focusProperties { canFocus = controller.isTransitioning }
    .focusRequester(controller.transitionFocusRequester)
    .focusable()

private fun Modifier.carouselButtonModifiers(
    controller: CarouselTvController,
    page: Int,
    isDetails: Boolean
): Modifier {
    val requester = if (isDetails) controller.detailsRequesters[page] else controller.playRequesters[page]
    val attachGlobalPlay = !isDetails && page == controller.activePage && controller.playFocusRequester != null
    return this
        .focusProperties {
            canFocus = !controller.isTv || page == controller.activePage
        }
        .then(if (attachGlobalPlay) Modifier.focusRequester(controller.playFocusRequester!!) else Modifier)
        .focusRequester(requester)
        .onPreviewKeyEvent { keyEvent ->
            if (!controller.isTv || keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (keyEvent.nativeKeyEvent.keyCode) {
                NativeKeyEvent.KEYCODE_DPAD_UP -> controller.navigateUpToAvatar()
                NativeKeyEvent.KEYCODE_DPAD_LEFT -> if (!isDetails) controller.navigateHorizontal(-1, toDetailsOnTarget = true) else false
                NativeKeyEvent.KEYCODE_DPAD_RIGHT -> if (isDetails) controller.navigateHorizontal(+1, toDetailsOnTarget = false) else false
                else -> false
            }
        }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MovieHeroCarousel(
    items: List<JellyfinItem>,
    serverUrl: String,
    apiClient: JellyfinApiClient,
    carouselStyle: CarouselStyleOption = CarouselStyleOption.HERO_CINEMATIC,
    height: Dp = 460.dp,
    onItemClick: (JellyfinItem) -> Unit,
    onPlay: (JellyfinItem, Long) -> Unit,
    playFocusRequester: FocusRequester? = null,
    avatarFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val zeroHorizontalBringIntoView = remember {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides zeroHorizontalBringIntoView) {
        when (carouselStyle) {
            CarouselStyleOption.HERO_CINEMATIC -> CinematicHeroCarousel(items, serverUrl, apiClient, onItemClick, onPlay, playFocusRequester, avatarFocusRequester, modifier, height)
            CarouselStyleOption.FLOATING_PEEK -> FloatingPeekCarousel(items, serverUrl, apiClient, onItemClick, onPlay, playFocusRequester, avatarFocusRequester, modifier, height)
            CarouselStyleOption.BANNER_PRIME -> BannerPrimeCarousel(items, serverUrl, apiClient, onItemClick, onPlay, playFocusRequester, avatarFocusRequester, modifier, height)
            CarouselStyleOption.POSTER_BACKDROP -> PosterBackdropCarousel(items, serverUrl, apiClient, onItemClick, onPlay, playFocusRequester, avatarFocusRequester, modifier, height)
            CarouselStyleOption.COVERFLOW_3D -> Coverflow3DCarousel(items, serverUrl, apiClient, onItemClick, onPlay, playFocusRequester, avatarFocusRequester, modifier, height)
        }
    }
}

@Composable
private fun CinematicHeroCarousel(
    items: List<JellyfinItem>,
    serverUrl: String,
    apiClient: JellyfinApiClient,
    onItemClick: (JellyfinItem) -> Unit,
    onPlay: (JellyfinItem, Long) -> Unit,
    playFocusRequester: FocusRequester? = null,
    avatarFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    height: Dp = 460.dp
) {
    if (items.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { items.size })
    val extendedColors = LocalLollifinColors.current
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val tvController = rememberCarouselTvController(
        pagerState = pagerState,
        itemCount = items.size,
        playFocusRequester = playFocusRequester,
        avatarFocusRequester = avatarFocusRequester,
        isTv = adaptiveProfile.isTv
    )

    // En Smart TV / Chromecast / FireTV el auto-scroll se deshabilita para evitar que mueva la interfaz solo o pierda el foco
    LaunchedEffect(items.size, adaptiveProfile.isTv) {
        if (!adaptiveProfile.isTv && items.size > 1) {
            while (isActive) {
                delay(7000L)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % items.size
                    pagerState.animateScrollToPage(
                        page = next,
                        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .carouselPagerTransitionAnchor(tvController)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val movie = items[page]
            val backdropTag = movie.backdropImageTags?.firstOrNull() ?: movie.imageTags?.get("Backdrop")
            val backdropUrl = if (!backdropTag.isNullOrEmpty()) {
                apiClient.getBackdropUrl(serverUrl, movie.seriesId ?: movie.id, backdropTag)
            } else {
                apiClient.getImageUrl(serverUrl, movie.id, movie.imageTags?.get("Primary"), maxWidth = 720, quality = 70)
            }

            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = backdropUrl,
                    contentDescription = movie.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Gradientes vertical y horizontal cinematográficos
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.65f),
                                    Color.Black.copy(alpha = 0.15f),
                                    extendedColors.bannerOverlayGradientEnd.copy(alpha = 0.85f),
                                    extendedColors.bannerOverlayGradientEnd
                                )
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.85f),
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent
                                ),
                                endX = 1400f
                            )
                        )
                )

                // Contenido textual de la película destacada
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            top = if (adaptiveProfile.isTv) 96.dp else 84.dp,
                            bottom = 26.dp
                        ),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    // Badge "MÁS VISTA"
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "MÁS VISTA",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 10.sp
                            )
                        }
                    }

                    // Título de la película
                    Text(
                        text = movie.name,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 28.sp
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Metadatos (Año, Rating, Géneros)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        movie.productionYear?.let { year ->
                            Text(
                                text = year.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        movie.communityRating?.let { rating ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "%.1f".format(rating),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFF59E0B),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        val runtimeMins = movie.runTimeTicks?.let { (it / 600000000L).toInt() }
                        if (runtimeMins != null && runtimeMins > 0) {
                            Text(
                                text = "${runtimeMins} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }

                        val genres = movie.genres?.take(2)?.joinToString(" • ")
                        if (!genres.isNullOrBlank()) {
                            Text(
                                text = genres,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Sinopsis corta
                    if (!movie.overview.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = movie.overview,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Botones de acción
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val playBtnSource = remember { MutableInteractionSource() }
                        Button(
                            onClick = { onPlay(movie, 0L) },
                            interactionSource = playBtnSource,
                            shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier
                                .carouselButtonModifiers(tvController, page, isDetails = false)
                                .tvFocusBorder(
                                    interactionSource = playBtnSource,
                                    shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
                                    scaleOnFocus = 1.03f,
                                    isPrimaryFilled = true
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reproducir",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }

                        val detailsBtnSource = remember { MutableInteractionSource() }
                        Button(
                            onClick = { onItemClick(movie) },
                            interactionSource = detailsBtnSource,
                            shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.15f),
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .carouselButtonModifiers(tvController, page, isDetails = true)
                                .tvFocusBorder(
                                    interactionSource = detailsBtnSource,
                                    shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
                                    scaleOnFocus = 1.03f
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Detalles",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Paginación con puntos/píldoras en la esquina inferior derecha
        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { index ->
                    val isActive = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (isActive) 18.dp else 6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (isActive) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.3f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingPeekCarousel(
    items: List<JellyfinItem>,
    serverUrl: String,
    apiClient: JellyfinApiClient,
    onItemClick: (JellyfinItem) -> Unit,
    onPlay: (JellyfinItem, Long) -> Unit,
    playFocusRequester: FocusRequester? = null,
    avatarFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    height: Dp = 440.dp
) {
    if (items.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { items.size })
    val extendedColors = LocalLollifinColors.current
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val tvController = rememberCarouselTvController(
        pagerState = pagerState,
        itemCount = items.size,
        playFocusRequester = playFocusRequester,
        avatarFocusRequester = avatarFocusRequester,
        isTv = adaptiveProfile.isTv
    )

    LaunchedEffect(items.size, adaptiveProfile.isTv) {
        if (!adaptiveProfile.isTv && items.size > 1) {
            while (isActive) {
                delay(7000L)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % items.size
                    pagerState.animateScrollToPage(
                        page = next,
                        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    val topOffset = if (adaptiveProfile.isTv) 88.dp else 78.dp
    val pagerHeight = if (adaptiveProfile.isTv) 256.dp else (height - topOffset).coerceAtLeast(240.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topOffset, bottom = 8.dp)
            .carouselPagerTransitionAnchor(tvController)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            contentPadding = PaddingValues(horizontal = if (adaptiveProfile.isTv) 48.dp else 24.dp),
            pageSpacing = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(pagerHeight)
        ) { page ->
            val movie = items[page]
            val backdropTag = movie.backdropImageTags?.firstOrNull() ?: movie.imageTags?.get("Backdrop")
            val backdropUrl = if (!backdropTag.isNullOrEmpty()) {
                apiClient.getBackdropUrl(serverUrl, movie.seriesId ?: movie.id, backdropTag)
            } else {
                apiClient.getImageUrl(serverUrl, movie.id, movie.imageTags?.get("Primary"), maxWidth = 720, quality = 70)
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(movie.id) {
                        detectTapGestures { onItemClick(movie) }
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = backdropUrl,
                        contentDescription = movie.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Degradado interno envolvente
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Black.copy(alpha = 0.85f),
                                        Color.Black.copy(alpha = 0.95f)
                                    ),
                                    startY = 100f
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = "DESTACADO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontSize = 10.sp
                            )
                        }

                        Text(
                            text = movie.name,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 24.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            movie.productionYear?.let {
                                Text(text = "$it", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            }
                            movie.communityRating?.let { rating ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(11.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(text = "%.1f".format(rating), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFF59E0B))
                                }
                            }
                            movie.genres?.firstOrNull()?.let { genre ->
                                Text(text = "• $genre", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        if (!movie.overview.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = movie.overview,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
                                color = Color.White.copy(alpha = 0.75f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val peekPlaySource = remember { MutableInteractionSource() }
                            Button(
                                onClick = { onPlay(movie, 0L) },
                                interactionSource = peekPlaySource,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .carouselButtonModifiers(tvController, page, isDetails = false)
                                    .tvFocusBorder(interactionSource = peekPlaySource, shape = RoundedCornerShape(10.dp), scaleOnFocus = 1.03f, isPrimaryFilled = true)
                            ) {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Ver ahora", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            val peekDetailsSource = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = { onItemClick(movie) },
                                interactionSource = peekDetailsSource,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .carouselButtonModifiers(tvController, page, isDetails = true)
                                    .tvFocusBorder(interactionSource = peekDetailsSource, shape = RoundedCornerShape(10.dp), scaleOnFocus = 1.03f)
                            ) {
                                Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Detalles", color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        if (items.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { index ->
                    val isActive = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(3.dp)
                            .width(if (isActive) 22.dp else 6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f))
                    )
                }
            }
        }
    }
}

@Composable
private fun BannerPrimeCarousel(
    items: List<JellyfinItem>,
    serverUrl: String,
    apiClient: JellyfinApiClient,
    onItemClick: (JellyfinItem) -> Unit,
    onPlay: (JellyfinItem, Long) -> Unit,
    playFocusRequester: FocusRequester? = null,
    avatarFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    height: Dp = 350.dp
) {
    if (items.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { items.size })
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val tvController = rememberCarouselTvController(
        pagerState = pagerState,
        itemCount = items.size,
        playFocusRequester = playFocusRequester,
        avatarFocusRequester = avatarFocusRequester,
        isTv = adaptiveProfile.isTv
    )

    // Solo auto-scroll en móviles y tablets; en Smart TV / Chromecast se desactiva para no trabar ni mover el foco
    LaunchedEffect(items.size, adaptiveProfile.isTv) {
        if (!adaptiveProfile.isTv && items.size > 1) {
            while (isActive) {
                delay(7000L)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % items.size
                    pagerState.animateScrollToPage(
                        page = next,
                        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    val topOffset = if (adaptiveProfile.isTv) 88.dp else 78.dp
    val pagerHeight = if (adaptiveProfile.isTv) 250.dp else (height - topOffset).coerceAtLeast(220.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topOffset, bottom = 6.dp)
            .carouselPagerTransitionAnchor(tvController)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                contentPadding = PaddingValues(horizontal = if (adaptiveProfile.isTv) 48.dp else 16.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pagerHeight)
            ) { page ->
                val movie = items[page]
                val backdropTag = movie.backdropImageTags?.firstOrNull() ?: movie.imageTags?.get("Backdrop")
                val backdropUrl = if (!backdropTag.isNullOrEmpty()) {
                    apiClient.getBackdropUrl(serverUrl, movie.seriesId ?: movie.id, backdropTag)
                } else {
                    apiClient.getImageUrl(serverUrl, movie.id, movie.imageTags?.get("Primary"), maxWidth = 720, quality = 70)
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = backdropUrl,
                            contentDescription = movie.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.3f),
                                            Color.Black.copy(alpha = 0.92f)
                                        ),
                                        startY = 80f
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = movie.name,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                movie.productionYear?.let {
                                    Text(text = "$it", style = MaterialTheme.typography.labelSmall, color = Color(0xFF00A8E1))
                                }
                                movie.communityRating?.let { rating ->
                                    Text(text = "★ %.1f".format(rating), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFF59E0B))
                                }
                                movie.genres?.firstOrNull()?.let {
                                    Text(text = it, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val bannerPlaySource = remember { MutableInteractionSource() }
                                Button(
                                    onClick = { onPlay(movie, 0L) },
                                    interactionSource = bannerPlaySource,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .carouselButtonModifiers(tvController, page, isDetails = false)
                                        .tvFocusBorder(interactionSource = bannerPlaySource, shape = RoundedCornerShape(8.dp), scaleOnFocus = 1.03f, isPrimaryFilled = true)
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "Reproducir", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                val bannerInfoSource = remember { MutableInteractionSource() }
                                FilledTonalButton(
                                    onClick = { onItemClick(movie) },
                                    interactionSource = bannerInfoSource,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.18f),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .carouselButtonModifiers(tvController, page, isDetails = true)
                                        .tvFocusBorder(interactionSource = bannerInfoSource, shape = RoundedCornerShape(8.dp), scaleOnFocus = 1.03f)
                                ) {
                                    Text(text = "Más info", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (items.size > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(items.size) { index ->
                        val isActive = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(if (isActive) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(if (isActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f))
                        )
                    }
                }
            }
        }

    }
}

@Composable
private fun PosterBackdropCarousel(
    items: List<JellyfinItem>,
    serverUrl: String,
    apiClient: JellyfinApiClient,
    onItemClick: (JellyfinItem) -> Unit,
    onPlay: (JellyfinItem, Long) -> Unit,
    playFocusRequester: FocusRequester? = null,
    avatarFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    height: Dp = 430.dp
) {
    if (items.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { items.size })
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val tvController = rememberCarouselTvController(
        pagerState = pagerState,
        itemCount = items.size,
        playFocusRequester = playFocusRequester,
        avatarFocusRequester = avatarFocusRequester,
        isTv = adaptiveProfile.isTv
    )

    LaunchedEffect(items.size, adaptiveProfile.isTv) {
        if (!adaptiveProfile.isTv && items.size > 1) {
            while (isActive) {
                delay(7000L)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % items.size
                    pagerState.animateScrollToPage(
                        page = next,
                        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .carouselPagerTransitionAnchor(tvController)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val movie = items[page]
            val backdropTag = movie.backdropImageTags?.firstOrNull() ?: movie.imageTags?.get("Backdrop")
            val backdropUrl = if (!backdropTag.isNullOrEmpty()) {
                apiClient.getBackdropUrl(serverUrl, movie.seriesId ?: movie.id, backdropTag)
            } else {
                apiClient.getImageUrl(serverUrl, movie.id, movie.imageTags?.get("Primary"), maxWidth = 720, quality = 70)
            }
            val posterUrl = apiClient.getImageUrl(serverUrl, movie.id, movie.imageTags?.get("Primary"), maxWidth = 260)

            Box(modifier = Modifier.fillMaxSize()) {
                // Fondo panorámico con oscurecimiento ambiental
                AsyncImage(
                    model = backdropUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.75f),
                                    Color.Black.copy(alpha = 0.88f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )

                // Contenido en 2 columnas: Póster vertical a la izquierda + Ficha a la derecha
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = if (adaptiveProfile.isTv) adaptiveProfile.horizontalPadding else 20.dp,
                            end = if (adaptiveProfile.isTv) adaptiveProfile.horizontalPadding else 20.dp,
                            top = if (adaptiveProfile.isTv) 92.dp else 80.dp,
                            bottom = 26.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Póster vertical
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .width(if (adaptiveProfile.isCompactTv) 118.dp else 130.dp)
                            .aspectRatio(2f / 3f)
                            .pointerInput(movie.id) {
                                detectTapGestures { onItemClick(movie) }
                            }
                    ) {
                        AsyncImage(
                            model = posterUrl,
                            contentDescription = movie.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Información y controles
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = movie.name,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            movie.productionYear?.let {
                                Text(text = "$it", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                            }
                            movie.communityRating?.let { rating ->
                                Text(
                                    text = "★ %.1f".format(rating),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFF59E0B)
                                )
                            }
                            val mins = movie.runTimeTicks?.let { (it / 600000000L).toInt() }
                            if (mins != null && mins > 0) {
                                Text(text = "${mins}m", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                            }
                        }

                        if (!movie.overview.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = movie.overview,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
                                color = Color.White.copy(alpha = 0.75f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val posterPlaySource = remember { MutableInteractionSource() }
                            Button(
                                onClick = { onPlay(movie, 0L) },
                                interactionSource = posterPlaySource,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .carouselButtonModifiers(tvController, page, isDetails = false)
                                    .tvFocusBorder(interactionSource = posterPlaySource, shape = RoundedCornerShape(8.dp), scaleOnFocus = 1.03f, isPrimaryFilled = true)
                            ) {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Ver", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            val posterInfoSource = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = { onItemClick(movie) },
                                interactionSource = posterInfoSource,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .carouselButtonModifiers(tvController, page, isDetails = true)
                                    .tvFocusBorder(interactionSource = posterInfoSource, shape = RoundedCornerShape(8.dp), scaleOnFocus = 1.03f)
                            ) {
                                Text(text = "Info", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { index ->
                    val isActive = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(3.dp)
                            .width(if (isActive) 16.dp else 5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.3f))
                    )
                }
            }
        }
    }
}

@Composable
private fun Coverflow3DCarousel(
    items: List<JellyfinItem>,
    serverUrl: String,
    apiClient: JellyfinApiClient,
    onItemClick: (JellyfinItem) -> Unit,
    onPlay: (JellyfinItem, Long) -> Unit,
    playFocusRequester: FocusRequester? = null,
    avatarFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    height: Dp = 440.dp
) {
    if (items.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { items.size })
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val tvController = rememberCarouselTvController(
        pagerState = pagerState,
        itemCount = items.size,
        playFocusRequester = playFocusRequester,
        avatarFocusRequester = avatarFocusRequester,
        isTv = adaptiveProfile.isTv
    )

    LaunchedEffect(items.size, adaptiveProfile.isTv) {
        if (!adaptiveProfile.isTv && items.size > 1) {
            while (isActive) {
                delay(7000L)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % items.size
                    pagerState.animateScrollToPage(
                        page = next,
                        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    val topOffset = if (adaptiveProfile.isTv) 88.dp else 78.dp
    val pagerHeight = if (adaptiveProfile.isTv) 256.dp else (height - topOffset).coerceAtLeast(240.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topOffset, bottom = 8.dp)
            .carouselPagerTransitionAnchor(tvController)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            contentPadding = PaddingValues(horizontal = if (adaptiveProfile.isTv) 64.dp else 44.dp),
            pageSpacing = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(pagerHeight)
        ) { page ->
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
            val scale = 0.85f + (1f - 0.85f) * (1f - pageOffset.coerceIn(0f, 1f))
            val alpha = 0.55f + (1f - 0.55f) * (1f - pageOffset.coerceIn(0f, 1f))

            val movie = items[page]
            val backdropTag = movie.backdropImageTags?.firstOrNull() ?: movie.imageTags?.get("Backdrop")
            val backdropUrl = if (!backdropTag.isNullOrEmpty()) {
                apiClient.getBackdropUrl(serverUrl, movie.seriesId ?: movie.id, backdropTag)
            } else {
                apiClient.getImageUrl(serverUrl, movie.id, movie.imageTags?.get("Primary"), maxWidth = 720, quality = 70)
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                colors = CardDefaults.cardColors(containerColor = Color.Black),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .pointerInput(movie.id) {
                        detectTapGestures { onItemClick(movie) }
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = backdropUrl,
                        contentDescription = movie.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.4f),
                                        Color.Black.copy(alpha = 0.95f)
                                    ),
                                    startY = 120f
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = movie.name,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 23.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            movie.productionYear?.let {
                                Text(text = "$it", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            }
                            movie.communityRating?.let { rating ->
                                Text(
                                    text = "★ %.1f".format(rating),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFF59E0B)
                                )
                            }
                            movie.genres?.firstOrNull()?.let {
                                Text(text = "• $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val cfPlaySource = remember { MutableInteractionSource() }
                            Button(
                                onClick = { onPlay(movie, 0L) },
                                interactionSource = cfPlaySource,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .carouselButtonModifiers(tvController, page, isDetails = false)
                                    .tvFocusBorder(interactionSource = cfPlaySource, shape = RoundedCornerShape(10.dp), scaleOnFocus = 1.03f, isPrimaryFilled = true)
                            ) {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Reproducir", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            val cfDetailsSource = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = { onItemClick(movie) },
                                interactionSource = cfDetailsSource,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .carouselButtonModifiers(tvController, page, isDetails = true)
                                    .tvFocusBorder(interactionSource = cfDetailsSource, shape = RoundedCornerShape(10.dp), scaleOnFocus = 1.03f)
                            ) {
                                Text(text = "Detalles", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        if (items.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { index ->
                    val isActive = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(3.dp)
                            .width(if (isActive) 20.dp else 6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f))
                    )
                }
            }
        }
    }
}

@Composable
fun StylizedServerHeaderTitle(
    serverName: String,
    theme: LollifinThemeOption,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        when (theme) {
            LollifinThemeOption.NETFLIX -> {
                // ESTILO NETFLIX:
                // Letras en mayúsculas, tipografía condensada Bebas Neue,
                // rojo icónico #E50914 y arco curvado en la base inferior.
                val cleanName = serverName.uppercase()
                val chars = cleanName.toList()
                val len = chars.size

                Row(verticalAlignment = Alignment.CenterVertically) {
                    chars.forEachIndexed { i, char ->
                        val normalized = if (len > 1) (i - (len - 1) / 2.0) / ((len - 1) / 2.0) else 0.0
                        val yOffset = (-2.0 * (1.0 - normalized * normalized)).dp
                        Text(
                            text = char.toString(),
                            fontFamily = FontFamily(Font(R.font.bebas_neue)),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE50914),
                            letterSpacing = 1.sp,
                            modifier = Modifier.offset(y = yOffset)
                        )
                    }
                }
            }

            LollifinThemeOption.PRIME_VIDEO -> {
                // ESTILO PRIME VIDEO:
                // Primera palabra o parte en azul Prime (#00A8E1), segunda parte en blanco,
                // con la curva/sonrisa de Prime Video debajo.
                val primeBlue = Color(0xFF00A8E1)
                val words = serverName.split(" ", limit = 2)
                val firstWord = words.firstOrNull() ?: serverName
                val secondWord = if (words.size > 1) " ${words[1]}" else ""

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = firstWord.lowercase(),
                            fontFamily = FontFamily(Font(R.font.poppins_bold)),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = primeBlue,
                            letterSpacing = (-0.3).sp
                        )
                        if (secondWord.isNotEmpty()) {
                            Text(
                                text = secondWord.lowercase(),
                                fontFamily = FontFamily(Font(R.font.poppins_bold)),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = (-0.3).sp
                            )
                        }
                    }

                    // Sonrisa Prime Video con punta de flecha
                    Canvas(
                        modifier = Modifier
                            .width(68.dp)
                            .height(8.dp)
                            .offset(y = (-2).dp)
                    ) {
                        val strokePx = 2.dp.toPx()
                        val path = Path().apply {
                            moveTo(3.dp.toPx(), 1.dp.toPx())
                            quadraticTo(
                                size.width * 0.44f,
                                size.height * 1.15f,
                                size.width - 6.dp.toPx(),
                                2.dp.toPx()
                            )
                        }
                        drawPath(path, primeBlue, style = Stroke(strokePx, cap = StrokeCap.Round))
                        val arrow = Path().apply {
                            moveTo(size.width - 9.dp.toPx(), 5.dp.toPx())
                            lineTo(size.width - 4.dp.toPx(), 1.5.dp.toPx())
                            lineTo(size.width - 7.dp.toPx(), -1.dp.toPx())
                        }
                        drawPath(arrow, primeBlue, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }

            LollifinThemeOption.HBO_MAX -> {
                // ESTILO HBO MAX:
                // Primera parte en mayúsculas sólidas en blanco y segunda parte en minúsculas
                // con el degradado púrpura a cian de HBO Max.
                val words = serverName.split(" ", limit = 2)
                val firstWord = (words.firstOrNull() ?: serverName).uppercase()
                val secondWord = if (words.size > 1) words[1].lowercase() else ""
                val hboGradient = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF8F47FF),
                        Color(0xFF5A75F8),
                        Color(0xFF00C7FF),
                        Color(0xFFA13BF7)
                    )
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = firstWord,
                        fontFamily = FontFamily(Font(R.font.montserrat_extrabold)),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = (-0.5).sp
                    )
                    if (secondWord.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = secondWord,
                            fontFamily = FontFamily(Font(R.font.poppins_bold)),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            style = TextStyle(brush = hboGradient),
                            letterSpacing = (-0.5).sp
                        )
                    }
                }
            }

            LollifinThemeOption.APPLE_TV -> {
                // ESTILO APPLE TV+:
                // Icono manzana en blanco + nombre de servidor + símbolo '+' en superíndice.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_apple_logo),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(15.dp)
                            .padding(end = 3.dp, bottom = 1.dp)
                    )
                    Text(
                        text = serverName.lowercase(),
                        fontFamily = FontFamily(Font(R.font.inter_semibold)),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = "+",
                        fontFamily = FontFamily(Font(R.font.inter_semibold)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.offset(y = (-3).dp)
                    )
                }
            }

            LollifinThemeOption.WHOLPHIN_DARK -> {
                Text(
                    text = serverName.uppercase(),
                    fontFamily = FontFamily(Font(R.font.bebas_neue)),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00A4DC),
                    letterSpacing = 1.sp
                )
            }

            LollifinThemeOption.MOONFINE_AMOLED -> {
                Text(
                    text = serverName,
                    fontFamily = FontFamily(Font(R.font.inter_semibold)),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF10B981)
                )
            }

            else -> {
                Text(
                    text = serverName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
