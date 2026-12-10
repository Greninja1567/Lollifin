package com.lollifin.app.ui.common

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class DeviceType {
    MOBILE,
    TABLET,
    TV
}

data class WindowAdaptiveProfile(
    val deviceType: DeviceType,
    val isTv: Boolean,
    val isTablet: Boolean,
    val isMobile: Boolean,
    val isLandscape: Boolean,
    val screenWidthDp: Dp,
    val screenHeightDp: Dp,
    val maxFormWidth: Dp,
    val posterCardWidth: Dp,
    val thumbCardWidth: Dp,
    val heroCarouselHeight: Dp,
    val gridMinSize: Dp,
    val horizontalPadding: Dp,
    val tvSafePadding: PaddingValues,
    val tvSafeTopPadding: Dp,
    val tvSafeBottomPadding: Dp,
    val tvSafeHorizontalPadding: Dp,
    val isCompactTv: Boolean,
    val logoSize: Dp,
    val showOrientationSwitch: Boolean
)

fun isTvDevice(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    val isUiModeTv = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    val pm = context.packageManager
    val hasLeanback = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    val hasLeanbackOnly = pm.hasSystemFeature("android.software.leanback_only")
    val hasTvFeature = pm.hasSystemFeature("android.hardware.type.television")
    val hasFireTv = pm.hasSystemFeature("amazon.hardware.fire_tv")

    val characteristics = try {
        val systemProperties = Class.forName("android.os.SystemProperties")
        val getMethod = systemProperties.getMethod("get", String::class.java)
        (getMethod.invoke(null, "ro.build.characteristics") as? String) ?: ""
    } catch (_: Exception) {
        ""
    }

    val isBuildTv = characteristics.contains("tv", ignoreCase = true) ||
            android.os.Build.MODEL.contains("AFT", ignoreCase = true) || // Amazon Fire TV prefix
            android.os.Build.MODEL.contains("Chromecast", ignoreCase = true) ||
            android.os.Build.MODEL.contains("BRAVIA", ignoreCase = true) ||
            android.os.Build.MODEL.contains("SHIELD", ignoreCase = true) ||
            android.os.Build.MODEL.contains("Android TV", ignoreCase = true) ||
            android.os.Build.MODEL.contains("onn.", ignoreCase = true) ||
            android.os.Build.MANUFACTURER.contains("Amazon", ignoreCase = true) ||
            android.os.Build.DEVICE.contains("tv", ignoreCase = true)

    return isUiModeTv || hasLeanback || hasLeanbackOnly || hasTvFeature || hasFireTv || isBuildTv
}

@Composable
fun rememberWindowAdaptiveProfile(): WindowAdaptiveProfile {
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val isTv = remember { isTvDevice(context) }
    val isTablet = !isTv && configuration.smallestScreenWidthDp >= 600
    val isMobile = !isTv && !isTablet

    val deviceType = when {
        isTv -> DeviceType.TV
        isTablet -> DeviceType.TABLET
        else -> DeviceType.MOBILE
    }

    val maxFormWidth = when (deviceType) {
        DeviceType.TV -> 520.dp
        DeviceType.TABLET -> 540.dp
        DeviceType.MOBILE -> Dp.Unspecified
    }

    val posterCardWidth = when (deviceType) {
        DeviceType.TV -> 165.dp
        DeviceType.TABLET -> 160.dp
        DeviceType.MOBILE -> 145.dp
    }

    val thumbCardWidth = when (deviceType) {
        DeviceType.TV -> 245.dp
        DeviceType.TABLET -> 230.dp
        DeviceType.MOBILE -> 205.dp
    }

    val isCompactTv = isTv && screenHeight <= 600.dp

    val heroCarouselHeight = when (deviceType) {
        DeviceType.TV -> if (isCompactTv) 340.dp else 380.dp
        DeviceType.TABLET -> if (isLandscape) 460.dp else 480.dp
        DeviceType.MOBILE -> 440.dp
    }

    val gridMinSize = when (deviceType) {
        DeviceType.TV -> 160.dp
        DeviceType.TABLET -> 140.dp
        DeviceType.MOBILE -> 105.dp
    }

    val horizontalPadding = when (deviceType) {
        DeviceType.TV -> 48.dp
        DeviceType.TABLET -> 36.dp
        DeviceType.MOBILE -> if (screenWidth < 380.dp) 16.dp else 20.dp
    }

    val tvSafeTopPadding = if (isTv) 32.dp else 0.dp
    val tvSafeBottomPadding = if (isTv) 28.dp else 0.dp
    val tvSafeHorizontalPadding = if (isTv) 48.dp else 0.dp

    val tvSafePadding = PaddingValues(
        start = tvSafeHorizontalPadding,
        top = tvSafeTopPadding,
        end = tvSafeHorizontalPadding,
        bottom = tvSafeBottomPadding
    )

    val logoSize = if (isTv) 64.dp else 105.dp
    val showOrientationSwitch = !isTv

    return remember(deviceType, isLandscape, screenWidth, screenHeight) {
        WindowAdaptiveProfile(
            deviceType = deviceType,
            isTv = isTv,
            isTablet = isTablet,
            isMobile = isMobile,
            isLandscape = isLandscape,
            screenWidthDp = screenWidth,
            screenHeightDp = screenHeight,
            maxFormWidth = maxFormWidth,
            posterCardWidth = posterCardWidth,
            thumbCardWidth = thumbCardWidth,
            heroCarouselHeight = heroCarouselHeight,
            gridMinSize = gridMinSize,
            horizontalPadding = horizontalPadding,
            tvSafePadding = tvSafePadding,
            tvSafeTopPadding = tvSafeTopPadding,
            tvSafeBottomPadding = tvSafeBottomPadding,
            tvSafeHorizontalPadding = tvSafeHorizontalPadding,
            isCompactTv = isCompactTv,
            logoSize = logoSize,
            showOrientationSwitch = showOrientationSwitch
        )
    }
}

