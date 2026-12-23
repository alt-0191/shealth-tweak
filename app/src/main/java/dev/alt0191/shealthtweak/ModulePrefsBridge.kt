package dev.alt0191.shealthtweak
internal object ModulePrefsBridge {
    fun readDevMode() = dev.alt0191.shealthtweak.prefs.ModulePrefs.readDevMode()
    fun readRegion() = dev.alt0191.shealthtweak.prefs.ModulePrefs.readRegion()
    fun readCountry() = dev.alt0191.shealthtweak.prefs.ModulePrefs.readCountry()
    fun readHiddenFeatures() = dev.alt0191.shealthtweak.prefs.ModulePrefs.readHiddenFeatures()
    fun readHealthAssist() = dev.alt0191.shealthtweak.prefs.ModulePrefs.readHealthAssist()
    fun readPerimenopause() = dev.alt0191.shealthtweak.prefs.ModulePrefs.readPerimenopause()
    fun readHealthMonitorCompat() =
        dev.alt0191.shealthtweak.prefs.ModulePrefs.readHealthMonitorCompat()
    fun setDevMode(on: Boolean) = dev.alt0191.shealthtweak.prefs.ModulePrefs.setDevMode(on)
    fun setRegion(on: Boolean) = dev.alt0191.shealthtweak.prefs.ModulePrefs.setRegion(on)
    fun setCountry(code: String) = dev.alt0191.shealthtweak.prefs.ModulePrefs.setCountry(code)
    fun saveAll(
        devMode: Boolean,
        region: Boolean,
        country: String,
        hiddenFeatures: Boolean,
        healthAssist: Boolean,
        perimenopause: Boolean,
        healthMonitorCompat: Boolean,
    ) = dev.alt0191.shealthtweak.prefs.ModulePrefs.saveAll(
        devMode,
        region,
        country,
        hiddenFeatures,
        healthAssist,
        perimenopause,
        healthMonitorCompat,
    )
}
