package com.lollifin.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.model.ItemCounts
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.data.model.ServerStatistics
import com.lollifin.app.data.model.SessionInfo
import com.lollifin.app.data.model.SystemInfoFull
import com.lollifin.app.theme.LocalLollifinColors
import com.lollifin.app.ui.common.AppBackButton
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    serverUrl: String,
    token: String,
    apiClient: JellyfinApiClient,
    onBack: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val adaptiveProfile = rememberWindowAdaptiveProfile()

    var systemInfo by remember { mutableStateOf<SystemInfoFull?>(null) }
    var itemCounts by remember { mutableStateOf(ItemCounts()) }
    var sessions by remember { mutableStateOf<List<SessionInfo>>(emptyList()) }
    var statistics by remember { mutableStateOf<ServerStatistics?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    // Diálogos de confirmación
    var showRestartDialog by remember { mutableStateOf(false) }
    var showShutdownDialog by remember { mutableStateOf(false) }
    var isExecutingAction by remember { mutableStateOf(false) }

    fun refreshAll() {
        scope.launch {
            val sysResult = apiClient.getSystemInfo(serverUrl, token)
            val countsResult = apiClient.getItemCounts(serverUrl, token)
            val sessResult = apiClient.getActiveSessions(serverUrl, token)
            val statsResult = apiClient.getServerStatistics(serverUrl, token)

            systemInfo = sysResult.getOrNull()
            itemCounts = countsResult.getOrDefault(ItemCounts())
            sessions = sessResult.getOrDefault(emptyList())
            statistics = statsResult.getOrNull()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        isLoading = true
        refreshAll()

        // Polling para actualizar sesiones activas periódicamente cada 6 segundos
        while (isActive) {
            delay(6000)
            val sessResult = apiClient.getActiveSessions(serverUrl, token)
            sessions = sessResult.getOrDefault(sessions)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = adaptiveProfile.horizontalPadding, vertical = 20.dp)
    ) {
        // ==========================================
        // 1. BARRA SUPERIOR
        // ==========================================
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
        ) {
            AppBackButton(
                onClick = onBack,
                contentDescription = "Volver"
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Panel de control",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = systemInfo?.serverName ?: "Jellyfin Server",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = { refreshAll() }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Actualizar",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            // ==========================================
            // 2. BOTONES DE ACCIÓN PRINCIPAL (Idénticos a la referencia)
            // ==========================================
            // Botón 1: Escanear todas las bibliotecas (Cyan / Primario)
            Button(
                onClick = {
                    isExecutingAction = true
                    scope.launch {
                        val res = apiClient.refreshLibraries(serverUrl, token)
                        isExecutingAction = false
                        res.onSuccess {
                            Toast.makeText(context, "Escaneo de bibliotecas iniciado", Toast.LENGTH_SHORT).show()
                        }.onFailure { ex ->
                            Toast.makeText(context, "Error: ${ex.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                enabled = !isExecutingAction,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00A4DC),
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Escanear todas las bibliotecas",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Botón 2: Reiniciar (Rojo)
            Button(
                onClick = { showRestartDialog = true },
                enabled = !isExecutingAction,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC62828),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reiniciar",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Botón 3: Apagar (Rojo Oscuro)
            Button(
                onClick = { showShutdownDialog = true },
                enabled = !isExecutingAction,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFB71C1C),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PowerSettingsNew,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Apagar",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ==========================================
            // 3. TARJETAS DE CONTEO DE BIBLIOTECA
            // ==========================================
            // Tarjeta: Películas
            Card(
                colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Películas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${itemCounts.movieCount}",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tarjeta: Series y Episodios
            Card(
                colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                        Column {
                            Text(
                                text = "Series",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${itemCounts.seriesCount}",
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }

                        Column {
                            Text(
                                text = "Episodios",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${itemCounts.episodeCount}",
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // ==========================================
            // 4. DISPOSITIVOS / SESIONES ACTIVAS (Idéntico a la referencia)
            // ==========================================
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Text(
                    text = "Dispositivos (${sessions.size})",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.6f)
                )
            }

            var showAllDevices by remember { mutableStateOf(false) }
            val (playingSessions, idleSessions) = sessions.partition { it.nowPlayingItem != null }

            if (sessions.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No hay dispositivos conectados en este momento.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Reproducciones activas (con fondo de póster y controles)
                    playingSessions.forEach { session ->
                        DeviceSessionCard(
                            session = session,
                            serverUrl = serverUrl,
                            token = token,
                            apiClient = apiClient,
                            onRefreshSessions = {
                                scope.launch {
                                    val updated = apiClient.getActiveSessions(serverUrl, token)
                                    sessions = updated.getOrDefault(sessions)
                                }
                            }
                        )
                    }

                    // Dispositivos inactivos / conectados
                    val visibleIdle = if (showAllDevices) idleSessions else idleSessions.take(2)
                    visibleIdle.forEach { session ->
                        DeviceSessionCard(
                            session = session,
                            serverUrl = serverUrl,
                            token = token,
                            apiClient = apiClient,
                            onRefreshSessions = {
                                scope.launch {
                                    val updated = apiClient.getActiveSessions(serverUrl, token)
                                    sessions = updated.getOrDefault(sessions)
                                }
                            }
                        )
                    }

                    if (idleSessions.size > 2) {
                        TextButton(
                            onClick = { showAllDevices = !showAllDevices },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (showAllDevices) "Mostrar menos dispositivos" else "Ver ${idleSessions.size - 2} dispositivos conectados más...",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // ==========================================
            // 5. ESTADÍSTICAS Y TENDENCIAS DE CONSUMO
            // ==========================================
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Estadísticas del Servidor",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            statistics?.let { stats ->
                // Comparativa: ¿Se ven más Películas o más Series?
                val totalPlayed = stats.totalMoviesPlayed + stats.totalEpisodesPlayed
                val moviePercent = if (totalPlayed > 0) (stats.totalMoviesPlayed.toFloat() / totalPlayed.toFloat()) else 0.5f
                val seriesPercent = if (totalPlayed > 0) (stats.totalEpisodesPlayed.toFloat() / totalPlayed.toFloat()) else 0.5f
                val predominatesSeries = stats.totalEpisodesPlayed >= stats.totalMoviesPlayed

                Card(
                    colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "¿Qué se ve más en la familia?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (predominatesSeries) "Más Series" else "Más Películas",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Barra dual Películas vs Series
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(moviePercent.coerceAtLeast(0.05f))
                                    .fillMaxSize()
                                    .background(Color(0xFF00A4DC)) // Azul / Películas
                            )
                            Box(
                                modifier = Modifier
                                    .weight(seriesPercent.coerceAtLeast(0.05f))
                                    .fillMaxSize()
                                    .background(Color(0xFFE50914)) // Rojo / Series
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF00A4DC))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Películas: ${stats.totalMoviesPlayed} (${(moviePercent * 100).toInt()}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE50914))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Series: ${stats.totalEpisodesPlayed} (${(seriesPercent * 100).toInt()}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Ranking de Usuarios: ¿Quién ve más?
                Card(
                    colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Leaderboard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ranking de Miembros Más Activos",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        stats.mostActiveUsers.forEachIndexed { index, userStat ->
                            val medal = when (index) {
                                0 -> "🥇"
                                1 -> "🥈"
                                2 -> "🥉"
                                else -> "${index + 1}."
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = medal,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.width(32.dp)
                                )

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    val userAvatar = "${serverUrl.trimEnd('/')}/Users/${userStat.userId}/Images/Primary"
                                    AsyncImage(
                                        model = userAvatar,
                                        contentDescription = userStat.userName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = userStat.userName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${userStat.movieCount} películas • ${userStat.episodeCount} episodios",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        text = "${userStat.totalPlayed} total",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Películas más vistas en el servidor
                if (stats.mostPlayedMovies.isNotEmpty()) {
                    Text(
                        text = "Películas Más Vistas",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 6.dp)
                    ) {
                        items(stats.mostPlayedMovies) { movie ->
                            TopPlayedItemCard(item = movie, serverUrl = serverUrl)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Series más vistas en el servidor
                if (stats.mostPlayedSeries.isNotEmpty()) {
                    Text(
                        text = "Series Más Vistas",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 6.dp)
                    ) {
                        items(stats.mostPlayedSeries) { series ->
                            TopPlayedItemCard(item = series, serverUrl = serverUrl)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // ==========================================
            // 6. DETALLES DEL SISTEMA Y RED
            // ==========================================
            Text(
                text = "ESTADO DEL SERVIDOR",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    InfoRow("Nombre del Servidor", systemInfo?.serverName ?: "Jellyfin")
                    InfoRow("Versión", systemInfo?.version ?: "No disponible")
                    InfoRow("Sistema Operativo", systemInfo?.operatingSystem ?: "Linux")
                    InfoRow("Dirección Local", systemInfo?.localAddress ?: serverUrl)
                    InfoRow("Dirección WAN", systemInfo?.wanAddress ?: "Automática")
                    InfoRow("WebSocket Port", systemInfo?.webSocketPortNumber?.toString() ?: "8096")
                    InfoRow("ID de Servidor", systemInfo?.id?.take(16)?.plus("...") ?: "No disponible")
                }
            }
        }
    }

    // DIÁLOGO: Confirmar Reinicio
    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            title = { Text("¿Reiniciar Servidor?") },
            text = { Text("El servidor Jellyfin se reiniciará inmediatamente. Las reproducciones actuales se pausarán durante unos segundos.") },
            confirmButton = {
                Button(
                    onClick = {
                        showRestartDialog = false
                        isExecutingAction = true
                        scope.launch {
                            val res = apiClient.restartServer(serverUrl, token)
                            isExecutingAction = false
                            res.onSuccess {
                                Toast.makeText(context, "Servidor reiniciando...", Toast.LENGTH_SHORT).show()
                            }.onFailure { ex ->
                                Toast.makeText(context, "Error: ${ex.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reiniciar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestartDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // DIÁLOGO: Confirmar Apagado
    if (showShutdownDialog) {
        AlertDialog(
            onDismissRequest = { showShutdownDialog = false },
            title = { Text("¿Apagar Servidor?") },
            text = { Text("¿Estás seguro de que deseas apagar por completo el servidor Jellyfin? Deberás encenderlo manualmente o reiniciarlo desde el host.") },
            confirmButton = {
                Button(
                    onClick = {
                        showShutdownDialog = false
                        isExecutingAction = true
                        scope.launch {
                            val res = apiClient.shutdownServer(serverUrl, token)
                            isExecutingAction = false
                            res.onSuccess {
                                Toast.makeText(context, "Servidor apagado", Toast.LENGTH_SHORT).show()
                            }.onFailure { ex ->
                                Toast.makeText(context, "Error: ${ex.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB71C1C))
                ) {
                    Text("Apagar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showShutdownDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun DeviceSessionCard(
    session: SessionInfo,
    serverUrl: String,
    token: String,
    apiClient: JellyfinApiClient,
    onRefreshSessions: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val scope = rememberCoroutineScope()
    val playingItem = session.nowPlayingItem
    val isPlaying = playingItem != null
    val playState = session.playState
    val isPaused = playState?.isPaused == true

    if (isPlaying) {
        // Tarjeta con Backdrop interactivo (Igual a la imagen con Trollhunters)
        val backdropUrl = playingItem.backdropImageTags?.firstOrNull()?.let {
            "${serverUrl.trimEnd('/')}/Items/${playingItem.id}/Images/Backdrop/0?tag=$it&maxWidth=800"
        } ?: "${serverUrl.trimEnd('/')}/Items/${playingItem.id}/Images/Primary?maxWidth=800"

        val positionTicks = playState?.positionTicks ?: 0L
        val totalTicks = playingItem.runTimeTicks ?: 1L
        val progress = if (totalTicks > 0) (positionTicks.toFloat() / totalTicks.toFloat()).coerceIn(0f, 1f) else 0f

        val posSec = positionTicks / 10_000_000L
        val totSec = totalTicks / 10_000_000L
        val posFormatted = String.format("%d:%02d", posSec / 60, posSec % 60)
        val totFormatted = String.format("%d:%02d", totSec / 60, totSec % 60)

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Imagen de fondo con gradiente oscuro
                AsyncImage(
                    model = backdropUrl,
                    contentDescription = playingItem.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                )

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.65f),
                                    Color.Black.copy(alpha = 0.85f),
                                    Color(0xFF1E1E1E)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Cabecera: Icono de Dispositivo + Nombre + Cliente
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Cast,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = session.deviceName ?: "Dispositivo",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "${session.client ?: "Cliente"} ${session.applicationVersion.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(30.dp))

                    // Título y Subtítulo del contenido
                    Text(
                        text = playingItem.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val episodeInfo = if (playingItem.parentIndexNumber != null && playingItem.indexNumber != null) {
                        "S${playingItem.parentIndexNumber}:E${playingItem.indexNumber}"
                    } else null

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = episodeInfo ?: (playingItem.productionYear?.toString() ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "$posFormatted / $totFormatted",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Barra de progreso interactiva (Cyan)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = Color(0xFF00A4DC),
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Controles de Reproducción y Usuario
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Botones de Play/Pausa y Stop
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        apiClient.sendPlaystateCommand(serverUrl, token, session.id, "PlayPause")
                                        onRefreshSessions()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = if (isPaused) "Reproducir" else "Pausar",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    scope.launch {
                                        apiClient.sendPlaystateCommand(serverUrl, token, session.id, "Stop")
                                        onRefreshSessions()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = "Detener",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        // Usuario conectado
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color(0xFF00A4DC),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = session.userName ?: "Alejandro",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    } else {
        // Dispositivo Conectado Inactivo (Tarjeta Celeste/Cyan como la imagen de referencia)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF00A4DC).copy(alpha = 0.85f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Smartphone,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.deviceName ?: "Dispositivo conectado",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "${session.client ?: "Jellyfin Client"} ${session.applicationVersion.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
                Text(
                    text = session.userName ?: "",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun TopPlayedItemCard(item: JellyfinItem, serverUrl: String) {
    val extendedColors = LocalLollifinColors.current
    val posterUrl = "${serverUrl.trimEnd('/')}/Items/${item.id}/Images/Primary?maxWidth=300"

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = extendedColors.cardBackground),
        modifier = Modifier.width(130.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Badge de reproducciones si está disponible
                item.userData?.playCount?.let { count ->
                    if (count > 0) {
                        Surface(
                            shape = RoundedCornerShape(bottomStart = 8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.productionYear?.toString() ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White
        )
    }
}
