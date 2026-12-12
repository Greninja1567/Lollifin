package com.lollifin.app.ui.screens

import android.view.KeyEvent as NativeKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.data.model.MediaStream
import com.lollifin.app.data.preferences.EpisodeViewMode
import com.lollifin.app.theme.LocalLollifinColors
import com.lollifin.app.ui.common.AppBackButton
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import com.lollifin.app.ui.common.tvFocusable
import com.lollifin.app.ui.common.tvFocusBorder
import com.lollifin.app.util.prefetchImages
import com.lollifin.app.util.rememberFastImageRequest
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeasonEpisodesScreen(
    series: JellyfinItem,
    season: JellyfinItem,
    serverUrl: String,
    token: String,
    userId: String,
    apiClient: JellyfinApiClient,
    initialViewMode: EpisodeViewMode = EpisodeViewMode.CAROUSEL,
    onViewModeChange: (EpisodeViewMode) -> Unit = {},
    onBack: () -> Unit,
    onPlayEpisode: (
        episode: JellyfinItem,
        startPositionMs: Long,
        audioStreamIndex: Int?,
        subtitleStreamIndex: Int?,
        audioLanguage: String?,
        subtitleLanguage: String?,
        isSubtitleDisabled: Boolean,
        playlist: List<JellyfinItem>?,
        playlistIndex: Int
    ) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val extendedColors = LocalLollifinColors.current
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val primaryFocusRequester = remember { FocusRequester() }
    val backButtonFocusRequester = remember { FocusRequester() }

    var currentSeason by remember { mutableStateOf(season) }
    val initialSeasons = remember(series.id) { apiClient.getCachedSeasons(serverUrl, userId, series.id) ?: emptyList() }
    val initialEpisodes = remember(series.id, currentSeason.id) {
        apiClient.getCachedEpisodes(serverUrl, userId, series.id, currentSeason.id) ?: emptyList()
    }
    var availableSeasons by remember { mutableStateOf(initialSeasons) }
    var episodes by remember { mutableStateOf(initialEpisodes) }
    var isLoadingEpisodes by remember { mutableStateOf(initialEpisodes.isEmpty()) }
    var focusedEpisode by remember {
        mutableStateOf(
            initialEpisodes.firstOrNull { it.userData?.played != true } ?: initialEpisodes.firstOrNull()
        )
    }
    var viewMode by remember(initialViewMode) { mutableStateOf(initialViewMode) }
    var showSeasonSelector by remember { mutableStateOf(false) }

    LaunchedEffect(isLoadingEpisodes, episodes.size) {
        if (!isLoadingEpisodes && episodes.isNotEmpty() && adaptiveProfile.isTv) {
            kotlinx.coroutines.delay(200)
            try {
                primaryFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    // Pistas de audio y subtítulos para el episodio enfocado
    var audioStreams by remember { mutableStateOf<List<MediaStream>>(emptyList()) }
    var subtitleStreams by remember { mutableStateOf<List<MediaStream>>(emptyList()) }
    var selectedAudioIndex by remember { mutableStateOf<Int?>(null) }
    var selectedSubtitleIndex by remember { mutableStateOf<Int?>(null) }

    // Cargar temporadas disponibles para la serie
    LaunchedEffect(series.id) {
        val seasonsRes = apiClient.getSeasons(serverUrl, token, userId, series.id)
        seasonsRes.onSuccess { if (it.isNotEmpty() || availableSeasons.isEmpty()) availableSeasons = it }
    }

    // Cargar episodios de la temporada actual (instantáneo si ya está en caché + refresco en segundo plano)
    LaunchedEffect(currentSeason.id) {
        val cached = apiClient.getCachedEpisodes(serverUrl, userId, series.id, currentSeason.id)
        if (!cached.isNullOrEmpty()) {
            episodes = cached
            if (focusedEpisode == null || cached.none { it.id == focusedEpisode?.id }) {
                focusedEpisode = cached.firstOrNull { it.userData?.played != true } ?: cached.firstOrNull()
            }
            isLoadingEpisodes = false
        } else {
            isLoadingEpisodes = true
        }
        val epResult = apiClient.getEpisodes(serverUrl, token, userId, series.id, currentSeason.id)
        val loadedEpisodes = epResult.getOrNull()
        if (loadedEpisodes != null) {
            episodes = loadedEpisodes
            if (focusedEpisode == null || loadedEpisodes.none { it.id == focusedEpisode?.id }) {
                val initialEpisode = loadedEpisodes.firstOrNull { it.userData?.played != true } ?: loadedEpisodes.firstOrNull()
                focusedEpisode = initialEpisode
            }
        }
        isLoadingEpisodes = false
    }

    // Actualizar streams de audio y subtítulos cuando cambia el episodio enfocado (bajo demanda para evitar sobrecarga masiva)
    LaunchedEffect(focusedEpisode?.id) {
        val ep = focusedEpisode
        if (ep != null) {
            val cachedDetailed = apiClient.getCachedItem(serverUrl, userId, ep.id)
            val sourceItem = when {
                !ep.mediaSources.isNullOrEmpty() -> ep
                cachedDetailed?.mediaSources?.isNotEmpty() == true -> cachedDetailed
                else -> apiClient.getItem(serverUrl, token, userId, ep.id).getOrNull() ?: ep
            }
            val streams = sourceItem.mediaSources?.firstOrNull()?.mediaStreams ?: emptyList()
            audioStreams = streams.filter { it.type == "Audio" }
            subtitleStreams = streams.filter { it.type == "Subtitle" }

            selectedAudioIndex = audioStreams.firstOrNull { it.isDefault == true }?.index ?: audioStreams.firstOrNull()?.index
            selectedSubtitleIndex = subtitleStreams.firstOrNull { it.isDefault == true }?.index
        } else {
            audioStreams = emptyList()
            subtitleStreams = emptyList()
            selectedAudioIndex = null
            selectedSubtitleIndex = null
        }
    }

    val context = LocalContext.current
    LaunchedEffect(episodes) {
        if (episodes.isNotEmpty()) {
            prefetchImages(
                context,
                episodes.take(12).map { ep ->
                    val t = ep.imageTags?.get("Primary") ?: ep.backdropImageTags?.firstOrNull()
                    apiClient.getImageUrl(serverUrl, ep.id, t, maxWidth = 340)
                },
                340,
                192
            )
        }
    }

    // URL dinámica para el fondo: miniatura del episodio enfocado, o fondo de la temporada/serie
    val dynamicBackgroundUrl = remember(focusedEpisode, currentSeason, series) {
        focusedEpisode?.let { ep ->
            val tag = ep.backdropImageTags?.firstOrNull() ?: ep.imageTags?.get("Primary")
            if (tag != null) apiClient.getImageUrl(serverUrl, ep.id, tag, maxWidth = 720, quality = 70)
            else null
        } ?: currentSeason.imageTags?.get("Primary")?.let { tag ->
            apiClient.getImageUrl(serverUrl, currentSeason.id, tag, maxWidth = 720, quality = 70)
        } ?: apiClient.getBackdropUrl(serverUrl, series.id, series.backdropImageTags?.firstOrNull())
    }

    fun launchEpisode(ep: JellyfinItem, posMs: Long) {
        val selectedAudioStream = audioStreams.firstOrNull { it.index == selectedAudioIndex }
        val audioLang = selectedAudioStream?.language
        val selectedSubStream = subtitleStreams.firstOrNull { it.index == selectedSubtitleIndex }
        val subLang = selectedSubStream?.language
        val isSubDisabled = (selectedSubtitleIndex == null)
        val epIndex = episodes.indexOfFirst { it.id == ep.id }.coerceAtLeast(0)

        onPlayEpisode(
            ep,
            posMs,
            selectedAudioIndex,
            selectedSubtitleIndex,
            audioLang,
            subLang,
            isSubDisabled,
            episodes,
            epIndex
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ==========================================
        // FONDO DINÁMICO: CAMBIA AL MOVERSE ENTRE CAPÍTULOS
        // ==========================================
        Crossfade(
            targetState = dynamicBackgroundUrl,
            animationSpec = tween(durationMillis = 450),
            label = "episodeDynamicBackground"
        ) { url ->
            if (url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            }
        }

        // Degradados cinematográficos sobre el fondo para garantizar contraste absoluto
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.75f),
                            Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.88f),
                            Color.Black.copy(alpha = 0.96f)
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
                            Color.Black.copy(alpha = 0.40f),
                            Color.Transparent
                        )
                    )
                )
        )

        // ==========================================
        // CONTENIDO PRINCIPAL
        // ==========================================
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .then(if (adaptiveProfile.isMobile) Modifier.displayCutoutPadding() else Modifier)
        ) {
            // ------------------------------------------
            // BARRA SUPERIOR DE NAVEGACIÓN Y SELECTOR DE TEMPORADAS
            // ------------------------------------------
            val topBarPadding = when {
                adaptiveProfile.isTv -> PaddingValues(start = 48.dp, end = 48.dp, top = 28.dp, bottom = 8.dp)
                adaptiveProfile.isTablet -> PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                else -> PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
            }
            val contentHorizontalPadding = when {
                adaptiveProfile.isTv -> 48.dp
                adaptiveProfile.isTablet -> 28.dp
                else -> 16.dp
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(topBarPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppBackButton(
                    onClick = onBack,
                    contentDescription = "Volver a la Serie",
                    backgroundColor = Color.White.copy(alpha = 0.15f),
                    downFocusRequester = primaryFocusRequester,
                    modifier = Modifier.focusRequester(backButtonFocusRequester)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = series.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${currentSeason.name} • ${episodes.size} episodios",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Selector de Temporadas (si hay más de 1 temporada)
                if (availableSeasons.size > 1) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier
                                .onKeyEvent { keyEvent ->
                                    if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_DOWN
                                    ) {
                                        try {
                                            primaryFocusRequester.requestFocus()
                                            true
                                        } catch (_: Exception) { false }
                                    } else false
                                }
                                .tvFocusable(
                                    shape = RoundedCornerShape(20.dp),
                                    scaleOnFocus = 1.04f,
                                    onClick = { showSeasonSelector = true }
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = currentSeason.name,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(
                                    max = if (adaptiveProfile.isMobile && !adaptiveProfile.isLandscape) 115.dp else 220.dp
                                )
                            )
                        }

                        DropdownMenu(
                            expanded = showSeasonSelector,
                            onDismissRequest = { showSeasonSelector = false }
                        ) {
                            availableSeasons.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s.name) },
                                    onClick = {
                                        currentSeason = s
                                        showSeasonSelector = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }

                // Alternar vista de Episodios: Carrusel vs Lista
                val modeBtnSource = remember { MutableInteractionSource() }
                val isModeFocused by modeBtnSource.collectIsFocusedAsState()
                IconButton(
                    onClick = {
                        val nextMode = if (viewMode == EpisodeViewMode.CAROUSEL) EpisodeViewMode.LIST else EpisodeViewMode.CAROUSEL
                        viewMode = nextMode
                        onViewModeChange(nextMode)
                    },
                    interactionSource = modeBtnSource,
                    modifier = Modifier
                        .size(42.dp)
                        .tvFocusBorder(
                            interactionSource = modeBtnSource,
                            shape = CircleShape,
                            scaleOnFocus = 1.08f
                        )
                        .clip(CircleShape)
                        .background(
                            if (isModeFocused) extendedColors.focusBorderColor.copy(alpha = 0.35f)
                            else Color.White.copy(alpha = 0.12f)
                        )
                        .onKeyEvent { keyEvent ->
                            if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_DOWN
                            ) {
                                try {
                                    primaryFocusRequester.requestFocus()
                                    true
                                } catch (_: Exception) { false }
                            } else false
                        }
                ) {
                    Icon(
                        imageVector = if (viewMode == EpisodeViewMode.CAROUSEL) Icons.AutoMirrored.Filled.ViewList else Icons.Default.ViewCarousel,
                        contentDescription = "Cambiar modo de vista",
                        tint = if (isModeFocused) extendedColors.focusBorderColor else Color.White
                    )
                }
            }

            if (isLoadingEpisodes) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (episodes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No se encontraron capítulos en esta temporada.",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            } else {
                // ------------------------------------------
                // PANEL CENTRAL: INFORMACIÓN DEL CAPÍTULO ENFOCADO
                // ------------------------------------------
                val activeEp = focusedEpisode ?: episodes.first()
                val epResumeTicks = activeEp.userData?.playbackPositionTicks ?: 0L
                val epResumeMs = epResumeTicks / 10_000L
                val epRating = activeEp.communityRating ?: activeEp.criticRating
                val epOverview = activeEp.overview?.ifBlank { null } ?: "Sin sinopsis disponible para este capítulo."
                val isEpPlayed = activeEp.userData?.played == true

                val onToggleEpisodePlayed: () -> Unit = {
                    coroutineScope.launch {
                        val newPlayed = !isEpPlayed
                        apiClient.markPlayed(serverUrl, token, userId, activeEp.id, newPlayed)
                        episodes = episodes.map {
                            if (it.id == activeEp.id) {
                                it.copy(userData = (it.userData ?: com.lollifin.app.data.model.UserData()).copy(played = newPlayed))
                            } else it
                        }
                        focusedEpisode = focusedEpisode?.copy(
                            userData = (focusedEpisode?.userData ?: com.lollifin.app.data.model.UserData()).copy(played = newPlayed)
                        )
                    }
                }

                @Composable
                fun EpisodeInfoAndActions(modifier: Modifier = Modifier) {
                    Column(modifier = modifier) {
                        // Título del Episodio
                        Text(
                            text = "E${activeEp.indexNumber ?: 1} • ${activeEp.name}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (adaptiveProfile.isMobile) 20.sp else 24.sp
                            ),
                            color = Color.White,
                            maxLines = if (adaptiveProfile.isMobile) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Metadatos del episodio (IMDb Rating, Duración, Año, Visto)
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (epRating != null && epRating > 0f) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFF5C518)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = String.format("%.1f", epRating),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.Black
                                        )
                                    }
                                }
                            }

                            if (activeEp.durationMinutes > 0) {
                                Text(
                                    text = "${activeEp.durationMinutes} min",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }

                            activeEp.productionYear?.let { year ->
                                Text(
                                    text = "$year",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            }

                            if (isEpPlayed) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Visto",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Sinopsis sacada de IMDb / Jellyfin
                        Text(
                            text = epOverview,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 20.sp,
                                fontSize = if (adaptiveProfile.isMobile) 13.sp else 14.sp
                            ),
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = if (adaptiveProfile.isMobile && adaptiveProfile.isLandscape) 2 else 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(if (adaptiveProfile.isMobile) 1f else 0.9f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Botones de acción del episodio y selectores rápidos
                        if (adaptiveProfile.isMobile) {
                            val mobileBtnPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            val fontScale = LocalDensity.current.fontScale
                            val isExtraNarrow = adaptiveProfile.screenWidthDp < 360.dp || fontScale > 1.25f

                            if (adaptiveProfile.isLandscape) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (epResumeMs > 15_000L) {
                                        val mins = epResumeMs / 1000 / 60
                                        Button(
                                            onClick = { launchEpisode(activeEp, epResumeMs) },
                                            contentPadding = mobileBtnPadding,
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.heightIn(min = 42.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(text = "Continuar ($mins m)", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                                        }

                                        OutlinedButton(
                                            onClick = { launchEpisode(activeEp, 0L) },
                                            contentPadding = mobileBtnPadding,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.heightIn(min = 42.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Replay, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(text = "Inicio", color = Color.White, fontSize = 13.sp, maxLines = 1)
                                        }
                                    } else {
                                        Button(
                                            onClick = { launchEpisode(activeEp, 0L) },
                                            contentPadding = mobileBtnPadding,
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.heightIn(min = 42.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(text = "Reproducir", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = onToggleEpisodePlayed,
                                        contentPadding = mobileBtnPadding,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.heightIn(min = 42.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = if (isEpPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isEpPlayed) "Visto" else "Marcar visto",
                                            color = if (isEpPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (epResumeMs > 15_000L) {
                                        val mins = epResumeMs / 1000 / 60
                                        if (isExtraNarrow) {
                                            Button(
                                                onClick = { launchEpisode(activeEp, epResumeMs) },
                                                contentPadding = mobileBtnPadding,
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 44.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(text = "Continuar ($mins min)", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            OutlinedButton(
                                                onClick = { launchEpisode(activeEp, 0L) },
                                                contentPadding = mobileBtnPadding,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 42.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Replay, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(text = "Reproducir desde el inicio", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Button(
                                                    onClick = { launchEpisode(activeEp, epResumeMs) },
                                                    contentPadding = mobileBtnPadding,
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 44.dp)
                                                ) {
                                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Continuar ($mins min)",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                OutlinedButton(
                                                    onClick = { launchEpisode(activeEp, 0L) },
                                                    contentPadding = mobileBtnPadding,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.heightIn(min = 44.dp)
                                                ) {
                                                    Icon(imageVector = Icons.Default.Replay, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(text = "Inicio", color = Color.White, fontSize = 13.sp, maxLines = 1)
                                                }
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = onToggleEpisodePlayed,
                                            contentPadding = mobileBtnPadding,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 42.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (isEpPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isEpPlayed) "Visto" else "Marcar como visto",
                                                color = if (isEpPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        if (isExtraNarrow) {
                                            Button(
                                                onClick = { launchEpisode(activeEp, 0L) },
                                                contentPadding = mobileBtnPadding,
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 44.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(text = "Reproducir Episodio", fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = onToggleEpisodePlayed,
                                                contentPadding = mobileBtnPadding,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 42.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = if (isEpPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (isEpPlayed) "Visto" else "Marcar como visto",
                                                    color = if (isEpPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Button(
                                                    onClick = { launchEpisode(activeEp, 0L) },
                                                    contentPadding = mobileBtnPadding,
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 44.dp)
                                                ) {
                                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Reproducir",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                OutlinedButton(
                                                    onClick = onToggleEpisodePlayed,
                                                    contentPadding = mobileBtnPadding,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 44.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = if (isEpPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isEpPlayed) "Visto" else "Marcar visto",
                                                        color = if (isEpPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                                        fontSize = 13.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val upToBackKeyHandler = Modifier.onKeyEvent { keyEvent ->
                                    if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_UP
                                    ) {
                                        try {
                                            backButtonFocusRequester.requestFocus()
                                            true
                                        } catch (_: Exception) { false }
                                    } else false
                                }

                                if (epResumeMs > 15_000L) {
                                    val mins = epResumeMs / 1000 / 60
                                    val continueEpSource = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = { launchEpisode(activeEp, epResumeMs) },
                                        interactionSource = continueEpSource,
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .focusRequester(primaryFocusRequester)
                                            .then(upToBackKeyHandler)
                                            .tvFocusBorder(
                                                interactionSource = continueEpSource,
                                                shape = RoundedCornerShape(10.dp),
                                                scaleOnFocus = 1.02f,
                                                isPrimaryFilled = true
                                            )
                                    ) {
                                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Continuar ($mins min)",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    val replayEpSource = remember { MutableInteractionSource() }
                                    OutlinedButton(
                                        onClick = { launchEpisode(activeEp, 0L) },
                                        interactionSource = replayEpSource,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .then(upToBackKeyHandler)
                                            .tvFocusBorder(
                                                interactionSource = replayEpSource,
                                                shape = RoundedCornerShape(10.dp),
                                                scaleOnFocus = 1.02f
                                            )
                                    ) {
                                        Icon(imageVector = Icons.Default.Replay, contentDescription = null, tint = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = "Inicio", color = Color.White)
                                    }
                                } else {
                                    val playEpSource = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = { launchEpisode(activeEp, 0L) },
                                        interactionSource = playEpSource,
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .focusRequester(primaryFocusRequester)
                                            .then(upToBackKeyHandler)
                                            .tvFocusBorder(
                                                interactionSource = playEpSource,
                                                shape = RoundedCornerShape(10.dp),
                                                scaleOnFocus = 1.02f,
                                                isPrimaryFilled = true
                                            )
                                    ) {
                                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Reproducir Episodio",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Botón de marcar como visto / no visto
                                val watchEpSource = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = onToggleEpisodePlayed,
                                    interactionSource = watchEpSource,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(44.dp)
                                        .then(upToBackKeyHandler)
                                        .tvFocusBorder(
                                            interactionSource = watchEpSource,
                                            shape = RoundedCornerShape(10.dp),
                                            scaleOnFocus = 1.02f
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isEpPlayed) MaterialTheme.colorScheme.primary else Color.White
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isEpPlayed) "Visto" else "Marcar visto",
                                        color = if (isEpPlayed) MaterialTheme.colorScheme.primary else Color.White
                                    )
                                }
                            }
                        }

                        // Selectores rápidos de audio y subtítulos para el capítulo
                        if (audioStreams.isNotEmpty() || subtitleStreams.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (audioStreams.isNotEmpty()) {
                                    item {
                                        Icon(
                                            imageVector = Icons.Default.Audiotrack,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    items(audioStreams) { stream ->
                                        val isSelected = stream.index == selectedAudioIndex
                                        val langLabel = (stream.language ?: stream.displayLanguage ?: "Audio ${stream.index}").uppercase()
                                        EpisodeTrackPill(
                                            label = langLabel,
                                            isSelected = isSelected,
                                            onClick = { selectedAudioIndex = stream.index }
                                        )
                                    }
                                }

                                if (subtitleStreams.isNotEmpty()) {
                                    item {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.ClosedCaption,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    item {
                                        EpisodeTrackPill(
                                            label = "Sin subs",
                                            isSelected = selectedSubtitleIndex == null,
                                            onClick = { selectedSubtitleIndex = null }
                                        )
                                    }
                                    items(subtitleStreams.take(5)) { stream ->
                                        val isSelected = stream.index == selectedSubtitleIndex
                                        val subLabel = (stream.language ?: stream.displayLanguage ?: "Sub ${stream.index}").uppercase()
                                        EpisodeTrackPill(
                                            label = subLabel,
                                            isSelected = isSelected,
                                            onClick = { selectedSubtitleIndex = stream.index }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (adaptiveProfile.isMobile && adaptiveProfile.isLandscape) {
                    // En teléfono horizontal: dos paneles lado a lado para no aplastar botones ni lista
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = contentHorizontalPadding, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        EpisodeInfoAndActions(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 12.dp)
                        )

                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = "Capítulos de la ${currentSeason.name}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            if (viewMode == EpisodeViewMode.CAROUSEL) {
                                val listState = rememberLazyListState()
                                LazyRow(
                                    state = listState,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(episodes, key = { it.id }) { ep ->
                                        val itemResumeMs = (ep.userData?.playbackPositionTicks ?: 0L) / 10_000L
                                        EpisodeCarouselCard(
                                            episode = ep,
                                            serverUrl = serverUrl,
                                            apiClient = apiClient,
                                            isSelected = ep.id == activeEp.id,
                                            isMobile = true,
                                            onFocused = { focusedEpisode = ep },
                                            onClick = {
                                                if (ep.id == activeEp.id) {
                                                    launchEpisode(ep, itemResumeMs)
                                                } else {
                                                    focusedEpisode = ep
                                                }
                                            }
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(episodes, key = { it.id }) { ep ->
                                        val itemResumeMs = (ep.userData?.playbackPositionTicks ?: 0L) / 10_000L
                                        EpisodeListItem(
                                            episode = ep,
                                            serverUrl = serverUrl,
                                            apiClient = apiClient,
                                            isSelected = ep.id == activeEp.id,
                                            onFocused = { focusedEpisode = ep },
                                            onClick = {
                                                if (ep.id == activeEp.id) {
                                                    launchEpisode(ep, itemResumeMs)
                                                } else {
                                                    focusedEpisode = ep
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val isVerticalDevice = !adaptiveProfile.isTv && !adaptiveProfile.isLandscape

                    EpisodeInfoAndActions(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isVerticalDevice) {
                                    Modifier
                                        .heightIn(max = adaptiveProfile.screenHeightDp * 0.45f)
                                        .verticalScroll(rememberScrollState())
                                } else {
                                    Modifier
                                        .weight(1f)
                                        .then(if (adaptiveProfile.isMobile) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                                }
                            )
                            .padding(horizontal = contentHorizontalPadding, vertical = if (adaptiveProfile.isTv) 4.dp else 8.dp)
                    )

                    if (isVerticalDevice) {
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // ------------------------------------------
                    // CARRUSEL O LISTA DE CAPÍTULOS
                    // ------------------------------------------
                    if (viewMode == EpisodeViewMode.CAROUSEL) {
                        val listState = rememberLazyListState()

                        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                            Text(
                                text = "Capítulos de la ${currentSeason.name}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(start = contentHorizontalPadding, bottom = 10.dp)
                            )

                            LazyRow(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = contentHorizontalPadding, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(episodes, key = { it.id }) { ep ->
                                    EpisodeCarouselCard(
                                        episode = ep,
                                        serverUrl = serverUrl,
                                        apiClient = apiClient,
                                        isSelected = ep.id == activeEp.id,
                                        isMobile = adaptiveProfile.isMobile,
                                        onFocused = {
                                            focusedEpisode = ep
                                        },
                                        onClick = {
                                            if (ep.id == activeEp.id) {
                                                launchEpisode(ep, epResumeMs)
                                            } else {
                                                focusedEpisode = ep
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        if (isVerticalDevice) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isVerticalDevice) Modifier.weight(1f)
                                    else if (adaptiveProfile.isMobile) Modifier.heightIn(min = 170.dp, max = 240.dp)
                                    else Modifier.height(280.dp)
                                )
                                .padding(start = contentHorizontalPadding, end = contentHorizontalPadding, bottom = 16.dp)
                        ) {
                            Text(
                                text = "Lista de Capítulos",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(episodes, key = { it.id }) { ep ->
                                    EpisodeListItem(
                                        episode = ep,
                                        serverUrl = serverUrl,
                                        apiClient = apiClient,
                                        isSelected = ep.id == activeEp.id,
                                        onFocused = { focusedEpisode = ep },
                                        onClick = {
                                            focusedEpisode = ep
                                            launchEpisode(ep, 0L)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeTrackPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(targetValue = if (isFocused) 1.04f else 1.0f, label = "epTrackPillScale")

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isFocused -> Color.White.copy(alpha = 0.24f)
            else -> Color.White.copy(alpha = 0.12f)
        },
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = when {
                isFocused && isSelected -> if (extendedColors.focusBorderColor == Color.White) Color(0xFF0A84FF) else Color.White
                isFocused -> extendedColors.focusBorderColor
                isSelected -> MaterialTheme.colorScheme.primary
                else -> Color.White.copy(alpha = 0.16f)
            }
        ),
        modifier = Modifier
            .zIndex(if (isFocused) 2f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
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
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun EpisodeCarouselCard(
    episode: JellyfinItem,
    serverUrl: String,
    apiClient: JellyfinApiClient,
    isSelected: Boolean,
    isMobile: Boolean = false,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(targetValue = if (isFocused) 1.04f else 1.0f, label = "epCardScale")

    LaunchedEffect(isFocused) {
        if (isFocused) {
            onFocused()
        }
    }

    val thumbTag = episode.imageTags?.get("Primary") ?: episode.backdropImageTags?.firstOrNull()
    val thumbUrl = apiClient.getImageUrl(serverUrl, episode.id, thumbTag, maxWidth = 340)
    val progress = episode.playbackPositionPercent
    val isPlayed = episode.userData?.played == true

    Column(
        modifier = Modifier
            .zIndex(if (isFocused) 2f else 0f)
            .width(if (isMobile) 175.dp else 220.dp)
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
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(10.dp))
                .background(extendedColors.cardBackground)
                .then(
                    when {
                        isFocused -> Modifier.border(
                            BorderStroke(
                                2.5.dp,
                                if (isSelected) {
                                    if (extendedColors.focusBorderColor == Color.White) Color(0xFF0A84FF) else Color.White
                                } else extendedColors.focusBorderColor
                            ),
                            RoundedCornerShape(10.dp)
                        )
                        isSelected -> Modifier.border(
                            BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                            RoundedCornerShape(10.dp)
                        )
                        else -> Modifier
                    }
                )
        ) {
            AsyncImage(
                model = thumbUrl,
                contentDescription = episode.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Gradiente oscuro inferior para contraste de badges
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                        )
                    )
            )

            // Badge de número de episodio (Top-Left)
            Surface(
                shape = RoundedCornerShape(bottomEnd = 8.dp),
                color = Color.Black.copy(alpha = 0.75f),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = "E${episode.indexNumber ?: 1}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            // Duración (Bottom-Right)
            if (episode.durationMinutes > 0) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.7f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "${episode.durationMinutes}m",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            // Badge de Visto
            if (isPlayed) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Visto",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .padding(3.dp)
                            .size(12.dp)
                    )
                }
            }

            // Barra de progreso si ya empezó a verse
            if (progress > 0.02f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .align(Alignment.BottomCenter),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.3f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "E${episode.indexNumber ?: 1}: ${episode.name}",
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp
            ),
            color = if (isSelected || isFocused) MaterialTheme.colorScheme.primary else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EpisodeListItem(
    episode: JellyfinItem,
    serverUrl: String,
    apiClient: JellyfinApiClient,
    isSelected: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val thumbTag = episode.imageTags?.get("Primary") ?: episode.backdropImageTags?.firstOrNull()
    val thumbUrl = apiClient.getImageUrl(serverUrl, episode.id, thumbTag, maxWidth = 220)

    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    LaunchedEffect(isFocused) {
        if (isFocused) {
            onFocused()
        }
    }

    val progress = episode.playbackPositionPercent
    val isPlayed = episode.userData?.played == true

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else extendedColors.cardBackground
        ),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(
                interactionSource = interactionSource,
                shape = RoundedCornerShape(10.dp),
                scaleOnFocus = 1.015f,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(110.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black)
            ) {
                AsyncImage(
                    model = thumbUrl,
                    contentDescription = episode.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = RoundedCornerShape(bottomEnd = 6.dp),
                    color = Color.Black.copy(alpha = 0.8f),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = "E${episode.indexNumber ?: 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${episode.indexNumber ?: 1}. ${episode.name}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = episode.overview?.ifBlank { "Sin sinopsis." } ?: "Sin sinopsis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Reproducir",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
