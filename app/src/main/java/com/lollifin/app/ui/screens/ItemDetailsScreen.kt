package com.lollifin.app.ui.screens

import android.view.KeyEvent as NativeKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.lollifin.app.ui.common.tvFocusable
import com.lollifin.app.ui.common.tvFocusBorder
import com.lollifin.app.ui.common.AppBackButton
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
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
import coil.compose.AsyncImage
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.data.model.MediaStream
import com.lollifin.app.data.model.PersonInfo
import com.lollifin.app.theme.LocalLollifinColors
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import com.lollifin.app.util.prefetchImages
import com.lollifin.app.util.rememberFastImageRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemDetailsScreen(
    itemId: String,
    serverUrl: String,
    token: String,
    userId: String,
    apiClient: JellyfinApiClient,
    onBack: () -> Unit,
    onItemClick: (JellyfinItem) -> Unit = {},
    onOpenSeason: ((series: JellyfinItem, season: JellyfinItem) -> Unit)? = null,
    onPlay: (
        item: JellyfinItem,
        startPositionMs: Long,
        audioStreamIndex: Int?,
        subtitleStreamIndex: Int?,
        audioLanguage: String?,
        subtitleLanguage: String?,
        isSubtitleDisabled: Boolean
    ) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val initialItem = remember(itemId) { apiClient.getCachedItem(serverUrl, userId, itemId) }
    val initialSimilar = remember(itemId) { apiClient.getCachedSimilarItems(serverUrl, userId, itemId) ?: emptyList() }

    var item by remember(itemId) { mutableStateOf<JellyfinItem?>(initialItem) }
    var isLoading by remember(itemId) { mutableStateOf(initialItem == null) }

    // Estado interactivo de Favorito y Visto
    var isFavorite by remember(itemId) { mutableStateOf(initialItem?.userData?.isFavorite == true) }
    var isPlayed by remember(itemId) { mutableStateOf(initialItem?.userData?.played == true) }

    // Pistas de Audio y Subtítulos seleccionadas
    var audioStreams by remember(itemId) { mutableStateOf<List<MediaStream>>(emptyList()) }
    var subtitleStreams by remember(itemId) { mutableStateOf<List<MediaStream>>(emptyList()) }
    var videoStreams by remember(itemId) { mutableStateOf<List<MediaStream>>(emptyList()) }
    var selectedAudioIndex by remember(itemId) { mutableStateOf<Int?>(null) }
    var selectedSubtitleIndex by remember(itemId) { mutableStateOf<Int?>(null) }

    // Películas Similares / Recomendadas
    var similarItems by remember(itemId) { mutableStateOf(initialSimilar) }
    var isLoadingSimilar by remember(itemId) { mutableStateOf(false) }

    // Estado para Series (Temporadas y Episodios)
    val initialSeasons = remember(itemId) { apiClient.getCachedSeasons(serverUrl, userId, itemId) ?: emptyList() }
    var seasons by remember(itemId) { mutableStateOf(initialSeasons) }
    var selectedSeason by remember(itemId) {
        mutableStateOf(initialSeasons.firstOrNull { it.indexNumber != 0 } ?: initialSeasons.firstOrNull())
    }
    var episodes by remember(itemId) {
        mutableStateOf(
            selectedSeason?.let { apiClient.getCachedEpisodes(serverUrl, userId, itemId, it.id) } ?: emptyList()
        )
    }
    var isLoadingEpisodes by remember { mutableStateOf(false) }

    val extendedColors = LocalLollifinColors.current
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val primaryFocusRequester = remember { FocusRequester() }
    val backButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isLoading, item?.id, seasons.size) {
        if (!isLoading && item != null && adaptiveProfile.isTv) {
            kotlinx.coroutines.delay(250)
            try {
                primaryFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    // Cargar información completa del Item en paralelo con similares para acelerar carga remota/local
    LaunchedEffect(itemId) {
        if (item == null) isLoading = true
        fun applyStreams(target: JellyfinItem) {
            isFavorite = target.userData?.isFavorite == true
            isPlayed = target.userData?.played == true
            val streams = target.mediaSources?.firstOrNull()?.mediaStreams ?: emptyList()
            audioStreams = streams.filter { it.type == "Audio" }
            subtitleStreams = streams.filter { it.type == "Subtitle" }
            videoStreams = streams.filter { it.type == "Video" }
            selectedAudioIndex = audioStreams.firstOrNull { it.isDefault == true }?.index ?: audioStreams.firstOrNull()?.index
            selectedSubtitleIndex = subtitleStreams.firstOrNull { it.isDefault == true }?.index
        }
        item?.let { applyStreams(it) }

        coroutineScope {
            val itemDef = async { apiClient.getItem(serverUrl, token, userId, itemId) }
            val similarDef = async { apiClient.getSimilarItems(serverUrl, token, userId, itemId, limit = 12) }

            val fetchedItem = itemDef.await().getOrNull()
            if (fetchedItem != null) {
                item = fetchedItem
                applyStreams(fetchedItem)
                val isSeries = fetchedItem.type == "Series" || fetchedItem.type == "Show"
                if (isSeries) {
                    launch {
                        val seasonsResult = apiClient.getSeasons(serverUrl, token, userId, fetchedItem.id)
                        val seasonList = seasonsResult.getOrDefault(emptyList())
                        seasons = seasonList
                        if (selectedSeason == null || seasonList.none { it.id == selectedSeason?.id }) {
                            selectedSeason = seasonList.firstOrNull { it.indexNumber != 0 } ?: seasonList.firstOrNull()
                        }
                    }
                }
            }
            isLoading = false

            if (similarItems.isEmpty()) isLoadingSimilar = true
            val similarRes = similarDef.await()
            similarRes.onSuccess { list ->
                similarItems = list
            }
            isLoadingSimilar = false
        }
    }

    // Cargar episodios de la temporada seleccionada (en caso de Series)
    LaunchedEffect(selectedSeason?.id) {
        val currentItem = item
        val season = selectedSeason
        if (currentItem != null && season != null) {
            val cachedEps = apiClient.getCachedEpisodes(serverUrl, userId, currentItem.id, season.id)
            if (!cachedEps.isNullOrEmpty()) {
                episodes = cachedEps
                isLoadingEpisodes = false
            } else {
                isLoadingEpisodes = true
            }
            val epResult = apiClient.getEpisodes(
                serverUrl = serverUrl,
                token = token,
                userId = userId,
                seriesId = currentItem.id,
                seasonId = season.id
            )
            epResult.onSuccess { episodes = it }
            isLoadingEpisodes = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isLoading || item == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val currentItem = item!!
            val isSeries = currentItem.type == "Series" || currentItem.type == "Show"
            val backdropTag = currentItem.backdropImageTags?.firstOrNull()
            val backdropUrl = apiClient.getBackdropUrl(serverUrl, currentItem.id, backdropTag)
            val posterUrl = apiClient.getPosterUrl(serverUrl, currentItem.id, currentItem.imageTags?.get("Primary"))

            // Extracción de datos de IMDb y Rating
            val imdbId = currentItem.providerIds?.get("Imdb") ?: currentItem.providerIds?.get("imdb")
            val communityRating = currentItem.communityRating
            val criticRating = currentItem.criticRating

            // Cálculo de calidad de video
            val mainVideoStream = videoStreams.firstOrNull()
            val videoWidth = mainVideoStream?.width ?: currentItem.width ?: 0
            val videoHeight = mainVideoStream?.height ?: currentItem.height ?: 0
            val videoResolutionText = when {
                videoWidth >= 3800 || videoHeight >= 2000 -> "4K UHD"
                videoWidth >= 1900 || videoHeight >= 1000 -> "1080p FHD"
                videoWidth >= 1200 || videoHeight >= 700 -> "720p HD"
                videoWidth > 0 -> "SD"
                else -> null
            }
            val videoCodecText = mainVideoStream?.codec?.uppercase()

            // Cálculo de calidad de audio
            val mainAudioStream = audioStreams.firstOrNull { it.index == selectedAudioIndex } ?: audioStreams.firstOrNull()
            val audioCodecText = when (mainAudioStream?.codec?.lowercase()) {
                "eac3" -> "Dolby Digital Plus"
                "ac3" -> "Dolby Digital"
                "dts" -> "DTS"
                "truehd" -> "Dolby TrueHD"
                "aac" -> "AAC"
                "flac" -> "FLAC"
                "mp3" -> "MP3"
                "opus" -> "Opus"
                null -> null
                else -> mainAudioStream?.codec?.uppercase()
            }
            val audioChannelsText = when {
                mainAudioStream?.channels == 8 || mainAudioStream?.channelLayout?.contains("7.1") == true -> "7.1"
                mainAudioStream?.channels == 6 || mainAudioStream?.channelLayout?.contains("5.1") == true -> "5.1"
                mainAudioStream?.channels == 2 -> "Estéreo"
                mainAudioStream?.channels == 1 -> "Mono"
                else -> null
            }

            val context = LocalContext.current
            LaunchedEffect(currentItem.id, currentItem.people, similarItems, episodes) {
                currentItem.people?.take(8)?.map {
                    apiClient.getPersonImageUrl(serverUrl, it.name, maxWidth = 160, imageTag = it.primaryImageTag)
                }?.let { prefetchImages(context, it, 160, 160) }

                if (similarItems.isNotEmpty()) {
                    prefetchImages(
                        context,
                        similarItems.take(8).map { apiClient.getPosterUrl(serverUrl, it.id, it.imageTags?.get("Primary"), maxWidth = 240) },
                        240,
                        360
                    )
                }
                if (episodes.isNotEmpty()) {
                    prefetchImages(
                        context,
                        episodes.take(8).map {
                            val tag = it.imageTags?.get("Primary") ?: it.backdropImageTags?.firstOrNull()
                            apiClient.getImageUrl(serverUrl, it.id, tag, maxWidth = 340)
                        },
                        340,
                        192
                    )
                }
            }

            // Backdrop cinematográfico
            AsyncImage(
                model = rememberFastImageRequest(backdropUrl, 720, 405),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(
                        when {
                            adaptiveProfile.isMobile && adaptiveProfile.isLandscape -> 200.dp
                            adaptiveProfile.isMobile -> 250.dp
                            else -> 380.dp
                        }
                    )
            )

            // Máscaras de gradientes oscuros para legibilidad
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.5f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.background
                            ),
                            startY = 0f,
                            endY = 1200f
                        )
                    )
            )

            val sectionHorizPadding = Modifier.padding(horizontal = adaptiveProfile.horizontalPadding)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .then(
                        if (adaptiveProfile.isMobile) {
                            Modifier
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .displayCutoutPadding()
                        } else Modifier
                    )
                    .padding(
                        top = when {
                            adaptiveProfile.isTv -> adaptiveProfile.tvSafeTopPadding
                            adaptiveProfile.isMobile && adaptiveProfile.isLandscape -> 68.dp
                            adaptiveProfile.isMobile -> 84.dp
                            else -> 160.dp
                        },
                        bottom = 48.dp
                    )
            ) {
                if (adaptiveProfile.isTv) {
                    Box(
                        modifier = Modifier
                            .then(sectionHorizPadding)
                            .padding(bottom = 24.dp)
                    ) {
                        AppBackButton(
                            onClick = onBack,
                            contentDescription = "Volver",
                            downFocusRequester = primaryFocusRequester,
                            modifier = Modifier.focusRequester(backButtonFocusRequester)
                        )
                    }
                }

                // ==========================================
                // CABECERA PRINCIPAL: PÓSTER + METADATOS
                // ==========================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(sectionHorizPadding),
                    verticalAlignment = Alignment.Top
                ) {
                    val posterWidth = when {
                        adaptiveProfile.isMobile && adaptiveProfile.screenWidthDp < 380.dp -> 96.dp
                        adaptiveProfile.isMobile -> 112.dp
                        else -> 135.dp
                    }
                    // Póster vertical (2:3) con sombra y bordes redondeados
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .width(posterWidth)
                            .aspectRatio(2f / 3f)
                    ) {
                        AsyncImage(
                            model = posterUrl,
                            contentDescription = currentItem.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(if (adaptiveProfile.isMobile) 14.dp else 20.dp))

                    // Columna de Título y Badges
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentItem.seriesName ?: currentItem.name,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = when {
                                    adaptiveProfile.isMobile && adaptiveProfile.screenWidthDp < 380.dp -> 20.sp
                                    adaptiveProfile.isMobile -> 22.sp
                                    else -> 28.sp
                                },
                                letterSpacing = (-0.5).sp
                            ),
                            color = Color.White
                        )

                        // Tagline si existe
                        currentItem.taglines?.firstOrNull()?.let { tagline ->
                            if (tagline.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "«$tagline»",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Metadatos básicos en fila
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Año
                            currentItem.productionYear?.let { year ->
                                Text(
                                    text = "$year",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }

                            // Duración
                            if (isSeries) {
                                if (seasons.isNotEmpty()) {
                                    Text(
                                        text = "${seasons.size} temp.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            } else if (currentItem.durationMinutes > 0) {
                                val hours = currentItem.durationMinutes / 60
                                val mins = currentItem.durationMinutes % 60
                                val durationStr = if (hours > 0) "${hours}h ${mins}m" else "${mins} min"
                                Text(
                                    text = durationStr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }

                            // Calificación oficial (e.g. PG-13, R)
                            currentItem.officialRating?.let { rating ->
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                    color = Color.Transparent
                                ) {
                                    Text(
                                        text = rating,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            // Badge IMDb oficial
                            if (!imdbId.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFFF5C518) // Amarillo IMDb oficial
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "IMDb",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Black,
                                                color = Color.Black
                                            )
                                        )
                                        if (communityRating != null && communityRating > 0f) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = String.format("%.1f", communityRating),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.Black
                                                )
                                            )
                                        }
                                    }
                                }
                            } else if (communityRating != null && communityRating > 0f) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFFFC107),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = String.format("%.1f", communityRating),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Géneros
                        currentItem.genres?.let { genreList ->
                            if (genreList.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    genreList.take(3).forEach { genre ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.White.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = genre,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.9f),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ==========================================
                // BADGES TÉCNICOS: CALIDAD DE VIDEO Y AUDIO
                // ==========================================
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(sectionHorizPadding)
                ) {
                    // Badge de Calidad de Video
                    if (videoResolutionText != null || videoCodecText != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF1E293B),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF3B82F6).copy(alpha = 0.5f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HighQuality,
                                    contentDescription = null,
                                    tint = Color(0xFF60A5FA),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                val vidStr = listOfNotNull(videoResolutionText, videoCodecText).joinToString(" • ")
                                Text(
                                    text = vidStr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF93C5FD)
                                )
                            }
                        }
                    }

                    // Badge de Calidad de Audio
                    if (audioCodecText != null || audioChannelsText != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF1E293B),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Audiotrack,
                                    contentDescription = null,
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                val audStr = listOfNotNull(audioCodecText, audioChannelsText).joinToString(" ")
                                Text(
                                    text = audStr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFA7F3D0)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ==========================================
                // BOTONES DE ACCIÓN: REPRODUCIR, FAVORITO, VISTO
                // ==========================================
                val resumeTicks = currentItem.userData?.playbackPositionTicks ?: 0L
                val resumeMs = resumeTicks / 10_000L

                val selectedAudioStream = audioStreams.firstOrNull { it.index == selectedAudioIndex }
                val audioLang = selectedAudioStream?.language
                val selectedSubStream = subtitleStreams.firstOrNull { it.index == selectedSubtitleIndex }
                val subLang = selectedSubStream?.language
                val isSubDisabled = (selectedSubtitleIndex == null)

                fun launchPlayback(posMs: Long) {
                    onPlay(currentItem, posMs, selectedAudioIndex, selectedSubtitleIndex, audioLang, subLang, isSubDisabled)
                }

                if (adaptiveProfile.isMobile) {
                    val fontScale = LocalDensity.current.fontScale
                    val isExtraNarrow = adaptiveProfile.screenWidthDp < 360.dp || fontScale > 1.25f
                    val mobileBtnPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

                    val onToggleFavorite: () -> Unit = {
                        val newFav = !isFavorite
                        isFavorite = newFav
                        coroutineScope.launch {
                            apiClient.markFavorite(serverUrl, token, userId, currentItem.id, newFav)
                        }
                    }
                    val onTogglePlayed: () -> Unit = {
                        val newPlayed = !isPlayed
                        isPlayed = newPlayed
                        coroutineScope.launch {
                            apiClient.markPlayed(serverUrl, token, userId, currentItem.id, newPlayed)
                        }
                    }

                    @Composable
                    fun FavoriteActionButton(modifier: Modifier = Modifier) {
                        OutlinedButton(
                            onClick = onToggleFavorite,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = mobileBtnPadding,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isFavorite) Color(0xFFFF4081).copy(alpha = 0.2f) else extendedColors.cardBackground
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isFavorite) Color(0xFFFF4081) else Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = modifier.heightIn(min = 46.dp)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFavorite) "En Favoritos" else "Agregar a Favoritos",
                                tint = if (isFavorite) Color(0xFFFF4081) else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFavorite) "En Favoritos" else "Favorito",
                                color = if (isFavorite) Color(0xFFFF4081) else Color.White,
                                fontWeight = if (isFavorite) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    @Composable
                    fun PlayedActionButton(modifier: Modifier = Modifier) {
                        OutlinedButton(
                            onClick = onTogglePlayed,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = mobileBtnPadding,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isPlayed) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else extendedColors.cardBackground
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isPlayed) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = modifier.heightIn(min = 46.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlayed) Icons.Default.CheckCircle else Icons.Default.CheckCircleOutline,
                                contentDescription = if (isPlayed) "Visto" else "Marcar como Visto",
                                tint = if (isPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPlayed) "Visto" else "Marcar visto",
                                color = if (isPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                fontWeight = if (isPlayed) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (adaptiveProfile.isLandscape) {
                        // En teléfono horizontal: botones organizados con FlowRow para que no se estiren ni se corten
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(sectionHorizPadding),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isSeries) {
                                val firstSeason = seasons.firstOrNull { it.indexNumber != 0 } ?: seasons.firstOrNull()
                                Button(
                                    onClick = {
                                        if (firstSeason != null) {
                                            onOpenSeason?.invoke(currentItem, firstSeason)
                                        } else {
                                            launchPlayback(0L)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 46.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (firstSeason != null) "Ver ${firstSeason.name}" else "Ver Serie",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else if (resumeMs > 15_000L) {
                                val minutes = resumeMs / 1000 / 60
                                Button(
                                    onClick = { launchPlayback(resumeMs) },
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 46.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Continuar ($minutes min)",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }

                                OutlinedButton(
                                    onClick = { launchPlayback(0L) },
                                    contentPadding = mobileBtnPadding,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 46.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Replay, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Inicio", color = Color.White, maxLines = 1)
                                }
                            } else {
                                Button(
                                    onClick = { launchPlayback(0L) },
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 46.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Reproducir",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            FavoriteActionButton()
                            PlayedActionButton()
                        }
                    } else {
                        // En teléfono vertical: acción principal destacada arriba y acciones secundarias adaptables abajo
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(sectionHorizPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isSeries) {
                                val firstSeason = seasons.firstOrNull { it.indexNumber != 0 } ?: seasons.firstOrNull()
                                Button(
                                    onClick = {
                                        if (firstSeason != null) {
                                            onOpenSeason?.invoke(currentItem, firstSeason)
                                        } else {
                                            launchPlayback(0L)
                                        }
                                    },
                                    contentPadding = mobileBtnPadding,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (firstSeason != null) "Ver ${firstSeason.name}" else "Ver Serie",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else if (resumeMs > 15_000L) {
                                val minutes = resumeMs / 1000 / 60
                                if (isExtraNarrow) {
                                    Button(
                                        onClick = { launchPlayback(resumeMs) },
                                        contentPadding = mobileBtnPadding,
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Continuar ($minutes min)",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { launchPlayback(0L) },
                                        contentPadding = mobileBtnPadding,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 46.dp)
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
                                            onClick = { launchPlayback(resumeMs) },
                                            contentPadding = mobileBtnPadding,
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Continuar ($minutes min)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { launchPlayback(0L) },
                                            contentPadding = mobileBtnPadding,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Replay, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(text = "Inicio", color = Color.White, fontSize = 13.sp, maxLines = 1)
                                        }
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { launchPlayback(0L) },
                                    contentPadding = mobileBtnPadding,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Reproducir",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            // Fila de acciones secundarias: Favorito + Visto
                            if (isExtraNarrow) {
                                FavoriteActionButton(modifier = Modifier.fillMaxWidth())
                                PlayedActionButton(modifier = Modifier.fillMaxWidth())
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FavoriteActionButton(modifier = Modifier.weight(1f))
                                    PlayedActionButton(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(sectionHorizPadding),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSeries) {
                            val firstSeason = seasons.firstOrNull { it.indexNumber != 0 } ?: seasons.firstOrNull()
                            val seriesBtnSource = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    if (firstSeason != null) {
                                        onOpenSeason?.invoke(currentItem, firstSeason)
                                    } else {
                                        launchPlayback(0L)
                                    }
                                },
                                interactionSource = seriesBtnSource,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .focusRequester(primaryFocusRequester)
                                    .onKeyEvent { keyEvent ->
                                        if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                            keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_UP
                                        ) {
                                            try {
                                                backButtonFocusRequester.requestFocus()
                                                true
                                            } catch (_: Exception) { false }
                                        } else false
                                    }
                                    .tvFocusBorder(
                                        interactionSource = seriesBtnSource,
                                        shape = RoundedCornerShape(10.dp),
                                        scaleOnFocus = 1.0f,
                                        isPrimaryFilled = true
                                    )
                            ) {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (firstSeason != null) "Ver ${firstSeason.name}" else "Ver Serie",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        } else {
                            if (resumeMs > 15_000L) {
                                val minutes = resumeMs / 1000 / 60
                                val continueBtnSource = remember { MutableInteractionSource() }
                                Button(
                                    onClick = { launchPlayback(resumeMs) },
                                    interactionSource = continueBtnSource,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .focusRequester(primaryFocusRequester)
                                        .onKeyEvent { keyEvent ->
                                            if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                                keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_UP
                                            ) {
                                                try {
                                                    backButtonFocusRequester.requestFocus()
                                                    true
                                                } catch (_: Exception) { false }
                                            } else false
                                        }
                                        .tvFocusBorder(
                                            interactionSource = continueBtnSource,
                                            shape = RoundedCornerShape(10.dp),
                                            scaleOnFocus = 1.02f,
                                            isPrimaryFilled = true
                                        )
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Continuar ($minutes min)",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val replayBtnSource = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = { launchPlayback(0L) },
                                    interactionSource = replayBtnSource,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .onKeyEvent { keyEvent ->
                                            if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                                keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_UP
                                            ) {
                                                try {
                                                    backButtonFocusRequester.requestFocus()
                                                    true
                                                } catch (_: Exception) { false }
                                            } else false
                                        }
                                        .tvFocusBorder(
                                            interactionSource = replayBtnSource,
                                            shape = RoundedCornerShape(10.dp),
                                            scaleOnFocus = 1.02f
                                        )
                                ) {
                                    Icon(imageVector = Icons.Default.Replay, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Inicio", color = Color.White)
                                }
                            } else {
                                val playBtnSource = remember { MutableInteractionSource() }
                                Button(
                                    onClick = { launchPlayback(0L) },
                                    interactionSource = playBtnSource,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .focusRequester(primaryFocusRequester)
                                        .onKeyEvent { keyEvent ->
                                            if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                                keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_UP
                                            ) {
                                                try {
                                                    backButtonFocusRequester.requestFocus()
                                                    true
                                                } catch (_: Exception) { false }
                                            } else false
                                        }
                                        .tvFocusBorder(
                                            interactionSource = playBtnSource,
                                            shape = RoundedCornerShape(10.dp),
                                            scaleOnFocus = 1.0f,
                                            isPrimaryFilled = true
                                        )
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Reproducir",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        // Botón Favorito
                        val favBtnSource = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = {
                                val newFav = !isFavorite
                                isFavorite = newFav
                                coroutineScope.launch {
                                    apiClient.markFavorite(serverUrl, token, userId, currentItem.id, newFav)
                                }
                            },
                            interactionSource = favBtnSource,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isFavorite) Color(0xFFFF4081).copy(alpha = 0.2f) else extendedColors.cardBackground
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isFavorite) Color(0xFFFF4081) else Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .onKeyEvent { keyEvent ->
                                    if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_UP
                                    ) {
                                        try {
                                            backButtonFocusRequester.requestFocus()
                                            true
                                        } catch (_: Exception) { false }
                                    } else false
                                }
                                .tvFocusBorder(
                                    interactionSource = favBtnSource,
                                    shape = RoundedCornerShape(10.dp),
                                    scaleOnFocus = 1.02f
                                )
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFavorite) "En Favoritos" else "Agregar a Favoritos",
                                tint = if (isFavorite) Color(0xFFFF4081) else Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFavorite) "En Favoritos" else "Favorito",
                                color = if (isFavorite) Color(0xFFFF4081) else Color.White,
                                fontWeight = if (isFavorite) FontWeight.Bold else FontWeight.Normal
                            )
                        }

                        // Botón Visto / No Visto
                        val watchedBtnSource = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = {
                                val newPlayed = !isPlayed
                                isPlayed = newPlayed
                                coroutineScope.launch {
                                    apiClient.markPlayed(serverUrl, token, userId, currentItem.id, newPlayed)
                                }
                            },
                            interactionSource = watchedBtnSource,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isPlayed) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else extendedColors.cardBackground
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isPlayed) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .onKeyEvent { keyEvent ->
                                    if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_UP
                                    ) {
                                        try {
                                            backButtonFocusRequester.requestFocus()
                                            true
                                        } catch (_: Exception) { false }
                                    } else false
                                }
                                .tvFocusBorder(
                                    interactionSource = watchedBtnSource,
                                    shape = RoundedCornerShape(10.dp),
                                    scaleOnFocus = 1.02f
                                )
                        ) {
                            Icon(
                                imageVector = if (isPlayed) Icons.Default.CheckCircle else Icons.Default.CheckCircleOutline,
                                contentDescription = if (isPlayed) "Visto" else "Marcar como Visto",
                                tint = if (isPlayed) MaterialTheme.colorScheme.primary else Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPlayed) "Visto" else "Marcar visto",
                                color = if (isPlayed) MaterialTheme.colorScheme.primary else Color.White,
                                fontWeight = if (isPlayed) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ==========================================
                // SELECTORES DE PISTAS: AUDIO Y SUBTÍTULOS
                // ==========================================
                if (!isSeries && (audioStreams.isNotEmpty() || subtitleStreams.isNotEmpty())) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(sectionHorizPadding)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Selector de Idioma de Audio
                            if (audioStreams.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Audiotrack,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Idioma de Audio",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    items(audioStreams) { stream ->
                                        val isSelected = stream.index == selectedAudioIndex
                                        val langLabel = stream.displayLanguage
                                            ?: stream.language?.uppercase()
                                            ?: "Audio ${stream.index ?: 0}"
                                        val codecExtra = listOfNotNull(stream.codec?.uppercase(), stream.channelLayout).joinToString(" ")
                                        val fullLabel = if (codecExtra.isNotBlank()) "$langLabel ($codecExtra)" else langLabel

                                        TrackOptionPill(
                                            label = fullLabel,
                                            isSelected = isSelected,
                                            onClick = { selectedAudioIndex = stream.index }
                                        )
                                    }
                                }
                            }

                            // Selector de Subtítulos
                            if (subtitleStreams.isNotEmpty()) {
                                if (audioStreams.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    Spacer(modifier = Modifier.height(12.dp))
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Subtitles,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Subtítulos",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    item {
                                        TrackOptionPill(
                                            label = "Desactivados",
                                            isSelected = selectedSubtitleIndex == null,
                                            onClick = { selectedSubtitleIndex = null }
                                        )
                                    }

                                    items(subtitleStreams) { stream ->
                                        val isSelected = stream.index == selectedSubtitleIndex
                                        val subLabel = stream.displayTitle
                                            ?: stream.displayLanguage
                                            ?: stream.language?.uppercase()
                                            ?: "Sub ${stream.index ?: 0}"

                                        TrackOptionPill(
                                            label = subLabel,
                                            isSelected = isSelected,
                                            onClick = { selectedSubtitleIndex = stream.index }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }

                // ==========================================
                // SINOPSIS
                // ==========================================
                if (!currentItem.overview.isNullOrBlank()) {
                    Text(
                        text = "Sinopsis",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = sectionHorizPadding
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = currentItem.overview,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = sectionHorizPadding
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // ==========================================
                // SECCIÓN DE TEMPORADAS (PARA SERIES: CON PORTADA)
                // ==========================================
                if (isSeries && seasons.isNotEmpty()) {
                    Text(
                        text = "Temporadas",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = sectionHorizPadding
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = adaptiveProfile.horizontalPadding, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(seasons, key = { it.id }) { seasonItem ->
                            val isSelected = seasonItem.id == (selectedSeason?.id ?: seasons.firstOrNull()?.id)
                            SeasonPosterCard(
                                season = seasonItem,
                                series = currentItem,
                                isSelected = isSelected,
                                serverUrl = serverUrl,
                                apiClient = apiClient,
                                onClick = {
                                    selectedSeason = seasonItem
                                    onOpenSeason?.invoke(currentItem, seasonItem)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                }

                // ==========================================
                // CAPÍTULOS DE LA SERIE (ACCESO DIRECTO)
                // ==========================================
                if (isSeries) {
                    val activeSeason = selectedSeason ?: seasons.firstOrNull()
                    val seasonTitle = activeSeason?.name ?: "Temporada"
                    Text(
                        text = "Capítulos de $seasonTitle",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = sectionHorizPadding
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (isLoadingEpisodes) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else if (episodes.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(horizontal = adaptiveProfile.horizontalPadding, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(episodes, key = { it.id }) { ep ->
                                EpisodeRowCard(
                                    episode = ep,
                                    serverUrl = serverUrl,
                                    apiClient = apiClient,
                                    onClick = {
                                        val epResumeTicks = ep.userData?.playbackPositionTicks ?: 0L
                                        val epResumeMs = epResumeTicks / 10_000L
                                        onPlay(ep, epResumeMs, selectedAudioIndex, selectedSubtitleIndex, null, null, false)
                                    }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "No hay capítulos disponibles",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = sectionHorizPadding
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                }

                // ==========================================
                // REPARTO (CAST & CREW - CON FOTOS)
                // ==========================================
                val relevantPeople = currentItem.people?.filter { it.type == "Actor" || it.type == "Director" } ?: emptyList()
                if (relevantPeople.isNotEmpty()) {
                    Text(
                        text = "Reparto",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = sectionHorizPadding
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = adaptiveProfile.horizontalPadding, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(relevantPeople) { person ->
                            PersonCard(
                                person = person,
                                serverUrl = serverUrl,
                                apiClient = apiClient
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                }

                // ==========================================
                // TÍTULOS SIMILARES / RECOMENDADOS (SERIES O PELÍCULAS)
                // ==========================================
                if (isLoadingSimilar) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (similarItems.isNotEmpty()) {
                    Text(
                        text = if (isSeries) "Series Similares" else "Películas Similares",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = sectionHorizPadding
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(horizontal = adaptiveProfile.horizontalPadding, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(similarItems, key = { it.id }) { similarItem ->
                            SimilarMovieCard(
                                item = similarItem,
                                serverUrl = serverUrl,
                                onClick = { onItemClick(similarItem) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // Botón volver superior flotante para pantallas táctiles (en TV va al inicio de la columna para no tapar contenido al desplazarse)
        if (!adaptiveProfile.isTv) {
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .then(if (adaptiveProfile.isMobile) Modifier.displayCutoutPadding() else Modifier)
                    .padding(
                        start = adaptiveProfile.horizontalPadding,
                        top = 14.dp
                    )
                    .zIndex(10f)
                    .align(Alignment.TopStart)
            ) {
                AppBackButton(
                    onClick = onBack,
                    contentDescription = "Volver",
                    downFocusRequester = primaryFocusRequester,
                    modifier = Modifier.focusRequester(backButtonFocusRequester)
                )
            }
        }
    }
}

@Composable
private fun TrackOptionPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(targetValue = if (isFocused) 1.04f else 1.0f, label = "trackPillScale")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isFocused -> Color.White.copy(alpha = 0.22f)
            else -> Color.White.copy(alpha = 0.08f)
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
            .clip(RoundedCornerShape(16.dp))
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
            fontSize = 13.sp,
            fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun PersonCard(
    person: PersonInfo,
    serverUrl: String,
    apiClient: JellyfinApiClient
) {
    val photoUrl = apiClient.getPersonImageUrl(
        serverUrl = serverUrl,
        personName = person.name,
        maxWidth = 160,
        imageTag = person.primaryImageTag
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(90.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(36.dp)
            )

            AsyncImage(
                model = rememberFastImageRequest(photoUrl, 160, 160),
                contentDescription = person.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = person.name,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        val roleOrType = person.role ?: if (person.type == "Director") "Director" else ""
        if (roleOrType.isNotBlank()) {
            Text(
                text = roleOrType,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SimilarMovieCard(
    item: JellyfinItem,
    serverUrl: String,
    onClick: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "similarCardScale"
    )
    val posterTag = item.imageTags?.get("Primary")
    val tagQuery = if (!posterTag.isNullOrEmpty()) "&tag=$posterTag" else ""
    val posterUrl = "${serverUrl.trimEnd('/')}/Items/${item.id}/Images/Primary?maxWidth=240&quality=74&format=Webp&EnableImageEnhancers=false$tagQuery"
    val rating = item.communityRating

    Column(
        modifier = Modifier
            .zIndex(if (isFocused) 2f else 0f)
            .width(115.dp)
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
        Card(
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
            border = if (isFocused) BorderStroke(2.5.dp, extendedColors.focusBorderColor) else null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (rating != null && rating > 0f) {
                    Surface(
                        shape = RoundedCornerShape(bottomStart = 6.dp),
                        color = Color.Black.copy(alpha = 0.75f),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = String.format("%.1f", rating),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.name,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (isFocused) MaterialTheme.colorScheme.primary else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        item.productionYear?.let { year ->
            Text(
                text = year.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EpisodeRowCard(
    episode: JellyfinItem,
    serverUrl: String,
    apiClient: JellyfinApiClient,
    onClick: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "episodeRowCardScale"
    )
    val thumbTag = episode.imageTags?.get("Primary") ?: episode.backdropImageTags?.firstOrNull()
    val thumbUrl = apiClient.getImageUrl(serverUrl, episode.id, thumbTag, maxWidth = 340)
    val progress = episode.playbackPositionPercent
    val isPlayed = episode.userData?.played == true

    Column(
        modifier = Modifier
            .zIndex(if (isFocused) 2f else 0f)
            .width(180.dp)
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
        Card(
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
            border = if (isFocused) BorderStroke(2.5.dp, extendedColors.focusBorderColor) else null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = rememberFastImageRequest(thumbUrl, 340, 192),
                    contentDescription = episode.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Número de Episodio (Top-Start)
                Surface(
                    shape = RoundedCornerShape(bottomEnd = 6.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = "E${episode.indexNumber ?: 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Duración (Bottom-Right)
                if (episode.durationMinutes > 0) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 4.dp),
                        color = Color.Black.copy(alpha = 0.7f),
                        modifier = Modifier.align(Alignment.BottomEnd)
                    ) {
                        Text(
                            text = "${episode.durationMinutes}m",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                // Badge Visto (Top-End)
                if (isPlayed) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Visto",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(2.dp)
                                .size(12.dp)
                        )
                    }
                }

                // Barra de progreso
                if (progress > 0.02f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.3f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "${episode.indexNumber ?: 1}. ${episode.name}",
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (isFocused) MaterialTheme.colorScheme.primary else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SeasonPosterCard(
    season: JellyfinItem,
    series: JellyfinItem,
    isSelected: Boolean = false,
    serverUrl: String,
    apiClient: JellyfinApiClient,
    onClick: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "seasonCardScale"
    )
    val posterTag = season.imageTags?.get("Primary") ?: series.imageTags?.get("Primary")
    val posterUrl = if (posterTag != null) {
        val targetId = if (season.imageTags?.containsKey("Primary") == true) season.id else series.id
        apiClient.getImageUrl(serverUrl, targetId, posterTag, maxWidth = 260)
    } else {
        apiClient.getPosterUrl(serverUrl, series.id, series.imageTags?.get("Primary"))
    }

    Column(
        modifier = Modifier
            .zIndex(if (isFocused) 2f else 0f)
            .width(140.dp)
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
        Card(
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
            border = when {
                isFocused -> BorderStroke(2.5.dp, extendedColors.focusBorderColor)
                isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                else -> null
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = season.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                            )
                        )
                )

                val epCount = season.childCount
                if (epCount != null && epCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 8.dp),
                        color = Color.Black.copy(alpha = 0.8f),
                        modifier = Modifier.align(Alignment.BottomEnd)
                    ) {
                        Text(
                            text = "$epCount eps",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = season.name,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 13.sp
            ),
            color = when {
                isFocused -> extendedColors.focusBorderColor
                isSelected -> MaterialTheme.colorScheme.primary
                else -> Color.White
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
