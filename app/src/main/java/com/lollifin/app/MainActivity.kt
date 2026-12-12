package com.lollifin.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.discovery.ServerDiscovery
import com.lollifin.app.data.model.JellyfinItem
import com.lollifin.app.data.model.UserDto
import com.lollifin.app.data.preferences.LiveTvModeOption
import com.lollifin.app.data.preferences.UserPreferencesRepository
import com.lollifin.app.data.update.PendingUpdateInfo
import com.lollifin.app.data.update.UpdateNotificationHelper
import com.lollifin.app.data.update.UpdateScheduler
import com.lollifin.app.theme.LollifinTheme
import com.lollifin.app.ui.screens.DashboardScreen
import com.lollifin.app.ui.screens.HomeScreen
import com.lollifin.app.ui.screens.ItemDetailsScreen
import com.lollifin.app.ui.screens.LibraryScreen
import com.lollifin.app.ui.screens.LiveTvPlayerScreen
import com.lollifin.app.ui.screens.LoginScreen
import com.lollifin.app.ui.screens.PlayerScreen
import com.lollifin.app.ui.screens.ProfileScreen
import com.lollifin.app.ui.screens.QuickConnectAuthorizeScreen
import com.lollifin.app.ui.screens.SeasonEpisodesScreen
import com.lollifin.app.ui.screens.SelectServerScreen
import com.lollifin.app.ui.screens.SettingsScreen
import com.lollifin.app.ui.screens.WhoIsWatchingScreen
import com.lollifin.app.util.TvBannerManager
import kotlinx.coroutines.launch

sealed class Screen {
    data class SelectServer(
        val initialError: String? = null,
        val initialErrorUrl: String? = null,
        val previousScreen: Screen? = null
    ) : Screen()
    data class WhoIsWatching(val serverUrl: String, val serverName: String? = null) : Screen()
    data class Login(
        val serverUrl: String,
        val serverName: String? = null,
        val initialUsername: String = "",
        val initialErrorMessage: String? = null,
        val previousScreen: Screen? = null
    ) : Screen()
    data object Home : Screen()
    data class Library(val library: JellyfinItem, val previousScreen: Screen? = null) : Screen()
    data class LiveTv(val initialChannel: JellyfinItem? = null, val previousScreen: Screen? = null) : Screen()
    data class Details(val itemId: String, val previousScreen: Screen? = null) : Screen()
    data class Season(
        val series: JellyfinItem,
        val season: JellyfinItem,
        val previousScreen: Screen? = null
    ) : Screen()
    data class Player(
        val item: JellyfinItem,
        val startPositionMs: Long,
        val audioStreamIndex: Int? = null,
        val subtitleStreamIndex: Int? = null,
        val audioLanguage: String? = null,
        val subtitleLanguage: String? = null,
        val isSubtitleDisabled: Boolean = false,
        val previousScreen: Screen? = null,
        val playlist: List<JellyfinItem>? = null,
        val playlistIndex: Int = 0
    ) : Screen()
    data class Profile(val user: UserDto?) : Screen()
    data class QuickConnectAuthorize(val user: UserDto? = null) : Screen()
    data object Dashboard : Screen()
    data object Settings : Screen()
}

class MainActivity : ComponentActivity() {

