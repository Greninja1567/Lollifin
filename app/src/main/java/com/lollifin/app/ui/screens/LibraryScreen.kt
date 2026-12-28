package com.lollifin.app.ui.screens

import android.view.KeyEvent as NativeKeyEvent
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.cache.AppDiskCache
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.theme.LocalLollifinColors
import com.lollifin.app.ui.common.AppBackButton
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import com.lollifin.app.ui.common.tvFocusBorder
import com.lollifin.app.ui.common.tvFocusable
import com.lollifin.app.util.prefetchImages
import com.lollifin.app.util.rememberFastImageRequest
import kotlinx.serialization.Serializable

enum class LibrarySortOption(val displayName: String, val sortBy: String, val sortOrder: String) {
    NAME_ASC("Nombre (A-Z)", "SortName", "Ascending"),
    NAME_DESC("Nombre (Z-A)", "SortName", "Descending"),
    YEAR_DESC("Año (Más recientes)", "ProductionYear", "Descending"),
    RATING_DESC("Calificación", "CommunityRating", "Descending"),
    DATE_ADDED_DESC("Añadidos recientemente", "DateCreated", "Descending")
}

enum class LibraryViewMode {
    GRID,
    LIST
}

@Serializable
private data class LibraryCacheEntry(
    val items: List<JellyfinItem>,
    val totalRecordCount: Int
)

private val librarySessionCache = mutableMapOf<String, LibraryCacheEntry>()

