package dev.alt0191.shealthtweak

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class FeatureConfig(
    val devMode: Boolean = FeatureFlags.DEFAULT_DEV_MODE,
    val region: Boolean = FeatureFlags.DEFAULT_REGION,
    val country: String = FeatureFlags.DEFAULT_COUNTRY,
    val hiddenFeatures: Boolean = FeatureFlags.DEFAULT_HIDDEN_FEATURES,
    val healthAssist: Boolean = FeatureFlags.DEFAULT_HEALTH_ASSIST,
    val perimenopause: Boolean = FeatureFlags.DEFAULT_PERIMENOPAUSE,
    val healthMonitorCompat: Boolean = FeatureFlags.DEFAULT_HEALTH_MONITOR_COMPAT,
)

object FeatureState {

    var applied by mutableStateOf(FeatureConfig())
        private set
    var draft by mutableStateOf(FeatureConfig())
        private set

    val devMode: Boolean get() = draft.devMode
    val region: Boolean get() = draft.region
    val country: String get() = draft.country
    val hiddenFeatures: Boolean get() = draft.hiddenFeatures
    val healthAssist: Boolean get() = draft.healthAssist
    val perimenopause: Boolean get() = draft.perimenopause
    val healthMonitorCompat: Boolean get() = draft.healthMonitorCompat
    val isDirty: Boolean get() = draft != applied

    fun load() {
        applied = FeatureConfig(
            devMode = ModulePrefsBridge.readDevMode(),
            region = ModulePrefsBridge.readRegion(),
            country = ModulePrefsBridge.readCountry(),
            hiddenFeatures = ModulePrefsBridge.readHiddenFeatures(),
            healthAssist = ModulePrefsBridge.readHealthAssist(),
            perimenopause = ModulePrefsBridge.readPerimenopause(),
            healthMonitorCompat = ModulePrefsBridge.readHealthMonitorCompat(),
        )
        draft = applied
    }

    fun setDevMode(on: Boolean) {
        draft = draft.copy(devMode = on)
    }

    fun setRegion(on: Boolean) {
        draft = draft.copy(region = on)
    }

    fun setCountry(code: String) {
        draft = draft.copy(country = code)
    }

    fun setHiddenFeatures(on: Boolean) {
        draft = draft.copy(hiddenFeatures = on)
    }

    fun setHealthAssist(on: Boolean) {
        draft = draft.copy(healthAssist = on)
    }

    fun setPerimenopause(on: Boolean) {
        draft = draft.copy(perimenopause = on)
    }

    fun setHealthMonitorCompat(on: Boolean) {
        draft = draft.copy(healthMonitorCompat = on)
    }

    fun reset() {
        draft = FeatureConfig()
    }

    fun discard() {
        draft = applied
    }

    fun apply(): Boolean {
        val next = draft
        val saved = ModulePrefsBridge.saveAll(
            next.devMode,
            next.region,
            next.country,
            next.hiddenFeatures,
            next.healthAssist,
            next.perimenopause,
            next.healthMonitorCompat,
        )
        if (!saved) return false
        applied = next
        return true
    }
}
