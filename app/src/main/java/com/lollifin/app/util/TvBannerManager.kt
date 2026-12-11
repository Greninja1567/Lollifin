package com.lollifin.app.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.lollifin.app.data.preferences.LollifinThemeOption

/**
 * Sincroniza el activity-alias activo de Android TV / Google TV / Fire TV (`LEANBACK_LAUNCHER`)
 * para que el banner horizontal del lanzador refleje el tema elegido en Lollifin.
 */
object TvBannerManager {
    private const val TAG = "TvBannerManager"
    private const val DEFAULT_ENABLED_ALIAS = "com.lollifin.app.TvBannerNetflix"

    private val ALIAS_BY_THEME = mapOf(
        LollifinThemeOption.NETFLIX to "com.lollifin.app.TvBannerNetflix",
        LollifinThemeOption.PRIME_VIDEO to "com.lollifin.app.TvBannerPrimeVideo",
        LollifinThemeOption.HBO_MAX to "com.lollifin.app.TvBannerHboMax",
        LollifinThemeOption.APPLE_TV to "com.lollifin.app.TvBannerAppleTv",
        LollifinThemeOption.WHOLPHIN_DARK to "com.lollifin.app.TvBannerWholphin",
        LollifinThemeOption.MOONFINE_AMOLED to "com.lollifin.app.TvBannerMoonfine",
        LollifinThemeOption.SUNSET_VIBE to "com.lollifin.app.TvBannerSunset",
        LollifinThemeOption.MATERIAL_YOU to "com.lollifin.app.TvBannerMaterial"
    )

    fun applyThemeBanner(context: Context, theme: LollifinThemeOption) {
        val targetAlias = ALIAS_BY_THEME[theme] ?: return
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkg = appContext.packageName

        try {
            val allAliases = ALIAS_BY_THEME.values
            val alreadySynced = isEffectiveEnabled(pm, pkg, targetAlias) &&
                allAliases.all { alias -> alias == targetAlias || !isEffectiveEnabled(pm, pkg, alias) }
            if (alreadySynced) return

            // Habilitar primero el alias objetivo antes de deshabilitar los demás
            // para evitar que Android TV quede momentáneamente sin launcher Leanback.
            val targetComponent = ComponentName(pkg, targetAlias)
            if (pm.getComponentEnabledSetting(targetComponent) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            allAliases.forEach { alias ->
                if (alias != targetAlias) {
                    val component = ComponentName(pkg, alias)
                    if (isEffectiveEnabled(pm, pkg, alias)) {
                        pm.setComponentEnabledSetting(
                            component,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "No se pudo actualizar el banner de TV para el tema $theme", t)
        }
    }

    private fun isEffectiveEnabled(pm: PackageManager, pkg: String, aliasClass: String): Boolean {
        val state = pm.getComponentEnabledSetting(ComponentName(pkg, aliasClass))
        return when (state) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> aliasClass == DEFAULT_ENABLED_ALIAS
            else -> false
        }
    }
}
