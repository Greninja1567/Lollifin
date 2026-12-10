package com.lollifin.app.ui.screens

import android.view.KeyEvent as NativeKeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lollifin.app.R
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.preferences.LollifinThemeOption
import com.lollifin.app.data.preferences.SavedUserAccount
import com.lollifin.app.theme.LocalLollifinColors
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import com.lollifin.app.ui.common.tvFocusBorder
import com.lollifin.app.ui.common.tvFocusable
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhoIsWatchingScreen(
    accounts: List<SavedUserAccount>,
    serverName: String?,
    theme: LollifinThemeOption = LollifinThemeOption.NETFLIX,
    apiClient: JellyfinApiClient,
    onSelectAccount: (SavedUserAccount) -> Unit,
    onAddAccount: () -> Unit,
    onChangeServer: () -> Unit,
    onUpdateAccountMeta: (serverUrl: String, userId: String, userName: String?, primaryImageTag: String?) -> Unit,
    isSelectingUserId: String? = null,
    errorMessage: String? = null
) {
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val extendedColors = LocalLollifinColors.current
    val coroutineScope = rememberCoroutineScope()

    val firstProfileFocusRequester = remember { FocusRequester() }
    val changeServerFocusRequester = remember { FocusRequester() }
    var fetchedServerTitle by remember(serverName) { mutableStateOf(serverName) }

    // Sincronizar avatares/nombres frescos usando las credenciales guardadas de cada usuario
    LaunchedEffect(accounts.size) {
        accounts.forEach { acc ->
            coroutineScope.launch {
                val userRes = apiClient.getUser(acc.serverUrl, acc.accessToken, acc.userId)
                val userDto = userRes.getOrNull()
                if (userDto != null) {
                    if (userDto.name != acc.userName || userDto.primaryImageTag != acc.primaryImageTag) {
                        onUpdateAccountMeta(acc.serverUrl, acc.userId, userDto.name, userDto.primaryImageTag)
                    }
                }
            }
        }
        val firstServer = accounts.firstOrNull()?.serverUrl
        if (fetchedServerTitle.isNullOrBlank() && !firstServer.isNullOrBlank()) {
            val sysInfo = apiClient.getPublicSystemInfo(firstServer).getOrNull()
            if (!sysInfo?.serverName.isNullOrBlank()) {
                fetchedServerTitle = sysInfo?.serverName
            }
        }
    }

    LaunchedEffect(adaptiveProfile.isTv, accounts.size) {
        if (adaptiveProfile.isTv) {
            kotlinx.coroutines.delay(180L)
            try {
                firstProfileFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    val isCompactLandscape = !adaptiveProfile.isTv && adaptiveProfile.isLandscape && adaptiveProfile.screenHeightDp < 500.dp
    val isNarrowPortrait = !adaptiveProfile.isTv && !adaptiveProfile.isLandscape && adaptiveProfile.screenWidthDp < 380.dp

    val avatarSize: Dp = when {
        adaptiveProfile.isTv && adaptiveProfile.isCompactTv -> 94.dp
        adaptiveProfile.isTv -> 108.dp
        adaptiveProfile.isTablet -> 110.dp
        isCompactLandscape -> 72.dp
        isNarrowPortrait -> 82.dp
        else -> 94.dp
    }

    val horizontalItemGap: Dp = when {
        adaptiveProfile.isTv -> 30.dp
        adaptiveProfile.isTablet -> 32.dp
        isCompactLandscape -> 20.dp
        isNarrowPortrait -> 18.dp
        else -> 24.dp
    }

    val verticalItemGap: Dp = when {
        isCompactLandscape -> 14.dp
        else -> 22.dp
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val glowPrimary = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        backgroundColor,
                        glowPrimary.copy(alpha = 0.24f),
                        glowPrimary.copy(alpha = 0.34f),
                        backgroundColor.copy(alpha = 0.96f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .then(if (adaptiveProfile.isMobile) Modifier.displayCutoutPadding() else Modifier)
    ) {
        val horizontalPadding = when {
            adaptiveProfile.isTv -> 48.dp
            adaptiveProfile.isTablet -> 36.dp
            else -> 20.dp
        }
        val verticalPadding = when {
            adaptiveProfile.isTv -> 26.dp
            isCompactLandscape -> 12.dp
            else -> 24.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Encabezado superior: Logo Lollifin temático + Título "¿Quién está viendo?"
            if (isCompactLandscape) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.lollifin_icon),
                        contentDescription = "Lollifin",
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StylizedLollifinWordmark(
                        theme = theme,
                        isTv = false,
                        scale = 0.62f,
                        showSubtitle = false
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "•  ¿Quién está viendo?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp
                        ),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(if (adaptiveProfile.isTv) 10.dp else 16.dp))
                StylizedLollifinLogo(
                    theme = theme,
                    isTv = adaptiveProfile.isTv,
                    compact = true
                )

                Spacer(modifier = Modifier.height(if (adaptiveProfile.isTv) 12.dp else 18.dp))

                Text(
                    text = "¿Quién está viendo?",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = if (adaptiveProfile.isTv || adaptiveProfile.isTablet) 28.sp else 23.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                if (!fetchedServerTitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = fetchedServerTitle!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Contenedor central adaptable (permite scroll si hay muchos usuarios o pantalla baja)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (isCompactLandscape) 8.dp else 16.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.widthIn(max = if (adaptiveProfile.isTv) 960.dp else 720.dp),
                        horizontalArrangement = Arrangement.spacedBy(horizontalItemGap, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(verticalItemGap)
                    ) {
                        accounts.forEachIndexed { index, account ->
                            val isBusy = isSelectingUserId == account.userId
                            val canInteract = isSelectingUserId == null
                            ProfileAvatarTile(
                                label = account.userName.ifBlank { "Usuario" },
                                avatarSize = avatarSize,
                                avatarUrl = apiClient.getUserAvatarUrl(
                                    account.serverUrl,
                                    account.userId,
                                    account.primaryImageTag
                                ),
                                initialLetter = account.userName.ifBlank { "U" }.take(1).uppercase(),
                                isLoading = isBusy,
                                isAddTile = false,
                                ringColor = glowPrimary,
                                focusRingColor = extendedColors.focusBorderColor,
                                modifier = Modifier
                                    .then(if (index == 0) Modifier.focusRequester(firstProfileFocusRequester) else Modifier)
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                            keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_DOWN
                                        ) {
                                            try {
                                                changeServerFocusRequester.requestFocus()
                                                true
                                            } catch (_: Exception) { false }
                                        } else false
                                    },
                                onClick = {
                                    if (canInteract) {
                                        onSelectAccount(account)
                                    }
                                }
                            )
                        }

                        // Circulito con "+" siempre visible para iniciar sesión con usuario y contraseña
                        ProfileAvatarTile(
                            label = "Agregar",
                            avatarSize = avatarSize,
                            avatarUrl = null,
                            initialLetter = "+",
                            isLoading = false,
                            isAddTile = true,
                            ringColor = glowPrimary,
                            focusRingColor = extendedColors.focusBorderColor,
                            modifier = Modifier
                                .then(if (accounts.isEmpty()) Modifier.focusRequester(firstProfileFocusRequester) else Modifier)
                                .onPreviewKeyEvent { keyEvent ->
                                    if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_DOWN
                                    ) {
                                        try {
                                            changeServerFocusRequester.requestFocus()
                                            true
                                        } catch (_: Exception) { false }
                                    } else false
                                },
                            onClick = {
                                if (isSelectingUserId == null) {
                                    onAddAccount()
                                }
                            }
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(if (isCompactLandscape) 10.dp else 18.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            modifier = Modifier.widthIn(max = 520.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Acción inferior: "Cambiar de Servidor" (reemplaza "ADMINISTRAR PERFILES")
            val serverBtnSource = remember { MutableInteractionSource() }
            val isServerBtnFocused by serverBtnSource.collectIsFocusedAsState()
            TextButton(
                onClick = {
                    if (isSelectingUserId == null) {
                        onChangeServer()
                    }
                },
                interactionSource = serverBtnSource,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.textButtonColors(
                    containerColor = if (isServerBtnFocused) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                    contentColor = if (isServerBtnFocused) Color.White else MaterialTheme.colorScheme.primary
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = if (isCompactLandscape) 6.dp else 10.dp),
                modifier = Modifier
                    .focusRequester(changeServerFocusRequester)
                    .onPreviewKeyEvent { keyEvent ->
                        if (adaptiveProfile.isTv && keyEvent.type == KeyEventType.KeyDown &&
                            keyEvent.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_DPAD_UP
                        ) {
                            try {
                                firstProfileFocusRequester.requestFocus()
                                true
                            } catch (_: Exception) { false }
                        } else false
                    }
                    .tvFocusBorder(
                        interactionSource = serverBtnSource,
                        shape = RoundedCornerShape(10.dp),
                        scaleOnFocus = 1.03f
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Dns,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CAMBIAR DE SERVIDOR",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        fontSize = if (isCompactLandscape) 12.sp else 13.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun ProfileAvatarTile(
    label: String,
    avatarSize: Dp,
    avatarUrl: String?,
    initialLetter: String,
    isLoading: Boolean,
    isAddTile: Boolean,
    ringColor: Color,
    focusRingColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(avatarSize + 16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(avatarSize)
                .tvFocusable(
                    interactionSource = interactionSource,
                    shape = CircleShape,
                    scaleOnFocus = 1.06f,
                    focusedBorderColor = if (focusRingColor == ringColor) Color.White else focusRingColor,
                    borderWidth = 3.dp,
                    onClick = onClick
                )
                .background(
                    color = if (isAddTile) {
                        if (isFocused) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.1f)
                    } else {
                        Color.Black.copy(alpha = 0.55f)
                    },
                    shape = CircleShape
                )
                .then(
                    if (!isFocused) {
                        Modifier.border(
                            border = if (isAddTile) {
                                BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f))
                            } else {
                                BorderStroke(
                                    width = 3.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            ringColor,
                                            Color(0xFFEC4899).copy(alpha = 0.85f),
                                            ringColor
                                        )
                                    )
                                )
                            },
                            shape = CircleShape
                        )
                    } else Modifier
                )
        ) {
            if (isAddTile) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Iniciar sesión con otro usuario",
                    tint = Color.White,
                    modifier = Modifier.size(avatarSize * 0.42f)
                )
            } else {
                Text(
                    text = initialLetter,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = (avatarSize.value * 0.34f).sp
                    ),
                    color = Color.White.copy(alpha = 0.85f)
                )

                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .clip(CircleShape)
                    )
                }

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(avatarSize * 0.34f),
                            strokeWidth = 3.dp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                fontSize = 14.sp
            ),
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
