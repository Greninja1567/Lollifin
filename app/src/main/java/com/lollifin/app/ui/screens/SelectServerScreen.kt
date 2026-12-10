package com.lollifin.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lollifin.app.R
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.discovery.DiscoveredServer
import com.lollifin.app.data.discovery.ServerDiscovery
import com.lollifin.app.data.preferences.LollifinThemeOption
import com.lollifin.app.theme.LocalLollifinColors
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import com.lollifin.app.ui.common.AppBackButton
import com.lollifin.app.ui.common.tvFocusBorder
import com.lollifin.app.ui.common.tvFocusable
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

@Composable
fun SelectServerScreen(
    discovery: ServerDiscovery,
    apiClient: JellyfinApiClient,
    currentTheme: LollifinThemeOption,
    initialError: String? = null,
    initialErrorUrl: String? = null,
    onThemeChange: (LollifinThemeOption) -> Unit,
    onServerSelected: (serverUrl: String, serverName: String?) -> Unit,
    onBack: (() -> Unit)? = null
) {
    var remoteServerUrl by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(true) }
    var searchTrigger by remember { mutableStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var activeTheme by remember(currentTheme) { mutableStateOf(currentTheme) }
    val extendedColors = LocalLollifinColors.current
    val adaptiveProfile = rememberWindowAdaptiveProfile()

    val coroutineScope = rememberCoroutineScope()
    var validationJob by remember { mutableStateOf<Job?>(null) }
    var isValidating by remember { mutableStateOf(false) }
    var validationError by remember(initialError) { mutableStateOf(initialError) }
    var pendingServerUrl by remember(initialErrorUrl) { mutableStateOf(initialErrorUrl) }
    var pendingServerFallbackName by remember { mutableStateOf<String?>(null) }
    val initialFocusRequester = remember { FocusRequester() }

    fun validateAndProceed(rawUrl: String, fallbackName: String?) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            errorMessage = "Por favor ingresa la dirección de tu servidor"
            return
        }
        val fullUrl = if (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
            "http://$trimmed"
        } else {
            trimmed
        }.trimEnd('/')

        pendingServerUrl = fullUrl
        pendingServerFallbackName = fallbackName
        validationError = null
        isValidating = true

        validationJob?.cancel()
        validationJob = coroutineScope.launch {
            val result = apiClient.validateServer(fullUrl)
            isValidating = false
            result.fold(
                onSuccess = { info ->
                    val finalName = info.serverName?.takeIf { it.isNotBlank() } ?: fallbackName
                    onServerSelected(fullUrl, finalName)
                },
                onFailure = { error ->
                    val detailedMessage = when {
                        error is TimeoutCancellationException ->
                            "Tiempo de espera agotado (7s). El servidor no respondió a tiempo."
                        error.message?.contains("Failed to connect", ignoreCase = true) == true ||
                        error.message?.contains("Connection refused", ignoreCase = true) == true ->
                            "Conexión rechazada. Asegúrate de que Jellyfin esté encendido y que el puerto sea el correcto."
                        error.message?.contains("Unable to resolve host", ignoreCase = true) == true ||
                        error.message?.contains("UnknownHost", ignoreCase = true) == true ->
                            "No se pudo resolver el nombre de host o dirección IP."
                        else ->
                            error.message ?: "No se pudo establecer conexión con el servidor Jellyfin."
                    }
                    validationError = detailedMessage
                }
            )
        }
    }

    val discoveredServers by remember(searchTrigger) {
        discovery.discoverServersFlow(timeoutMs = 4000)
    }.collectAsState(initial = emptyList())

    LaunchedEffect(discoveredServers, searchTrigger) {
        if (discoveredServers.isNotEmpty()) {
            isSearching = false
        }
    }

    val isTv = adaptiveProfile.isTv

    LaunchedEffect(discoveredServers.size) {
        if (isTv) {
            kotlinx.coroutines.delay(250)
            try {
                initialFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = if (adaptiveProfile.maxFormWidth != Dp.Unspecified) adaptiveProfile.maxFormWidth + 140.dp else Dp.Unspecified)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = adaptiveProfile.horizontalPadding,
                    top = if (isTv) adaptiveProfile.tvSafeTopPadding else 16.dp,
                    end = adaptiveProfile.horizontalPadding,
                    bottom = if (isTv) adaptiveProfile.tvSafeBottomPadding else 24.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Barra superior con botón opcional de retroceso y selector de temas rápido
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    AppBackButton(
                        onClick = onBack,
                        contentDescription = "Volver"
                    )
                } else {
                    Spacer(modifier = Modifier.size(if (isTv) 28.dp else 48.dp))
                }

                Spacer(modifier = Modifier.weight(1f))

                // Badge del tema activo con estilo del servicio
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = extendedColors.brandLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isTv) 4.dp else 8.dp))

            // Logo oficial de Lollifin: Icono arriba y tipografía que cambia según el tema (Netflix, Prime, HBO Max, Apple TV+, etc.)
            StylizedLollifinLogo(theme = activeTheme, isTv = isTv)

            Spacer(modifier = Modifier.height(if (isTv) 12.dp else 24.dp))

            // ==========================================
            // SELECTOR DE TEMAS EN VIVO (Netflix, Prime, Max, Apple TV+, etc.)
            // ==========================================
            Text(
                text = "ELIGE EL ESTILO DE LA APLICACIÓN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(if (isTv) 6.dp else 10.dp))

            val themeOptions = listOf(
                Triple(LollifinThemeOption.NETFLIX, "Netflix", Color(0xFFE50914)),
                Triple(LollifinThemeOption.PRIME_VIDEO, "Prime Video", Color(0xFF00A8E1)),
                Triple(LollifinThemeOption.HBO_MAX, "HBO Max", Color(0xFF7928CA)),
                Triple(LollifinThemeOption.APPLE_TV, "Apple TV+", Color(0xFFFFFFFF)),
                Triple(LollifinThemeOption.WHOLPHIN_DARK, "Wholphin", Color(0xFF00A4DC)),
                Triple(LollifinThemeOption.MOONFINE_AMOLED, "Moonfine", Color(0xFF10B981))
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(themeOptions.indices.toList()) { index ->
                    val (option, label, accentColor) = themeOptions[index]
                    val isSelected = activeTheme == option
                    val chipSource = remember { MutableInteractionSource() }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .then(
                                if (discoveredServers.isEmpty() && index == 0) {
                                    Modifier.focusRequester(initialFocusRequester)
                                } else Modifier
                            )
                            .tvFocusable(
                                interactionSource = chipSource,
                                shape = RoundedCornerShape(20.dp),
                                scaleOnFocus = 1.08f,
                                onClick = {
                                    activeTheme = option
                                    onThemeChange(option)
                                }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isTv) 14.dp else 30.dp))

            // Título: "Agregar servidor"
            Text(
                text = "Agregar servidor",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isTv) 20.sp else 24.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            )

            Spacer(modifier = Modifier.height(if (isTv) 10.dp else 18.dp))

            // ==========================================
            // SECCIÓN SERVIDORES LOCALES (Desde el medio)
            // ==========================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SERVIDORES ENCONTRADOS",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.weight(1f))
                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                val refreshSource = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        isSearching = true
                        searchTrigger++
                    },
                    interactionSource = refreshSource,
                    modifier = Modifier
                        .size(36.dp)
                        .tvFocusBorder(
                            interactionSource = refreshSource,
                            shape = CircleShape,
                            scaleOnFocus = 1.08f
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Buscar de nuevo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (discoveredServers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(extendedColors.cardCornerRadius))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isSearching) {
                            Text(
                                text = "Buscando servidores en la red local...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "No se detectaron servidores por broadcast UDP.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Ingresa la dirección IP manualmente abajo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    items(discoveredServers.indices.toList()) { index ->
                        val server = discoveredServers[index]
                        ServerCardItem(
                            server = server,
                            modifier = if (index == 0) Modifier.focusRequester(initialFocusRequester) else Modifier,
                            onClick = { validateAndProceed(server.address, server.name) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isTv) 14.dp else 30.dp))

            // ==========================================
            // LÍNEA DIVISORIA EN MEDIO
            // ==========================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (isTv) 4.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                Text(
                    text = "o servidor remoto",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }

            Spacer(modifier = Modifier.height(if (isTv) 12.dp else 24.dp))

            // ==========================================
            // FORMULARIO SERVIDOR REMOTO / MANUAL
            // ==========================================
            OutlinedTextField(
                value = remoteServerUrl,
                onValueChange = {
                    remoteServerUrl = it
                    errorMessage = null
                },
                label = { Text("Dirección del servidor") },
                placeholder = { Text("http://192.168.1.96:8096") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(extendedColors.cardCornerRadius),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { validateAndProceed(remoteServerUrl, null) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (discoveredServers.isEmpty()) {
                            Modifier.focusRequester(initialFocusRequester)
                        } else Modifier
                    ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.Start)
                )
            }

            Spacer(modifier = Modifier.height(if (isTv) 14.dp else 24.dp))

            Button(
                onClick = {
                    validateAndProceed(remoteServerUrl, null)
                },
                shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .tvFocusable(
                        shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
                        scaleOnFocus = 1.04f,
                        onClick = { validateAndProceed(remoteServerUrl, null) }
                    )
            ) {
                Text(
                    text = "Conectar",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        // ==========================================
        // DIÁLOGO FLOTANTE DE CARGA (Validando servidor)
        // ==========================================
        if (isValidating) {
            Dialog(
                onDismissRequest = {
                    validationJob?.cancel()
                    isValidating = false
                },
                properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 18.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth(0.92f)
                ) {
                    Column(
                        modifier = Modifier.padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(36.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.5.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "Comprobando servidor...",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = pendingServerUrl ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Validando disponibilidad y conectividad con Jellyfin...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        TextButton(
                            onClick = {
                                validationJob?.cancel()
                                isValidating = false
                            }
                        ) {
                            Text(
                                text = "Cancelar",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // DIÁLOGO FLOTANTE DE ERROR DE SERVIDOR
        // ==========================================
        if (validationError != null) {
            val isInternetError = validationError?.contains("Internet", ignoreCase = true) == true ||
                    validationError?.contains("conexión de red", ignoreCase = true) == true

            AlertDialog(
                onDismissRequest = { validationError = null },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = if (isInternetError) "Error de Internet" else "Error de Servidor",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                },
                title = {
                    Text(
                        text = if (isInternetError) "Sin Conexión a Internet" else "Error de Servidor",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isInternetError) {
                                "Se detectó un problema de conectividad al iniciar la aplicación:"
                            } else {
                                "No se pudo establecer conexión con el servidor Jellyfin en:"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (!pendingServerUrl.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = pendingServerUrl ?: "",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validationError ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (isInternetError) {
                                "• Conéctate a una red Wi-Fi o activa los datos móviles en tu dispositivo.\n• Si tu servidor es local, verifica estar en la misma red Wi-Fi de tu hogar."
                            } else {
                                "• Verifica la dirección IP y el puerto (ejemplo: http://192.168.1.96:8096)\n• Asegúrate de que el servidor Jellyfin esté encendido.\n• Comprueba que ambos dispositivos se encuentren en la misma red."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val retryUrl = pendingServerUrl
                            val retryName = pendingServerFallbackName
                            validationError = null
                            if (!retryUrl.isNullOrBlank()) {
                                validateAndProceed(retryUrl, retryName)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(extendedColors.buttonCornerRadius)
                    ) {
                        Text("Reintentar")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { validationError = null }
                    ) {
                        Text(
                            text = "Aceptar",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                shape = RoundedCornerShape(20.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            )
        }
    }
}

@Composable
private fun ServerCardItem(
    server: DiscoveredServer,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(115.dp)
            .padding(horizontal = 6.dp)
            .tvFocusable(
                shape = RoundedCornerShape(extendedColors.cardCornerRadius),
                scaleOnFocus = 1.08f,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(extendedColors.cardCornerRadius))
                .background(extendedColors.cardBackground)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(extendedColors.cardCornerRadius)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Dns,
                contentDescription = server.name,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = server.name,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = server.address.removePrefix("http://").removePrefix("https://"),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun StylizedLollifinLogo(
    theme: LollifinThemeOption,
    isTv: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val logoSize = when {
        isTv && compact -> 48.dp
        isTv -> 56.dp
        compact -> 64.dp
        else -> 105.dp
    }
    val logoCornerRadius = when {
        isTv && compact -> 12.dp
        isTv -> 14.dp
        compact -> 16.dp
        else -> 26.dp
    }
    val logoSpacing = if (isTv || compact) 6.dp else 14.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        // Icono de la aplicación
        Image(
            painter = painterResource(id = R.drawable.lollifin_icon),
            contentDescription = "Lollifin Logo",
            modifier = Modifier
                .size(logoSize)
                .clip(RoundedCornerShape(logoCornerRadius))
        )

        Spacer(modifier = Modifier.height(logoSpacing))

        StylizedLollifinWordmark(
            theme = theme,
            isTv = isTv,
            scale = if (!isTv && compact) 0.78f else 1f
        )
    }
}

@Composable
fun StylizedLollifinWordmark(
    theme: LollifinThemeOption,
    isTv: Boolean = false,
    scale: Float = 1f,
    showSubtitle: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        when (theme) {
            LollifinThemeOption.NETFLIX -> {
                val netflixRed = Color(0xFFE50914)
                val letters = listOf('L', 'O', 'L', 'L', 'I', 'F', 'I', 'N')
                val arcOffsets = listOf(0f, -1.8f, -3.2f, -4.2f, -4.2f, -3.2f, -1.8f, 0f)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    letters.forEachIndexed { index, char ->
                        Text(
                            text = char.toString(),
                            fontFamily = FontFamily(Font(R.font.bebas_neue)),
                            fontSize = ((if (isTv) 32f else 48f) * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = netflixRed,
                            letterSpacing = 1.sp,
                            modifier = Modifier.offset(y = ((if (isTv) arcOffsets[index] * 0.7f else arcOffsets[index]) * scale).dp)
                        )
                    }
                }

                if (showSubtitle) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "FOR JELLYFIN",
                        fontFamily = FontFamily(Font(R.font.bebas_neue)),
                        fontSize = ((if (isTv) 11f else 15f) * scale).sp,
                        letterSpacing = (if (isTv) 2f else 3f).sp,
                        color = Color(0xFFA3A3A3),
                        textAlign = TextAlign.Center
                    )
                }
            }

            LollifinThemeOption.PRIME_VIDEO -> {
                val primeBlue = Color(0xFF00A8E1)

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "lolli",
                            fontFamily = FontFamily(Font(R.font.poppins_bold)),
                            fontSize = ((if (isTv) 26f else 38f) * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = primeBlue,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "fin",
                            fontFamily = FontFamily(Font(R.font.poppins_bold)),
                            fontSize = ((if (isTv) 26f else 38f) * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = (-0.5).sp
                        )
                    }

                    // Curva de sonrisa icónica de Prime Video con punta de flecha
                    Canvas(
                        modifier = Modifier
                            .width(((if (isTv) 95f else 136f) * scale).dp)
                            .height(((if (isTv) 10f else 14f) * scale).dp)
                            .offset(y = (-2 * scale).dp)
                    ) {
                        val strokePx = ((if (isTv) 2.4f else 3.2f) * scale).dp.toPx()
                        val path = Path().apply {
                            moveTo(4.dp.toPx(), 2.dp.toPx())
                            quadraticTo(
                                size.width * 0.44f,
                                size.height * 1.15f,
                                size.width - 8.dp.toPx(),
                                3.dp.toPx()
                            )
                        }
                        drawPath(
                            path = path,
                            color = primeBlue,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        val arrow = Path().apply {
                            moveTo(size.width - 12.dp.toPx(), 6.dp.toPx())
                            lineTo(size.width - 5.dp.toPx(), 2.dp.toPx())
                            lineTo(size.width - 8.dp.toPx(), -2.dp.toPx())
                        }
                        drawPath(
                            path = arrow,
                            color = primeBlue,
                            style = Stroke(width = ((if (isTv) 2.0f else 2.6f) * scale).dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    if (showSubtitle) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "for jellyfin",
                            fontFamily = FontFamily(Font(R.font.poppins_bold)),
                            fontSize = ((if (isTv) 10f else 14f) * scale).sp,
                            color = Color(0xFF8899A6),
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            LollifinThemeOption.HBO_MAX -> {
                val hboGradient = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF8F47FF),
                        Color(0xFF5A75F8),
                        Color(0xFF00C7FF),
                        Color(0xFFA13BF7)
                    )
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "LOLLI",
                        fontFamily = FontFamily(Font(R.font.montserrat_extrabold)),
                        fontSize = ((if (isTv) 26f else 38f) * scale).sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = (-1).sp
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "fin",
                        fontFamily = FontFamily(Font(R.font.poppins_bold)),
                        fontSize = ((if (isTv) 26f else 38f) * scale).sp,
                        fontWeight = FontWeight.Black,
                        style = TextStyle(brush = hboGradient),
                        letterSpacing = (-1).sp
                    )
                }

                if (showSubtitle) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "FOR JELLYFIN",
                        fontFamily = FontFamily(Font(R.font.montserrat_extrabold)),
                        fontSize = ((if (isTv) 10f else 13f) * scale).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = Color(0xFF9E86E6),
                        textAlign = TextAlign.Center
                    )
                }
            }

            LollifinThemeOption.APPLE_TV -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_apple_logo),
                        contentDescription = "Apple",
                        tint = Color.White,
                        modifier = Modifier
                            .size(((if (isTv) 20f else 28f) * scale).dp)
                            .padding(end = 3.dp, bottom = 2.dp)
                    )
                    Text(
                        text = "lollifin",
                        fontFamily = FontFamily(Font(R.font.inter_semibold)),
                        fontSize = ((if (isTv) 24f else 35f) * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "+",
                        fontFamily = FontFamily(Font(R.font.inter_semibold)),
                        fontSize = ((if (isTv) 17f else 24f) * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.offset(y = ((if (isTv) -5f else -8f) * scale).dp)
                    )
                }

                if (showSubtitle) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "for jellyfin",
                        fontFamily = FontFamily(Font(R.font.inter_semibold)),
                        fontSize = ((if (isTv) 10f else 14f) * scale).sp,
                        color = Color(0xFF86868B),
                        letterSpacing = 0.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            LollifinThemeOption.WHOLPHIN_DARK -> {
                Text(
                    text = "LOLLIFIN",
                    fontFamily = FontFamily(Font(R.font.bebas_neue)),
                    fontSize = ((if (isTv) 28f else 42f) * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00A4DC),
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )
                if (showSubtitle) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Wholphin Edition",
                        fontFamily = FontFamily(Font(R.font.inter_semibold)),
                        fontSize = ((if (isTv) 10f else 14f) * scale).sp,
                        fontStyle = FontStyle.Italic,
                        color = Color(0xFF00A4DC).copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            LollifinThemeOption.MOONFINE_AMOLED -> {
                Text(
                    text = "Lollifin",
                    fontFamily = FontFamily(Font(R.font.inter_semibold)),
                    fontSize = ((if (isTv) 25f else 36f) * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF10B981),
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center
                )
                if (showSubtitle) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Amoled for Jellyfin",
                        fontFamily = FontFamily(Font(R.font.inter_semibold)),
                        fontSize = ((if (isTv) 10f else 14f) * scale).sp,
                        color = Color(0xFF34D399).copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            LollifinThemeOption.SUNSET_VIBE -> {
                val sunsetBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFF5C8D), Color(0xFFFF9A62))
                )
                Text(
                    text = "Lollifin",
                    fontFamily = FontFamily(Font(R.font.poppins_bold)),
                    fontSize = ((if (isTv) 25f else 36f) * scale).sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(brush = sunsetBrush),
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center
                )
                if (showSubtitle) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Sunset for Jellyfin",
                        fontFamily = FontFamily(Font(R.font.inter_semibold)),
                        fontSize = ((if (isTv) 10f else 14f) * scale).sp,
                        color = Color(0xFFFF88AA).copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            else -> {
                Text(
                    text = "Lollifin",
                    fontFamily = FontFamily(Font(R.font.inter_semibold)),
                    fontSize = ((if (isTv) 25f else 36f) * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center
                )
                if (showSubtitle) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "For Jellyfin",
                        fontFamily = FontFamily(Font(R.font.inter_semibold)),
                        fontSize = ((if (isTv) 10f else 14f) * scale).sp,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