@Composable
fun LibraryScreen(
    library: JellyfinItem,
    serverUrl: String,
    token: String,
    userId: String,
    apiClient: JellyfinApiClient,
    onBack: () -> Unit,
    onItemClick: (JellyfinItem) -> Unit,
    onPlay: (JellyfinItem, Long) -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val adaptiveProfile = rememberWindowAdaptiveProfile()

    val isLiveTv = library.collectionType == "livetv" || library.type == "LiveTv" || library.name.contains("TV en Vivo", ignoreCase = true)
    val isSeriesLibrary = library.collectionType == "tvshows" ||
        library.name.contains("series", ignoreCase = true) ||
        library.name.contains("anime", ignoreCase = true) ||
        library.name.contains("dorama", ignoreCase = true) ||
        library.name.contains("novela", ignoreCase = true)

    var searchQuery by remember { mutableStateOf("") }
    var isSearchVisible by remember { mutableStateOf(false) }
    var selectedSort by remember { mutableStateOf(LibrarySortOption.NAME_ASC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf(LibraryViewMode.GRID) }
    val firstItemFocusRequester = remember { FocusRequester() }

    val cacheKey = remember(serverUrl, userId, library.id, selectedSort, isLiveTv) {
        "${serverUrl.trimEnd('/')}|$userId|${library.id}|${selectedSort.name}|$isLiveTv"
    }
    val initialCached = remember(cacheKey) {
        librarySessionCache[cacheKey] ?: if (isLiveTv) {
            apiClient.getCachedLiveTvChannels(serverUrl, userId)?.let {
                LibraryCacheEntry(it, it.size)
            }
        } else null
    }

    var itemsList by remember(cacheKey) { mutableStateOf(initialCached?.items ?: emptyList()) }
    var totalCountHint by remember(cacheKey) { mutableStateOf(initialCached?.totalRecordCount ?: 0) }
    var isLoading by remember(cacheKey) { mutableStateOf(initialCached?.items.isNullOrEmpty()) }
    var isLoadingMore by remember(cacheKey) { mutableStateOf(false) }

    fun loadContent() {
        isLoading = true
        if (isLiveTv) {
            kotlinx.coroutines.GlobalScope.let {
                // We load channels in LaunchedEffect
            }
        }
    }

    LaunchedEffect(cacheKey) {
        if (initialCached == null && !isLiveTv) {
            AppDiskCache.read<LibraryCacheEntry>("lib|$cacheKey")?.let { diskEntry ->
                if (diskEntry.items.isNotEmpty() && itemsList.isEmpty()) {
                    librarySessionCache[cacheKey] = diskEntry
                    itemsList = diskEntry.items
                    totalCountHint = diskEntry.totalRecordCount
                    isLoading = false
                }
            }
        }
        val hadWarmCache = itemsList.isNotEmpty()
        if (!hadWarmCache) {
            isLoading = true
        }
        if (isLiveTv) {
            while (true) {
                val channelsResult = apiClient.getLiveTvChannels(serverUrl, token, userId)
                val loaded = channelsResult.getOrNull()
                if (loaded != null) {
                    itemsList = loaded
                    totalCountHint = loaded.size
                    librarySessionCache[cacheKey] = LibraryCacheEntry(loaded, loaded.size)
                }
                isLoading = false
                kotlinx.coroutines.delay(60_000L)
            }
        } else {
            val includeType = when {
                isSeriesLibrary -> "Series"
                library.collectionType == "movies" -> "Movie"
                else -> null
            }
            val pageSizeFirst = 60
            val pageSizeNext = 180
            val firstPage = apiClient.getLibraryItemsPage(
                serverUrl = serverUrl,
                token = token,
                userId = userId,
                parentId = library.id,
                sortBy = selectedSort.sortBy,
                sortOrder = selectedSort.sortOrder,
                includeItemTypes = includeType,
                startIndex = 0,
                limit = pageSizeFirst,
                includeOverview = true
            ).getOrNull()

            if (firstPage != null) {
                val total = firstPage.totalRecordCount.coerceAtLeast(firstPage.items.size)
                totalCountHint = total
                if (!hadWarmCache || firstPage.items.size >= total) {
                    itemsList = firstPage.items
                    val entry = LibraryCacheEntry(firstPage.items, total)
                    librarySessionCache[cacheKey] = entry
                    if (firstPage.items.size >= total) {
                        AppDiskCache.write("lib|$cacheKey", entry)
                    }
                }
                isLoading = false

                // Si la biblioteca tiene más elementos, cargar el resto progresivamente en segundo plano
                if (firstPage.items.size < total && firstPage.items.isNotEmpty()) {
                    isLoadingMore = true
                    val accumulated = firstPage.items.toMutableList()
                    var nextStart = pageSizeFirst
                    while (nextStart < total) {
                        val nextPage = apiClient.getLibraryItemsPage(
                            serverUrl = serverUrl,
                            token = token,
                            userId = userId,
                            parentId = library.id,
                            sortBy = selectedSort.sortBy,
                            sortOrder = selectedSort.sortOrder,
                            includeItemTypes = includeType,
                            startIndex = nextStart,
                            limit = pageSizeNext,
                            includeOverview = true
                        ).getOrNull() ?: break
                        if (nextPage.items.isEmpty()) break
                        accumulated.addAll(nextPage.items)
                        nextStart += pageSizeNext
                        if (!hadWarmCache) {
                            itemsList = accumulated.toList()
                        }
                    }
                    val finalList = accumulated.distinctBy { it.id }
                    itemsList = finalList
                    val entry = LibraryCacheEntry(finalList, total)
                    librarySessionCache[cacheKey] = entry
                    AppDiskCache.write("lib|$cacheKey", LibraryCacheEntry(finalList.take(180), total))
                    isLoadingMore = false
                }
            } else {
                isLoading = false
            }
        }
    }

    val context = LocalContext.current
    LaunchedEffect(itemsList.size, isLiveTv) {
        if (itemsList.isNotEmpty()) {
            val urls = itemsList.take(24).map { item ->
                val tag = item.imageTags?.get("Primary")
                val tagQuery = if (!tag.isNullOrEmpty()) "&tag=$tag" else ""
                val w = if (isLiveTv) 180 else 240
                "${serverUrl.trimEnd('/')}/Items/${item.id}/Images/Primary?maxWidth=$w&quality=74&format=Webp&EnableImageEnhancers=false$tagQuery"
            }
            if (isLiveTv) {
                prefetchImages(context, urls, 180, 180)
            } else {
                prefetchImages(context, urls, 240, 360)
            }
        }
    }

    val filteredItems = remember(itemsList, searchQuery, library.name, library.id) {
        val baseList = itemsList.filter { item ->
            item.id != library.id &&
            !item.name.trim().equals(library.name.trim(), ignoreCase = true) &&
            item.type != "CollectionFolder" &&
            item.type != "UserView" &&
            item.type != "Season" &&
            item.type != "Episode"
        }
        if (searchQuery.isBlank()) baseList
        else baseList.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    LaunchedEffect(filteredItems.size, isLoading) {
        if (!isLoading && filteredItems.isNotEmpty() && adaptiveProfile.isTv) {
            kotlinx.coroutines.delay(150)
            try {
                firstItemFocusRequester.requestFocus()
            } catch (e: Exception) {
                // Focus requester may not be attached yet
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ==========================================
        // BARRA SUPERIOR
        // ==========================================
        Surface(
            color = MaterialTheme.colorScheme.background,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = adaptiveProfile.horizontalPadding,
                        top = if (adaptiveProfile.isTv) adaptiveProfile.tvSafeTopPadding else 12.dp,
                        end = adaptiveProfile.horizontalPadding,
                        bottom = 12.dp
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AppBackButton(
                        onClick = onBack,
                        contentDescription = "Volver",
                        backgroundColor = Color.White.copy(alpha = 0.12f),
                        downFocusRequester = firstItemFocusRequester
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = library.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isLoading -> "Cargando catálogo..."
                                isLoadingMore && totalCountHint > filteredItems.size ->
                                    "${filteredItems.size} de $totalCountHint títulos (cargando...)"
                                else -> "${filteredItems.size} títulos disponibles"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    val topBarActionDownModifier = Modifier.onKeyEvent { keyEvent ->
                        if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                            keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_DOWN
                        ) {
                            try {
                                firstItemFocusRequester.requestFocus()
                                true
                            } catch (_: Exception) { false }
                        } else false
                    }

                    // Botón Buscar
                    val searchBtnSource = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = { isSearchVisible = !isSearchVisible },
                        interactionSource = searchBtnSource,
                        modifier = Modifier
                            .then(topBarActionDownModifier)
                            .tvFocusBorder(interactionSource = searchBtnSource, shape = CircleShape, scaleOnFocus = 1.06f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar",
                            tint = if (isSearchVisible || searchQuery.isNotEmpty()) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }

                    // Botón Ordenar (Solo para Películas / Series)
                    if (!isLiveTv) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Box {
                            val sortBtnSource = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = { showSortMenu = true },
                                interactionSource = sortBtnSource,
                                modifier = Modifier
                                    .then(topBarActionDownModifier)
                                    .tvFocusBorder(interactionSource = sortBtnSource, shape = CircleShape, scaleOnFocus = 1.06f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sort,
                                    contentDescription = "Ordenar",
                                    tint = Color.White
                                )
                            }

                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                modifier = Modifier.background(extendedColors.cardBackground)
                            ) {
                                LibrarySortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.displayName,
                                                color = if (option == selectedSort) MaterialTheme.colorScheme.primary else Color.White,
                                                fontWeight = if (option == selectedSort) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            selectedSort = option
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // Botón Alternar Cuadrícula / Lista
                        val viewModeBtnSource = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                viewMode = if (viewMode == LibraryViewMode.GRID) LibraryViewMode.LIST else LibraryViewMode.GRID
                            },
                            interactionSource = viewModeBtnSource,
                            modifier = Modifier
                                .then(topBarActionDownModifier)
                                .tvFocusBorder(interactionSource = viewModeBtnSource, shape = CircleShape, scaleOnFocus = 1.06f)
                        ) {
                            Icon(
                                imageVector = if (viewMode == LibraryViewMode.GRID) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                contentDescription = if (viewMode == LibraryViewMode.GRID) "Cambiar a vista en lista" else "Cambiar a vista en cuadrícula",
                                tint = if (viewMode == LibraryViewMode.LIST) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                    }
                }

                // Campo de Búsqueda Desplegable
                if (isSearchVisible) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar en ${library.name}...", color = Color.White.copy(alpha = 0.4f)) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar", tint = Color.White)
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = extendedColors.cardBackground,
                            unfocusedContainerColor = extendedColors.cardBackground,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // ==========================================
        // CONTENIDO: GRID DE PELÍCULAS / SERIES O CANALES
        // ==========================================
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (searchQuery.isNotEmpty()) "No se encontraron resultados para \"$searchQuery\"" else "Esta biblioteca no contiene elementos.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (isLiveTv) {
            // Lista de Canales de TV en Vivo (Wholphin Style)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = (adaptiveProfile.gridMinSize + 25.dp).coerceAtLeast(150.dp)),
                contentPadding = PaddingValues(horizontal = adaptiveProfile.horizontalPadding, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = filteredItems,
                    key = { _, channel -> channel.id },
                    contentType = { _, _ -> "live_channel" }
                ) { index, channel ->
                    LiveTvChannelCard(
                        channel = channel,
                        serverUrl = serverUrl,
                        modifier = if (index == 0) Modifier.focusRequester(firstItemFocusRequester) else Modifier,
                        onPlay = { onPlay(channel, 0L) }
                    )
                }
            }
        } else if (viewMode == LibraryViewMode.GRID) {
            // Cuadrícula Wholphin de Pósters para Películas y Series
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = adaptiveProfile.gridMinSize),
                contentPadding = PaddingValues(horizontal = adaptiveProfile.horizontalPadding, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = filteredItems,
                    key = { _, item -> item.id },
                    contentType = { _, _ -> "poster_grid" }
                ) { index, item ->
                    WholphinPosterCard(
                        item = item,
                        serverUrl = serverUrl,
                        modifier = if (index == 0) Modifier.focusRequester(firstItemFocusRequester) else Modifier,
                        onClick = { onItemClick(item) }
                    )
                }
            }
        } else {
            // Vista en Lista Wholphin para Películas y Series
            LazyColumn(
                contentPadding = PaddingValues(horizontal = adaptiveProfile.horizontalPadding, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = filteredItems,
                    key = { _, item -> item.id },
                    contentType = { _, _ -> "poster_list" }
                ) { index, item ->
                    WholphinMovieListItem(
                        item = item,
                        serverUrl = serverUrl,
                        modifier = if (index == 0) Modifier.focusRequester(firstItemFocusRequester) else Modifier,
                        onClick = { onItemClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WholphinMovieListItem(
    item: JellyfinItem,
    serverUrl: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val tag = item.imageTags?.get("Primary")
    val tagQuery = if (!tag.isNullOrEmpty()) "&tag=$tag" else ""
    val posterUrl = "${serverUrl.trimEnd('/')}/Items/${item.id}/Images/Primary?maxWidth=200&quality=74&format=Webp&EnableImageEnhancers=false$tagQuery"
    val posterRequest = rememberFastImageRequest(posterUrl, 200, 300)
    val isPlayed = item.userData?.played == true
    val isFavorite = item.userData?.isFavorite == true
    val rating = item.communityRating

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
        modifier = modifier
            .fillMaxWidth()
            .tvFocusable(
                shape = RoundedCornerShape(10.dp),
                scaleOnFocus = 1.015f,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Póster vertical (2:3)
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
            ) {
                AsyncImage(
                    model = posterRequest,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (isPlayed) {
                    Surface(
                        shape = RoundedCornerShape(bottomEnd = 4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Visto",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(3.dp)
                                .size(10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Información detallada
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (isFavorite) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Favorito",
                            tint = Color(0xFFFF4081),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Fila con Año, Duración, Rating
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item.productionYear?.let { year ->
                        Text(
                            text = year.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (item.durationMinutes > 0) {
                        val hours = item.durationMinutes / 60
                        val mins = item.durationMinutes % 60
                        val durationStr = if (hours > 0) "${hours}h ${mins}m" else "${mins} min"
                        Text(
                            text = durationStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }

                    if (rating != null && rating > 0f) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = String.format("%.1f", rating),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

                // Géneros
                item.genres?.let { genres ->
                    if (genres.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = genres.take(3).joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.5f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Sinopsis breve
                if (!item.overview.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.overview,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun WholphinPosterCard(
    item: JellyfinItem,
    serverUrl: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "wholphinPosterScale"
    )
    val tag = item.imageTags?.get("Primary")
    val tagQuery = if (!tag.isNullOrEmpty()) "&tag=$tag" else ""
    val posterUrl = "${serverUrl.trimEnd('/')}/Items/${item.id}/Images/Primary?maxWidth=240&quality=74&format=Webp&EnableImageEnhancers=false$tagQuery"
    val posterRequest = rememberFastImageRequest(posterUrl, 240, 360)
    val isPlayed = item.userData?.played == true
    val rating = item.communityRating

    Column(
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .fillMaxWidth()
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
                    model = posterRequest,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Badge de calificación (Superior Derecha)
                if (rating != null && rating > 0f) {
                    Surface(
                        shape = RoundedCornerShape(bottomStart = 6.dp),
                        color = Color.Black.copy(alpha = 0.75f),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = String.format("%.1f", rating),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                }

                // Badge de Visto (Superior Izquierda)
                if (isPlayed) {
                    Surface(
                        shape = RoundedCornerShape(bottomEnd = 6.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Visto",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.name,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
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
private fun LiveTvChannelCard(
    channel: JellyfinItem,
    serverUrl: String,
    modifier: Modifier = Modifier,
    onPlay: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val tag = channel.imageTags?.get("Primary")
    val tagQuery = if (!tag.isNullOrEmpty()) "&tag=$tag" else ""
    val logoUrl = "${serverUrl.trimEnd('/')}/Items/${channel.id}/Images/Primary?maxWidth=180&quality=74&format=Webp&EnableImageEnhancers=false$tagQuery"

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
        modifier = modifier
            .fillMaxWidth()
            .tvFocusable(
                shape = RoundedCornerShape(12.dp),
                scaleOnFocus = 1.04f,
                onClick = onPlay
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                if (!channel.imageTags.isNullOrEmpty()) {
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.LiveTv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = channel.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            channel.currentProgram?.name?.takeIf { it.isNotBlank() }?.let { programName ->
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = programName,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Ver en Vivo",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

