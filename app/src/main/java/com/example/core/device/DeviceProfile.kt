package com.example.core.device

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import com.example.data.preferences.InterfaceMode

enum class DetectedDeviceType {
    MOBILE,
    TABLET,
    ANDROID_TV
}

data class DeviceProfile(
    val deviceType: DetectedDeviceType,
    val hasLeanbackFeature: Boolean
) {
    fun resolveUseTvLayout(mode: InterfaceMode, availableWidthDp: Int): Boolean {
        return when (mode) {
            InterfaceMode.TV -> true
            InterfaceMode.MOBILE -> false
            InterfaceMode.AUTO -> deviceType == DetectedDeviceType.ANDROID_TV ||
                (deviceType == DetectedDeviceType.TABLET && availableWidthDp >= 900)
        }
    }

    companion object {
        fun detect(context: Context): DeviceProfile {
            val uiModeManager = context.getSystemService(UiModeManager::class.java)
            val isTvUiMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
            val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
            val isLargeScreen = context.resources.configuration.smallestScreenWidthDp >= 600
            val type = when {
                isTvUiMode || hasLeanback -> DetectedDeviceType.ANDROID_TV
                isLargeScreen -> DetectedDeviceType.TABLET
                else -> DetectedDeviceType.MOBILE
            }
            return DeviceProfile(
                deviceType = type,
                hasLeanbackFeature = hasLeanback
            )
        }
    }
}
