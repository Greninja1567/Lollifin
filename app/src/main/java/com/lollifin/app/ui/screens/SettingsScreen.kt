package com.lollifin.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lollifin.app.data.api.JellyfinApiClient
import com.lollifin.app.data.preferences.AudioEnhancementMode
import com.lollifin.app.data.preferences.AudioOutputProfile
import com.lollifin.app.data.preferences.CarouselStyleOption
import com.lollifin.app.data.preferences.LiveTvModeOption
import com.lollifin.app.data.preferences.LollifinThemeOption
import com.lollifin.app.data.preferences.PlayerEngineOption
import com.lollifin.app.data.preferences.UserSettings
import com.lollifin.app.data.update.AppUpdateCheckResult
import com.lollifin.app.data.update.GitHubUpdateChecker
import com.lollifin.app.data.update.UpdateScheduler
import com.lollifin.app.ui.common.AppBackButton
import com.lollifin.app.ui.common.rememberWindowAdaptiveProfile
import com.lollifin.app.ui.common.tvFocusBorder
import com.lollifin.app.ui.common.tvFocusable
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    currentSettings: UserSettings,
    apiClient: JellyfinApiClient,
    onSelectTheme: (LollifinThemeOption) -> Unit,
    onSelectEngine: (PlayerEngineOption) -> Unit,
    onSelectCarouselStyle: (CarouselStyleOption) -> Unit,
    onSelectLiveTvMode: (LiveTvModeOption) -> Unit,
    onToggleAutoPlayNextEpisode: (Boolean) -> Unit = {},
    onSelectNextEpisodeCountdown: (Int) -> Unit = {},
    onSelectAudioOutputProfile: (AudioOutputProfile) -> Unit = {},
    onSelectAudioEnhancementMode: (AudioEnhancementMode) -> Unit = {},
    onToggleAudioPassthrough: (Boolean) -> Unit = {},
    onToggleAutoCheckUpdatesDaily: (Boolean) -> Unit = {},
    autoCheckUpdatesOnOpen: Boolean = false,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    val adaptiveProfile = rememberWindowAdaptiveProfile()
    val horizPad = if (adaptiveProfile.isTv) 48.dp else adaptiveProfile.horizontalPadding
    val vertPad = if (adaptiveProfile.isTv) 32.dp else 24.dp
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updateChecker = remember(apiClient) { GitHubUpdateChecker(apiClient.client) }
    val installedVersion = remember { GitHubUpdateChecker.getInstalledVersion(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    var isCheckingUpdates by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<AppUpdateCheckResult?>(null) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var isDownloadingApk by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }
    var downloadError by remember { mutableStateOf<String?>(null) }

    fun runManualUpdateCheck() {
        if (!isCheckingUpdates && !isDownloadingApk) {
            isCheckingUpdates = true
            updateError = null
            downloadError = null
            downloadedApkFile = null
            scope.launch {
                val res = updateChecker.checkForUpdates(context)
                isCheckingUpdates = false
                res.fold(
                    onSuccess = { result -> updateResult = result },
                    onFailure = { ex ->
                        updateResult = null
                        updateError = ex.message ?: "No se pudieron consultar actualizaciones en GitHub."
                    }
                )
            }
        }
    }

    LaunchedEffect(autoCheckUpdatesOnOpen) {
        if (autoCheckUpdatesOnOpen && updateResult == null && !isCheckingUpdates) {
            runManualUpdateCheck()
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
                .padding(horizontal = horizPad, vertical = vertPad)
        ) {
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
                text = "Ajustes de Lollifin",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Sección: Motor de Temas
        Text(
            text = "TEMA VISUAL",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        val themes = listOf(
            Triple(LollifinThemeOption.NETFLIX, "Netflix (Rojo y Negro)", Color(0xFFE50914)),
            Triple(LollifinThemeOption.PRIME_VIDEO, "Prime Video (Azul Eléctrico)", Color(0xFF00A8E1)),
            Triple(LollifinThemeOption.HBO_MAX, "HBO Max (Púrpura y Azul)", Color(0xFF7928CA)),
            Triple(LollifinThemeOption.APPLE_TV, "Apple TV+ (Blanco Minimalista)", Color(0xFFFFFFFF)),
            Triple(LollifinThemeOption.WHOLPHIN_DARK, "Wholphin Clásico", Color(0xFF00A4DC)),
            Triple(LollifinThemeOption.MOONFINE_AMOLED, "Moonfine AMOLED (Negro Puro)", Color(0xFF10B981)),
            Triple(LollifinThemeOption.MATERIAL_YOU, "Material You (Colores Dinámicos)", Color(0xFF8B5CF6)),
            Triple(LollifinThemeOption.SUNSET_VIBE, "Sunset Vibe (Neón / Rosa)", Color(0xFFFF5C8D))
        )

        themes.forEach { (themeOption, name, accentColor) ->
            val isSelected = currentSettings.theme == themeOption
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .tvFocusable(
                        shape = RoundedCornerShape(12.dp),
                        scaleOnFocus = 1.015f,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        onClick = { onSelectTheme(themeOption) }
                    )
                    .then(
                        if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Sección: Estilo de Carrusel Destacado
        Text(
            text = "ESTILO DE CARRUSEL DESTACADO",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        CarouselStyleOption.entries.forEach { styleOption ->
            val isSelected = currentSettings.carouselStyle == styleOption
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .tvFocusable(
                        shape = RoundedCornerShape(12.dp),
                        scaleOnFocus = 1.015f,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        onClick = { onSelectCarouselStyle(styleOption) }
                    )
                    .then(
                        if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = styleOption.displayName,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = styleOption.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSelected) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Sección: Modo de TV en Vivo (Smart TV o Listado)
        Text(
            text = "MODO DE TV EN VIVO",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        LiveTvModeOption.entries.forEach { modeOption ->
            val isSelected = currentSettings.liveTvMode == modeOption
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .tvFocusable(
                        shape = RoundedCornerShape(12.dp),
                        scaleOnFocus = 1.015f,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        onClick = { onSelectLiveTvMode(modeOption) }
                    )
                    .then(
                        if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = modeOption.displayName,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = modeOption.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSelected) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Sección: Compatibilidad y Reproductor
        Text(
            text = "MOTOR DE REPRODUCCIÓN (COMPATIBILIDAD)",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        val engines = listOf(
            PlayerEngineOption.AUTO to "Automático (Decodificación Híbrida Inteligente)",
            PlayerEngineOption.MPV to "Motor libmpv (Direct Play de SSA/ASS y MKVs exóticos)",
            PlayerEngineOption.MEDIA3 to "AndroidX Media3 / ExoPlayer (Aceleración de Hardware)"
        )

        engines.forEach { (engine, label) ->
            val isSelected = currentSettings.playerEngine == engine
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .tvFocusable(
                        shape = RoundedCornerShape(12.dp),
                        scaleOnFocus = 1.015f,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        onClick = { onSelectEngine(engine) }
                    )
                    .then(
                        if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Sección: Siguiente episodio automático en series
        Text(
            text = "REPRODUCCIÓN AUTOMÁTICA DE SERIES",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (currentSettings.autoPlayNextEpisode) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surface
                }
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusable(
                    shape = RoundedCornerShape(12.dp),
                    scaleOnFocus = 1.015f,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    onClick = { onToggleAutoPlayNextEpisode(!currentSettings.autoPlayNextEpisode) }
                )
                .then(
                    if (currentSettings.autoPlayNextEpisode) {
                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    } else {
                        Modifier
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pasar al siguiente capítulo automáticamente",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Muestra una vista previa antes de acabar el capítulo con cuenta regresiva y pasa al siguiente; si no hay más, regresa a la lista.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = currentSettings.autoPlayNextEpisode,
                    onCheckedChange = null
                )
            }
        }

        if (currentSettings.autoPlayNextEpisode) {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tiempo de cuenta regresiva",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${currentSettings.nextEpisodeCountdownSeconds} seg",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val countdownPresets = listOf(5, 10, 15, 20, 30, 45)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val minusSource = remember { MutableInteractionSource() }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.tvFocusable(
                                interactionSource = minusSource,
                                shape = RoundedCornerShape(8.dp),
                                scaleOnFocus = 1.05f,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                onClick = {
                                    onSelectNextEpisodeCountdown((currentSettings.nextEpisodeCountdownSeconds - 1).coerceAtLeast(5))
                                }
                            )
                        ) {
                            Text(
                                text = "-1s",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        countdownPresets.forEach { presetSec ->
                            val isPresetSelected = currentSettings.nextEpisodeCountdownSeconds == presetSec
                            val chipSource = remember { MutableInteractionSource() }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isPresetSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = if (isPresetSelected) {
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                },
                                modifier = Modifier.tvFocusable(
                                    interactionSource = chipSource,
                                    shape = RoundedCornerShape(8.dp),
                                    scaleOnFocus = 1.05f,
                                    focusedBorderColor = Color.White,
                                    onClick = { onSelectNextEpisodeCountdown(presetSec) }
                                )
                            ) {
                                Text(
                                    text = "${presetSec}s",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isPresetSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        val plusSource = remember { MutableInteractionSource() }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.tvFocusable(
                                interactionSource = plusSource,
                                shape = RoundedCornerShape(8.dp),
                                scaleOnFocus = 1.05f,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                onClick = {
                                    onSelectNextEpisodeCountdown((currentSettings.nextEpisodeCountdownSeconds + 1).coerceAtMost(60))
                                }
                            )
                        ) {
                            Text(
                                text = "+1s",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Sección: Audio, Teatro en Casa (5.1/5.2/7.1) y Mejora Acústica DSP
        Text(
            text = "AUDIO Y TEATRO EN CASA",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Configuración de altavoces y canales",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        AudioOutputProfile.entries.forEach { profileOption ->
            val isSelected = currentSettings.audioOutputProfile == profileOption
            SettingsAudioOptionCard(
                title = profileOption.displayName,
                subtitle = profileOption.subtitle,
                isSelected = isSelected,
                onClick = { onSelectAudioOutputProfile(profileOption) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Mejora de sonido en tiempo real (DSP)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        AudioEnhancementMode.entries.forEach { modeOption ->
            val isSelected = currentSettings.audioEnhancementMode == modeOption
            SettingsAudioOptionCard(
                title = modeOption.displayName,
                subtitle = modeOption.subtitle,
                isSelected = isSelected,
                onClick = { onSelectAudioEnhancementMode(modeOption) }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (currentSettings.enableAudioPassthrough) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surface
                }
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusable(
                    shape = RoundedCornerShape(12.dp),
                    scaleOnFocus = 1.015f,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    onClick = { onToggleAudioPassthrough(!currentSettings.enableAudioPassthrough) }
                )
                .then(
                    if (currentSettings.enableAudioPassthrough) {
                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    } else {
                        Modifier
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Passthrough HDMI (Dolby / DTS al receptor)",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Envía pistas Dolby Digital, E-AC3 o DTS sin modificar directo a tu receptor AV o barra de sonido compatible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = currentSettings.enableAudioPassthrough,
                    onCheckedChange = null
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Sección: Actualizaciones desde GitHub (Greninja1567/Lollifin - rama Development)
        Text(
            text = "ACTUALIZACIONES",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Versión instalada: v${installedVersion.versionName} (compilación ${installedVersion.versionCode})",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "GitHub: ${GitHubUpdateChecker.GITHUB_OWNER}/${GitHubUpdateChecker.GITHUB_REPO} · Rama ${GitHubUpdateChecker.GITHUB_BRANCH}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Opción: Búsqueda automática diaria y notificación
                val dailyToggleInteraction = remember { MutableInteractionSource() }
                val handleDailyToggle: (Boolean) -> Unit = { newVal ->
                    onToggleAutoCheckUpdatesDaily(newVal)
                    UpdateScheduler.syncSchedule(context, newVal)
                    if (newVal && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusable(
                            interactionSource = dailyToggleInteraction,
                            shape = RoundedCornerShape(10.dp),
                            scaleOnFocus = 1.015f,
                            onClick = { handleDailyToggle(!currentSettings.autoCheckUpdatesDaily) }
                        )
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Buscar actualizaciones todos los días",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (currentSettings.lastUpdateCheckTimestampMs > 0L) {
                                val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
                                "Notificar si hay una nueva versión. Última revisión: ${fmt.format(Date(currentSettings.lastUpdateCheckTimestampMs))}"
                            } else {
                                "Comprueba diariamente en segundo plano y envía una notificación si hay nueva versión."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = currentSettings.autoCheckUpdatesDaily,
                        onCheckedChange = { handleDailyToggle(it) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val checkBtnSource = remember { MutableInteractionSource() }
                Button(
                    onClick = { runManualUpdateCheck() },
                    enabled = !isCheckingUpdates && !isDownloadingApk,
                    interactionSource = checkBtnSource,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.tvFocusBorder(
                        interactionSource = checkBtnSource,
                        shape = RoundedCornerShape(8.dp),
                        scaleOnFocus = 1.03f,
                        focusedBorderColor = Color.White
                    )
                ) {
                    if (isCheckingUpdates) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Buscando actualizaciones...")
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buscar nuevas actualizaciones")
                    }
                }

                when (val result = updateResult) {
                    is AppUpdateCheckResult.UpdateAvailable -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(14.dp)
                        ) {
                            Column {
                                Text(
                                    text = "¡Nueva actualización disponible: ${result.latestVersionName}!",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${result.title} (${result.sourceLabel})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (result.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = result.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (isDownloadingApk) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    LinearProgressIndicator(
                                        progress = { downloadProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Descargando actualización: ${(downloadProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (!downloadError.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = downloadError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (downloadedApkFile != null) {
                                        val installSource = remember { MutableInteractionSource() }
                                        Button(
                                            onClick = {
                                                updateChecker.launchApkInstaller(context, downloadedApkFile!!).onFailure { ex ->
                                                    downloadError = ex.message
                                                    Toast.makeText(context, ex.message, Toast.LENGTH_LONG).show()
                                                }
                                            },
                                            interactionSource = installSource,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.tvFocusBorder(
                                                interactionSource = installSource,
                                                shape = RoundedCornerShape(8.dp),
                                                scaleOnFocus = 1.03f,
                                                focusedBorderColor = Color.White
                                            )
                                        ) {
                                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Instalar APK")
                                        }
                                    } else if (!result.apkDownloadUrl.isNullOrBlank()) {
                                        val dlSource = remember { MutableInteractionSource() }
                                        Button(
                                            onClick = {
                                                if (!isDownloadingApk) {
                                                    isDownloadingApk = true
                                                    downloadProgress = 0f
                                                    downloadError = null
                                                    scope.launch {
                                                        val dlRes = updateChecker.downloadApk(
                                                            context = context,
                                                            downloadUrl = result.apkDownloadUrl,
                                                            onProgress = { p -> downloadProgress = p }
                                                        )
                                                        isDownloadingApk = false
                                                        dlRes.fold(
                                                            onSuccess = { apkFile ->
                                                                downloadedApkFile = apkFile
                                                                updateChecker.launchApkInstaller(context, apkFile).onFailure { ex ->
                                                                    downloadError = ex.message
                                                                }
                                                            },
                                                            onFailure = { ex ->
                                                                downloadError = ex.message ?: "Error al descargar el APK."
                                                            }
                                                        )
                                                    }
                                                }
                                            },
                                            enabled = !isDownloadingApk,
                                            interactionSource = dlSource,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.tvFocusBorder(
                                                interactionSource = dlSource,
                                                shape = RoundedCornerShape(8.dp),
                                                scaleOnFocus = 1.03f,
                                                focusedBorderColor = Color.White
                                            )
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            val sizeMb = result.apkSizeBytes?.let { " (${String.format("%.1f", it / (1024.0 * 1024.0))} MB)" } ?: ""
                                            Text("Descargar e instalar$sizeMb")
                                        }
                                    }

                                    val openGhSource = remember { MutableInteractionSource() }
                                    OutlinedButton(
                                        onClick = { updateChecker.openRepositoryUrl(context, result.pageUrl) },
                                        interactionSource = openGhSource,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.tvFocusBorder(
                                            interactionSource = openGhSource,
                                            shape = RoundedCornerShape(8.dp),
                                            scaleOnFocus = 1.03f,
                                            focusedBorderColor = Color.White
                                        )
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ver en GitHub")
                                    }
                                }
                            }
                        }
                    }

                    is AppUpdateCheckResult.UpToDate -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(12.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Lollifin está actualizado",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (!result.latestReleaseTag.isNullOrBlank() || !result.branchShaShort.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val detailText = buildString {
                                        if (!result.latestReleaseTag.isNullOrBlank()) {
                                            append("Última release: ${result.latestReleaseTag}")
                                        } else {
                                            append("Sin releases publicadas aún")
                                        }
                                        if (!result.branchShaShort.isNullOrBlank()) {
                                            append(" · ${GitHubUpdateChecker.GITHUB_BRANCH} (${result.branchShaShort})")
                                        }
                                    }
                                    Text(
                                        text = detailText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                val repoBtnSource = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = { updateChecker.openRepositoryUrl(context, GitHubUpdateChecker.GITHUB_BRANCH_URL) },
                                    interactionSource = repoBtnSource,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.tvFocusBorder(
                                        interactionSource = repoBtnSource,
                                        shape = RoundedCornerShape(8.dp),
                                        scaleOnFocus = 1.03f,
                                        focusedBorderColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Abrir repositorio en GitHub")
                                }
                            }
                        }
                    }

                    null -> Unit
                }

                if (!updateError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = updateError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Sección: Información de Sesión
        Text(
            text = "SERVIDOR Y SESIÓN",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Servidor: ${currentSettings.serverUrl}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Usuario: ${currentSettings.userName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                val logoutBtnSource = remember { MutableInteractionSource() }
                Button(
                    onClick = onLogout,
                    interactionSource = logoutBtnSource,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.tvFocusBorder(
                        interactionSource = logoutBtnSource,
                        shape = RoundedCornerShape(8.dp),
                        scaleOnFocus = 1.03f,
                        focusedBorderColor = Color.White
                    )
                ) {
                    Text("Cerrar Sesión")
                }
            }
        }
    }
}
}

@Composable
private fun SettingsAudioOptionCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .tvFocusable(
                shape = RoundedCornerShape(12.dp),
                scaleOnFocus = 1.015f,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                onClick = onClick
            )
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Spacer(modifier = Modifier.width(12.dp))
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