    private val apiClient = JellyfinApiClient()
    private val discovery = ServerDiscovery()
    private var openUpdatesSignal by mutableIntStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(UpdateNotificationHelper.EXTRA_OPEN_UPDATES, false)) {
            openUpdatesSignal++
        }
    }

    private fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as LollifinApp
        val preferencesRepo = app.preferencesRepository
        if (intent?.getBooleanExtra(UpdateNotificationHelper.EXTRA_OPEN_UPDATES, false) == true) {
            openUpdatesSignal++
        }

        setContent {
            val loadedUserSettings by preferencesRepo.userSettingsFlow.collectAsState(initial = null)
            val userSettings = loadedUserSettings
            val scope = rememberCoroutineScope()

            if (userSettings == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color(0xFF0A0A0C))
                )
                return@setContent
            }

            var hasValidatedStartupSession by rememberSaveable { mutableStateOf(false) }
            var isValidatingStartupSession by remember { mutableStateOf(false) }
            var lastForegroundInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var lastPersistedTouchMs by remember { mutableLongStateOf(0L) }
            var selectingUserId by remember { mutableStateOf<String?>(null) }
            var whoIsWatchingError by remember { mutableStateOf<String?>(null) }

            var currentScreen by remember {
                mutableStateOf<Screen>(
                    if (userSettings.accessToken.isNotEmpty() && userSettings.serverUrl.isNotEmpty()) {
                        Screen.Home
                    } else if (userSettings.serverUrl.isNotEmpty() &&
                        UserPreferencesRepository.accountsForServer(
                            userSettings.savedAccounts,
                            userSettings.serverUrl
                        ).isNotEmpty()
                    ) {
                        Screen.WhoIsWatching(userSettings.serverUrl)
                    } else if (userSettings.serverUrl.isNotEmpty()) {
                        Screen.Login(userSettings.serverUrl)
                    } else {
                        Screen.SelectServer()
                    }
                )
            }

            fun isAuthGateScreen(screen: Screen): Boolean =
                screen is Screen.SelectServer || screen is Screen.Login || screen is Screen.WhoIsWatching

            fun markUserActivity(forcePersist: Boolean = false) {
                if (isAuthGateScreen(currentScreen)) return
                val now = System.currentTimeMillis()
                lastForegroundInteractionMs = now
                if (forcePersist || (now - lastPersistedTouchMs) >= 30_000L) {
                    lastPersistedTouchMs = now
                    scope.launch {
                        preferencesRepo.updateLastActiveTimestamp(now)
                    }
                }
            }

            fun openWhoIsWatching(serverUrl: String, serverName: String? = null) {
                whoIsWatchingError = null
                selectingUserId = null
                currentScreen = Screen.WhoIsWatching(serverUrl.trim().trimEnd('/'), serverName)
            }

            fun performLogout() {
                scope.launch {
                    val serverUrlBefore = userSettings.serverUrl
                    val otherAccounts = UserPreferencesRepository
                        .accountsForServer(userSettings.savedAccounts, serverUrlBefore)
                        .filter { it.userId != userSettings.userId }
                    preferencesRepo.clearAuth(removeActiveFromSaved = true)
                    if (otherAccounts.isNotEmpty()) {
                        openWhoIsWatching(serverUrlBefore)
                    } else {
                        whoIsWatchingError = null
                        selectingUserId = null
                        currentScreen = Screen.SelectServer()
                    }
                }
            }

            // Sincronizar banner horizontal de Android TV / Fire TV con el tema seleccionado
            LaunchedEffect(userSettings.theme) {
                TvBannerManager.applyThemeBanner(this@MainActivity, userSettings.theme)
            }

            // Programar o cancelar comprobación diaria de actualizaciones y aviso en app
            var pendingUpdateAlert by remember { mutableStateOf<PendingUpdateInfo?>(null) }
            var autoCheckUpdatesOnOpen by remember { mutableStateOf(false) }
            var hasPromptedNotificationPermission by rememberSaveable { mutableStateOf(false) }
            val notifPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(userSettings.autoCheckUpdatesDaily) {
                UpdateScheduler.syncSchedule(this@MainActivity, userSettings.autoCheckUpdatesDaily)
                if (userSettings.autoCheckUpdatesDaily &&
                    !hasPromptedNotificationPermission &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !com.lollifin.app.ui.common.isTvDevice(this@MainActivity)
                ) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        hasPromptedNotificationPermission = true
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            LaunchedEffect(userSettings.autoCheckUpdatesDaily, currentScreen is Screen.Home) {
                val validCached = UpdateScheduler.getValidPendingUpdate(this@MainActivity)
                if (validCached != null && validCached.latestVersionName != userSettings.lastDismissedUpdateVersion) {
                    pendingUpdateAlert = validCached
                }
                if (userSettings.autoCheckUpdatesDaily && isNetworkConnected(this@MainActivity)) {
                    val now = System.currentTimeMillis()
                    if ((now - userSettings.lastUpdateCheckTimestampMs) >= UpdateScheduler.CHECK_INTERVAL_MS) {
                        val found = UpdateScheduler.checkNowAndNotify(
                            context = this@MainActivity,
                            httpClient = apiClient.client,
                            preferencesRepository = preferencesRepo
                        ).getOrNull()
                        if (found != null && found.latestVersionName != userSettings.lastDismissedUpdateVersion) {
                            pendingUpdateAlert = found
                        }
                    }
                }
            }

            LaunchedEffect(openUpdatesSignal, userSettings.accessToken) {
                if (openUpdatesSignal > 0 && userSettings.accessToken.isNotEmpty() && userSettings.serverUrl.isNotEmpty()) {
                    intent?.removeExtra(UpdateNotificationHelper.EXTRA_OPEN_UPDATES)
                    pendingUpdateAlert = null
                    autoCheckUpdatesOnOpen = true
                    currentScreen = Screen.Settings
                }
            }

            // Registrar navegación entre pantallas activas como uso reciente
            LaunchedEffect(currentScreen) {
                if (!isAuthGateScreen(currentScreen) && userSettings.accessToken.isNotEmpty()) {
                    markUserActivity(forcePersist = true)
                }
            }

            // Mantener actividad viva mientras reproduce video / TV en vivo en primer plano
            LaunchedEffect(currentScreen is Screen.Player || currentScreen is Screen.LiveTv) {
                if (currentScreen is Screen.Player || currentScreen is Screen.LiveTv) {
                    while (true) {
                        kotlinx.coroutines.delay(60_000L)
                        markUserActivity(forcePersist = true)
                    }
                }
            }

            val latestUserSettings by rememberUpdatedState(userSettings)

            // Detectar salida y regreso desde segundo plano (>= 1 hora sin uso -> ¿Quién está viendo?)
            DisposableEffect(this@MainActivity) {
                val observer = LifecycleEventObserver { _, event ->
                    val settingsNow = latestUserSettings
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            if (!isAuthGateScreen(currentScreen) && settingsNow.accessToken.isNotEmpty()) {
                                val ts = if (currentScreen is Screen.Player || currentScreen is Screen.LiveTv) {
                                    System.currentTimeMillis()
                                } else {
                                    lastForegroundInteractionMs
                                }
                                scope.launch {
                                    preferencesRepo.updateLastActiveTimestamp(ts)
                                }
                            }
                        }
                        Lifecycle.Event.ON_START -> {
                            if (hasValidatedStartupSession &&
                                settingsNow.accessToken.isNotEmpty() &&
                                settingsNow.serverUrl.isNotEmpty() &&
                                !isAuthGateScreen(currentScreen)
                            ) {
                                val now = System.currentTimeMillis()
                                val refTs = maxOf(settingsNow.lastActiveTimestampMs, lastForegroundInteractionMs)
                                if (refTs > 0L && (now - refTs) >= UserPreferencesRepository.INACTIVITY_TIMEOUT_MS) {
                                    whoIsWatchingError = null
                                    selectingUserId = null
                                    currentScreen = Screen.WhoIsWatching(settingsNow.serverUrl)
                                } else {
                                    markUserActivity(forcePersist = false)
                                }
                            }
                        }
                        else -> {}
                    }
                }
                this@MainActivity.lifecycle.addObserver(observer)
                onDispose {
                    this@MainActivity.lifecycle.removeObserver(observer)
                }
            }

            // Cada vez que abres la app y tienes una sesión iniciada: validar internet, servidor e inactividad de 1h
            LaunchedEffect(userSettings.accessToken, userSettings.serverUrl) {
                if (!hasValidatedStartupSession && userSettings.accessToken.isNotEmpty() && userSettings.serverUrl.isNotEmpty()) {
                    isValidatingStartupSession = true

                    // 1. Validar conexión a internet / red
                    val hasNetwork = isNetworkConnected(this@MainActivity)
                    if (!hasNetwork) {
                        hasValidatedStartupSession = true
                        isValidatingStartupSession = false
                        currentScreen = Screen.SelectServer(
                            initialError = "No se detectó conexión de red o Internet. Por favor verifica que tu dispositivo esté conectado a Wi-Fi o datos móviles.",
                            initialErrorUrl = userSettings.serverUrl
                        )
                        return@LaunchedEffect
                    }

                    // 2. Validar conexión con el servidor Jellyfin
                    val validateRes = apiClient.validateServer(userSettings.serverUrl)
                    hasValidatedStartupSession = true
                    isValidatingStartupSession = false
                    validateRes.fold(
                        onSuccess = { publicInfo ->
                            val now = System.currentTimeMillis()
                            val lastActive = userSettings.lastActiveTimestampMs
                            val timedOut = lastActive > 0L && (now - lastActive) >= UserPreferencesRepository.INACTIVITY_TIMEOUT_MS
                            if (timedOut) {
                                whoIsWatchingError = null
                                selectingUserId = null
                                currentScreen = Screen.WhoIsWatching(
                                    serverUrl = userSettings.serverUrl,
                                    serverName = publicInfo.serverName
                                )
                            } else {
                                lastForegroundInteractionMs = now
                                lastPersistedTouchMs = now
                                preferencesRepo.updateLastActiveTimestamp(now)
                                currentScreen = Screen.Home
                            }
                        },
                        onFailure = { error ->
                            val errorMsg = when {
                                error is kotlinx.coroutines.TimeoutCancellationException ->
                                    "Tiempo de espera agotado al conectar con el servidor (7s). El servidor no respondió."
                                error.message?.contains("Failed to connect", ignoreCase = true) == true ||
                                error.message?.contains("ConnectException", ignoreCase = true) == true ->
                                    "No se pudo conectar con el servidor Jellyfin. Verifica que esté encendido y en la misma red."
                                else -> error.message ?: "No se pudo establecer conexión con el servidor Jellyfin."
                            }
                            currentScreen = Screen.SelectServer(
                                initialError = errorMsg,
                                initialErrorUrl = userSettings.serverUrl
                            )
                        }
                    )
                } else if (!hasValidatedStartupSession) {
                    hasValidatedStartupSession = true
                }
            }

            LollifinTheme(themeOption = userSettings.theme) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentScreen) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                    markUserActivity(forcePersist = false)
                                }
                            }
                        }
                        .onPreviewKeyEvent {
                            markUserActivity(forcePersist = false)
                            false
                        }
                ) {
                if (isValidatingStartupSession) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.lollifin_icon),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = "Comprobando conexión...",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = userSettings.serverUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        }
                    }
                } else {
                    when (val screen = currentScreen) {
                        is Screen.SelectServer -> {
                            val backScreen = screen.previousScreen
                            if (backScreen != null) {
                                BackHandler {
                                    currentScreen = backScreen
                                }
                            }
                            SelectServerScreen(
                                discovery = discovery,
                                apiClient = apiClient,
                                currentTheme = userSettings.theme,
                                initialError = screen.initialError,
                                initialErrorUrl = screen.initialErrorUrl,
                                onThemeChange = { newTheme ->
                                    scope.launch { preferencesRepo.setTheme(newTheme) }
                                },
                                onServerSelected = { selectedUrl, selectedName ->
                                    val cleanSelected = selectedUrl.trim().trimEnd('/')
                                    val accountsOnServer = UserPreferencesRepository.accountsForServer(
                                        userSettings.savedAccounts,
                                        cleanSelected
                                    )
                                    if (accountsOnServer.isNotEmpty()) {
                                        openWhoIsWatching(cleanSelected, selectedName)
                                    } else {
                                        currentScreen = Screen.Login(cleanSelected, selectedName)
                                    }
                                },
                                onBack = backScreen?.let { target -> { currentScreen = target } }
                            )
                        }

                    is Screen.WhoIsWatching -> {
                        val accountsOnServer = remember(userSettings.savedAccounts, screen.serverUrl) {
                            if (screen.serverUrl.isNotBlank()) {
                                UserPreferencesRepository.accountsForServer(
                                    userSettings.savedAccounts,
                                    screen.serverUrl
                                )
                            } else {
                                userSettings.savedAccounts
                            }
                        }
                        WhoIsWatchingScreen(
                            accounts = accountsOnServer,
                            serverName = screen.serverName ?: accountsOnServer.firstOrNull()?.serverName,
                            theme = userSettings.theme,
                            apiClient = apiClient,
                            isSelectingUserId = selectingUserId,
                            errorMessage = whoIsWatchingError,
                            onSelectAccount = { account ->
                                whoIsWatchingError = null
                                selectingUserId = account.userId
                                scope.launch {
                                    if (!isNetworkConnected(this@MainActivity)) {
                                        selectingUserId = null
                                        whoIsWatchingError = "No hay conexión de red o Internet."
                                        return@launch
                                    }
                                    val userRes = apiClient.getUser(account.serverUrl, account.accessToken, account.userId)
                                    selectingUserId = null
                                    userRes.fold(
                                        onSuccess = { freshUser ->
                                            val now = System.currentTimeMillis()
                                            lastForegroundInteractionMs = now
                                            lastPersistedTouchMs = now
                                            preferencesRepo.saveAuth(
                                                serverUrl = account.serverUrl,
                                                accessToken = account.accessToken,
                                                userId = account.userId,
                                                userName = freshUser.name,
                                                primaryImageTag = freshUser.primaryImageTag,
                                                serverName = screen.serverName ?: account.serverName
                                            )
                                            currentScreen = Screen.Home
                                        },
                                        onFailure = { err ->
                                            val msg = err.message ?: ""
                                            if (msg.contains("401") || msg.contains("403") || msg.contains("Unauthorized", ignoreCase = true)) {
                                                currentScreen = Screen.Login(
                                                    serverUrl = account.serverUrl,
                                                    serverName = screen.serverName ?: account.serverName,
                                                    initialUsername = account.userName,
                                                    initialErrorMessage = "La sesión de ${account.userName} expiró. Ingresa tu contraseña para continuar.",
                                                    previousScreen = screen
                                                )
                                            } else {
                                                whoIsWatchingError = "No se pudo conectar con el servidor. Verifica tu red o cambia de servidor."
                                            }
                                        }
                                    )
                                }
                            },
                            onAddAccount = {
                                whoIsWatchingError = null
                                currentScreen = Screen.Login(
                                    serverUrl = screen.serverUrl,
                                    serverName = screen.serverName,
                                    previousScreen = screen
                                )
                            },
                            onChangeServer = {
                                whoIsWatchingError = null
                                currentScreen = Screen.SelectServer(previousScreen = screen)
                            },
                            onUpdateAccountMeta = { sUrl, uId, uName, tag ->
                                scope.launch {
                                    preferencesRepo.updateSavedAccountMeta(
                                        serverUrl = sUrl,
                                        userId = uId,
                                        userName = uName,
                                        primaryImageTag = tag,
                                        serverName = screen.serverName
                                    )
                                }
                            }
                        )
                    }

                    is Screen.Login -> {
                        val backTarget = screen.previousScreen ?: Screen.SelectServer()
                        BackHandler {
                            currentScreen = backTarget
                        }
                        LoginScreen(
                            serverUrl = screen.serverUrl,
                            initialServerName = screen.serverName,
                            initialUsername = screen.initialUsername,
                            initialErrorMessage = screen.initialErrorMessage,
                            apiClient = apiClient,
                            onBack = if (screen.previousScreen != null) { { currentScreen = backTarget } } else null,
                            onChangeServer = {
                                currentScreen = Screen.SelectServer()
                            },
                            onLoginSuccess = { serverUrl, token, userId, userName, primaryImageTag, serverName ->
                                scope.launch {
                                    val now = System.currentTimeMillis()
                                    lastForegroundInteractionMs = now
                                    lastPersistedTouchMs = now
                                    preferencesRepo.saveAuth(
                                        serverUrl = serverUrl,
                                        accessToken = token,
                                        userId = userId,
                                        userName = userName,
                                        primaryImageTag = primaryImageTag,
                                        serverName = serverName
                                    )
                                    currentScreen = Screen.Home
                                }
                            }
                        )
                    }

                    is Screen.Home -> {
                        HomeScreen(
                            serverUrl = userSettings.serverUrl,
                            token = userSettings.accessToken,
                            userId = userSettings.userId,
                            theme = userSettings.theme,
                            carouselStyle = userSettings.carouselStyle,
                            apiClient = apiClient,
                            onItemClick = { item ->
                                val isLiveTv = item.type == "LiveTv" || item.collectionType == "livetv" || item.name.contains("TV en vivo", ignoreCase = true)
                                val isChannel = item.type == "LiveTvChannel" || item.type == "TvChannel" || item.channelNumber != null
                                if (isLiveTv) {
                                    if (userSettings.liveTvMode == LiveTvModeOption.SMART_TV) {
                                        currentScreen = Screen.LiveTv(initialChannel = null, previousScreen = Screen.Home)
                                    } else {
                                        currentScreen = Screen.Library(item, Screen.Home)
                                    }
                                } else if (isChannel) {
                                    currentScreen = Screen.LiveTv(initialChannel = item, previousScreen = Screen.Home)
                                } else if (item.type == "Series" || item.type == "Show" || item.type == "Movie" || item.type == "Episode") {
                                    apiClient.seedPreviewItem(userSettings.serverUrl, userSettings.userId, item)
                                    currentScreen = Screen.Details(item.id, Screen.Home)
                                } else if (item.type == "CollectionFolder" || item.collectionType != null || item.type == "UserView" || (item.isFolder == true && item.type == "Folder")) {
                                    currentScreen = Screen.Library(item, Screen.Home)
                                } else {
                                    apiClient.seedPreviewItem(userSettings.serverUrl, userSettings.userId, item)
                                    currentScreen = Screen.Details(item.id, Screen.Home)
                                }
                            },
                            onPlay = { item, startPosMs ->
                                val isChannel = item.type == "LiveTvChannel" || item.type == "TvChannel" || item.channelNumber != null
                                if (isChannel) {
                                    currentScreen = Screen.LiveTv(initialChannel = item, previousScreen = Screen.Home)
                                } else {
                                    currentScreen = Screen.Player(item, startPosMs, previousScreen = Screen.Home)
                                }
                            },
                            onOpenLibrary = { library ->
                                val isLiveTv = library.collectionType == "livetv" || library.type == "LiveTv" || library.name.contains("TV en vivo", ignoreCase = true)
                                if (isLiveTv && userSettings.liveTvMode == LiveTvModeOption.SMART_TV) {
                                    currentScreen = Screen.LiveTv(initialChannel = null, previousScreen = Screen.Home)
                                } else {
                                    currentScreen = Screen.Library(library, Screen.Home)
                                }
                            },
                            onOpenProfile = { profileUser ->
                                currentScreen = Screen.Profile(profileUser)
                            },
                            onOpenSettings = {
                                currentScreen = Screen.Settings
                            },
                            onOpenQuickConnect = { user ->
                                currentScreen = Screen.QuickConnectAuthorize(user)
                            },
                            onOpenDashboard = {
                                currentScreen = Screen.Dashboard
                            },
                            onSwitchProfile = {
                                openWhoIsWatching(userSettings.serverUrl)
                            },
                            onUserMetadataLoaded = { uName, tag, srvName ->
                                scope.launch {
                                    preferencesRepo.updateSavedAccountMeta(
                                        serverUrl = userSettings.serverUrl,
                                        userId = userSettings.userId,
                                        userName = uName,
                                        primaryImageTag = tag,
                                        serverName = srvName
                                    )
                                }
                            },
                            onLogout = { performLogout() }
                        )
                    }

                    is Screen.Library -> {
                        val prev = screen.previousScreen ?: Screen.Home
                        BackHandler {
                            currentScreen = prev
                        }
                        LibraryScreen(
                            library = screen.library,
                            serverUrl = userSettings.serverUrl,
                            token = userSettings.accessToken,
                            userId = userSettings.userId,
                            apiClient = apiClient,
                            onBack = { currentScreen = prev },
                            onItemClick = { clickedItem ->
                                if (clickedItem.id == screen.library.id || clickedItem.name.trim().equals(screen.library.name.trim(), ignoreCase = true)) {
                                    return@LibraryScreen
                                }
                                val isChannel = clickedItem.type == "LiveTvChannel" || clickedItem.type == "TvChannel" || clickedItem.channelNumber != null
                                if (isChannel) {
                                    currentScreen = Screen.LiveTv(initialChannel = clickedItem, previousScreen = Screen.Library(screen.library, prev))
                                } else if (clickedItem.type == "Series" || clickedItem.type == "Show" || clickedItem.type == "Movie" || clickedItem.type == "Episode") {
                                    apiClient.seedPreviewItem(userSettings.serverUrl, userSettings.userId, clickedItem)
                                    currentScreen = Screen.Details(clickedItem.id, Screen.Library(screen.library, prev))
                                } else if (clickedItem.type == "CollectionFolder" || clickedItem.collectionType != null || clickedItem.type == "UserView" || (clickedItem.isFolder == true && clickedItem.type == "Folder")) {
                                    currentScreen = Screen.Library(clickedItem, Screen.Library(screen.library, prev))
                                } else {
                                    apiClient.seedPreviewItem(userSettings.serverUrl, userSettings.userId, clickedItem)
                                    currentScreen = Screen.Details(clickedItem.id, Screen.Library(screen.library, prev))
                                }
                            },
                            onPlay = { itemToPlay, startPosMs ->
                                val isChannel = itemToPlay.type == "LiveTvChannel" || itemToPlay.type == "TvChannel" || itemToPlay.channelNumber != null
                                if (isChannel) {
                                    currentScreen = Screen.LiveTv(initialChannel = itemToPlay, previousScreen = Screen.Library(screen.library, prev))
                                } else {
                                    currentScreen = Screen.Player(
                                        item = itemToPlay,
                                        startPositionMs = startPosMs,
                                        previousScreen = Screen.Library(screen.library, prev)
                                    )
                                }
                            }
                        )
                    }

                    is Screen.LiveTv -> {
                        val prev = screen.previousScreen ?: Screen.Home
                        LiveTvPlayerScreen(
                            serverUrl = userSettings.serverUrl,
                            token = userSettings.accessToken,
                            userId = userSettings.userId,
                            apiClient = apiClient,
                            initialChannel = screen.initialChannel,
                            audioOutputProfile = userSettings.audioOutputProfile,
                            audioEnhancementMode = userSettings.audioEnhancementMode,
                            enableAudioPassthrough = userSettings.enableAudioPassthrough,
                            onClose = {
                                currentScreen = prev
                            }
                        )
                    }

                    is Screen.Profile -> {
                        BackHandler {
                            currentScreen = Screen.Home
                        }
                        ProfileScreen(
                            user = screen.user,
                            serverUrl = userSettings.serverUrl,
                            token = userSettings.accessToken,
                            apiClient = apiClient,
                            onBack = { currentScreen = Screen.Home },
                            onLogout = { performLogout() },
                            onSwitchProfile = {
                                openWhoIsWatching(userSettings.serverUrl)
                            }
                        )
                    }

                    is Screen.QuickConnectAuthorize -> {
                        BackHandler {
                            currentScreen = Screen.Home
                        }
                        QuickConnectAuthorizeScreen(
                            serverUrl = userSettings.serverUrl,
                            token = userSettings.accessToken,
                            userId = userSettings.userId,
                            currentUser = screen.user,
                            apiClient = apiClient,
                            onBack = { currentScreen = Screen.Home }
                        )
                    }

                    is Screen.Dashboard -> {
                        BackHandler {
                            currentScreen = Screen.Home
                        }
                        DashboardScreen(
                            serverUrl = userSettings.serverUrl,
                            token = userSettings.accessToken,
                            apiClient = apiClient,
                            onBack = { currentScreen = Screen.Home }
                        )
                    }

                    is Screen.Details -> {
                        val prev = screen.previousScreen ?: Screen.Home
                        BackHandler {
                            currentScreen = prev
                        }
                        ItemDetailsScreen(
                            itemId = screen.itemId,
                            serverUrl = userSettings.serverUrl,
                            token = userSettings.accessToken,
                            userId = userSettings.userId,
                            apiClient = apiClient,
                            onBack = { currentScreen = prev },
                            onItemClick = { clickedItem ->
                                apiClient.seedPreviewItem(userSettings.serverUrl, userSettings.userId, clickedItem)
                                currentScreen = Screen.Details(clickedItem.id, Screen.Details(screen.itemId, prev))
                            },
                            onOpenSeason = { series, season ->
                                currentScreen = Screen.Season(series, season, Screen.Details(series.id, prev))
                            },
                            onPlay = { item, startPosMs, audioIdx, subIdx, audioLang, subLang, isSubDisabled ->
                                currentScreen = Screen.Player(
                                    item = item,
                                    startPositionMs = startPosMs,
                                    audioStreamIndex = audioIdx,
                                    subtitleStreamIndex = subIdx,
                                    audioLanguage = audioLang,
                                    subtitleLanguage = subLang,
                                    isSubtitleDisabled = isSubDisabled,
                                    previousScreen = Screen.Details(screen.itemId, prev)
                                )
                            }
                        )
                    }

                    is Screen.Season -> {
                        val prev = screen.previousScreen ?: Screen.Details(screen.series.id)
                        BackHandler {
                            currentScreen = prev
                        }
                        SeasonEpisodesScreen(
                            series = screen.series,
                            season = screen.season,
                            serverUrl = userSettings.serverUrl,
                            token = userSettings.accessToken,
                            userId = userSettings.userId,
                            apiClient = apiClient,
                            initialViewMode = userSettings.episodeViewMode,
                            onViewModeChange = { newMode ->
                                scope.launch { preferencesRepo.setEpisodeViewMode(newMode) }
                            },
                            onBack = { currentScreen = prev },
                            onPlayEpisode = { episode, startPosMs, audioIdx, subIdx, audioLang, subLang, isSubDisabled, epPlaylist, epIndex ->
                                currentScreen = Screen.Player(
                                    item = episode,
                                    startPositionMs = startPosMs,
                                    audioStreamIndex = audioIdx,
                                    subtitleStreamIndex = subIdx,
                                    audioLanguage = audioLang,
                                    subtitleLanguage = subLang,
                                    isSubtitleDisabled = isSubDisabled,
                                    previousScreen = Screen.Season(screen.series, screen.season, prev),
                                    playlist = epPlaylist,
                                    playlistIndex = epIndex
                                )
                            }
                        )
                    }

                    is Screen.Player -> {
                        val returnScreen = screen.previousScreen
                            ?: if (screen.item.type == "Episode" && screen.item.seriesId != null) Screen.Details(screen.item.seriesId)
                            else Screen.Details(screen.item.id)
                        BackHandler {
                            currentScreen = returnScreen
                        }
                        PlayerScreen(
                            item = screen.item,
                            startPositionMs = screen.startPositionMs,
                            serverUrl = userSettings.serverUrl,
                            token = userSettings.accessToken,
                            userId = userSettings.userId,
                            audioStreamIndex = screen.audioStreamIndex,
                            subtitleStreamIndex = screen.subtitleStreamIndex,
                            audioLanguage = screen.audioLanguage,
                            subtitleLanguage = screen.subtitleLanguage,
                            isSubtitleDisabled = screen.isSubtitleDisabled,
                            theme = userSettings.theme,
                            playlist = screen.playlist,
                            initialPlaylistIndex = screen.playlistIndex,
                            autoPlayNextEpisode = userSettings.autoPlayNextEpisode,
                            nextEpisodeCountdownSeconds = userSettings.nextEpisodeCountdownSeconds,
                            audioOutputProfile = userSettings.audioOutputProfile,
                            audioEnhancementMode = userSettings.audioEnhancementMode,
                            enableAudioPassthrough = userSettings.enableAudioPassthrough,
                            apiClient = apiClient,
                            onClose = {
                                currentScreen = returnScreen
                            }
                        )
                    }

                    is Screen.Settings -> {
                        BackHandler {
                            autoCheckUpdatesOnOpen = false
                            currentScreen = Screen.Home
                        }
                        SettingsScreen(
                            currentSettings = userSettings,
                            apiClient = apiClient,
                            onSelectTheme = { themeOption ->
                                scope.launch { preferencesRepo.setTheme(themeOption) }
                            },
                            onSelectEngine = { engineOption ->
                                scope.launch { preferencesRepo.setPlayerEngine(engineOption) }
                            },
                            onSelectCarouselStyle = { carouselOption ->
                                scope.launch { preferencesRepo.setCarouselStyle(carouselOption) }
                            },
                            onSelectLiveTvMode = { liveTvOption ->
                                scope.launch { preferencesRepo.setLiveTvMode(liveTvOption) }
                            },
                            onToggleAutoPlayNextEpisode = { enabled ->
                                scope.launch { preferencesRepo.setAutoPlayNextEpisode(enabled) }
                            },
                            onSelectNextEpisodeCountdown = { seconds ->
                                scope.launch { preferencesRepo.setNextEpisodeCountdownSeconds(seconds) }
                            },
                            onSelectAudioOutputProfile = { profile ->
                                scope.launch { preferencesRepo.setAudioOutputProfile(profile) }
                            },
                            onSelectAudioEnhancementMode = { mode ->
                                scope.launch { preferencesRepo.setAudioEnhancementMode(mode) }
                            },
                            onToggleAudioPassthrough = { enabled ->
                                scope.launch { preferencesRepo.setEnableAudioPassthrough(enabled) }
                            },
                            onToggleAutoCheckUpdatesDaily = { enabled ->
                                scope.launch { preferencesRepo.setAutoCheckUpdatesDaily(enabled) }
                            },
                            autoCheckUpdatesOnOpen = autoCheckUpdatesOnOpen,
                            onLogout = { performLogout() },
                            onBack = {
                                autoCheckUpdatesOnOpen = false
                                currentScreen = Screen.Home
                            }
                        )
                    }
                }

                // Diálogo dentro de la app al detectar una nueva versión (especialmente útil en Android TV / Fire TV)
                val alertUpdate = pendingUpdateAlert
                if (alertUpdate != null &&
                    currentScreen is Screen.Home &&
                    alertUpdate.latestVersionName != userSettings.lastDismissedUpdateVersion
                ) {
                    AlertDialog(
                        onDismissRequest = {
                            pendingUpdateAlert = null
                            scope.launch { preferencesRepo.setLastDismissedUpdateVersion(alertUpdate.latestVersionName) }
                        },
                        title = {
                            Text(
                                text = "Nueva actualización disponible (v${alertUpdate.latestVersionName.removePrefix("v").removePrefix("V")})",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Column {
                                Text(
                                    text = "${alertUpdate.title} · ${alertUpdate.sourceLabel}",
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (alertUpdate.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(text = alertUpdate.notes.take(260))
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    pendingUpdateAlert = null
                                    autoCheckUpdatesOnOpen = true
                                    currentScreen = Screen.Settings
                                }
                            ) {
                                Text("Actualizar ahora")
                            }
                        },
                        dismissButton = {
                            OutlinedButton(
                                onClick = {
                                    pendingUpdateAlert = null
                                    scope.launch { preferencesRepo.setLastDismissedUpdateVersion(alertUpdate.latestVersionName) }
                                }
                            ) {
                                Text("Más tarde")
                            }
                        }
                    )
                }
            }
        }
    }
}
}
}
