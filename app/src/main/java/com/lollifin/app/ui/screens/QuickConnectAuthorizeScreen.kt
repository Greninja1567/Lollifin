package com.lollifin.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.model.UserDto
import com.lollifin.app.theme.LocalLollifinColors
import com.lollifin.app.ui.common.AppBackButton
import com.lollifin.app.ui.common.QrScannerDialog
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import com.lollifin.app.util.QuickConnectQrUtils
import kotlinx.coroutines.launch

@Composable
fun QuickConnectAuthorizeScreen(
    serverUrl: String,
    token: String,
    userId: String = "",
    currentUser: UserDto?,
    apiClient: JellyfinApiClient,
    onBack: () -> Unit
) {
    val extendedColors = LocalLollifinColors.current
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val adaptiveProfile = rememberWindowAdaptiveProfile()

    var effectiveUser by remember { mutableStateOf(currentUser) }
    var code by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var userList by remember { mutableStateOf<List<UserDto>>(emptyList()) }
    var selectedUser by remember { mutableStateOf<UserDto?>(currentUser) }
    var userDropdownExpanded by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showQrScanner = true
        } else {
            Toast.makeText(
                context,
                "Se requiere permiso de cámara para escanear el código QR.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun openQrScanner() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            showQrScanner = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val isAdmin = effectiveUser?.policy?.isAdministrator == true

    // Cargar perfil si falta policy o está nulo, y luego cargar lista de usuarios solo si es administrador
    LaunchedEffect(currentUser, userId) {
        val userToUse = if (effectiveUser?.policy == null && userId.isNotEmpty()) {
            val res = apiClient.getUser(serverUrl, token, userId)
            res.getOrNull()?.also { effectiveUser = it } ?: effectiveUser
        } else {
            effectiveUser
        }

        if (userToUse?.policy?.isAdministrator == true) {
            // Administrador: puede cargar y seleccionar cualquier usuario del servidor
            val usersResult = apiClient.getUsers(serverUrl, token)
            usersResult.onSuccess { users ->
                if (users.isNotEmpty()) {
                    userList = users
                    if (selectedUser == null) {
                        selectedUser = users.find { it.id == userToUse.id } ?: users.first()
                    }
                } else {
                    userList = listOfNotNull(userToUse)
                    selectedUser = userToUse
                }
            }.onFailure {
                userList = listOfNotNull(userToUse)
                selectedUser = userToUse
            }
        } else {
            // Usuario estándar (sin permisos de administrador):
            // Solo se permite su propio usuario y no se cargan otros usuarios
            userList = listOfNotNull(userToUse)
            selectedUser = userToUse
        }
    }

    fun submitAuthorize() {
        val trimmedCode = code.trim().uppercase()
        // Si no es administrador, forzar estrictamente su propio userId
        val userIdToAuth = if (isAdmin) {
            selectedUser?.id ?: effectiveUser?.id ?: userId
        } else {
            effectiveUser?.id ?: userId
        }

        if (trimmedCode.isEmpty()) {
            errorMessage = "Introduce el código mostrado en la otra pantalla."
            return
        }

        if (userIdToAuth.isEmpty()) {
            errorMessage = "No se ha determinado el usuario a autorizar."
            return
        }

        keyboardController?.hide()
        isLoading = true
        errorMessage = null
        successMessage = null

        scope.launch {
            val result = apiClient.authorizeQuickConnect(serverUrl, token, trimmedCode, userIdToAuth)
            isLoading = false
            result.onSuccess {
                val authTargetName = if (isAdmin) (selectedUser?.name ?: "usuario") else (effectiveUser?.name ?: "tu cuenta")
                successMessage = "¡Dispositivo autorizado con éxito para $authTargetName! La sesión ha iniciado en tu otro dispositivo."
                Toast.makeText(context, "¡Dispositivo autorizado!", Toast.LENGTH_SHORT).show()
                code = ""
            }.onFailure { ex ->
                errorMessage = ex.message ?: "No se pudo autorizar el código. Verifica que sea correcto y esté vigente."
            }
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
                .widthIn(max = if (adaptiveProfile.maxFormWidth != Dp.Unspecified) adaptiveProfile.maxFormWidth else Dp.Unspecified)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptiveProfile.horizontalPadding, vertical = 20.dp)
        ) {
        // Barra Superior
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 20.dp)
        ) {
            AppBackButton(
                onClick = onBack,
                contentDescription = "Volver"
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "Conexión rápida",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Descripción instructiva idéntica a la oficial
        Text(
            text = "Para iniciar sesión con conexión rápida, pulsa el botón \"Conexión Rápida\" en el dispositivo desde el que está iniciando sesión e introduce el código que se muestra a continuación.",
            style = MaterialTheme.typography.bodyMedium.copy(
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.padding(bottom = 28.dp)
        )

        // Etiqueta: Usuario
        Text(
            text = "Usuario",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Selector de Usuario (desplegable si es administrador, fijo si es usuario regular)
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = extendedColors.cardBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (isAdmin) Color.White.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .then(
                        if (isAdmin) {
                            Modifier.clickable { userDropdownExpanded = true }
                        } else {
                            Modifier
                        }
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = (if (isAdmin) selectedUser?.name else effectiveUser?.name) ?: "Usuario",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    if (isAdmin) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Desplegar usuarios",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            if (isAdmin) {
                DropdownMenu(
                    expanded = userDropdownExpanded,
                    onDismissRequest = { userDropdownExpanded = false },
                    modifier = Modifier.background(extendedColors.cardBackground)
                ) {
                    val availableUsers = if (userList.isNotEmpty()) userList else listOfNotNull(effectiveUser)
                    availableUsers.forEach { user ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = user.name,
                                    color = if (user.id == selectedUser?.id) MaterialTheme.colorScheme.primary else Color.White,
                                    fontWeight = if (user.id == selectedUser?.id) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = if (user.id == selectedUser?.id) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f)
                                )
                            },
                            onClick = {
                                selectedUser = user
                                userDropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Etiqueta: Código de conexión rápida
        Text(
            text = "Código de conexión rápida",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Campo de entrada del Código
        OutlinedTextField(
            value = code,
            onValueChange = {
                if (it.length <= 10) {
                    code = it.uppercase()
                    errorMessage = null
                    successMessage = null
                }
            },
            placeholder = {
                Text(
                    text = "Ej. A1B2C3",
                    color = Color.White.copy(alpha = 0.35f)
                )
            },
            leadingIcon = {
                IconButton(onClick = { openQrScanner() }) {
                    Icon(
                        imageVector = Icons.Default.QrCode,
                        contentDescription = "Escanear código QR",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            trailingIcon = {
                IconButton(onClick = { openQrScanner() }) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "Abrir cámara para escanear QR",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { submitAuthorize() }
            ),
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

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Toca el ícono QR para escanear el código desde la cámara.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Banner de Éxito
        if (!successMessage.isNullOrEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF1B5E20).copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF4CAF50), RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = successMessage!!,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White
                    )
                }
            }
        }

        // Banner de Error
        if (!errorMessage.isNullOrEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Botón Autorizar
        Button(
            onClick = { submitAuthorize() },
            enabled = !isLoading && code.isNotBlank(),
            shape = RoundedCornerShape(extendedColors.buttonCornerRadius),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                disabledContentColor = Color.White.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(
                    text = "Autorizar",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showQrScanner) {
        QrScannerDialog(
            onCodeScanned = { rawText ->
                showQrScanner = false
                val parsed = QuickConnectQrUtils.extractQuickConnectCode(rawText)
                if (!parsed.isNullOrBlank()) {
                    code = parsed
                    errorMessage = null
                    successMessage = null
                    Toast.makeText(context, "Código detectado: $parsed", Toast.LENGTH_SHORT).show()
                } else {
                    errorMessage = "No se encontró un código de Conexión rápida válido en el QR."
                }
            },
            onDismiss = { showQrScanner = false }
        )
    }
}
}

