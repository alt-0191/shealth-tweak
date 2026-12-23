package dev.alt0191.shealthtweak.prefs

import android.content.Context
import android.content.SharedPreferences
import dev.alt0191.shealthtweak.FeatureFlags
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
object ModulePrefs {

    private const val LOCAL_FILE = "module_settings"

    @Volatile private var service: XposedService? = null
    @Volatile private var cached: SharedPreferences? = null
    @Volatile private var local: SharedPreferences? = null
    @Volatile private var started = false
    @Synchronized
    fun start(context: Context) {
        if (local == null) {
            local = context.applicationContext.getSharedPreferences(LOCAL_FILE, Context.MODE_PRIVATE)
        }
        if (started) return
        started = true
        runCatching {
            XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                override fun onServiceBind(service: XposedService) {
                    ModulePrefs.service = service
                    ModulePrefs.cached =
                        runCatching { service.getRemotePreferences(FeatureFlags.GROUP) }.getOrNull()
                    syncLocalToRemote()
                    dev.alt0191.shealthtweak.ModuleStatus.refresh(service)
                }

                override fun onServiceDied(service: XposedService) {
                    if (ModulePrefs.service === service) {
                        ModulePrefs.service = null
                        ModulePrefs.cached = null
                    }
                }
            })
        }
    }

    val isAvailable: Boolean get() = cached != null
    fun serviceOrNull(): XposedService? = service

    fun readDevMode(): Boolean =
        local?.getBoolean(FeatureFlags.KEY_DEV_MODE, FeatureFlags.DEFAULT_DEV_MODE)
            ?: FeatureFlags.readBoolean(cached, FeatureFlags.KEY_DEV_MODE, FeatureFlags.DEFAULT_DEV_MODE)

    fun readRegion(): Boolean =
        local?.getBoolean(FeatureFlags.KEY_REGION, FeatureFlags.DEFAULT_REGION)
            ?: FeatureFlags.readBoolean(cached, FeatureFlags.KEY_REGION, FeatureFlags.DEFAULT_REGION)

    fun readCountry(): String =
        local?.getString(FeatureFlags.KEY_COUNTRY, FeatureFlags.DEFAULT_COUNTRY)
            ?: FeatureFlags.readCountry(cached)

    fun readHiddenFeatures(): Boolean = readBoolean(
        FeatureFlags.KEY_HIDDEN_FEATURES,
        FeatureFlags.DEFAULT_HIDDEN_FEATURES,
    )

    fun readHealthAssist(): Boolean = readBoolean(
        FeatureFlags.KEY_HEALTH_ASSIST,
        FeatureFlags.DEFAULT_HEALTH_ASSIST,
    )

    fun readPerimenopause(): Boolean = readBoolean(
        FeatureFlags.KEY_PERIMENOPAUSE,
        FeatureFlags.DEFAULT_PERIMENOPAUSE,
    )

    fun readHealthMonitorCompat(): Boolean = readBoolean(
        FeatureFlags.KEY_HEALTH_MONITOR_COMPAT,
        FeatureFlags.DEFAULT_HEALTH_MONITOR_COMPAT,
    )

    private fun readBoolean(key: String, default: Boolean): Boolean =
        local?.getBoolean(key, default) ?: FeatureFlags.readBoolean(cached, key, default)

    fun setDevMode(on: Boolean) {
        runCatching { local?.edit()?.putBoolean(FeatureFlags.KEY_DEV_MODE, on)?.apply() }
        runCatching { cached?.edit()?.putBoolean(FeatureFlags.KEY_DEV_MODE, on)?.apply() }
    }

    fun setRegion(on: Boolean) {
        runCatching { local?.edit()?.putBoolean(FeatureFlags.KEY_REGION, on)?.apply() }
        runCatching { cached?.edit()?.putBoolean(FeatureFlags.KEY_REGION, on)?.apply() }
    }

    fun setCountry(code: String) {
        runCatching { local?.edit()?.putString(FeatureFlags.KEY_COUNTRY, code)?.apply() }
        runCatching { cached?.edit()?.putString(FeatureFlags.KEY_COUNTRY, code)?.apply() }
    }

    @Synchronized
    fun saveAll(
        devMode: Boolean,
        region: Boolean,
        country: String,
        hiddenFeatures: Boolean,
        healthAssist: Boolean,
        perimenopause: Boolean,
        healthMonitorCompat: Boolean,
    ): Boolean {
        val l = local ?: return false
        val r = cached ?: return false
        val previousDevMode = l.getBoolean(FeatureFlags.KEY_DEV_MODE, FeatureFlags.DEFAULT_DEV_MODE)
        val previousRegion = l.getBoolean(FeatureFlags.KEY_REGION, FeatureFlags.DEFAULT_REGION)
        val previousCountry = l.getString(FeatureFlags.KEY_COUNTRY, FeatureFlags.DEFAULT_COUNTRY)
            ?: FeatureFlags.DEFAULT_COUNTRY
        val previousHiddenFeatures = l.getBoolean(
            FeatureFlags.KEY_HIDDEN_FEATURES,
            FeatureFlags.DEFAULT_HIDDEN_FEATURES,
        )
        val previousHealthAssist = l.getBoolean(
            FeatureFlags.KEY_HEALTH_ASSIST,
            FeatureFlags.DEFAULT_HEALTH_ASSIST,
        )
        val previousPerimenopause = l.getBoolean(
            FeatureFlags.KEY_PERIMENOPAUSE,
            FeatureFlags.DEFAULT_PERIMENOPAUSE,
        )
        val previousHealthMonitorCompat = l.getBoolean(
            FeatureFlags.KEY_HEALTH_MONITOR_COMPAT,
            FeatureFlags.DEFAULT_HEALTH_MONITOR_COMPAT,
        )
        val remoteSaved = runCatching {
            r.edit()
                .putBoolean(FeatureFlags.KEY_DEV_MODE, devMode)
                .putBoolean(FeatureFlags.KEY_REGION, region)
                .putString(FeatureFlags.KEY_COUNTRY, country)
                .putBoolean(FeatureFlags.KEY_HIDDEN_FEATURES, hiddenFeatures)
                .putBoolean(FeatureFlags.KEY_HEALTH_ASSIST, healthAssist)
                .putBoolean(FeatureFlags.KEY_PERIMENOPAUSE, perimenopause)
                .putBoolean(FeatureFlags.KEY_HEALTH_MONITOR_COMPAT, healthMonitorCompat)
                .commit()
        }.getOrDefault(false)
        if (!remoteSaved) return false
        val localSaved = runCatching {
            l.edit()
                .putBoolean(FeatureFlags.KEY_DEV_MODE, devMode)
                .putBoolean(FeatureFlags.KEY_REGION, region)
                .putString(FeatureFlags.KEY_COUNTRY, country)
                .putBoolean(FeatureFlags.KEY_HIDDEN_FEATURES, hiddenFeatures)
                .putBoolean(FeatureFlags.KEY_HEALTH_ASSIST, healthAssist)
                .putBoolean(FeatureFlags.KEY_PERIMENOPAUSE, perimenopause)
                .putBoolean(FeatureFlags.KEY_HEALTH_MONITOR_COMPAT, healthMonitorCompat)
                .commit()
        }.getOrDefault(false)
        if (!localSaved) {
            runCatching {
                r.edit()
                    .putBoolean(FeatureFlags.KEY_DEV_MODE, previousDevMode)
                    .putBoolean(FeatureFlags.KEY_REGION, previousRegion)
                    .putString(FeatureFlags.KEY_COUNTRY, previousCountry)
                    .putBoolean(FeatureFlags.KEY_HIDDEN_FEATURES, previousHiddenFeatures)
                    .putBoolean(FeatureFlags.KEY_HEALTH_ASSIST, previousHealthAssist)
                    .putBoolean(FeatureFlags.KEY_PERIMENOPAUSE, previousPerimenopause)
                    .putBoolean(FeatureFlags.KEY_HEALTH_MONITOR_COMPAT, previousHealthMonitorCompat)
                    .commit()
            }
        }
        return localSaved
    }

    private fun syncLocalToRemote() {
        val l = local ?: return
        val r = cached ?: return
        runCatching {
            r.edit()
                .putBoolean(FeatureFlags.KEY_DEV_MODE, l.getBoolean(FeatureFlags.KEY_DEV_MODE, FeatureFlags.DEFAULT_DEV_MODE))
                .putBoolean(FeatureFlags.KEY_REGION, l.getBoolean(FeatureFlags.KEY_REGION, FeatureFlags.DEFAULT_REGION))
                .putString(FeatureFlags.KEY_COUNTRY, l.getString(FeatureFlags.KEY_COUNTRY, FeatureFlags.DEFAULT_COUNTRY))
                .putBoolean(
                    FeatureFlags.KEY_HIDDEN_FEATURES,
                    l.getBoolean(FeatureFlags.KEY_HIDDEN_FEATURES, FeatureFlags.DEFAULT_HIDDEN_FEATURES),
                )
                .putBoolean(
                    FeatureFlags.KEY_HEALTH_ASSIST,
                    l.getBoolean(FeatureFlags.KEY_HEALTH_ASSIST, FeatureFlags.DEFAULT_HEALTH_ASSIST),
                )
                .putBoolean(
                    FeatureFlags.KEY_PERIMENOPAUSE,
                    l.getBoolean(FeatureFlags.KEY_PERIMENOPAUSE, FeatureFlags.DEFAULT_PERIMENOPAUSE),
                )
                .putBoolean(
                    FeatureFlags.KEY_HEALTH_MONITOR_COMPAT,
                    l.getBoolean(
                        FeatureFlags.KEY_HEALTH_MONITOR_COMPAT,
                        FeatureFlags.DEFAULT_HEALTH_MONITOR_COMPAT,
                    ),
                )
                .apply()
        }
    }
}
