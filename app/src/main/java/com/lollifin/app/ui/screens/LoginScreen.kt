package com.lollifin.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.zIndex
import com.lollifin.app.ui.common.AppBackButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.model.QuickConnectResult
import com.lollifin.app.theme.LocalLollifinColors
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import com.lollifin.app.ui.common.tvFocusBorder
import com.lollifin.app.ui.common.tvFocusable
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    serverUrl: String,
    initialServerName: String? = null,
    initialUsername: String = "",
    initialErrorMessage: String? = null,
    apiClient: JellyfinApiClient,
    onBack: (() -> Unit)? = null,
    onChangeServer: () -> Unit,
    onLoginSuccess: (
        serverUrl: String,
        token: String,
        userId: String,
        userName: String,
        primaryImageTag: String?,
        serverName: String?
    ) -> Unit
) {
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember(initialErrorMessage) { mutableStateOf(initialErrorMessage) }
    var serverDisclaimer by remember { mutableStateOf<String?>(null) }
    var serverDisplayName by remember { mutableStateOf(initialServerName ?: "Servidor Jellyfin") }

    // Estado de Conexión Rápida (Quick Connect)
    var showQuickConnectDialog by remember { mutableStateOf(false) }
    var quickConnectData by remember { mutableStateOf<QuickConnectResult?>(null) }
    var quickConnectError by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val extendedColors = LocalLollifinColors.current
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val initialFocusRequester = remember { FocusRequester() }
    val isTv = adaptiveProfile.isTv

    LaunchedEffect(Unit) {
        if (isTv) {
            kotlinx.coroutines.delay(250)
            try {
                initialFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    // Cargar mensaje de bienvenida / Branding del servidor y Nombre del Servidor
    LaunchedEffect(serverUrl) {
        val brandingResult = apiClient.getBranding(serverUrl)
        brandingResult.onSuccess { branding ->
            serverDisclaimer = branding.loginDisclaimer?.takeIf { it.isNotBlank() }
        }
        val sysInfoResult = apiClient.getPublicSystemInfo(serverUrl)
        sysInfoResult.onSuccess { info ->
            if (!info.serverName.isNullOrBlank()) {
                serverDisplayName = info.serverName
            }
        }
    }

    // Polling de Quick Connect mientras el diálogo esté abierto
    LaunchedEffect(showQuickConnectDialog, quickConnectData) {
        val data = quickConnectData
        if (showQuickConnectDialog && data != null && !data.authenticated) {
            while (isActive && showQuickConnectDialog) {
                delay(2000)
                val checkResult = apiClient.checkQuickConnect(serverUrl, data.secret)
                checkResult.onSuccess { updated ->
                    if (updated.authenticated) {
                        // Autorizado con éxito: autenticar sesión
                        val authResult = apiClient.authenticateWithQuickConnect(serverUrl, data.secret)
                        authResult.fold(
                            onSuccess = { auth ->
                                showQuickConnectDialog = false
                                onLoginSuccess(
                                    serverUrl,
                                    auth.accessToken,
                                    auth.user.id,
                                    auth.user.name,
                                    auth.user.primaryImageTag,
                                    serverDisplayName.takeIf { it != "Servidor Jellyfin" }
                                )
                            },
                            onFailure = { err ->
                                quickConnectError = err.localizedMessage
                            }
                        )
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Imagen de Fondo de Bienvenida del Servidor (Splashscreen)
        val splashUrl = apiClient.getSplashscreenUrl(serverUrl)
        AsyncImage(
            model = splashUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Overlay oscuro translúcido con gradiente para garantizar legibilidad óptima
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.70f),
                            Color.Black.copy(alpha = 0.82f),
                            Color.Black.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (adaptiveProfile.maxFormWidth != Dp.Unspecified) adaptiveProfile.maxFormWidth else Dp.Unspecified)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = adaptiveProfile.horizontalPadding,
                        top = if (isTv) adaptiveProfile.tvSafeTopPadding else 40.dp,
                        end = adaptiveProfile.horizontalPadding,
                        bottom = if (isTv) adaptiveProfile.tvSafeBottomPadding else 40.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            Text(
                text = "Iniciar Sesión",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isTv) 24.sp else 28.sp
                ),
                color = Color.White
            )

            Spacer(modifier = Modifier.height(if (isTv) 8.dp else 14.dp))

            // Tarjeta informativa del servidor seleccionado con Nombre e IP diferenciados
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = extendedColors.cardBackground.copy(alpha = 0.85f)
                ),
                shape = RoundedCornerShape(extendedColors.cardCornerRadius),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = if (isTv) 8.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = serverDisplayName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isTv) 15.sp else 16.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = serverUrl,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = Color.White.copy(alpha = 0.70f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    val changeServerBtnSource = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = onChangeServer,
                        interactionSource = changeServerBtnSource,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .tvFocusBorder(
                                interactionSource = changeServerBtnSource,
                                shape = RoundedCornerShape(8.dp),
                                scaleOnFocus = 1.05f
                            )
                    ) {
                        Text(text = "Cambiar", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isTv) 14.dp else 26.dp))

            fun triggerLogin() {
                if (username.isBlank()) {
                    errorMessage = "Por favor ingresa tu nombre de usuario"
                    return
                }
                isLoading = true
                errorMessage = null
                scope.launch {
                    val result = apiClient.authenticate(serverUrl, username, password)
                    result.fold(
                        onSuccess = { response ->
                            isLoading = false
                            onLoginSuccess(
                                serverUrl,
                                response.accessToken,
                                response.user.id,
                                response.user.name,
                                response.user.primaryImageTag,
                                serverDisplayName.takeIf { it != "Servidor Jellyfin" }
                            )
                        },
                        onFailure = { error ->
                            isLoading = false
                            errorMessage = error.localizedMessage ?: "Error de autenticación"
                        }
                    )
                }
            }

            // Campo de Usuario
            OutlinedTextField(
                value = username,
                onValueChange = {
                    username = it
                    errorMessage = null
                },
                label = { Text("Usuario") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(extendedColors.cardCornerRadius),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(initialFocusRequester),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = extendedColors.cardBackground.copy(alpha = 0.6f),
                    unfocusedContainerColor = extendedColors.cardBackground.copy(alpha = 0.4f)
                )
            )

            Spacer(modifier = Modifier.height(if (isTv) 10.dp else 16.dp))

            // Campo de Contraseña con ojito para mostrar/ocultar
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                },
                label = { Text("Contraseña") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                trailingIcon = {
                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                        Icon(
                            imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (isPasswordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { triggerLogin() }),
                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                shape = RoundedCornerShape(extendedColors.cardCornerRadius),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = extendedColors.cardBackground.copy(alpha = 0.6f),
                    unfocusedContainerColor = extendedColors.cardBackground.copy(alpha = 0.4f)
                )
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.Start)
                )
            }

            Spacer(modifier = Modifier.height(if (isTv) 14.dp else 26.dp))

            // Botón Principal: "Acceder"
            val loginBtnSource = remember { MutableInteractionSource() }
            Button(
                onClick = { triggerLogin() },
                interactionSource = loginBtnSource,
                enabled = !isLoading,
                shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .tvFocusBorder(
                        interactionSource = loginBtnSource,
                        shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
                        scaleOnFocus = 1.02f
                    )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Acceder",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isTv) 10.dp else 20.dp))

            // Línea divisoria con "o"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color.White.copy(alpha = 0.25f)
                )
                Text(
                    text = "o",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color.White.copy(alpha = 0.25f)
                )
            }

            Spacer(modifier = Modifier.height(if (isTv) 10.dp else 20.dp))

            fun triggerQuickConnect() {
                quickConnectError = null
                scope.launch {
                    val initResult = apiClient.initiateQuickConnect(serverUrl)
                    initResult.fold(
                        onSuccess = { res ->
                            quickConnectData = res
                            showQuickConnectDialog = true
                        },
                        onFailure = { err ->
                            errorMessage = err.localizedMessage ?: "Error iniciando conexión rápida"
                        }
                    )
                }
            }

            // Botón de Conexión Rápida (Quick Connect)
            val qcBtnSource = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = { triggerQuickConnect() },
                interactionSource = qcBtnSource,
                shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .tvFocusBorder(
                        interactionSource = qcBtnSource,
                        shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
                        scaleOnFocus = 1.02f
                    ),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Conexión rápida",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }

            // Mensaje de bienvenida del servidor (Disclaimer)
            if (!serverDisclaimer.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(34.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Black.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Text(
                            text = serverDisclaimer!!,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = Color(0xFFFFE8D6)
                        )
                    }
                }
            }
        }

        // Botón volver superior flotante (siempre sobre la vista)
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 16.dp, top = 16.dp)
                .zIndex(10f)
                .align(Alignment.TopStart)
        ) {
            AppBackButton(
                onClick = onBack ?: onChangeServer,
                contentDescription = if (onBack != null) "Volver" else "Cambiar servidor"
            )
        }

        // Diálogo de Conexión Rápida
        if (showQuickConnectDialog && quickConnectData != null) {
            AlertDialog(
                onDismissRequest = { showQuickConnectDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.QrCode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Conexión rápida")
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Introduce este código en la sección de Conexión rápida de tu cuenta en la web o app de Jellyfin:",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Código de 6 dígitos grande
                        val code = quickConnectData!!.code
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "${code.take(3)} ${code.drop(3)}",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 4.sp
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Esperando autorización...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (quickConnectError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = quickConnectError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showQuickConnectDialog = false }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}
}
