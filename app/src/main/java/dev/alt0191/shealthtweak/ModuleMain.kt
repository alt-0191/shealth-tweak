package dev.alt0191.shealthtweak

import android.util.Log
import dev.alt0191.shealthtweak.hook.CapabilityExchangeHook
import dev.alt0191.shealthtweak.hook.DevModeHook
import dev.alt0191.shealthtweak.hook.HealthAssistHook
import dev.alt0191.shealthtweak.hook.HealthMonitorHook
import dev.alt0191.shealthtweak.hook.HiddenFeatureHook
import dev.alt0191.shealthtweak.hook.PerimenopauseHook
import dev.alt0191.shealthtweak.hook.RegionHook
import dev.alt0191.shealthtweak.hook.WatchHealthMonitorHook
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

class ModuleMain : XposedModule() {

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        log(Log.INFO, TAG, "loaded in ${param.processName}, framework=$frameworkName($frameworkVersionCode) API $apiVersion")
    }

    override fun onPackageLoaded(param: PackageLoadedParam) {
        if (param.packageName == FeatureFlags.TARGET_PACKAGE ||
            param.packageName == FeatureFlags.HEALTH_MONITOR_PACKAGE ||
            param.packageName == FeatureFlags.WATCH_MANAGER_PACKAGE
        ) {
            log(Log.INFO, TAG, "onPackageLoaded: ${param.packageName}")
        }
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!param.isFirstPackage) return
        when (param.packageName) {
            FeatureFlags.TARGET_PACKAGE -> installHealthHooks(param)
            FeatureFlags.HEALTH_MONITOR_PACKAGE -> installMonitorHooks(param)
            FeatureFlags.WATCH_MANAGER_PACKAGE -> installWatchManagerHooks(param)
            else -> return
        }
    }

    private fun installHealthHooks(param: PackageReadyParam) {
        val cl = param.classLoader
        val prefs = runCatching { getRemotePreferences(FeatureFlags.GROUP) }.getOrNull()

        val devMode = FeatureFlags.readBoolean(prefs, FeatureFlags.KEY_DEV_MODE, FeatureFlags.DEFAULT_DEV_MODE)
        val region = FeatureFlags.readBoolean(prefs, FeatureFlags.KEY_REGION, FeatureFlags.DEFAULT_REGION)
        val country = FeatureFlags.countryOf(FeatureFlags.readCountry(prefs))
        val hiddenFeatures = FeatureFlags.readBoolean(
            prefs,
            FeatureFlags.KEY_HIDDEN_FEATURES,
            FeatureFlags.DEFAULT_HIDDEN_FEATURES,
        )
        val healthAssist = FeatureFlags.readBoolean(
            prefs,
            FeatureFlags.KEY_HEALTH_ASSIST,
            FeatureFlags.DEFAULT_HEALTH_ASSIST,
        )
        val perimenopause = FeatureFlags.readBoolean(
            prefs,
            FeatureFlags.KEY_PERIMENOPAUSE,
            FeatureFlags.DEFAULT_PERIMENOPAUSE,
        )

        if (devMode) {
            runCatching { DevModeHook.install(this, cl) }
                .onFailure { log(Log.ERROR, TAG, "DevModeHook failed: $it") }
        }
        if (region) {
            runCatching { RegionHook.install(this, cl, country) }
                .onFailure { log(Log.ERROR, TAG, "RegionHook failed: $it") }
        }
        if (hiddenFeatures) {
            installBooleanHook("HiddenFeatureHook") {
                HiddenFeatureHook.install(this, cl, HiddenFeatureHook.ALL_KEYS)
            }
        }
        if (healthAssist) {
            installBooleanHook("HealthAssistHook") {
                HealthAssistHook.install(this, cl)
            }
        }
        if (perimenopause) {
            installBooleanHook("PerimenopauseHook") {
                PerimenopauseHook.install(this, cl)
            }
        }

        log(
            Log.INFO,
            TAG,
            "Health hooks installed (devMode=$devMode region=$region country=${country.code} " +
                "hiddenFeatures=$hiddenFeatures healthAssist=$healthAssist " +
                "perimenopause=$perimenopause)",
        )
    }

    private fun installMonitorHooks(param: PackageReadyParam) {
        val prefs = runCatching { getRemotePreferences(FeatureFlags.GROUP) }.getOrNull()
        val compat = FeatureFlags.readBoolean(
            prefs,
            FeatureFlags.KEY_HEALTH_MONITOR_COMPAT,
            FeatureFlags.DEFAULT_HEALTH_MONITOR_COMPAT,
        )
        if (!compat) {
            log(Log.INFO, TAG, "Health Monitor hooks disabled")
            return
        }
        val country = FeatureFlags.countryOf(FeatureFlags.readCountry(prefs))
        installBooleanHook("HealthMonitorHook") {
            HealthMonitorHook.install(this, param.classLoader, country.code) ||
                WatchHealthMonitorHook.install(this, param.classLoader)
        }
    }

    private fun installWatchManagerHooks(param: PackageReadyParam) {
        val prefs = runCatching { getRemotePreferences(FeatureFlags.GROUP) }.getOrNull()
        val compat = FeatureFlags.readBoolean(
            prefs,
            FeatureFlags.KEY_HEALTH_MONITOR_COMPAT,
            FeatureFlags.DEFAULT_HEALTH_MONITOR_COMPAT,
        )
        if (!compat) {
            log(Log.INFO, TAG, "Galaxy Watch Manager hooks disabled")
            return
        }
        installBooleanHook("CapabilityExchangeHook") {
            CapabilityExchangeHook.install(this, param.classLoader)
        }
    }

    private fun installBooleanHook(name: String, install: () -> Boolean) {
        runCatching(install)
            .onFailure { log(Log.ERROR, TAG, "$name failed: $it") }
            .onSuccess { installed ->
                if (!installed) log(Log.WARN, TAG, "$name was not installed")
            }
    }

    private companion object {
        const val TAG = "SHealthTweak"
    }
}
